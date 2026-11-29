package com.nebulosa.carlauncher;

import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/* v87 (3.8.0): panel izquierdo de la pantalla principal.
   - Cuadro de 6 accesos directos (3 × 2) que elige el usuario.
   - Cuadro de batería: % y km restantes. Sin OBD, se ajusta a mano tocando el
     cuadro (el % real que marca el coche y, opcional, los km que marca el
     coche para calibrar el consumo). Después Nebulosa descuenta con los km
     recorridos por GPS.
   - Registro (bateria_log.csv): se guarda cada pocos minutos, al pausar, al
     apagar y al ajustar. Al arrancar se lee la última línea y se restaura el %
     (el Carlinkit suele perder la corriente de golpe al apagar el coche, por
     eso no basta con guardar al apagar). */
public final class PanelInicio3800 {

    static final String K_ACCESOS = "accesos_inicio_v1";
    static final int N_ACCESOS = 6;
    private static final String LOG = "bateria_log.csv";
    private static final int LOG_MAX_LINEAS = 400;
    private static final long LOG_INTERVALO_MS = 5L * 60L * 1000L;

    private final MainActivity act;
    private final LinearLayout gridAccesos;
    private final View tarjetaAccesos;
    private final LinearLayout tarjetaBateria;

    private TextView tvTituloAcc;
    private TextView tvTituloBat;
    private TextView tvPct;
    private TextView tvKm;
    private TextView tvKmLbl;
    private TextView tvEstado;
    private ProgressBar pbBat;

    private int cTexto = 0xffeaf1f8;
    private int cSec = 0xffb6c2d1;
    private int acento = 0xff5ab4f0;

    private long ultimoLogMs = 0L;
    private int ultimoPctLog = -1;
    private BroadcastReceiver receptorApagado;

    public PanelInicio3800(MainActivity act, View tarjetaAccesos, LinearLayout gridAccesos, LinearLayout tarjetaBateria) {
        this.act = act;
        this.tarjetaAccesos = tarjetaAccesos;
        this.gridAccesos = gridAccesos;
        this.tarjetaBateria = tarjetaBateria;
        construirTarjetaBateria();
        registrarApagado();
    }

    // ------------------------------------------------------------------
    // Accesos directos
    // ------------------------------------------------------------------

    static String[] cargarAccesos(Context c) {
        String s = Tema.prefs(c).getString(K_ACCESOS, "");
        String[] out = new String[N_ACCESOS];
        String[] partes = s == null ? new String[0] : s.split("\\|", -1);
        for (int i = 0; i < N_ACCESOS; i++) {
            out[i] = i < partes.length ? partes[i].trim() : "";
        }
        return out;
    }

    static void guardarAccesos(Context c, String[] a) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < N_ACCESOS; i++) {
            if (i > 0) sb.append('|');
            sb.append(a[i] == null ? "" : a[i]);
        }
        Tema.prefs(c).edit().putString(K_ACCESOS, sb.toString()).apply();
    }

    public void recargarAccesos() {
        if (gridAccesos == null) return;
        gridAccesos.removeAllViews();
        String[] accesos = cargarAccesos(act);
        PackageManager pm = act.getPackageManager();
        for (int fila = 0; fila < 2; fila++) {
            LinearLayout row = new LinearLayout(act);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams lpRow = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
            row.setLayoutParams(lpRow);
            for (int col = 0; col < 3; col++) {
                final int idx = fila * 3 + col;
                String pkg = accesos[idx];
                Drawable icono = null;
                String etiqueta = null;
                if (!TextUtils.isEmpty(pkg)) {
                    try {
                        icono = pm.getApplicationIcon(pkg);
                        etiqueta = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
                    } catch (Exception e) {
                        icono = null;
                    }
                }
                row.addView(crearCelda(idx, icono == null ? null : pkg, icono, etiqueta));
            }
            gridAccesos.addView(row);
        }
    }

    private View crearCelda(final int idx, final String pkg, Drawable icono, final String etiqueta) {
        LinearLayout celda = new LinearLayout(act);
        celda.setOrientation(LinearLayout.VERTICAL);
        celda.setGravity(Gravity.CENTER);
        celda.setClickable(true);
        celda.setFocusable(true);
        celda.setBackgroundResource(R.drawable.tile_bg);
        celda.setPadding(dp(4), dp(6), dp(4), dp(4));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        lp.setMargins(dp(3), dp(3), dp(3), dp(3));
        celda.setLayoutParams(lp);

        ImageView iv = new ImageView(act);
        LinearLayout.LayoutParams lpIv = new LinearLayout.LayoutParams(dp(44), dp(44));
        iv.setLayoutParams(lpIv);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        TextView tv = new TextView(act);
        tv.setTextSize(11f);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(0, dp(3), 0, 0);

        if (pkg != null) {
            iv.setImageDrawable(icono);
            tv.setText(etiqueta);
            tv.setTextColor(cTexto);
            celda.setContentDescription(etiqueta);
            celda.setOnClickListener(v -> act.lanzarAccesoInicio3800(pkg));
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

    private void menuCelda(final int idx, String etiqueta) {
        new AlertDialog.Builder(act)
                .setTitle(etiqueta)
                .setItems(new String[]{"Cambiar aplicación", "Quitar acceso"}, (d, which) -> {
                    if (which == 0) {
                        elegirApp(idx);
                    } else {
                        String[] a = cargarAccesos(act);
                        a[idx] = "";
                        guardarAccesos(act, a);
                        recargarAccesos();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private static final class AppItem {
        final String pkg;
        final String etiqueta;
        final Drawable icono;

        AppItem(String pkg, String etiqueta, Drawable icono) {
            this.pkg = pkg;
            this.etiqueta = etiqueta;
            this.icono = icono;
        }

        @Override
        public String toString() {
            return etiqueta;
        }
    }

    private void elegirApp(final int idx) {
        PackageManager pm = act.getPackageManager();
        Intent i = new Intent(Intent.ACTION_MAIN);
        i.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> lista = pm.queryIntentActivities(i, 0);
        final List<AppItem> apps = new ArrayList<>();
        List<String> vistos = new ArrayList<>();
        for (ResolveInfo ri : lista) {
            String p = ri.activityInfo.packageName;
            if (p.equals(act.getPackageName()) || vistos.contains(p)) continue;
            vistos.add(p);
            apps.add(new AppItem(p, String.valueOf(ri.loadLabel(pm)), ri.loadIcon(pm)));
        }
        Collections.sort(apps, (a, b) -> a.etiqueta.compareToIgnoreCase(b.etiqueta));
        if (apps.isEmpty()) {
            Toast.makeText(act, "No hay aplicaciones", Toast.LENGTH_SHORT).show();
            return;
        }
        ArrayAdapter<AppItem> ad = new ArrayAdapter<AppItem>(act, android.R.layout.simple_list_item_1, apps) {
            @Override
            public View getView(int pos, View conv, ViewGroup parent) {
                TextView tv = (TextView) super.getView(pos, conv, parent);
                AppItem it = getItem(pos);
                Drawable d = it.icono;
                if (d != null) {
                    d = d.getConstantState() != null ? d.getConstantState().newDrawable().mutate() : d;
                    d.setBounds(0, 0, dp(36), dp(36));
                }
                tv.setCompoundDrawables(d, null, null, null);
                tv.setCompoundDrawablePadding(dp(14));
                tv.setTextSize(16f);
                return tv;
            }
        };
        new AlertDialog.Builder(act)
                .setTitle("Acceso directo " + (idx + 1))
                .setAdapter(ad, (d, which) -> {
                    String[] a = cargarAccesos(act);
                    a[idx] = apps.get(which).pkg;
                    guardarAccesos(act, a);
                    recargarAccesos();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    // ------------------------------------------------------------------
    // Batería
    // ------------------------------------------------------------------

    private void construirTarjetaBateria() {
        if (tarjetaBateria == null) return;
        tarjetaBateria.removeAllViews();
        tarjetaBateria.setOrientation(LinearLayout.VERTICAL);
        tarjetaBateria.setClickable(true);
        tarjetaBateria.setFocusable(true);
        tarjetaBateria.setContentDescription("Batería: toca para ajustar");

        tvTituloBat = texto("BATERÍA", 12f, true);
        tarjetaBateria.addView(tvTituloBat);

        tvPct = texto("-- %", 30f, true);
        tvPct.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lpPct = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        tvPct.setLayoutParams(lpPct);
        tarjetaBateria.addView(tvPct);

        pbBat = new ProgressBar(act, null, android.R.attr.progressBarStyleHorizontal);
        pbBat.setMax(100);
        pbBat.setProgress(0);
        LinearLayout.LayoutParams lpPb = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(10));
        lpPb.setMargins(0, dp(2), 0, dp(6));
        pbBat.setLayoutParams(lpPb);
        tarjetaBateria.addView(pbBat);

        tvKm = texto("-- km", 22f, true);
        tvKm.setGravity(Gravity.CENTER);
        tarjetaBateria.addView(tvKm);
        tvKmLbl = texto("autonomía", 11f, false);
        tvKmLbl.setGravity(Gravity.CENTER);
        tarjetaBateria.addView(tvKmLbl);

        tvEstado = texto("Toca para ajustar", 10f, false);
        tvEstado.setGravity(Gravity.CENTER);
        tvEstado.setPadding(0, dp(4), 0, 0);
        tarjetaBateria.addView(tvEstado);

        tarjetaBateria.setOnClickListener(v -> dialogoAjuste());
        tarjetaBateria.setOnLongClickListener(v -> {
            verRegistro();
            return true;
        });
    }

    private TextView texto(String s, float sp, boolean negrita) {
        TextView tv = new TextView(act);
        tv.setText(s);
        tv.setTextSize(sp);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        if (negrita) tv.setTypeface(tv.getTypeface(), android.graphics.Typeface.BOLD);
        tv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return tv;
    }

    /* Colores del tema activo (claro/oscuro/acento) y fondo de tarjeta. */
    public void aplicarTema(int cTexto, int cSec, int acento, int fondoTarjeta) {
        this.cTexto = cTexto;
        this.cSec = cSec;
        this.acento = acento;
        if (tarjetaAccesos != null) tarjetaAccesos.setBackgroundResource(fondoTarjeta);
        if (tarjetaBateria != null) tarjetaBateria.setBackgroundResource(fondoTarjeta);
        if (tvTituloBat != null) {
            tvTituloBat.setTextColor(acento);
            tvPct.setTextColor(cTexto);
            tvKm.setTextColor(cTexto);
            tvKmLbl.setTextColor(cSec);
            tvEstado.setTextColor(cSec);
        }
        if (tarjetaAccesos instanceof ViewGroup) {
            View t = ((ViewGroup) tarjetaAccesos).getChildAt(0);
            if (t instanceof TextView) ((TextView) t).setTextColor(acento);
        }
        recargarAccesos();
    }

    public void actualizar(float metrosTotalesVivos) {
        if (tvPct == null) return;
        if (!Tema.esEv(act)) {
            tvTituloBat.setText("BATERÍA");
            tvPct.setText("-- %");
            tvKm.setText("-- km");
            tvEstado.setText("Solo para eléctrico");
            pbBat.setProgress(0);
            return;
        }
        EstadoBateriaEv bat = EstadoBateriaEv.obtener(act, metrosTotalesVivos);
        if (Float.isNaN(bat.pct)) {
            tvPct.setText("-- %");
            tvKm.setText("-- km");
            tvEstado.setText("Toca y pon tu % real");
            pbBat.setProgress(0);
            return;
        }
        int pct = Math.round(bat.pct);
        tvPct.setText((bat.estimada ? "~" : "") + pct + " %");
        float km = EstadoBateriaEv.autonomiaKm(act, bat.pct);
        if (Tema.usarMph(act)) {
            tvKm.setText(Math.round(km * 0.621371f) + " mi");
        } else {
            tvKm.setText(Math.round(km) + " km");
        }
        pbBat.setProgress(pct);
        int color = pct > 50 ? 0xff3ddc84 : (pct > 20 ? 0xffffb300 : 0xffff5252);
        pbBat.setProgressTintList(ColorStateList.valueOf(color));
        tvEstado.setText(bat.estimada ? "Estimado · toca para ajustar" : "Dato real OBD");
    }

    private void dialogoAjuste() {
        if (!Tema.esEv(act)) {
            Toast.makeText(act, "El cuadro de batería es para vehículo eléctrico (Ajustes)", Toast.LENGTH_LONG).show();
            return;
        }
        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(10), dp(22), 0);

        TextView l1 = new TextView(act);
        l1.setText("Batería que marca el coche (%)");
        box.addView(l1);
        final EditText etPct = new EditText(act);
        etPct.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        etPct.setHint("Ej.: 78");
        EstadoBateriaEv actual = EstadoBateriaEv.obtener(act, act.metrosTotalesVivos3800());
        if (!Float.isNaN(actual.pct)) etPct.setText(String.valueOf(Math.round(actual.pct)));
        etPct.setSelectAllOnFocus(true);
        box.addView(etPct);

        TextView l2 = new TextView(act);
        l2.setText("Km que marca el coche (opcional, calibra el consumo)");
        l2.setPadding(0, dp(10), 0, 0);
        box.addView(l2);
        final EditText etKm = new EditText(act);
        etKm.setInputType(InputType.TYPE_CLASS_NUMBER);
        etKm.setHint("Ej.: 350");
        box.addView(etKm);

        TextView info = new TextView(act);
        info.setTextSize(12f);
        info.setPadding(0, dp(8), 0, 0);
        info.setText(String.format(Locale.getDefault(),
                "Batería: %.1f kWh · consumo: %.1f kWh/100 km.\nDespués Nebulosa descuenta con los km recorridos.\nMantén pulsado el cuadro para ver el registro.",
                Tema.capacidadEvKwh(act), Tema.consumoEvWhKm(act) / 10f));
        box.addView(info);

        ScrollView sv = new ScrollView(act);
        sv.addView(box);

        new AlertDialog.Builder(act)
                .setTitle("Ajustar batería")
                .setView(sv)
                .setPositiveButton("Guardar", (d, w) -> {
                    float pct = leer(etPct);
                    if (Float.isNaN(pct) || pct < 0f || pct > 100f) {
                        Toast.makeText(act, "Pon un porcentaje entre 0 y 100", Toast.LENGTH_LONG).show();
                        return;
                    }
                    float km = leer(etKm);
                    String extra = "";
                    if (!Float.isNaN(km) && km >= 5f && pct >= 3f) {
                        float whKm = (pct / 100f) * Tema.capacidadEvKwh(act) * 1000f / km;
                        if (whKm >= 70f && whKm <= 450f) {
                            Tema.prefs(act).edit().putFloat(Tema.K_EV_CONSUMO, whKm).apply();
                            extra = String.format(Locale.getDefault(), " · consumo %.1f kWh/100 km", whKm / 10f);
                        } else {
                            extra = " · km fuera de rango, consumo sin cambiar";
                        }
                    }
                    act.persistirDistancia3800();
                    EstadoBateriaEv.fijarAncla(act, pct);
                    escribirLog("ajuste", true);
                    actualizar(act.metrosTotalesVivos3800());
                    Toast.makeText(act, "Batería " + Math.round(pct) + " %" + extra, Toast.LENGTH_LONG).show();
                })
                .setNeutralButton("Registro", (d, w) -> verRegistro())
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private static float leer(EditText et) {
        try {
            String s = et.getText().toString().trim().replace(',', '.');
            if (s.isEmpty()) return Float.NaN;
            return Float.parseFloat(s);
        } catch (Exception e) {
            return Float.NaN;
        }
    }

    // ------------------------------------------------------------------
    // Registro (log) de batería
    // ------------------------------------------------------------------

    /* Llamar cada tick (30 s): escribe si han pasado 5 min o si el % cambió. */
    public void tickRegistro() {
        long ahora = System.currentTimeMillis();
        EstadoBateriaEv bat = EstadoBateriaEv.obtener(act, act.metrosTotalesVivos3800());
        if (Float.isNaN(bat.pct)) return;
        int pct = Math.round(bat.pct);
        if (pct != ultimoPctLog || ahora - ultimoLogMs >= LOG_INTERVALO_MS) {
            act.persistirDistancia3800();
            escribirLog("auto", false);
        }
    }

    /* Escribe una línea: fecha;evento;pct;km;metros_totales */
    public synchronized void escribirLog(String evento, boolean forzar) {
        if (!Tema.esEv(act)) return;
        float metros = act.metrosTotalesVivos3800();
        EstadoBateriaEv bat = EstadoBateriaEv.obtener(act, metros);
        if (Float.isNaN(bat.pct)) return;
        int pct = Math.round(bat.pct);
        long ahora = System.currentTimeMillis();
        if (!forzar && pct == ultimoPctLog && ahora - ultimoLogMs < 20000L) return;
        float km = EstadoBateriaEv.autonomiaKm(act, bat.pct);
        String linea = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date(ahora))
                + ";" + evento
                + ";" + String.format(Locale.US, "%.1f", bat.pct)
                + ";" + Math.round(km)
                + ";" + Math.round(metros)
                + ";" + ahora;
        try {
            File f = new File(act.getFilesDir(), LOG);
            FileWriter w = new FileWriter(f, true);
            w.write(linea + "\n");
            w.flush();
            w.close();
            ultimoLogMs = ahora;
            ultimoPctLog = pct;
            recortarLog(f);
        } catch (Exception ignored) {
        }
    }

    private static List<String> leerLineas(File f) {
        List<String> out = new ArrayList<>();
        if (!f.exists()) return out;
        try {
            BufferedReader r = new BufferedReader(new FileReader(f));
            String l;
            while ((l = r.readLine()) != null) {
                if (!l.trim().isEmpty()) out.add(l);
            }
            r.close();
        } catch (Exception ignored) {
        }
        return out;
    }

    private static void recortarLog(File f) {
        if (f.length() < 40_000L) return;
        List<String> l = leerLineas(f);
        if (l.size() <= LOG_MAX_LINEAS) return;
        List<String> resto = l.subList(l.size() - LOG_MAX_LINEAS / 2, l.size());
        try {
            FileWriter w = new FileWriter(f, false);
            for (String s : resto) w.write(s + "\n");
            w.close();
        } catch (Exception ignored) {
        }
    }

    /* Al arrancar: lee la última línea del registro y, si es más reciente que
       el último ajuste, vuelve a poner ese % como punto de partida. */
    public void restaurarAlArrancar() {
        if (!Tema.esEv(act)) return;
        List<String> l = leerLineas(new File(act.getFilesDir(), LOG));
        if (l.isEmpty()) return;
        String[] p = l.get(l.size() - 1).split(";");
        if (p.length < 6) return;
        try {
            float pct = Float.parseFloat(p[2]);
            long ts = Long.parseLong(p[5]);
            SharedPreferences sp = Tema.prefs(act);
            long tsAncla = sp.getLong(Tema.K_EV_SOC_ANCLA_TS, 0L);
            if (ts >= tsAncla && pct >= 0f && pct <= 100f) {
                EstadoBateriaEv.fijarAncla(act, pct);
                ultimoPctLog = Math.round(pct);
                ultimoLogMs = System.currentTimeMillis();
                Toast.makeText(act, "Batería restaurada: ~" + Math.round(pct) + " % · " + p[3] + " km",
                        Toast.LENGTH_LONG).show();
            }
        } catch (Exception ignored) {
        }
    }

    private void verRegistro() {
        List<String> l = leerLineas(new File(act.getFilesDir(), LOG));
        StringBuilder sb = new StringBuilder();
        if (l.isEmpty()) {
            sb.append("Todavía no hay registro.\nAjusta la batería tocando el cuadro.");
        } else {
            for (int i = l.size() - 1, n = 0; i >= 0 && n < 30; i--, n++) {
                String[] p = l.get(i).split(";");
                if (p.length < 4) continue;
                sb.append(p[0]).append("  ").append(p[2]).append(" %  ").append(p[3]).append(" km  (")
                        .append(p[1]).append(")\n");
            }
        }
        TextView tv = new TextView(act);
        tv.setText(sb.toString());
        tv.setTextSize(13f);
        tv.setTypeface(android.graphics.Typeface.MONOSPACE);
        tv.setPadding(dp(18), dp(10), dp(18), dp(10));
        ScrollView sv = new ScrollView(act);
        sv.addView(tv);
        new AlertDialog.Builder(act)
                .setTitle("Registro de batería")
                .setView(sv)
                .setPositiveButton("Cerrar", null)
                .setNegativeButton("Borrar registro", (d, w) -> {
                    //noinspection ResultOfMethodCallIgnored
                    new File(act.getFilesDir(), LOG).delete();
                    Toast.makeText(act, "Registro borrado", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void registrarApagado() {
        receptorApagado = new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent i) {
                act.persistirDistancia3800();
                escribirLog("apagado", true);
            }
        };
        try {
            IntentFilter f = new IntentFilter(Intent.ACTION_SHUTDOWN);
            f.addAction("android.intent.action.QUICKBOOT_POWEROFF");
            f.addAction(Intent.ACTION_SCREEN_OFF);
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                act.registerReceiver(receptorApagado, f, Context.RECEIVER_EXPORTED);
            } else {
                act.registerReceiver(receptorApagado, f);
            }
        } catch (Exception ignored) {
            receptorApagado = null;
        }
    }

    public void cerrar() {
        if (receptorApagado != null) {
            try {
                act.unregisterReceiver(receptorApagado);
            } catch (Exception ignored) {
            }
            receptorApagado = null;
        }
    }

    private int dp(int v) {
        return Math.round(v * act.getResources().getDisplayMetrics().density);
    }
}
