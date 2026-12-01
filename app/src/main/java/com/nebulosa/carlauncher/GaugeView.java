package com.nebulosa.carlauncher;

import android.content.Context;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import java.util.Locale;

/**
 * v130: velocímetro detallado (bisel metálico, halo, escala y aguja), con cinco
 * estilos elegibles. La API pública no cambia respecto a v128/v129.
 */
public class GaugeView extends View {

    public static final int ESTADO_NORMAL = 0;
    public static final int ESTADO_ECO = 1;
    public static final int ESTADO_SPORT = 2;
    public static final int ESTADO_REGEN = 3;

    public static final int ESTILO_CLUSTER = 0;
    public static final int ESTILO_LINEAL = 1;
    public static final int ESTILO_SOBRIO = 2;
    public static final int ESTILO_ANALOGICO = 3;
    public static final int ESTILO_COMPACTO = 4;
    /* v137: cluster ancho con alas laterales (diseño de SpeedGaugeView). */
    public static final int ESTILO_ALAS = 5;

    private float minimo;
    private float maximo;
    private float zonaRoja;
    private float valor;
    private String textoValor = "0";
    private String unidad = "";
    private String etiqueta = "";
    private int colorAcento;
    private int decimales;
    private boolean zonasVelocidad;
    private int estado;
    private int estilo = ESTILO_CLUSTER;
    private String alaIzqTitulo = "";
    private String alaIzqValor = "";
    private String alaIzqExtra = "";
    private String alaDerTitulo = "";
    private String alaDerValor = "";
    private String alaDerExtra = "";

    private final Paint arcoFondo = new Paint(1);
    private final Paint arcoValor = new Paint(1);
    private final Paint halo = new Paint(1);
    private final Paint marcas = new Paint(1);
    private final Paint textoGrande = new Paint(1);
    private final Paint textoPequeno = new Paint(1);
    private final Paint textoZona = new Paint(1);
    private final Paint relleno = new Paint(1);
    private final Paint bisel = new Paint(1);
    private final Path camino = new Path();
    private final RectF rect = new RectF();
    private int colorTextoGrande = -1;
    private int colorTextoPequeno = -4607015;

    public GaugeView(Context context) {
        super(context);
        init();
    }

    public GaugeView(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
        init();
    }

    private void init() {
        this.minimo = 0.0f;
        this.maximo = 240.0f;
        this.zonaRoja = Float.NaN;
        this.colorAcento = -9508865;
        try {
            /* El halo difuminado necesita dibujo por software en este lienzo. */
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        } catch (Throwable ignorado) {
            // sin halo, pero se pinta igual
        }
        this.arcoFondo.setStyle(Paint.Style.STROKE);
        this.arcoFondo.setStrokeCap(Paint.Cap.ROUND);
        this.arcoFondo.setColor(0x2AFFFFFF);
        this.arcoValor.setStyle(Paint.Style.STROKE);
        this.arcoValor.setStrokeCap(Paint.Cap.ROUND);
        this.halo.setStyle(Paint.Style.STROKE);
        this.halo.setStrokeCap(Paint.Cap.ROUND);
        this.marcas.setStyle(Paint.Style.STROKE);
        this.bisel.setStyle(Paint.Style.STROKE);
        this.relleno.setStyle(Paint.Style.FILL);
        this.textoGrande.setColor(-1);
        this.textoGrande.setTextAlign(Paint.Align.CENTER);
        this.textoGrande.setFakeBoldText(true);
        this.textoPequeno.setColor(-4607015);
        this.textoPequeno.setTextAlign(Paint.Align.CENTER);
        this.textoZona.setTextAlign(Paint.Align.CENTER);
        this.textoZona.setFakeBoldText(true);
    }

    /* --------------------------------------------------------------- API */

    public void setZonasVelocidad(boolean z) {
        this.zonasVelocidad = z;
        invalidate();
    }

    public void setRango(float f, float f2, float f3) {
        this.minimo = f;
        this.maximo = f2;
        this.zonaRoja = f3;
        invalidate();
    }

    public void setValor(float f) {
        this.valor = f;
        this.textoValor = formatear(f);
        invalidate();
    }

    public void setValorTexto(String str) {
        this.textoValor = str;
        invalidate();
    }

    public void setEtiqueta(String str, String str2, int i) {
        this.etiqueta = str;
        this.unidad = str2;
        this.decimales = i;
        this.textoValor = formatear(this.valor);
        invalidate();
    }

    public void setColorAcento(int i) {
        this.colorAcento = i;
        invalidate();
    }

    public void setColoresTexto(int i, int i2) {
        this.colorTextoGrande = i;
        this.colorTextoPequeno = i2;
        this.textoGrande.setColor(i);
        this.textoPequeno.setColor(i2);
        this.marcas.setColor(i == -15458261 ? 0x66FFFFFF : 0x99FFFFFF);
        this.arcoFondo.setColor(i == -15458261 ? 0x33000000 : 0x2AFFFFFF);
        invalidate();
    }

    public void setEstado(int i) {
        this.estado = i;
        invalidate();
    }

    public int estado() {
        return this.estado;
    }

    public void setEstilo(int i) {
        this.estilo = Math.max(0, Math.min(ESTILO_ALAS, i));
        invalidate();
    }

    public int estilo() {
        return this.estilo;
    }

    /** Datos de las dos alas del cluster ancho. Cadena vacía = línea que no se pinta. */
    public void setAlas(String izqTitulo, String izqValor, String izqExtra,
                        String derTitulo, String derValor, String derExtra) {
        this.alaIzqTitulo = limpio(izqTitulo);
        this.alaIzqValor = limpio(izqValor);
        this.alaIzqExtra = limpio(izqExtra);
        this.alaDerTitulo = limpio(derTitulo);
        this.alaDerValor = limpio(derValor);
        this.alaDerExtra = limpio(derExtra);
        invalidate();
    }

    private String limpio(String texto) {
        if (texto == null) {
            return "";
        }
        String t = texto.trim();
        if (t.length() == 0 || t.startsWith("--") || "null".equals(t)) {
            return "";
        }
        return t;
    }

    private boolean hayAlas() {
        return this.alaIzqValor.length() > 0 || this.alaIzqExtra.length() > 0
                || this.alaDerValor.length() > 0 || this.alaDerExtra.length() > 0;
    }

    private String formatear(float f) {
        if (Float.isNaN(f)) {
            return "--";
        }
        if (this.decimales <= 0) {
            return String.valueOf(Math.round(f));
        }
        return String.format(Locale.US, "%." + this.decimales + "f", Float.valueOf(f)).replace('.', ',');
    }

    /* ------------------------------------------------------------ común */

    private float densidad() {
        return getResources().getDisplayMetrics().density;
    }

    private float lado() {
        return Math.min(getWidth(), getHeight()) - ((6.0f * densidad()) * 2.0f);
    }

    private float fraccion() {
        if (Float.isNaN(this.valor) || this.maximo <= this.minimo) {
            return 0.0f;
        }
        return Math.max(0.0f, Math.min(1.0f, (this.valor - this.minimo) / (this.maximo - this.minimo)));
    }

    private int colorEstado() {
        if (this.estado == ESTADO_ECO) {
            return -11612288;
        }
        if (this.estado == ESTADO_SPORT) {
            return -42406;
        }
        if (this.estado == ESTADO_REGEN) {
            return -8420097;
        }
        return this.colorAcento == 0 ? -14227986 : this.colorAcento;
    }

    /** Fondo oscuro con degradado radial, como el cristal del cuadro. */
    private void fondoRadial(Canvas canvas, float cx, float cy, float radio) {
        this.relleno.setStyle(Paint.Style.FILL);
        this.relleno.setShader(new RadialGradient(cx, cy, radio,
                0xFF13202C, 0xFF04080C, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, radio, this.relleno);
        this.relleno.setShader(null);
    }

    /** Bisel metálico: tres aros concéntricos que simulan el cromado. */
    private void biselMetalico(Canvas canvas, float cx, float cy, float radio, float grosor) {
        this.bisel.setMaskFilter(null);
        this.bisel.setStyle(Paint.Style.STROKE);
        this.bisel.setStrokeWidth(grosor);
        this.bisel.setColor(0xFF0A1219);
        canvas.drawCircle(cx, cy, radio, this.bisel);
        this.bisel.setStrokeWidth(grosor * 0.55f);
        this.bisel.setColor(0xFF5D7486);
        canvas.drawCircle(cx, cy, radio - (grosor * 0.72f), this.bisel);
        this.bisel.setStrokeWidth(grosor * 0.35f);
        this.bisel.setColor(0xFF9FB6C6);
        canvas.drawCircle(cx, cy, radio - (grosor * 1.05f), this.bisel);
        this.bisel.setStrokeWidth(1.0f * densidad());
        this.bisel.setColor(0x33FFFFFF);
        canvas.drawCircle(cx, cy, radio + (grosor * 0.35f), this.bisel);
    }

    /** Arco con halo difuminado, filo interior iluminado y color de estado. */
    private void arcoDetallado(Canvas canvas, float cx, float cy, RectF rect, float inicio, float barrido,
                               int color, float grosor) {
        if (barrido <= 0.1f) {
            return;
        }
        try {
            this.halo.setMaskFilter(new BlurMaskFilter(grosor * 1.6f, BlurMaskFilter.Blur.NORMAL));
        } catch (Throwable ignorado) {
            this.halo.setMaskFilter(null);
        }
        this.halo.setStyle(Paint.Style.STROKE);
        this.halo.setStrokeCap(Paint.Cap.ROUND);
        this.halo.setStrokeWidth(grosor * 1.35f);
        this.halo.setColor((color & 0xFFFFFF) | 0x66000000);
        canvas.drawArc(rect, inicio, barrido, false, this.halo);
        this.halo.setMaskFilter(null);

        this.arcoValor.setStrokeWidth(grosor);
        this.arcoValor.setColor(color);
        canvas.drawArc(rect, inicio, barrido, false, this.arcoValor);

        /* Filo fino casi blanco: da el brillo de arriba del aro de las fotos. */
        RectF filo = new RectF(rect);
        float desplazamiento = grosor * 0.26f;
        filo.inset(desplazamiento, desplazamiento);
        this.arcoValor.setStrokeWidth(Math.max(1.2f * densidad(), grosor * 0.22f));
        this.arcoValor.setColor(0x99FFFFFF);
        canvas.drawArc(filo, inicio, barrido, false, this.arcoValor);
        this.arcoValor.setStrokeWidth(grosor);
    }

    /** Escala de números y marcas dentro del aro. */
    private void escala(Canvas canvas, float cx, float cy, float radio, float inicio, float barrido,
                        int divisiones, float tamTexto) {
        this.marcas.setStyle(Paint.Style.STROKE);
        for (int i = 0; i <= divisiones * 4; i++) {
            boolean mayor = i % 4 == 0;
            double ang = Math.toRadians(inicio + ((barrido * i) / (divisiones * 4.0f)));
            float r1 = radio * 0.965f;
            float r2 = radio * (mayor ? 0.885f : 0.925f);
            this.marcas.setStrokeWidth((mayor ? 2.2f : 1.1f) * densidad());
            this.marcas.setColor(mayor ? 0xE6FFFFFF : 0x80FFFFFF);
            canvas.drawLine((float) (cx + (Math.cos(ang) * r1)), (float) (cy + (Math.sin(ang) * r1)),
                    (float) (cx + (Math.cos(ang) * r2)), (float) (cy + (Math.sin(ang) * r2)), this.marcas);
        }
        this.textoZona.setTextSize(tamTexto);
        this.textoZona.setColor(0xDDFFFFFF);
        for (int i = 0; i <= divisiones; i++) {
            double ang = Math.toRadians(inicio + ((barrido * i) / (float) divisiones));
            String marca = String.valueOf(Math.round(this.minimo + ((this.maximo - this.minimo) * (i / (float) divisiones))));
            canvas.drawText(marca,
                    (float) (cx + (Math.cos(ang) * radio * 0.79f)),
                    (float) (cy + (Math.sin(ang) * radio * 0.79f) + (tamTexto * 0.36f)),
                    this.textoZona);
        }
    }

    private void numeroGrande(Canvas canvas, float cx, float cy, float lado, float escala) {
        this.textoGrande.setTextSize(escala * lado);
        this.textoGrande.setShadowLayer(Math.max(2.0f, lado * 0.03f), 0.0f, 0.0f, 0x88000000);
        canvas.drawText(this.textoValor, cx, cy + (escala * lado * 0.36f), this.textoGrande);
        this.textoGrande.setShadowLayer(0.0f, 0.0f, 0.0f, 0);
    }

    private void unidadBajo(Canvas canvas, float cx, float cy, float lado, float fy) {
        if (this.unidad == null || this.unidad.isEmpty()) {
            return;
        }
        this.textoPequeno.setTextSize(Math.max(9.0f * densidad(), 0.068f * lado));
        this.textoPequeno.setColor(this.colorTextoPequeno);
        canvas.drawText(this.unidad, cx, cy + (fy * lado), this.textoPequeno);
    }

    private void etiquetaBajo(Canvas canvas, float cx, float cy, float lado, float fy, int color) {
        String texto = this.etiqueta == null ? "" : this.etiqueta.trim();
        if (texto.length() == 0 || "velocidad".equalsIgnoreCase(texto)) {
            return;
        }
        this.textoZona.setTextSize(Math.max(9.0f * densidad(), 0.056f * lado));
        this.textoZona.setColor(color);
        canvas.drawText(texto.toUpperCase(Locale.ROOT), cx, cy + (fy * lado), this.textoZona);
    }

    /* ----------------------------------------------------------- dibujo */

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        switch (this.estilo) {
            case ESTILO_LINEAL:
                dibujarLineal(canvas);
                break;
            case ESTILO_SOBRIO:
                dibujarSobrio(canvas);
                break;
            case ESTILO_ANALOGICO:
                dibujarAnalogico(canvas);
                break;
            case ESTILO_COMPACTO:
                dibujarCompacto(canvas);
                break;
            case ESTILO_ALAS:
                dibujarAlasCluster(canvas);
                break;
            default:
                dibujarCluster(canvas);
                break;
        }
    }

    /* Opción 1: cluster completo, con bisel, escala y número dentro. */
    private void dibujarCluster(Canvas canvas) {
        /* v131: si la tarjeta es más ancha que alta, el cuadro se estira para
           ocupar el ancho (no deja dos huecos a los lados). */
        if (getWidth() > (getHeight() * 1.22f)) {
            dibujarClusterAncho(canvas);
            return;
        }
        float lado = lado();
        if (lado <= 0.0f) {
            return;
        }
        float cx = getWidth() / 2.0f;
        float cy = getHeight() / 2.0f;
        float radio = lado / 2.0f;
        int color = colorEstado();
        float grosor = Math.max(4.0f * densidad(), 0.055f * lado);

        fondoRadial(canvas, cx, cy, radio);
        biselMetalico(canvas, cx, cy, radio, Math.max(2.5f * densidad(), 0.03f * radio));

        float radioArco = radio * 0.80f;
        RectF aro = new RectF(cx - radioArco, cy - radioArco, cx + radioArco, cy + radioArco);
        this.arcoFondo.setStrokeWidth(grosor * 0.5f);
        canvas.drawArc(aro, 150.0f, 240.0f, false, this.arcoFondo);
        arcoDetallado(canvas, cx, cy, aro, 150.0f, fraccion() * 240.0f, color, grosor);

        escala(canvas, cx, cy, radioArco - (grosor * 1.5f), 150.0f, 240.0f, 4,
                Math.max(8.0f * densidad(), 0.052f * lado));

        numeroGrande(canvas, cx, cy, lado, 0.30f);
        unidadBajo(canvas, cx, cy, lado, 0.175f);
        etiquetaBajo(canvas, cx, cy, lado, 0.32f, color);
        if (this.estado == ESTADO_REGEN) {
            flechaRegeneracion(canvas, cx, cy, lado, color);
        }
    }

    /* Cluster ancho: mismo cuadro estirado, para tarjetas apaisadas. */
    private void dibujarClusterAncho(Canvas canvas) {
        float margen = 6.0f * densidad();
        float w = getWidth();
        float h = getHeight();
        float cx = w / 2.0f;
        float cy = h / 2.0f;
        float rx = (w / 2.0f) - margen;
        float ry = (h / 2.0f) - margen;
        if (rx <= 0.0f || ry <= 0.0f) {
            return;
        }
        int color = colorEstado();
        float grosor = Math.max(3.5f * densidad(), 0.055f * h);

        this.rect.set(cx - rx, cy - ry, cx + rx, cy + ry);
        /* Fondo de cristal dentro del óvalo. */
        this.relleno.setStyle(Paint.Style.FILL);
        this.relleno.setShader(new RadialGradient(cx, cy, Math.max(rx, ry),
                0xFF13202C, 0xFF04080C, Shader.TileMode.CLAMP));
        canvas.drawOval(this.rect, this.relleno);
        this.relleno.setShader(null);

        /* Bisel del óvalo. */
        this.bisel.setStyle(Paint.Style.STROKE);
        this.bisel.setMaskFilter(null);
        this.bisel.setStrokeWidth(Math.max(2.0f * densidad(), 0.03f * h));
        this.bisel.setColor(0xFF0A1219);
        canvas.drawOval(this.rect, this.bisel);
        this.bisel.setStrokeWidth(Math.max(1.2f * densidad(), 0.016f * h));
        this.bisel.setColor(0xFF5D7486);
        this.rect.inset(0.02f * rx, 0.02f * ry);
        canvas.drawOval(this.rect, this.bisel);

        float rxArco = rx * 0.90f;
        float ryArco = ry * 0.82f;
        RectF aro = new RectF(cx - rxArco, cy - ryArco, cx + rxArco, cy + ryArco);
        this.arcoFondo.setStrokeWidth(grosor * 0.5f);
        canvas.drawArc(aro, 150.0f, 240.0f, false, this.arcoFondo);

        float frac = fraccion();
        if (frac > 0.002f) {
            try {
                this.halo.setMaskFilter(new BlurMaskFilter(grosor * 1.6f, BlurMaskFilter.Blur.NORMAL));
            } catch (Throwable ignorado) {
                this.halo.setMaskFilter(null);
            }
            this.halo.setStyle(Paint.Style.STROKE);
            this.halo.setStrokeCap(Paint.Cap.ROUND);
            this.halo.setStrokeWidth(grosor * 1.35f);
            this.halo.setColor((color & 0xFFFFFF) | 0x66000000);
            canvas.drawArc(aro, 150.0f, frac * 240.0f, false, this.halo);
            this.halo.setMaskFilter(null);
            this.arcoValor.setStrokeWidth(grosor);
            this.arcoValor.setColor(color);
            canvas.drawArc(aro, 150.0f, frac * 240.0f, false, this.arcoValor);
            RectF filo = new RectF(aro);
            filo.inset(grosor * 0.26f, grosor * 0.26f);
            this.arcoValor.setStrokeWidth(Math.max(1.2f * densidad(), grosor * 0.22f));
            this.arcoValor.setColor(0x99FFFFFF);
            canvas.drawArc(filo, 150.0f, frac * 240.0f, false, this.arcoValor);
            this.arcoValor.setStrokeWidth(grosor);
        }

        /* Escala alrededor del óvalo. */
        this.textoZona.setTextSize(Math.max(8.0f * densidad(), 0.075f * h));
        this.textoZona.setColor(0xDDFFFFFF);
        for (int i = 0; i <= 4; i++) {
            double ang = Math.toRadians(150.0d + (i * 60.0d));
            String marca = String.valueOf(Math.round(this.minimo + ((this.maximo - this.minimo) * (i / 4.0f))));
            canvas.drawText(marca,
                    (float) (cx + (Math.cos(ang) * rxArco * 0.86f)),
                    (float) (cy + (Math.sin(ang) * ryArco * 0.86f) + (0.06f * h)),
                    this.textoZona);
        }

        this.textoGrande.setTextSize(0.56f * h);
        canvas.drawText(this.textoValor, cx, cy + (0.19f * h), this.textoGrande);
        this.textoPequeno.setTextSize(Math.max(9.0f * densidad(), 0.12f * h));
        this.textoPequeno.setColor(this.colorTextoPequeno);
        if (this.unidad != null && !this.unidad.isEmpty()) {
            canvas.drawText(this.unidad, cx, cy + (0.40f * h), this.textoPequeno);
        }
    }

    /* Opción 2: minimalista lineal, con barras y degradado. */
    private void dibujarLineal(Canvas canvas) {
        float lado = lado();
        if (lado <= 0.0f) {
            return;
        }
        float cx = getWidth() / 2.0f;
        float cy = getHeight() / 2.0f;
        int color = colorEstado();
        float alto = 0.66f * lado;
        float ancho = Math.max(8.0f * densidad(), 0.085f * lado);
        float sep = 0.36f * lado;

        for (int i = 0; i < 2; i++) {
            float bx = cx + (i == 0 ? -sep : sep);
            RectF carril = new RectF(bx - (ancho / 2.0f), cy - (alto / 2.0f), bx + (ancho / 2.0f), cy + (alto / 2.0f));
            this.relleno.setShader(null);
            this.relleno.setColor(0x33FFFFFF);
            canvas.drawRoundRect(carril, ancho / 2.0f, ancho / 2.0f, this.relleno);
            float relleno = fraccion();
            if (relleno > 0.01f) {
                RectF valor = new RectF(carril.left, carril.bottom - (alto * relleno), carril.right, carril.bottom);
                this.relleno.setShader(new LinearGradient(carril.left, valor.top, carril.left, carril.bottom,
                        color, (color & 0xFFFFFF) | 0x99FFFFFF, Shader.TileMode.CLAMP));
                canvas.drawRoundRect(valor, ancho / 2.0f, ancho / 2.0f, this.relleno);
                this.relleno.setShader(null);
            }
            /* marcas dentro de la barra */
            this.marcas.setStrokeWidth(1.0f * densidad());
            this.marcas.setColor(0x55000000);
            for (int m = 1; m < 10; m++) {
                float y = carril.top + ((alto * m) / 10.0f);
                canvas.drawLine(carril.left, y, carril.right, y, this.marcas);
            }
        }
        numeroGrande(canvas, cx, cy, lado, 0.28f);
        unidadBajo(canvas, cx, cy, lado, 0.155f);
        etiquetaBajo(canvas, cx, cy, lado, 0.30f, color);
    }

    /* Opción 3: sobrio digital, aro completo con halo. */
    private void dibujarSobrio(Canvas canvas) {
        float lado = lado();
        if (lado <= 0.0f) {
            return;
        }
        float cx = getWidth() / 2.0f;
        float cy = getHeight() / 2.0f;
        float radio = lado / 2.0f;
        int color = colorEstado();
        float grosor = Math.max(4.5f * densidad(), 0.06f * lado);
        fondoRadial(canvas, cx, cy, radio);
        biselMetalico(canvas, cx, cy, radio, Math.max(2.5f * densidad(), 0.028f * radio));
        float radioArco = radio * 0.82f;
        RectF aro = new RectF(cx - radioArco, cy - radioArco, cx + radioArco, cy + radioArco);
        this.arcoFondo.setStrokeWidth(grosor * 0.4f);
        canvas.drawArc(aro, -90.0f, 360.0f, false, this.arcoFondo);
        arcoDetallado(canvas, cx, cy, aro, -90.0f, Math.max(2.0f, fraccion() * 360.0f), color, grosor);
        numeroGrande(canvas, cx, cy, lado, 0.28f);
        unidadBajo(canvas, cx, cy, lado, 0.165f);
        etiquetaBajo(canvas, cx, cy, lado, 0.30f, color);
    }

    /* Opción 4: analógico clásico con aguja y bisel. */
    private void dibujarAnalogico(Canvas canvas) {
        float lado = lado();
        if (lado <= 0.0f) {
            return;
        }
        float cx = getWidth() / 2.0f;
        float cy = getHeight() / 2.0f;
        float radio = lado / 2.0f;
        int color = colorEstado();
        float inicio = 150.0f;
        float barrido = 240.0f;

        fondoRadial(canvas, cx, cy, radio);
        biselMetalico(canvas, cx, cy, radio, Math.max(3.0f * densidad(), 0.035f * radio));
        this.relleno.setShader(null);
        this.relleno.setColor(0x66000000);
        canvas.drawCircle(cx, cy, radio * 0.94f, this.relleno);

        escala(canvas, cx, cy, radio * 0.88f, inicio, barrido, 8, Math.max(9.0f * densidad(), 0.052f * lado));

        /* Aguja: triángulo afilado + halo. */
        double ang = Math.toRadians(inicio + (barrido * fraccion()));
        float largo = radio * 0.72f;
        float cola = radio * 0.10f;
        float anchoBase = Math.max(2.0f * densidad(), 0.016f * lado);
        float px = (float) Math.cos(ang);
        float py = (float) Math.sin(ang);
        float nx = -py;
        float ny = px;
        this.camino.reset();
        this.camino.moveTo(cx - (px * cola), cy - (py * cola));
        this.camino.lineTo(cx + (nx * anchoBase), cy + (ny * anchoBase));
        this.camino.lineTo(cx + (px * largo), cy + (py * largo));
        this.camino.lineTo(cx - (nx * anchoBase), cy - (ny * anchoBase));
        this.camino.close();
        try {
            this.halo.setMaskFilter(new BlurMaskFilter(largo * 0.06f, BlurMaskFilter.Blur.NORMAL));
        } catch (Throwable ignorado) {
            this.halo.setMaskFilter(null);
        }
        this.halo.setStyle(Paint.Style.FILL);
        this.halo.setColor((color & 0xFFFFFF) | 0x77000000);
        canvas.drawPath(this.camino, this.halo);
        this.halo.setMaskFilter(null);
        this.relleno.setShader(null);
        this.relleno.setColor(color);
        canvas.drawPath(this.camino, this.relleno);

        /* Eje central metálico. */
        this.relleno.setShader(new RadialGradient(cx, cy, Math.max(6.0f * densidad(), 0.05f * lado),
                0xFFFFFFFF, 0xFF33414D, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, Math.max(5.0f * densidad(), 0.042f * lado), this.relleno);
        this.relleno.setShader(null);

        if (this.unidad != null && !this.unidad.isEmpty()) {
            this.textoPequeno.setTextSize(Math.max(8.0f * densidad(), 0.052f * lado));
            this.textoPequeno.setColor(this.colorTextoPequeno);
            canvas.drawText(this.unidad, cx, cy + (radio * 0.36f), this.textoPequeno);
        }
    }

    /* Opción 5: compacto, para widgets. */
    private void dibujarCompacto(Canvas canvas) {
        float lado = lado();
        if (lado <= 0.0f) {
            return;
        }
        float cx = getWidth() / 2.0f;
        float cy = getHeight() / 2.0f;
        float radio = lado / 2.0f;
        int color = colorEstado();
        float grosor = Math.max(3.5f * densidad(), 0.055f * lado);
        fondoRadial(canvas, cx, cy, radio);
        float radioArco = radio * 0.84f;
        RectF aro = new RectF(cx - radioArco, cy - radioArco, cx + radioArco, cy + radioArco);
        this.arcoFondo.setStrokeWidth(grosor * 0.45f);
        canvas.drawArc(aro, 120.0f, 300.0f, false, this.arcoFondo);
        arcoDetallado(canvas, cx, cy, aro, 120.0f, fraccion() * 300.0f, color, grosor);
        numeroGrande(canvas, cx, cy, lado, 0.28f);
        unidadBajo(canvas, cx, cy, lado, 0.185f);
    }

    /* Cluster ancho con alas laterales (v137): aro de neón con progreso, marcas,
       marcador y dos alas con datos reales a los lados. Si no hay datos, se
       dibuja el cluster estirado para no dejar huecos con «--». */
    private void dibujarAlasCluster(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0.0f || h <= 0.0f) {
            return;
        }
        if (w < (h * 1.15f) || !hayAlas()) {
            dibujarClusterAncho(canvas);
            return;
        }
        float cx = w / 2.0f;
        float cy = h * 0.52f;
        float radio = Math.min(h * 0.44f, w * 0.26f);
        int color = colorEstado();
        float grosor = Math.max(3.5f * densidad(), radio * 0.13f);
        float margen = 6.0f * densidad();
        float alaAncho = (w * 0.5f) - (radio * 1.06f) - margen;

        RectF aro = new RectF(cx - radio, cy - radio, cx + radio, cy + radio);
        /* v139: pista cian translúcida (como en el diseño original), no gris. */
        int colorPistaAnterior = this.arcoFondo.getColor();
        this.arcoFondo.setColor(0x4619E3FF);
        this.arcoFondo.setStrokeWidth(grosor);
        canvas.drawArc(aro, 150.0f, 240.0f, false, this.arcoFondo);
        this.arcoFondo.setColor(colorPistaAnterior);
        arcoDetallado(canvas, cx, cy, aro, 150.0f, fraccion() * 240.0f, color, grosor);

        /* Aro exterior fino y marcas. */
        float exterior = radio + (grosor * 1.15f);
        RectF aroExterior = new RectF(cx - exterior, cy - exterior, cx + exterior, cy + exterior);
        this.marcas.setStrokeWidth(1.6f * densidad());
        this.marcas.setColor(0x66FFFFFF);
        canvas.drawArc(aroExterior, 150.0f, 240.0f, false, this.marcas);
        for (int i = 0; i <= 36; i++) {
            float ang = (float) Math.toRadians(150.0d + ((240.0d * i) / 36.0d));
            boolean mayor = i % 6 == 0;
            float r1 = exterior + (grosor * 0.25f);
            float r2 = r1 + (grosor * (mayor ? 0.6f : 0.3f));
            this.marcas.setStrokeWidth((mayor ? 2.4f : 1.2f) * densidad());
            this.marcas.setColor(mayor ? 0xE6FFFFFF : 0x66FFFFFF);
            canvas.drawLine((float) (cx + (Math.cos(ang) * r1)), (float) (cy + (Math.sin(ang) * r1)),
                    (float) (cx + (Math.cos(ang) * r2)), (float) (cy + (Math.sin(ang) * r2)), this.marcas);
        }

        /* Marcador blanco en la velocidad actual. */
        float ang = (float) Math.toRadians(150.0d + (fraccion() * 240.0d));
        this.marcas.setStrokeWidth(3.0f * densidad());
        this.marcas.setColor(0xFFFFFFFF);
        float m1 = radio - grosor;
        float m2 = radio + (grosor * 1.9f);
        canvas.drawLine((float) (cx + (Math.cos(ang) * m1)), (float) (cy + (Math.sin(ang) * m1)),
                (float) (cx + (Math.cos(ang) * m2)), (float) (cy + (Math.sin(ang) * m2)), this.marcas);

        /* Número y unidad. */
        this.textoGrande.setTextSize(radio * 0.78f);
        this.textoGrande.setColor(this.colorTextoGrande);
        canvas.drawText(this.textoValor, cx, cy + (radio * 0.22f), this.textoGrande);
        this.textoPequeno.setTextSize(radio * 0.20f);
        this.textoPequeno.setColor(this.colorTextoPequeno);
        String unidad = (this.unidad == null || this.unidad.isEmpty()) ? "km/h" : this.unidad;
        canvas.drawText(unidad, cx, cy + (radio * 0.54f), this.textoPequeno);

        if (alaAncho <= (12.0f * densidad())) {
            return;
        }
        alaCluster(canvas, cx - (radio * 1.06f), alaAncho, cy, radio, color, true);
        alaCluster(canvas, cx + (radio * 1.06f), alaAncho, cy, radio, color, false);
    }

    /** Una de las dos alas: forma curva con degradado y sus tres líneas de texto. */
    private void alaCluster(Canvas canvas, float borde, float ancho, float cy, float radio,
                            int color, boolean izquierda) {
        float fin = izquierda ? borde - ancho : borde + ancho;
        float arriba = cy - (radio * 0.72f);
        float abajo = cy + (radio * 0.62f);
        float signo = izquierda ? -1.0f : 1.0f;

        this.camino.reset();
        this.camino.moveTo(borde, arriba);
        this.camino.cubicTo(borde + (signo * ancho * 0.55f), arriba - (radio * 0.05f),
                fin, arriba + (radio * 0.25f), fin, cy);
        this.camino.cubicTo(fin, cy + (radio * 0.35f),
                borde + (signo * ancho * 0.55f), abajo, borde, abajo);
        this.camino.cubicTo(borde + (signo * ancho * 0.25f), cy + (radio * 0.25f),
                borde + (signo * ancho * 0.25f), cy - (radio * 0.25f), borde, arriba);
        this.camino.close();

        this.relleno.setShader(new LinearGradient(0.0f, arriba, 0.0f, abajo,
                (color & 0xFFFFFF) | 0x33000000, (color & 0xFFFFFF) | 0x0D000000, Shader.TileMode.CLAMP));
        canvas.drawPath(this.camino, this.relleno);
        this.relleno.setShader(null);
        this.bisel.setStyle(Paint.Style.STROKE);
        this.bisel.setMaskFilter(null);
        this.bisel.setStrokeWidth(1.6f * densidad());
        this.bisel.setColor((color & 0xFFFFFF) | 0xAA000000);
        canvas.drawPath(this.camino, this.bisel);

        float centro = izquierda ? borde - (ancho * 0.6f) : borde + (ancho * 0.6f);
        String titulo = izquierda ? this.alaIzqTitulo : this.alaDerTitulo;
        String valor = izquierda ? this.alaIzqValor : this.alaDerValor;
        String extra = izquierda ? this.alaIzqExtra : this.alaDerExtra;

        float tam = Math.max(8.0f * densidad(), radio * 0.155f);
        this.textoZona.setTextSize(tam);
        this.textoZona.setColor(this.colorTextoPequeno);
        if (titulo.length() > 0) {
            canvas.drawText(titulo, centro, cy - (radio * 0.40f), this.textoZona);
        }
        if (valor.length() > 0) {
            this.textoZona.setTextSize(tam * 1.55f);
            this.textoZona.setColor(this.colorTextoGrande);
            this.textoZona.setFakeBoldText(true);
            canvas.drawText(valor, centro, cy - (radio * 0.10f), this.textoZona);
            this.textoZona.setTextSize(tam);
            this.textoZona.setFakeBoldText(false);
        }
        if (extra.length() > 0) {
            this.textoZona.setColor(color);
            canvas.drawText(extra, centro, cy + (radio * 0.24f), this.textoZona);
        }
    }

    /* Flecha circular de «regenerando». */
    private void flechaRegeneracion(Canvas canvas, float cx, float cy, float lado, int color) {
        float radio = (0.5f * lado) - (0.22f * lado);
        float grosor = Math.max(2.0f * densidad(), 0.018f * lado);
        this.arcoValor.setStrokeWidth(grosor);
        this.arcoValor.setColor(color);
        canvas.drawArc(new RectF(cx - radio, cy - radio, cx + radio, cy + radio), 205.0f, 130.0f, false, this.arcoValor);
        double angulo = Math.toRadians(205.0d);
        float puntaX = cx + ((float) Math.cos(angulo) * radio);
        float puntaY = cy + ((float) Math.sin(angulo) * radio);
        float tam = 0.045f * lado;
        this.arcoValor.setStyle(Paint.Style.FILL);
        this.camino.reset();
        this.camino.moveTo(puntaX - tam, puntaY - tam);
        this.camino.lineTo(puntaX + tam, puntaY - (tam * 0.2f));
        this.camino.lineTo(puntaX - (tam * 0.2f), puntaY + tam);
        this.camino.close();
        canvas.drawPath(this.camino, this.arcoValor);
        this.arcoValor.setStyle(Paint.Style.STROKE);
    }
}
