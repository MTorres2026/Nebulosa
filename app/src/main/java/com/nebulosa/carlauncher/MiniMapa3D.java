package com.nebulosa.carlauncher;

import android.app.Activity;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

/**
 * v140: mapa 3D de verdad (MapLibre) para el panelito de la pantalla de
 * conducción. Se coloca encima de la caja que dibuja la escena y lleva las
 * mismas flechas que avanzan por la ruta que el GPS grande.
 *
 * Todo va protegido: si MapLibre no arranca en este equipo, la vista se queda
 * oculta y el panel sigue pintado a mano como antes.
 */
final class MiniMapa3D {

    private final Activity actividad;
    private final FrameLayout caja;
    private final MapaNav3D mapa;
    private boolean iniciado;
    private boolean visible;
    private final RectF sitio = new RectF(Float.NaN, Float.NaN, Float.NaN, Float.NaN);
    private final long arranque = SystemClock.elapsedRealtime();
    private boolean abandonado;

    MiniMapa3D(Activity actividad) {
        this.actividad = actividad;
        this.caja = new FrameLayout(actividad);
        this.mapa = new MapaNav3D(actividad, this.caja);
    }

    /** Mete la caja en la raíz de la pantalla y arranca MapLibre. */
    void iniciar(ViewGroup raiz) {
        if (this.iniciado || raiz == null) {
            return;
        }
        this.iniciado = true;
        try {
            GradientDrawable fondo = new GradientDrawable();
            fondo.setColor(0xFF0E1620);
            fondo.setCornerRadius(dp(14.0f));
            this.caja.setBackground(fondo);
            this.caja.setClipToOutline(true);
            this.caja.setVisibility(View.GONE);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(260.0f), dp(170.0f));
            raiz.addView(this.caja, lp);
            this.mapa.iniciar(new Bundle());
        } catch (Throwable ignorado) {
            this.caja.setVisibility(View.GONE);
        }
    }

    /** Coloca y dimensiona la caja donde la escena dibuja el mapa. */
    void colocar(RectF rect) {
        if (this.abandonado || rect == null || rect.width() < dp(40.0f) || rect.height() < dp(30.0f)) {
            visible(false);
            return;
        }
        if (rect.left == this.sitio.left && rect.top == this.sitio.top
                && rect.right == this.sitio.right && rect.bottom == this.sitio.bottom) {
            return;
        }
        this.sitio.set(rect);
        try {
            ViewGroup.LayoutParams lp = this.caja.getLayoutParams();
            if (lp instanceof FrameLayout.LayoutParams) {
                FrameLayout.LayoutParams flp = (FrameLayout.LayoutParams) lp;
                flp.leftMargin = Math.round(rect.left);
                flp.topMargin = Math.round(rect.top);
                flp.width = Math.round(rect.width());
                flp.height = Math.round(rect.height());
                this.caja.setLayoutParams(flp);
            }
        } catch (Throwable ignorado) {
            // si no se puede recolocar, se queda como estaba
        }
    }

    void visible(boolean ver) {
        if (this.abandonado || this.visible == ver) {
            return;
        }
        this.visible = ver;
        try {
            this.caja.setVisibility(ver ? View.VISIBLE : View.GONE);
            if (ver) {
                this.mapa.reanudar();
            } else {
                this.mapa.pausar();
            }
        } catch (Throwable ignorado) {
            this.caja.setVisibility(View.GONE);
        }
    }

    boolean visibleAhora() {
        return this.visible;
    }

    /** ¿Está el mapa en condiciones de enseñarse? (estilo cargado y posición).
     *  Si en 12 s no lo ha conseguido, se rinde y se libera: el panel se queda
     *  con el mapa de siempre en vez de un hueco negro. */
    boolean listo() {
        if (this.abandonado) {
            return false;
        }
        try {
            if (this.mapa.conPosicion()) {
                return true;
            }
        } catch (Throwable ignorado) {
            // sigue intentándolo
        }
        if (SystemClock.elapsedRealtime() - this.arranque > 12000L) {
            rendirse();
        }
        return false;
    }

    private void rendirse() {
        if (this.abandonado) {
            return;
        }
        this.abandonado = true;
        this.visible = false;
        try {
            this.caja.setVisibility(View.GONE);
        } catch (Throwable ignorado) {
        }
        try {
            this.mapa.destruir();
        } catch (Throwable ignorado) {
        }
    }

    /** Le pasa la posición y la ruta, como al mapa grande. */
    void actualizar(GpsConduccion3718 gps) {
        if (gps == null) {
            return;
        }
        try {
            this.mapa.actualizar(gps.ruta(), gps.ultima(), Double.NaN, Double.NaN, true);
        } catch (Throwable ignorado) {
            // sin datos, el mapa se queda donde estaba
        }
    }

    void destruir() {
        try {
            this.mapa.destruir();
        } catch (Throwable ignorado) {
        }
        try {
            if (this.caja.getParent() instanceof ViewGroup) {
                ((ViewGroup) this.caja.getParent()).removeView(this.caja);
            }
        } catch (Throwable ignorado) {
        }
    }

    private int dp(float valor) {
        return Math.round(valor * this.actividad.getResources().getDisplayMetrics().density);
    }
}
