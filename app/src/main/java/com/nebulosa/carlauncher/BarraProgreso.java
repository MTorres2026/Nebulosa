package com.nebulosa.carlauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/* v151: barra de progreso dibujada a mano. La ProgressBar del sistema cambiaba
   de tamaño y de estilo según el equipo, y en el coche se veía como una barra
   vertical suelta en el borde de la pantalla. */
final class BarraProgreso extends View {

    private final Paint pincel = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF caja = new RectF();
    private float fraccion = 0.0f;
    private int colorFondo = 0x33FFFFFF;
    private int colorRelleno = 0xFF4FC3F7;

    BarraProgreso(Context contexto) {
        super(contexto);
    }

    void fraccion(float nueva) {
        float limitada = Math.max(0.0f, Math.min(1.0f, nueva));
        if (Math.abs(limitada - this.fraccion) > 0.001f) {
            this.fraccion = limitada;
            invalidate();
        }
    }

    void colores(int fondo, int relleno) {
        this.colorFondo = fondo;
        this.colorRelleno = relleno;
        invalidate();
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int ancho = getWidth();
        int alto = getHeight();
        if (ancho <= 0 || alto <= 0) {
            return;
        }
        float radio = alto / 2.0f;
        this.pincel.setStyle(Paint.Style.FILL);
        this.caja.set(0, 0, ancho, alto);
        this.pincel.setColor(this.colorFondo);
        canvas.drawRoundRect(this.caja, radio, radio, this.pincel);
        float relleno = ancho * this.fraccion;
        if (relleno > radio * 2.0f) {
            this.caja.set(0, 0, relleno, alto);
            this.pincel.setColor(this.colorRelleno);
            canvas.drawRoundRect(this.caja, radio, radio, this.pincel);
        } else if (relleno > 0.0f) {
            this.caja.set(0, 0, radio * 2.0f, alto);
            this.pincel.setColor(this.colorRelleno);
            canvas.drawRoundRect(this.caja, radio, radio, this.pincel);
        }
    }
}
