package com.nebulosa.carlauncher;

import android.app.Activity;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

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
    private String etapa = "";
    private TextView diagnostico;

    MiniMapa3D(Activity actividad) {
        this.actividad = actividad;
        this.caja = new FrameLayout(actividad);
        this.mapa = new MapaNav3D(actividad, this.caja);
    }

    /** Mete la caja en la raíz de la pantalla y arranca MapLibre. */
    void iniciar(ViewGroup raiz, RectF donde) {
        if (this.iniciado || raiz == null) {
            return;
        }
        if (donde != null && donde.width() > 0.0f && donde.height() > 0.0f) {
            this.sitio.set(donde);
        }
        this.iniciado = true;
        try {
            GradientDrawable fondo = new GradientDrawable();
            fondo.setColor(0xFF0E1620);
            fondo.setCornerRadius(dp(14.0f));
            this.caja.setBackground(fondo);
            this.caja.setClipToOutline(true);
            /* v143: la caja nace VISIBLE y CON TAMAÑO de verdad (pequeña, 140x90)
               dentro de la pantalla. Esconderla (GONE), sacarla fuera o dejarla
               transparente impedía que el MapView creara superficie y cargara el
               estilo: era la causa del panel negro. Cuando el mapa está listo,
               la caja se estira hasta la caja del panel. */
            this.caja.setVisibility(View.VISIBLE);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(140.0f), dp(90.0f));
            if (this.sitioIsla()) {
                lp.leftMargin = Math.max(0, Math.round(this.sitio.left));
                lp.topMargin = Math.max(0, Math.round(this.sitio.top));
            }
            raiz.addView(this.caja, lp);
            /* v143: primero onCreate (iniciar) y luego onStart/onResume; al revés
               el ciclo llegaba con el MapView todavía a null. */
            this.mapa.iniciar(new Bundle());
            this.mapa.reanudar();
            /* v145: rótulo de diagnóstico DENTRO de la caja (encima del mapa),
               para que se lea aunque la escena tape lo demás. Se quita solo
               cuando el 3D ya pinta (estado "ok" y caja visible). */
            this.diagnostico = new TextView(this.actividad);
            this.diagnostico.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 8.0f);
            this.diagnostico.setTextColor(0xFFFFD24A);
            this.diagnostico.setPadding(dp(3.0f), dp(1.0f), dp(3.0f), dp(1.0f));
            this.diagnostico.setBackgroundColor(0x99000000);
            this.diagnostico.setSingleLine(true);
            FrameLayout.LayoutParams lpTxt = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
            this.caja.addView(this.diagnostico, lpTxt);
        } catch (Throwable ignorado) {
            this.etapa = "error-init";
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
            /* Visible: toda la caja del panel. Mientras arranca: una miniatura
               en la esquina de esa misma caja (nunca fuera ni oculta). */
            int izquierda;
            int arriba;
            if (this.visible) {
                izquierda = Math.round(this.sitio.left);
                arriba = Math.round(this.sitio.top);
            } else {
                ancho = dp(140.0f);
                alto = dp(90.0f);
                izquierda = this.sitioIsla() ? Math.round(this.sitio.left) : 0;
                arriba = this.sitioIsla() ? Math.round(this.sitio.top) : 0;
            }
            if (flp.leftMargin == izquierda && flp.topMargin == arriba
                    && flp.width == ancho && flp.height == alto) {
                return;
            }
            flp.leftMargin = izquierda;
            flp.topMargin = arriba;
            flp.width = ancho;
            flp.height = alto;
            this.caja.setLayoutParams(flp);
            this.caja.bringToFront();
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
            this.caja.setVisibility(View.VISIBLE);
            aplicarSitio();
            if (ver) {
                /* v145: la escena se sube al frente (`bringToFront`) al entrar en
                   conducción, así que la caja tiene que volver a subirse ella. */
                this.caja.bringToFront();
                this.mapa.reanudar();
                this.mapa.refrescar();
            }
        } catch (Throwable ignorado) {
            this.caja.setVisibility(View.GONE);
        }
    }

    private boolean sitioIsla() {
        return !Float.isNaN(this.sitio.left) && !Float.isNaN(this.sitio.top);
    }

    /** En qué paso va, en una palabra (se enseña en el panel mientras arranca). */
    String estado() {
        if (this.abandonado) {
            return "sin-3d";
        }
        if (this.etapa.length() > 0) {
            return this.etapa;
        }
        try {
            return this.mapa.estado();
        } catch (Throwable ignorado) {
            return "error";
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
        if (SystemClock.elapsedRealtime() - this.arranque > 30000L) {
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
        if (this.diagnostico != null) {
            try {
                String texto = "3D: " + estado();
                this.diagnostico.setText(texto);
                /* v146: se deja siempre mientras se está depurando el 3D; si no,
                   el caso "dice ok y no pinta" se queda sin pistas. */
                this.diagnostico.setVisibility(View.VISIBLE);
                this.diagnostico.bringToFront();
                this.caja.bringToFront();
            } catch (Throwable ignorado) {
            }
        }
        if (gps == null) {
            return;
        }
        try {
            this.mapa.actualizar(gps.ruta(), gps.ultima(),
                    gps.tieneDestino() ? gps.destLat() : Double.NaN,
                    gps.tieneDestino() ? gps.destLon() : Double.NaN, true);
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
