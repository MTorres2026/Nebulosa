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
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.Locale;

/**
 * v174 · Pantalla de inicio «Carretera nocturna».
 *
 * Reproduce el cuadro del coche: asfalto de noche, coche blanco centrado en su
 * carril y la carretera curvando de verdad (con sus líneas discontinuas), el
 * velocímetro dentro del propio cuadro y la ficha del GPS minimizado encima.
 * Todo se dibuja aquí para que la escena no dependa del tamaño de la vista.
 */
public class ClusterNocheView extends View {

    private static final long INTERVALO_MS = 33;

    /* Paleta de la foto del cuadro. */
    private static final int AZUL = 0xFF5AB4F0;
    private static final int VERDE = 0xFF5CE07A;
    private static final int BLANCO = 0xFFF2F6FA;
    private static final int SUAVE = 0xFFA9B8C6;
    private static final int ROJO = 0xFFFF5A5A;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint texto = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path camino = new Path();
    private final RectF caja = new RectF();

    private Bitmap coche;
    private Bitmap fondo;

    private final Runnable bucle;
    private boolean bucleActivo;
    private long ultimoInstante;
    private float distancia;

    /* Estado que alimenta MainActivity. */
    private float velocidadKmh;
    private String unidad = "km/h";
    private float bateriaPct = Float.NaN;
    private String autonomia = "";
    private boolean claro;
    private String marcha = "D";
    private String modo = "ECO";
    private int limiteKmh = -1;

    /* Ficha del GPS minimizado. */
    private boolean gpsVisible;
    private String gpsFlecha = "\u2191";
    private String gpsDistancia = "";
    private String gpsVia = "";
    private String gpsCalle = "";
    private String gpsTiempo = "";
    private String gpsRestante = "";
    private String gpsLlegada = "";
    private float gpsBateriaLlegada = Float.NaN;
    private int gpsProgreso;
    private boolean gpsCalculando;

    /* Cajas táctiles calculadas al dibujar. */
    private final RectF cajaGps = new RectF();
    private final RectF cajaCerrar = new RectF();
    private final RectF cajaVelocidad = new RectF();

    public interface Oyente {
        /** Se ha tocado la ficha del GPS (abrir la navegación). */
        void alTocarGps();

        /** Se ha tocado la X de la ficha (descartar el GPS minimizado). */
        void alCerrarGps();
    }

    private Oyente oyente;

    public ClusterNocheView(Context context) {
        this(context, null);
    }

    public ClusterNocheView(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
        this.bucle = new Runnable() {
            @Override
            public void run() {
                if (!bucleActivo) {
                    return;
                }
                long ahora = SystemClock.uptimeMillis();
                if (ultimoInstante > 0) {
                    float fraccion = Math.min(0.1f, (ahora - ultimoInstante) / 1000.0f);
                    float ritmo = Math.min(2.2f, Math.max(0.42f, velocidadKmh / 70.0f));
                    distancia += ritmo * 9.0f * fraccion * 6.0f;
                }
                ultimoInstante = ahora;
                postInvalidateOnAnimation();
                postDelayed(this, INTERVALO_MS);
            }
        };
        preparar();
    }

    private void preparar() {
        setBackgroundColor(Color.TRANSPARENT);
        this.coche = cargar(R.drawable.coche_blanco_noche);
        this.fondo = cargar(R.drawable.carretera_noche_cluster);
        this.texto.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        setContentDescription("Cuadro nocturno: coche, carretera y navegación");
        setClickable(true);
    }

    private Bitmap cargar(int recurso) {
        try {
            BitmapFactory.Options opciones = new BitmapFactory.Options();
            int escala = 1;
            opciones.inJustDecodeBounds = true;
            BitmapFactory.decodeResource(getResources(), recurso, opciones);
            while (true) {
                int siguiente = escala * 2;
                if (opciones.outWidth / siguiente < 900) {
                    opciones.inJustDecodeBounds = false;
                    opciones.inSampleSize = escala;
                    return BitmapFactory.decodeResource(getResources(), recurso, opciones);
                }
                escala = siguiente;
            }
        } catch (Throwable ignorado) {
            return null;
        }
    }

    /* ------------------------------------------------------------------ API */

    public void setOyente(Oyente oyente) {
        this.oyente = oyente;
    }

    public void setVelocidad(float kmh) {
        this.velocidadKmh = kmh;
    }

    public void setUnidad(String unidad) {
        this.unidad = unidad;
    }

    public void setTema(boolean claro) {
        this.claro = claro;
    }

    public void setBateria(float pct, String autonomia) {
        this.bateriaPct = pct;
        this.autonomia = autonomia == null ? "" : autonomia;
    }

    public void setMarcha(String marcha, String modo) {
        this.marcha = marcha;
        this.modo = modo;
    }

    public void setLimite(int limiteKmh) {
        this.limiteKmh = limiteKmh;
    }

    /** Ficha del GPS minimizado: null = sin destino, no se pinta. */
    public void setGps(boolean visible, String flecha, String distancia, String via,
                       String calle, String tiempo, String restante, String llegada,
                       float bateriaLlegada, int progreso, boolean calculando) {
        this.gpsVisible = visible;
        this.gpsFlecha = flecha == null ? "\u2191" : flecha;
        this.gpsDistancia = limpio(distancia);
        this.gpsVia = limpio(via);
        this.gpsCalle = limpio(calle);
        this.gpsTiempo = limpio(tiempo);
        this.gpsRestante = limpio(restante);
        this.gpsLlegada = limpio(llegada);
        this.gpsBateriaLlegada = bateriaLlegada;
        this.gpsProgreso = Math.max(0, Math.min(100, progreso));
        this.gpsCalculando = calculando;
    }

    private static String limpio(String s) {
        return s == null ? "" : s.trim();
    }

    public boolean gpsVisible() {
        return this.gpsVisible;
    }

    /* ------------------------------------------------------------ animación */

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        iniciar();
    }

    @Override
    protected void onDetachedFromWindow() {
        parar();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (visibility == 0) {
            iniciar();
        } else {
            parar();
        }
    }

    private void iniciar() {
        if (this.bucleActivo) {
            return;
        }
        this.bucleActivo = true;
        this.ultimoInstante = 0L;
        removeCallbacks(this.bucle);
        post(this.bucle);
    }

    private void parar() {
        this.bucleActivo = false;
        this.ultimoInstante = 0L;
        removeCallbacks(this.bucle);
    }

    /* --------------------------------------------------------------- táctil */

    @Override
    public boolean onTouchEvent(MotionEvent evento) {
        if (evento.getActionMasked() != MotionEvent.ACTION_UP) {
            return true;
        }
        float x = evento.getX();
        float y = evento.getY();
        if (gpsVisible && cajaCerrar.contains(x, y)) {
            if (oyente != null) {
                oyente.alCerrarGps();
            }
            return true;
        }
        if (gpsVisible && cajaGps.contains(x, y)) {
            if (oyente != null) {
                oyente.alTocarGps();
            }
            return true;
        }
        if (cajaVelocidad.contains(x, y)) {
            performClick();
            return true;
        }
        return false;
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    /* ---------------------------------------------------------------- dibujo */

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 1.0f || h <= 1.0f) {
            return;
        }
        int acento = Tema.colorAcento(getContext());
        dibujarFondo(canvas, w, h);
        dibujarCarretera(canvas, w, h, acento);
        float cocheAlto = dibujarCoche(canvas, w, h);
        dibujarBarraEstado(canvas, w, h, acento);
        dibujarVelocidad(canvas, w, h, acento, cocheAlto);
        if (gpsVisible) {
            dibujarFichaGps(canvas, w, h, acento);
        }
    }

    private void dibujarFondo(Canvas canvas, float w, float h) {
        if (fondo != null) {
            float escala = Math.max(w / fondo.getWidth(), h / fondo.getHeight());
            float ancho = fondo.getWidth() * escala;
            float alto = fondo.getHeight() * escala;
            float izq = (w - ancho) * 0.5f;
            float arr = (h - alto) * 0.5f;
            caja.set(izq, arr, izq + ancho, arr + alto);
            canvas.drawBitmap(fondo, null, caja, p);
        } else {
            p.setShader(new LinearGradient(0, 0, 0, h,
                    0xFF0B1524, 0xFF14202E, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, p);
            p.setShader(null);
        }
        /* Viñeta: hunde los bordes como en el cuadro del coche. */
        p.setShader(new LinearGradient(0, 0, 0, h,
                new int[]{0xCC000000, 0x00000000, 0x00000000, 0xE6000000},
                new float[]{0.0f, 0.22f, 0.72f, 1.0f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, p);
        p.setShader(null);
    }

    /** Horizonte y líneas de la calzada, curvando según la ruta si hay GPS. */
    private void dibujarCarretera(Canvas canvas, float w, float h, int acento) {
        float horizonte = h * 0.40f;
        float centro = w * 0.5f;
        /* La curvatura se suaviza aquí: la ruta cambia a saltos de 100 m. */
        float curva = gpsVisible ? actualizarCurva() : 0.0f;

        /* Asfalto: dos bordes que se juntan en el horizonte. */
        camino.reset();
        camino.moveTo(-w * 0.15f, h);
        camino.lineTo(centro + (curva * w * 0.10f) - (w * 0.02f), horizonte);
        camino.lineTo(centro + (curva * w * 0.10f) + (w * 0.02f), horizonte);
        camino.lineTo(w * 1.15f, h);
        camino.close();
        p.setShader(new LinearGradient(0, horizonte, 0, h, 0x22000000, 0x66000000, Shader.TileMode.CLAMP));
        canvas.drawPath(camino, p);
        p.setShader(null);

        /* Líneas discontinuas: las del centro del carril, con perspectiva. */
        for (int carril = -1; carril <= 1; carril += 2) {
            dibujarDiscontinuas(canvas, w, h, horizonte, centro, curva, carril);
        }
        /* Línea continua del arcén, muy tenue. */
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.BUTT);
        p.setColor(0x35E6EDF5);
        p.setStrokeWidth(Math.max(1.2f, w * 0.0016f));
        for (int lado = -1; lado <= 1; lado += 2) {
            camino.reset();
            camino.moveTo(centro + (lado * w * 0.42f), h);
            camino.lineTo(centro + (curva * w * 0.07f) + (lado * w * 0.045f), horizonte);
            canvas.drawPath(camino, p);
        }
        p.setAlpha(255);
    }

    private void dibujarDiscontinuas(Canvas canvas, float w, float h, float horizonte,
                                     float centro, float curva, int lado) {
        int pasos = 7;
        float fase = (distancia % 1.0f);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i < pasos; i++) {
            float t = (i + fase) / pasos;
            float t2 = t + (0.55f / pasos);
            if (t < 0.02f || t2 > 1.0f) {
                continue;
            }
            float x1 = lineaX(t, w, centro, curva, lado);
            float y1 = horizonte + ((h - horizonte) * potencia(t));
            float x2 = lineaX(t2, w, centro, curva, lado);
            float y2 = horizonte + ((h - horizonte) * potencia(t2));
            int alfa = (int) (28 + (110 * t));
            p.setColor(Color.argb(Math.min(150, alfa), 226, 233, 242));
            p.setStrokeWidth(Math.max(1.0f, w * 0.0015f * (0.4f + (1.8f * t))));
            canvas.drawLine(x1, y1, x2, y2, p);
        }
        p.setAlpha(255);
    }

    private static float potencia(float t) {
        return (float) Math.pow(Math.max(0.0f, Math.min(1.0f, t)), 2.05);
    }

    private float lineaX(float t, float w, float centro, float curva, int lado) {
        float separacion = w * 0.055f * (0.25f + t);
        float deriva = curva * w * 0.10f * (1.0f - t) * (1.0f - t);
        return centro + (lado * separacion) + deriva;
    }

    /** Dibuja el coche y devuelve su altura en píxeles. */
    private float dibujarCoche(Canvas canvas, float w, float h) {
        if (coche == null) {
            return 0.0f;
        }
        float alto = Math.min(h * 0.30f, w * 0.34f);
        float ancho = alto * coche.getWidth() / coche.getHeight();
        float base = h * 0.80f;
        float izq = (w - ancho) * 0.5f;
        float arr = base - alto;

        /* Sombra de contacto: ancla el coche al asfalto. */
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, arr, 0, base, 0x00000000, 0x99000000, Shader.TileMode.CLAMP));
        caja.set(izq + (ancho * 0.06f), base - (alto * 0.10f), izq + ancho - (ancho * 0.06f), base + (alto * 0.03f));
        canvas.drawOval(caja, p);
        p.setShader(null);

        caja.set(izq, arr, izq + ancho, base);
        canvas.drawBitmap(coche, null, caja, p);
        return base;
    }

    /** Barra superior del cuadro: HIGH · D · ECO · AUTO y el aviso de música. */
    private void dibujarBarraEstado(Canvas canvas, float w, float h, int acento) {
        float y = h * 0.085f;
        float tam = Math.min(h * 0.075f, w * 0.035f);
        texto.setTextSize(tam);
        texto.setTextAlign(Paint.Align.LEFT);
        texto.setColor(0xCCE9F1F8);
        canvas.drawText(modo, w * 0.055f, y, texto);

        /* Marcha, en blanco y grande, en el centro. */
        texto.setTextSize(tam * 1.35f);
        texto.setColor(BLANCO);
        texto.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(marcha, w * 0.23f, y, texto);

        /* ECO a la derecha, en verde, como en la foto. */
        texto.setTextSize(tam);
        texto.setColor(VERDE);
        canvas.drawText("ECO", w * 0.36f, y, texto);

        texto.setColor(0x99E9F1F8);
        texto.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(claro ? "DÍA" : "NOCHE", w - (w * 0.05f), y, texto);

        /* Subrayado fino de la barra. */
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.0f, h * 0.003f));
        p.setColor(0x33FFFFFF);
        canvas.drawLine(w * 0.03f, y + (tam * 0.55f), w * 0.97f, y + (tam * 0.55f), p);

        if (limiteKmh > 0) {
            float r = tam * 0.85f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1.8f, tam * 0.14f));
            p.setColor(ROJO);
            canvas.drawCircle(w - (w * 0.16f), y - (tam * 0.25f), r, p);
            texto.setTextAlign(Paint.Align.CENTER);
            texto.setColor(ROJO);
            texto.setTextSize(tam * 0.95f);
            canvas.drawText(String.valueOf(limiteKmh), w - (w * 0.16f), y - (tam * 0.25f) + (tam * 0.32f), texto);
        }
    }

    /** Velocidad dentro del cuadro y, debajo, batería y autonomía. */
    private void dibujarVelocidad(Canvas canvas, float w, float h, int acento, float baseCoche) {
        float cx = w * 0.5f;
        float cy = h * 0.53f;
        float radio = Math.min(h * 0.13f, w * 0.075f);

        cajaVelocidad.set(cx - (radio * 1.2f), cy - (radio * 1.3f), cx + (radio * 1.2f), cy + (radio * 1.1f));

        /* Aro de neón con el progreso de velocidad. */
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        float grosor = Math.max(3.0f, radio * 0.14f);
        p.setStrokeWidth(grosor);
        p.setColor(0x22FFFFFF);
        caja.set(cx - radio, cy - radio, cx + radio, cy + radio);
        canvas.drawArc(caja, 150.0f, 240.0f, false, p);
        float fraccion = Math.min(1.0f, Math.max(0.0f, velocidadKmh / 180.0f));
        p.setColor(acento);
        canvas.drawArc(caja, 150.0f, 240.0f * fraccion, false, p);

        /* Marcas cada 20 km/h. */
        p.setStrokeWidth(Math.max(1.0f, radio * 0.03f));
        p.setColor(0x55FFFFFF);
        for (int i = 0; i <= 9; i++) {
            double ang = Math.toRadians(150.0d + (24.0d * i));
            float r1 = radio + (grosor * 0.9f);
            float r2 = r1 + (radio * 0.10f);
            canvas.drawLine((float) (cx + (Math.cos(ang) * r1)), (float) (cy + (Math.sin(ang) * r1)),
                    (float) (cx + (Math.cos(ang) * r2)), (float) (cy + (Math.sin(ang) * r2)), p);
        }

        /* Número y unidad. */
        texto.setTextAlign(Paint.Align.CENTER);
        texto.setColor(BLANCO);
        texto.setTextSize(radio * 1.15f);
        canvas.drawText(String.valueOf(Math.round(velocidadKmh)), cx, cy + (radio * 0.30f), texto);
        texto.setTextSize(radio * 0.34f);
        texto.setColor(SUAVE);
        canvas.drawText(unidad, cx, cy + (radio * 0.72f), texto);

        /* Fila inferior: batería + autonomía, como en el cuadro del coche. */
        float y = baseCoche + (h * 0.055f);
        float tam = Math.min(h * 0.042f, w * 0.020f);
        texto.setTextSize(tam);
        texto.setTextAlign(Paint.Align.LEFT);
        if (!Float.isNaN(bateriaPct)) {
            texto.setColor(BLANCO);
            canvas.drawText(Math.round(bateriaPct) + " %", w * 0.10f, y, texto);
            /* Barrita de batería. */
            float ancho = w * 0.16f;
            float alto = tam * 0.34f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x33FFFFFF);
            caja.set(w * 0.10f, y + (tam * 0.35f), w * 0.10f + ancho, y + (tam * 0.35f) + alto);
            canvas.drawRoundRect(caja, alto * 0.5f, alto * 0.5f, p);
            p.setColor(bateriaPct < 20.0f ? ROJO : VERDE);
            caja.right = caja.left + (ancho * Math.max(0.02f, Math.min(1.0f, bateriaPct / 100.0f)));
            canvas.drawRoundRect(caja, alto * 0.5f, alto * 0.5f, p);
        }
        if (autonomia.length() > 0) {
            texto.setColor(BLANCO);
            texto.setTextAlign(Paint.Align.RIGHT);
            texto.setTextSize(tam * 1.5f);
            canvas.drawText(autonomia, w * 0.90f, y, texto);
        }
    }

    /* ------------------------------------------------------- ficha del GPS */

    private void dibujarFichaGps(Canvas canvas, float w, float h, int acento) {
        float ancho = Math.min(w * 0.52f, h * 0.92f);
        float alto = Math.min(h * 0.44f, ancho * 0.80f);
        float der = w - (w * 0.055f);
        float arr = h * 0.13f;
        cajaGps.set(der - ancho, arr, der, arr + alto);
        cajaCerrar.set(cajaGps.right - (alto * 0.22f), cajaGps.top + (alto * 0.05f),
                cajaGps.right - (alto * 0.05f), cajaGps.top + (alto * 0.22f));

        /* Cristal ahumado. */
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(cajaGps.left, cajaGps.top, cajaGps.left, cajaGps.bottom,
                0xE6141C26, 0xD90E141C, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(cajaGps, alto * 0.10f, alto * 0.10f, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.0f, alto * 0.008f));
        p.setColor(0x33FFFFFF);
        canvas.drawRoundRect(cajaGps, alto * 0.10f, alto * 0.10f, p);

        float izq = cajaGps.left + (alto * 0.09f);

        /* Flecha de maniobra dentro de un círculo. */
        float cx = izq + (alto * 0.19f);
        float cy = cajaGps.top + (alto * 0.40f);
        float radio = alto * 0.17f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x1F4FC3F7);
        canvas.drawCircle(cx, cy, radio, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.4f, radio * 0.10f));
        p.setColor(0x66FFFFFF);
        canvas.drawCircle(cx, cy, radio, p);
        texto.setTextAlign(Paint.Align.CENTER);
        texto.setColor(BLANCO);
        texto.setTextSize(radio * 1.15f);
        canvas.drawText(gpsFlecha, cx, cy + (radio * 0.42f), texto);

        /* Distancia grande. */
        float x = izq + (alto * 0.44f);
        texto.setTextAlign(Paint.Align.LEFT);
        if (gpsDistancia.length() > 0) {
            texto.setTextSize(alto * 0.20f);
            texto.setColor(BLANCO);
            canvas.drawText(gpsDistancia, x, cajaGps.top + (alto * 0.24f), texto);
        }

        /* Vía, en chapita azul. */
        if (gpsVia.length() > 0) {
            texto.setTextSize(alto * 0.075f);
            float anchoVia = texto.measureText(gpsVia) + (alto * 0.05f);
            caja.set(x, cajaGps.top + (alto * 0.30f), x + anchoVia, cajaGps.top + (alto * 0.41f));
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF1E6BD6);
            canvas.drawRoundRect(caja, alto * 0.02f, alto * 0.02f, p);
            texto.setColor(BLANCO);
            canvas.drawText(gpsVia, x + (alto * 0.025f), cajaGps.top + (alto * 0.383f), texto);
        }

        /* Destino / calle siguiente. */
        if (gpsCalle.length() > 0) {
            texto.setTextSize(alto * 0.085f);
            texto.setColor(0xFFE7EEF6);
            float maxAncho = cajaGps.right - x - (alto * 0.08f);
            canvas.drawText(recortar(gpsCalle, maxAncho), x, cajaGps.top + (alto * 0.50f), texto);
        }

        /* Separador y tira de datos. */
        float ySep = cajaGps.top + (alto * 0.575f);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.0f, alto * 0.004f));
        p.setColor(0x22FFFFFF);
        canvas.drawLine(izq, ySep, cajaGps.right - (alto * 0.07f), ySep, p);

        texto.setTextSize(alto * 0.088f);
        texto.setTextAlign(Paint.Align.LEFT);
        float yTira = cajaGps.top + (alto * 0.685f);
        if (gpsCalculando) {
            texto.setColor(0xFFB9C6D4);
            canvas.drawText("Calculando ruta…", izq, yTira, texto);
        } else {
            float cursor = izq;
            if (gpsTiempo.length() > 0) {
                texto.setColor(BLANCO);
                canvas.drawText(gpsTiempo, cursor, yTira, texto);
                cursor += texto.measureText(gpsTiempo) + (alto * 0.03f);
            }
            if (!Float.isNaN(gpsBateriaLlegada)) {
                String bat = Math.round(gpsBateriaLlegada) + " %";
                texto.setColor(gpsBateriaLlegada < 9.0f ? ROJO : VERDE);
                canvas.drawText(bat, cursor, yTira, texto);
            }
        }

        float yTira2 = cajaGps.top + (alto * 0.80f);
        texto.setTextSize(alto * 0.082f);
        texto.setColor(0xFFB9C6D4);
        String segunda = gpsRestante;
        if (gpsLlegada.length() > 0) {
            segunda = (segunda.length() > 0 ? segunda + " · " : "") + gpsLlegada;
        }
        if (segunda.length() > 0) {
            canvas.drawText(segunda, izq, yTira2, texto);
        }

        /* Barra de progreso de la ruta. */
        float yBarra = cajaGps.bottom - (alto * 0.065f);
        float anchoBarra = cajaGps.width() - (alto * 0.16f);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x33FFFFFF);
        caja.set(izq, yBarra, izq + anchoBarra, yBarra + (alto * 0.022f));
        canvas.drawRoundRect(caja, alto * 0.011f, alto * 0.011f, p);
        p.setColor(acento);
        caja.right = caja.left + (anchoBarra * (gpsProgreso / 100.0f));
        if (caja.right > caja.left) {
            canvas.drawRoundRect(caja, alto * 0.011f, alto * 0.011f, p);
        }

        /* La X de cerrar. */
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x33FFFFFF);
        canvas.drawCircle(cajaCerrar.centerX(), cajaCerrar.centerY(), cajaCerrar.width() * 0.5f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(2.0f, alto * 0.012f));
        p.setColor(0xFFEDF3F9);
        float r = cajaCerrar.width() * 0.16f;
        canvas.drawLine(cajaCerrar.centerX() - r, cajaCerrar.centerY() - r,
                cajaCerrar.centerX() + r, cajaCerrar.centerY() + r, p);
        canvas.drawLine(cajaCerrar.centerX() - r, cajaCerrar.centerY() + r,
                cajaCerrar.centerX() + r, cajaCerrar.centerY() - r, p);
        p.setAlpha(255);
    }

    private String recortar(String s, float ancho) {
        if (ancho <= 0.0f) {
            return "";
        }
        if (texto.measureText(s) <= ancho) {
            return s;
        }
        String recorte = s;
        while (recorte.length() > 1 && texto.measureText(recorte + "…") > ancho) {
            recorte = recorte.substring(0, recorte.length() - 1);
        }
        return recorte + "…";
    }

    /* Curvatura suavizada que viene de la ruta (0 = recta). */
    private float curvaSuave;

    /* Destino (curvatura que llega de la ruta, -1 izquierda … +1 derecha). */
    private float curvaObjetivo;

    /** La llama MainActivity con la curvatura que calcula la navegación. */
    public void setCurva(float objetivo) {
        this.curvaObjetivo = Math.max(-1.0f, Math.min(1.0f, objetivo));
    }

    /** Curvatura suavizada (para que la carretera no tiemble al cambiar de tramo). */
    private float actualizarCurva() {
        this.curvaSuave += (this.curvaObjetivo - this.curvaSuave) * 0.06f;
        if (Math.abs(this.curvaSuave) < 0.003f) {
            this.curvaSuave = 0.0f;
        }
        return this.curvaSuave;
    }

    /** Texto de la señal GPS: "OK", "…" o vacío (sin datos todavía). */
    public void ubicacion(Location location) {
        postInvalidateOnAnimation();
    }

    /* Formato de hora de llegada "15:04". */
    static String horaCorta(long milisegundos) {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTimeInMillis(milisegundos);
        return String.format(Locale.getDefault(), "%02d:%02d",
                Integer.valueOf(cal.get(java.util.Calendar.HOUR_OF_DAY)),
                Integer.valueOf(cal.get(java.util.Calendar.MINUTE)));
    }
}
