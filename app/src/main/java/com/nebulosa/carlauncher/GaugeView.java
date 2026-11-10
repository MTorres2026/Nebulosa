package com.nebulosa.carlauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import java.util.Locale;

/* JADX INFO: loaded from: classes.dex */
public class GaugeView extends View {
    private final Paint arcoFondo;
    private final Paint arcoRojo;
    private final Paint arcoValor;
    private int colorAcento;
    private int decimales;
    private String etiqueta;
    private final Paint marcas;
    private float maximo;
    private float minimo;
    private final RectF rect;
    private final Paint textoGrande;
    private final Paint textoPequeno;
    private String textoValor;
    private String unidad;
    private float valor;
    private float zonaRoja;
    private boolean zonasVelocidad;
    /* v128: color del arco según lo que hace el coche, como el cuadro del BYD. */
    public static final int ESTADO_NORMAL = 0;
    public static final int ESTADO_ECO = 1;
    public static final int ESTADO_SPORT = 2;
    public static final int ESTADO_REGEN = 3;
    private int estado;

    /* v129: varios velocímetros, como en el cuadro del coche. */
    public static final int ESTILO_CLUSTER = 0;
    public static final int ESTILO_LINEAL = 1;
    public static final int ESTILO_SOBRIO = 2;
    public static final int ESTILO_ANALOGICO = 3;
    public static final int ESTILO_COMPACTO = 4;
    private int estilo = ESTILO_CLUSTER;

    private final Paint arcoEco = new Paint(1);
    private final Paint textoZona = new Paint(1);

    public GaugeView(Context context) {
        super(context);
        this.minimo = 0.0f;
        this.maximo = 240.0f;
        this.zonaRoja = Float.NaN;
        this.valor = 0.0f;
        this.textoValor = "0";
        this.unidad = "";
        this.etiqueta = "";
        this.colorAcento = -9508865;
        this.decimales = 0;
        this.arcoFondo = new Paint(1);
        this.arcoValor = new Paint(1);
        this.arcoRojo = new Paint(1);
        this.marcas = new Paint(1);
        this.textoGrande = new Paint(1);
        this.textoPequeno = new Paint(1);
        this.rect = new RectF();
        init();
    }

    public GaugeView(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
        this.minimo = 0.0f;
        this.maximo = 240.0f;
        this.zonaRoja = Float.NaN;
        this.valor = 0.0f;
        this.textoValor = "0";
        this.unidad = "";
        this.etiqueta = "";
        this.colorAcento = -9508865;
        this.decimales = 0;
        this.arcoFondo = new Paint(1);
        this.arcoValor = new Paint(1);
        this.arcoRojo = new Paint(1);
        this.marcas = new Paint(1);
        this.textoGrande = new Paint(1);
        this.textoPequeno = new Paint(1);
        this.rect = new RectF();
        init();
    }

    private void init() {
        float f = getResources().getDisplayMetrics().density;
        this.arcoFondo.setStyle(Paint.Style.STROKE);
        float f2 = 14.0f * f;
        this.arcoFondo.setStrokeWidth(f2);
        this.arcoFondo.setStrokeCap(Paint.Cap.ROUND);
        this.arcoFondo.setColor(872415231);
        this.arcoValor.setStyle(Paint.Style.STROKE);
        this.arcoValor.setStrokeWidth(f2);
        this.arcoValor.setStrokeCap(Paint.Cap.ROUND);
        this.arcoRojo.setStyle(Paint.Style.STROKE);
        this.arcoRojo.setStrokeWidth(f2);
        this.arcoRojo.setStrokeCap(Paint.Cap.ROUND);
        this.arcoRojo.setColor(-1750963);
        this.arcoEco.setStyle(Paint.Style.STROKE);
        this.arcoEco.setStrokeWidth(f2);
        this.arcoEco.setStrokeCap(Paint.Cap.ROUND);
        this.arcoEco.setColor(-13254823);
        this.textoZona.setTextAlign(Paint.Align.CENTER);
        this.textoZona.setFakeBoldText(true);
        this.marcas.setStyle(Paint.Style.STROKE);
        this.marcas.setStrokeWidth(f * 2.0f);
        this.marcas.setColor(-1996488705);
        this.textoGrande.setColor(-1);
        this.textoGrande.setTextAlign(Paint.Align.CENTER);
        this.textoGrande.setFakeBoldText(true);
        this.textoPequeno.setColor(-4607015);
        this.textoPequeno.setTextAlign(Paint.Align.CENTER);
    }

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

    public void setEstilo(int i) {
        this.estilo = Math.max(0, Math.min(ESTILO_COMPACTO, i));
        invalidate();
    }

    public int estilo() {
        return this.estilo;
    }

    public void setEstado(int i) {
        this.estado = i;
        invalidate();
    }

    public int estado() {
        return this.estado;
    }

    public void setColorAcento(int i) {
        this.colorAcento = i;
        invalidate();
    }

    public void setColoresTexto(int i, int i2) {
        this.textoGrande.setColor(i);
        this.textoPequeno.setColor(i2);
        boolean z = i == -15458261;
        this.marcas.setColor(z ? 1711276032 : -1996488705);
        this.arcoFondo.setColor(z ? 436207616 : 872415231);
        invalidate();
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
            default:
                dibujarCluster(canvas);
                break;
        }
    }

    private float densidad() {
        return getResources().getDisplayMetrics().density;
    }

    private float lado() {
        return Math.min(getWidth(), getHeight()) - ((9.0f * densidad()) * 2.0f);
    }

    private float fraccion() {
        if (Float.isNaN(this.valor) || this.maximo <= this.minimo) {
            return 0.0f;
        }
        return Math.max(0.0f, Math.min(1.0f, (this.valor - this.minimo) / (this.maximo - this.minimo)));
    }

    private RectF circulo(float lado, float cx, float cy) {
        this.rect.set(cx - (lado / 2.0f), cy - (lado / 2.0f), cx + (lado / 2.0f), cy + (lado / 2.0f));
        return this.rect;
    }

    /* Arco con halo: primero uno ancho y tenue, luego el fino y brillante. */
    private void arcoBrillo(Canvas canvas, RectF rect, float inicio, float barrido, int color, float grosor) {
        this.arcoValor.setStyle(Paint.Style.STROKE);
        this.arcoValor.setStrokeCap(Paint.Cap.ROUND);
        this.arcoValor.setStrokeWidth(grosor * 2.6f);
        this.arcoValor.setColor((color & 0xFFFFFF) | 0x22000000);
        canvas.drawArc(rect, inicio, barrido, false, this.arcoValor);
        this.arcoValor.setStrokeWidth(grosor);
        this.arcoValor.setColor(color);
        canvas.drawArc(rect, inicio, barrido, false, this.arcoValor);
    }

    private void numeroGrande(Canvas canvas, float cx, float cy, float lado, float escala) {
        this.textoGrande.setTextSize(escala * lado);
        canvas.drawText(this.textoValor, cx, cy + (escala * lado * 0.36f), this.textoGrande);
    }

    private void unidadBajo(Canvas canvas, float cx, float cy, float lado, float fraccionY) {
        if (this.unidad == null || this.unidad.isEmpty()) {
            return;
        }
        this.textoPequeno.setTextSize(Math.max(9.0f * densidad(), 0.07f * lado));
        canvas.drawText(this.unidad, cx, cy + (fraccionY * lado), this.textoPequeno);
    }

    private void etiquetaBajo(Canvas canvas, float cx, float cy, float lado, float fraccionY, int color) {
        String etiqueta = this.etiqueta == null ? "" : this.etiqueta.trim();
        if (etiqueta.length() == 0 || "velocidad".equalsIgnoreCase(etiqueta)) {
            return;
        }
        this.textoZona.setTextSize(Math.max(9.0f * densidad(), 0.058f * lado));
        this.textoZona.setColor(color);
        canvas.drawText(etiqueta.toUpperCase(Locale.ROOT), cx, cy + (fraccionY * lado), this.textoZona);
    }

    /* --- Opción 1: cluster completo (aro con escala y número dentro) --- */
    private void dibujarCluster(Canvas canvas) {
        float lado = lado();
        if (lado <= 0.0f) {
            return;
        }
        float cx = getWidth() / 2.0f;
        float cy = getHeight() / 2.0f;
        float grosor = Math.max(3.0f * densidad(), 0.040f * lado);
        RectF rect = circulo(lado, cx, cy);
        this.arcoFondo.setStyle(Paint.Style.STROKE);
        this.arcoFondo.setStrokeWidth(grosor * 0.55f);
        canvas.drawArc(rect, 150.0f, 240.0f, false, this.arcoFondo);
        int color = colorEstado();
        float frac = fraccion();
        if (frac > 0.002f) {
            arcoBrillo(canvas, rect, 150.0f, frac * 240.0f, color, grosor);
        }
        /* escala: 5 números alrededor */
        this.textoZona.setTextSize(Math.max(8.5f * densidad(), 0.055f * lado));
        this.textoZona.setColor(-12303292);
        float radio = (lado / 2.0f) + (grosor * 1.9f);
        for (int i = 0; i <= 4; i++) {
            double ang = Math.toRadians(150.0d + (i * 60.0d));
            String marca = String.valueOf(Math.round(this.minimo + ((this.maximo - this.minimo) * (i / 4.0f))));
            canvas.drawText(marca,
                    (float) (cx + (Math.cos(ang) * radio)),
                    (float) (cy + (Math.sin(ang) * radio) + (0.018f * lado)),
                    this.textoZona);
        }
        numeroGrande(canvas, cx, cy, lado, 0.34f);
        unidadBajo(canvas, cx, cy, lado, 0.185f);
        etiquetaBajo(canvas, cx, cy, lado, 0.30f, color);
        if (this.estado == ESTADO_REGEN) {
            flechaRegeneracion(canvas, cx, cy, lado, color);
        }
    }

    /* --- Opción 2: minimalista lineal (dos barras y número enorme) --- */
    private void dibujarLineal(Canvas canvas) {
        float lado = lado();
        if (lado <= 0.0f) {
            return;
        }
        float cx = getWidth() / 2.0f;
        float cy = getHeight() / 2.0f;
        float altoBarra = 0.62f * lado;
        float anchoBarra = Math.max(7.0f * densidad(), 0.075f * lado);
        float separacion = 0.40f * lado;
        int color = colorEstado();
        for (int i = 0; i < 2; i++) {
            float bx = cx + (i == 0 ? -separacion : separacion);
            RectF carril = new RectF(bx - (anchoBarra / 2.0f), cy - (altoBarra / 2.0f),
                    bx + (anchoBarra / 2.0f), cy + (altoBarra / 2.0f));
            this.arcoFondo.setStyle(Paint.Style.FILL);
            this.arcoFondo.setColor(0x2AFFFFFF);
            canvas.drawRoundRect(carril, anchoBarra / 2.0f, anchoBarra / 2.0f, this.arcoFondo);
            float relleno = i == 0 ? fraccion() : fraccion();
            if (relleno > 0.01f) {
                RectF valor = new RectF(carril.left, carril.bottom - (altoBarra * relleno),
                        carril.right, carril.bottom);
                this.arcoValor.setStyle(Paint.Style.FILL);
                this.arcoValor.setColor(color);
                canvas.drawRoundRect(valor, anchoBarra / 2.0f, anchoBarra / 2.0f, this.arcoValor);
            }
        }
        numeroGrande(canvas, cx, cy, lado, 0.30f);
        unidadBajo(canvas, cx, cy, lado, 0.16f);
        etiquetaBajo(canvas, cx, cy, lado, 0.30f, color);
    }

    /* --- Opción 3: sobrio digital (aro con degradado y número limpio) --- */
    private void dibujarSobrio(Canvas canvas) {
        float lado = lado();
        if (lado <= 0.0f) {
            return;
        }
        float cx = getWidth() / 2.0f;
        float cy = getHeight() / 2.0f;
        float grosor = Math.max(4.0f * densidad(), 0.055f * lado);
        RectF rect = circulo(lado * 0.86f, cx, cy);
        int color = colorEstado();
        this.arcoFondo.setStyle(Paint.Style.STROKE);
        this.arcoFondo.setStrokeWidth(grosor * 0.35f);
        this.arcoFondo.setColor(0x22FFFFFF);
        canvas.drawCircle(cx, cy, (lado * 0.43f) + (grosor * 1.6f), this.arcoFondo);
        float frac = fraccion();
        if (frac > 0.002f) {
            arcoBrillo(canvas, rect, -90.0f, frac * 360.0f, color, grosor);
        }
        numeroGrande(canvas, cx, cy, lado, 0.30f);
        unidadBajo(canvas, cx, cy, lado, 0.17f);
        etiquetaBajo(canvas, cx, cy, lado, 0.30f, color);
    }

    /* --- Opción 4: analógico clásico con aguja --- */
    private void dibujarAnalogico(Canvas canvas) {
        float lado = lado();
        if (lado <= 0.0f) {
            return;
        }
        float cx = getWidth() / 2.0f;
        float cy = getHeight() / 2.0f;
        float radio = lado / 2.0f;
        float inicio = 150.0f;
        float barrido = 240.0f;
        int color = colorEstado();
        /* fondo del cuadro */
        this.arcoFondo.setStyle(Paint.Style.FILL);
        this.arcoFondo.setColor(0x66000000);
        canvas.drawCircle(cx, cy, radio, this.arcoFondo);
        this.arcoFondo.setStyle(Paint.Style.STROKE);
        this.arcoFondo.setStrokeWidth(Math.max(2.0f * densidad(), 0.02f * radio));
        this.arcoFondo.setColor(0x33FFFFFF);
        canvas.drawCircle(cx, cy, radio, this.arcoFondo);
        /* marcas y números */
        int divisiones = 8;
        this.marcas.setStyle(Paint.Style.STROKE);
        for (int i = 0; i <= divisiones; i++) {
            double ang = Math.toRadians(inicio + ((barrido * i) / divisiones));
            float r1 = radio * 0.92f;
            float r2 = radio * (i % 2 == 0 ? 0.80f : 0.85f);
            this.marcas.setStrokeWidth((i % 2 == 0 ? 2.4f : 1.4f) * densidad());
            this.marcas.setColor(i % 2 == 0 ? -1 : -8355712);
            canvas.drawLine((float) (cx + (Math.cos(ang) * r1)), (float) (cy + (Math.sin(ang) * r1)),
                    (float) (cx + (Math.cos(ang) * r2)), (float) (cy + (Math.sin(ang) * r2)), this.marcas);
            if (i % 2 == 0) {
                this.textoZona.setTextSize(Math.max(9.0f * densidad(), 0.062f * lado));
                this.textoZona.setColor(-1);
                String marca = String.valueOf(Math.round(this.minimo + ((this.maximo - this.minimo) * (i / (float) divisiones))));
                canvas.drawText(marca, (float) (cx + (Math.cos(ang) * radio * 0.68f)),
                        (float) (cy + (Math.sin(ang) * radio * 0.68f) + (0.02f * lado)), this.textoZona);
            }
        }
        /* aguja */
        double angAguja = Math.toRadians(inicio + (barrido * fraccion()));
        float largo = radio * 0.74f;
        this.arcoValor.setStyle(Paint.Style.STROKE);
        this.arcoValor.setStrokeCap(Paint.Cap.ROUND);
        this.arcoValor.setStrokeWidth(Math.max(2.5f * densidad(), 0.02f * lado));
        this.arcoValor.setColor(color);
        canvas.drawLine(cx, cy, (float) (cx + (Math.cos(angAguja) * largo)),
                (float) (cy + (Math.sin(angAguja) * largo)), this.arcoValor);
        this.arcoValor.setStyle(Paint.Style.FILL);
        canvas.drawCircle(cx, cy, Math.max(3.5f * densidad(), 0.028f * lado), this.arcoValor);
        /* unidad debajo del centro */
        if (this.unidad != null && !this.unidad.isEmpty()) {
            this.textoPequeno.setTextSize(Math.max(8.0f * densidad(), 0.055f * lado));
            canvas.drawText(this.unidad, cx, cy + (radio * 0.42f), this.textoPequeno);
        }
    }

    /* --- Opción 5: compacto (para widgets) --- */
    private void dibujarCompacto(Canvas canvas) {
        float lado = lado();
        if (lado <= 0.0f) {
            return;
        }
        float cx = getWidth() / 2.0f;
        float cy = getHeight() / 2.0f;
        float grosor = Math.max(3.0f * densidad(), 0.052f * lado);
        RectF rect = circulo(lado * 0.92f, cx, cy);
        int color = colorEstado();
        float frac = fraccion();
        this.arcoFondo.setStyle(Paint.Style.STROKE);
        this.arcoFondo.setStrokeWidth(grosor);
        canvas.drawArc(rect, 120.0f, 300.0f, false, this.arcoFondo);
        if (frac > 0.002f) {
            arcoBrillo(canvas, rect, 120.0f, frac * 300.0f, color, grosor);
        }
        numeroGrande(canvas, cx, cy, lado, 0.30f);
        unidadBajo(canvas, cx, cy, lado, 0.19f);
    }

    private int colorEstado() {
        if (this.estado == ESTADO_ECO) {
            return -11612288;   /* verde */
        }
        if (this.estado == ESTADO_SPORT) {
            return -42406;       /* rojo */
        }
        if (this.estado == ESTADO_REGEN) {
            return -8420097;     /* azul claro */
        }
        return this.colorAcento;
    }

    /* Flecha circular de «regenerando». */
    private void flechaRegeneracion(Canvas canvas, float cx, float cy, float lado, int color) {
        float radio = (0.5f * lado) - (0.16f * lado);
        float grosor = Math.max(2.0f * densidad(), 0.018f * lado);
        this.arcoValor.setStrokeWidth(grosor);
        this.arcoValor.setColor(color);
        canvas.drawArc(new RectF(cx - radio, cy - radio, cx + radio, cy + radio), 205.0f, 130.0f, false, this.arcoValor);
        double angulo = Math.toRadians(205.0d);
        float puntaX = cx + ((float) Math.cos(angulo) * radio);
        float puntaY = cy + ((float) Math.sin(angulo) * radio);
        float tam = 0.045f * lado;
        this.arcoValor.setStyle(Paint.Style.FILL);
        android.graphics.Path punta = new android.graphics.Path();
        punta.moveTo(puntaX - tam, puntaY - tam);
        punta.lineTo(puntaX + tam, puntaY - (tam * 0.2f));
        punta.lineTo(puntaX - (tam * 0.2f), puntaY + tam);
        punta.close();
        canvas.drawPath(punta, this.arcoValor);
        this.arcoValor.setStyle(Paint.Style.STROKE);
    }
}
