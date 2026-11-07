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
        this.marcas.setStyle(Paint.Style.STROKE);
        this.marcas.setStrokeWidth(f * 2.0f);
        this.marcas.setColor(-1996488705);
        this.textoGrande.setColor(-1);
        this.textoGrande.setTextAlign(Paint.Align.CENTER);
        this.textoGrande.setFakeBoldText(true);
        this.textoPequeno.setColor(-4607015);
        this.textoPequeno.setTextAlign(Paint.Align.CENTER);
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
        float width = getWidth();
        float height = getHeight();
        float fMin = Math.min(width, height) - ((9.0f * f) * 2.0f);
        float fMax = 0.0f;
        if (fMin <= 0.0f) {
            return;
        }
        float f2 = (width - fMin) / 2.0f;
        float f3 = (height - fMin) / 2.0f;
        this.rect.set(f2, f3, f2 + fMin, f3 + fMin);
        float f4 = width / 2.0f;
        float f5 = height / 2.0f;
        float f6 = fMin / 2.0f;
        canvas.drawArc(this.rect, 135.0f, 270.0f, false, this.arcoFondo);
        if (!Float.isNaN(this.zonaRoja)) {
            float f7 = this.maximo;
            float f8 = this.minimo;
            if (f7 > f8) {
                float fMax2 = Math.max(0.0f, Math.min(1.0f, (this.zonaRoja - f8) / (f7 - f8)));
                canvas.drawArc(this.rect, 135.0f + (fMax2 * 270.0f), (1.0f - fMax2) * 270.0f, false, this.arcoRojo);
            }
        }
        if (!Float.isNaN(this.valor)) {
            float f9 = this.maximo;
            float f10 = this.minimo;
            if (f9 > f10) {
                fMax = Math.max(0.0f, Math.min(1.0f, (this.valor - f10) / (f9 - f10)));
            }
        }
        this.arcoValor.setColor(this.colorAcento);
        if (fMax > 0.001f) {
            canvas.drawArc(this.rect, 135.0f, fMax * 270.0f, false, this.arcoValor);
        }
        for (int i = 0; i <= 10; i++) {
            double radians = Math.toRadians((((double) i) * 27.0d) + 135.0d);
            float f11 = f6 - (16.0f * f);
            float f12 = f6 - (24.0f * f);
            canvas.drawLine((((float) Math.cos(radians)) * f11) + f4, f5 + (((float) Math.sin(radians)) * f11), (((float) Math.cos(radians)) * f12) + f4, f5 + (((float) Math.sin(radians)) * f12), this.marcas);
        }
        float f13 = 0.3f * fMin;
        this.textoGrande.setTextSize(f13);
        this.textoPequeno.setTextSize(Math.max(f * 11.0f, 0.075f * fMin));
        canvas.drawText(this.textoValor, f4, (0.06f * fMin) + f5, this.textoGrande);
        canvas.drawText(this.unidad, f4, (fMin * 0.19f) + f5, this.textoPequeno);
        canvas.drawText(this.etiqueta.toUpperCase(Locale.ROOT), f4, f5 + f13, this.textoPequeno);
    }
}
