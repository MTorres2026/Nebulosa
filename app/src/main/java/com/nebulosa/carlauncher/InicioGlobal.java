package com.nebulosa.carlauncher;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;

/**
 * v125: botón «Inicio» en todas las pantallas de Nebulosa.
 *
 * Se instala una sola vez desde {@link CrashApp3721} y engancha el botón a cada
 * pantalla que se abre (menos el propio inicio y la pantalla de error). Un toque:
 * cierra la ruta y la voz, y vuelve al inicio sin dejar nada funcionando detrás.
 */
final class InicioGlobal implements Application.ActivityLifecycleCallbacks {

    private static final String ETIQUETA = "nebulosa_boton_inicio";
    /** Extra que MainActivity mira para apagar la ruta al llegar. */
    static final String EXTRA = "volver_inicio";

    private InicioGlobal() {
    }

    static void instalar(Application aplicacion) {
        try {
            aplicacion.registerActivityLifecycleCallbacks(new InicioGlobal());
        } catch (Throwable ignorado) {
            // sin botón, pero la app funciona
        }
    }

    @Override
    public void onActivityCreated(Activity actividad, Bundle estado) {
    }

    @Override
    public void onActivityStarted(Activity actividad) {
    }

    @Override
    public void onActivityResumed(Activity actividad) {
        try {
            ponerBoton(actividad);
        } catch (Throwable ignorado) {
            // si esta pantalla no admite la vista encima, se sigue sin botón
        }
    }

    @Override
    public void onActivityPaused(Activity actividad) {
    }

    @Override
    public void onActivityStopped(Activity actividad) {
    }

    @Override
    public void onActivitySaveInstanceState(Activity actividad, Bundle estado) {
    }

    @Override
    public void onActivityDestroyed(Activity actividad) {
    }

    private void ponerBoton(final Activity actividad) {
        if (actividad instanceof MainActivity || actividad instanceof CrashView3721) {
            return;
        }
        View raiz = actividad.getWindow().getDecorView();
        if (!(raiz instanceof FrameLayout)) {
            return;
        }
        FrameLayout contenedor = (FrameLayout) raiz;
        if (contenedor.findViewWithTag(ETIQUETA) != null) {
            return;
        }
        float densidad = actividad.getResources().getDisplayMetrics().density;
        final int lado = Math.round(46.0f * densidad);

        Button boton = new Button(actividad);
        boton.setTag(ETIQUETA);
        boton.setText("⌂");
        boton.setTextSize(20.0f);
        boton.setTextColor(0xFFEAF1F8);
        boton.setAllCaps(false);
        boton.setPadding(0, 0, 0, 0);
        boton.setMinWidth(0);
        boton.setMinimumWidth(0);
        boton.setMinHeight(0);
        boton.setMinimumHeight(0);
        GradientDrawable fondo = new GradientDrawable();
        fondo.setShape(GradientDrawable.OVAL);
        fondo.setColor(0xD90E1620);
        fondo.setStroke(Math.round(1.5f * densidad), 0xFF4FC3F7);
        boton.setBackground(fondo);
        boton.setContentDescription("Volver al inicio");
        boton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                irAlInicio(actividad);
            }
        });

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(lado, lado);
        lp.gravity = Gravity.TOP | Gravity.END;
        lp.topMargin = Math.round(8.0f * densidad);
        lp.rightMargin = Math.round(8.0f * densidad);
        boton.setLayoutParams(lp);
        boton.setAlpha(0.85f);
        boton.setElevation(6.0f * densidad);
        contenedor.addView(boton);
    }

    /** Cierra lo que haya abierto y vuelve al inicio de Nebulosa. */
    static void irAlInicio(Activity actividad) {
        try {
            Intent intent = new Intent(actividad, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            intent.putExtra(EXTRA, true);
            actividad.startActivity(intent);
        } catch (Throwable ignorado) {
            // si no se puede abrir, al menos se cierra esta pantalla
        }
        try {
            actividad.finish();
        } catch (Throwable ignorado) {
            // nada
        }
    }
}
