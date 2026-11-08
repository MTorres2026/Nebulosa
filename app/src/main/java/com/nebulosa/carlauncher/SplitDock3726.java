package com.nebulosa.carlauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;

/* v100: el botón «Split» ya no enseña una lista de texto con los nombres de los
   accesos: abre un panel con los MISMOS accesos directos de siempre (icono y
   nombre), igual que la tarjeta Split de la pantalla principal. Tocar uno abre
   el par; si Android no deja, se muestra el diagnóstico en vez de no hacer
   nada. */
public class SplitDock3726 implements View.OnClickListener {
    private final Activity a;

    public class Crear implements DialogInterface.OnClickListener {
        private final Activity a;

        public Crear(Activity activity) {
            this.a = activity;
        }

        @Override // android.content.DialogInterface.OnClickListener
        public void onClick(DialogInterface dialogInterface, int i) {
            AccesosSplit.abrirCreador(this.a, null);
        }
    }

    public class Eleccion implements DialogInterface.OnClickListener {
        private final Activity a;
        private final List l;

        public Eleccion(Activity activity, List list) {
            this.a = activity;
            this.l = list;
        }

        @Override // android.content.DialogInterface.OnClickListener
        public void onClick(DialogInterface dialogInterface, int i) {
            AccesosSplit.lanzar(this.a, (AccesosSplit.Entrada) this.l.get(i));
        }
    }

    public SplitDock3726(Activity activity) {
        this.a = activity;
    }

    @Override // android.view.View.OnClickListener
    public void onClick(View view) {
        final Activity actividad = this.a;
        List entradas = AccesosSplit.entradasDock3731(actividad);
        if (entradas == null || entradas.isEmpty()) {
            AccesosSplit.abrirCreador(actividad, null);
            return;
        }
        final List lista = entradas;
        float densidad = actividad.getResources().getDisplayMetrics().density;
        int pad = Math.round(14.0f * densidad);
        int colorTexto = Tema.esClaro(actividad) ? 0xFF1B2430 : 0xFFE8ECF2;

        LinearLayout fila = new LinearLayout(actividad);
        fila.setOrientation(LinearLayout.HORIZONTAL);
        fila.setPadding(pad, pad, pad, pad);

        final AlertDialog[] referencia = new AlertDialog[1];
        int maximo = Math.min(lista.size(), 8);
        for (int i = 0; i < maximo; i++) {
            final AccesosSplit.Entrada entrada = (AccesosSplit.Entrada) lista.get(i);
            LinearLayout celda = new LinearLayout(actividad);
            celda.setOrientation(LinearLayout.VERTICAL);
            celda.setGravity(Gravity.CENTER);
            celda.setClickable(true);
            celda.setFocusable(true);
            celda.setBackgroundResource(Tema.esClaro(actividad) ? R.drawable.card_clara : R.drawable.card);
            celda.setPadding(pad / 2, pad / 2, pad / 2, pad / 2);
            LinearLayout.LayoutParams lpCelda = new LinearLayout.LayoutParams(
                    Math.round(96.0f * densidad), Math.round(116.0f * densidad));
            lpCelda.rightMargin = Math.round(10.0f * densidad);
            celda.setLayoutParams(lpCelda);
            celda.setContentDescription(entrada.etiqueta);

            ImageView icono = new ImageView(actividad);
            icono.setLayoutParams(new LinearLayout.LayoutParams(
                    Math.round(46.0f * densidad), Math.round(46.0f * densidad)));
            Drawable dibujo = AccesosSplit.iconoEntrada(actividad, entrada);
            if (dibujo != null) {
                icono.setImageDrawable(dibujo);
            }
            celda.addView(icono);

            TextView texto = new TextView(actividad);
            texto.setText(entrada.etiqueta);
            texto.setTextSize(11.0f);
            texto.setTextColor(colorTexto);
            texto.setGravity(Gravity.CENTER);
            texto.setMaxLines(2);
            texto.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams lpTexto = new LinearLayout.LayoutParams(-1, -2);
            lpTexto.topMargin = Math.round(4.0f * densidad);
            texto.setLayoutParams(lpTexto);
            celda.addView(texto);

            celda.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (referencia[0] != null) {
                        referencia[0].dismiss();
                    }
                    boolean abierto = AccesosSplit.lanzar(actividad, entrada);
                    if (!abierto) {
                        /* Antes esto se quedaba en un aviso; ahora se explica qué
                           falta (HOME, permiso de accesos, app Split). */
                        AccesosSplit.mostrarDiagnostico(actividad, AccesosSplit.paqueteFuente(actividad),
                                AccesosSplit.entradasDock3731(actividad), null);
                    }
                }
            });
            celda.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    if (referencia[0] != null) {
                        referencia[0].dismiss();
                    }
                    return AccesosSplit.mostrarOpcionesPublico(actividad, entrada, null);
                }
            });
            fila.addView(celda);
        }

        HorizontalScrollView desplazable = new HorizontalScrollView(actividad);
        desplazable.addView(fila);

        AlertDialog.Builder constructor = new AlertDialog.Builder(actividad)
                .setTitle("Split · toca un acceso")
                .setView(desplazable)
                .setNeutralButton("Crear par", new Crear(actividad))
                .setNegativeButton("Cerrar", (DialogInterface.OnClickListener) null);
        if (!AccesosSplit.nebulosaConstaComoHome(actividad)) {
            constructor.setMessage("Para abrir estos accesos, Nebulosa tiene que ser la pantalla de inicio. Pulsa «Hacer HOME».");
            constructor.setPositiveButton("Hacer HOME", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialogInterface, int i) {
                    AccesosSplit.pedirNebulosaComoHome(actividad);
                }
            });
        }
        referencia[0] = constructor.show();
    }
}
