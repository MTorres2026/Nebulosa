package com.nebulosa.carlauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.SpinnerAdapter;
import android.widget.TextView;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/* JADX INFO: loaded from: classes.dex */
public class RutaEvActivity extends Activity {
    private static final String FICHERO_PLAN = "ultimo_plan_ev.json";
    private static final int REQ_UBICACION = 77;
    private boolean ajustandoTexto;
    private boolean anclaSocSet;
    private Button btnCalcular;
    private Button btnCalcularRapido;
    private Button btnCalibrarConsumo;
    private Button btnSeguimiento;
    private boolean calculando;
    private boolean calcularAlSeleccionar;
    private CheckBox cbAc;
    private CheckBox cbClima;
    private CheckBox cbConservador;
    private View contenedorMapa;
    private double[] coordDestino;
    private double[] coordIntermedio;
    private double[] coordOrigen;
    private boolean escuchando;
    private boolean esperandoGpsOrigen;
    private EditText etCapacidad;
    private EditText etCargaKg;
    private EditText etConsumo;
    private EditText etDc;
    private EditText etDestino;
    private EditText etEvitar;
    private EditText etIntermedio;
    private EditText etMargen;
    private EditText etOrigen;
    private EditText etVelMax;
    private double kmAnclaSoc;
    private ListView listaLugares;
    private ListView listaPlan;
    private LocationManager locationManager;
    private MapaRutaView mapa;
    private View panelFormulario;
    private ScrollView panelResultado;
    private RutaEvPlanner.Resultado plan;
    private ProgressBar progreso;
    private SeekBar sbSocCargador;
    private SeekBar sbSocDestino;
    private SeekBar sbSocMax;
    private SeekBar sbSocSalida;
    private boolean seguimiento;
    private double socAncla;
    private Spinner spDesvio;
    private Spinner spObjetivo;
    private Spinner spPotencia;
    private Spinner spSalida;
    private Spinner spVehiculo;
    private TextView txtBusqueda;
    private TextView txtConsumoReal;
    private TextView txtEstado;
    private TextView txtEstadoMapa;
    private TextView txtResumen;
    private TextView txtSeguimiento;
    private TextView txtSocCargador;
    private TextView txtSocDestino;
    private TextView txtSocMax;
    private TextView txtSocSalida;
    private Location ubicacionActual;
    private final Locale es = new Locale("es", "ES");
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private boolean cargandoAjustes = true;
    private String nombreOrigen = "Origen";
    private String nombreIntermedio = "";
    private String nombreDestino = "Destino";
    private int campoBusqueda = 2;
    private final List<RutaEvApi.Lugar> lugares = new ArrayList();
    private long salidaPlanMs = System.currentTimeMillis();
    private final List<FilaPlan> filasPlan = new ArrayList();
    private final LocationListener oyenteUbicacion = new LocationListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.1
        @Override // android.location.LocationListener
        public void onProviderDisabled(String str) {
        }

        @Override // android.location.LocationListener
        public void onProviderEnabled(String str) {
        }

        @Override // android.location.LocationListener
        public void onStatusChanged(String str, int i, Bundle bundle) {
        }

        @Override // android.location.LocationListener
        public void onLocationChanged(Location location) {
            RutaEvActivity.this.ubicacionActual = location;
            RutaEvActivity.this.mapa.setUbicacion(location.getLatitude(), location.getLongitude());
            if (RutaEvActivity.this.esperandoGpsOrigen) {
                RutaEvActivity.this.esperandoGpsOrigen = false;
                RutaEvActivity.this.usarUbicacionComoOrigen(location);
            }
            if (RutaEvActivity.this.seguimiento && RutaEvActivity.this.plan != null && RutaEvActivity.this.plan.viable) {
                RutaEvActivity.this.actualizarSeguimiento(location);
            }
        }
    };

    private static final class FilaPlan {
        int indiceParada;
        String texto;
        int tipo;

        private FilaPlan() {
            this.indiceParada = -1;
        }
    }

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        getWindow().addFlags(128);
        setContentView(R.layout.activity_ruta_ev);
        localizarVistas();
        configurarSpinners();
        configurarEventos();
        cargarAjustes();
        this.locationManager = (LocationManager) getSystemService("location");
        if (!permisoUbicacion()) {
            requestPermissions(new String[]{"android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION"}, REQ_UBICACION);
        }
        restaurarUltimoPlan();
        this.cargandoAjustes = false;
    }

    private void localizarVistas() {
        this.etOrigen = (EditText) findViewById(R.id.et_origen_ev);
        this.etIntermedio = (EditText) findViewById(R.id.et_intermedio_ev);
        this.etDestino = (EditText) findViewById(R.id.et_destino_ev);
        this.etCapacidad = (EditText) findViewById(R.id.et_capacidad_ev);
        this.etDc = (EditText) findViewById(R.id.et_dc_ev);
        this.etConsumo = (EditText) findViewById(R.id.et_consumo_ev);
        this.etCargaKg = (EditText) findViewById(R.id.et_carga_ev);
        this.etVelMax = (EditText) findViewById(R.id.et_velmax_ev);
        this.etMargen = (EditText) findViewById(R.id.et_margen_ev);
        this.etEvitar = (EditText) findViewById(R.id.et_evitar_ev);
        this.spVehiculo = (Spinner) findViewById(R.id.spinner_vehiculo_ev);
        this.spSalida = (Spinner) findViewById(R.id.spinner_salida_ev);
        this.spObjetivo = (Spinner) findViewById(R.id.spinner_objetivo_ev);
        this.spPotencia = (Spinner) findViewById(R.id.spinner_potencia_ev);
        this.spDesvio = (Spinner) findViewById(R.id.spinner_desvio_ev);
        this.sbSocSalida = (SeekBar) findViewById(R.id.sb_soc_salida_ev);
        this.sbSocDestino = (SeekBar) findViewById(R.id.sb_soc_destino_ev);
        this.sbSocCargador = (SeekBar) findViewById(R.id.sb_soc_cargador_ev);
        this.sbSocMax = (SeekBar) findViewById(R.id.sb_soc_max_ev);
        this.txtSocSalida = (TextView) findViewById(R.id.txt_soc_salida_ev);
        this.txtSocDestino = (TextView) findViewById(R.id.txt_soc_destino_ev);
        this.txtSocCargador = (TextView) findViewById(R.id.txt_soc_cargador_ev);
        this.txtSocMax = (TextView) findViewById(R.id.txt_soc_max_ev);
        this.txtBusqueda = (TextView) findViewById(R.id.txt_busqueda_ev);
        this.txtEstado = (TextView) findViewById(R.id.txt_estado_ev);
        this.txtEstadoMapa = (TextView) findViewById(R.id.txt_estado_mapa_ev);
        this.txtResumen = (TextView) findViewById(R.id.txt_resumen_ev);
        this.txtSeguimiento = (TextView) findViewById(R.id.txt_seguimiento_ev);
        this.listaLugares = (ListView) findViewById(R.id.lista_lugares_ev);
        this.listaPlan = (ListView) findViewById(R.id.lista_plan_ev);
        this.progreso = (ProgressBar) findViewById(R.id.progreso_ev);
        this.btnCalcular = (Button) findViewById(R.id.btn_calcular_ev);
        this.btnCalcularRapido = (Button) findViewById(R.id.btn_calcular_rapido_ev);
        this.btnSeguimiento = (Button) findViewById(R.id.btn_seguimiento_ev);
        this.cbClima = (CheckBox) findViewById(R.id.cb_clima_ev);
        this.cbAc = (CheckBox) findViewById(R.id.cb_ac_ev);
        this.cbConservador = (CheckBox) findViewById(R.id.cb_conservador_ev);
        this.btnCalibrarConsumo = (Button) findViewById(R.id.btn_calibrar_consumo_ev);
        this.txtConsumoReal = (TextView) findViewById(R.id.txt_consumo_real_ev);
        this.mapa = (MapaRutaView) findViewById(R.id.mapa_ev);
        this.panelFormulario = findViewById(R.id.panel_formulario_ev);
        this.panelResultado = (ScrollView) findViewById(R.id.panel_resultado_ev);
        this.contenedorMapa = findViewById(R.id.contenedor_mapa_ev);
    }

    private void ponerSpinner(Spinner spinner, String[] strArr) {
        ArrayAdapter arrayAdapter = new ArrayAdapter(this, android.R.layout.simple_spinner_item, strArr);
        arrayAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter((SpinnerAdapter) arrayAdapter);
    }

    private void configurarSpinners() {
        ponerSpinner(this.spVehiculo, new String[]{"BYD Seal U Comfort · 71,8 kWh · 115 kW", "BYD Seal U Design · 87 kWh · 140 kW", "Perfil personalizado"});
        ponerSpinner(this.spSalida, new String[]{"Salir ahora", "Salir dentro de 1 hora", "Salir dentro de 3 horas", "Mañana a las 08:00"});
        ponerSpinner(this.spObjetivo, new String[]{"Llegar cuanto antes", "Equilibrado (recomendado)", "Hacer menos paradas"});
        ponerSpinner(this.spPotencia, new String[]{"Cargadores desde 22 kW", "Cargadores desde 50 kW", "Cargadores desde 100 kW", "Cargadores desde 150 kW"});
        ponerSpinner(this.spDesvio, new String[]{"Desvío máximo: 2 km", "Desvío máximo: 4 km", "Desvío máximo: 7 km", "Desvío máximo: 12 km"});
    }

    private void configurarEventos() {
        findViewById(R.id.btn_volver_ev).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                RutaEvActivity.this.m103xe0fca408(view);
            }
        });
        findViewById(R.id.btn_gps_ev).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                RutaEvActivity.this.m104x6d9ccf09(view);
            }
        });
        findViewById(R.id.btn_buscar_origen_ev).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.4
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                RutaEvActivity.this.m114xfa3cfa0a(view);
            }
        });
        findViewById(R.id.btn_buscar_intermedio_ev).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                RutaEvActivity.this.m119x86dd250b(view);
            }
        });
        findViewById(R.id.btn_buscar_destino_ev).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                RutaEvActivity.this.m120x137d500c(view);
            }
        });
        findViewById(R.id.btn_borrar_intermedio_ev).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.7
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                RutaEvActivity.this.m121xa01d7b0d(view);
            }
        });
        findViewById(R.id.btn_intercambiar_ev).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.8
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                RutaEvActivity.this.m122x2cbda60e(view);
            }
        });
        this.btnCalibrarConsumo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                mostrarCalibracionConsumo();
            }
        });
        this.btnCalcular.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.9
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                RutaEvActivity.this.m123xb95dd10f(view);
            }
        });
        Button button = this.btnCalcularRapido;
        if (button != null) {
            button.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.10
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    RutaEvActivity.this.m124x45fdfc10(view);
                }
            });
        }
        findViewById(R.id.btn_mapa_mas_ev).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.11
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                RutaEvActivity.this.m125xd29e2711(view);
            }
        });
        findViewById(R.id.btn_mapa_menos_ev).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.12
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                RutaEvActivity.this.m105x24f2a57d(view);
            }
        });
        findViewById(R.id.btn_mapa_encajar_ev).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.13
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                RutaEvActivity.this.m106xb192d07e(view);
            }
        });
        findViewById(R.id.btn_mapa_yo_ev).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.14
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                RutaEvActivity.this.m107x3e32fb7f(view);
            }
        });
        this.mapa.setOnTouchListener(new View.OnTouchListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.15
            @Override // android.view.View.OnTouchListener
            public final boolean onTouch(View view, MotionEvent motionEvent) {
                return RutaEvActivity.lambda$configurarEventos$13(view, motionEvent);
            }
        });
        findViewById(R.id.btn_waze_ev).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.16
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                RutaEvActivity.this.m108x57735181(view);
            }
        });
        findViewById(R.id.btn_waze_mitad_ev).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.17
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                RutaEvActivity.this.m109xe4137c82(view);
            }
        });
        this.btnSeguimiento.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.18
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                RutaEvActivity.this.m110x70b3a783(view);
            }
        });
        findViewById(R.id.btn_soc_actual_ev).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.19
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                RutaEvActivity.this.m111xfd53d284(view);
            }
        });
        findViewById(R.id.btn_recalcular_aqui_ev).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.20
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                RutaEvActivity.this.m112x89f3fd85(view);
            }
        });
        this.listaLugares.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.21
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                RutaEvActivity.this.m113x16942886(adapterView, view, i, j);
            }
        });
        this.listaPlan.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.22
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                RutaEvActivity.this.m115x2c57da9c(adapterView, view, i, j);
            }
        });
        this.spVehiculo.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.23
            @Override // android.widget.AdapterView.OnItemSelectedListener
            public void onNothingSelected(AdapterView<?> adapterView) {
            }

            @Override // android.widget.AdapterView.OnItemSelectedListener
            public void onItemSelected(AdapterView<?> adapterView, View view, int i, long j) {
                if (RutaEvActivity.this.cargandoAjustes) {
                    return;
                }
                if (i == 0) {
                    RutaEvActivity.this.etCapacidad.setText("71.8");
                    RutaEvActivity.this.etDc.setText("115");
                } else if (i == 1) {
                    RutaEvActivity.this.etCapacidad.setText("87");
                    RutaEvActivity.this.etDc.setText("140");
                }
            }
        });
        SeekBar.OnSeekBarChangeListener onSeekBarChangeListener = new SeekBar.OnSeekBarChangeListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.24
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(SeekBar seekBar) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(SeekBar seekBar, int i, boolean z) {
                RutaEvActivity.this.pintarEtiquetasSoc();
            }
        };
        this.sbSocSalida.setOnSeekBarChangeListener(onSeekBarChangeListener);
        this.sbSocDestino.setOnSeekBarChangeListener(onSeekBarChangeListener);
        this.sbSocCargador.setOnSeekBarChangeListener(onSeekBarChangeListener);
        this.sbSocMax.setOnSeekBarChangeListener(onSeekBarChangeListener);
        vigilarCampo(this.etOrigen, 0);
        vigilarCampo(this.etIntermedio, 1);
        vigilarCampo(this.etDestino, 2);
        this.etOrigen.setOnEditorActionListener(new TextView.OnEditorActionListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.25
            @Override // android.widget.TextView.OnEditorActionListener
            public final boolean onEditorAction(TextView textView, int i, KeyEvent keyEvent) {
                return RutaEvActivity.this.m116xb8f8059d(textView, i, keyEvent);
            }
        });
        this.etIntermedio.setOnEditorActionListener(new TextView.OnEditorActionListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.26
            @Override // android.widget.TextView.OnEditorActionListener
            public final boolean onEditorAction(TextView textView, int i, KeyEvent keyEvent) {
                return RutaEvActivity.this.m117x4598309e(textView, i, keyEvent);
            }
        });
        this.etDestino.setOnEditorActionListener(new TextView.OnEditorActionListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.27
            @Override // android.widget.TextView.OnEditorActionListener
            public final boolean onEditorAction(TextView textView, int i, KeyEvent keyEvent) {
                return RutaEvActivity.this.m118xd2385b9f(textView, i, keyEvent);
            }
        });
    }

    void m103xe0fca408(View view) {
        finish();
    }

    void m104x6d9ccf09(View view) {
        pedirOrigenGps();
    }

    void m114xfa3cfa0a(View view) {
        buscar(0, this.etOrigen);
    }

    void m119x86dd250b(View view) {
        buscar(1, this.etIntermedio);
    }

    void m120x137d500c(View view) {
        buscar(2, this.etDestino);
    }

    void m121xa01d7b0d(View view) {
        this.coordIntermedio = null;
        this.nombreIntermedio = "";
        ponerTexto(this.etIntermedio, "");
        setEstado("Parada intermedia eliminada.");
    }

    void m122x2cbda60e(View view) {
        intercambiar();
    }

    void m123xb95dd10f(View view) {
        calcular();
    }

    void m124x45fdfc10(View view) {
        calcular();
    }

    void m125xd29e2711(View view) {
        this.mapa.zoomMas();
    }

    void m105x24f2a57d(View view) {
        this.mapa.zoomMenos();
    }

    void m106xb192d07e(View view) {
        this.mapa.encajar();
    }

    void m107x3e32fb7f(View view) {
        this.mapa.centrarEnMi();
    }

    static boolean lambda$configurarEventos$13(View view, MotionEvent motionEvent) {
        int actionMasked = motionEvent.getActionMasked();
        if (view.getParent() != null) {
            view.getParent().requestDisallowInterceptTouchEvent((actionMasked == 1 || actionMasked == 3) ? false : true);
        }
        return false;
    }

    void m108x57735181(View view) {
        navegarSiguienteObjetivo(false);
    }

    void m109xe4137c82(View view) {
        navegarSiguienteObjetivo(true);
    }

    void m110x70b3a783(View view) {
        alternarSeguimiento();
    }

    void m111xfd53d284(View view) {
        pedirSocActual();
    }

    void m112x89f3fd85(View view) {
        recalcularDesdeAqui();
    }

    void m113x16942886(AdapterView adapterView, View view, int i, long j) {
        if (i < 0 || i >= this.lugares.size()) {
            return;
        }
        seleccionarLugar(this.lugares.get(i));
    }

    void m115x2c57da9c(AdapterView adapterView, View view, int i, long j) {
        if (i < 0 || i >= this.filasPlan.size()) {
            return;
        }
        tocarFila(this.filasPlan.get(i));
    }

    boolean m116xb8f8059d(TextView textView, int i, KeyEvent keyEvent) {
        if (i != 3 && i != 6) {
            return false;
        }
        buscar(0, this.etOrigen);
        return true;
    }

    boolean m117x4598309e(TextView textView, int i, KeyEvent keyEvent) {
        if (i != 3 && i != 6) {
            return false;
        }
        buscar(1, this.etIntermedio);
        return true;
    }

    boolean m118xd2385b9f(TextView textView, int i, KeyEvent keyEvent) {
        if (i != 3 && i != 6) {
            return false;
        }
        buscar(2, this.etDestino);
        return true;
    }

    private void vigilarCampo(EditText editText, final int i) {
        editText.addTextChangedListener(new TextWatcher() { // from class: com.nebulosa.carlauncher.RutaEvActivity.28
            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i2, int i3, int i4) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i2, int i3, int i4) {
            }

            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
                String str;
                if (RutaEvActivity.this.ajustandoTexto || RutaEvActivity.this.cargandoAjustes) {
                    return;
                }
                String strTrim = "";
                String strTrim2 = editable == null ? "" : editable.toString().trim();
                int i2 = i;
                if (i2 == 0) {
                    str = RutaEvActivity.this.nombreOrigen;
                } else {
                    str = i2 == 1 ? RutaEvActivity.this.nombreIntermedio : RutaEvActivity.this.nombreDestino;
                }
                if (str != null) {
                    strTrim = str.trim();
                }
                if (strTrim2.equals(strTrim)) {
                    return;
                }
                int i3 = i;
                if (i3 == 0) {
                    RutaEvActivity.this.coordOrigen = null;
                } else if (i3 == 1) {
                    RutaEvActivity.this.coordIntermedio = null;
                } else {
                    RutaEvActivity.this.coordDestino = null;
                }
            }
        });
    }

    private void ponerTexto(EditText editText, String str) {
        this.ajustandoTexto = true;
        if (str == null) {
            str = "";
        }
        editText.setText(str);
        this.ajustandoTexto = false;
    }

    private void cargarAjustes() {
        SharedPreferences sharedPreferencesPrefs = Tema.prefs(this);
        int i = sharedPreferencesPrefs.getInt(Tema.K_EV_VARIANTE, 0);
        this.spVehiculo.setSelection(Math.max(0, Math.min(2, i)));
        this.etCapacidad.setText(String.valueOf(sharedPreferencesPrefs.getFloat(Tema.K_EV_CAPACIDAD, i == 1 ? 87.0f : 71.8f)));
        this.etDc.setText(String.valueOf(sharedPreferencesPrefs.getFloat(Tema.K_EV_DC, i == 1 ? 140.0f : 115.0f)));
        this.etConsumo.setText(String.valueOf(sharedPreferencesPrefs.getFloat(Tema.K_EV_CONSUMO, 190.0f)));
        this.cbConservador.setChecked(sharedPreferencesPrefs.getBoolean(Tema.K_EV_CONSERVADOR, true));
        actualizarTextoConsumoReal();
        this.etCargaKg.setText(String.valueOf(sharedPreferencesPrefs.getFloat(Tema.K_EV_CARGA_KG, 150.0f)));
        this.etVelMax.setText(String.valueOf(sharedPreferencesPrefs.getInt(Tema.K_EV_VELMAX, 120)));
        this.etMargen.setText(String.valueOf(sharedPreferencesPrefs.getFloat(Tema.K_EV_MARGEN, 5.0f)));
        this.etEvitar.setText(sharedPreferencesPrefs.getString(Tema.K_EV_EVITAR, ""));
        this.sbSocSalida.setProgress(sharedPreferencesPrefs.getInt(Tema.K_EV_SOC_SALIDA, 90));
        this.sbSocDestino.setProgress(Math.max(0, sharedPreferencesPrefs.getInt(Tema.K_EV_SOC_DESTINO, 15) - 5));
        this.sbSocCargador.setProgress(Math.max(0, sharedPreferencesPrefs.getInt(Tema.K_EV_SOC_CARGADOR, 10) - 5));
        this.sbSocMax.setProgress(Math.max(0, sharedPreferencesPrefs.getInt(Tema.K_EV_SOC_MAX, 85) - 50));
        this.spSalida.setSelection(sharedPreferencesPrefs.getInt(Tema.K_EV_SALIDA, 0));
        this.spObjetivo.setSelection(sharedPreferencesPrefs.getInt(Tema.K_EV_OBJETIVO, 1));
        this.spPotencia.setSelection(sharedPreferencesPrefs.getInt(Tema.K_EV_POTENCIA_MIN, 1));
        this.spDesvio.setSelection(sharedPreferencesPrefs.getInt(Tema.K_EV_DESVIO, 1));
        this.cbClima.setChecked(sharedPreferencesPrefs.getBoolean(Tema.K_EV_CLIMA, true));
        this.cbAc.setChecked(sharedPreferencesPrefs.getBoolean(Tema.K_EV_AC, false));
        this.nombreOrigen = sharedPreferencesPrefs.getString(Tema.K_EV_ORIGEN_TXT, "");
        this.nombreIntermedio = sharedPreferencesPrefs.getString(Tema.K_EV_INTER_TXT, "");
        this.nombreDestino = sharedPreferencesPrefs.getString(Tema.K_EV_DESTINO_TXT, "");
        this.coordOrigen = leerCoord(sharedPreferencesPrefs.getString(Tema.K_EV_ORIGEN_COORD, ""));
        this.coordIntermedio = leerCoord(sharedPreferencesPrefs.getString(Tema.K_EV_INTER_COORD, ""));
        this.coordDestino = leerCoord(sharedPreferencesPrefs.getString(Tema.K_EV_DESTINO_COORD, ""));
        if (this.coordOrigen == null) {
            this.coordOrigen = extraerCoordenadas(this.nombreOrigen);
        }
        if (this.coordIntermedio == null) {
            this.coordIntermedio = extraerCoordenadas(this.nombreIntermedio);
        }
        if (this.coordDestino == null) {
            this.coordDestino = extraerCoordenadas(this.nombreDestino);
        }
        ponerTexto(this.etOrigen, this.nombreOrigen);
        ponerTexto(this.etIntermedio, this.nombreIntermedio);
        ponerTexto(this.etDestino, this.nombreDestino);
        pintarEtiquetasSoc();
    }

    private double[] leerCoord(String str) {
        if (str != null && str.contains(",")) {
            try {
                String[] strArrSplit = str.split(",");
                return new double[]{Double.parseDouble(strArrSplit[0]), Double.parseDouble(strArrSplit[1])};
            } catch (Exception unused) {
            }
        }
        return null;
    }

    private String coordTexto(double[] dArr) {
        return dArr == null ? "" : String.format(Locale.US, "%.6f,%.6f", Double.valueOf(dArr[0]), Double.valueOf(dArr[1]));
    }

    private double[] extraerCoordenadas(String str) {
        if (str == null) {
            return null;
        }
        Matcher matcher = Pattern.compile("(-?\\d{1,3})[.,](\\d+)\\s*,\\s*(-?\\d{1,3})[.,](\\d+)").matcher(str.trim());
        while (matcher.find()) {
            try {
                double d = Double.parseDouble(matcher.group(1) + "." + matcher.group(2));
                double d2 = Double.parseDouble(matcher.group(3) + "." + matcher.group(4));
                if (d >= -90.0d && d <= 90.0d && d2 >= -180.0d && d2 <= 180.0d && (Math.abs(d) >= 1.0E-6d || Math.abs(d2) >= 1.0E-6d)) {
                    return new double[]{d, d2};
                }
            } catch (Exception unused) {
            }
        }
        return null;
    }

    private void recuperarCoordenadasDesdeCampos() {
        EditText editText;
        double[] dArrExtraerCoordenadas;
        EditText editText2;
        double[] dArrExtraerCoordenadas2;
        EditText editText3;
        double[] dArrExtraerCoordenadas3;
        if (this.coordOrigen == null && (editText3 = this.etOrigen) != null && (dArrExtraerCoordenadas3 = extraerCoordenadas(editText3.getText().toString())) != null) {
            this.coordOrigen = dArrExtraerCoordenadas3;
            this.nombreOrigen = this.etOrigen.getText().toString().trim();
        }
        if (this.coordIntermedio == null && (editText2 = this.etIntermedio) != null && (dArrExtraerCoordenadas2 = extraerCoordenadas(editText2.getText().toString())) != null) {
            this.coordIntermedio = dArrExtraerCoordenadas2;
            this.nombreIntermedio = this.etIntermedio.getText().toString().trim();
        }
        if (this.coordDestino != null || (editText = this.etDestino) == null || (dArrExtraerCoordenadas = extraerCoordenadas(editText.getText().toString())) == null) {
            return;
        }
        this.coordDestino = dArrExtraerCoordenadas;
        this.nombreDestino = this.etDestino.getText().toString().trim();
    }

    public void pintarEtiquetasSoc() {
        this.txtSocSalida.setText("Batería al salir: " + this.sbSocSalida.getProgress() + " %");
        this.txtSocDestino.setText("Batería mínima al destino: " + socDestino() + " %");
        this.txtSocCargador.setText("Batería mínima en cargadores: " + socCargador() + " %");
        this.txtSocMax.setText("Cargar como máximo hasta: " + socMax() + " %");
    }

    private int socDestino() {
        return this.sbSocDestino.getProgress() + 5;
    }

    private int socCargador() {
        return this.sbSocCargador.getProgress() + 5;
    }

    private int socMax() {
        return this.sbSocMax.getProgress() + 50;
    }

    @Override // android.app.Activity, android.view.Window.Callback
    public boolean dispatchKeyEvent(KeyEvent keyEvent) {
        if (ControlMusica.alPulsarTecla(this, keyEvent)) {
            return true;
        }
        return super.dispatchKeyEvent(keyEvent);
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        iniciarUbicacion();
        adaptarPantallaCompartida();
        RutaEvPlanner.Resultado resultado = this.plan;
        if (resultado != null) {
            this.mapa.setPlan(resultado, Tema.colorAcento(this));
        }
    }

    @Override // android.app.Activity
    public void onMultiWindowModeChanged(boolean z) {
        super.onMultiWindowModeChanged(z);
        adaptarPantallaCompartida();
        if (z) {
            Toast.makeText(this, "Pantalla compartida activada", 0).show();
        }
    }

    private void adaptarPantallaCompartida() {
        MapaRutaView mapaRutaView;
        if (this.panelFormulario == null || (mapaRutaView = this.mapa) == null) {
            return;
        }
        mapaRutaView.post(new Runnable() { // from class: com.nebulosa.carlauncher.RutaEvActivity.29
            @Override // java.lang.Runnable
            public final void run() {
                RutaEvActivity.this.m92xc7d5c752();
            }
        });
    }

    void m92xc7d5c752() {
        View viewFindViewById = findViewById(android.R.id.content);
        float f = getResources().getDisplayMetrics().density;
        int iRound = f > 0.0f ? Math.round(viewFindViewById.getWidth() / f) : 0;
        ViewGroup.LayoutParams layoutParams = this.panelFormulario.getLayoutParams();
        if (layoutParams instanceof LinearLayout.LayoutParams) {
            LinearLayout.LayoutParams layoutParams2 = (LinearLayout.LayoutParams) layoutParams;
            if (!isInMultiWindowMode()) {
                this.panelFormulario.setVisibility(0);
                layoutParams2.width = dp(400);
            } else if (iRound <= 0 || iRound >= 620) {
                this.panelFormulario.setVisibility(0);
                layoutParams2.width = dp(300);
            } else {
                this.panelFormulario.setVisibility(8);
            }
            this.panelFormulario.setLayoutParams(layoutParams2);
            int height = viewFindViewById.getHeight();
            if (height > 0 && this.contenedorMapa != null) {
                int iMax = Math.max(dp(240), Math.min(dp(440), Math.round(height * 0.46f)));
                ViewGroup.LayoutParams layoutParams3 = this.contenedorMapa.getLayoutParams();
                if (layoutParams3 != null && layoutParams3.height != iMax) {
                    layoutParams3.height = iMax;
                    this.contenedorMapa.setLayoutParams(layoutParams3);
                }
            }
            ListView listView = this.listaPlan;
            if (listView != null) {
                listView.post(new RutaEvActivity$$ExternalSyntheticLambda30(this));
            }
        }
    }

    private int dp(int i) {
        return Math.round(i * getResources().getDisplayMetrics().density);
    }

    public void ajustarAlturaListaPlan() {
        ListAdapter adapter;
        ListView listView = this.listaPlan;
        if (listView == null || (adapter = listView.getAdapter()) == null || adapter.getCount() == 0) {
            return;
        }
        int width = (this.listaPlan.getWidth() - this.listaPlan.getPaddingLeft()) - this.listaPlan.getPaddingRight();
        if (width <= 0) {
            this.listaPlan.post(new RutaEvActivity$$ExternalSyntheticLambda30(this));
            return;
        }
        int paddingTop = this.listaPlan.getPaddingTop() + this.listaPlan.getPaddingBottom();
        int iMakeMeasureSpec = View.MeasureSpec.makeMeasureSpec(width, 1073741824);
        int iMakeMeasureSpec2 = View.MeasureSpec.makeMeasureSpec(0, 0);
        View view = null;
        for (int i = 0; i < adapter.getCount(); i++) {
            view = adapter.getView(i, view, this.listaPlan);
            if (view != null) {
                view.measure(iMakeMeasureSpec, iMakeMeasureSpec2);
                paddingTop += view.getMeasuredHeight();
            }
        }
        if (adapter.getCount() > 1) {
            paddingTop += this.listaPlan.getDividerHeight() * (adapter.getCount() - 1);
        }
        ViewGroup.LayoutParams layoutParams = this.listaPlan.getLayoutParams();
        int iMax = Math.max(dp(120), paddingTop);
        if (layoutParams == null || layoutParams.height == iMax) {
            return;
        }
        layoutParams.height = iMax;
        this.listaPlan.setLayoutParams(layoutParams);
    }

    @Override // android.app.Activity
    protected void onPause() {
        guardarAjustesSilencioso();
        if (this.escuchando && this.locationManager != null && !isInMultiWindowMode()) {
            this.locationManager.removeUpdates(this.oyenteUbicacion);
            this.escuchando = false;
        }
        super.onPause();
    }

    @Override // android.app.Activity
    protected void onStop() {
        LocationManager locationManager;
        if (this.escuchando && (locationManager = this.locationManager) != null) {
            locationManager.removeUpdates(this.oyenteUbicacion);
            this.escuchando = false;
        }
        super.onStop();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        this.executor.shutdownNow();
        super.onDestroy();
    }

    private boolean permisoUbicacion() {
        return checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") == 0 || checkSelfPermission("android.permission.ACCESS_COARSE_LOCATION") == 0;
    }

    private void iniciarUbicacion() {
        Location lastKnownLocation;
        if (this.locationManager == null || this.escuchando || !permisoUbicacion()) {
            return;
        }
        try {
            if (this.locationManager.isProviderEnabled("gps")) {
                lastKnownLocation = this.locationManager.getLastKnownLocation("gps");
                this.locationManager.requestLocationUpdates("gps", 1000L, 5.0f, this.oyenteUbicacion);
                this.escuchando = true;
            } else {
                lastKnownLocation = null;
            }
            if (this.locationManager.isProviderEnabled("network")) {
                if (lastKnownLocation == null) {
                    lastKnownLocation = this.locationManager.getLastKnownLocation("network");
                }
                this.locationManager.requestLocationUpdates("network", 3000L, 15.0f, this.oyenteUbicacion);
                this.escuchando = true;
            }
            if (lastKnownLocation != null) {
                this.ubicacionActual = lastKnownLocation;
                this.mapa.setUbicacion(lastKnownLocation.getLatitude(), lastKnownLocation.getLongitude());
            }
        } catch (SecurityException unused) {
        }
    }

    @Override // android.app.Activity
    public void onRequestPermissionsResult(int i, String[] strArr, int[] iArr) {
        super.onRequestPermissionsResult(i, strArr, iArr);
        if (i == REQ_UBICACION) {
            iniciarUbicacion();
        }
    }

    private void pedirOrigenGps() {
        if (!permisoUbicacion()) {
            requestPermissions(new String[]{"android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION"}, REQ_UBICACION);
            return;
        }
        iniciarUbicacion();
        Location location = this.ubicacionActual;
        if (location != null) {
            usarUbicacionComoOrigen(location);
        } else {
            this.esperandoGpsOrigen = true;
            setEstado("Esperando una posición GPS…");
        }
    }

    public void usarUbicacionComoOrigen(Location location) {
        this.coordOrigen = new double[]{location.getLatitude(), location.getLongitude()};
        String str = String.format(Locale.US, "Mi posición (%.5f, %.5f)", Double.valueOf(location.getLatitude()), Double.valueOf(location.getLongitude()));
        this.nombreOrigen = str;
        ponerTexto(this.etOrigen, str);
        setEstado("Origen fijado en tu posición actual.");
        guardarAjustesSilencioso();
    }

    private void intercambiar() {
        double[] dArr = this.coordOrigen;
        this.coordOrigen = this.coordDestino;
        this.coordDestino = dArr;
        String str = this.nombreOrigen;
        String str2 = this.nombreDestino;
        this.nombreOrigen = str2;
        this.nombreDestino = str;
        ponerTexto(this.etOrigen, str2);
        ponerTexto(this.etDestino, this.nombreDestino);
    }

    private void buscar(int i, EditText editText) {
        String str;
        String str2;
        final String strTrim = editText.getText().toString().trim();
        if (strTrim.length() < 3) {
            Toast.makeText(this, "Escribe al menos 3 letras", 0).show();
            return;
        }
        double[] dArrExtraerCoordenadas = extraerCoordenadas(strTrim);
        if (dArrExtraerCoordenadas != null) {
            this.campoBusqueda = i;
            RutaEvApi.Lugar lugar = new RutaEvApi.Lugar();
            lugar.lat = dArrExtraerCoordenadas[0];
            lugar.lon = dArrExtraerCoordenadas[1];
            String nombreLugar = strTrim;
            if (strTrim.toLowerCase(this.es).contains("mi posición")) {
                nombreLugar = String.format(Locale.US, "Mi posición (%.5f, %.5f)", Double.valueOf(lugar.lat), Double.valueOf(lugar.lon));
            }
            lugar.nombre = nombreLugar;
            lugar.detalle = "";
            seleccionarLugar(lugar);
            return;
        }
        this.campoBusqueda = i;
        if (i == 0) {
            str = "Elige el origen";
        } else {
            str = i == 1 ? "Elige la parada intermedia" : "Elige el destino";
        }
        final String str3 = str;
        TextView textView = this.txtBusqueda;
        if (i == 0) {
            str2 = "Resultados para el origen:";
        } else if (i == 1) {
            str2 = "Resultados para la parada intermedia:";
        } else {
            str2 = "Resultados para el destino:";
        }
        textView.setText(str2);
        setEstado("Buscando «" + strTrim + "»…");
        ocultarTeclado(editText);
        final AlertDialog alertDialogShow = new AlertDialog.Builder(this).setTitle("Buscando").setMessage("Buscando «" + strTrim + "»…").setCancelable(true).show();
        Location location = this.ubicacionActual;
        final double latitude = location == null ? Double.NaN : location.getLatitude();
        Location location2 = this.ubicacionActual;
        final double longitude = location2 == null ? Double.NaN : location2.getLongitude();
        this.executor.execute(new Runnable() { // from class: com.nebulosa.carlauncher.RutaEvActivity.30
            @Override // java.lang.Runnable
            public final void run() {
                RutaEvActivity.this.m98lambda$buscar$30$comnebulosacarlauncherRutaEvActivity(strTrim, latitude, longitude, alertDialogShow, str3);
            }
        });
    }

    void m98lambda$buscar$30$comnebulosacarlauncherRutaEvActivity(final String str, double d, double d2, final AlertDialog alertDialog, final String str2) {
        try {
            final List<RutaEvApi.Lugar> listBuscarLugares = RutaEvApi.buscarLugares(str, d, d2);
            runOnUiThread(new Runnable() { // from class: com.nebulosa.carlauncher.RutaEvActivity.31
                @Override // java.lang.Runnable
                public final void run() {
                    RutaEvActivity.this.m96lambda$buscar$28$comnebulosacarlauncherRutaEvActivity(alertDialog, listBuscarLugares, str, str2);
                }
            });
        } catch (Exception e) {
            runOnUiThread(new Runnable() { // from class: com.nebulosa.carlauncher.RutaEvActivity.32
                @Override // java.lang.Runnable
                public final void run() {
                    RutaEvActivity.this.m97lambda$buscar$29$comnebulosacarlauncherRutaEvActivity(alertDialog, e);
                }
            });
        }
    }

    void m96lambda$buscar$28$comnebulosacarlauncherRutaEvActivity(AlertDialog alertDialog, List list, String str, String str2) {
        if (alertDialog.isShowing()) {
            alertDialog.dismiss();
        }
        if (isFinishing()) {
            return;
        }
        this.lugares.clear();
        this.lugares.addAll(list);
        ArrayList arrayList = new ArrayList();
        Iterator<RutaEvApi.Lugar> it = this.lugares.iterator();
        while (it.hasNext()) {
            arrayList.add(it.next().etiqueta());
        }
        if (arrayList.isEmpty()) {
            arrayList.add("Sin resultados. Prueba con ciudad, provincia y país.");
            this.listaLugares.setAdapter((ListAdapter) new ArrayAdapter(this, android.R.layout.simple_list_item_1, arrayList));
            setEstado("No he encontrado ese lugar.");
            Toast.makeText(this, "No he encontrado «" + str + "». Prueba, por ejemplo: Gijón, Asturias", 1).show();
            return;
        }
        this.listaLugares.setAdapter((ListAdapter) new ArrayAdapter(this, android.R.layout.simple_list_item_1, arrayList));
        setEstado("Toca el resultado correcto.");
        new AlertDialog.Builder(this).setTitle(str2).setItems((CharSequence[]) arrayList.toArray(new CharSequence[0]), new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.35
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                RutaEvActivity.this.m93lambda$buscar$25$comnebulosacarlauncherRutaEvActivity(dialogInterface, i);
            }
        }).setNegativeButton("Cancelar", new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.34
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                RutaEvActivity.this.m94lambda$buscar$26$comnebulosacarlauncherRutaEvActivity(dialogInterface, i);
            }
        }).setOnCancelListener(new DialogInterface.OnCancelListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.33
            @Override // android.content.DialogInterface.OnCancelListener
            public final void onCancel(DialogInterface dialogInterface) {
                RutaEvActivity.this.m95lambda$buscar$27$comnebulosacarlauncherRutaEvActivity(dialogInterface);
            }
        }).show();
    }

    void m93lambda$buscar$25$comnebulosacarlauncherRutaEvActivity(DialogInterface dialogInterface, int i) {
        if (i < 0 || i >= this.lugares.size()) {
            return;
        }
        seleccionarLugar(this.lugares.get(i));
    }

    void m94lambda$buscar$26$comnebulosacarlauncherRutaEvActivity(DialogInterface dialogInterface, int i) {
        this.calcularAlSeleccionar = false;
    }

    void m95lambda$buscar$27$comnebulosacarlauncherRutaEvActivity(DialogInterface dialogInterface) {
        this.calcularAlSeleccionar = false;
    }

    void m97lambda$buscar$29$comnebulosacarlauncherRutaEvActivity(AlertDialog alertDialog, Exception exc) {
        if (alertDialog.isShowing()) {
            alertDialog.dismiss();
        }
        setEstado("Error buscando lugares: " + mensaje(exc));
        Toast.makeText(this, "No pude buscar. Revisa la conexión a internet: " + mensaje(exc), 1).show();
    }

    private void ocultarTeclado(View view) {
        try {
            InputMethodManager inputMethodManager = (InputMethodManager) getSystemService("input_method");
            if (inputMethodManager != null) {
                inputMethodManager.hideSoftInputFromWindow(view.getWindowToken(), 0);
            }
            view.clearFocus();
        } catch (Exception unused) {
        }
    }

    private void seleccionarLugar(RutaEvApi.Lugar lugar) {
        String str;
        double[] dArr = {lugar.lat, lugar.lon};
        int i = this.campoBusqueda;
        if (i == 0) {
            this.coordOrigen = dArr;
            String str2 = lugar.nombre;
            this.nombreOrigen = str2;
            ponerTexto(this.etOrigen, str2);
            setEstado("Origen: " + lugar.etiqueta().replace("\n", " · "));
        } else if (i == 1) {
            this.coordIntermedio = dArr;
            String str3 = lugar.nombre;
            this.nombreIntermedio = str3;
            ponerTexto(this.etIntermedio, str3);
            setEstado("Parada intermedia: " + lugar.etiqueta().replace("\n", " · "));
        } else {
            this.coordDestino = dArr;
            String str4 = lugar.nombre;
            this.nombreDestino = str4;
            ponerTexto(this.etDestino, str4);
            setEstado("Destino: " + lugar.etiqueta().replace("\n", " · "));
        }
        guardarAjustesSilencioso();
        StringBuilder sb = new StringBuilder();
        int i2 = this.campoBusqueda;
        if (i2 == 0) {
            str = "Origen seleccionado: ";
        } else if (i2 == 1) {
            str = "Parada intermedia seleccionada: ";
        } else {
            str = "Destino seleccionado: ";
        }
        Toast.makeText(this, sb.append(str).append(lugar.nombre).toString(), 1).show();
        if (this.calcularAlSeleccionar) {
            this.calcularAlSeleccionar = false;
            setEstado("Lugar seleccionado. Calculando la ruta…");
            this.btnCalcular.post(new Runnable() { // from class: com.nebulosa.carlauncher.RutaEvActivity.36
                @Override // java.lang.Runnable
                public final void run() {
                    RutaEvActivity.this.calcular();
                }
            });
        }
    }

    /* v85: calibración honesta del consumo de referencia a partir de un viaje real.
       No convierte una media mixta en consumo de autopista: pide la velocidad media
       y la temperatura del viaje usado para calibrar. */
    private void mostrarCalibracionConsumo() {
        LinearLayout caja = new LinearLayout(this);
        caja.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        caja.setPadding(pad, pad, pad, 0);
        final EditText etObs = new EditText(this);
        etObs.setHint("Consumo medio del viaje (kWh/100 km)");
        etObs.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        float obsPref = Tema.prefs(this).getFloat(Tema.K_EV_CALIB_OBS, Tema.prefs(this).getFloat(Tema.K_EV_CONSUMO_OBS, 18.0f));
        etObs.setText(String.format(this.es, "%.1f", obsPref));
        final EditText etVel = new EditText(this);
        etVel.setHint("Velocidad media real del viaje (km/h)");
        etVel.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        float velPref = Tema.prefs(this).getFloat(Tema.K_EV_CALIB_VEL, 0.0f);
        if (velPref > 0.0f) etVel.setText(String.format(this.es, "%.0f", velPref));
        final EditText etTemp = new EditText(this);
        etTemp.setHint("Temperatura media aproximada (°C)");
        etTemp.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
        etTemp.setText(String.format(this.es, "%.0f", Tema.prefs(this).getFloat(Tema.K_EV_CALIB_TEMP, 20.0f)));
        caja.addView(etObs);
        caja.addView(etVel);
        caja.addView(etTemp);
        new AlertDialog.Builder(this)
            .setTitle("Calibrar consumo real")
            .setMessage("Usa un viaje representativo y lo más llano posible. La media de la última semana (más ciudad/carretera) no debe usarse como consumo de autopista si no indicas su velocidad media.")
            .setView(caja)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Aplicar", (d, w) -> {
                double obs = leerNumeroCalibracion(etObs, 5.0d, 60.0d);
                double vel = leerNumeroCalibracion(etVel, 20.0d, 180.0d);
                double temp = leerNumeroCalibracion(etTemp, -25.0d, 50.0d);
                if (Double.isNaN(obs) || Double.isNaN(vel) || Double.isNaN(temp)) {
                    Toast.makeText(this, "Revisa los tres campos: consumo 5–60, velocidad 20–180, temperatura −25–50.", Toast.LENGTH_LONG).show();
                    return;
                }
                double ref = RutaEvPlanner.referenciaDesdeObservacion(obs * 10.0d, vel, temp);
                Tema.prefs(this).edit()
                    .putFloat(Tema.K_EV_CALIB_OBS, (float) obs)
                    .putFloat(Tema.K_EV_CALIB_VEL, (float) vel)
                    .putFloat(Tema.K_EV_CALIB_TEMP, (float) temp)
                    .putFloat(Tema.K_EV_CALIB_REF, (float) ref)
                    .putLong(Tema.K_EV_CALIB_TS, System.currentTimeMillis())
                    .putFloat(Tema.K_EV_CONSUMO, (float) ref)
                    .apply();
                this.etConsumo.setText(String.format(this.es, "%.0f", ref));
                actualizarTextoConsumoReal();
                guardarAjustesSilencioso();
                Toast.makeText(this, String.format(this.es, "Referencia ajustada a %.0f Wh/km. Recalcula la ruta.", ref), Toast.LENGTH_LONG).show();
            })
            .show();
    }

    private double leerNumeroCalibracion(EditText et, double min, double max) {
        try {
            double v = Double.parseDouble(et.getText().toString().trim().replace(',', '.'));
            return (v < min || v > max) ? Double.NaN : v;
        } catch (Exception e) {
            return Double.NaN;
        }
    }

    private void actualizarTextoConsumoReal() {
        if (this.txtConsumoReal == null) {
            return;
        }
        SharedPreferences p = Tema.prefs(this);
        float obs = p.getFloat(Tema.K_EV_CONSUMO_OBS, 18.0f);
        float acum = p.getFloat(Tema.K_EV_CONSUMO_ACUM, 20.8f);
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(this.es, "Observado reciente: %.1f kWh/100 km (mixto). Acumulado: %.1f kWh/100 km.", obs, acum));
        long ts = p.getLong(Tema.K_EV_CALIB_TS, 0L);
        if (ts > 0L) {
            sb.append(String.format(this.es, " Calibrado el %s: %.1f kWh/100 km a %.0f km/h y %.0f °C → %.0f Wh/km de referencia.",
                new SimpleDateFormat("dd/MM/yyyy", this.es).format(new Date(ts)),
                p.getFloat(Tema.K_EV_CALIB_OBS, obs), p.getFloat(Tema.K_EV_CALIB_VEL, 0.0f),
                p.getFloat(Tema.K_EV_CALIB_TEMP, 20.0f), p.getFloat(Tema.K_EV_CALIB_REF, 190.0f)));
        } else {
            sb.append(" Pendiente: calibra con un viaje real indicando su velocidad media.");
        }
        this.txtConsumoReal.setText(sb.toString());
    }

    private double leerDouble(EditText editText, String str, double d, double d2) throws Exception {
        try {
            double d3 = Double.parseDouble(editText.getText().toString().trim().replace(',', '.'));
            if (d3 < d || d3 > d2) {
                throw new NumberFormatException();
            }
            return d3;
        } catch (NumberFormatException unused) {
            throw new Exception("Revisa el campo «" + str + "» (" + d + "–" + d2 + ")");
        }
    }

    private RutaEvPlanner.Vehiculo leerVehiculo() throws Exception {
        double d;
        RutaEvPlanner.Vehiculo vehiculo = new RutaEvPlanner.Vehiculo();
        int selectedItemPosition = this.spVehiculo.getSelectedItemPosition();
        vehiculo.nombre = String.valueOf(this.spVehiculo.getSelectedItem());
        vehiculo.capacidadKwh = leerDouble(this.etCapacidad, "batería", 20.0d, 220.0d);
        vehiculo.maxDcKw = leerDouble(this.etDc, "carga DC", 7.0d, 500.0d);
        vehiculo.consumoRefWhKm = leerDouble(this.etConsumo, "consumo", 70.0d, 450.0d);
        if (selectedItemPosition == 0) {
            d = 2030.0d;
        } else {
            d = selectedItemPosition == 1 ? 2140.0d : 2100.0d;
        }
        vehiculo.masaKg = d;
        return vehiculo;
    }

    private RutaEvPlanner.Opciones leerOpciones() throws Exception {
        RutaEvPlanner.Opciones opciones = new RutaEvPlanner.Opciones();
        opciones.socInicial = this.sbSocSalida.getProgress();
        opciones.socDestino = socDestino();
        opciones.socMinCargador = socCargador();
        opciones.socMaxCarga = Math.max(socMax(), Math.min(100, opciones.socMinCargador + 5));
        opciones.potenciaMinKw = new double[]{22.0d, 50.0d, 100.0d, 150.0d}[Math.max(0, Math.min(3, this.spPotencia.getSelectedItemPosition()))];
        opciones.maxDesvioKm = new double[]{2.0d, 4.0d, 7.0d, 12.0d}[Math.max(0, Math.min(3, this.spDesvio.getSelectedItemPosition()))];
        opciones.velocidadMaxKmh = leerDouble(this.etVelMax, "velocidad máxima", 50.0d, 180.0d);
        opciones.cargaKg = leerDouble(this.etCargaKg, "peso extra", 0.0d, 1000.0d);
        opciones.margenEnergia = (leerDouble(this.etMargen, "margen", 0.0d, 40.0d) / 100.0d) + 1.0d;
        opciones.objetivo = this.spObjetivo.getSelectedItemPosition();
        opciones.usarClima = this.cbClima.isChecked();
        opciones.permitirAcRespaldo = this.cbAc.isChecked();
        opciones.planConservador = this.cbConservador.isChecked();
        opciones.incertidumbreConsumo = 0.15d;
        opciones.operadoresEvitar = this.etEvitar.getText().toString().trim();
        return opciones;
    }

    private long horaSalidaMs() {
        long jCurrentTimeMillis = System.currentTimeMillis();
        int selectedItemPosition = this.spSalida.getSelectedItemPosition();
        if (selectedItemPosition == 1) {
            return jCurrentTimeMillis + 3600000;
        }
        if (selectedItemPosition == 2) {
            return jCurrentTimeMillis + 10800000;
        }
        if (selectedItemPosition != 3) {
            return jCurrentTimeMillis;
        }
        Calendar calendar = Calendar.getInstance();
        calendar.add(6, 1);
        calendar.set(11, 8);
        calendar.set(12, 0);
        calendar.set(13, 0);
        calendar.set(14, 0);
        return calendar.getTimeInMillis();
    }

    public void calcular() {
        if (this.calculando) {
            return;
        }
        recuperarCoordenadasDesdeCampos();
        if (this.coordOrigen == null) {
            if (this.etOrigen.getText().toString().trim().length() >= 3) {
                Toast.makeText(this, "Voy a buscar el origen: elige el resultado correcto", 1).show();
                this.calcularAlSeleccionar = true;
                buscar(0, this.etOrigen);
                return;
            } else {
                this.etOrigen.requestFocus();
                Toast.makeText(this, "Escribe el origen o pulsa «Mi posición»", 1).show();
                return;
            }
        }
        if (this.coordDestino == null) {
            if (this.etDestino.getText().toString().trim().length() >= 3) {
                Toast.makeText(this, "Voy a buscar el destino: elige el resultado correcto", 1).show();
                this.calcularAlSeleccionar = true;
                buscar(2, this.etDestino);
                return;
            } else {
                this.etDestino.requestFocus();
                Toast.makeText(this, "Escribe primero el destino", 1).show();
                return;
            }
        }
        if (!this.etIntermedio.getText().toString().trim().isEmpty() && this.coordIntermedio == null) {
            Toast.makeText(this, "Voy a buscar la parada intermedia: elige el resultado correcto", 1).show();
            this.calcularAlSeleccionar = true;
            buscar(1, this.etIntermedio);
            return;
        }
        try {
            final RutaEvPlanner.Vehiculo vehiculoLeerVehiculo = leerVehiculo();
            final RutaEvPlanner.Opciones opcionesLeerOpciones = leerOpciones();
            guardarAjustes();
            this.salidaPlanMs = horaSalidaMs();
            final double[] dArr = (double[]) this.coordOrigen.clone();
            final double[] dArr2 = (double[]) this.coordDestino.clone();
            final ArrayList arrayList = new ArrayList();
            arrayList.add(dArr);
            double[] dArr3 = this.coordIntermedio;
            if (dArr3 != null) {
                arrayList.add((double[]) dArr3.clone());
            }
            arrayList.add(dArr2);
            final String strTrim = this.etOrigen.getText().toString().trim();
            final String strTrim2 = this.etDestino.getText().toString().trim();
            final Set<String> setCargarExcluidos = cargarExcluidos();
            this.calculando = true;
            this.btnCalcular.setEnabled(false);
            this.btnCalcular.setText("Calculando…");
            Button button = this.btnCalcularRapido;
            if (button != null) {
                button.setEnabled(false);
                this.btnCalcularRapido.setText("Calculando…");
            }
            this.progreso.setVisibility(0);
            this.txtResumen.setText("Calculando la ruta por carretera…");
            setEstado("Calculando la ruta por carretera…");
            this.executor.execute(new Runnable() { // from class: com.nebulosa.carlauncher.RutaEvActivity.37
                @Override // java.lang.Runnable
                public final void run() {
                    try {
                        RutaEvActivity.this.m102lambda$calcular$34$comnebulosacarlauncherRutaEvActivity(arrayList, opcionesLeerOpciones, vehiculoLeerVehiculo, strTrim, strTrim2, dArr, dArr2, setCargarExcluidos);
                    } catch (Exception e) {
                        throw RutaEvActivity.sneaky(e);
                    }
                }
            });
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage(), 1).show();
        }
    }

    void m102lambda$calcular$34$comnebulosacarlauncherRutaEvActivity(List list, RutaEvPlanner.Opciones opciones, RutaEvPlanner.Vehiculo vehiculo, String str, String str2, double[] dArr, double[] dArr2, Set set) throws Exception {
        RutaEvPlanner.Resultado resultadoPlanificar;
        try {
            RutaEvApi.RutaBase rutaBaseCalcularRuta = RutaEvApi.calcularRuta(list);
            setEstado(String.format(this.es, "Ruta por carretera encontrada: %.0f km. Analizando energía, desnivel y clima…", Double.valueOf(rutaBaseCalcularRuta.distanciaM / 1000.0d)));
            List<Double> listDistanciasAcumuladas = RutaEvPlanner.distanciasAcumuladas(rutaBaseCalcularRuta.coords);
            List arrayList = new ArrayList();
            List<RutaEvPlanner.ClimaPunto> arrayList2 = new ArrayList<>();
            ArrayList arrayList3 = new ArrayList();
            if (opciones.usarClima) {
                try {
                    arrayList = RutaEvApi.elevaciones(RutaEvPlanner.muestrear(rutaBaseCalcularRuta.coords, listDistanciasAcumuladas, 81));
                } catch (Exception e) {
                    arrayList3.add("No pude obtener la altitud: " + mensaje(e));
                }
                try {
                    arrayList2 = RutaEvApi.clima(RutaEvPlanner.muestrear(rutaBaseCalcularRuta.coords, listDistanciasAcumuladas, 5), this.salidaPlanMs);
                } catch (Exception e2) {
                    arrayList3.add("No pude obtener la meteorología: " + mensaje(e2));
                }
            }
            final RutaEvPlanner.Resultado resultadoPrepararRuta = RutaEvPlanner.prepararRuta(rutaBaseCalcularRuta.coords, rutaBaseCalcularRuta.velocidadesKmh, arrayList, arrayList2, vehiculo, opciones);
            resultadoPrepararRuta.avisos.addAll(arrayList3);
            resultadoPrepararRuta.origenNombre = str.isEmpty() ? "Origen" : str;
            resultadoPrepararRuta.destinoNombre = str2.isEmpty() ? "Destino" : str2;
            resultadoPrepararRuta.origenLat = dArr[0];
            resultadoPrepararRuta.origenLon = dArr[1];
            resultadoPrepararRuta.destinoLat = dArr2[0];
            resultadoPrepararRuta.destinoLon = dArr2[1];
            runOnUiThread(new Runnable() { // from class: com.nebulosa.carlauncher.RutaEvActivity.38
                @Override // java.lang.Runnable
                public final void run() {
                    RutaEvActivity.this.m99lambda$calcular$31$comnebulosacarlauncherRutaEvActivity(resultadoPrepararRuta);
                }
            });
            double dMax = ((double) opciones.socInicial) - ((resultadoPrepararRuta.energiaConducidaKwh * 100.0d) / Math.max(1.0d, vehiculo.capacidadKwh));
            List<RutaEvPlanner.Cargador> arrayList4 = new ArrayList();
            if (dMax >= opciones.socDestino) {
                setEstado(String.format(this.es, "Puedes hacer esta ruta sin cargar (llegarías aprox. al %.0f%%). Preparando el plan…", Double.valueOf(dMax)));
                resultadoPrepararRuta.avisos.add("No he buscado paradas porque la estimación indica que llegas sin cargar con la reserva elegida.");
            } else {
                try {
                    arrayList4 = RutaEvApi.buscarCargadoresRuta(rutaBaseCalcularRuta.coords, listDistanciasAcumuladas, opciones.maxDesvioKm, new RutaEvApi.Progreso() { // from class: com.nebulosa.carlauncher.RutaEvActivity.39
                        @Override // com.nebulosa.carlauncher.RutaEvApi.Progreso
                        public final void mensaje(String str3) {
                            RutaEvActivity.this.setEstado(str3);
                        }
                    });
                } catch (Exception e3) {
                    resultadoPrepararRuta.avisos.add("No pude buscar cargadores: " + mensaje(e3) + ". Te muestro la ruta y la energía; revisa la conexión y recalcula para obtener paradas.");
                    setEstado("Ruta calculada. No pude buscar cargadores; preparo el resultado sin paradas…");
                }
            }
            ArrayList arrayList5 = new ArrayList();
            for (RutaEvPlanner.Cargador cargador : arrayList4) {
                if (!set.contains(cargador.id)) {
                    arrayList5.add(cargador);
                }
            }
            setEstado("Optimizando paradas entre " + arrayList5.size() + " cargadores…");
            RutaEvPlanner.Resultado resultadoTmp;
            try {
                resultadoTmp = RutaEvPlanner.planificar(resultadoPrepararRuta, arrayList5, vehiculo, opciones);
            } catch (Exception e4) {
                resultadoPrepararRuta.viable = false;
                resultadoPrepararRuta.socLlegada = (int) Math.floor(dMax);
                resultadoPrepararRuta.avisos.add("No pude optimizar las paradas (" + mensaje(e4) + "), pero la ruta por carretera y la energía estimada son las mostradas.");
                resultadoTmp = resultadoPrepararRuta;
            }
            resultadoPlanificar = resultadoTmp;
            resultadoPlanificar.origenNombre = resultadoPrepararRuta.origenNombre;
            resultadoPlanificar.destinoNombre = resultadoPrepararRuta.destinoNombre;
            resultadoPlanificar.origenLat = resultadoPrepararRuta.origenLat;
            resultadoPlanificar.origenLon = resultadoPrepararRuta.origenLon;
            resultadoPlanificar.destinoLat = resultadoPrepararRuta.destinoLat;
            resultadoPlanificar.destinoLon = resultadoPrepararRuta.destinoLon;
            resultadoPlanificar.creadoMs = this.salidaPlanMs;
            guardarPlan(resultadoPlanificar);
            runOnUiThread(new Runnable() { // from class: com.nebulosa.carlauncher.RutaEvActivity.40
                @Override // java.lang.Runnable
                public final void run() {
                    RutaEvActivity.this.m100lambda$calcular$32$comnebulosacarlauncherRutaEvActivity(resultadoPlanificar);
                }
            });
        } catch (Exception e5) {
            runOnUiThread(new Runnable() { // from class: com.nebulosa.carlauncher.RutaEvActivity.41
                @Override // java.lang.Runnable
                public final void run() {
                    RutaEvActivity.this.m101lambda$calcular$33$comnebulosacarlauncherRutaEvActivity(e5);
                }
            });
        }
    }

    void m99lambda$calcular$31$comnebulosacarlauncherRutaEvActivity(RutaEvPlanner.Resultado resultado) {
        if (isFinishing()) {
            return;
        }
        mostrarRutaBase(resultado);
    }

    void m100lambda$calcular$32$comnebulosacarlauncherRutaEvActivity(RutaEvPlanner.Resultado resultado) {
        this.calculando = false;
        this.btnCalcular.setEnabled(true);
        this.btnCalcular.setText("⚡ Calcular ruta y cargas");
        Button button = this.btnCalcularRapido;
        if (button != null) {
            button.setEnabled(true);
            this.btnCalcularRapido.setText("⚡ Calcular ruta");
        }
        this.progreso.setVisibility(8);
        mostrarPlan(resultado);
        setEstado(resultado.viable ? "Plan listo. Revisa las paradas antes de salir." : "No se encontró un plan viable con esos ajustes.");
    }

    void m101lambda$calcular$33$comnebulosacarlauncherRutaEvActivity(Exception exc) {
        boolean z = false;
        this.calculando = false;
        this.btnCalcular.setEnabled(true);
        this.btnCalcular.setText("⚡ Calcular ruta y cargas");
        Button button = this.btnCalcularRapido;
        if (button != null) {
            button.setEnabled(true);
            this.btnCalcularRapido.setText("⚡ Calcular ruta");
        }
        this.progreso.setVisibility(8);
        setEstado("Error: " + mensaje(exc));
        RutaEvPlanner.Resultado resultado = this.plan;
        if (resultado != null && resultado.ruta != null && !this.plan.ruta.isEmpty()) {
            z = true;
        }
        if (!z) {
            this.txtResumen.setText("No se pudo calcular la ruta.\n" + mensaje(exc) + "\nRevisa la conexión a internet y vuelve a intentarlo.");
        }
        Toast.makeText(this, "No se pudo calcular: " + mensaje(exc), 1).show();
        new AlertDialog.Builder(this).setTitle(z ? "La ruta está, pero algo falló" : "No se pudo calcular la ruta").setMessage((z ? "Nebulosa ya estaba mostrando la ruta cuando falló una fase posterior.\n\n" : "Comprueba que el teléfono/tableta tiene internet y que origen y destino están seleccionados de la lista de resultados.\n\n") + "Detalle: " + mensaje(exc)).setPositiveButton("Vale", (DialogInterface.OnClickListener) null).show();
    }

    private void guardarAjustes() {
        recuperarCoordenadasDesdeCampos();
        try {
            SharedPreferences.Editor editorEdit = Tema.prefs(this).edit();
            editorEdit.putInt(Tema.K_EV_VARIANTE, this.spVehiculo.getSelectedItemPosition());
            editorEdit.putFloat(Tema.K_EV_CAPACIDAD, (float) leerDouble(this.etCapacidad, "batería", 20.0d, 220.0d));
            editorEdit.putFloat(Tema.K_EV_DC, (float) leerDouble(this.etDc, "DC", 7.0d, 500.0d));
            editorEdit.putFloat(Tema.K_EV_CONSUMO, (float) leerDouble(this.etConsumo, "consumo", 70.0d, 450.0d));
            editorEdit.putFloat(Tema.K_EV_CARGA_KG, (float) leerDouble(this.etCargaKg, "peso", 0.0d, 1000.0d));
            editorEdit.putFloat(Tema.K_EV_MARGEN, (float) leerDouble(this.etMargen, "margen", 0.0d, 40.0d));
            editorEdit.putInt(Tema.K_EV_VELMAX, (int) leerDouble(this.etVelMax, "velocidad", 50.0d, 180.0d));
            editorEdit.putInt(Tema.K_EV_SOC_SALIDA, this.sbSocSalida.getProgress());
            editorEdit.putInt(Tema.K_EV_SOC_DESTINO, socDestino());
            editorEdit.putInt(Tema.K_EV_SOC_CARGADOR, socCargador());
            editorEdit.putInt(Tema.K_EV_SOC_MAX, socMax());
            editorEdit.putInt(Tema.K_EV_SALIDA, this.spSalida.getSelectedItemPosition());
            editorEdit.putInt(Tema.K_EV_OBJETIVO, this.spObjetivo.getSelectedItemPosition());
            editorEdit.putInt(Tema.K_EV_POTENCIA_MIN, this.spPotencia.getSelectedItemPosition());
            editorEdit.putInt(Tema.K_EV_DESVIO, this.spDesvio.getSelectedItemPosition());
            editorEdit.putString(Tema.K_EV_EVITAR, this.etEvitar.getText().toString().trim());
            editorEdit.putBoolean(Tema.K_EV_CLIMA, this.cbClima.isChecked());
            editorEdit.putBoolean(Tema.K_EV_AC, this.cbAc.isChecked());
            editorEdit.putBoolean(Tema.K_EV_CONSERVADOR, this.cbConservador.isChecked());
            editorEdit.putString(Tema.K_EV_ORIGEN_TXT, this.etOrigen.getText().toString().trim());
            editorEdit.putString(Tema.K_EV_INTER_TXT, this.etIntermedio.getText().toString().trim());
            editorEdit.putString(Tema.K_EV_DESTINO_TXT, this.etDestino.getText().toString().trim());
            editorEdit.putString(Tema.K_EV_ORIGEN_COORD, coordTexto(this.coordOrigen));
            editorEdit.putString(Tema.K_EV_INTER_COORD, coordTexto(this.coordIntermedio));
            editorEdit.putString(Tema.K_EV_DESTINO_COORD, coordTexto(this.coordDestino));
            editorEdit.apply();
        } catch (Exception unused) {
        }
    }

    private void guardarAjustesSilencioso() {
        if (this.calculando) {
            return;
        }
        guardarAjustes();
    }

    private Set<String> cargarExcluidos() {
        HashSet hashSet = new HashSet();
        String string = Tema.prefs(this).getString(Tema.K_EV_EXCLUIDOS, "");
        if (string != null) {
            Collections.addAll(hashSet, string.split(","));
        }
        hashSet.remove("");
        return hashSet;
    }

    private void guardarExcluido(String str) {
        Set<String> setCargarExcluidos = cargarExcluidos();
        setCargarExcluidos.add(str);
        Tema.prefs(this).edit().putString(Tema.K_EV_EXCLUIDOS, TextUtils.join(",", setCargarExcluidos)).apply();
    }

    private void guardarPlan(RutaEvPlanner.Resultado resultado) {
        try {
            FileOutputStream fileOutputStreamOpenFileOutput = openFileOutput(FICHERO_PLAN, 0);
            fileOutputStreamOpenFileOutput.write(resultado.aJson().toString().getBytes(StandardCharsets.UTF_8));
            fileOutputStreamOpenFileOutput.close();
        } catch (Exception unused) {
        }
    }

    private void restaurarUltimoPlan() {
        this.executor.execute(new Runnable() { // from class: com.nebulosa.carlauncher.RutaEvActivity.42
            @Override // java.lang.Runnable
            public final void run() {
                RutaEvActivity.this.m130x5dcb095d();
            }
        });
    }

    void m130x5dcb095d() {
        try {
            FileInputStream fileInputStreamOpenFileInput = openFileInput(FICHERO_PLAN);
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            byte[] bArr = new byte[8192];
            while (true) {
                int i = fileInputStreamOpenFileInput.read(bArr);
                if (i < 0) {
                    fileInputStreamOpenFileInput.close();
                    final RutaEvPlanner.Resultado resultadoDesdeJson = RutaEvPlanner.Resultado.desdeJson(new String(byteArrayOutputStream.toByteArray(), StandardCharsets.UTF_8));
                    runOnUiThread(new Runnable() { // from class: com.nebulosa.carlauncher.RutaEvActivity.43
                        @Override // java.lang.Runnable
                        public final void run() {
                            RutaEvActivity.this.m129xd12ade5c(resultadoDesdeJson);
                        }
                    });
                    return;
                }
                byteArrayOutputStream.write(bArr, 0, i);
            }
        } catch (Exception unused) {
        }
    }

    void m129xd12ade5c(RutaEvPlanner.Resultado resultado) {
        this.salidaPlanMs = resultado.creadoMs;
        mostrarPlan(resultado);
        setEstado("He restaurado tu último plan. Recalcula antes de salir si han cambiado batería o clima.");
    }

    private void mostrarRutaBase(RutaEvPlanner.Resultado resultado) {
        this.plan = resultado;
        this.anclaSocSet = false;
        this.mapa.setPlan(resultado, Tema.colorAcento(this));
        int iFloor = (int) Math.floor(((double) resultado.opciones.socInicial) - ((resultado.energiaConducidaKwh * 100.0d) / Math.max(1.0d, resultado.vehiculo.capacidadKwh)));
        long jRound = this.salidaPlanMs + Math.round(resultado.minutosConduccion * 60000.0d);
        double energiaCentralBase = resultado.energiaCentralKwh > 0.0d ? resultado.energiaCentralKwh : resultado.energiaConducidaKwh;
        this.txtResumen.setText(String.format(this.es, "Ruta encontrada · %.0f km · Conducir %s\nEnergía estimada %.1f kWh (rango %.1f–%.1f) · Sin cargar llegarías aprox. al %d%%\nBuscando cargadores y optimizando paradas…", Double.valueOf(resultado.distanciaKm), duracion(resultado.minutosConduccion), Double.valueOf(energiaCentralBase), Double.valueOf(resultado.energiaMinKwh > 0.0d ? resultado.energiaMinKwh : energiaCentralBase), Double.valueOf(resultado.energiaMaxKwh > 0.0d ? resultado.energiaMaxKwh : energiaCentralBase), Integer.valueOf(iFloor)));
        this.filasPlan.clear();
        ArrayList arrayList = new ArrayList();
        FilaPlan filaPlan = new FilaPlan();
        filaPlan.tipo = 0;
        filaPlan.texto = String.format(this.es, "Salida · %s\n%s · Batería %d%%", resultado.origenNombre, hora(this.salidaPlanMs), Integer.valueOf(resultado.opciones.socInicial));
        this.filasPlan.add(filaPlan);
        arrayList.add(filaPlan.texto);
        FilaPlan filaPlan2 = new FilaPlan();
        filaPlan2.tipo = 0;
        filaPlan2.texto = "⏳ Buscando cargadores junto a la ruta…\nLa ruta ya está dibujada; las paradas aparecerán aquí.";
        this.filasPlan.add(filaPlan2);
        arrayList.add(filaPlan2.texto);
        FilaPlan filaPlan3 = new FilaPlan();
        filaPlan3.tipo = 2;
        filaPlan3.texto = String.format(this.es, "Destino · %s\nSi no cargaras: llegada %s con aprox. %d%%", resultado.destinoNombre, hora(jRound), Integer.valueOf(iFloor));
        this.filasPlan.add(filaPlan3);
        arrayList.add(filaPlan3.texto);
        this.listaPlan.setAdapter((ListAdapter) new ArrayAdapter(this, android.R.layout.simple_list_item_1, arrayList));
        ajustarAlturaListaPlan();
        ScrollView scrollView = this.panelResultado;
        if (scrollView != null) {
            scrollView.post(new Runnable() { // from class: com.nebulosa.carlauncher.RutaEvActivity.44
                @Override // java.lang.Runnable
                public final void run() {
                    RutaEvActivity.this.m127x2a80436f();
                }
            });
        }
    }

    void m127x2a80436f() {
        this.panelResultado.smoothScrollTo(0, 0);
    }

    private void mostrarPlan(RutaEvPlanner.Resultado resultado) {
        this.plan = resultado;
        this.anclaSocSet = false;
        this.mapa.setPlan(resultado, Tema.colorAcento(this));
        long jRound = this.salidaPlanMs + Math.round(resultado.minutosTotal() * 60000.0d);
        double energiaMostrar = resultado.energiaCentralKwh > 0.0d ? resultado.energiaCentralKwh : resultado.energiaConducidaKwh;
        double d = resultado.distanciaKm > 0.0d ? (energiaMostrar * 1000.0d) / resultado.distanciaKm : 0.0d;
        String banda = resultado.energiaMaxKwh > resultado.energiaMinKwh ? String.format(this.es, " (rango %.1f–%.1f kWh)", resultado.energiaMinKwh, resultado.energiaMaxKwh) : "";
        String conservador = resultado.factorPlanEnergia > 1.0d ? " · paradas con +" + Math.round((resultado.factorPlanEnergia - 1.0d) * 100.0d) + "%" : "";
        if (resultado.viable) {
            this.txtResumen.setText(String.format(this.es, "%s → %s · %.0f km · llegada %s\nConducir %s · Cargar %s (%d paradas) · Total %s\nEnergía %.1f kWh%s · %.0f Wh/km · Batería final %d%%%s · Desnivel +%.0f/−%.0f m", resultado.origenNombre, resultado.destinoNombre, Double.valueOf(resultado.distanciaKm), hora(jRound), duracion(resultado.minutosConduccion), duracion(resultado.minutosCarga), Integer.valueOf(resultado.paradas.size()), duracion(resultado.minutosTotal()), Double.valueOf(energiaMostrar), banda, Double.valueOf(d), Integer.valueOf(resultado.socLlegada), conservador, Double.valueOf(resultado.subidaM), Double.valueOf(resultado.bajadaM)));
        } else {
            this.txtResumen.setText(String.format(this.es, "Sin plan viable · %.0f km · Energía estimada %.1f kWh\nLa ruta directa dejaría la batería en torno al %d%%. Revisa cargadores y reservas.", Double.valueOf(resultado.distanciaKm), Double.valueOf(resultado.energiaConducidaKwh), Integer.valueOf(resultado.socLlegada)));
        }
        construirItinerario(resultado);
    }

    private void construirItinerario(RutaEvPlanner.Resultado resultado) {
        String str;
        RutaEvPlanner.Resultado resultado2 = resultado;
        this.filasPlan.clear();
        ArrayList arrayList = new ArrayList();
        FilaPlan filaPlan = new FilaPlan();
        filaPlan.tipo = 0;
        filaPlan.texto = String.format(this.es, "Salida · %s\n%s · Batería %d%%", resultado2.origenNombre, hora(this.salidaPlanMs), Integer.valueOf(resultado2.opciones.socInicial));
        this.filasPlan.add(filaPlan);
        arrayList.add(filaPlan.texto);
        int i = 0;
        double d = 0.0d;
        double d2 = 0.0d;
        double d3 = 0.0d;
        while (i < resultado2.paradas.size()) {
            RutaEvPlanner.Parada parada = resultado2.paradas.get(i);
            double d4 = d3 + parada.minutosDesdeAnterior;
            long jRound = this.salidaPlanMs + Math.round(60000.0d * d4);
            double d5 = d4 + parada.minutosCarga;
            double d6 = d + parada.kmDesdeAnterior;
            double d7 = d2 + parada.minutosDesdeAnterior;
            RutaEvPlanner.Cargador cargador = parada.cargador;
            FilaPlan filaPlan2 = new FilaPlan();
            filaPlan2.tipo = 1;
            filaPlan2.indiceParada = i;
            if (cargador.potenciaKw > 0.0d) {
                str = String.format(this.es, "%.0f kW", Double.valueOf(cargador.potenciaKw));
            } else {
                str = String.format(this.es, "≈%.0f kW (OSM sin potencia)", Double.valueOf(cargador.potenciaCalculoKw));
            }
            String str2 = cargador.numPuntos > 0 ? " · " + cargador.numPuntos + " puntos" : "";
            String str3 = (cargador.conectores == null || cargador.conectores.isEmpty()) ? "conector no indicado" : cargador.conectores;
            Locale locale = this.es;
            int i2 = i + 1;
            Integer numValueOf = Integer.valueOf(i2);
            String strTitulo = cargador.titulo();
            if (cargador.operador.isEmpty()) {
                arrayList = arrayList;
            } else {
                jRound = jRound;
                filaPlan2.texto = String.format(locale, "%d · %s%s\nLlegada %s con %d%% · Cargar %s (+%.1f kWh) → %d%%\n%s · %s%s · Desvío %.1f km%s", numValueOf, strTitulo, !cargador.operador.equalsIgnoreCase(cargador.titulo()) ? " · " + cargador.operador : "", hora(jRound), Integer.valueOf(parada.llegadaSoc), duracion(parada.minutosCarga), Double.valueOf(parada.kwh), Integer.valueOf(parada.salidaSoc), str, str3, str2, Double.valueOf(cargador.lateralKm), cargador.direccion.isEmpty() ? "" : "\n" + cargador.direccion);
                this.filasPlan.add(filaPlan2);
                arrayList.add(filaPlan2.texto);
            }
            if (cargador.operador.isEmpty()) {
                filaPlan2.texto = String.format(locale, "%d · %s%s\nLlegada %s con %d%% · Cargar %s (+%.1f kWh) → %d%%\n%s · %s%s · Desvío %.1f km%s", numValueOf, strTitulo, "", hora(jRound), Integer.valueOf(parada.llegadaSoc), duracion(parada.minutosCarga), Double.valueOf(parada.kwh), Integer.valueOf(parada.salidaSoc), str, str3, str2, Double.valueOf(cargador.lateralKm), cargador.direccion.isEmpty() ? "" : "\n" + cargador.direccion);
                this.filasPlan.add(filaPlan2);
                arrayList.add(filaPlan2.texto);
            }
            if (!parada.alternativas.isEmpty()) {
                StringBuilder sbAlt = new StringBuilder("\nPlan B cercano:");
                for (String alt : parada.alternativas) {
                    sbAlt.append("\n• ").append(alt);
                }
                filaPlan2.texto = filaPlan2.texto + sbAlt.toString();
                if (!arrayList.isEmpty()) {
                    arrayList.set(arrayList.size() - 1, filaPlan2.texto);
                }
            }
            resultado2 = resultado;
            arrayList = arrayList;
            d = d6;
            d2 = d7;
            i = i2;
            d3 = d5;
        }
        ArrayList arrayList2 = arrayList;
        FilaPlan filaPlan3 = new FilaPlan();
        filaPlan3.tipo = 2;
        filaPlan3.texto = String.format(this.es, "Destino · %s\nLlegada %s con %d%% · Último tramo %.0f km / %s", resultado.destinoNombre, hora(this.salidaPlanMs + Math.round(resultado.minutosTotal() * 60000.0d)), Integer.valueOf(resultado.socLlegada), Double.valueOf(Math.max(0.0d, resultado.distanciaKm - d)), duracion(Math.max(0.0d, resultado.minutosConduccion - d2)));
        this.filasPlan.add(filaPlan3);
        arrayList2.add(filaPlan3.texto);
        for (String str4 : resultado.avisos) {
            FilaPlan filaPlan4 = new FilaPlan();
            filaPlan4.tipo = 0;
            filaPlan4.texto = "⚠ " + str4;
            this.filasPlan.add(filaPlan4);
            arrayList2.add(filaPlan4.texto);
        }
        this.listaPlan.setAdapter((ListAdapter) new ArrayAdapter(this, android.R.layout.simple_list_item_1, arrayList2));
        ajustarAlturaListaPlan();
    }

    private void tocarFila(FilaPlan filaPlan) {
        if (this.plan == null) {
            return;
        }
        if (filaPlan.tipo == 2) {
            navegarWaze(this.plan.destinoLat, this.plan.destinoLon, this.plan.destinoNombre);
            return;
        }
        if (filaPlan.tipo != 1 || filaPlan.indiceParada < 0 || filaPlan.indiceParada >= this.plan.paradas.size()) {
            return;
        }
        final RutaEvPlanner.Parada parada = this.plan.paradas.get(filaPlan.indiceParada);
        final RutaEvPlanner.Cargador cargador = parada.cargador;
        new AlertDialog.Builder(this).setTitle(cargador.titulo()).setItems(new String[]{"Navegar con el GPS", "Compartir pantalla con el GPS", "Marcar carga realizada / introducir %", "Excluir este cargador y recalcular", "Ver en OpenStreetMap"}, new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.45
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                RutaEvActivity.this.m132lambda$tocarFila$38$comnebulosacarlauncherRutaEvActivity(cargador, parada, dialogInterface, i);
            }
        }).show();
    }

    void m132lambda$tocarFila$38$comnebulosacarlauncherRutaEvActivity(RutaEvPlanner.Cargador cargador, RutaEvPlanner.Parada parada, DialogInterface dialogInterface, int i) {
        if (i == 0) {
            navegarWaze(cargador.lat, cargador.lon, cargador.titulo(), false);
            return;
        }
        if (i == 1) {
            navegarWaze(cargador.lat, cargador.lon, cargador.titulo(), true);
            return;
        }
        if (i == 2) {
            pedirSocActual(parada.salidaSoc, cargador.alongKm);
            return;
        }
        if (i == 3) {
            guardarExcluido(cargador.id);
            setEstado("Cargador excluido. Recalculando…");
            calcular();
        } else if (i == 4) {
            startActivity(new Intent("android.intent.action.VIEW", Uri.parse("https://www.openstreetmap.org/?mlat=" + cargador.lat + "&mlon=" + cargador.lon + "#map=17/" + cargador.lat + "/" + cargador.lon)));
        }
    }

    private void navegarSiguienteObjetivo(boolean z) {
        RutaEvPlanner.Resultado resultado = this.plan;
        if (resultado == null || !resultado.viable) {
            Toast.makeText(this, "Calcula primero un plan viable", 0).show();
            return;
        }
        double d = this.ubicacionActual != null ? RutaEvPlanner.proyectar(this.plan.ruta, this.ubicacionActual.getLatitude(), this.ubicacionActual.getLongitude())[0] : 0.0d;
        for (RutaEvPlanner.Parada parada : this.plan.paradas) {
            if (parada.cargador != null && parada.cargador.alongKm > 0.5d + d) {
                navegarWaze(parada.cargador.lat, parada.cargador.lon, parada.cargador.titulo(), z);
                return;
            }
        }
        navegarWaze(this.plan.destinoLat, this.plan.destinoLon, this.plan.destinoNombre, z);
    }

    private void navegarWaze(double d, double d2, String str) {
        navegarWaze(d, d2, str, false);
    }

    private void navegarWaze(double d, double d2, String str, boolean z) {
        /* v87: «Compartir pantalla con el GPS» respeta la app de navegación
           elegida en Ajustes (Magic Earth, Google Maps…) y no impone Waze. */
        if (z) {
            String pref = Tema.prefs(this).getString(Tema.K_APP_NAV, "");
            if (abrirRutaEnApp(pref, d, d2, str, true)) {
                return;
            }
            String[] otras = {"com.generalmagic.magicearth", "com.google.android.apps.maps"};
            for (String paquete : otras) {
                if (abrirRutaEnApp(paquete, d, d2, str, true)) {
                    return;
                }
            }
        }
        if (paqueteInstalado("com.Waze")) {
            Intent intent = new Intent("android.intent.action.VIEW", Uri.parse(String.format(Locale.US, "https://Waze.com/ul?ll=%.6f,%.6f&navigate=yes", Double.valueOf(d), Double.valueOf(d2))));
            intent.setPackage("com.Waze");
            if (lanzarExterno(intent, z)) {
                return;
            }
        }
        mostrarAlternativasSinWaze(d, d2, str, z);
    }

    /* v87: abre la ruta en una app concreta. Devuelve false si no está
       instalada o si el sistema no deja abrirla (así se prueba la siguiente). */
    private boolean abrirRutaEnApp(String paquete, double d, double d2, String str, boolean z) {
        if (paquete == null || paquete.trim().isEmpty() || !paqueteInstalado(paquete)) {
            return false;
        }
        try {
            Intent intent;
            if ("com.Waze".equals(paquete)) {
                intent = new Intent("android.intent.action.VIEW", Uri.parse(String.format(Locale.US, "https://Waze.com/ul?ll=%.6f,%.6f&navigate=yes", Double.valueOf(d), Double.valueOf(d2))));
            } else if ("com.google.android.apps.maps".equals(paquete)) {
                intent = new Intent("android.intent.action.VIEW", Uri.parse(String.format(Locale.US, "https://www.google.com/maps/dir/?api=1&destination=%.6f,%.6f&travelmode=driving&dir_action=navigate", Double.valueOf(d), Double.valueOf(d2))));
            } else {
                intent = new Intent("android.intent.action.VIEW", Uri.parse(String.format(Locale.US, "geo:%.6f,%.6f?q=%.6f,%.6f", Double.valueOf(d), Double.valueOf(d2), Double.valueOf(d), Double.valueOf(d2))));
            }
            intent.setPackage(paquete);
            return lanzarExterno(intent, z);
        } catch (Exception unused) {
            return false;
        }
    }

    /* v87: blindado. Si el equipo no permite abrir el GPS «al lado», se
       reintenta a pantalla completa; si tampoco, se avisa. Antes, cuando
       FLAG_ACTIVITY_LAUNCH_ADJACENT no se aplicaba, no pasaba nada y la
       pantalla se quedaba negra sin explicación. */
    private boolean lanzarExterno(Intent intent, boolean z) {
        boolean alLado = false;
        if (z && Build.VERSION.SDK_INT >= 24) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT);
                alLado = true;
            } catch (Exception unused) {
                alLado = false;
            }
        }
        try {
            startActivity(intent);
            if (alLado && !isInMultiWindowMode()) {
                Toast.makeText(this, "Este equipo no está en pantalla dividida: el GPS se abre a pantalla completa. Para verlo al lado, deja Nebulosa dividida y vuelve a pulsar «Compartir pantalla con el GPS».", 1).show();
            }
            return true;
        } catch (Exception e) {
            if (alLado) {
                try {
                    Intent normal = new Intent(intent);
                    normal.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(normal);
                    Toast.makeText(this, "Este equipo no permite abrir el GPS al lado: se abre a pantalla completa", 1).show();
                    return true;
                } catch (Exception unused2) {
                }
            }
            Toast.makeText(this, "No se pudo abrir la app de GPS. Elige otra en Ajustes → App de navegación", 1).show();
            return false;
        }
    }

    private boolean paqueteInstalado(String str) {
        try {
            return getPackageManager().getLaunchIntentForPackage(str) != null;
        } catch (Exception unused) {
            return false;
        }
    }

    /* v87: en lugar de exigir Waze, ofrece todas las apps de navegación
       instaladas (la elegida en Ajustes, Google Maps, Magic Earth, OsmAnd,
       Sygic). Así «Compartir pantalla con el GPS» funciona también en
       equipos donde solo hay Google Maps o Magic Earth. */
    private void mostrarAlternativasSinWaze(final double d, final double d2, String str, final boolean z) {
        final ArrayList<String> paquetes = new ArrayList<>();
        ArrayList<String> etiquetas = new ArrayList<>();
        String pref = Tema.prefs(this).getString(Tema.K_APP_NAV, "");
        String[] candidatos = {pref, "com.google.android.apps.maps", "com.generalmagic.magicearth", "net.osmand.plus", "net.osmand", "com.sygic.aura"};
        for (int i = 0; i < candidatos.length; i++) {
            String paquete = candidatos[i];
            if (paquete == null || paquete.trim().isEmpty() || paquetes.contains(paquete) || !paqueteInstalado(paquete)) {
                continue;
            }
            paquetes.add(paquete);
            etiquetas.add("Abrir la ruta con " + nombrePaquete(paquete));
        }
        if (paquetes.isEmpty()) {
            etiquetas.add("Instalar una app de GPS");
        }
        etiquetas.add("Ver el punto en OpenStreetMap");
        new AlertDialog.Builder(this).setTitle("¿Con qué app abro el GPS?").setItems(etiquetas.toArray(new String[0]), new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.46
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                if (i < paquetes.size()) {
                    abrirRutaEnApp(paquetes.get(i), d, d2, "", z);
                    return;
                }
                if (paquetes.isEmpty()) {
                    instalarWaze();
                    return;
                }
                lanzarExterno(new Intent("android.intent.action.VIEW", Uri.parse(String.format(Locale.US, "https://www.openstreetmap.org/?mlat=%.6f&mlon=%.6f#map=16/%.6f/%.6f", Double.valueOf(d), Double.valueOf(d2), Double.valueOf(d), Double.valueOf(d2)))), z);
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
        setEstado("Elige la app de GPS. Nebulosa no impone Waze: también vale Google Maps o Magic Earth.");
    }

    private String nombrePaquete(String paquete) {
        try {
            PackageManager pm = getPackageManager();
            return String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(paquete, 0)));
        } catch (Exception unused) {
            return paquete;
        }
    }

    void m126x1f98c995(double d, double d2, boolean z, DialogInterface dialogInterface, int i) {
        if (i == 0) {
            instalarWaze();
        } else if (i == 1) {
            abrirGoogleMaps(d, d2, z);
        } else if (i == 2) {
            lanzarExterno(new Intent("android.intent.action.VIEW", Uri.parse(String.format(Locale.US, "https://www.openstreetmap.org/?mlat=%.6f&mlon=%.6f#map=16/%.6f/%.6f", Double.valueOf(d), Double.valueOf(d2), Double.valueOf(d), Double.valueOf(d2)))), z);
        }
    }

    private void instalarWaze() {
        try {
            startActivity(new Intent("android.intent.action.VIEW", Uri.parse("market://details?id=com.Waze")));
        } catch (Exception unused) {
            startActivity(new Intent("android.intent.action.VIEW", Uri.parse("https://play.google.com/store/apps/details?id=com.Waze")));
        }
    }

    private void abrirGoogleMaps(double d, double d2, boolean z) {
        double latitude;
        double longitude;
        RutaEvPlanner.Resultado resultado = this.plan;
        boolean z2 = true;
        double d3 = 0.0d;
        if (resultado != null) {
            latitude = resultado.origenLat;
            longitude = this.plan.origenLon;
            Location location = this.ubicacionActual;
            if (location != null) {
                double dDistanciaKm = RutaEvPlanner.distanciaKm(location.getLatitude(), this.ubicacionActual.getLongitude(), this.plan.origenLat, this.plan.origenLon);
                double[] dArrProyectar = RutaEvPlanner.proyectar(this.plan.ruta, this.ubicacionActual.getLatitude(), this.ubicacionActual.getLongitude());
                double d4 = dArrProyectar[0];
                if (dDistanciaKm > 25.0d && dArrProyectar[1] > 2.0d) {
                    z2 = false;
                }
                if (z2) {
                    double latitude2 = this.ubicacionActual.getLatitude();
                    longitude = this.ubicacionActual.getLongitude();
                    latitude = latitude2;
                }
                d3 = d4;
            } else {
                z2 = false;
            }
        } else {
            Location location2 = this.ubicacionActual;
            if (location2 != null) {
                latitude = location2.getLatitude();
                longitude = this.ubicacionActual.getLongitude();
            } else {
                latitude = d;
                longitude = d2;
                z2 = false;
            }
        }
        StringBuilder sb = new StringBuilder("https://www.google.com/maps/dir/?api=1");
        sb.append(String.format(Locale.US, "&origin=%.6f,%.6f", Double.valueOf(latitude), Double.valueOf(longitude)));
        sb.append(String.format(Locale.US, "&destination=%.6f,%.6f", Double.valueOf(d), Double.valueOf(d2)));
        sb.append("&travelmode=driving&dir_action=navigate");
        RutaEvPlanner.Resultado resultado2 = this.plan;
        if (resultado2 != null && Math.abs(d - resultado2.destinoLat) < 1.0E-6d && Math.abs(d2 - this.plan.destinoLon) < 1.0E-6d && !this.plan.paradas.isEmpty()) {
            StringBuilder sb2 = new StringBuilder();
            for (RutaEvPlanner.Parada parada : this.plan.paradas) {
                if (parada.cargador != null && (!z2 || parada.cargador.alongKm > 0.3d + d3)) {
                    if (sb2.length() > 0) {
                        sb2.append("%7C");
                    }
                    sb2.append(String.format(Locale.US, "%.6f,%.6f", Double.valueOf(parada.cargador.lat), Double.valueOf(parada.cargador.lon)));
                }
            }
            if (sb2.length() > 0) {
                sb.append("&waypoints=").append((CharSequence) sb2);
            }
        }
        lanzarExterno(new Intent("android.intent.action.VIEW", Uri.parse(sb.toString())), z);
    }

    private void alternarSeguimiento() {
        RutaEvPlanner.Resultado resultado = this.plan;
        if (resultado == null || !resultado.viable) {
            Toast.makeText(this, "Calcula primero un plan viable", 0).show();
            return;
        }
        boolean z = !this.seguimiento;
        this.seguimiento = z;
        this.btnSeguimiento.setText(z ? "Detener seguimiento" : "Seguir viaje");
        if (this.seguimiento) {
            this.anclaSocSet = false;
            iniciarUbicacion();
            this.txtSeguimiento.setText("Seguimiento activo: esperando GPS…");
            Location location = this.ubicacionActual;
            if (location != null) {
                actualizarSeguimiento(location);
                return;
            }
            return;
        }
        this.txtSeguimiento.setText("Seguimiento detenido.");
    }

    private double socObd() {
        ObdManager obdManager = ObdManager.get();
        if (!obdManager.conectado || obdManager.demo || Float.isNaN(obdManager.bateriaEvPct) || obdManager.bateriaEvPct < 0.0f || obdManager.bateriaEvPct > 100.0f) {
            return Double.NaN;
        }
        return obdManager.bateriaEvPct;
    }

    private double socActualEnKm(double d) {
        double dSocObd = socObd();
        if (!Double.isNaN(dSocObd)) {
            this.kmAnclaSoc = d;
            this.socAncla = dSocObd;
            this.anclaSocSet = true;
            return dSocObd;
        }
        if (!this.anclaSocSet) {
            this.kmAnclaSoc = d;
            this.socAncla = this.plan.socPlanificadoEnKm(d);
            this.anclaSocSet = true;
        }
        return Math.max(0.0d, Math.min(100.0d, this.socAncla - ((Math.max(0.0d, this.plan.energiaEnKm(d) - this.plan.energiaEnKm(this.kmAnclaSoc)) * 100.0d) / Math.max(1.0d, this.plan.vehiculo.capacidadKwh))));
    }

    public void actualizarSeguimiento(Location location) {
        RutaEvPlanner.Parada parada;
        double d;
        RutaEvPlanner.Resultado resultado = this.plan;
        if (resultado == null || resultado.ruta.isEmpty()) {
            return;
        }
        double[] dArrProyectar = RutaEvPlanner.proyectar(this.plan.ruta, location.getLatitude(), location.getLongitude());
        double d2 = dArrProyectar[0];
        int i = 1;
        double d3 = dArrProyectar[1];
        double dSocActualEnKm = socActualEnKm(d2);
        String str = Double.isNaN(socObd()) ? "estimada" : "OBD";
        Iterator<RutaEvPlanner.Parada> it = this.plan.paradas.iterator();
        while (true) {
            if (!it.hasNext()) {
                parada = null;
                break;
            }
            RutaEvPlanner.Parada next = it.next();
            if (next.cargador != null && next.cargador.alongKm > 0.3d + d2) {
                parada = next;
                break;
            } else {
                d3 = d3;
                str = str;
                i = i;
            }
        }
        if (parada == null) {
            d = this.plan.ruta.get(this.plan.ruta.size() - i).km;
        } else {
            d = parada.cargador.alongKm;
        }
        String strTitulo = parada == null ? this.plan.destinoNombre : parada.cargador.titulo();
        double d4 = d3;
        double dMax = dSocActualEnKm - ((Math.max(0.0d, this.plan.energiaEnKm(d) - this.plan.energiaEnKm(d2)) * 100.0d) / Math.max(1.0d, this.plan.vehiculo.capacidadKwh));
        double dSocPlanificadoEnKm = this.plan.socPlanificadoEnKm(d2);
        double d5 = dSocActualEnKm - dSocPlanificadoEnKm;
        String str2 = str;
        double d6 = d;
        double dMax2 = Math.max(0.0d, RutaEvPlanner.tiempoEnKm(this.plan.ruta, this.plan.ruta.get(this.plan.ruta.size() - 1).km) - RutaEvPlanner.tiempoEnKm(this.plan.ruta, d2));
        for (RutaEvPlanner.Parada parada2 : this.plan.paradas) {
            if (parada2.cargador != null && parada2.cargador.alongKm > d2) {
                dMax2 += parada2.minutosCarga;
            }
        }
        long jCurrentTimeMillis = System.currentTimeMillis() + Math.round(dMax2 * 60000.0d);
        String str3 = d4 > 0.75d ? " · Fuera de la ruta (" + String.format(this.es, "%.1f", Double.valueOf(d4)) + " km)" : "";
        if (d5 < -5.0d) {
            str3 = str3 + " · Vas por debajo del plan: considera recalcular";
        }
        this.txtSeguimiento.setText(String.format(this.es, "Batería %s: %.0f%% (plan %.0f%%, %+0.0f) · %s en %.0f km → %.0f%% · ETA %s%s", str2, Double.valueOf(dSocActualEnKm), Double.valueOf(dSocPlanificadoEnKm), Double.valueOf(d5), strTitulo, Double.valueOf(Math.max(0.0d, d6 - d2)), Double.valueOf(dMax), hora(jCurrentTimeMillis), str3));
    }

    private void pedirSocActual() {
        int progress = this.sbSocSalida.getProgress();
        RutaEvPlanner.Resultado resultado = this.plan;
        double d = 0.0d;
        if (resultado != null) {
            if (this.ubicacionActual != null) {
                d = RutaEvPlanner.proyectar(resultado.ruta, this.ubicacionActual.getLatitude(), this.ubicacionActual.getLongitude())[0];
                progress = (int) Math.round(socActualEnKm(d));
            } else {
                progress = resultado.opciones.socInicial;
            }
        }
        pedirSocActual(progress, d);
    }

    private void pedirSocActual(int i, final double d) {
        final EditText editText = new EditText(this);
        editText.setInputType(2);
        editText.setHint("0–100");
        editText.setText(String.valueOf(Math.max(0, Math.min(100, i))));
        editText.setSelection(editText.getText().length());
        new AlertDialog.Builder(this).setTitle("Batería actual").setMessage("Introduce el porcentaje que muestra el coche ahora.").setView(editText).setPositiveButton("Guardar", new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.RutaEvActivity.47
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                RutaEvActivity.this.m128lambda$pedirSocActual$40$comnebulosacarlauncherRutaEvActivity(editText, d, dialogInterface, i2);
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    void m128lambda$pedirSocActual$40$comnebulosacarlauncherRutaEvActivity(EditText editText, double d, DialogInterface dialogInterface, int i) {
        try {
            int i2 = Integer.parseInt(editText.getText().toString().trim());
            if (i2 < 0 || i2 > 100) {
                throw new NumberFormatException();
            }
            this.socAncla = i2;
            this.kmAnclaSoc = d;
            this.anclaSocSet = true;
            if (this.plan != null && !this.seguimiento) {
                alternarSeguimiento();
            }
            Location location = this.ubicacionActual;
            if (location != null) {
                actualizarSeguimiento(location);
            } else {
                this.txtSeguimiento.setText("Batería actual fijada en " + i2 + " %.");
            }
        } catch (NumberFormatException unused) {
            Toast.makeText(this, "Introduce un valor entre 0 y 100", 0).show();
        }
    }

    /* Reconstruido desde el bytecode: con plan viable usa el SOC proyectado;
       si no, usa el SOC del OBD (si no es NaN); en caso NaN conserva el valor
       actual del seekbar. La cola (usarUbicacion/setProgress/calcular) se
       ejecuta una sola vez. */
    private void recalcularDesdeAqui() {
        if (this.ubicacionActual == null) {
            Toast.makeText(this, "Todavía no tengo posición GPS", 0).show();
            pedirOrigenGps();
            return;
        }
        if (this.coordDestino == null) {
            Toast.makeText(this, "Selecciona primero un destino", 0).show();
            return;
        }
        int progress = this.sbSocSalida.getProgress();
        RutaEvPlanner.Resultado resultado = this.plan;
        if (resultado != null && resultado.viable) {
            progress = (int) Math.round(socActualEnKm(RutaEvPlanner.proyectar(this.plan.ruta, this.ubicacionActual.getLatitude(), this.ubicacionActual.getLongitude())[0]));
        } else if (!Double.isNaN(socObd())) {
            progress = (int) Math.round(socObd());
        }
        usarUbicacionComoOrigen(this.ubicacionActual);
        this.sbSocSalida.setProgress(Math.max(0, Math.min(100, progress)));
        this.spSalida.setSelection(0);
        calcular();
    }

    public void setEstado(final String str) {
        runOnUiThread(new Runnable() { // from class: com.nebulosa.carlauncher.RutaEvActivity.48
            @Override // java.lang.Runnable
            public final void run() {
                RutaEvActivity.this.m131lambda$setEstado$41$comnebulosacarlauncherRutaEvActivity(str);
            }
        });
    }

    void m131lambda$setEstado$41$comnebulosacarlauncherRutaEvActivity(String str) {
        if (isFinishing()) {
            return;
        }
        TextView textView = this.txtEstado;
        if (textView != null) {
            textView.setText(str);
        }
        TextView textView2 = this.txtEstadoMapa;
        if (textView2 != null) {
            textView2.setText(str);
        }
    }

    private String mensaje(Exception exc) {
        return exc.getMessage() == null ? exc.toString() : exc.getMessage();
    }

    private String duracion(double d) {
        long jRound = Math.round(d);
        long j = jRound / 60;
        long j2 = jRound % 60;
        return (j <= 0 ? new StringBuilder().append(j2) : new StringBuilder().append(j).append(" h ").append(String.format(this.es, "%02d", Long.valueOf(j2)))).append(" min").toString();
    }

    /* Relanza la excepción original sin envolverla (como hacía el bytecode). */
    @SuppressWarnings("unchecked")
    private static <T extends Throwable> RuntimeException sneaky(Throwable t) throws T {
        throw (T) t;
    }

    private String hora(long j) {
        Date date;
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("HH:mm", this.es);
        Calendar calendar = Calendar.getInstance();
        Calendar calendar2 = Calendar.getInstance();
        calendar2.setTimeInMillis(j);
        if (calendar2.get(6) == calendar.get(6) && calendar2.get(1) == calendar.get(1)) {
            date = new Date(j);
        } else {
            simpleDateFormat = new SimpleDateFormat("d MMM HH:mm", this.es);
            date = new Date(j);
        }
        return simpleDateFormat.format(date);
    }
}
