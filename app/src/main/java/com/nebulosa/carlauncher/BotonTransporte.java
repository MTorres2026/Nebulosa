package com.nebulosa.carlauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/* v148: botones de transporte (atrás, play/pausa, siguiente) dibujados a mano.
   No se usan caracteres raros porque no todos los equipos del coche los tienen. */
final class BotonTransporte extends View {

    static final int ATRAS = 0;
    static final int PLAY = 1;
    static final int SIGUIENTE = 2;
    static final int PAUSA = 3;

    private final Paint pincel = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path trazo = new Path();
    private final RectF caja = new RectF();
    private int tipo = PLAY;
    private int color = 0xFFD8EEFB;

    BotonTransporte(Context contexto) {
        super(contexto);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
    }

    void tipo(int nuevo) {
        if (this.tipo != nuevo) {
            this.tipo = nuevo;
            invalidate();
        }
    }

    void color(int nuevo) {
        this.color = nuevo;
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
        float cx = ancho / 2.0f;
        float cy = alto / 2.0f;
        float tam = Math.min(ancho, alto) * 0.22f;
        this.pincel.setStyle(Paint.Style.FILL);
        this.pincel.setColor(this.color);
        this.pincel.setStrokeWidth(tam * 0.42f);
        this.pincel.setStrokeCap(Paint.Cap.ROUND);
        this.pincel.setStrokeJoin(Paint.Join.ROUND);

        if (this.tipo == PLAY) {
            this.trazo.reset();
            this.trazo.moveTo(cx - (tam * 0.62f), cy - tam);
            this.trazo.lineTo(cx - (tam * 0.62f), cy + tam);
            this.trazo.lineTo(cx + (tam * 0.95f), cy);
            this.trazo.close();
            canvas.drawPath(this.trazo, this.pincel);
            return;
        }
        if (this.tipo == PAUSA) {
            this.caja.set(cx - (tam * 0.72f), cy - tam, cx - (tam * 0.22f), cy + tam);
            canvas.drawRoundRect(this.caja, tam * 0.12f, tam * 0.12f, this.pincel);
            this.caja.set(cx + (tam * 0.22f), cy - tam, cx + (tam * 0.72f), cy + tam);
            canvas.drawRoundRect(this.caja, tam * 0.12f, tam * 0.12f, this.pincel);
            return;
        }
        boolean atras = this.tipo == ATRAS;
        /* Dos triángulos y una barra: |◀◀  o  ▶▶| */
        for (int i = 0; i < 2; i++) {
            float desplazamiento = atras ? (-tam * 0.30f) + (i * tam * 0.62f) : (tam * 0.30f) - (i * tam * 0.62f);
            this.trazo.reset();
            if (atras) {
                this.trazo.moveTo(cx + desplazamiento + (tam * 0.55f), cy - tam * 0.85f);
                this.trazo.lineTo(cx + desplazamiento + (tam * 0.55f), cy + tam * 0.85f);
                this.trazo.lineTo(cx + desplazamiento - (tam * 0.35f), cy);
            } else {
                this.trazo.moveTo(cx + desplazamiento - (tam * 0.55f), cy - tam * 0.85f);
                this.trazo.lineTo(cx + desplazamiento - (tam * 0.55f), cy + tam * 0.85f);
                this.trazo.lineTo(cx + desplazamiento + (tam * 0.35f), cy);
            }
            this.trazo.close();
            canvas.drawPath(this.trazo, this.pincel);
        }
    }
}
