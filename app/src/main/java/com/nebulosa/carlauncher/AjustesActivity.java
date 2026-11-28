package com.nebulosa.carlauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/* JADX INFO: loaded from: classes.dex */
public class AjustesActivity extends Activity {

    class DemoAcerca3713 implements DialogInterface.OnClickListener {
        DemoAcerca3713() {
        }

        @Override // android.content.DialogInterface.OnClickListener
        public void onClick(DialogInterface dialogInterface, int i) {
            Intent intent = new Intent(AjustesActivity.this, (Class<?>) MainActivity.class);
            intent.putExtra("demo_conduccion_3713", true);
            intent.addFlags(603979776);
            AjustesActivity.this.startActivity(intent);
        }
    }

    private void crearFondos() {
        FondosUsuario.pintar(this);
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        super.onActivityResult(i, i2, intent);
        FondosUsuario.resultado(this, i, i2, intent);
    }

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        getWindow().addFlags(128);
        setContentView(R.layout.activity_ajustes);
        findViewById(R.id.btn_volver_a).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.AjustesActivity.1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AjustesActivity.this.m17lambda$onCreate$0$comnebulosacarlauncherAjustesActivity(view);
            }
        });
        SelectorVelocimetro.instalar(this);
        crearColores();
        crearFondos();
        configurarTipoVehiculo();
        configurarVehiculoAnimado();
        configurarUnidades();
        configurarLimite();
        configurarDeposito();
        configurarInterruptores();
        configurarAppsPredeterminadas();
        configurarBotones();
    }

    void m17lambda$onCreate$0$comnebulosacarlauncherAjustesActivity(View view) {
        finish();
    }

    private int dp(int i) {
        return Math.round(i * getResources().getDisplayMetrics().density);
    }

    private void crearColores() {
        LinearLayout linearLayout = (LinearLayout) findViewById(R.id.colores_row);
        int i = Tema.prefs(this).getInt(Tema.K_ACENTO, 0);
        int i2 = 0;
        while (i2 < Tema.ACENTOS.length) {
            final int i2Final = i2;
            Button button = new Button(this);
            button.setBackgroundResource(R.drawable.circle_icon_bg);
            button.setBackgroundTintList(ColorStateList.valueOf(Tema.ACENTOS[i2]));
            button.setText(i2 == i ? "✓" : "");
            button.setTextColor(-1379848);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(dp(54), dp(54));
            layoutParams.setMargins(dp(4), 0, dp(4), 0);
            button.setLayoutParams(layoutParams);
            button.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.AjustesActivity.2
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    AjustesActivity.this.m13lambda$crearColores$1$comnebulosacarlauncherAjustesActivity(i2Final, view);
                }
            });
            linearLayout.addView(button);
            i2++;
        }
    }

    void m13lambda$crearColores$1$comnebulosacarlauncherAjustesActivity(int i, View view) {
        Tema.prefs(this).edit().putInt(Tema.K_ACENTO, i).apply();
        recreate();
    }

    /* JADX INFO: renamed from: com.nebulosa.carlauncher.AjustesActivity$3, reason: invalid class name */
    class AnonymousClass3 implements View.OnClickListener {
        final /* synthetic */ int val$indiceFondo;

        AnonymousClass3(int i) {
            this.val$indiceFondo = i;
        }

        @Override // android.view.View.OnClickListener
        public final void onClick(View view) {
            AjustesActivity.this.m14lambda$crearFondos$2$comnebulosacarlauncherAjustesActivity(this.val$indiceFondo, view);
        }
    }

    void m14lambda$crearFondos$2$comnebulosacarlauncherAjustesActivity(int i, View view) {
        Tema.prefs(this).edit().putInt(Tema.K_FONDO, i).apply();
        /* v184: el fondo de Drácula ya no pinta nada; si venía elegido, se pasa
           al azul marino con el logotipo de BYD sin tocar el resto de ajustes. */
        if (Tema.esDracula(i)) {
            Tema.prefs(this).edit().putInt(Tema.K_FONDO, Tema.FONDO_MARINO).apply();
        }
        recreate();
    }

    private void configurarVehiculoAnimado() {
        RadioGroup radioGroup = (RadioGroup) findViewById(R.id.radio_vehiculo_animado);
        RadioButton radioButton = (RadioButton) findViewById(R.id.vehiculo_byd);
        RadioButton radioButton2 = (RadioButton) findViewById(R.id.vehiculo_carroza);
        boolean z = Tema.esDracula(Tema.fondo(this));
        radioGroup.check(z ? R.id.vehiculo_carroza : R.id.vehiculo_byd);
        radioButton.setEnabled(!z);
        radioButton.setAlpha(z ? 0.45f : 1.0f);
        radioButton2.setEnabled(z);
        radioButton2.setAlpha(z ? 1.0f : 0.45f);
        radioGroup.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() { // from class: com.nebulosa.carlauncher.AjustesActivity.4
            @Override // android.widget.RadioGroup.OnCheckedChangeListener
            public void onCheckedChanged(RadioGroup radioGroup2, int i) {
                int i2 = Tema.esDracula(Tema.fondo(AjustesActivity.this)) ? R.id.vehiculo_carroza : R.id.vehiculo_byd;
                if (i != i2) {
                    radioGroup2.check(i2);
                }
            }
        });
    }

    private void configurarUnidades() {
        RadioGroup radioGroup = (RadioGroup) findViewById(R.id.radio_vel);
        RadioGroup radioGroup2 = (RadioGroup) findViewById(R.id.radio_temp);
        radioGroup.check(Tema.usarMph(this) ? R.id.rv_mph : R.id.rv_kmh);
        radioGroup2.check(Tema.prefs(this).getBoolean(Tema.K_TEMP_F, false) ? R.id.rt_f : R.id.rt_c);
        radioGroup.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() { // from class: com.nebulosa.carlauncher.AjustesActivity.5
            @Override // android.widget.RadioGroup.OnCheckedChangeListener
            public final void onCheckedChanged(RadioGroup radioGroup3, int i) {
                AjustesActivity.this.m11xf718a20e(radioGroup3, i);
            }
        });
        radioGroup2.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() { // from class: com.nebulosa.carlauncher.AjustesActivity.6
            @Override // android.widget.RadioGroup.OnCheckedChangeListener
            public final void onCheckedChanged(RadioGroup radioGroup3, int i) {
                AjustesActivity.this.m12xfe7dd72d(radioGroup3, i);
            }
        });
    }

    void m11xf718a20e(RadioGroup radioGroup, int i) {
        Tema.prefs(this).edit().putBoolean(Tema.K_MPH, i == R.id.rv_mph).apply();
    }

    void m12xfe7dd72d(RadioGroup radioGroup, int i) {
        Tema.prefs(this).edit().putBoolean(Tema.K_TEMP_F, i == R.id.rt_f).apply();
    }

    private void configurarLimite() {
        final SeekBar seekBar = (SeekBar) findViewById(R.id.seek_limite);
        final TextView textView = (TextView) findViewById(R.id.limite_txt);
        seekBar.setProgress(Math.max(0, Math.min(15, (Tema.prefs(this).getInt(Tema.K_LIMITE, 120) - 30) / 10)));
        final Runnable runnable = new Runnable() { // from class: com.nebulosa.carlauncher.AjustesActivity.7
            @Override // java.lang.Runnable
            public final void run() {
                AjustesActivity.this.m10xdf899b67(seekBar, textView);
            }
        };
        runnable.run();
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() { // from class: com.nebulosa.carlauncher.AjustesActivity.8
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(SeekBar seekBar2) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(SeekBar seekBar2) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(SeekBar seekBar2, int i, boolean z) {
                Tema.prefs(AjustesActivity.this).edit().putInt(Tema.K_LIMITE, (i * 10) + 30).apply();
                runnable.run();
            }
        });
    }

    void m10xdf899b67(SeekBar seekBar, TextView textView) {
        textView.setText("Límite: " + Tema.fmtVelocidad(this, (seekBar.getProgress() * 10) + 30));
    }

    /* P1 (A2): tipo de vehículo. Eléctrico por defecto; en eléctrico se oculta
       el ajuste de depósito (litros) porque no aplica. */
    private void configurarTipoVehiculo() {
        RadioGroup radioGroup = (RadioGroup) findViewById(R.id.radio_tipo_vehiculo);
        RadioButton radioButton = (RadioButton) findViewById(R.id.tipo_ev);
        RadioButton radioButton2 = (RadioButton) findViewById(R.id.tipo_combustion);
        radioGroup.check(Tema.esEv(this) ? R.id.tipo_ev : R.id.tipo_combustion);
        radioGroup.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override // android.widget.RadioGroup.OnCheckedChangeListener
            public void onCheckedChanged(RadioGroup radioGroup2, int i) {
                Tema.prefs(AjustesActivity.this).edit().putInt(Tema.K_TIPO_VEHICULO, i == R.id.tipo_combustion ? 1 : 0).apply();
                aplicarModoVehiculo();
            }
        });
        aplicarModoVehiculo();
    }

    private void aplicarModoVehiculo() {
        int i = Tema.esEv(this) ? 8 : 0;
        findViewById(R.id.titulo_deposito).setVisibility(i);
        findViewById(R.id.deposito_txt).setVisibility(i);
        findViewById(R.id.seek_deposito).setVisibility(i);
    }

    private void configurarDeposito() {
        final SeekBar seekBar = (SeekBar) findViewById(R.id.seek_deposito);
        final TextView textView = (TextView) findViewById(R.id.deposito_txt);
        seekBar.setProgress(Math.max(0, Math.min(12, (Tema.prefs(this).getInt(Tema.K_DEPOSITO, 50) - 30) / 5)));
        final Runnable runnable = new Runnable() { // from class: com.nebulosa.carlauncher.AjustesActivity.9
            @Override // java.lang.Runnable
            public final void run() {
                textView.setText("Capacidad: " + ((seekBar.getProgress() * 5) + 30) + " L");
            }
        };
        runnable.run();
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() { // from class: com.nebulosa.carlauncher.AjustesActivity.10
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(SeekBar seekBar2) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(SeekBar seekBar2) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(SeekBar seekBar2, int i, boolean z) {
                Tema.prefs(AjustesActivity.this).edit().putInt(Tema.K_DEPOSITO, (i * 5) + 30).apply();
                runnable.run();
            }
        });
    }

    private void configurarInterruptores() {
        Switch r0 = (Switch) findViewById(R.id.sw_aviso);
        Switch r1 = (Switch) findViewById(R.id.sw_pantalla);
        Switch r2 = (Switch) findViewById(R.id.sw_noche_auto);
        r0.setChecked(Tema.prefs(this).getBoolean(Tema.K_AVISO, true));
        r1.setChecked(Tema.prefs(this).getBoolean(Tema.K_PANTALLA, true));
        r2.setChecked(Tema.prefs(this).getBoolean(Tema.K_NOCHE_AUTO, false));
        r0.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.nebulosa.carlauncher.AjustesActivity.11
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                AjustesActivity.this.m7xffab37f5(compoundButton, z);
            }
        });
        r1.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.nebulosa.carlauncher.AjustesActivity.12
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                AjustesActivity.this.m8x7106d14(compoundButton, z);
            }
        });
        r2.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.nebulosa.carlauncher.AjustesActivity.13
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                AjustesActivity.this.m9xe75a233(compoundButton, z);
            }
        });
        /* P2 (B4): tráfico decorativo, ON por defecto. */
        Switch r3 = (Switch) findViewById(R.id.sw_trafico_decorativo);
        r3.setChecked(Tema.prefs(this).getBoolean(Tema.K_TRAFICO_DECORATIVO, true));
        r3.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                Tema.prefs(AjustesActivity.this).edit().putBoolean(Tema.K_TRAFICO_DECORATIVO, z).apply();
            }
        });
    }

    void m7xffab37f5(CompoundButton compoundButton, boolean z) {
        Tema.prefs(this).edit().putBoolean(Tema.K_AVISO, z).apply();
    }

    void m8x7106d14(CompoundButton compoundButton, boolean z) {
        Tema.prefs(this).edit().putBoolean(Tema.K_PANTALLA, z).apply();
    }

    void m9xe75a233(CompoundButton compoundButton, boolean z) {
        Tema.prefs(this).edit().putBoolean(Tema.K_NOCHE_AUTO, z).apply();
    }

    private void configurarAppsPredeterminadas() {
        Button button = (Button) findViewById(R.id.b_elegir_nav);
        Button button2 = (Button) findViewById(R.id.b_elegir_musica);
        button.setText("Navegación: " + etiquetaPaquete(Tema.prefs(this).getString(Tema.K_APP_NAV, "")));
        button2.setText("Música: " + etiquetaPaquete(Tema.prefs(this).getString(Tema.K_APP_MUSICA, "")));
        button.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.AjustesActivity.14
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AjustesActivity.this.m0xe449aa37(view);
            }
        });
        button2.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.AjustesActivity.15
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AjustesActivity.this.m1xebaedf56(view);
            }
        });
    }

    void m0xe449aa37(View view) {
        elegirApp(true);
    }

    void m1xebaedf56(View view) {
        elegirApp(false);
    }

    private String etiquetaPaquete(String str) {
        if (str == null || str.isEmpty()) {
            return "Automático";
        }
        try {
            PackageManager packageManager = getPackageManager();
            return packageManager.getApplicationLabel(packageManager.getApplicationInfo(str, 0)).toString();
        } catch (Exception unused) {
            return str;
        }
    }

    private void guardarApp(String str, String str2) {
        Tema.prefs(this).edit().putString(str, str2).apply();
        recreate();
    }

    private void anadirCandidato(Map<String, AppEntry> map, PackageManager packageManager, String str) {
        if (str == null || str.equals(getPackageName()) || map.containsKey(str)) {
            return;
        }
        try {
            map.put(str, new AppEntry(packageManager.getApplicationLabel(packageManager.getApplicationInfo(str, 0)).toString(), str, packageManager.getApplicationIcon(str)));
        } catch (Exception unused) {
        }
    }

    private void anadirDesdeIntent(Map<String, AppEntry> map, PackageManager packageManager, Intent intent) {
        try {
            Iterator<ResolveInfo> it = packageManager.queryIntentActivities(intent, 0).iterator();
            while (it.hasNext()) {
                anadirCandidato(map, packageManager, it.next().activityInfo.packageName);
            }
        } catch (Exception unused) {
        }
    }

    private List<AppEntry> candidatos(boolean z) {
        PackageManager packageManager = getPackageManager();
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        anadirCandidato(linkedHashMap, packageManager, Tema.prefs(this).getString(z ? Tema.K_APP_NAV : Tema.K_APP_MUSICA, ""));
        if (z) {
            anadirDesdeIntent(linkedHashMap, packageManager, new Intent("android.intent.action.VIEW", Uri.parse("geo:0,0")));
            Intent intent = new Intent("android.intent.action.MAIN");
            intent.addCategory("android.intent.category.APP_MAPS");
            anadirDesdeIntent(linkedHashMap, packageManager, intent);
            anadirCandidato(linkedHashMap, packageManager, "com.Waze");
            anadirCandidato(linkedHashMap, packageManager, "com.google.android.apps.maps");
        } else {
            Intent intent2 = new Intent("android.intent.action.MAIN");
            intent2.addCategory("android.intent.category.APP_MUSIC");
            anadirDesdeIntent(linkedHashMap, packageManager, intent2);
            String[] strArr = {"com.meld.app", "com.spotify.music", "com.google.android.apps.youtube.music", "com.apple.android.music", "deezer.android.app", "com.aspiro.tidal", "com.amazon.mp3"};
            for (int i = 0; i < 7; i++) {
                anadirCandidato(linkedHashMap, packageManager, strArr[i]);
            }
        }
        ArrayList arrayList = new ArrayList(linkedHashMap.values());
        Collections.sort(arrayList, new Comparator() { // from class: com.nebulosa.carlauncher.AjustesActivity.16
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return ((AppEntry) obj).etiqueta.compareToIgnoreCase(((AppEntry) obj2).etiqueta);
            }
        });
        return arrayList;
    }

    private void elegirApp(boolean z) {
        final String str = z ? Tema.K_APP_NAV : Tema.K_APP_MUSICA;
        final List<AppEntry> listCandidatos = candidatos(z);
        final ArrayList arrayList = new ArrayList();
        arrayList.add("Automático");
        Iterator<AppEntry> it = listCandidatos.iterator();
        while (it.hasNext()) {
            arrayList.add(it.next().etiqueta);
        }
        arrayList.add("Otra app instalada…");
        AlertDialog.Builder items = new AlertDialog.Builder(this).setTitle(z ? "App de navegación" : "Reproductor de música").setItems((CharSequence[]) arrayList.toArray(new String[0]), new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.AjustesActivity.17
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                AjustesActivity.this.m15lambda$elegirApp$13$comnebulosacarlauncherAjustesActivity(str, arrayList, listCandidatos, dialogInterface, i);
            }
        });
        items.setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    void m15lambda$elegirApp$13$comnebulosacarlauncherAjustesActivity(String str, List list, List list2, DialogInterface dialogInterface, int i) {
        if (i == 0) {
            guardarApp(str, "");
        } else if (i == list.size() - 1) {
            elegirCualquiera(str);
        } else {
            guardarApp(str, ((AppEntry) list2.get(i - 1)).paquete);
        }
    }

    private void elegirCualquiera(final String str) {
        PackageManager packageManager = getPackageManager();
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        Intent intent = new Intent("android.intent.action.MAIN");
        intent.addCategory("android.intent.category.LAUNCHER");
        anadirDesdeIntent(linkedHashMap, packageManager, intent);
        final ArrayList arrayList = new ArrayList(linkedHashMap.values());
        Collections.sort(arrayList, new Comparator() { // from class: com.nebulosa.carlauncher.AjustesActivity.18
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return ((AppEntry) obj).etiqueta.compareToIgnoreCase(((AppEntry) obj2).etiqueta);
            }
        });
        ArrayList arrayList2 = new ArrayList();
        Iterator it = arrayList.iterator();
        while (it.hasNext()) {
            arrayList2.add(((AppEntry) it.next()).etiqueta);
        }
        AlertDialog.Builder items = new AlertDialog.Builder(this).setTitle("Todas las apps").setItems((CharSequence[]) arrayList2.toArray(new String[0]), new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.AjustesActivity.19
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                AjustesActivity.this.m16xb5ca03c2(str, arrayList, dialogInterface, i);
            }
        });
        items.setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    void m16xb5ca03c2(String str, List list, DialogInterface dialogInterface, int i) {
        guardarApp(str, ((AppEntry) list.get(i)).paquete);
    }

    private void configurarBotones() {
        findViewById(R.id.b_widgets).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.AjustesActivity.20
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AjustesActivity.this.m2x1511824d(view);
            }
        });
        findViewById(R.id.b_obd).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.AjustesActivity.21
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AjustesActivity.this.m3x1c76b76c(view);
            }
        });
        findViewById(R.id.b_inicio).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.AjustesActivity.22
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AjustesActivity.this.m4x23dbec8b(view);
            }
        });
        findViewById(R.id.b_reset_total).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.AjustesActivity.23
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AjustesActivity.this.m5x2b4121aa(view);
            }
        });
        findViewById(R.id.b_acerca).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.AjustesActivity.24
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AjustesActivity.this.m6xcdf3b254(view);
            }
        });
    }

    void m2x1511824d(View view) {
        startActivity(new Intent(this, (Class<?>) WidgetsActivity.class));
    }

    void m3x1c76b76c(View view) {
        startActivity(new Intent(this, (Class<?>) ObdActivity.class));
    }

    void m4x23dbec8b(View view) {
        try {
            try {
                startActivity(new Intent("android.settings.HOME_SETTINGS"));
                Toast.makeText(this, "Elige «Nebulosa» como app de inicio", 1).show();
            } catch (ActivityNotFoundException unused) {
                startActivity(new Intent("android.settings.SETTINGS"));
                Toast.makeText(this, "Busca: Apps → Apps predeterminadas → App de inicio → Nebulosa", 1).show();
            }
        } catch (ActivityNotFoundException unused2) {
            Toast.makeText(this, "Busca: Apps → Apps predeterminadas → App de inicio → Nebulosa", 1).show();
        }
    }

    void m5x2b4121aa(View view) {
        Tema.prefs(this).edit().putFloat(Tema.K_DIST_TOTAL, 0.0f).remove(Tema.K_RECORD_0100).apply();
        Toast.makeText(this, "Totales reiniciados", 0).show();
    }

    void m6xcdf3b254(View view) {
        new AlertDialog.Builder(this).setTitle("Nebulosa 3.7.42-gps22").setMessage("Launcher para el coche con salpicadero OBD-II/GPS, widgets y temas. Sin anuncios y sin rastreo: solo usa internet para mapas, búsqueda de destinos y cargadores EV.\n\nConduce con cuidado: toca la pantalla solo con el coche detenido.").setPositiveButton("Vale", (DialogInterface.OnClickListener) null).setNeutralButton("Demo conducción", new DemoAcerca3713()).show();
    }
}
