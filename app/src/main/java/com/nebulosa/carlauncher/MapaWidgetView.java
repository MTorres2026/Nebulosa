package com.nebulosa.carlauncher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.location.Location;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * v181/v182 · Widget de mapa (estilo Google Maps) de la pantalla de inicio.
 *
 * Se coloca al lado del velocímetro redondo y se alimenta con la ubicación real
 * y con la ruta de la navegación. Un toque (o una pulsación larga) avisa al
 * oyente para ampliarlo a pantalla completa y volver. Arrastrar mueve el mapa y
 * el botón ⌖ lo vuelve a centrar en el coche.
 *
 * Es un renderer propio sobre teselas de OpenStreetMap: el proyecto no tiene
 * (ni puede tener sin clave de API) el SDK de Google Maps, pero en pantalla
 * habla el mismo idioma visual.
 */
public class MapaWidgetView extends View {

    public static final int MODO_WIDGET = 0;
    public static final int MODO_GRANDE = 1;

    /** Avisos de toque: el widget no decide qué pantalla se abre. */
    public interface Oyente {
        /** Toque corto fuera de los botones. */
        void alTocar(MapaWidgetView vista);

        /** Pulsación larga: saltar de tamaño. */
        void alMantener(MapaWidgetView vista);
    }

    private static final String TESELA = "https://tile.openstreetmap.org/";
    private static final int ZOOM = 15;

    private static final int CARRIL = 0xFF3D8BFD;
    private static final int TEXTO = 0xFFEAF2FA;
    private static final int SUAVE = 0xFF9FB0C4;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path camino = new Path();
    private final RectF caja = new RectF();
    private final Handler hilo = new Handler(Looper.getMainLooper());
    private final ExecutorService io = Executors.newFixedThreadPool(2);
    private final Set<String> pendientes = Collections.synchronizedSet(new HashSet<String>());
    private final Map<String, Bitmap> cache = Collections.synchronizedMap(
            new LinkedHashMap<String, Bitmap>(64, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Bitmap> eldest) {
                    return size() > 96;
                }
            });

    private Location ubicacion;
    private boolean siguiendo = true;
    private double centroLat = Double.NaN;
    private double centroLon = Double.NaN;
    private ArrayList<double[]> ruta = new ArrayList<>();
    private int acento = CARRIL;
    private int limiteKmh = -1;
    private String destino = "";

    private int modo = MODO_WIDGET;
    private Oyente oyente;

    private float abajoX;
    private float abajoY;
    private boolean arrastrando;
    private boolean largo;

    private final Runnable mantener = new Runnable() {
        @Override
        public void run() {
            if (!arrastrando && oyente != null) {
                largo = true;
                oyente.alMantener(MapaWidgetView.this);
            }
        }
    };

    public MapaWidgetView(Context context) {
        this(context, null);
    }

    public MapaWidgetView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setBackgroundColor(Color.TRANSPARENT);
        this.t.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        setContentDescription("Mapa del coche y la ruta");
        setClickable(true);
    }

    /* ------------------------------------------------------------------ API */

    public void setOyente(Oyente oyente) {
        this.oyente = oyente;
    }

    public void setModo(int modo) {
        this.modo = modo;
        invalidate();
    }

    public int getModo() {
        return this.modo;
    }

    public void setAcento(int color) {
        this.acento = color;
    }

    public void setUbicacion(Location location) {
        this.ubicacion = location;
        if (location != null && siguiendo) {
            this.centroLat = location.getLatitude();
            this.centroLon = location.getLongitude();
        }
        invalidate();
    }

    public void setRuta(ArrayList<double[]> ruta, String destino) {
        this.ruta = ruta == null ? new ArrayList<double[]>() : ruta;
        this.destino = destino == null ? "" : destino;
        invalidate();
    }

    public void setLimite(int limiteKmh) {
        this.limiteKmh = limiteKmh;
        invalidate();
    }

    public void centrarEnCoche() {
        this.siguiendo = true;
        if (this.ubicacion != null) {
            this.centroLat = this.ubicacion.getLatitude();
            this.centroLon = this.ubicacion.getLongitude();
        }
        invalidate();
    }

    private float densidad() {
        return getResources().getDisplayMetrics().density;
    }

    /* --------------------------------------------------------------- táctil */

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX();
        float y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                this.abajoX = x;
                this.abajoY = y;
                this.arrastrando = false;
                this.largo = false;
                hilo.removeCallbacks(mantener);
                hilo.postDelayed(mantener, 620L);
                return true;
            case MotionEvent.ACTION_MOVE:
                float dx = x - this.abajoX;
                float dy = y - this.abajoY;
                if (!this.arrastrando && (Math.abs(dx) > (8.0f * densidad()) || Math.abs(dy) > (8.0f * densidad()))) {
                    this.arrastrando = true;
                    hilo.removeCallbacks(mantener);
                }
                if (this.arrastrando && !Double.isNaN(this.centroLat)) {
                    double escala = 256.0d * Math.pow(2.0d, ZOOM);
                    this.centroLon -= (dx * 360.0d) / escala;
                    this.centroLat = latDesdeMundo(mundoY(this.centroLat, escala) - dy, escala);
                    this.siguiendo = false;
                    this.abajoX = x;
                    this.abajoY = y;
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP:
                hilo.removeCallbacks(mantener);
                if (this.arrastrando) {
                    this.arrastrando = false;
                    return true;
                }
                if (this.largo) {
                    this.largo = false;
                    return true;
                }
                if (enBotonRecentrar(x, y)) {
                    centrarEnCoche();
                    return true;
                }
                if (this.oyente != null) {
                    this.oyente.alTocar(this);
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                hilo.removeCallbacks(mantener);
                this.arrastrando = false;
                this.largo = false;
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    private float radioBoton() {
        return Math.min(getWidth(), getHeight()) * 0.11f;
    }

    private float botonX() {
        return getWidth() - radioBoton() - (getWidth() * 0.04f);
    }

    private float botonY() {
        return getHeight() - radioBoton() - (getHeight() * 0.08f);
    }

    private boolean enBotonRecentrar(float x, float y) {
        float r = radioBoton();
        float dx = x - botonX();
        float dy = y - botonY();
        return ((dx * dx) + (dy * dy)) <= (r * r * 1.4f);
    }

    /* --------------------------------------------------------------- dibujo */

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w < 4.0f || h < 4.0f) {
            return;
        }
        caja.set(0, 0, w, h);
        canvas.save();
        canvas.clipRect(caja);

        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, 0, 0, h, 0xFF101A26, 0xFF0A121B, Shader.TileMode.CLAMP));
        canvas.drawRect(caja, p);
        p.setShader(null);

        if (Double.isNaN(centroLat) || Double.isNaN(centroLon)) {
            dibujarSinPosicion(canvas, w, h);
            canvas.restore();
            return;
        }
        dibujarTeselas(canvas, w, h);
        dibujarRuta(canvas, w, h);
        dibujarCoche(canvas, w, h);
        dibujarAdornos(canvas, w, h);
        canvas.restore();
    }

    private void dibujarSinPosicion(Canvas canvas, float w, float h) {
        t.setTextAlign(Paint.Align.CENTER);
        t.setTextSize(Math.min(w, h) * 0.085f);
        t.setColor(TEXTO);
        canvas.drawText("Buscando GPS…", w * 0.5f, (h * 0.5f) - (h * 0.02f), t);
        t.setTextSize(Math.min(w, h) * 0.065f);
        t.setColor(SUAVE);
        canvas.drawText(this.modo == MODO_GRANDE ? "toca para volver" : "toca para ampliar", w * 0.5f,
                (h * 0.5f) + (h * 0.09f), t);
    }

    /* ------------------------------------------------------------- teselas */

    private void dibujarTeselas(Canvas canvas, float w, float h) {
        double escala = 256.0d * Math.pow(2.0d, ZOOM);
        double cxMundo = mundoX(centroLon, escala);
        double cyMundo = mundoY(centroLat, escala);
        int minX = (int) Math.floor((cxMundo - (w / 2.0d)) / 256.0d);
        int maxX = (int) Math.floor((cxMundo + (w / 2.0d)) / 256.0d);
        int minY = (int) Math.floor((cyMundo - (h / 2.0d)) / 256.0d);
        int maxY = (int) Math.floor((cyMundo + (h / 2.0d)) / 256.0d);
        int maximo = 1 << ZOOM;
        p.setStyle(Paint.Style.FILL);
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                if (y < 0 || y >= maximo) {
                    continue;
                }
                int xt = ((x % maximo) + maximo) % maximo;
                float px = (float) ((x * 256) - cxMundo + (w / 2.0f));
                float py = (float) ((y * 256) - cyMundo + (h / 2.0f));
                Bitmap tesela = teselaEnCache(ZOOM, xt, y);
                if (tesela != null) {
                    caja.set(px, py, px + 256.0f, py + 256.0f);
                    canvas.drawBitmap(tesela, null, caja, p);
                } else {
                    p.setColor(0x18FFFFFF);
                    canvas.drawRect(px, py, px + 256.0f, py + 256.0f, p);
                }
                /* Velo nocturno: el mapa no debe deslumbrar de noche. */
                p.setColor(0x40040A12);
                canvas.drawRect(px, py, px + 256.0f, py + 256.0f, p);
            }
        }
    }

    private static double mundoX(double lon, double escala) {
        return ((lon + 180.0d) / 360.0d) * escala;
    }

    private static double mundoY(double lat, double escala) {
        double rad = Math.toRadians(lat);
        return (1.0d - (Math.log(Math.tan(rad) + (1.0d / Math.cos(rad))) / Math.PI)) / 2.0d * escala;
    }

    private static double latDesdeMundo(double yMundo, double escala) {
        double n = Math.PI * (1.0d - ((2.0d * yMundo) / escala));
        return Math.toDegrees(Math.atan(Math.sinh(n)));
    }

    private Bitmap teselaEnCache(final int z, final int x, final int y) {
        final String clave = z + "/" + x + "/" + y;
        Bitmap guardada = cache.get(clave);
        if (guardada != null) {
            return guardada;
        }
        if (!pendientes.contains(clave)) {
            pendientes.add(clave);
            io.execute(new Runnable() {
                @Override
                public void run() {
                    Bitmap tesela = null;
                    try {
                        HttpURLConnection conexion = (HttpURLConnection) new URL(TESELA + clave + ".png").openConnection();
                        conexion.setConnectTimeout(4000);
                        conexion.setReadTimeout(4000);
                        conexion.setRequestProperty("User-Agent", "Nebulosa/1.0 (launcher para coche)");
                        try (InputStream entrada = conexion.getInputStream()) {
                            tesela = BitmapFactory.decodeStream(entrada);
                        }
                    } catch (Throwable ignorado) {
                        tesela = null;
                    } finally {
                        pendientes.remove(clave);
                    }
                    if (tesela != null) {
                        cache.put(clave, tesela);
                        hilo.post(new Runnable() {
                            @Override
                            public void run() {
                                invalidate();
                            }
                        });
                    }
                }
            });
        }
        return null;
    }

    /* ---------------------------------------------------------------- ruta */

    private void dibujarRuta(Canvas canvas, float w, float h) {
        if (this.ruta == null || this.ruta.size() < 2) {
            return;
        }
        double escala = 256.0d * Math.pow(2.0d, ZOOM);
        double cxMundo = mundoX(centroLon, escala);
        double cyMundo = mundoY(centroLat, escala);
        camino.reset();
        boolean primero = true;
        int salto = Math.max(1, this.ruta.size() / 400);
        for (int i = 0; i < this.ruta.size(); i += salto) {
            double[] punto = this.ruta.get(i);
            double px = mundoX(punto[1], escala) - cxMundo + (w / 2.0f);
            double py = mundoY(punto[0], escala) - cyMundo + (h / 2.0f);
            if (primero) {
                camino.moveTo((float) px, (float) py);
                primero = false;
            } else {
                camino.lineTo((float) px, (float) py);
            }
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth(Math.max(6.0f, w * 0.035f));
        p.setColor(0xB3000A14);
        canvas.drawPath(camino, p);
        p.setStrokeWidth(Math.max(3.5f, w * 0.022f));
        p.setColor(this.acento);
        canvas.drawPath(camino, p);
    }

    /* --------------------------------------------------------------- coche */

    private void dibujarCoche(Canvas canvas, float w, float h) {
        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float rumbo = this.ubicacion != null && this.ubicacion.hasBearing() ? this.ubicacion.getBearing() : 0.0f;

        p.setStyle(Paint.Style.FILL);
        p.setColor(0x332E86FF);
        canvas.drawCircle(cx, cy, Math.min(w, h) * 0.16f, p);

        canvas.save();
        canvas.rotate(rumbo, cx, cy);
        float r = Math.min(w, h) * 0.10f;
        camino.reset();
        camino.moveTo(cx, cy - r);
        camino.lineTo(cx + (r * 0.62f), cy + (r * 0.72f));
        camino.lineTo(cx, cy + (r * 0.38f));
        camino.lineTo(cx - (r * 0.62f), cy + (r * 0.72f));
        camino.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(CARRIL);
        canvas.drawPath(camino, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.5f, r * 0.16f));
        p.setColor(0xFFFFFFFF);
        canvas.drawPath(camino, p);
        canvas.restore();
    }

    /* -------------------------------------------------------------- adornos */

    private void dibujarAdornos(Canvas canvas, float w, float h) {
        float texto = Math.min(w, h) * 0.062f;

        /* Pastilla con el destino, arriba: solo si hay ruta y cabe. */
        if (this.destino.length() > 0 && this.ruta != null && this.ruta.size() > 1 && h >= (140.0f * densidad())) {
            t.setTextAlign(Paint.Align.LEFT);
            t.setTextSize(texto);
            String corto = this.destino;
            float maxAncho = w * 0.62f;
            if (t.measureText(corto) > maxAncho) {
                while (corto.length() > 1 && t.measureText(corto + "…") > maxAncho) {
                    corto = corto.substring(0, corto.length() - 1);
                }
                corto = corto + "…";
            }
            float ancho = t.measureText(corto) + (texto * 1.2f);
            caja.set(texto * 0.5f, texto * 0.5f, (texto * 0.5f) + ancho, (texto * 0.5f) + (texto * 1.9f));
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xCC0B1420);
            canvas.drawRoundRect(caja, texto, texto, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1.0f, texto * 0.10f));
            p.setColor(0x44FFFFFF);
            canvas.drawRoundRect(caja, texto, texto, p);
            t.setColor(TEXTO);
            canvas.drawText(corto, caja.left + (texto * 0.6f), caja.top + (texto * 1.32f), t);
        }

        /* Chip del límite de velocidad. */
        if (this.limiteKmh > 0) {
            float r = texto * 1.15f;
            float cx = w - r - (texto * 0.6f);
            float cy = r + (texto * 0.6f);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xF2FFFFFF);
            canvas.drawCircle(cx, cy, r, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(2.0f, r * 0.16f));
            p.setColor(0xFFE03A3A);
            canvas.drawCircle(cx, cy, r * 0.86f, p);
            t.setTextAlign(Paint.Align.CENTER);
            t.setTextSize(r * 0.95f);
            t.setColor(0xFF101820);
            canvas.drawText(String.valueOf(this.limiteKmh), cx, cy + (r * 0.32f), t);
        }

        /* Botón ⌖ de recentrar. */
        float r = radioBoton();
        float cx = botonX();
        float cy = botonY();
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xD90B1420);
        canvas.drawCircle(cx, cy, r, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.2f, r * 0.10f));
        p.setColor(this.siguiendo ? this.acento : 0x66FFFFFF);
        canvas.drawCircle(cx, cy, r, p);
        p.setStrokeWidth(Math.max(1.6f, r * 0.13f));
        p.setColor(this.siguiendo ? this.acento : SUAVE);
        canvas.drawCircle(cx, cy, r * 0.42f, p);
        canvas.drawLine(cx - (r * 0.72f), cy, cx - (r * 0.30f), cy, p);
        canvas.drawLine(cx + (r * 0.30f), cy, cx + (r * 0.72f), cy, p);
        canvas.drawLine(cx, cy - (r * 0.72f), cx, cy - (r * 0.30f), p);
        canvas.drawLine(cx, cy + (r * 0.30f), cx, cy + (r * 0.72f), p);

        /* Pista en pantalla completa: cómo salir. */
        if (this.modo == MODO_GRANDE) {
            String pista = "toca para volver";
            t.setTextAlign(Paint.Align.LEFT);
            t.setTextSize(texto);
            float ancho = t.measureText(pista) + (texto * 1.4f);
            caja.set(texto * 0.6f, h - (texto * 2.6f), (texto * 0.6f) + ancho, h - (texto * 0.6f));
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xCC0B1420);
            canvas.drawRoundRect(caja, texto, texto, p);
            t.setColor(SUAVE);
            canvas.drawText(pista, caja.left + (texto * 0.7f), caja.bottom - (texto * 0.65f), t);
        }
    }

    /** Suelta el hilo de descargas cuando la vista desaparece. */
    public void cerrar() {
        try {
            io.shutdownNow();
        } catch (Throwable ignorado) {
            // nada que hacer
        }
    }
}
