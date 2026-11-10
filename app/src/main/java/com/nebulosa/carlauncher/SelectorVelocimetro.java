package com.nebulosa.carlauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * v129: elegir qué velocímetro se ve en la pantalla principal.
 *
 * Guarda un número en las preferencias (`gauge_estilo`): 0…4 son los cinco
 * diseños y −1 significa «aleatorio» (uno distinto cada vez que se abre).
 */
final class SelectorVelocimetro {

    private static final String CLAVE = "gauge_estilo";

    static final String[] NOMBRES = {
            "Cluster completo",
            "Minimalista lineal",
            "Sobrio digital",
            "Analógico clásico",
            "Compacto (widget)",
            "Cluster con alas",
            "Aleatorio"
    };

    private static final int ESTILOS = 6;

    private SelectorVelocimetro() {
    }

    /** Estilo que hay que pintar ahora mismo (resuelve el aleatorio). */
    static int estiloActual(Context contexto) {
        int guardado = Tema.prefs(contexto).getInt(CLAVE, 0);
        if (guardado < 0) {
            return (int) (Math.random() * ESTILOS);
        }
        return Math.max(0, Math.min(GaugeView.ESTILO_ALAS, guardado));
    }

    private static String nombreGuardado(Context contexto) {
        int guardado = Tema.prefs(contexto).getInt(CLAVE, 0);
        if (guardado < 0) {
            return NOMBRES[6];
        }
        return NOMBRES[Math.max(0, Math.min(ESTILOS - 1, guardado))];
    }

    /** Pone la fila «Velocímetro» en Ajustes, la primera de la lista. */
    static void instalar(final Activity actividad) {
        try {
            View raiz = actividad.findViewById(android.R.id.content);
            ScrollView desplazable = buscarScroll(raiz);
            if (desplazable == null || desplazable.getChildCount() == 0) {
                return;
            }
            View hijo = desplazable.getChildAt(0);
            if (!(hijo instanceof LinearLayout)) {
                return;
            }
            final LinearLayout lista = (LinearLayout) hijo;
            final float densidad = actividad.getResources().getDisplayMetrics().density;

            Button boton = new Button(actividad);
            boton.setAllCaps(false);
            boton.setText("🔵 Velocímetro: " + nombreGuardado(actividad));
            boton.setTextSize(15.0f);
            boton.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Math.round(8.0f * densidad);
            boton.setLayoutParams(lp);
            boton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    abrir(actividad, boton);
                }
            });
            lista.addView(boton, 0);
        } catch (Throwable ignorado) {
            // si Ajustes cambia de estructura, simplemente no sale la fila
        }
    }

    private static ScrollView buscarScroll(View vista) {
        if (vista instanceof ScrollView) {
            return (ScrollView) vista;
        }
        if (vista instanceof ViewGroup) {
            ViewGroup grupo = (ViewGroup) vista;
            for (int i = 0; i < grupo.getChildCount(); i++) {
                ScrollView encontrado = buscarScroll(grupo.getChildAt(i));
                if (encontrado != null) {
                    return encontrado;
                }
            }
        }
        return null;
    }

    /** Diálogo con una miniatura de verdad por estilo. */
    private static void abrir(final Activity actividad, final Button boton) {
        float densidad = actividad.getResources().getDisplayMetrics().density;
        final AlertDialog[] hueco = new AlertDialog[1];

        LinearLayout contenedor = new LinearLayout(actividad);
        contenedor.setOrientation(LinearLayout.VERTICAL);
        int relleno = Math.round(10.0f * densidad);
        contenedor.setPadding(relleno, relleno, relleno, relleno);

        for (int i = 0; i < ESTILOS; i++) {
            final int estilo = i;
            LinearLayout fila = new LinearLayout(actividad);
            fila.setOrientation(LinearLayout.HORIZONTAL);
            fila.setGravity(Gravity.CENTER_VERTICAL);
            fila.setPadding(relleno, relleno, relleno, relleno);

            GaugeView muestra = new GaugeView(actividad);
            int tam = Math.round(96.0f * densidad);
            /* El estilo con alas solo se entiende en ancho: miniatura apaisada. */
            if (estilo == GaugeView.ESTILO_ALAS) {
                muestra.setLayoutParams(new LinearLayout.LayoutParams(
                        Math.round(168.0f * densidad), tam));
            } else {
                muestra.setLayoutParams(new LinearLayout.LayoutParams(tam, tam));
            }
            muestra.setEstilo(estilo);
            muestra.setColorAcento(Tema.colorAcento(actividad));
            muestra.setColoresTexto(0xFFEAF1F8, 0xFFB7C6D6);
            muestra.setRango(0.0f, 160.0f, 130.0f);
            muestra.setEtiqueta("", "km/h", 0);
            muestra.setValor(78.0f);
            if (estilo == GaugeView.ESTILO_ALAS) {
                muestra.setAlas("Autonomía", "320 km", "Batería 80 %", "Límite", "90", "Radar 500 m");
            }

            TextView nombre = new TextView(actividad);
            nombre.setText((estilo + 1) + ". " + NOMBRES[estilo]);
            nombre.setTextSize(15.0f);
            nombre.setTypeface(Typeface.DEFAULT_BOLD);
            nombre.setTextColor(0xFFEAF1F8);
            LinearLayout.LayoutParams lpNombre = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lpNombre.leftMargin = Math.round(12.0f * densidad);
            nombre.setLayoutParams(lpNombre);

            fila.addView(muestra);
            fila.addView(nombre);
            fila.setClickable(true);
            fila.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Tema.prefs(actividad).edit().putInt(CLAVE, estilo).apply();
                    boton.setText("🔵 Velocímetro: " + NOMBRES[estilo]);
                    if (hueco[0] != null) {
                        hueco[0].dismiss();
                    }
                }
            });
            contenedor.addView(fila);
        }

        TextView aleatorio = new TextView(actividad);
        aleatorio.setText((ESTILOS + 1) + ". Aleatorio: uno distinto cada vez");
        aleatorio.setTextSize(15.0f);
        aleatorio.setTextColor(0xFF7FD4FF);
        aleatorio.setPadding(relleno, relleno * 2, relleno, relleno);
        aleatorio.setClickable(true);
        aleatorio.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Tema.prefs(actividad).edit().putInt(CLAVE, -1).apply();
                boton.setText("🔵 Velocímetro: " + NOMBRES[6]);
                if (hueco[0] != null) {
                    hueco[0].dismiss();
                }
            }
        });
        contenedor.addView(aleatorio);

        ScrollView desplazable = new ScrollView(actividad);
        desplazable.addView(contenedor);

        hueco[0] = new AlertDialog.Builder(actividad)
                .setTitle("Selecciona tu velocímetro")
                .setView(desplazable)
                .setNegativeButton("Cerrar", (DialogInterface.OnClickListener) null)
                .create();
        hueco[0].show();
    }
}
