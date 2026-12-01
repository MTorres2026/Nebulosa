package com.nebulosa.carlauncher;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/* v213: cuadro de accesos directos de la pantalla de inicio.
   Ocupa el hueco del velocímetro redondo de la izquierda (el velocímetro se
   queda oculto en el layout porque el código lo sigue alimentando).
   - 6 accesos (3 × 2) que elige el usuario.
   - Toca un hueco «Añadir» para elegir la app.
   - Mantén pulsado un acceso para cambiarlo o quitarlo.
   Todas las celdas tienen tamaño fijo en dp: nunca 0dp con peso (eso dejó el
   cuadro vacío en v194-v198 y v205). */
public final class AccesosInicio {

    private static final String CLAVE = "accesos_inicio_v213";
    public static final int N = 6;
    private static final int COLUMNAS = 3;
    private static final int CELDA_ANCHO_DP = 72;
    private static final int CELDA_ALTO_DP = 78;

    private final Context ctx;
    private final LinearLayout contenedor;
    private int cTexto = 0xffeaf1f8;
    private int cSec = 0xffb6c2d1;
    private int acento = 0xff5ab4f0;

    public AccesosInicio(Context ctx, LinearLayout contenedor) {
        this.ctx = ctx;
        this.contenedor = contenedor;
    }

    public void setColores(int acento, int texto, int secundario) {
        this.acento = acento;
        this.cTexto = texto;
        this.cSec = secundario;
    }

    // ------------------------------------------------------------------
    // Guardado (SharedPreferences, paquetes separados por «|»)
    // ------------------------------------------------------------------

    static String[] cargar(Context c) {
        String s = Tema.prefs(c).getString(CLAVE, "");
        String[] partes = s == null ? new String[0] : s.split("\\|", -1);
        String[] out = new String[N];
        for (int i = 0; i < N; i++) {
            out[i] = i < partes.length ? partes[i].trim() : "";
        }
        return out;
    }

    static void guardar(Context c, String[] a) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < N; i++) {
            if (i > 0) sb.append('|');
            sb.append(a[i] == null ? "" : a[i]);
        }
        Tema.prefs(c).edit().putString(CLAVE, sb.toString()).commit();
    }

    // ------------------------------------------------------------------
    // Pintado
    // ------------------------------------------------------------------

    public void recargar() {
        if (contenedor == null) return;
        contenedor.removeAllViews();
        String[] accesos = cargar(ctx);
        PackageManager pm = ctx.getPackageManager();
        LinearLayout fila = null;
        for (int i = 0; i < N; i++) {
            if (i % COLUMNAS == 0) {
                fila = new LinearLayout(ctx);
                fila.setOrientation(LinearLayout.HORIZONTAL);
                fila.setGravity(Gravity.CENTER_HORIZONTAL);
                fila.setLayoutParams(new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                contenedor.addView(fila);
            }
            String pkg = accesos[i];
            Drawable icono = null;
            String etiqueta = null;
            if (!TextUtils.isEmpty(pkg)) {
                try {
                    icono = pm.getApplicationIcon(pkg);
                    etiqueta = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
                } catch (Exception e) {
                    icono = null; // app desinstalada: el hueco vuelve a «Añadir»
                }
            }
            fila.addView(crearCelda(i, icono == null ? null : pkg, icono, etiqueta));
        }
    }

    private View crearCelda(final int idx, final String pkg, Drawable icono, final String etiqueta) {
        LinearLayout celda = new LinearLayout(ctx);
        celda.setOrientation(LinearLayout.VERTICAL);
        celda.setGravity(Gravity.CENTER);
        celda.setClickable(true);
        celda.setFocusable(true);
        celda.setBackgroundResource(R.drawable.tile_bg);
        celda.setPadding(dp(3), dp(6), dp(3), dp(4));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(CELDA_ANCHO_DP), dp(CELDA_ALTO_DP));
        lp.setMargins(dp(3), dp(3), dp(3), dp(3));
        celda.setLayoutParams(lp);

        ImageView iv = new ImageView(ctx);
        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(40), dp(40)));
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);

        TextView tv = new TextView(ctx);
        tv.setTextSize(11f);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(0, dp(4), 0, 0);
        tv.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        if (pkg != null) {
            iv.setImageDrawable(icono);
            tv.setText(etiqueta);
            tv.setTextColor(cTexto);
            celda.setContentDescription(etiqueta);
            celda.setOnClickListener(v -> abrir(pkg));
            celda.setOnLongClickListener(v -> {
                menuCelda(idx, etiqueta);
                return true;
            });
        } else {
            iv.setImageResource(android.R.drawable.ic_input_add);
            iv.setImageTintList(ColorStateList.valueOf(acento));
            iv.setAlpha(0.75f);
            tv.setText("Añadir");
            tv.setTextColor(cSec);
            celda.setContentDescription("Añadir acceso directo");
            celda.setOnClickListener(v -> elegirApp(idx));
        }
        celda.addView(iv);
        celda.addView(tv);
        return celda;
    }

    private void abrir(String pkg) {
        try {
            Intent i = ctx.getPackageManager().getLaunchIntentForPackage(pkg);
            if (i == null) {
                Toast.makeText(ctx, "No se puede abrir esta app", Toast.LENGTH_SHORT).show();
                return;
            }
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Exception e) {
            Toast.makeText(ctx, "No se puede abrir esta app", Toast.LENGTH_SHORT).show();
        }
    }

    private void menuCelda(final int idx, String etiqueta) {
        new AlertDialog.Builder(ctx)
                .setTitle(etiqueta)
                .setItems(new String[]{"Cambiar aplicación", "Quitar acceso"}, (d, which) -> {
                    if (which == 0) {
                        elegirApp(idx);
                    } else {
                        String[] a = cargar(ctx);
                        a[idx] = "";
                        guardar(ctx, a);
                        recargar();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private static final class Opcion implements Comparable<Opcion> {
        final String pkg;
        final String etiqueta;
        final Drawable icono;

        Opcion(String pkg, String etiqueta, Drawable icono) {
            this.pkg = pkg;
            this.etiqueta = etiqueta;
            this.icono = icono;
        }

        @Override
        public int compareTo(Opcion o) {
            return etiqueta.compareToIgnoreCase(o.etiqueta);
        }

        @Override
        public String toString() {
            return etiqueta;
        }
    }

    private void elegirApp(final int idx) {
        PackageManager pm = ctx.getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN);
        main.addCategory(Intent.CATEGORY_LAUNCHER);
        final List<Opcion> lista = new ArrayList<>();
        try {
            for (ResolveInfo ri : pm.queryIntentActivities(main, 0)) {
                String p = ri.activityInfo.packageName;
                if (p.equals(ctx.getPackageName())) continue;
                boolean repetida = false;
                for (Opcion o : lista) {
                    if (o.pkg.equals(p)) { repetida = true; break; }
                }
                if (repetida) continue;
                lista.add(new Opcion(p, String.valueOf(ri.loadLabel(pm)), ri.loadIcon(pm)));
            }
        } catch (Exception ignorado) {
            // sin lista: se avisa abajo
        }
        if (lista.isEmpty()) {
            Toast.makeText(ctx, "No hay aplicaciones para elegir", Toast.LENGTH_SHORT).show();
            return;
        }
        Collections.sort(lista);
        final int tam = dp(36);
        ArrayAdapter<Opcion> adaptador = new ArrayAdapter<Opcion>(ctx, android.R.layout.select_dialog_item, android.R.id.text1, lista) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View v = super.getView(position, convertView, parent);
                TextView t = (TextView) v.findViewById(android.R.id.text1);
                Drawable d = lista.get(position).icono;
                if (d != null) {
                    d = d.mutate();
                    d.setBounds(0, 0, tam, tam);
                }
                t.setCompoundDrawables(d, null, null, null);
                t.setCompoundDrawablePadding(dp(14));
                return v;
            }
        };
        new AlertDialog.Builder(ctx)
                .setTitle("Elige la aplicación")
                .setAdapter(adaptador, (d, which) -> {
                    String[] a = cargar(ctx);
                    a[idx] = lista.get(which).pkg;
                    guardar(ctx, a);
                    recargar();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private int dp(int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }
}
