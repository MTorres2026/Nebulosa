package com.nebulosa.carlauncher;

import android.app.Activity;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.Toast;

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
            /* v142: la caja arranca VISIBLE (transparente y fuera de pantalla).
               Si nace GONE, el MapView no crea superficie, no carga el estilo y
               el mapa nunca llega a estar listo. */
            this.caja.setAlpha(0.0f);
            this.caja.setVisibility(View.VISIBLE);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(260.0f), dp(170.0f));
            lp.leftMargin = -4000;
            lp.topMargin = -4000;
            raiz.addView(this.caja, lp);
            this.mapa.reanudar();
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
        this.sitio.set(rect);
        aplicarSitio();
    }

    /** Pone la caja en su sitio si se está enseñando; si no, fuera de pantalla
     *  (sigue cargando el mapa, pero no tapa nada ni come toques). */
    private void aplicarSitio() {
        if (this.abandonado) {
            return;
        }
        try {
            ViewGroup.LayoutParams lp = this.caja.getLayoutParams();
            if (!(lp instanceof FrameLayout.LayoutParams)) {
                return;
            }
            FrameLayout.LayoutParams flp = (FrameLayout.LayoutParams) lp;
            int ancho = Math.round(this.sitio.width());
            int alto = Math.round(this.sitio.height());
            if (ancho < dp(40.0f) || alto < dp(30.0f)) {
                ancho = dp(260.0f);
                alto = dp(170.0f);
            }
            int izquierda = this.visible ? Math.round(this.sitio.left) : -4000;
            int arriba = this.visible ? Math.round(this.sitio.top) : -4000;
            if (flp.leftMargin == izquierda && flp.topMargin == arriba
                    && flp.width == ancho && flp.height == alto) {
                return;
            }
            flp.leftMargin = izquierda;
            flp.topMargin = arriba;
            flp.width = ancho;
            flp.height = alto;
            this.caja.setLayoutParams(flp);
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
            this.caja.setAlpha(ver ? 1.0f : 0.0f);
            this.caja.setVisibility(View.VISIBLE);
            aplicarSitio();
            if (ver) {
                this.mapa.reanudar();
            }
        } catch (Throwable ignorado) {
            this.caja.setAlpha(0.0f);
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
        if (SystemClock.elapsedRealtime() - this.arranque > 20000L) {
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
            this.caja.setAlpha(0.0f);
            this.caja.setVisibility(View.GONE);
        } catch (Throwable ignorado) {
        }
        try {
            this.mapa.destruir();
        } catch (Throwable ignorado) {
        }
        /* Aviso único: sirve para saber si el 3D no arranca en este equipo. */
        try {
            Toast.makeText(this.actividad,
                    "El mapa 3D no arrancó aquí: sigo con el mapa normal",
                    Toast.LENGTH_LONG).show();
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
