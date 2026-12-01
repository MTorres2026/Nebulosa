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
 * v223: elegir qué velocímetro se ve EN EL CUADRO (el que de verdad se pinta).
 *
 * Dos opciones y solo dos: el número blanco grande de siempre, o una esfera con
 * aguja en su mismo hueco. Nunca las dos a la vez. Se guarda en
 * `cuadro_velocimetro`.
 *
 * Antes esta pantalla ofrecía siete diseños, pero alimentaba un velocímetro que
 * está oculto desde la v213: la opción existía y no se veía en ninguna parte.
 */
final class SelectorVelocimetro {

    /* v223: la clave que elige el velocímetro DEL CUADRO (el que se ve de verdad).
       La antigua `gauge_estilo` pintaba un velocímetro oculto desde la v213. */
    static final String CLAVE_CUADRO = "cuadro_velocimetro";

    static final String[] NOMBRES_CUADRO = {
            "Número grande (el de siempre)",
            "Esfera con aguja"
    };


    /** v223: 0 = número blanco, 1 = esfera con aguja. */
    static int estiloCuadro(Context contexto) {
        return Tema.prefs(contexto).getInt(CLAVE_CUADRO, CuadroClusterView.ESTILO_NUMERO)
                == CuadroClusterView.ESTILO_ESFERA
                ? CuadroClusterView.ESTILO_ESFERA : CuadroClusterView.ESTILO_NUMERO;
    }

    private static String nombreCuadro(Context contexto) {
        return NOMBRES_CUADRO[estiloCuadro(contexto)];
    }

    private SelectorVelocimetro() {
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
            boton.setText("🔵 Velocímetro: " + nombreCuadro(actividad));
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

    /**
     * v223: diálogo con las dos opciones que de verdad se pintan en el cuadro.
     * La antigua lista de siete estilos no servía: alimentaba un velocímetro
     * oculto desde la v213.
     */
    private static void abrir(final Activity actividad, final Button boton) {
        float densidad = actividad.getResources().getDisplayMetrics().density;
        final AlertDialog[] hueco = new AlertDialog[1];

        LinearLayout contenedor = new LinearLayout(actividad);
        contenedor.setOrientation(LinearLayout.VERTICAL);
        int relleno = Math.round(10.0f * densidad);
        contenedor.setPadding(relleno, relleno, relleno, relleno);

        for (int i = 0; i < NOMBRES_CUADRO.length; i++) {
            final int estilo = i;
            LinearLayout fila = new LinearLayout(actividad);
            fila.setOrientation(LinearLayout.HORIZONTAL);
            fila.setGravity(Gravity.CENTER_VERTICAL);
            fila.setPadding(relleno, relleno, relleno, relleno);

            /* Miniatura: el número grande o la esfera, en cuadrado. */
            GaugeView muestra = new GaugeView(actividad);
            int tam = Math.round(96.0f * densidad);
            muestra.setLayoutParams(new LinearLayout.LayoutParams(tam, tam));
            muestra.setEstilo(estilo == CuadroClusterView.ESTILO_ESFERA
                    ? GaugeView.ESTILO_ANALOGICO : GaugeView.ESTILO_SOBRIO);
            muestra.setColorAcento(Tema.colorAcento(actividad));
            muestra.setColoresTexto(0xFFEAF1F8, 0xFFB7C6D6);
            muestra.setRango(0.0f, 160.0f, 130.0f);
            muestra.setEtiqueta("", "km/h", 0);
            muestra.setValor(78.0f);

            TextView nombre = new TextView(actividad);
            nombre.setText(NOMBRES_CUADRO[i]);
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
                    Tema.prefs(actividad).edit().putInt(CLAVE_CUADRO, estilo).apply();
                    boton.setText("🔵 Velocímetro: " + NOMBRES_CUADRO[estilo]);
                    actividad.setResult(Activity.RESULT_OK);
                    if (hueco[0] != null) {
                        hueco[0].dismiss();
                    }
                }
            });
            contenedor.addView(fila);
        }

        ScrollView desplazable = new ScrollView(actividad);
        desplazable.addView(contenedor);

        hueco[0] = new AlertDialog.Builder(actividad)
                .setTitle("Velocímetro del cuadro")
                .setView(desplazable)
                .setNegativeButton("Cerrar", (DialogInterface.OnClickListener) null)
                .create();
        hueco[0].show();
    }
}
