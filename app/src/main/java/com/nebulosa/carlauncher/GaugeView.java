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
        float f = getResources().getDisplayMetrics().density;
        float ancho = getWidth();
        float alto = getHeight();
        float lado = Math.min(ancho, alto) - ((9.0f * f) * 2.0f);
        if (lado <= 0.0f) {
            return;
        }
        float cx = ancho / 2.0f;
        float cy = alto / 2.0f;
        this.rect.set(cx - (lado / 2.0f), cy - (lado / 2.0f), cx + (lado / 2.0f), cy + (lado / 2.0f));

        /* v128: un solo arco fino, sin rayas ni escala, como el cuadro del coche. */
        float grosor = Math.max(3.0f * f, 0.045f * lado);
        this.arcoFondo.setStrokeWidth(grosor);
        this.arcoValor.setStrokeWidth(grosor);
        canvas.drawArc(this.rect, 150.0f, 240.0f, false, this.arcoFondo);

        float fraccion = 0.0f;
        if (!Float.isNaN(this.valor) && this.maximo > this.minimo) {
            fraccion = Math.max(0.0f, Math.min(1.0f, (this.valor - this.minimo) / (this.maximo - this.minimo)));
        }
        int color = colorEstado();
        this.arcoValor.setColor(color);
        if (fraccion > 0.002f) {
            canvas.drawArc(this.rect, 150.0f, fraccion * 240.0f, false, this.arcoValor);
        }

        /* El número, dentro del arco. La unidad, pequeña debajo. */
        this.textoGrande.setTextSize(0.40f * lado);
        canvas.drawText(this.textoValor, cx, cy + (0.075f * lado), this.textoGrande);
        this.textoPequeno.setTextSize(Math.max(9.0f * f, 0.075f * lado));
        if (this.unidad != null && !this.unidad.isEmpty()) {
            canvas.drawText(this.unidad, cx, cy + (0.255f * lado), this.textoPequeno);
        }

        /* El modo, una sola palabra, y sin repetir «Velocidad». */
        String etiqueta = this.etiqueta == null ? "" : this.etiqueta.trim();
        if (etiqueta.length() > 0 && !"velocidad".equalsIgnoreCase(etiqueta)) {
            this.textoZona.setTextSize(Math.max(9.0f * f, 0.062f * lado));
            this.textoZona.setColor(color);
            canvas.drawText(etiqueta.toUpperCase(Locale.ROOT), cx, cy + (0.395f * lado), this.textoZona);
        }

        if (this.estado == ESTADO_REGEN) {
            flechaRegeneracion(canvas, cx, cy, lado, color);
        }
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

    /* Flecha circular de «regenerando», arriba dentro del arco. */
    private void flechaRegeneracion(Canvas canvas, float cx, float cy, float lado, int color) {
        float radio = (0.5f * lado) - (0.16f * lado);
        float grosor = Math.max(2.0f * getResources().getDisplayMetrics().density, 0.018f * lado);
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
