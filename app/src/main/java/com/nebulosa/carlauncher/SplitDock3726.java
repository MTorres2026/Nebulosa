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
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;

/* v100: el botón «Split» enseña los accesos directos con su icono (no una lista
   de texto).
   v101: además de los accesos de la app Split, Nebulosa puede crear sus
   propios pares (elige app izquierda y app derecha) y lanzarlos ella misma con
   las dos mitades de Android, sin depender de que la app Split deje crear
   pares nuevos desde fuera. */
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

    public SplitDock3726(Activity activity) {
        this.a = activity;
    }

    @Override // android.view.View.OnClickListener
    public void onClick(View view) {
        mostrar();
    }

    private void mostrar() {
        final Activity actividad = this.a;
        List entradas = AccesosSplit.entradasDock3731(actividad);
        List<ParesNebulosa.Par> propios = ParesNebulosa.leer(actividad);
        if ((entradas == null || entradas.isEmpty()) && propios.isEmpty()) {
            preguntarCreacion();
            return;
        }
        float densidad = actividad.getResources().getDisplayMetrics().density;
        int pad = Math.round(14.0f * densidad);
        int colorTexto = Tema.esClaro(actividad) ? 0xFF1B2430 : 0xFFE8ECF2;

        LinearLayout fila = new LinearLayout(actividad);
        fila.setOrientation(LinearLayout.HORIZONTAL);
        fila.setPadding(pad, pad, pad, pad);

        final AlertDialog[] referencia = new AlertDialog[1];

        /* Pares propios de Nebulosa (siempre funcionan). */
        for (int i = 0; i < propios.size(); i++) {
            final ParesNebulosa.Par par = propios.get(i);
            Drawable icono = ParesNebulosa.iconoDe(actividad, par);
            fila.addView(celda(actividad, par.nombre, icono, colorTexto, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (referencia[0] != null) {
                        referencia[0].dismiss();
                    }
                    ParesNebulosa.lanzar(actividad, par);
                }
            }, new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    if (referencia[0] != null) {
                        referencia[0].dismiss();
                    }
                    new AlertDialog.Builder(actividad)
                            .setTitle(par.nombre)
                            .setItems(new String[]{"Abrir el par", "Quitar este par"}, new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialogInterface, int i) {
                                    if (i == 0) {
                                        ParesNebulosa.lanzar(actividad, par);
                                    } else {
                                        ParesNebulosa.borrar(actividad, par);
                                        Toast.makeText(actividad, "Par quitado", 0).show();
                                        mostrar();
                                    }
                                }
                            })
                            .setNegativeButton("Cerrar", null)
                            .show();
                    return true;
                }
            }));
        }

        /* Accesos de la app Split. */
        int maximo = entradas == null ? 0 : Math.min(entradas.size(), 8);
        for (int i = 0; i < maximo; i++) {
            final AccesosSplit.Entrada entrada = (AccesosSplit.Entrada) entradas.get(i);
            Drawable dibujo = AccesosSplit.iconoEntrada(actividad, entrada);
            fila.addView(celda(actividad, entrada.etiqueta, dibujo, colorTexto, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (referencia[0] != null) {
                        referencia[0].dismiss();
                    }
                    boolean abierto = AccesosSplit.lanzar(actividad, entrada);
                    if (!abierto) {
                        AccesosSplit.mostrarDiagnostico(actividad, AccesosSplit.paqueteFuente(actividad),
                                AccesosSplit.entradasDock3731(actividad), null);
                    }
                }
            }, new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    if (referencia[0] != null) {
                        referencia[0].dismiss();
                    }
                    return AccesosSplit.mostrarOpcionesPublico(actividad, entrada, null);
                }
            }));
        }

        HorizontalScrollView desplazable = new HorizontalScrollView(actividad);
        desplazable.addView(fila);

        AlertDialog.Builder constructor = new AlertDialog.Builder(actividad)
                .setTitle("Split · toca un acceso")
                .setView(desplazable)
                .setNeutralButton("Crear par", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int i) {
                        preguntarCreacion();
                    }
                })
                .setNegativeButton("Cerrar", (DialogInterface.OnClickListener) null);
        if (!AccesosSplit.nebulosaConstaComoHome(actividad)) {
            constructor.setMessage("Para abrir los accesos de la app Split, Nebulosa tiene que ser la pantalla de inicio. Los pares propios de Nebulosa funcionan igualmente.");
            constructor.setPositiveButton("Hacer HOME", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialogInterface, int i) {
                    AccesosSplit.pedirNebulosaComoHome(actividad);
                }
            });
        }
        referencia[0] = constructor.show();
    }

    /* v101: dos maneras de crear un par, dichas en claro. */
    private void preguntarCreacion() {
        new AlertDialog.Builder(this.a)
                .setTitle("Crear un par")
                .setItems(new String[]{
                        "Par propio de Nebulosa (elige 2 apps)",
                        "Con la app Split (Waze, Maps…)…"
                }, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int i) {
                        if (i == 0) {
                            ParesNebulosa.crear(a, new Runnable() {
                                @Override
                                public void run() {
                                    mostrar();
                                }
                            });
                        } else {
                            AccesosSplit.abrirCreador(a, new Runnable() {
                                @Override
                                public void run() {
                                    mostrar();
                                }
                            });
                        }
                    }
                })
                .setNegativeButton("Cerrar", null)
                .show();
    }

    private LinearLayout celda(Activity actividad, String etiqueta, Drawable icono, int colorTexto,
                               View.OnClickListener alTocar, View.OnLongClickListener alMantener) {
        float densidad = actividad.getResources().getDisplayMetrics().density;
        int pad = Math.round(14.0f * densidad);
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
        celda.setContentDescription(etiqueta);

        ImageView vistaIcono = new ImageView(actividad);
        vistaIcono.setLayoutParams(new LinearLayout.LayoutParams(
                Math.round(46.0f * densidad), Math.round(46.0f * densidad)));
        if (icono != null) {
            vistaIcono.setImageDrawable(icono);
        }
        celda.addView(vistaIcono);

        TextView texto = new TextView(actividad);
        texto.setText(etiqueta);
        texto.setTextSize(11.0f);
        texto.setTextColor(colorTexto);
        texto.setGravity(Gravity.CENTER);
        texto.setMaxLines(2);
        texto.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams lpTexto = new LinearLayout.LayoutParams(-1, -2);
        lpTexto.topMargin = Math.round(4.0f * densidad);
        texto.setLayoutParams(lpTexto);
        celda.addView(texto);

        celda.setOnClickListener(alTocar);
        if (alMantener != null) {
            celda.setOnLongClickListener(alMantener);
        }
        return celda;
    }
}
