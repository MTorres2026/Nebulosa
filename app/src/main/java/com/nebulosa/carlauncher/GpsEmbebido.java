package com.nebulosa.carlauncher;

import android.app.ActivityView;
import android.content.Intent;
import android.view.ViewGroup;
import android.widget.FrameLayout;

/* v90: «GPS dentro de Nebulosa».

   Mete la app de mapas de siempre (Waze, Google Maps, Magic Earth…) dentro de
   la mitad derecha de esta pantalla usando ActivityView (Android 11 / API 30 o
   superior). Es la alternativa cuando el equipo no permite dos ventanas de
   verdad: aquí la app no es una ventana aparte, se dibuja dentro de Nebulosa.

   Esta clase se instancia SOLO cuando Build.VERSION.SDK_INT >= 30: en equipos
   anteriores la carga de la clase falla y el llamante lo captura y se vuelve al
   mapa propio. */
final class GpsEmbebido {

    private final android.app.Activity actividad;
    private final ViewGroup contenedor;
    private final Intent intent;
    private ActivityView vista;

    GpsEmbebido(android.app.Activity actividad, ViewGroup contenedor, Intent intent) {
        this.actividad = actividad;
        this.contenedor = contenedor;
        this.intent = intent;
    }

    void arrancar() {
        vista = new ActivityView(actividad);
        vista.setCallback(new ActivityView.StateCallback() {
            @Override
            public void onActivityViewReady(ActivityView v) {
                try {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    v.startActivity(intent);
                } catch (Throwable unused) {
                }
            }

            @Override
            public void onActivityViewDestroyed(ActivityView v) {
            }
        });
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        contenedor.addView(vista, lp);
    }

    void liberar() {
        if (vista != null) {
            try {
                vista.release();
            } catch (Throwable unused) {
            }
            vista = null;
        }
    }
}
