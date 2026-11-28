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
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

/**
 * v175 · Cuadro pequeño «cluster» incrustado en la pantalla de inicio.
 *
 * Es la escena del salpicadero en miniatura: carretera de noche con el coche
 * blanco en su carril, las líneas de la calzada moviéndose con la velocidad y,
 * encima, la ficha del GPS minimizado (flecha, distancia, vía, ETA y batería al
 * llegar). Se dibuja a cualquier tamaño y mantiene su proporción 16:9.
 */
public class CuadroClusterView extends View {

    private static final long INTERVALO_MS = 40;
    private static final float PROPORCION = 16.0f / 9.0f;

    private static final int AZUL = 0xFF5AB4F0;
    private static final int VERDE = 0xFF5CE07A;
    private static final int BLANCO = 0xFFF2F6FA;
    private static final int SUAVE = 0xFF9FB0C4;
    private static final int ROJO = 0xFFFF5C5C;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path camino = new Path();
    private final RectF caja = new RectF();

    private Bitmap escena;
    private Bitmap coche;

    private final Runnable bucle;
    private boolean activo;
    private long ultimo;
    private float distancia;
    /* v176: vida del coche — muelle de la suspensión, balanceo y freno. */
    private float bote;
    private float velocidadBote;
    private float balanceo;
    private float velocidadBalanceo;
    private float freno;
    /* Reloj de la animación (segundos), para las ondas del balanceo. */
    private float relojAnim;
    private float velocidadAnterior;
    private final java.util.Random azar = new java.util.Random();

    private float velocidadKmh;
    private String unidad = "km/h";
    private int acento = AZUL;
    private int limiteKmh = -1;
    private float bateriaPct = Float.NaN;
    private String marcha = "D";
    private String modo = "ECO";
    private String autonomia = "";

    /* Ficha del GPS. */
    private boolean gps;
    /* v178: menú de la derecha (sin GPS, el hueco se aprovecha en accesos). */
    private String menuA = "";
    private String menuB = "";
    private String menuC = "";
    private java.util.List<String> iconosMenu = new java.util.ArrayList<>();
    private final RectF cajaMenu = new RectF();
    private String flecha = "\u2191";
    private String distanciaTxt = "";
    private String via = "";
    private String destino = "";
    private String tiempo = "";
    private String restante = "";
    private String llegada = "";
    private float bateriaLlegada = Float.NaN;
    private int progreso;
    private boolean calculando;
    private float curvaObjetivo;
    private float curvaSuave;

    private final RectF cajaCerrar = new RectF();

    public interface Oyente {
        void alTocar();

        void alCerrarGps();
    }

    private Oyente oyente;

    public CuadroClusterView(Context context) {
        this(context, null);
    }

    public CuadroClusterView(Context context, AttributeSet attrs) {
        super(context, attrs);
        this.bucle = new Runnable() {
            @Override
            public void run() {
                if (!activo) {
                    return;
                }
                long ahora = SystemClock.uptimeMillis();
                if (ultimo > 0L) {
                    float dt = Math.min(0.12f, (ahora - ultimo) / 1000.0f);
                    /* La calzada corre siempre; más deprisa cuanto más rápido vas. */
                    float ritmo = 0.35f + Math.min(2.0f, velocidadKmh / 90.0f);
                    distancia += ritmo * 0.55f * dt * 6.0f;
                    actualizarFisica(dt);
                }
                ultimo = ahora;
                postInvalidateOnAnimation();
                postDelayed(this, INTERVALO_MS);
            }
        };
        preparar();
    }

    private void preparar() {
        setBackgroundColor(Color.TRANSPARENT);
        this.coche = cargar(R.drawable.coche_blanco_noche);
        this.escena = cargar(R.drawable.cuadro_escena_noche);
        this.t.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        setContentDescription("Cuadro del coche: carretera, velocidad y navegación");
        setClickable(true);
        setFocusable(true);
    }

    private Bitmap cargar(int recurso) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            int escala = 1;
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeResource(getResources(), recurso, o);
            while (true) {
                int siguiente = escala * 2;
                if (o.outWidth / siguiente < 620) {
                    o.inJustDecodeBounds = false;
                    o.inSampleSize = escala;
                    return BitmapFactory.decodeResource(getResources(), recurso, o);
                }
                escala = siguiente;
            }
        } catch (Throwable ignorado) {
            return null;
        }
    }

    /* ------------------------------------------------------------------ API */

    public void setOyente(Oyente o) {
        this.oyente = o;
    }

    public void setVelocidad(float kmh, String unidad) {
        this.velocidadKmh = kmh;
        if (unidad != null && unidad.length() > 0) {
            this.unidad = unidad;
        }
    }

    public void setAcento(int color) {
        this.acento = color;
    }

    public void setLimite(int limiteKmh) {
        this.limiteKmh = limiteKmh;
    }

    public void setMarcha(String marcha, String modo) {
        this.marcha = limpio(marcha).length() > 0 ? limpio(marcha) : "D";
        this.modo = limpio(modo).length() > 0 ? limpio(modo) : "ECO";
    }

    public void setBateria(float pct, String autonomia) {
        this.bateriaPct = pct;
        this.autonomia = autonomia == null ? "" : autonomia;
    }

    public void setGps(boolean visible, String flecha, String distancia, String via,
                       String destino, String tiempo, String restante, String llegada,
                       float bateriaLlegada, int progreso, boolean calculando) {
        this.gps = visible;
        this.flecha = flecha == null ? "\u2191" : flecha;
        this.distanciaTxt = limpio(distancia);
        this.via = limpio(via);
        this.destino = limpio(destino);
        this.tiempo = limpio(tiempo);
        this.restante = limpio(restante);
        this.llegada = limpio(llegada);
        this.bateriaLlegada = bateriaLlegada;
        this.progreso = Math.max(0, Math.min(100, progreso));
        this.calculando = calculando;
    }

    private static String limpio(String s) {
        return s == null ? "" : s.trim();
    }

    /** Tres accesos directos que se pintan a la derecha cuando no hay GPS. */
    public void setMenu(String a, String b, String c, java.util.List<String> iconos) {
        this.menuA = limpio(a);
        this.menuB = limpio(b);
        this.menuC = limpio(c);
        this.iconosMenu = iconos == null ? new java.util.ArrayList<String>() : iconos;
    }

    public void setCurva(float objetivo) {
        this.curvaObjetivo = Math.max(-1.0f, Math.min(1.0f, objetivo));
    }

    public boolean gpsVisible() {
        return this.gps;
    }

    /* ------------------------------------------------------------ animación */

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        arrancar();
    }

    @Override
    protected void onDetachedFromWindow() {
        parar();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onVisibilityChanged(View v, int visibilidad) {
        super.onVisibilityChanged(v, visibilidad);
        if (visibilidad == 0) {
            arrancar();
        } else {
            parar();
        }
    }

    private void arrancar() {
        if (activo) {
            return;
        }
        activo = true;
        ultimo = 0L;
        removeCallbacks(bucle);
        post(bucle);
    }

    private void parar() {
        activo = false;
        ultimo = 0L;
        removeCallbacks(bucle);
    }

    /* --------------------------------------------------------------- medida */

    @Override
    protected void onMeasure(int ancho, int alto) {
        int w = MeasureSpec.getSize(ancho);
        int modo = MeasureSpec.getMode(ancho);
        int altura = modo == MeasureSpec.UNSPECIFIED ? Math.round(w / PROPORCION) : MeasureSpec.getSize(alto);
        if (altura <= 0) {
            altura = Math.round(w / PROPORCION);
        }
        setMeasuredDimension(w, altura);
    }

    /* --------------------------------------------------------------- táctil */

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() != MotionEvent.ACTION_UP) {
            return true;
        }
        if (gps && cajaCerrar.contains(e.getX(), e.getY())) {
            if (oyente != null) {
                oyente.alCerrarGps();
            }
            return true;
        }
        if (oyente != null) {
            oyente.alTocar();
        }
        return true;
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    /* --------------------------------------------------------------- dibujo */

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w < 2.0f || h < 2.0f) {
            return;
        }
        if (this.curvaSuave == 0.0f && this.curvaObjetivo != 0.0f) {
            this.curvaSuave = this.curvaObjetivo * 0.5f;
        }
        this.curvaSuave += (this.curvaObjetivo - this.curvaSuave) * 0.06f;

        dibujarEscena(canvas, w, h);
        dibujarCalzada(canvas, w, h);
        dibujarCoche(canvas, w, h);
        dibujarVelocidad(canvas, w, h);
        if (gps) {
            dibujarGps(canvas, w, h);
        } else {
            dibujarMenu(canvas, w, h);
        }
    }

    private void dibujarEscena(Canvas canvas, float w, float h) {
        if (escena != null) {
            float e = Math.max(w / escena.getWidth(), h / escena.getHeight());
            float ancho = escena.getWidth() * e;
            float alto = escena.getHeight() * e;
            caja.set((w - ancho) * 0.5f, (h - alto) * 0.5f, (w + ancho) * 0.5f, (h + alto) * 0.5f);
            canvas.drawBitmap(escena, null, caja, p);
        } else {
            p.setShader(new LinearGradient(0, 0, 0, h, 0xFF060A12, 0xFF141E2B, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, p);
            p.setShader(null);
        }
        /* Oscurecer para que el texto se lea y hundir los bordes. */
        p.setShader(new LinearGradient(0, 0, 0, h,
                new int[]{0xD9000000, 0x33000000, 0x33000000, 0xCC000000},
                new float[]{0.0f, 0.26f, 0.60f, 1.0f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, p);
        p.setShader(null);
    }

    /** Líneas discontinuas del carril, con perspectiva y curvatura de la ruta. */
    private void dibujarCalzada(Canvas canvas, float w, float h) {
        float horizonte = h * 0.44f;
        float centro = w * 0.5f;
        int pasos = 8;
        float fase = distancia % 1.0f;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        for (int lado = -1; lado <= 1; lado += 2) {
            for (int i = 0; i < pasos; i++) {
                float a = (i + fase) / pasos;
                float b = a + (0.5f / pasos);
                if (a < 0.03f || b > 1.0f) {
                    continue;
                }
                float x1 = xCarril(a, w, centro, lado);
                float y1 = horizonte + ((h - horizonte) * potencia(a));
                float x2 = xCarril(b, w, centro, lado);
                float y2 = horizonte + ((h - horizonte) * potencia(b));
                p.setColor(Color.argb((int) Math.min(190, 30 + (150 * a)), 228, 235, 244));
                p.setStrokeWidth(Math.max(1.0f, h * 0.006f * (0.35f + (1.6f * a))));
                canvas.drawLine(x1, y1, x2, y2, p);
            }
        }
        p.setAlpha(255);
    }

    private float xCarril(float t, float w, float centro, int lado) {
        float separacion = w * 0.085f * (0.18f + t);
        float deriva = curvaSuave * w * 0.16f * (1.0f - t) * (1.0f - t);
        return centro + (lado * separacion) + deriva;
    }

    private static float potencia(float t) {
        return (float) Math.pow(Math.max(0.0f, Math.min(1.0f, t)), 2.1);
    }

    /* v176: el coche va «vivo»: la carretera lo bota, se balancea y las luces
       de freno se encienden al levantar el pie. Muelles reales, no un vaivén
       sinusoidal, para que parezca que lleva suspensión. */
    private void actualizarFisica(float dt) {
        if (dt <= 0.0f) {
            return;
        }
        float velocidad = Math.max(0.0f, Math.min(160.0f, velocidadKmh));
        float intensidad = velocidad / 120.0f;

        /* Deceleración: si baja la velocidad, se enciende el freno. */
        float delta = this.velocidadAnterior - velocidad;
        this.velocidadAnterior = velocidad;
        float frenoObjetivo = 0.0f;
        if (delta > 1.5f) {
            frenoObjetivo = 1.0f;
        } else if (velocidad < 1.0f) {
            frenoObjetivo = 0.35f;
        }
        this.freno += (frenoObjetivo - this.freno) * Math.min(1.0f, dt * 9.0f);

        /* Muelle vertical: la calzada empuja el coche y el muelle lo devuelve. */
        float rigidez = 55.0f;
        float amortiguacion = 7.0f;
        float bache = (float) (Math.sin(relojAnim * 9.0d) * 0.30d) * (0.15f + intensidad);
        float empuje = (float) (azar.nextGaussian() * 1.10f * (0.25f + intensidad)) + bache;
        this.velocidadBote += ((-rigidez * this.bote) - (amortiguacion * this.velocidadBote) + empuje) * dt;
        this.bote += this.velocidadBote * dt;
        if (this.bote > 1.0f) {
            this.bote = 1.0f;
            this.velocidadBote = 0.0f;
        } else if (this.bote < -1.0f) {
            this.bote = -1.0f;
            this.velocidadBote = 0.0f;
        }

        /* Balanceo lateral: la carrocería nunca va recta del todo. Dos ondas
           lentas desfasadas (siempre presentes) más los baches del asfalto. */
        relojAnim += dt;
        float onda = (float) (Math.sin(relojAnim * 1.35d) * 0.55d) + (float) (Math.sin(relojAnim * 0.47d + 1.7d) * 0.35d);
        float rigidezB = 30.0f;
        float amortiguacionB = 5.0f;
        float empujeB = (float) (azar.nextGaussian() * 0.9f * (0.2f + intensidad));
        this.velocidadBalanceo += (((rigidezB * onda) - (rigidezB * this.balanceo))
                - (amortiguacionB * this.velocidadBalanceo) + empujeB) * dt;
        this.balanceo += this.velocidadBalanceo * dt;
        if (this.balanceo > 1.0f) {
            this.balanceo = 1.0f;
        } else if (this.balanceo < -1.0f) {
            this.balanceo = -1.0f;
        }
    }

    private void dibujarCoche(Canvas canvas, float w, float h) {
        if (coche == null) {
            return;
        }
        float alto = h * 0.40f;
        float ancho = alto * coche.getWidth() / coche.getHeight();
        /* La suspensión solo mueve unos píxeles: lo justo para notarse. */
        float desplazamiento = this.bote * h * 0.022f;
        float base = h * 0.885f + desplazamiento;
        float centro = (w * 0.5f) + (this.balanceo * w * 0.022f);
        float izq = centro - (ancho * 0.5f);
        float arr = base - alto;

        /* Sombra de contacto: se estira cuando el coche sube (luz bajo el coche). */
        float separacion = Math.max(0.0f, -desplazamiento) / (h * 0.022f);
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, arr, 0, base, 0x00000000, 0xB3000000, Shader.TileMode.CLAMP));
        caja.set(izq + (ancho * 0.10f),
                base - (alto * 0.14f),
                izq + ancho - (ancho * 0.10f),
                base + (alto * 0.02f) + (separacion * h * 0.01f));
        canvas.drawOval(caja, p);
        p.setShader(null);

        /* Luz roja del freno reflejada en el asfalto. */
        if (this.freno > 0.02f) {
            p.setShader(new LinearGradient(0, base - (alto * 0.30f), 0, base + (alto * 0.10f),
                    Color.argb((int) (150 * this.freno), 255, 40, 40),
                    Color.argb(0, 255, 40, 40), Shader.TileMode.CLAMP));
            caja.set(izq + (ancho * 0.14f), base - (alto * 0.34f),
                    izq + ancho - (ancho * 0.14f), base + (alto * 0.12f));
            canvas.drawOval(caja, p);
            p.setShader(null);
        }

        /* Rotación mínima del balanceo sobre el punto de apoyo. */
        canvas.save();
        canvas.rotate(this.balanceo * 2.2f, centro, base);
        caja.set(izq, arr, izq + ancho, base);
        canvas.drawBitmap(coche, null, caja, p);
        canvas.restore();

        /* Estela roja de las luces de freno encima del sprite. */
        if (this.freno > 0.02f) {
            float yLuces = arr + (alto * 0.30f);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(Color.argb((int) (210 * this.freno), 255, 74, 74));
            p.setStrokeWidth(Math.max(1.0f, alto * 0.018f));
            canvas.drawLine(izq + (ancho * 0.22f), yLuces, izq + ancho - (ancho * 0.22f), yLuces, p);
        }
        p.setAlpha(255);
    }

    private void dibujarVelocidad(Canvas canvas, float w, float h) {
        float x = w * 0.055f;
        float y = h * 0.20f;
        t.setTextAlign(Paint.Align.LEFT);
        t.setColor(BLANCO);
        t.setTextSize(h * 0.22f);
        canvas.drawText(String.valueOf(Math.round(velocidadKmh)), x, y, t);
        float anchoNum = t.measureText(String.valueOf(Math.round(velocidadKmh)));
        t.setTextSize(h * 0.085f);
        t.setColor(SUAVE);
        canvas.drawText(unidad, x + anchoNum + (w * 0.012f), y, t);

        /* v178: junto al velocímetro, la marcha y el modo (D · ECO/HIGH). */
        float cxChip = x + anchoNum + (w * 0.05f);
        float altoChip = h * 0.15f;
        float yChip = y - altoChip + (h * 0.012f);
        float anchoMarcha = (altoChip * 0.78f);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xCC0E1620);
        caja.set(cxChip, yChip, cxChip + anchoMarcha, yChip + altoChip);
        canvas.drawRoundRect(caja, altoChip * 0.22f, altoChip * 0.22f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.0f, h * 0.004f));
        p.setColor(0x55FFFFFF);
        canvas.drawRoundRect(caja, altoChip * 0.22f, altoChip * 0.22f, p);
        t.setTextAlign(Paint.Align.CENTER);
        t.setTextSize(altoChip * 0.62f);
        t.setColor(BLANCO);
        canvas.drawText(marcha, caja.centerX(), caja.centerY() + (altoChip * 0.22f), t);

        float xModo = caja.right + (w * 0.012f);
        t.setTextSize(altoChip * 0.44f);
        float anchoModo = t.measureText(modo) + (altoChip * 0.44f);
        caja.set(xModo, yChip, xModo + anchoModo, yChip + altoChip);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xCC0E1620);
        canvas.drawRoundRect(caja, altoChip * 0.22f, altoChip * 0.22f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setColor("ECO".equalsIgnoreCase(modo) ? 0x885CE07A : 0x885AB4F0);
        canvas.drawRoundRect(caja, altoChip * 0.22f, altoChip * 0.22f, p);
        t.setColor("ECO".equalsIgnoreCase(modo) ? VERDE : AZUL);
        canvas.drawText(modo, caja.centerX(), caja.centerY() + (altoChip * 0.16f), t);
        t.setTextAlign(Paint.Align.LEFT);

        /* Batería y autonomía, en una línea fina debajo. */
        t.setTextSize(h * 0.075f);
        t.setColor(0xFFD5DEE8);
        String bateria = Float.isNaN(bateriaPct) ? "" : Math.round(bateriaPct) + " %";
        String linea = bateria;
        if (autonomia.length() > 0) {
            linea = (linea.length() > 0 ? linea + "   " : "") + autonomia;
        }
        if (linea.length() > 0) {
            canvas.drawText(linea, x, y + (h * 0.13f), t);
        }

        /* Chip del límite, abajo a la derecha. */
        if (limiteKmh > 0) {
            float r = h * 0.085f;
            float cx = w - (w * 0.06f) - r;
            float cy = h - (h * 0.10f) - r;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1.6f, r * 0.18f));
            p.setColor(ROJO);
            canvas.drawCircle(cx, cy, r, p);
            t.setTextAlign(Paint.Align.CENTER);
            t.setColor(ROJO);
            t.setTextSize(r * 1.05f);
            canvas.drawText(String.valueOf(limiteKmh), cx, cy + (r * 0.36f), t);
        }
    }

    /* ---------------------------------------------------------- ficha del GPS */

    /* v178: sin destino, a la derecha del cuadro van tres accesos directos
       (icono + nombre) para que el hueco no quede vacío. */
    private void dibujarMenu(Canvas canvas, float w, float h) {
        String[] nombres = {menuA, menuB, menuC};
        boolean hay = false;
        for (String n : nombres) {
            if (n.length() > 0) {
                hay = true;
                break;
            }
        }
        if (!hay) {
            return;
        }
        float ancho = w * 0.34f;
        float izq = w - ancho - (w * 0.035f);
        float arriba = h * 0.10f;
        float alto = h * 0.80f;
        cajaMenu.set(izq, arriba, izq + ancho, arriba + alto);

        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(izq, arriba, izq, arriba + alto, 0x99121A24, 0xCC0B1017, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(cajaMenu, h * 0.05f, h * 0.05f, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.0f, h * 0.004f));
        p.setColor(0x334FC3F7);
        canvas.drawRoundRect(cajaMenu, h * 0.05f, h * 0.05f, p);

        float altoCelda = alto / 3.0f;
        for (int i = 0; i < 3; i++) {
            if (nombres[i].length() == 0) {
                continue;
            }
            float cy = arriba + (altoCelda * i) + (altoCelda * 0.5f);
            if (i > 0) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Math.max(1.0f, h * 0.003f));
                p.setColor(0x1FFFFFFF);
                canvas.drawLine(izq + (ancho * 0.12f), arriba + (altoCelda * i),
                        izq + ancho - (ancho * 0.12f), arriba + (altoCelda * i), p);
            }
            String icono = i < iconosMenu.size() ? iconosMenu.get(i) : "";
            float x = izq + (ancho * 0.12f);
            if (icono.length() > 0) {
                t.setTextAlign(Paint.Align.CENTER);
                t.setTextSize(altoCelda * 0.30f);
                t.setColor(acento);
                canvas.drawText(icono, x + (altoCelda * 0.10f), cy + (altoCelda * 0.10f), t);
                x += altoCelda * 0.30f;
            }
            t.setTextAlign(Paint.Align.LEFT);
            t.setTextSize(altoCelda * 0.17f);
            t.setColor(BLANCO);
            canvas.drawText(recortar(nombres[i], (cajaMenu.right - x) - (ancho * 0.10f)), x, cy + (altoCelda * 0.06f), t);
        }
        p.setAlpha(255);
    }

    private void dibujarGps(Canvas canvas, float w, float h) {
        float ancho = w * 0.56f;
        float alto = h * 0.30f;
        float izq = w - ancho - (w * 0.045f);
        float arr = h * 0.05f;
        caja.set(izq, arr, izq + ancho, arr + alto);
        cajaCerrar.set(izq + ancho - (alto * 0.30f), arr + (alto * 0.06f), izq + ancho - (alto * 0.06f), arr + (alto * 0.30f));

        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(izq, arr, izq, arr + alto, 0xF2131B25, 0xE00D1319, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(caja, alto * 0.16f, alto * 0.16f, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.0f, alto * 0.014f));
        p.setColor(0x40FFFFFF);
        canvas.drawRoundRect(caja, alto * 0.16f, alto * 0.16f, p);

        float x = izq + (alto * 0.16f);
        float cx = x + (alto * 0.20f);
        float cy = arr + (alto * 0.50f);
        float r = alto * 0.16f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x264FC3F7);
        canvas.drawCircle(cx, cy, r, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.2f, r * 0.10f));
        p.setColor(0x66FFFFFF);
        canvas.drawCircle(cx, cy, r, p);
        t.setTextAlign(Paint.Align.CENTER);
        t.setColor(BLANCO);
        t.setTextSize(r * 1.25f);
        canvas.drawText(flecha, cx, cy + (r * 0.45f), t);

        float tx = x + (alto * 0.46f);
        t.setTextAlign(Paint.Align.LEFT);
        float maxAncho = caja.right - tx - (alto * 0.34f);
        if (calculando) {
            t.setTextSize(alto * 0.20f);
            t.setColor(0xFFB9C6D4);
            canvas.drawText("Calculando…", tx, arr + (alto * 0.30f), t);
        } else if (distanciaTxt.length() > 0) {
            t.setTextSize(alto * 0.26f);
            t.setColor(BLANCO);
            canvas.drawText(distanciaTxt, tx, arr + (alto * 0.30f), t);
        }

        /* Chapa de la vía + destino. */
        float yVia = arr + (alto * 0.40f);
        if (via.length() > 0) {
            t.setTextSize(alto * 0.115f);
            float anchoVia = Math.min(maxAncho, t.measureText(via) + (alto * 0.10f));
            caja.set(tx, yVia, tx + anchoVia, yVia + (alto * 0.17f));
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF1E6BD6);
            canvas.drawRoundRect(caja, alto * 0.03f, alto * 0.03f, p);
            t.setColor(BLANCO);
            canvas.drawText(via, tx + (alto * 0.05f), yVia + (alto * 0.132f), t);
        }
        if (destino.length() > 0) {
            t.setTextSize(alto * 0.115f);
            t.setColor(0xFFDCE6F0);
            canvas.drawText(recortar(destino, maxAncho), tx, arr + (alto * 0.74f), t);
        }

        /* Separador y línea de datos: tiempo · % al llegar, y km · hora. */
        float ySep = arr + (alto * 0.80f);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.0f, alto * 0.008f));
        p.setColor(0x26FFFFFF);
        canvas.drawLine(x, ySep, caja.right - (alto * 0.14f), ySep, p);

        t.setTextSize(alto * 0.12f);
        float cursor = x;
        float yDatos = arr + (alto * 1.02f);
        if (tiempo.length() > 0) {
            t.setColor(BLANCO);
            canvas.drawText(tiempo, cursor, yDatos, t);
            cursor += t.measureText(tiempo) + (alto * 0.08f);
        }
        if (!Float.isNaN(bateriaLlegada)) {
            String bat = Math.round(bateriaLlegada) + " %";
            t.setColor(bateriaLlegada < 9.0f ? ROJO : VERDE);
            canvas.drawText(bat, cursor, yDatos, t);
        }
        String segunda = restante;
        if (llegada.length() > 0) {
            segunda = (segunda.length() > 0 ? segunda + " · " : "") + llegada;
        }
        if (segunda.length() > 0) {
            t.setTextSize(alto * 0.11f);
            t.setColor(0xFF9FB0C4);
            canvas.drawText(segunda, x, arr + (alto * 1.22f), t);
        }

        /* Barra de progreso de la ruta. */
        float yBarra = caja.bottom - (alto * 0.09f);
        float anchoBarra = caja.width() - (alto * 0.32f);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x33FFFFFF);
        caja.set(x, yBarra, x + anchoBarra, yBarra + (alto * 0.035f));
        canvas.drawRoundRect(caja, alto * 0.02f, alto * 0.02f, p);
        p.setColor(acento);
        caja.right = caja.left + (anchoBarra * (progreso / 100.0f));
        if (caja.right > caja.left) {
            canvas.drawRoundRect(caja, alto * 0.02f, alto * 0.02f, p);
        }

        /* X para descartar el GPS minimizado. */
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x33FFFFFF);
        canvas.drawCircle(cajaCerrar.centerX(), cajaCerrar.centerY(), cajaCerrar.width() * 0.5f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.4f, alto * 0.018f));
        p.setColor(0xFFEDF3F9);
        float q = cajaCerrar.width() * 0.16f;
        canvas.drawLine(cajaCerrar.centerX() - q, cajaCerrar.centerY() - q,
                cajaCerrar.centerX() + q, cajaCerrar.centerY() + q, p);
        canvas.drawLine(cajaCerrar.centerX() - q, cajaCerrar.centerY() + q,
                cajaCerrar.centerX() + q, cajaCerrar.centerY() - q, p);
        p.setAlpha(255);
    }

    private String recortar(String s, float ancho) {
        if (ancho <= 0.0f) {
            return "";
        }
        if (t.measureText(s) <= ancho) {
            return s;
        }
        String r = s;
        while (r.length() > 1 && t.measureText(r + "…") > ancho) {
            r = r.substring(0, r.length() - 1);
        }
        return r + "…";
    }

    /** Hora corta "15:04" para la llegada. */
    static String horaCorta(long milisegundos) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(milisegundos);
        return String.format(java.util.Locale.getDefault(), "%02d:%02d",
                Integer.valueOf(c.get(java.util.Calendar.HOUR_OF_DAY)),
                Integer.valueOf(c.get(java.util.Calendar.MINUTE)));
    }
}
