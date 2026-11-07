package com.nebulosa.carlauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/* JADX INFO: loaded from: classes.dex */
public class GraficaView extends View {
    private final Path area;
    private boolean claro;
    private int colorLinea;
    private final Paint eje;
    private final Paint linea;
    private final List<Float> muestras;
    private final Paint relleno;
    private final Paint texto;
    private final Path trazo;

    public GraficaView(Context context) {
        super(context);
        this.muestras = new ArrayList();
        this.colorLinea = -13722650;
        this.claro = false;
        this.linea = new Paint(1);
        this.relleno = new Paint(1);
        this.eje = new Paint(1);
        this.texto = new Paint(1);
        this.trazo = new Path();
        this.area = new Path();
        init();
    }

    public GraficaView(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
        this.muestras = new ArrayList();
        this.colorLinea = -13722650;
        this.claro = false;
        this.linea = new Paint(1);
        this.relleno = new Paint(1);
        this.eje = new Paint(1);
        this.texto = new Paint(1);
        this.trazo = new Path();
        this.area = new Path();
        init();
    }

    private void init() {
        this.linea.setStyle(Paint.Style.STROKE);
        this.linea.setStrokeWidth(3.0f);
        this.relleno.setStyle(Paint.Style.FILL);
        this.eje.setStyle(Paint.Style.STROKE);
        this.eje.setStrokeWidth(1.5f);
        this.texto.setTextSize(26.0f);
    }

    public void setDatos(List<Float> list, int i, boolean z) {
        this.muestras.clear();
        if (list != null) {
            this.muestras.addAll(list);
        }
        this.colorLinea = i;
        this.claro = z;
        invalidate();
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float width = getWidth();
        float height = getHeight();
        if (width <= 0.0f || height <= 0.0f) {
            return;
        }
        this.eje.setColor(this.claro ? 855638016 : 1157627903);
        this.texto.setColor(this.claro ? -4799791 : -4607015);
        float f = height - 1.0f;
        canvas.drawLine(0.0f, f, width, f, this.eje);
        if (this.muestras.size() < 2) {
            this.texto.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("La gráfica aparecerá cuando estés en marcha", width / 2.0f, height / 2.0f, this.texto);
            return;
        }
        Iterator<Float> it = this.muestras.iterator();
        float fMax = 10.0f;
        while (it.hasNext()) {
            fMax = Math.max(fMax, it.next().floatValue());
        }
        float f2 = fMax * 1.15f;
        float size = width / (this.muestras.size() - 1);
        this.trazo.reset();
        this.area.reset();
        for (int i = 0; i < this.muestras.size(); i++) {
            float f3 = i * size;
            float fFloatValue = (height - ((this.muestras.get(i).floatValue() / f2) * (height - 14.0f))) - 2.0f;
            if (i == 0) {
                this.trazo.moveTo(f3, fFloatValue);
                this.area.moveTo(f3, height);
                this.area.lineTo(f3, fFloatValue);
            } else {
                this.trazo.lineTo(f3, fFloatValue);
                this.area.lineTo(f3, fFloatValue);
            }
        }
        this.area.lineTo(width, height);
        this.area.close();
        this.relleno.setColor((this.colorLinea & 16777215) | 855638016);
        canvas.drawPath(this.area, this.relleno);
        this.linea.setColor(this.colorLinea);
        canvas.drawPath(this.trazo, this.linea);
        this.texto.setTextAlign(Paint.Align.LEFT);
        canvas.drawText("Max " + Math.round(f2 / 1.15f) + " km/h", 8.0f, 30.0f, this.texto);
    }
}
