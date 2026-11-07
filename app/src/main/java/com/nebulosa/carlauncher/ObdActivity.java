package com.nebulosa.carlauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CompoundButton;
import android.widget.GridLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/* JADX INFO: loaded from: classes.dex */
public class ObdActivity extends Activity {
    private static final int REQ_BT = 71;
    private TextView dtcTxt;
    private TextView estadoTxt;
    private TextView extraTxt;
    private GaugeView gCarga;
    private GaugeView gRpm;
    private GaugeView gTemp;
    private GaugeView gVel;
    private ListView listaDisp;
    private Switch swDemo;
    private final Locale es = new Locale("es", "ES");
    private final List<BluetoothDevice> dispositivos = new ArrayList();
    private final ObdManager.Oyente oyente = new C0001AnonymousClass1();

    class C0001AnonymousClass1 implements ObdManager.Oyente {
        C0001AnonymousClass1() {
        }

        @Override // com.nebulosa.carlauncher.ObdManager.Oyente
        public void alActualizar(final ObdManager obdManager) {
            ObdActivity.this.runOnUiThread(new Runnable() { // from class: com.nebulosa.carlauncher.ObdActivity.C0001AnonymousClass1.1
                @Override // java.lang.Runnable
                public final void run() {
                    C0001AnonymousClass1.this.m38lambda$alActualizar$0$comnebulosacarlauncherObdActivity$1(obdManager);
                }
            });
        }

        void m38lambda$alActualizar$0$comnebulosacarlauncherObdActivity$1(ObdManager obdManager) {
            ObdActivity.this.pintarDatos(obdManager);
        }

        @Override // com.nebulosa.carlauncher.ObdManager.Oyente
        public void alCambiarEstado(String str) {
            ObdActivity.this.runOnUiThread(new Runnable() { // from class: com.nebulosa.carlauncher.ObdActivity.C0001AnonymousClass1.2
                @Override // java.lang.Runnable
                public final void run() {
                    C0001AnonymousClass1.this.m39lambda$alCambiarEstado$1$comnebulosacarlauncherObdActivity$1();
                }
            });
        }

        void m39lambda$alCambiarEstado$1$comnebulosacarlauncherObdActivity$1() {
            ObdActivity.this.pintarEstado();
        }
    }

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        getWindow().addFlags(128);
        setContentView(R.layout.activity_obd);
        this.estadoTxt = (TextView) findViewById(R.id.estado_txt);
        this.dtcTxt = (TextView) findViewById(R.id.dtc_txt);
        this.swDemo = (Switch) findViewById(R.id.sw_demo);
        this.listaDisp = (ListView) findViewById(R.id.lista_disp);
        findViewById(R.id.btn_volver_obd).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.ObdActivity.1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ObdActivity.this.m31lambda$onCreate$0$comnebulosacarlauncherObdActivity(view);
            }
        });
        crearGauges();
        this.estadoTxt.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.ObdActivity.2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ObdActivity.this.m32lambda$onCreate$1$comnebulosacarlauncherObdActivity(view);
            }
        });
        this.listaDisp.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: com.nebulosa.carlauncher.ObdActivity.3
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                ObdActivity.this.m33lambda$onCreate$2$comnebulosacarlauncherObdActivity(adapterView, view, i, j);
            }
        });
        this.swDemo.setChecked(Tema.prefs(this).getBoolean(Tema.K_DEMO, false));
        this.swDemo.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.nebulosa.carlauncher.ObdActivity.4
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                ObdActivity.this.m34lambda$onCreate$3$comnebulosacarlauncherObdActivity(compoundButton, z);
            }
        });
        findViewById(R.id.btn_desconectar).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.ObdActivity.5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ObdActivity.this.m35lambda$onCreate$4$comnebulosacarlauncherObdActivity(view);
            }
        });
        findViewById(R.id.btn_dtc_leer).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.ObdActivity.6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ObdActivity.this.m36lambda$onCreate$5$comnebulosacarlauncherObdActivity(view);
            }
        });
        findViewById(R.id.btn_dtc_borrar).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.ObdActivity.7
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ObdActivity.this.m37lambda$onCreate$6$comnebulosacarlauncherObdActivity(view);
            }
        });
        /* P1 (A3): diagnóstico de PIDs soportados por el coche. */
        findViewById(R.id.btn_diag_pids).setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                new AlertDialog.Builder(ObdActivity.this).setTitle("PIDs soportados").setMessage(ObdManager.get().diagnosticoPids()).setPositiveButton("Cerrar", (DialogInterface.OnClickListener) null).show();
            }
        });
        cargarDispositivos();
        pintarEstado();
        pintarDatos(ObdManager.get());
    }

    void m31lambda$onCreate$0$comnebulosacarlauncherObdActivity(View view) {
        finish();
    }

    void m32lambda$onCreate$1$comnebulosacarlauncherObdActivity(View view) {
        BluetoothAdapter defaultAdapter = BluetoothAdapter.getDefaultAdapter();
        if (defaultAdapter == null || defaultAdapter.isEnabled()) {
            return;
        }
        try {
            startActivity(new Intent("android.settings.BLUETOOTH_SETTINGS"));
        } catch (Exception unused) {
        }
    }

    void m33lambda$onCreate$2$comnebulosacarlauncherObdActivity(AdapterView adapterView, View view, int i, long j) {
        if (i >= this.dispositivos.size()) {
            return;
        }
        BluetoothDevice bluetoothDevice = this.dispositivos.get(i);
        try {
            Tema.prefs(this).edit().putString(Tema.K_OBD_MAC, bluetoothDevice.getAddress()).putString(Tema.K_OBD_NOMBRE, nombreSeguro(bluetoothDevice)).putBoolean(Tema.K_DEMO, false).apply();
        } catch (SecurityException unused) {
        }
        this.swDemo.setChecked(false);
        ObdManager.get().conectar(bluetoothDevice);
        Toast.makeText(this, "Conectando con " + nombreSeguro(bluetoothDevice) + "…", 0).show();
    }

    void m34lambda$onCreate$3$comnebulosacarlauncherObdActivity(CompoundButton compoundButton, boolean z) {
        Tema.prefs(this).edit().putBoolean(Tema.K_DEMO, z).apply();
        if (z) {
            ObdManager.get().iniciarDemo();
        } else if (ObdManager.get().demo) {
            ObdManager.get().desconectar();
        }
        pintarEstado();
    }

    void m35lambda$onCreate$4$comnebulosacarlauncherObdActivity(View view) {
        ObdManager.get().desconectar();
        this.swDemo.setChecked(false);
        Tema.prefs(this).edit().putBoolean(Tema.K_DEMO, false).apply();
        pintarEstado();
    }

    void m36lambda$onCreate$5$comnebulosacarlauncherObdActivity(View view) {
        leerDtc();
    }

    void m37lambda$onCreate$6$comnebulosacarlauncherObdActivity(View view) {
        confirmarBorrarDtc();
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        ObdManager.get().registrar(this.oyente);
        pintarEstado();
    }

    @Override // android.app.Activity
    protected void onPause() {
        super.onPause();
        ObdManager.get().desregistrar(this.oyente);
    }

    private void crearGauges() {
        GridLayout gridLayout = (GridLayout) findViewById(R.id.grid_gauges);
        int iColorAcento = Tema.colorAcento(this);
        boolean zUsarMph = Tema.usarMph(this);
        GaugeView gaugeViewNuevoGauge = nuevoGauge(gridLayout, iColorAcento);
        this.gVel = gaugeViewNuevoGauge;
        gaugeViewNuevoGauge.setRango(0.0f, zUsarMph ? 160.0f : 260.0f, zUsarMph ? 124.0f : 200.0f);
        this.gVel.setEtiqueta("Velocidad", Tema.unidadVelocidad(this), 0);
        /* P1 (A2): en modo eléctrico no se crean los gauges térmicos. */
        if (!Tema.esEv(this)) {
            GaugeView gaugeViewNuevoGauge2 = nuevoGauge(gridLayout, iColorAcento);
            this.gRpm = gaugeViewNuevoGauge2;
            gaugeViewNuevoGauge2.setRango(0.0f, 9.0f, 6.5f);
            this.gRpm.setEtiqueta("RPM", "×1000 r/min", 1);
            GaugeView gaugeViewNuevoGauge3 = nuevoGauge(gridLayout, iColorAcento);
            this.gTemp = gaugeViewNuevoGauge3;
            gaugeViewNuevoGauge3.setRango(0.0f, 130.0f, 110.0f);
            this.gTemp.setEtiqueta("Refrigerante", "°C", 0);
            GaugeView gaugeViewNuevoGauge4 = nuevoGauge(gridLayout, iColorAcento);
            this.gCarga = gaugeViewNuevoGauge4;
            gaugeViewNuevoGauge4.setRango(0.0f, 100.0f, Float.NaN);
            this.gCarga.setEtiqueta("Carga motor", "%", 0);
        }
        TextView textView = new TextView(this);
        this.extraTxt = textView;
        textView.setTextColor(-658433);
        this.extraTxt.setTextSize(15.0f);
        this.extraTxt.setBackgroundResource(R.drawable.card);
        this.extraTxt.setPadding(dp(14), dp(12), dp(14), dp(12));
        GridLayout.LayoutParams layoutParams = new GridLayout.LayoutParams();
        layoutParams.width = 0;
        layoutParams.height = -2;
        layoutParams.columnSpec = GridLayout.spec(Integer.MIN_VALUE, 2, 1.0f);
        layoutParams.setMargins(dp(4), dp(4), dp(4), dp(4));
        this.extraTxt.setLayoutParams(layoutParams);
        gridLayout.addView(this.extraTxt);
    }

    private GaugeView nuevoGauge(GridLayout gridLayout, int i) {
        GaugeView gaugeView = new GaugeView(this);
        gaugeView.setBackgroundResource(R.drawable.card);
        gaugeView.setColorAcento(i);
        GridLayout.LayoutParams layoutParams = new GridLayout.LayoutParams();
        layoutParams.width = 0;
        layoutParams.height = dp(210);
        layoutParams.columnSpec = GridLayout.spec(Integer.MIN_VALUE, 1.0f);
        layoutParams.setMargins(dp(4), dp(4), dp(4), dp(4));
        gaugeView.setLayoutParams(layoutParams);
        gridLayout.addView(gaugeView);
        return gaugeView;
    }

    public void pintarDatos(ObdManager obdManager) {
        float f;
        boolean zUsarMph = Tema.usarMph(this);
        GaugeView gaugeView = this.gVel;
        float f2 = Float.NaN;
        if (Float.isNaN(obdManager.velocidadKmh)) {
            f = Float.NaN;
        } else {
            f = zUsarMph ? obdManager.velocidadKmh * 0.621371f : obdManager.velocidadKmh;
        }
        ponerGauge(gaugeView, f, 0.0f);
        if (Tema.esEv(this)) {
            /* P1 (A1/A2): sin gauges térmicos; batería y autonomía en su lugar. */
            EstadoBateriaEv bat = EstadoBateriaEv.obtener(this);
            String txtBat = Float.isNaN(bat.pct) ? "—" : (bat.estimada ? "~" : "") + Math.round(bat.pct) + " %";
            float km = EstadoBateriaEv.autonomiaKm(this, bat.pct);
            String txtAut = Float.isNaN(km) ? "—" : (Tema.usarMph(this) ? Math.round(km * 0.621371f) + " mi" : Math.round(km) + " km");
            this.extraTxt.setText("Voltaje: " + decimal(obdManager.voltaje, " V") + "      Batería: " + txtBat + "      Autonomía: " + txtAut + (obdManager.demo ? "\n⚠ DEMO: datos simulados, no usar como reales" : ""));
            return;
        }
        if (this.gRpm != null && this.gTemp != null && this.gCarga != null) {
            ponerGauge(this.gRpm, Float.isNaN(obdManager.rpm) ? Float.NaN : obdManager.rpm / 1000.0f, 0.0f);
            boolean z = Tema.prefs(this).getBoolean(Tema.K_TEMP_F, false);
            this.gTemp.setRango(z ? 32.0f : 0.0f, z ? 266.0f : 130.0f, z ? 230.0f : 110.0f);
            this.gTemp.setEtiqueta("Refrigerante", z ? "°F" : "°C", 0);
            if (!Float.isNaN(obdManager.refrigeranteC)) {
                f2 = obdManager.refrigeranteC;
                if (z) {
                    f2 = ((f2 * 9.0f) / 5.0f) + 32.0f;
                }
            }
            ponerGauge(this.gTemp, f2, z ? 32.0f : 0.0f);
            ponerGauge(this.gCarga, obdManager.cargaPct, 0.0f);
        }
        this.extraTxt.setText("Voltaje: " + decimal(obdManager.voltaje, " V") + "      Mariposa: " + entero(obdManager.mariposaPct, " %") + "      MAP: " + entero(obdManager.mapKpa, " kPa") + "\nMAF: " + entero(obdManager.mafGs, " g/s") + "      Admisión: " + (Float.isNaN(obdManager.admisionC) ? "—" : Tema.fmtTemperatura(this, obdManager.admisionC)) + "      Combustible: " + entero(obdManager.combustiblePct, " %"));
    }

    private void ponerGauge(GaugeView gaugeView, float f, float f2) {
        if (Float.isNaN(f)) {
            gaugeView.setValor(f2);
            gaugeView.setValorTexto("--");
        } else {
            gaugeView.setValor(f);
        }
    }

    private String entero(float f, String str) {
        return Float.isNaN(f) ? "—" : Math.round(f) + str;
    }

    private String decimal(float f, String str) {
        return Float.isNaN(f) ? "—" : String.format(this.es, "%.1f%s", Float.valueOf(f), str);
    }

    public void pintarEstado() {
        ObdManager obdManager = ObdManager.get();
        this.estadoTxt.setText(obdManager.demo ? "Modo demo (datos simulados)" : obdManager.estado);
        this.estadoTxt.setTextColor(obdManager.conectado ? -11870592 : -658433);
    }

    private boolean permisoBluetoothOk() {
        return Build.VERSION.SDK_INT < 31 || checkSelfPermission("android.permission.BLUETOOTH_CONNECT") == 0;
    }

    private void cargarDispositivos() {
        this.dispositivos.clear();
        ArrayList arrayList = new ArrayList();
        BluetoothAdapter defaultAdapter = BluetoothAdapter.getDefaultAdapter();
        if (defaultAdapter == null) {
            arrayList.add("Este equipo no tiene Bluetooth");
        } else if (!permisoBluetoothOk()) {
            arrayList.add("Toca aquí para dar el permiso de Bluetooth");
            this.listaDisp.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: com.nebulosa.carlauncher.ObdActivity.8
                @Override // android.widget.AdapterView.OnItemClickListener
                public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                    ObdActivity.this.m23lambda$cargarDispositivos$7$comnebulosacarlauncherObdActivity(adapterView, view, i, j);
                }
            });
        } else if (!defaultAdapter.isEnabled()) {
            arrayList.add("Bluetooth apagado: toca el estado para abrir los ajustes");
        } else {
            try {
                Set<BluetoothDevice> bondedDevices = defaultAdapter.getBondedDevices();
                if (bondedDevices == null || bondedDevices.isEmpty()) {
                    arrayList.add("Sin dispositivos: empareja tu ELM327 en los ajustes");
                } else {
                    for (BluetoothDevice bluetoothDevice : bondedDevices) {
                        this.dispositivos.add(bluetoothDevice);
                        arrayList.add(nombreSeguro(bluetoothDevice) + "\n" + bluetoothDevice.getAddress());
                    }
                }
            } catch (SecurityException unused) {
                arrayList.add("Falta el permiso de Bluetooth");
            }
        }
        this.listaDisp.setAdapter((ListAdapter) new ArrayAdapter(this, android.R.layout.simple_list_item_1, arrayList));
    }

    void m23lambda$cargarDispositivos$7$comnebulosacarlauncherObdActivity(AdapterView adapterView, View view, int i, long j) {
        requestPermissions(new String[]{"android.permission.BLUETOOTH_CONNECT"}, REQ_BT);
    }

    @Override // android.app.Activity
    public void onRequestPermissionsResult(int i, String[] strArr, int[] iArr) {
        super.onRequestPermissionsResult(i, strArr, iArr);
        if (i == REQ_BT) {
            recreate();
        }
    }

    private String nombreSeguro(BluetoothDevice bluetoothDevice) {
        try {
            String name = bluetoothDevice.getName();
            return (name == null || name.isEmpty()) ? "Dispositivo" : name;
        } catch (SecurityException unused) {
            return "Dispositivo";
        }
    }

    private void leerDtc() {
        final ObdManager obdManager = ObdManager.get();
        if (obdManager.demo) {
            this.dtcTxt.setText("Demo: P0300 (ejemplo de fallo de encendido)");
        } else if (!obdManager.conectado) {
            Toast.makeText(this, "Conecta primero tu ELM327", 0).show();
        } else {
            this.dtcTxt.setText("Leyendo averías…");
            new Thread(new Runnable() { // from class: com.nebulosa.carlauncher.ObdActivity.9
                @Override // java.lang.Runnable
                public final void run() {
                    ObdActivity.this.m28lambda$leerDtc$10$comnebulosacarlauncherObdActivity(obdManager);
                }
            }).start();
        }
    }

    void m28lambda$leerDtc$10$comnebulosacarlauncherObdActivity(ObdManager obdManager) {
        try {
            final List<String> listLeerDtc = obdManager.leerDtc();
            runOnUiThread(new Runnable() { // from class: com.nebulosa.carlauncher.ObdActivity.10
                @Override // java.lang.Runnable
                public final void run() {
                    ObdActivity.this.m29lambda$leerDtc$8$comnebulosacarlauncherObdActivity(listLeerDtc);
                }
            });
        } catch (Exception unused) {
            runOnUiThread(new Runnable() { // from class: com.nebulosa.carlauncher.ObdActivity.11
                @Override // java.lang.Runnable
                public final void run() {
                    ObdActivity.this.m30lambda$leerDtc$9$comnebulosacarlauncherObdActivity();
                }
            });
        }
    }

    void m29lambda$leerDtc$8$comnebulosacarlauncherObdActivity(List list) {
        String str;
        TextView textView = this.dtcTxt;
        if (list.isEmpty()) {
            str = "Sin códigos de avería almacenados ✔";
        } else {
            str = "Averías: " + ObdActivity$$ExternalSyntheticBackport0.m(", ", list);
        }
        textView.setText(str);
    }

    void m30lambda$leerDtc$9$comnebulosacarlauncherObdActivity() {
        this.dtcTxt.setText("No se pudieron leer las averías");
    }

    private void confirmarBorrarDtc() {
        final ObdManager obdManager = ObdManager.get();
        if (obdManager.demo) {
            this.dtcTxt.setText("Demo: averías borradas");
        } else {
            if (!obdManager.conectado) {
                Toast.makeText(this, "Conecta primero tu ELM327", 0).show();
                return;
            }
            new AlertDialog.Builder(this).setTitle("Borrar averías").setMessage("Se borrarán los códigos de avería y se apagará la luz del motor. Si el problema sigue, la luz volverá. Hazlo con el coche en reposo.").setPositiveButton("Borrar", new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.ObdActivity.12
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    ObdActivity.this.m27xf094cc7f(obdManager, dialogInterface, i);
                }
            }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
        }
    }

    void m27xf094cc7f(final ObdManager obdManager, DialogInterface dialogInterface, int i) {
        new Thread(new Runnable() { // from class: com.nebulosa.carlauncher.ObdActivity.13
            @Override // java.lang.Runnable
            public final void run() {
                ObdActivity.this.m26x8f422fe0(obdManager);
            }
        }).start();
    }

    void m26x8f422fe0(ObdManager obdManager) {
        try {
            final boolean zBorrarDtc = obdManager.borrarDtc();
            runOnUiThread(new Runnable() { // from class: com.nebulosa.carlauncher.ObdActivity.14
                @Override // java.lang.Runnable
                public final void run() {
                    ObdActivity.this.m24xcc9cf6a2(zBorrarDtc);
                }
            });
        } catch (Exception unused) {
            runOnUiThread(new Runnable() { // from class: com.nebulosa.carlauncher.ObdActivity.15
                @Override // java.lang.Runnable
                public final void run() {
                    ObdActivity.this.m25x2def9341();
                }
            });
        }
    }

    void m24xcc9cf6a2(boolean z) {
        String str;
        TextView textView = this.dtcTxt;
        if (z) {
            str = "Averías borradas ✔";
        } else {
            str = "La centralita no confirmó el borrado";
        }
        textView.setText(str);
    }

    void m25x2def9341() {
        this.dtcTxt.setText("Error al borrar");
    }

    private int dp(int i) {
        return Math.round(i * getResources().getDisplayMetrics().density);
    }
}
