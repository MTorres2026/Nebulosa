package com.nebulosa.carlauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.content.ActivityNotFoundException;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.LauncherApps;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.pm.ShortcutInfo;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.location.GnssStatus;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.GestureDetector;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.view.WindowManager;
import android.text.InputType;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/* JADX INFO: loaded from: classes.dex */
public class MainActivity extends Activity {
    private static final String PAQUETE_ABRP = "com.iternio.abrpapp";
    private static final String PAQUETE_MELD = "com.meld.app";
    /* v192: accesos directos pedidos: RadioVM y Waze. Waze tiene paquete fijo;
       para RadioVM se prueban los identificadores habituales de la app de radio
       y, si el usuario eligió otra en Ajustes → Apps, manda esa. */
    private static final String[] PAQUETES_RADIOVM = {
            "com.radiovm", "radiovm.com.radiovm", "es.radiovm", "com.radiovm.app",
            "fm.radiovm", "com.vmradio", "com.vm.radio", "radiovm"
    };
    private static final String PAQUETE_WAZE = "com.Waze";
    private static final int REQ_UBICACION = 42;
    /* v90: permiso «mostrar sobre otras apps» para el panel flotante. */
    private static final int REQ_OVERLAY_NAV = 4720;
    private TextView bateriaTxt;
    private LauncherApps.Callback callbackSplit;
    private CarreteraAnimadaView carreteraAnimada;
    /* v175: cuadro pequeño del coche incrustado en la pantalla de inicio. */
    private CuadroClusterView cuadroCluster;
    /* v181: widget de mapa entre el velocímetro y el cuadro. */
    /* v184: batería y consumos en el hueco del velocímetro (y como widget). */
    private WidgetEnergia widgetEnergiaCaja;
    private WidgetEnergia widgetEnergia;
    private boolean gpsMinimizadoDescartado;
    private View panelVelocidadDigital;
    private TextView velocidadDigitalTxt;
    private TextView velocidadUnidadTxt;
    private boolean conduccionBloqueada379;
    private long conduccionParadaDesde379;
    private boolean demoConduccion379;
    private float demoDistancia379;
    private LinearLayout favGridDer;
    private TextView favHint;
    private FondoNebulosaView fondo;
    private TextView fuenteVel;
    private GaugeView gaugeRpm;
    private GaugeView gaugeTemp;
    private GaugeView gaugeVel;
    private GestureDetector gestos;
    private GnssStatus.Callback gnssCallback;
    private GraficaView grafica;
    /* v193: mínimo y máximo del viaje bajo la gráfica. */
    private TextView viajeMin;
    private TextView viajeMax;
    private LauncherApps launcherAppsSplit;
    private TextView lblEnergia;
    private LocationManager locationManager;
    private ImageButton mNext;
    private ImageButton mPause;
    private ImageButton mPlay;
    private ImageButton mPrev;
    private ImageView musArte;
    private TextView musArtista;
    private ProgressBar musProgreso;
    private TextView musTDer;
    private TextView musTIzq;
    private TextView musTitulo;
    private NavegacionEscena3741 navegacionEscena3741;
    private TextView obdEstado;
    private View overlayNoche;
    private TextView pagTxt;
    private View panelFavDer;
    private View panelViaje;
    private PantallaConduccionView pantallaConduccion379;
    private com.nebulosa.carlauncher.ticker.BarraTicker barraTicker;
    private TextView qDist;
    private TextView qMax;
    private TextView qMedia;
    private volatile Location radarObjetivo;
    private ScrollView scrollWidgets;
    private Location ultimaUbicacion;
    private Location ultimaUbicacionConsultaAvisos;
    private TextView valAutonomia;
    private TextView valCombustible;
    private TextView valVoltaje;
    private TextView viajeStats;
    private GridLayout widgetsGrid;
    private final Locale es = new Locale("es", "ES");
    private final List<CarreteraAnimadaView> carreterasWidget = new ArrayList();
    private final TextView[] marchas = new TextView[4];
    private final TextView[] ruedas = new TextView[4];
    private boolean claro = true;
    private int cTexto = -1379848;
    private int cSec = -4799791;
    private int pagina = 0;
    private final Map<String, TextView> textos = new HashMap();
    private boolean escuchando = false;
    /* P3 (C3): true si el GPS está registrado a ritmo rápido (250 ms). */
    private boolean gpsRapidoActivo = true;
    private float velocidadGpsKmh = 0.0f;
    private float velocidadFiltradaKmh = 0.0f;
    private float velocidadGpsCrudaKmh = 0.0f;
    private long ultimoFixGpsMs = 0;
    private long inicioParadaMs = 0;
    private boolean ocultarEscenaProgramado = false;
    private int limiteCandidatoKmh = -1;
    private long limiteCandidatoViaId = 0;
    private int limiteCandidatoVeces = 0;
    private long ultimoLimiteBuenoMs = 0;
    private long ultimaViaAvisoId = 0;
    private String ultimaViaAvisoRef = "";
    private int satelitesUsados = -1;
    private float velocidadActualKmh = 0.0f;
    private boolean escenaCarreteraActiva = false;
    private final Runnable ocultarEscenaCarretera = new Runnable() { // from class: com.nebulosa.carlauncher.MainActivity.1
        @Override // java.lang.Runnable
        public final void run() {
            MainActivity.this.m47lambda$new$0$comnebulosacarlauncherMainActivity();
        }
    };
    private volatile int limiteViaKmh = -1;
    private volatile float distanciaRadarM = -1.0f;
    private boolean consultaAvisosEnCurso = false;
    private long ultimaConsultaAvisosMs = 0;
    private float distanciaM = 0.0f;
    private float distanciaGuardadaM = 0.0f;
    private float maxKmh = 0.0f;
    private long tiempoMovimientoMs = 0;
    private final List<Float> muestras = new ArrayList();
    private long ultimaMuestraMs = 0;
    private int estado0100 = 0;
    private long inicio0100 = 0;
    private long ultimo0100Ms = -1;
    private long ultimoAvisoMs = 0;
    /* P1 (A7): consumo eléctrico del viaje y de los últimos 5 km. */
    private float socInicioViaje = Float.NaN;
    private final List<float[]> historialSoc = new ArrayList();
    private long ultimaMuestraSocMs = 0;
    /* P1 (A4): estado de compacidad y de neumáticos reales. */
    private boolean compacto3742 = false;
    /* v195: control del «congelado» de datos. */
    private volatile long ultimoPintadoMs = 0L;
    private TextView latidoDatos;
    private int accesosPintados;
    private boolean accesosSinPermiso;
    /* v196: último apunte leído del log de energía (null = hay dato vivo). */
    private MemoriaEnergia.Recuerdo recuerdoEnergia;
    private long ultimoApunteMs = 0L;
    private boolean obdReconectado = false;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() { // from class: com.nebulosa.carlauncher.MainActivity.2
        @Override // java.lang.Runnable
        public void run() {
            MainActivity.this.actualizarFechaYBateria();
            if (MainActivity.this.fondo != null) {
                MainActivity.this.fondo.actualizarCarreteraPorHora();
            }
            MainActivity.this.aplicarBrilloAutomatico();
            /* v195: si los datos se han quedado mudos, se despierta solo. */
            MainActivity.this.vigilarDatos();
            MainActivity.this.handler.postDelayed(this, 15000L);
        }
    };
    private final Runnable tickMusica = new Runnable() { // from class: com.nebulosa.carlauncher.MainActivity.3
        @Override // java.lang.Runnable
        public void run() {
            MainActivity.this.actualizarMusica();
            MainActivity.this.handler.postDelayed(this, 1000L);
        }
    };
    private final ObdManager.Oyente oyenteObd = new C0000AnonymousClass3();
    private final LocationListener listenerUbicacion = new LocationListener() { // from class: com.nebulosa.carlauncher.MainActivity.4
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
            MainActivity.this.procesarUbicacion(location);
        }
    };

    class Demo3712 implements View.OnLongClickListener, DialogInterface.OnClickListener {
        Demo3712() {
        }

        @Override // android.content.DialogInterface.OnClickListener
        public void onClick(DialogInterface dialogInterface, int i) {
            MainActivity.this.activarDemoConduccion3712();
        }

        @Override // android.view.View.OnLongClickListener
        public boolean onLongClick(View view) {
            MainActivity.this.activarDemoConduccion3712();
            return true;
        }
    }

    private boolean actualizarPantallaConduccion379() {
        CarreteraAnimadaView carreteraAnimadaView;
        PantallaConduccionView pantallaConduccionView = this.pantallaConduccion379;
        if (pantallaConduccionView == null) {
            return false;
        }
        if (pantallaConduccionView.consumeSalida()) {
            salirConduccion3718();
            return true;
        }
        /* P1 (A4): el botón Neumáticos de la escena solo con datos reales. */
        pantallaConduccionView.neumaticosDisponibles = hayNeumaticosReales();
        if (this.demoConduccion379) {
            mostrarEscenaCarretera(false);
            float f = this.demoDistancia379 + 11.0f;
            this.demoDistancia379 = f;
            int i = this.limiteViaKmh;
            if (i <= 0) {
                i = 80;
            }
            pantallaConduccionView.setDatos(80.0f, f, i);
            View view = this.overlayNoche;
            if (view != null) {
                view.bringToFront();
            }
            pantallaConduccionView.bringToFront();
            pantallaConduccionView.setVisibility(0);
            return true;
        }
        if (ArranqueSeguro3719.escena3DActiva(this)) {
            if (Tema.esDracula(Tema.fondo(this))) {
                pantallaConduccionView.setVisibility(8);
                if (this.pagina != 0 || (carreteraAnimadaView = this.carreteraAnimada) == null) {
                    return false;
                }
                carreteraAnimadaView.setAlpha(1.0f);
                carreteraAnimadaView.setVisibility(0);
                return false;
            }
            mostrarEscenaCarretera(false);
            pantallaConduccionView.setDatos(this.velocidadActualKmh, this.distanciaM, this.limiteViaKmh);
            if (!this.conduccionBloqueada379 && this.velocidadActualKmh >= 0.7f) {
                pantallaConduccionView.setVisibility(0);
                View view2 = this.overlayNoche;
                if (view2 != null) {
                    view2.bringToFront();
                }
                pantallaConduccionView.bringToFront();
                return true;
            }
        }
        pantallaConduccionView.setVisibility(8);
        return true;
    }

    private void crearPantallaConduccion379() {
        if (this.pantallaConduccion379 == null) {
            View viewFindViewById = findViewById(R.id.raiz);
            if (viewFindViewById instanceof FrameLayout) {
                FrameLayout frameLayout = (FrameLayout) viewFindViewById;
                PantallaConduccionView pantallaConduccionView = new PantallaConduccionView(this);
                this.pantallaConduccion379 = pantallaConduccionView;
                pantallaConduccionView.setAcciones(new AccionesConduccion3718(this));
                pantallaConduccionView.setVisibility(8);
                FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-1, -1);
                int childCount = frameLayout.getChildCount() - 1;
                if (childCount >= 0) {
                    childCount = 0;
                }
                frameLayout.addView(pantallaConduccionView, childCount, layoutParams);
            }
        }
    }

    public void abrirAjustesConduccion3718() {
        startActivity(new Intent(this, (Class<?>) AjustesActivity.class));
    }

    public void abrirAppsConduccion3718() {
        startActivity(new Intent(this, (Class<?>) AppsActivity.class));
    }

    public void abrirMapasConduccion3718() {
        abrirMapas();
    }

    public void abrirMusicaConduccion3732() {
        abrirMusica();
    }

    public void abrirObdConduccion3718() {
        startActivity(new Intent(this, (Class<?>) ObdActivity.class));
    }

    public void activarDemoConduccion3712() {
        crearPantallaConduccion379();
        if (this.pantallaConduccion379 != null) {
            this.demoConduccion379 = true;
            this.conduccionBloqueada379 = false;
            this.conduccionParadaDesde379 = 0L;
            this.demoDistancia379 = this.distanciaM;
            mostrarEscenaCarretera(false);
            PantallaConduccionView pantallaConduccionView = this.pantallaConduccion379;
            float f = this.demoDistancia379;
            int i = this.limiteViaKmh;
            if (i <= 0) {
                i = 80;
            }
            pantallaConduccionView.setDatos(80.0f, f, i);
            pantallaConduccionView.bringToFront();
            pantallaConduccionView.setVisibility(0);
            View view = this.overlayNoche;
            if (view != null) {
                view.bringToFront();
            }
            pantallaConduccionView.bringToFront();
            Toast toastMakeText = Toast.makeText(this, "Demo conducción: pulsa SALIR para volver al inicio", 0);
            toastMakeText.setGravity(49, 0, 24);
            toastMakeText.show();
        }
    }

    public void aplicar3DConduccion3718() {
        if (ArranqueSeguro3719.escena3DActiva(this)) {
            this.conduccionBloqueada379 = false;
            this.conduccionParadaDesde379 = 0L;
        }
        actualizarPantallaConduccion379();
        actualizarInterfaz();
        ArranqueSeguro3719.actualizarSplit(this, this.pagina);
    }

    public void mediaConduccion3718(int i) {
        enviarMedia(i);
    }

    public boolean ocultarCocheFondosNormales3717() {
        if (!ArranqueSeguro3719.debeOcultarCoche(this)) {
            return false;
        }
        CarreteraAnimadaView carreteraAnimadaView = this.carreteraAnimada;
        if (carreteraAnimadaView != null) {
            carreteraAnimadaView.animate().cancel();
            CarreteraAnimadaView carreteraAnimadaView2 = this.carreteraAnimada;
            carreteraAnimadaView2.setAlpha(0.0f);
            carreteraAnimadaView2.setVisibility(8);
        }
        View view = this.panelVelocidadDigital;
        if (view != null) {
            view.animate().cancel();
            view.setAlpha(0.0f);
            view.setVisibility(8);
        }
        FondoNebulosaView fondoNebulosaView = this.fondo;
        if (fondoNebulosaView != null) {
            fondoNebulosaView.setModoCarretera(false);
        }
        this.escenaCarreteraActiva = false;
        return true;
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        if (this.barraTicker != null) {
            this.barraTicker.cerrar();
            this.barraTicker = null;
        }
        NavegacionEscena3741 navegacionEscena3741 = this.navegacionEscena3741;
        if (navegacionEscena3741 != null) {
            navegacionEscena3741.cerrar();
        }
        super.onDestroy();
    }

    @Override // android.app.Activity
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        /* v125: el botón «Inicio» pide volver sin dejar ruta ni voz en marcha. */
        if (intent != null && intent.getBooleanExtra(InicioGlobal.EXTRA, false)) {
            intent.removeExtra(InicioGlobal.EXTRA);
            try {
                if (this.navegacionEscena3741 != null) {
                    this.navegacionEscena3741.cancelarDestino();
                }
            } catch (Throwable ignorado) {
                // sin escena no hay nada que parar
            }
            try {
                cambiarPagina(0);
            } catch (Throwable ignorado) {
                // nada
            }
        }
    }

    public void salirConduccion3718() {
        this.demoConduccion379 = false;
        this.conduccionBloqueada379 = true;
        this.conduccionParadaDesde379 = 0L;
        Intent intent = getIntent();
        if (intent != null) {
            intent.removeExtra("demo_conduccion_3713");
        }
        PantallaConduccionView pantallaConduccionView = this.pantallaConduccion379;
        if (pantallaConduccionView != null) {
            pantallaConduccionView.consumeSalida();
            pantallaConduccionView.setVisibility(8);
            pantallaConduccionView.setDatos(0.0f, 0.0f, 0);
        }
        configurarEscenaAnimada();
        cambiarPagina(0);
        actualizarInterfaz();
    }

    public void ubicacionConduccion3718(Location location) {
        NavegacionEscena3741 navegacionEscena3741 = this.navegacionEscena3741;
        if (navegacionEscena3741 != null) {
            navegacionEscena3741.senalGps(this.satelitesUsados, location);
            navegacionEscena3741.ubicacion(location);
        } else {
            PantallaConduccionView pantallaConduccionView = this.pantallaConduccion379;
            if (pantallaConduccionView != null) {
                pantallaConduccionView.setUbicacion(location);
            }
        }
    }

    public Location ultimaUbicacionConduccion3718() {
        return this.ultimaUbicacion;
    }

    static float access$816(MainActivity mainActivity, float f) {
        float f2 = mainActivity.distanciaM + f;
        mainActivity.distanciaM = f2;
        return f2;
    }

    static long access$914(MainActivity mainActivity, long j) {
        long j2 = mainActivity.tiempoMovimientoMs + j;
        mainActivity.tiempoMovimientoMs = j2;
        return j2;
    }

    void m47lambda$new$0$comnebulosacarlauncherMainActivity() {
        this.ocultarEscenaProgramado = false;
        if (this.pagina != 0) {
            mostrarEscenaCarretera(false);
        } else {
            this.inicioParadaMs = 0L;
            mostrarEscenaCarretera(true);
        }
    }

    public void procesarUbicacion(Location location) {
        Location location2;
        if (location == null) {
            return;
        }
        long jElapsedRealtime = SystemClock.elapsedRealtime();
        if ("gps".equals(location.getProvider())) {
            this.ultimoFixGpsMs = jElapsedRealtime;
        } else {
            long j = this.ultimoFixGpsMs;
            if (j > 0 && jElapsedRealtime - j < 4000 && (location2 = this.ultimaUbicacion) != null && "gps".equals(location2.getProvider())) {
                return;
            }
        }
        float speed = location.hasSpeed() ? location.getSpeed() : -1.0f;
        Location location3 = this.ultimaUbicacion;
        if (location3 != null) {
            long time = location.getTime() - location3.getTime();
            if (location.getTime() > 0 && location3.getTime() > 0 && time < -250) {
                return;
            }
            float fDistanceTo = location.distanceTo(location3);
            if ((!location.hasAccuracy() || location.getAccuracy() < 60.0f) && fDistanceTo >= 0.0f && time > 0 && time < 10000) {
                this.distanciaM += fDistanceTo;
                if (speed < 0.0f && time >= 300) {
                    speed = fDistanceTo >= (location.hasAccuracy() ? Math.max(2.0f, location.getAccuracy() * 0.4f) : 2.0f) ? fDistanceTo / (time / 1000.0f) : 0.0f;
                }
                if (speed > 0.8f) {
                    this.tiempoMovimientoMs += time;
                }
            }
        }
        if (speed >= 0.0f) {
            float f = speed * 3.6f;
            this.velocidadGpsCrudaKmh = f;
            boolean z = !location.hasAccuracy() || location.getAccuracy() <= 60.0f;
            if (f < 1.2f && z) {
                this.velocidadFiltradaKmh = 0.0f;
            } else {
                float f2 = this.velocidadFiltradaKmh;
                if (f2 <= 0.1f) {
                    this.velocidadFiltradaKmh = f;
                } else if (f >= f2) {
                    this.velocidadFiltradaKmh = (f2 * 0.25f) + (f * 0.75f);
                } else {
                    this.velocidadFiltradaKmh = (f2 * 0.45f) + (f * 0.55f);
                }
            }
            this.velocidadGpsKmh = this.velocidadFiltradaKmh;
        }
        this.ultimaUbicacion = location;
        actualizarInterfaz();
        actualizarAvisosDesdeUbicacion(location);
        ubicacionConduccion3718(location);
    }

    class C0000AnonymousClass3 implements ObdManager.Oyente {
        C0000AnonymousClass3() {
        }

        @Override // com.nebulosa.carlauncher.ObdManager.Oyente
        public void alActualizar(ObdManager obdManager) {
            MainActivity.this.runOnUiThread(new Runnable() { // from class: com.nebulosa.carlauncher.MainActivity.C0000AnonymousClass3.1
                @Override // java.lang.Runnable
                public final void run() {
                    C0000AnonymousClass3.this.m65lambda$alActualizar$0$comnebulosacarlauncherMainActivity$3();
                }
            });
        }

        void m65lambda$alActualizar$0$comnebulosacarlauncherMainActivity$3() {
            MainActivity.this.actualizarInterfaz();
        }

        @Override // com.nebulosa.carlauncher.ObdManager.Oyente
        public void alCambiarEstado(String str) {
            MainActivity.this.runOnUiThread(new Runnable() { // from class: com.nebulosa.carlauncher.MainActivity.C0000AnonymousClass3.2
                @Override // java.lang.Runnable
                public final void run() {
                    C0000AnonymousClass3.this.m66lambda$alCambiarEstado$1$comnebulosacarlauncherMainActivity$3();
                }
            });
        }

        void m66lambda$alCambiarEstado$1$comnebulosacarlauncherMainActivity$3() {
            MainActivity.this.pintarEstadoObd();
        }
    }

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        setContentView(R.layout.activity_main);
        engancharTicker();
        this.fondo = (FondoNebulosaView) findViewById(R.id.fondo);
        ObdManager.get().iniciarContexto(this);
        /* v194: el velocímetro redondo de la izquierda se ha quitado del
           layout (el coche ya lleva el suyo), así que no hay vista que buscar. */
        this.gaugeVel = null;
        this.widgetsGrid = (GridLayout) findViewById(R.id.widgets_grid);
        this.obdEstado = (TextView) findViewById(R.id.obd_estado);
        this.bateriaTxt = (TextView) findViewById(R.id.bateria_txt);
        this.fuenteVel = (TextView) findViewById(R.id.fuente_vel);
        this.qDist = (TextView) findViewById(R.id.q_dist);
        this.qMax = (TextView) findViewById(R.id.q_max);
        this.qMedia = (TextView) findViewById(R.id.q_media);
        this.valAutonomia = (TextView) findViewById(R.id.val_autonomia);
        this.valVoltaje = (TextView) findViewById(R.id.val_voltaje);
        this.valCombustible = (TextView) findViewById(R.id.val_combustible);
        this.lblEnergia = (TextView) findViewById(R.id.lbl_energia);
        this.latidoDatos = (TextView) findViewById(R.id.latido_datos);
        this.favHint = null; // v86: barra superior sin pista
        montarPanelFavoritos();
        this.overlayNoche = findViewById(R.id.overlay_noche);
        this.scrollWidgets = (ScrollView) findViewById(R.id.scroll_widgets);
        this.panelViaje = findViewById(R.id.panel_viaje);
        this.grafica = (GraficaView) findViewById(R.id.grafica);
        this.carreteraAnimada = (CarreteraAnimadaView) findViewById(R.id.carretera_animada);
        /* v184: fuera el mapa de la pantalla de inicio; en su hueco, energía. */
        this.widgetEnergiaCaja = (WidgetEnergia) findViewById(R.id.widget_energia);
        if (this.widgetEnergiaCaja != null) {
            this.widgetEnergiaCaja.setColores(Tema.colorAcento(this), 0xFFEAF2FA, 0xFF9FB0C4);
            this.widgetEnergiaCaja.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialogoEnergia();
                }
            });
            this.widgetEnergiaCaja.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    startActivity(new Intent(MainActivity.this, (Class<?>) RepostajesActivity.class));
                    return true;
                }
            });
        }
        this.cuadroCluster = (CuadroClusterView) findViewById(R.id.cuadro_cluster);
        if (this.cuadroCluster != null) {
            this.cuadroCluster.setOyente(new CuadroClusterView.Oyente() {
                @Override
                public void alTocar() {
                    /* Sin destino, el cuadro abre Mapas; con destino, la navegación. */
                    if (navegacionEscena3741 != null && navegacionEscena3741.gps() != null
                            && navegacionEscena3741.gps().tieneDestino()) {
                        abrirNavegacionDesdeCluster();
                    } else {
                        abrirMapas();
                    }
                }

                @Override
                public void alCerrarGps() {
                    gpsMinimizadoDescartado = true;
                    publicarFichaGps();
                }
            });
        }
        engancharAccesosDirectos();
        engancharDespertar();
        engancharRotuloAccesos();
        this.panelVelocidadDigital = findViewById(R.id.panel_velocidad_digital);
        this.velocidadDigitalTxt = (TextView) findViewById(R.id.velocidad_digital);
        this.velocidadUnidadTxt = (TextView) findViewById(R.id.velocidad_unidad);
        View viewPanelVelocidadDigital = this.panelVelocidadDigital;
        if (viewPanelVelocidadDigital != null) {
            viewPanelVelocidadDigital.setVisibility(8);
        }
        crearPantallaConduccion379();
        NavegacionEscena3741 navegacionEscena3741 = new NavegacionEscena3741(this);
        this.navegacionEscena3741 = navegacionEscena3741;
        PantallaConduccionView pantallaConduccionView = this.pantallaConduccion379;
        if (pantallaConduccionView != null) {
            pantallaConduccionView.setNavegacion(navegacionEscena3741);
        }
        configurarEscenaAnimada();
        this.viajeStats = (TextView) findViewById(R.id.viaje_stats);
        this.viajeMin = (TextView) findViewById(R.id.viaje_min);
        this.viajeMax = (TextView) findViewById(R.id.viaje_max);
        this.pagTxt = (TextView) findViewById(R.id.pag_txt);
        this.marchas[0] = (TextView) findViewById(R.id.m_p);
        this.marchas[1] = (TextView) findViewById(R.id.m_r);
        this.marchas[2] = (TextView) findViewById(R.id.m_n);
        this.marchas[3] = (TextView) findViewById(R.id.m_d);
        /* P1 (A5): no hay datos reales de marcha; se oculta el indicador P/R/N/D
           simulado (antes se encendía D por velocidad). No se inventan marchas. */
        ((View) this.marchas[0].getParent()).setVisibility(8);
        this.ruedas[0] = (TextView) findViewById(R.id.rueda_di);
        this.ruedas[1] = (TextView) findViewById(R.id.rueda_dd);
        this.ruedas[2] = (TextView) findViewById(R.id.rueda_ti);
        this.ruedas[3] = (TextView) findViewById(R.id.rueda_td);
        this.musArte = (ImageView) findViewById(R.id.mus_arte);
        this.musTitulo = (TextView) findViewById(R.id.mus_titulo);
        this.musArtista = (TextView) findViewById(R.id.mus_artista);
        this.musTIzq = (TextView) findViewById(R.id.mus_t_izq);
        this.musTDer = (TextView) findViewById(R.id.mus_t_der);
        this.musProgreso = (ProgressBar) findViewById(R.id.mus_progreso);
        this.mPlay = (ImageButton) findViewById(R.id.m_play);
        this.mPause = (ImageButton) findViewById(R.id.m_pause);
        this.mPrev = (ImageButton) findViewById(R.id.m_prev);
        this.mNext = (ImageButton) findViewById(R.id.m_next);
        this.mPrev.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m48lambda$onCreate$1$comnebulosacarlauncherMainActivity(view);
            }
        });
        this.mPlay.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m57lambda$onCreate$2$comnebulosacarlauncherMainActivity(view);
            }
        });
        this.mPause.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.7
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m58lambda$onCreate$3$comnebulosacarlauncherMainActivity(view);
            }
        });
        this.mNext.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.8
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m59lambda$onCreate$4$comnebulosacarlauncherMainActivity(view);
            }
        });
        pintarIconoMedia(this.mPrev, android.R.drawable.ic_media_previous);
        pintarIconoMedia(this.mPlay, android.R.drawable.ic_media_play);
        pintarIconoMedia(this.mPause, android.R.drawable.ic_media_pause);
        pintarIconoMedia(this.mNext, android.R.drawable.ic_media_next);
        findViewById(R.id.tarjeta_musica).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.9
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m60lambda$onCreate$5$comnebulosacarlauncherMainActivity(view);
            }
        });
        this.overlayNoche.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.10
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m61lambda$onCreate$6$comnebulosacarlauncherMainActivity(view);
            }
        });
        this.obdEstado.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.11
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m62lambda$onCreate$7$comnebulosacarlauncherMainActivity(view);
            }
        });
        findViewById(R.id.chip_vehiculo).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.12
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m63lambda$onCreate$8$comnebulosacarlauncherMainActivity(view);
            }
        });
        /* v110: el chip «Ajustes» se quitó de la fila (el usuario quiere el del
           dock); el acceso queda solo en el dock de abajo. */
        findViewById(R.id.pag_antes).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.14
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m49lambda$onCreate$10$comnebulosacarlauncherMainActivity(view);
            }
        });
        findViewById(R.id.pag_despues).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.15
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m50lambda$onCreate$11$comnebulosacarlauncherMainActivity(view);
            }
        });
        findViewById(R.id.btn_guardar_viaje).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.16
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m51lambda$onCreate$12$comnebulosacarlauncherMainActivity(view);
            }
        });
        findViewById(R.id.btn_historial).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.17
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m52lambda$onCreate$13$comnebulosacarlauncherMainActivity(view);
            }
        });
        findViewById(R.id.btn_repostajes).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.18
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m53lambda$onCreate$14$comnebulosacarlauncherMainActivity(view);
            }
        });
        GaugeView gaugeView = this.gaugeVel;
        if (gaugeView != null) {
        gaugeView.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.19
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m54lambda$onCreate$15$comnebulosacarlauncherMainActivity(view);
            }
        });
        gaugeView.setOnLongClickListener(new Demo3712());
        }
        findViewById(R.id.titulo).setOnLongClickListener(new View.OnLongClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.20
            @Override // android.view.View.OnLongClickListener
            public final boolean onLongClick(View view) {
                return MainActivity.this.m55lambda$onCreate$16$comnebulosacarlauncherMainActivity(view);
            }
        });
        this.gestos = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() { // from class: com.nebulosa.carlauncher.MainActivity.21
            @Override // android.view.GestureDetector.SimpleOnGestureListener, android.view.GestureDetector.OnGestureListener
            public boolean onFling(MotionEvent motionEvent, MotionEvent motionEvent2, float f, float f2) {
                if (motionEvent != null && motionEvent2 != null) {
                    float x = motionEvent2.getX() - motionEvent.getX();
                    if (Math.abs(x) > 130.0f && Math.abs(f) > 550.0f) {
                        MainActivity mainActivity = MainActivity.this;
                        mainActivity.cambiarPagina(x < 0.0f ? mainActivity.pagina + 1 : mainActivity.pagina - 1);
                        return true;
                    }
                }
                return false;
            }
        });
        final View viewFindViewById = findViewById(R.id.scroll_izq);
        viewFindViewById.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() { // from class: com.nebulosa.carlauncher.MainActivity.22
            @Override // android.view.ViewTreeObserver.OnGlobalLayoutListener
            public final void onGlobalLayout() {
                MainActivity.this.m56lambda$onCreate$17$comnebulosacarlauncherMainActivity(viewFindViewById);
            }
        });
        this.locationManager = (LocationManager) getSystemService("location");
        if (!tienePermisoUbicacion()) {
            requestPermissions(new String[]{"android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION"}, REQ_UBICACION);
        }
        SharedPreferences sharedPreferencesPrefs = Tema.prefs(this);
        ObdManager obdManager = ObdManager.get();
        if (obdManager.conectado) {
            return;
        }
        if (sharedPreferencesPrefs.getBoolean(Tema.K_DEMO, false)) {
            obdManager.iniciarDemo();
        } else {
            intentarConexionAutomatica();
        }
        ArranqueSeguro3719.preparar(this);
    }

    void m48lambda$onCreate$1$comnebulosacarlauncherMainActivity(View view) {
        enviarMedia(88);
    }

    void m57lambda$onCreate$2$comnebulosacarlauncherMainActivity(View view) {
        enviarMedia(126);
    }

    void m58lambda$onCreate$3$comnebulosacarlauncherMainActivity(View view) {
        enviarMedia(127);
    }

    void m59lambda$onCreate$4$comnebulosacarlauncherMainActivity(View view) {
        enviarMedia(87);
    }

    void m60lambda$onCreate$5$comnebulosacarlauncherMainActivity(View view) {
        alTocarMusica();
    }

    void m61lambda$onCreate$6$comnebulosacarlauncherMainActivity(View view) {
        salirModoNoche();
    }

    void m62lambda$onCreate$7$comnebulosacarlauncherMainActivity(View view) {
        startActivity(new Intent(this, (Class<?>) ObdActivity.class));
    }

    void m63lambda$onCreate$8$comnebulosacarlauncherMainActivity(View view) {
        startActivity(new Intent(this, (Class<?>) ObdActivity.class));
    }

    void m64lambda$onCreate$9$comnebulosacarlauncherMainActivity(View view) {
        startActivity(new Intent(this, (Class<?>) AjustesActivity.class));
    }

    void m49lambda$onCreate$10$comnebulosacarlauncherMainActivity(View view) {
        cambiarPagina(this.pagina - 1);
    }

    void m50lambda$onCreate$11$comnebulosacarlauncherMainActivity(View view) {
        cambiarPagina(this.pagina + 1);
    }

    void m51lambda$onCreate$12$comnebulosacarlauncherMainActivity(View view) {
        guardarViaje();
    }

    void m52lambda$onCreate$13$comnebulosacarlauncherMainActivity(View view) {
        startActivity(new Intent(this, (Class<?>) ViajesActivity.class));
    }

    void m53lambda$onCreate$14$comnebulosacarlauncherMainActivity(View view) {
        startActivity(new Intent(this, (Class<?>) RepostajesActivity.class));
    }

    void m54lambda$onCreate$15$comnebulosacarlauncherMainActivity(View view) {
        boolean z = !Tema.prefs(this).getBoolean(Tema.K_MPH, false);
        Tema.prefs(this).edit().putBoolean(Tema.K_MPH, z).apply();
        configurarGaugePrincipal();
        actualizarInterfaz();
        Toast.makeText(this, z ? "Unidades: mph" : "Unidades: km/h", 0).show();
    }

    boolean m55lambda$onCreate$16$comnebulosacarlauncherMainActivity(View view) {
        new AlertDialog.Builder(this).setTitle("Nebulosa 3.7.40").setMessage("• Desliza o usa ‹ › para cambiar de página: Escaparate, Widgets, Viaje.\n• Toca el velocímetro para km/h ↔ mph; manténlo pulsado para ver la demo de conducción (80 km/h simulados, toca la demo para salir).\n• «Ahora suena» lee tu reproductor si activas el acceso a notificaciones.\n• La música tiene ◀◀, ▶, ❚❚ y ▶▶; Nebulosa también responde a las teclas multimedia que el volante entregue a Android.\n• A la derecha tienes «Favoritas»: toca + y mantén pulsada una app en «Apps».\n• Tu fondo elegido se mantiene visible. Drácula conserva su carroza integrada en la carretera hacia el castillo. Los demás fondos no añaden ningún coche pequeño: solo la pantalla de conducción muestra la animación moderna de coche y edificios. Los coches que ya formen parte del dibujo de un fondo no se pueden quitar sin cambiar esa imagen.\n• Nebulosa empareja tu posición con el segmento de vía probable (distancia, rumbo, clase y continuidad) antes de mostrar el límite o un radar sobre el vehículo; si la vía es ambigua no muestra un límite Dudoso. OSM puede estar incompleto: manda siempre la señalización real.\n• El botón de ruta abre ABRP si está instalado; manténlo pulsado para abrir siempre el planificador interno de Nebulosa. En el planificador, la ruta se dibuja en cuanto llega y arriba del mapa verás en qué fase va la búsqueda de cargadores; desliza la columna del mapa para recorrer resumen, botones e itinerario completo. Si una fase falla, la ruta no desaparece. En Ajustes, Meld ya sale directamente como reproductor elegible.\n• Conecta tu ELM327 en OBD para leer la batería y los datos del coche. Nebulosa está ajustada a coche 100 % eléctrico.\n• Cuando hay una ruta activa, el siguiente giro aparece también arriba a la derecha de esta pantalla, sobre cualquier fondo. Toca esa pastilla para repetir el aviso de voz.\n\nUsa la pantalla solo con el coche detenido.").setPositiveButton("Vale", (DialogInterface.OnClickListener) null).setNeutralButton("Demo conducción", new Demo3712()).show();
        return true;
    }

    void m56lambda$onCreate$17$comnebulosacarlauncherMainActivity(View view) {
        int iDp;
        int iMax;
        int iMin;
        int height = view.getHeight();
        if (height <= 0) {
            return;
        }
        boolean z = height < dp(540);
        this.compacto3742 = z;
        View viewFindViewById = findViewById(R.id.fila_ruedas);
        View viewFindViewById2 = findViewById(R.id.fila_quick);
        int i = z ? 8 : 0;
        /* P1 (A4): además de la altura, neumáticos solo con datos reales. */
        int iRuedas = (z || !hayNeumaticosReales()) ? 8 : 0;
        if (viewFindViewById.getVisibility() != iRuedas) {
            viewFindViewById.setVisibility(iRuedas);
        }
        if (viewFindViewById2.getVisibility() != i) {
            viewFindViewById2.setVisibility(i);
        }
        View viewFindViewById3 = findViewById(R.id.tarjeta_estado);
        View viewFindViewById4 = findViewById(R.id.tarjeta_musica);
        if (this.gaugeVel == null) {
            iDp = dp(z ? 322 : 392);
        } else if (viewFindViewById3.getHeight() > 0 && viewFindViewById4.getHeight() > 0 && this.gaugeVel.getHeight() > 0) {
            iDp = (viewFindViewById3.getHeight() - this.gaugeVel.getHeight()) + viewFindViewById4.getHeight() + dp(12);
        } else {
            iDp = dp(z ? 322 : 392);
        }
        /* v105: tope más bajo para que velocidad y música quepan juntas sin scroll. */
        int iMax2 = Math.max(dp(126), Math.min(dp(190), height - iDp));
        /* v132/v137: el velocímetro es cuadrado y la tarjeta se ajusta a él;
           con alas ocupa todo el ancho. v194: si ya no hay velocímetro (se ha
           quitado de la pantalla), este bloque no hace nada. */
        if (this.gaugeVel != null) {
            ViewGroup.LayoutParams layoutParams = this.gaugeVel.getLayoutParams();
            int ancho = this.gaugeVel.estilo() == GaugeView.ESTILO_ALAS
                    ? ViewGroup.LayoutParams.MATCH_PARENT : iMax2;
            if (Math.abs(layoutParams.height - iMax2) > dp(4) || layoutParams.width != ancho) {
                layoutParams.height = iMax2;
                layoutParams.width = ancho;
                this.gaugeVel.setLayoutParams(layoutParams);
            }
        }
        CarreteraAnimadaView carreteraAnimadaView = this.carreteraAnimada;
        if (carreteraAnimadaView == null || !(carreteraAnimadaView.getParent() instanceof View)) {
            return;
        }
        View view2 = (View) this.carreteraAnimada.getParent();
        int width = view2.getWidth();
        int height2 = view2.getHeight();
        if (width <= 0 || height2 <= 0) {
            return;
        }
        int iFondo = Tema.fondo(this);
        int iVehiculoAnimadoEfectivo = Tema.vehiculoAnimadoEfectivo(this);
        if (Tema.esDracula(iFondo)) {
            iMax = Math.min(width, Math.max(dp(730), Math.round(width * 0.85f)));
            iMin = Math.min(height2, Math.max(dp(554), Math.round(height2 * 0.85f)));
        } else if (iVehiculoAnimadoEfectivo == 1) {
            iMax = Math.max(dp(250), Math.min(dp(300), Math.round(width * 0.4f)));
            iMin = Math.min(height2, Math.max(dp(554), Math.min(dp(285), Math.round(height2 * 0.48f))));
        } else {
            iMax = Math.max(dp(200), Math.min(dp(340), Math.round(width * 0.36f)));
            iMin = Math.min(height2, Math.max(dp(160), Math.min(dp(280), Math.round(height2 * 0.41f))));
        }
        ViewGroup.LayoutParams layoutParams2 = this.carreteraAnimada.getLayoutParams();
        if (Math.abs(layoutParams2.width - iMax) > dp(4) || Math.abs(layoutParams2.height - iMin) > dp(4)) {
            layoutParams2.width = iMax;
            layoutParams2.height = iMin;
            this.carreteraAnimada.setLayoutParams(layoutParams2);
        }
    }

    @Override // android.app.Activity, android.view.Window.Callback
    public boolean dispatchKeyEvent(KeyEvent keyEvent) {
        if (ControlMusica.alPulsarTecla(this, keyEvent)) {
            this.handler.postDelayed(new MainActivity$$ExternalSyntheticLambda0(this), 350L);
            return true;
        }
        return super.dispatchKeyEvent(keyEvent);
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        super.onActivityResult(i, i2, intent);
        if (i == REQ_OVERLAY_NAV) {
            if (Build.VERSION.SDK_INT >= 23 && Settings.canDrawOverlays(this)) {
                abrirGpsConPanel();
            } else {
                Toast.makeText(this, "Sin ese permiso no puedo poner el panel encima del GPS", 1).show();
            }
            return;
        }
        /* P2 (B2): reenviar el resultado del dictado por voz a la escena de navegación. */
        if (i == NavegacionEscena3741.REQ_VOZ_DESTINO) {
            NavegacionEscena3741 navegacionEscena3741 = this.navegacionEscena3741;
            if (navegacionEscena3741 != null) {
                navegacionEscena3741.alResultadoVoz(i2, intent);
            }
            return;
        }
        if (i != 7415 || i2 != -1 || intent == null || Build.VERSION.SDK_INT < 26 || AccesosSplit.confirmarResultadoConfiguracion(this, intent, new Runnable() { // from class: com.nebulosa.carlauncher.MainActivity.23
            @Override // java.lang.Runnable
            public void run() {
                MainActivity.this.crearWidgets();
                MainActivity.this.montarPanelFavoritos();
            }
        })) {
            return;
        }
        crearWidgets();
        montarPanelFavoritos();
    }

    @Override // android.app.Activity, android.view.Window.Callback
    public boolean dispatchTouchEvent(MotionEvent motionEvent) {
        try {
            this.gestos.onTouchEvent(motionEvent);
        } catch (Exception unused) {
        }
        return super.dispatchTouchEvent(motionEvent);
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        publicarFichaGps();
        aplicarPantallaEncendida();
        aplicarTema();
        configurarGaugePrincipal();
        crearDock();
        registrarCambiosSplit();
        crearWidgets();
        cargarFavoritos();
        /* v201: la rejilla de accesos se rehace al volver a la app (sin esto se
           quedaba vacía tras cambiar una app desde Ajustes). */
        montarAccesosRapidos();
        pintarEstadoObd();
        actualizarFechaYBateria();
        aplicarBrilloAutomatico();
        cambiarPagina(this.pagina);
        this.handler.removeCallbacks(this.tick);
        this.handler.postDelayed(this.tick, 15000L);
        this.handler.removeCallbacks(this.tickMusica);
        this.handler.post(this.tickMusica);
        ObdManager.get().registrar(this.oyenteObd);
        iniciarUbicacion();
        actualizarInterfaz();
        actualizarMusica();
        Intent intent = getIntent();
        if (intent != null && intent.getBooleanExtra("demo_conduccion_3713", false)) {
            intent.removeExtra("demo_conduccion_3713");
            activarDemoConduccion3712();
        }
        ArranqueSeguro3719.refrescarSplit(this);
    }

    @Override // android.app.Activity
    protected void onPause() {
        LocationManager locationManager;
        super.onPause();
        if (this.demoConduccion379) {
            salirConduccion3718();
        }
        this.handler.removeCallbacks(this.tick);
        this.handler.removeCallbacks(this.tickMusica);
        this.handler.removeCallbacks(this.ocultarEscenaCarretera);
        this.ocultarEscenaProgramado = false;
        this.inicioParadaMs = 0L;
        ObdManager.get().desregistrar(this.oyenteObd);
        desregistrarCambiosSplit();
        if (this.escuchando && (locationManager = this.locationManager) != null) {
            locationManager.removeUpdates(this.listenerUbicacion);
            this.escuchando = false;
        }
        desregistrarGnss();
        guardarDistanciaTotal();
    }

    @Override // android.app.Activity
    public void onBackPressed() {
        PantallaConduccionView pantallaConduccionView;
        if (this.demoConduccion379 || ((pantallaConduccionView = this.pantallaConduccion379) != null && pantallaConduccionView.getVisibility() == 0)) {
            salirConduccion3718();
        } else if (this.overlayNoche.getVisibility() == 0) {
            salirModoNoche();
        } else if (this.pagina != 0) {
            cambiarPagina(0);
        }
    }

    private void guardarDistanciaTotal() {
        float f = Tema.prefs(this).getFloat(Tema.K_DIST_TOTAL, 0.0f);
        float f2 = this.distanciaM;
        float f3 = f + (f2 - this.distanciaGuardadaM);
        this.distanciaGuardadaM = f2;
        Tema.prefs(this).edit().putFloat(Tema.K_DIST_TOTAL, f3).apply();
        apuntarMemoriaEnergia(f3);
    }

    /* v196: cada vez que se cierra un tramo (o se apaga la app) se apunta en el
       log de texto lo que quedaba de autonomía y batería. */
    private void apuntarMemoriaEnergia(float kmTotales) {
        try {
            EstadoBateriaEv bat = EstadoBateriaEv.obtener(this, kmTotales);
            float km = EstadoBateriaEv.autonomiaKm(this, bat.pct);
            if (Float.isNaN(km) && Float.isNaN(bat.pct)) {
                return;
            }
            MemoriaEnergia.apuntar(this, km, bat.pct, bat.estimada, kmTotales);
            this.recuerdoEnergia = null;
        } catch (Throwable ignorado) {
            // si falla el apunte, la app sigue
        }
    }

    /**
     * v189: la escena del coche (CuadroClusterView) solo se pinta con el fondo
     * propio de la app. Con Drácula o cualquier fondo antiguo se oculta entera:
     * así el fondo se ve limpio y no se mezclan las dos escenas.
     */
    private void aplicarEscenaDelFondo() {
        boolean conEscena = Tema.fondoConEscenaCoche(Tema.fondo(this));
        View cuadro = this.cuadroCluster;
        if (cuadro != null) {
            cuadro.setVisibility(conEscena ? View.VISIBLE : View.INVISIBLE);
        }
        View tarjeta = findViewById(R.id.tarjeta_cuadro);
        if (tarjeta != null) {
            tarjeta.setBackgroundResource(conEscena ? R.drawable.card_tech : 0);
        }
    }

    private void aplicarTema() {
        aplicarEscenaDelFondo();
        this.fondo.setPreset(Tema.fondo(this));
        boolean zEsClaro = Tema.esClaro(this);
        this.claro = zEsClaro;
        this.cTexto = zEsClaro ? -1379848 : -658433;
        this.cSec = zEsClaro ? -4799791 : -4607015;
        int iColorAcento = Tema.colorAcento(this);
        if (this.gaugeVel != null) {
            this.gaugeVel.setColorAcento(iColorAcento);
            this.gaugeVel.setColoresTexto(this.cTexto, this.cSec);
        }
        /* v175: look tech — todas las tarjetas pasan al cristal ahumado con borde
           cian, también con fondos claros (la pantalla de inicio es oscura). */
        int i = R.drawable.card_tech;
        findViewById(R.id.tarjeta_estado).setBackgroundResource(i);
        findViewById(R.id.tarjeta_musica).setBackgroundResource(i);
        View tarjetaViaje = findViewById(R.id.panel_viaje);
        if (tarjetaViaje != null) {
            tarjetaViaje.setBackgroundResource(i);
        }
        View chipTicker = findViewById(R.id.chip_ticker);
        if (chipTicker != null) {
            chipTicker.setBackgroundResource(R.drawable.pastilla_tech);
        }
        View chipObd = findViewById(R.id.obd_estado);
        if (chipObd != null) {
            chipObd.setBackgroundResource(R.drawable.pastilla_tech);
        }
        /* Texto claro fijo: el fondo es oscuro aunque el fondo elegido sea claro. */
        this.cTexto = -658433;
        this.cSec = -4607015;
        View viewPanelVelocidadDigitalTema = this.panelVelocidadDigital;
        if (viewPanelVelocidadDigitalTema != null) {
            viewPanelVelocidadDigitalTema.setBackgroundResource(i);
        }
        TextView textViewVelocidadDigitalTema = this.velocidadDigitalTxt;
        if (textViewVelocidadDigitalTema != null) {
            textViewVelocidadDigitalTema.setTextColor(iColorAcento);
        }
        TextView textViewVelocidadUnidadTema = this.velocidadUnidadTxt;
        if (textViewVelocidadUnidadTema != null) {
            textViewVelocidadUnidadTema.setTextColor(this.cSec);
        }
        this.panelViaje.setBackgroundResource(i);
        View filaDatos = findViewById(R.id.fila_ruedas);
        if (filaDatos != null && filaDatos.getParent() instanceof View) {
            ((View) filaDatos.getParent()).setBackgroundResource(R.drawable.card_tech_tenue);
        }
        CarreteraAnimadaView carreteraAnimadaView = this.carreteraAnimada;
        if (carreteraAnimadaView != null) {
            carreteraAnimadaView.setColores(iColorAcento, this.claro);
        }
        configurarEscenaAnimada();
        if (this.widgetEnergia != null) {
            this.widgetEnergia.setColores(iColorAcento, this.cTexto, this.cSec);
        }
        if (this.widgetEnergiaCaja != null) {
            this.widgetEnergiaCaja.setColores(iColorAcento, 0xFFEAF2FA, 0xFF9FB0C4);
        }
        recolorear(findViewById(R.id.col_principal), iColorAcento);
        this.mPlay.setBackgroundTintList(ColorStateList.valueOf(iColorAcento));
        this.mPause.setBackgroundTintList(ColorStateList.valueOf(iColorAcento));
        this.mPrev.setBackgroundTintList(ColorStateList.valueOf(iColorAcento));
        this.mNext.setBackgroundTintList(ColorStateList.valueOf(iColorAcento));
        this.musArte.setBackgroundTintList(ColorStateList.valueOf(iColorAcento));
        pintarIconoMedia(this.mPlay, android.R.drawable.ic_media_play);
        pintarIconoMedia(this.mPause, android.R.drawable.ic_media_pause);
        pintarIconoMedia(this.mPrev, android.R.drawable.ic_media_previous);
        pintarIconoMedia(this.mNext, android.R.drawable.ic_media_next);
    }

    private void recolorear(View view, int i) {
        if (view instanceof TextView) {
            TextView textView = (TextView) view;
            String string = textView.getText() == null ? "" : textView.getText().toString();
            if (string.equals("ESTADO") || string.equals("VIAJE EN CURSO") || string.contains("FAVORITAS")) {
                textView.setTextColor(i);
            } else {
                textView.setTextColor(textView.getTextSize() / getResources().getDisplayMetrics().scaledDensity >= 16.0f ? this.cTexto : this.cSec);
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup) view;
            for (int i2 = 0; i2 < viewGroup.getChildCount(); i2++) {
                recolorear(viewGroup.getChildAt(i2), i);
            }
        }
    }

    /* JADX WARN: Type inference fix 'apply assigned field type' failed
    java.lang.UnsupportedOperationException: ArgType.getObject(), call class: class jadx.core.dex.instructions.args.ArgType$PrimitiveArg
    	at jadx.core.dex.instructions.args.ArgType.getObject(ArgType.java:596)
    	at jadx.core.dex.attributes.nodes.ClassTypeVarsAttr.getTypeVarsMapFor(ClassTypeVarsAttr.java:35)
    	at jadx.core.dex.nodes.utils.TypeUtils.replaceClassGenerics(TypeUtils.java:177)
    	at jadx.core.dex.visitors.typeinference.FixTypesVisitor.insertExplicitUseCast(FixTypesVisitor.java:397)
    	at jadx.core.dex.visitors.typeinference.FixTypesVisitor.tryFieldTypeWithNewCasts(FixTypesVisitor.java:359)
    	at jadx.core.dex.visitors.typeinference.FixTypesVisitor.applyFieldType(FixTypesVisitor.java:309)
    	at jadx.core.dex.visitors.typeinference.FixTypesVisitor.visit(FixTypesVisitor.java:94)
     */
    private void configurarEscenaAnimada() {
        int iVehiculoAnimadoEfectivo;
        boolean z;
        boolean trasera;
        String str;
        int i;
        int i2;
        CarreteraAnimadaView carreteraAnimadaView = this.carreteraAnimada;
        if (carreteraAnimadaView == null) {
            return;
        }
        if (ocultarCocheFondosNormales3717()) {
            actualizarPantallaConduccion379();
            return;
        }
        if (Tema.esDracula(Tema.fondo(this))) {
            iVehiculoAnimadoEfectivo = 1;
            z = true;
            trasera = Tema.esDraculaCamino(Tema.fondo(this));
        } else {
            iVehiculoAnimadoEfectivo = Tema.vehiculoAnimadoEfectivo(this);
            z = false;
            trasera = false;
        }
        carreteraAnimadaView.setModoTrasero(trasera);
        carreteraAnimadaView.setFondo(Tema.fondo(this));
        carreteraAnimadaView.setVehiculoAnimado(iVehiculoAnimadoEfectivo, z);
        if (z) {
            str = trasera ? "Carroza trasera integrada en el camino al castillo (Drácula II)" : "Coche de caballos integrado en el fondo Drácula";
        } else if (iVehiculoAnimadoEfectivo == 1) {
            str = "Coche de caballos animado sobre el fondo";
        } else {
            str = "BYD animado sobre el fondo";
        }
        carreteraAnimadaView.setContentDescription(str);
        View viewFindViewById = findViewById(z ? R.id.zona_paginas : R.id.raiz);
        if (viewFindViewById instanceof FrameLayout) {
            FrameLayout frameLayout = (FrameLayout) viewFindViewById;
            ViewParent parent = carreteraAnimadaView.getParent();
            if (parent instanceof ViewGroup) {
                ((ViewGroup) parent).removeView(carreteraAnimadaView);
            }
            if (z && trasera) {
                i = 560;
                i2 = 554;
            } else if (z) {
                i = 730;
                i2 = 554;
            } else {
                i = 520;
                i2 = 300;
            }
            FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(dp(i), dp(i2));
            if (z) {
                frameLayout.addView(carreteraAnimadaView, 0, layoutParams);
            } else {
                int childCount = frameLayout.getChildCount() - 1;
                if (childCount >= 0) {
                    childCount = 0;
                }
                frameLayout.addView(carreteraAnimadaView, childCount, layoutParams);
            }
        }
        ViewGroup.LayoutParams layoutParams2 = carreteraAnimadaView.getLayoutParams();
        if (layoutParams2 instanceof FrameLayout.LayoutParams) {
            FrameLayout.LayoutParams layoutParams3 = (FrameLayout.LayoutParams) layoutParams2;
            layoutParams3.gravity = z ? (trasera ? 81 : 8388693) : 49;
            layoutParams3.topMargin = z ? 0 : dp(54);
            layoutParams3.bottomMargin = z ? dp(trasera ? -20 : -40) : dp(10);
            layoutParams3.setMarginEnd(dp(z ? (trasera ? 0 : 72) : 84));
            carreteraAnimadaView.setLayoutParams(layoutParams3);
        }
        actualizarPantallaConduccion379();
        CarreteraAnimadaView carreteraAnimadaView2 = this.carreteraAnimada;
        NavegacionEscena3741 navegacionEscena3741 = this.navegacionEscena3741;
        if (carreteraAnimadaView2 == null || navegacionEscena3741 == null) {
            return;
        }
        carreteraAnimadaView2.setNavegacion(navegacionEscena3741);
    }

    private void actualizarEscenaCarretera() {
        FondoNebulosaView fondoNebulosaView = this.fondo;
        if (fondoNebulosaView == null || this.carreteraAnimada == null || !actualizarPantallaConduccion379()) {
            return;
        }
        if (this.pagina != 0) {
            this.handler.removeCallbacks(this.ocultarEscenaCarretera);
            this.ocultarEscenaProgramado = false;
            this.inicioParadaMs = 0L;
            mostrarEscenaCarretera(false);
            return;
        }
        this.inicioParadaMs = 0L;
        if (this.ocultarEscenaProgramado) {
            this.handler.removeCallbacks(this.ocultarEscenaCarretera);
            this.ocultarEscenaProgramado = false;
        }
        fondoNebulosaView.setModoCarretera(false);
        mostrarEscenaCarretera(true);
    }

    private void sincronizarPanelVelocidad(boolean z, float f) {
        View view = this.panelVelocidadDigital;
        if (view == null) {
            return;
        }
        view.setVisibility(z ? 0 : 8);
        view.setAlpha(f);
    }

    private void mostrarEscenaCarretera(boolean z) {
        FondoNebulosaView fondoNebulosaView;
        if (ocultarCocheFondosNormales3717() || (fondoNebulosaView = this.fondo) == null || this.carreteraAnimada == null) {
            return;
        }
        if (this.escenaCarreteraActiva == z) {
            if (z) {
                fondoNebulosaView.setModoCarretera(false);
                this.carreteraAnimada.setAlpha(1.0f);
                this.carreteraAnimada.setVisibility(0);
                sincronizarPanelVelocidad(true, 1.0f);
                return;
            } else {
                fondoNebulosaView.setModoCarretera(false);
                this.carreteraAnimada.setVisibility(8);
                sincronizarPanelVelocidad(false, 0.0f);
                return;
            }
        }
        this.escenaCarreteraActiva = z;
        if (!z) {
            this.limiteViaKmh = -1;
            this.limiteCandidatoKmh = -1;
            this.limiteCandidatoViaId = 0L;
            this.limiteCandidatoVeces = 0;
            this.ultimoLimiteBuenoMs = 0L;
            this.ultimaViaAvisoId = 0L;
            this.ultimaViaAvisoRef = "";
            this.radarObjetivo = null;
            this.distanciaRadarM = -1.0f;
            publicarAvisosCarretera();
        }
        this.carreteraAnimada.animate().cancel();
        if (z) {
            this.fondo.setModoCarretera(false);
            this.carreteraAnimada.setAlpha(0.0f);
            this.carreteraAnimada.setVisibility(0);
            this.carreteraAnimada.animate().alpha(1.0f).setDuration(260L).start();
            sincronizarPanelVelocidad(true, 0.0f);
            View view = this.panelVelocidadDigital;
            if (view != null) {
                view.animate().alpha(1.0f).setDuration(260L).start();
            }
            return;
        }
        if (this.carreteraAnimada.getVisibility() == 0) {
            this.carreteraAnimada.animate().alpha(0.0f).setDuration(200L).withEndAction(new Runnable() { // from class: com.nebulosa.carlauncher.MainActivity.24
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m46x6dc1eead();
                }
            }).start();
            View view2 = this.panelVelocidadDigital;
            if (view2 != null) {
                view2.animate().alpha(0.0f).setDuration(200L).withEndAction(new Runnable() { // from class: com.nebulosa.carlauncher.MainActivity.25
                    @Override // java.lang.Runnable
                    public final void run() {
                        View view3 = MainActivity.this.panelVelocidadDigital;
                        if (view3 != null) {
                            view3.setVisibility(8);
                        }
                    }
                }).start();
            }
        } else {
            this.fondo.setModoCarretera(false);
            sincronizarPanelVelocidad(false, 0.0f);
        }
    }

    void m46x6dc1eead() {
        if (this.escenaCarreteraActiva) {
            return;
        }
        this.carreteraAnimada.setVisibility(8);
        this.fondo.setModoCarretera(false);
    }

    /* v109: avisos del móvil (ticker). La barra se pinta encima de la pantalla de
       inicio y el chip AVISOS de la cabecera lleva a los ajustes del ticker. */
    private void engancharTicker() {
        try {
            com.nebulosa.carlauncher.ticker.TickerReceptor receptor =
                    com.nebulosa.carlauncher.ticker.TickerReceptor.get(this);
            this.barraTicker = com.nebulosa.carlauncher.ticker.BarraTicker.crear(this);
            receptor.registrar(new com.nebulosa.carlauncher.ticker.TickerReceptor.Observador() {
                @Override
                public void aviso(com.nebulosa.carlauncher.ticker.core.Mensaje mensaje) {
                    // la barra se pinta sola
                }

                @Override
                public void estado(com.nebulosa.carlauncher.ticker.core.ClienteTicker.Estado estado, String detalle) {
                    pintarChipTicker(estado);
                }
            });
            receptor.iniciar();
            pintarChipTicker(receptor.estado());
            View chip = findViewById(R.id.chip_ticker);
            if (chip != null) {
                chip.setOnClickListener(new View.OnClickListener() {
                    @Override // android.view.View.OnClickListener
                    public void onClick(View view) {
                        startActivity(new Intent(MainActivity.this,
                                com.nebulosa.carlauncher.ticker.TickerAjustesActivity.class));
                    }
                });
            }
        } catch (Throwable t) {
            // si el ticker falla, el resto del lanzador sigue funcionando
        }
    }

    private void pintarChipTicker(com.nebulosa.carlauncher.ticker.core.ClienteTicker.Estado estado) {
        View chip = findViewById(R.id.chip_ticker);
        if (!(chip instanceof TextView)) {
            return;
        }
        TextView texto = (TextView) chip;
        int color;
        String etiqueta;
        switch (estado) {
            case CONECTADO:
                color = 0xFF57D98A;
                etiqueta = "AVISOS ●";
                break;
            case CONECTANDO:
            case BUSCANDO:
                color = 0xFFFFC857;
                etiqueta = "AVISOS …";
                break;
            case CODIGO_INCORRECTO:
            case ERROR:
                color = 0xFFFF6B6B;
                etiqueta = "AVISOS !";
                break;
            default:
                color = 0xFF4FC3F7;
                etiqueta = "AVISOS";
                break;
        }
        texto.setTextColor(color);
        texto.setText(etiqueta);
    }

    private void publicarAvisosCarretera() {
        /* v107: la pantalla de mapa 3D corre en otra activity: aquí se dejan el
           límite y el radar calculados para que los pinte en su HUD. */
        try {
            Tema.prefs(this).edit()
                    .putInt("nav_limite_kmh", this.limiteViaKmh)
                    .putFloat("nav_radar_m", this.distanciaRadarM)
                    .apply();
        } catch (Throwable unused) {
        }
        CarreteraAnimadaView carreteraAnimadaView = this.carreteraAnimada;
        if (carreteraAnimadaView != null) {
            carreteraAnimadaView.setAvisosCarretera(this.limiteViaKmh, this.distanciaRadarM);
        }
        Iterator<CarreteraAnimadaView> it = this.carreterasWidget.iterator();
        while (it.hasNext()) {
            it.next().setAvisosCarretera(this.limiteViaKmh, this.distanciaRadarM);
        }
        NavegacionEscena3741 navegacionEscena3741 = this.navegacionEscena3741;
        if (navegacionEscena3741 != null) {
            navegacionEscena3741.setAvisosCarretera(this.limiteViaKmh, this.distanciaRadarM);
        }
    }

    public void actualizarAvisosDesdeUbicacion(Location location) {
        Location location2;
        if (location == null) {
            return;
        }
        Location location3 = this.radarObjetivo;
        if (location3 != null) {
            float fDistanceTo = location.distanceTo(location3);
            boolean z = location.hasBearing() && diferenciaAngular(location.getBearing(), location.bearingTo(location3)) > 105.0f && fDistanceTo > 80.0f;
            if (fDistanceTo < 25.0f || z) {
                this.radarObjetivo = null;
                this.distanciaRadarM = -1.0f;
            } else {
                this.distanciaRadarM = fDistanceTo;
            }
            publicarAvisosCarretera();
        }
        long jElapsedRealtime = SystemClock.elapsedRealtime();
        if (this.limiteViaKmh > 0) {
            long j = this.ultimoLimiteBuenoMs;
            if (j > 0 && jElapsedRealtime - j > 120000) {
                this.limiteViaKmh = -1;
                publicarAvisosCarretera();
            }
        }
        if (this.consultaAvisosEnCurso || this.velocidadGpsKmh < 3.0f) {
            return;
        }
        if (!this.escenaCarreteraActiva) {
            PantallaConduccionView pantallaConduccionView = this.pantallaConduccion379;
            if (pantallaConduccionView == null || pantallaConduccionView.getVisibility() != 0) {
                return;
            }
        } else if (this.pagina != 0) {
            return;
        }
        if (!location.hasAccuracy() || location.getAccuracy() <= 80.0f) {
            long jElapsedRealtime2 = SystemClock.elapsedRealtime();
            long j2 = this.ultimaConsultaAvisosMs;
            if (j2 <= 0 || jElapsedRealtime2 - j2 >= 30000 || (location2 = this.ultimaUbicacionConsultaAvisos) == null || location.distanceTo(location2) >= 300.0f) {
                this.consultaAvisosEnCurso = true;
                this.ultimaConsultaAvisosMs = jElapsedRealtime2;
                this.ultimaUbicacionConsultaAvisos = new Location(location);
                final double latitude = location.getLatitude();
                final double longitude = location.getLongitude();
                final double bearing = location.hasBearing() ? location.getBearing() : Double.NaN;
                final double d = this.velocidadGpsKmh;
                final float accuracy = location.hasAccuracy() ? location.getAccuracy() : Float.NaN;
                new Thread(new Runnable() { // from class: com.nebulosa.carlauncher.MainActivity.25
                    @Override // java.lang.Runnable
                    public final void run() {
                        MainActivity.this.consultarAvisosEnHilo(latitude, longitude, bearing, d, accuracy);
                    }
                }, "Nebulosa-avisos-osm").start();
            }
        }
    }

    void m24xda85aa29(double d, double d2, double d3) {
        consultarAvisosEnHilo(d, d2, d3, Double.NaN, Float.NaN);
    }

    void consultarAvisosEnHilo(double d, double d2, double d3, double d4, float f) {
        final RutaEvApi.AvisoCarretera avisoCarreteraConsultarAvisos = RutaEvApi.consultarAvisos(d, d2, d3, d4, f);
        this.handler.post(new Runnable() { // from class: com.nebulosa.carlauncher.MainActivity.26
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m23x94706a93(avisoCarreteraConsultarAvisos);
            }
        });
    }

    void m23x94706a93(RutaEvApi.AvisoCarretera avisoCarretera) {
        registrarAvisoCarretera(avisoCarretera);
    }

    /* JADX WARN: Code duplicated, block: B:58:0x00c1  */
    private void registrarAvisoCarretera(RutaEvApi.AvisoCarretera avisoCarretera) {
        boolean z;
        PantallaConduccionView pantallaConduccionView;
        this.consultaAvisosEnCurso = false;
        if (avisoCarretera == null) {
            if (this.escenaCarreteraActiva || ((pantallaConduccionView = this.pantallaConduccion379) != null && pantallaConduccionView.getVisibility() == 0)) {
                if (!Double.isNaN(avisoCarretera.radarLat) && !Double.isNaN(avisoCarretera.radarLon)) {
                    Location location = new Location("openstreetmap");
                    location.setLatitude(avisoCarretera.radarLat);
                    location.setLongitude(avisoCarretera.radarLon);
                    this.radarObjetivo = location;
                    Location location2 = this.ultimaUbicacion;
                    this.distanciaRadarM = location2 == null ? avisoCarretera.radarDistanciaM : location2.distanceTo(location);
                } else if (this.radarObjetivo == null || this.distanciaRadarM < 25.0f || this.distanciaRadarM > 1200.0f) {
                    this.radarObjetivo = null;
                    this.distanciaRadarM = -1.0f;
                }
                long jElapsedRealtime = SystemClock.elapsedRealtime();
                if (avisoCarretera.viaIdentificada) {
                    boolean z2 = (avisoCarretera.viaId != 0 && avisoCarretera.viaId == this.ultimaViaAvisoId) || !(avisoCarretera.viaRef == null || avisoCarretera.viaRef.isEmpty() || !avisoCarretera.viaRef.equals(this.ultimaViaAvisoRef));
                    if (avisoCarretera.limiteKmh > 0) {
                        if (this.limiteViaKmh <= 0 || avisoCarretera.limiteKmh == this.limiteViaKmh || z2 || avisoCarretera.confianzaLimite >= 0.9f) {
                            z = true;
                        } else {
                            long j = this.ultimoLimiteBuenoMs;
                            if (j == 0 || jElapsedRealtime - j > 120000) {
                                z = true;
                            } else {
                                z = false;
                            }
                        }
                        if (!z) {
                            if (avisoCarretera.limiteKmh == this.limiteCandidatoKmh && (avisoCarretera.viaId == this.limiteCandidatoViaId || avisoCarretera.confianzaLimite >= 0.8f)) {
                                this.limiteCandidatoVeces++;
                            } else {
                                this.limiteCandidatoKmh = avisoCarretera.limiteKmh;
                                this.limiteCandidatoViaId = avisoCarretera.viaId;
                                this.limiteCandidatoVeces = 1;
                            }
                            z = this.limiteCandidatoVeces >= 2;
                        }
                        if (z) {
                            this.limiteViaKmh = avisoCarretera.limiteKmh;
                            this.ultimoLimiteBuenoMs = jElapsedRealtime;
                            this.limiteCandidatoKmh = -1;
                            this.limiteCandidatoViaId = 0L;
                            this.limiteCandidatoVeces = 0;
                        }
                    } else if (!z2) {
                        this.limiteViaKmh = -1;
                        this.limiteCandidatoKmh = -1;
                        this.limiteCandidatoViaId = 0L;
                        this.limiteCandidatoVeces = 0;
                    }
                    this.ultimaViaAvisoId = avisoCarretera.viaId;
                    this.ultimaViaAvisoRef = avisoCarretera.viaRef == null ? "" : avisoCarretera.viaRef;
                }
                publicarAvisosCarretera();
            }
        }
    }

    private static float diferenciaAngular(float f, float f2) {
        float fAbs = Math.abs((f - f2) % 360.0f);
        return fAbs > 180.0f ? 360.0f - fAbs : fAbs;
    }

    public void cambiarPagina(int i) {
        int iMax = Math.max(0, Math.min(2, i));
        this.pagina = iMax;
        this.scrollWidgets.setVisibility(iMax == 1 ? 0 : 8);
        this.panelViaje.setVisibility(this.pagina == 2 ? 0 : 8);
        /* v193: al entrar en Widgets o en Viaje, se baja hasta su tarjeta: si
           la columna estaba desplazada, antes no se veía y parecía que las
           flechas no hacían nada. */
        final View destino = iMax == 1 ? this.scrollWidgets : (iMax == 2 ? this.panelViaje : null);
        if (destino != null) {
            final ScrollView scroll = (ScrollView) findViewById(R.id.scroll_izq);
            destino.post(new Runnable() {
                @Override
                public void run() {
                    if (scroll != null) {
                        scroll.smoothScrollTo(0, Math.max(0, destino.getTop() - dp(8)));
                    }
                }
            });
        }
        /* v133: los accesos directos están ahora en la columna izquierda y no
           se ocultan al cambiar de página. */
        actualizarEscenaCarretera();
        this.pagTxt.setText(new String[]{"Escaparate ♞○○", "Widgets ○♞○", "Viaje ○○♞"}[this.pagina].replace((char) 9822, (char) 9679));
        /* v176: el cuadro pequeño va siempre con datos frescos, también sin OBD. */
        publicarFichaGps();
        if (this.pagina == 2) {
            this.grafica.setDatos(this.muestras, Tema.colorAcento(this), this.claro);
            pintarRangoViaje();
        }
        ArranqueSeguro3719.actualizarSplit(this, this.pagina);
    }

    /** v193: mínimo y máximo de velocidad del viaje en curso, bajo la gráfica. */
    private void pintarRangoViaje() {
        if (this.viajeMin == null || this.viajeMax == null) {
            return;
        }
        float min = Float.NaN;
        float max = Float.NaN;
        for (Float muestra : this.muestras) {
            if (muestra == null || Float.isNaN(muestra)) {
                continue;
            }
            float v = muestra;
            if (Float.isNaN(min) || v < min) {
                min = v;
            }
            if (Float.isNaN(max) || v > max) {
                max = v;
            }
        }
        String unidad = Tema.unidadVelocidad(this);
        this.viajeMin.setText(Float.isNaN(min) ? "mín —"
                : "mín " + Math.round(Tema.convertirVelocidad(this, min)) + " " + unidad);
        this.viajeMax.setText(Float.isNaN(max) ? "máx —"
                : "máx " + Math.round(Tema.convertirVelocidad(this, max)) + " " + unidad);
    }

    /* v196: el apunte del log solo vale como recuerdo si no hay dato vivo y no
       es de hace más de 24 h (un dato de hace una semana engaña más que ayuda). */
    private MemoriaEnergia.Recuerdo recuerdoEnergiaValido() {
        MemoriaEnergia.Recuerdo rec = this.recuerdoEnergia;
        if (rec == null) {
            rec = MemoriaEnergia.leer(this);
            this.recuerdoEnergia = rec;
        }
        if (rec == null || !rec.valido()) {
            return null;
        }
        if (System.currentTimeMillis() - rec.cuandoMs > 24L * 60L * 60L * 1000L) {
            return null;
        }
        /* v196: lo recorrido desde el apunte se descuenta del recuerdo. */
        float metrosTotales = Tema.prefs(this).getFloat(Tema.K_DIST_TOTAL, 0.0f)
                + (this.distanciaM - this.distanciaGuardadaM);
        return MemoriaEnergia.ajustar(this, rec, metrosTotales);
    }

    private void ajustarFilaDatosTarjeta() {
        try {
            if (this.valAutonomia == null) {
                return;
            }
            String autonomia = String.valueOf(this.valAutonomia.getText()).trim();
            String voltaje = this.valVoltaje == null ? "" : String.valueOf(this.valVoltaje.getText()).trim();
            String combustible = this.valCombustible == null ? "" : String.valueOf(this.valCombustible.getText()).trim();
            boolean vacio = autonomia.startsWith("--") && voltaje.startsWith("--") && combustible.startsWith("--");
            View columna = (View) this.valAutonomia.getParent();
            View fila = columna == null ? null : (View) columna.getParent();
            if (fila != null) {
                fila.setVisibility(vacio ? View.GONE : View.VISIBLE);
            }
        } catch (Throwable ignorado) {
            // si la estructura cambia, se queda como está
        }
    }

    /* v138: las alas llevan SIEMPRE datos reales. Primero los del coche (OBD:
       autonomía y nivel de energía a la izquierda; límite de la vía y radar a la
       derecha) y, si el OBD no responde, los del propio dispositivo (batería del
       móvil y satélites del GPS). Nunca «--» ni valores inventados. */
    private void alimentarAlasGauge() {
        try {
            if (this.gaugeVel == null) {
                return;
            }
            /* --- ala izquierda: energía --- */
            String tituloIzq = "AUTONOMÍA";
            String valorIzq = limpioDato(String.valueOf(this.valAutonomia.getText()));
            String extraIzq = "";
            String cantidad = limpioDato(String.valueOf(this.valCombustible.getText()));
            if (!cantidad.isEmpty()) {
                String etiquetaEnergia = this.lblEnergia == null ? "" : String.valueOf(this.lblEnergia.getText()).trim();
                extraIzq = etiquetaEnergia.isEmpty() ? cantidad : etiquetaEnergia + " " + cantidad;
            }
            if (valorIzq.isEmpty() && extraIzq.isEmpty()) {
                /* v139: sin OBD, la batería del móvil ya se ve arriba a la derecha;
                   aquí va algo que no se repite: altitud del GPS o el viaje. */
                String altitud = "";
                if (this.ultimaUbicacion != null && this.ultimaUbicacion.hasAltitude()) {
                    altitud = Math.round(this.ultimaUbicacion.getAltitude()) + " m";
                }
                if (!altitud.isEmpty()) {
                    tituloIzq = "ALTITUD";
                    valorIzq = altitud;
                    extraIzq = "GPS";
                } else {
                    tituloIzq = "VIAJE";
                    valorIzq = Tema.fmtDistancia(this, this.distanciaM);
                    extraIzq = "";
                }
            }

            /* --- ala derecha: vía o GPS --- */
            String tituloDer = "LÍMITE";
            String valorDer = this.limiteViaKmh > 0 ? String.valueOf(this.limiteViaKmh) : "";
            String extraDer = "";
            if (this.distanciaRadarM > 0.0f && this.distanciaRadarM < 2000.0f) {
                extraDer = "Radar " + Math.round(this.distanciaRadarM / 10.0f) * 10 + " m";
            }
            if (valorDer.isEmpty() && extraDer.isEmpty()) {
                tituloDer = "GPS";
                int sat = this.satelitesUsados;
                if (sat > 0) {
                    valorDer = sat + " sat";
                    extraDer = this.ultimaUbicacion != null ? "Fijado" : "";
                } else if (sat == 0) {
                    valorDer = "0 sat";
                    extraDer = "Buscando";
                } else {
                    tituloDer = "";
                }
            }

            if (Tema.usarMph(this) && "AUTONOMÍA".equals(tituloIzq)) {
                tituloIzq = "AUTONOMÍA MI";
            }
            this.gaugeVel.setAlas(tituloIzq, valorIzq, extraIzq, tituloDer, valorDer, extraDer);
        } catch (Throwable ignorado) {
            // sin datos, el dibujo cae al cluster sin alas
        }
    }

    /** Devuelve "" para los «--» y los vacíos. */
    private String limpioDato(String texto) {
        if (texto == null) {
            return "";
        }
        String t = texto.trim();
        if (t.length() == 0 || t.startsWith("--") || "null".equals(t)) {
            return "";
        }
        return t;
    }

    /** Saca el número de un texto tipo «Bat. 59 %» → «59». */
    private String soloNumero(String texto) {
        if (texto == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (c >= '0' && c <= '9') {
                sb.append(c);
            }
        }
        return sb.length() == 0 ? "" : sb.toString();
    }

    private void configurarGaugePrincipal() {
        if (this.gaugeVel == null) {
            return;
        }
        boolean zUsarMph = Tema.usarMph(this);
        this.gaugeVel.setRango(0.0f, zUsarMph ? 160.0f : 260.0f, zUsarMph ? 124.0f : 200.0f);
        this.gaugeVel.setZonasVelocidad(true);
        this.gaugeVel.setEtiqueta("Velocidad", Tema.unidadVelocidad(this), 0);
        /* v129: el estilo elegido en Ajustes (o aleatorio). */
        this.gaugeVel.setEstilo(SelectorVelocimetro.estiloActual(this));
        /* v137: el ancho depende del estilo (alas = todo el ancho). */
        ViewGroup.LayoutParams lpGauge = this.gaugeVel.getLayoutParams();
        if (lpGauge != null) {
            int anchoGauge = this.gaugeVel.estilo() == GaugeView.ESTILO_ALAS
                    ? ViewGroup.LayoutParams.MATCH_PARENT : lpGauge.height;
            if (anchoGauge > 0 && lpGauge.width != anchoGauge) {
                lpGauge.width = anchoGauge;
                this.gaugeVel.setLayoutParams(lpGauge);
            }
        }
    }

    private void crearDock() {
        String str;
        LinearLayout linearLayout = (LinearLayout) findViewById(R.id.dock);
        linearLayout.removeAllViews();
        LinearLayout btnMapas = anadirBotonDock(linearLayout, android.R.drawable.ic_dialog_map, "Mapas", new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.27
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m29lambda$crearDock$21$comnebulosacarlauncherMainActivity(view);
            }
        });
        btnMapas.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public final boolean onLongClick(View view) {
                Tema.prefs(MainActivity.this).edit().remove("nav_mapas_modo").apply();
                Toast.makeText(MainActivity.this, "Mapas: volverá a preguntar completo / dividido", 0).show();
                return true;
            }
        });
        boolean z = intentDePaquete(PAQUETE_ABRP) != null;
        LinearLayout linearLayoutAnadirBotonDock = anadirBotonDock(linearLayout, android.R.drawable.ic_menu_compass, z ? "ABRP" : "Ruta EV", new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.28
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m30lambda$crearDock$22$comnebulosacarlauncherMainActivity(view);
            }
        });
        linearLayoutAnadirBotonDock.setOnLongClickListener(new View.OnLongClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.29
            @Override // android.view.View.OnLongClickListener
            public final boolean onLongClick(View view) {
                return MainActivity.this.m31lambda$crearDock$23$comnebulosacarlauncherMainActivity(view);
            }
        });
        if (z) {
            str = "ABRP. Mantén pulsado para abrir el planificador EV de Nebulosa";
        } else {
            str = "Ruta EV de Nebulosa";
        }
        linearLayoutAnadirBotonDock.setContentDescription(str);
        LinearLayout linearLayoutAnadirBotonDock2 = anadirBotonDock(linearLayout, android.R.drawable.ic_menu_call, "Teléfono", new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.30
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m32lambda$crearDock$24$comnebulosacarlauncherMainActivity(view);
            }
        });
        linearLayoutAnadirBotonDock2.setOnLongClickListener(new View.OnLongClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.31
            @Override // android.view.View.OnLongClickListener
            public boolean onLongClick(View view) {
                Telefono.abrir(MainActivity.this, new Runnable() { // from class: com.nebulosa.carlauncher.MainActivity.31.1
                    @Override // java.lang.Runnable
                    public void run() {
                        MainActivity.this.crearWidgets();
                    }
                }, new Runnable() { // from class: com.nebulosa.carlauncher.MainActivity.31.2
                    @Override // java.lang.Runnable
                    public void run() {
                        MainActivity.this.abrirMarcadorSistema();
                    }
                });
                return true;
            }
        });
        linearLayoutAnadirBotonDock2.setContentDescription("Teléfono. Toca para abrir la app de llamadas; mantén pulsado para ver más opciones");
        anadirBotonDock(linearLayout, android.R.drawable.ic_media_play, "Música", new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.32
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m33lambda$crearDock$25$comnebulosacarlauncherMainActivity(view);
            }
        });
        anadirBotonDock(linearLayout, android.R.drawable.ic_menu_view, "Apps", new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.33
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m34lambda$crearDock$26$comnebulosacarlauncherMainActivity(view);
            }
        });
        anadirBotonDock(linearLayout, android.R.drawable.ic_menu_manage, "OBD", new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.34
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m35lambda$crearDock$27$comnebulosacarlauncherMainActivity(view);
            }
        });
        anadirBotonDock(linearLayout, android.R.drawable.ic_menu_recent_history, "Viajes", new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.35
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m36lambda$crearDock$28$comnebulosacarlauncherMainActivity(view);
            }
        });
        anadirBotonDock(linearLayout, android.R.drawable.ic_menu_preferences, "Ajustes", new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.36
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m37lambda$crearDock$29$comnebulosacarlauncherMainActivity(view);
            }
        });
        anadirBotonDock(linearLayout, android.R.drawable.btn_star_big_off, "Noche", new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.37
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m38lambda$crearDock$30$comnebulosacarlauncherMainActivity(view);
            }
        });
        anadirBotonDock(linearLayout, android.R.drawable.ic_menu_view, "Split", new SplitDock3726(this));
    }

    void m29lambda$crearDock$21$comnebulosacarlauncherMainActivity(View view) {
        elegirModoMapas();
    }

    void m30lambda$crearDock$22$comnebulosacarlauncherMainActivity(View view) {
        abrirRutaEv();
    }

    boolean m31lambda$crearDock$23$comnebulosacarlauncherMainActivity(View view) {
        startActivity(new Intent(this, (Class<?>) RutaEvActivity.class));
        return true;
    }

    void m32lambda$crearDock$24$comnebulosacarlauncherMainActivity(View view) {
        Telefono.alPulsar(this, new Runnable() { // from class: com.nebulosa.carlauncher.MainActivity.38
            @Override // java.lang.Runnable
            public void run() {
                MainActivity.this.crearWidgets();
            }
        }, new Runnable() { // from class: com.nebulosa.carlauncher.MainActivity.39
            @Override // java.lang.Runnable
            public void run() {
                MainActivity.this.abrirMarcadorSistema();
            }
        });
    }

    void abrirMarcadorSistema() {
        lanzar(new Intent("android.intent.action.DIAL"), "No hay app de teléfono");
    }

    void m33lambda$crearDock$25$comnebulosacarlauncherMainActivity(View view) {
        abrirMusica();
    }

    void m34lambda$crearDock$26$comnebulosacarlauncherMainActivity(View view) {
        startActivity(new Intent(this, (Class<?>) AppsActivity.class));
    }

    void m35lambda$crearDock$27$comnebulosacarlauncherMainActivity(View view) {
        startActivity(new Intent(this, (Class<?>) ObdActivity.class));
    }

    void m36lambda$crearDock$28$comnebulosacarlauncherMainActivity(View view) {
        cambiarPagina(2);
    }

    void m37lambda$crearDock$29$comnebulosacarlauncherMainActivity(View view) {
        startActivity(new Intent(this, (Class<?>) AjustesActivity.class));
    }

    void m38lambda$crearDock$30$comnebulosacarlauncherMainActivity(View view) {
        entrarModoNoche();
    }

    private LinearLayout anadirBotonDock(LinearLayout linearLayout, int i, String str, View.OnClickListener onClickListener) {
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.setGravity(17);
        linearLayout2.setBackgroundResource(R.drawable.dock_boton_nebulosa);
        linearLayout2.setPadding(dp(4), dp(7), dp(4), dp(7));
        linearLayout2.setClickable(true);
        linearLayout2.setFocusable(true);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.setMargins(dp(3), 0, dp(3), 0);
        linearLayout2.setLayoutParams(layoutParams);
        ImageView imageView = new ImageView(this);
        imageView.setLayoutParams(new LinearLayout.LayoutParams(dp(26), dp(26)));
        imageView.setImageResource(i);
        imageView.setColorFilter(-1379848);
        linearLayout2.addView(imageView);
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextColor(-1379848);
        textView.setTextSize(11.5f);
        textView.setGravity(17);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-2, -2);
        layoutParams2.topMargin = dp(2);
        textView.setLayoutParams(layoutParams2);
        linearLayout2.addView(textView);
        linearLayout2.setOnClickListener(onClickListener);
        linearLayout.addView(linearLayout2);
        return linearLayout2;
    }

    public void crearWidgets() {
        this.widgetsGrid.removeAllViews();
        this.carreterasWidget.clear();
        this.textos.clear();
        this.widgetEnergia = null;
        this.gaugeRpm = null;
        this.gaugeTemp = null;
        int iColorAcento = Tema.colorAcento(this);
        for (String str : Tema.widgetsActivos(this)) {
            /* P1 (A2): en modo eléctrico no se crean los widgets térmicos
               (RPM y refrigerante): un EV no tiene esos datos. */
            if (Tema.esEv(this) && ("rpm".equals(str) || "temp".equals(str))) {
                continue;
            }
            LinearLayout linearLayoutCrearTarjeta = crearTarjeta(tituloWidget(str), iColorAcento);
            str.hashCode();
            str.hashCode();
            str.hashCode();
            str.hashCode();
            str.hashCode();
            switch (str) {
                case "atajos":
                    LinearLayout linearLayout = new LinearLayout(this);
                    linearLayout.setGravity(17);
                    Button button = new Button(this);
                    button.setText("Mapas");
                    button.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.40
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            MainActivity.this.m43lambda$crearWidgets$35$comnebulosacarlauncherMainActivity(view);
                        }
                    });
                    Button button2 = new Button(this);
                    button2.setText(Tema.esEv(this) ? "Cargas" : "Repostajes");
                    button2.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.41
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            MainActivity.this.m44lambda$crearWidgets$36$comnebulosacarlauncherMainActivity(view);
                        }
                    });
                    linearLayout.addView(button);
                    linearLayout.addView(button2);
                    linearLayoutCrearTarjeta.addView(linearLayout);
                    break;
                case "telegram":
                    continue;
                case "limite":
                    this.textos.put("w_limite", anadirTexto(linearLayoutCrearTarjeta, "—", 36.0f, true));
                    this.textos.put("w_limite_estado", anadirTexto(linearLayoutCrearTarjeta, "", 13.0f, true));
                    linearLayoutCrearTarjeta.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.42
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            MainActivity.this.m45lambda$crearWidgets$37$comnebulosacarlauncherMainActivity(view);
                        }
                    });
                    break;
                case "musica":
                    this.textos.put("w_musica", anadirTexto(linearLayoutCrearTarjeta, "Nada en reproducción", 13.0f, false));
                    LinearLayout linearLayout2 = new LinearLayout(this);
                    linearLayout2.setOrientation(0);
                    linearLayout2.setGravity(17);
                    LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
                    layoutParams.topMargin = dp(6);
                    linearLayout2.setLayoutParams(layoutParams);
                    Button button3 = new Button(this);
                    button3.setText("◀◀");
                    button3.setContentDescription("Canción anterior");
                    button3.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.43
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            MainActivity.this.m39lambda$crearWidgets$31$comnebulosacarlauncherMainActivity(view);
                        }
                    });
                    Button button4 = new Button(this);
                    button4.setText("▶");
                    button4.setContentDescription("Reproducir");
                    button4.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.44
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            MainActivity.this.m40lambda$crearWidgets$32$comnebulosacarlauncherMainActivity(view);
                        }
                    });
                    Button button5 = new Button(this);
                    button5.setText("❚❚");
                    button5.setContentDescription("Pausa");
                    button5.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.45
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            MainActivity.this.m41lambda$crearWidgets$33$comnebulosacarlauncherMainActivity(view);
                        }
                    });
                    Button button6 = new Button(this);
                    button6.setText("▶▶");
                    button6.setContentDescription("Canción siguiente");
                    button6.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.46
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            MainActivity.this.m42lambda$crearWidgets$34$comnebulosacarlauncherMainActivity(view);
                        }
                    });
                    Button[] buttonArr = {button3, button4, button5, button6};
                    int i = 0;
                    for (int i2 = 4; i < i2; i2 = 4) {
                        Button button7 = buttonArr[i];
                        button7.setMinWidth(0);
                        button7.setMinimumWidth(0);
                        button7.setPadding(dp(2), dp(6), dp(2), dp(6));
                        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, -2, 1.0f);
                        layoutParams2.setMargins(dp(2), 0, dp(2), 0);
                        button7.setLayoutParams(layoutParams2);
                        linearLayout2.addView(button7);
                        i++;
                    }
                    linearLayoutCrearTarjeta.addView(linearLayout2);
                    break;
                case "gps":
                    this.textos.put("w_gps", anadirTexto(linearLayoutCrearTarjeta, "Sin señal GPS", 14.0f, false));
                    break;
                case "energia":
                    /* v184: utilidad real en el hueco del GPS. */
                    WidgetEnergia energia = new WidgetEnergia(this);
                    energia.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(150)));
                    energia.setColores(iColorAcento, this.cTexto, this.cSec);
                    this.widgetEnergia = energia;
                    linearLayoutCrearTarjeta.addView(energia);
                    break;
                case "rpm":
                    GaugeView gaugeView = new GaugeView(this);
                    this.gaugeRpm = gaugeView;
                    gaugeView.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(148)));
                    this.gaugeRpm.setColorAcento(iColorAcento);
                    this.gaugeRpm.setColoresTexto(this.cTexto, this.cSec);
                    this.gaugeRpm.setRango(0.0f, 9.0f, 6.5f);
                    this.gaugeRpm.setEtiqueta("RPM", "×1000 r/min", 1);
                    linearLayoutCrearTarjeta.addView(this.gaugeRpm);
                    break;
                case "temp":
                    GaugeView gaugeView2 = new GaugeView(this);
                    this.gaugeTemp = gaugeView2;
                    gaugeView2.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(148)));
                    this.gaugeTemp.setColorAcento(iColorAcento);
                    this.gaugeTemp.setColoresTexto(this.cTexto, this.cSec);
                    linearLayoutCrearTarjeta.addView(this.gaugeTemp);
                    break;
                case "reloj":
                    TextClock textClock = new TextClock(this);
                    textClock.setFormat24Hour("HH:mm");
                    textClock.setFormat12Hour("HH:mm");
                    textClock.setTextColor(this.cTexto);
                    textClock.setTextSize(42.0f);
                    textClock.setGravity(17);
                    linearLayoutCrearTarjeta.addView(textClock);
                    this.textos.put("w_fecha", anadirTexto(linearLayoutCrearTarjeta, "", 14.0f, true));
                    break;
                case "split":
                    if (Build.VERSION.SDK_INT >= 25) {
                        AccesosSplit.rellenarTarjeta(this, linearLayoutCrearTarjeta, this.cTexto, this.cSec, new Runnable() { // from class: com.nebulosa.carlauncher.MainActivity.47
                            @Override // java.lang.Runnable
                            public void run() {
                                MainActivity.this.crearWidgets();
                            }
                        });
                        break;
                    } else {
                        anadirTexto(linearLayoutCrearTarjeta, "Necesita Android 7.1 o superior", 13.0f, false);
                        break;
                    }
                case "viaje":
                    this.textos.put("w_viaje", anadirTexto(linearLayoutCrearTarjeta, "—", 15.0f, false));
                    break;
                case "brujula":
                    TextView textViewAnadirTexto = anadirTexto(linearLayoutCrearTarjeta, "—", 34.0f, true);
                    textViewAnadirTexto.setTextColor(iColorAcento);
                    this.textos.put("w_brujula", textViewAnadirTexto);
                    break;
                case "carretera":
                    CarreteraAnimadaView carreteraAnimadaView = new CarreteraAnimadaView(this);
                    carreteraAnimadaView.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(220)));
                    carreteraAnimadaView.setColores(iColorAcento, this.claro);
                    carreteraAnimadaView.setFondo(Tema.fondo(this));
                    carreteraAnimadaView.setVehiculoAnimado(Tema.vehiculoAnimadoEfectivo(this), false);
                    carreteraAnimadaView.setVelocidadKmh(this.velocidadActualKmh, Tema.usarMph(this));
                    carreteraAnimadaView.setAvisosCarretera(this.limiteViaKmh, this.distanciaRadarM);
                    this.carreterasWidget.add(carreteraAnimadaView);
                    linearLayoutCrearTarjeta.addView(carreteraAnimadaView);
                    break;
                case "voltaje":
                    TextView textViewAnadirTexto2 = anadirTexto(linearLayoutCrearTarjeta, "-- V", 30.0f, true);
                    textViewAnadirTexto2.setTextColor(iColorAcento);
                    this.textos.put("w_voltaje", textViewAnadirTexto2);
                    this.textos.put("w_motor", anadirTexto(linearLayoutCrearTarjeta, "—", 13.5f, false));
                    break;
            }
            this.widgetsGrid.addView(linearLayoutCrearTarjeta);
        }
        actualizarFechaYBateria();
    }

    /* JADX INFO: renamed from: com.nebulosa.carlauncher.MainActivity$48, reason: invalid class name */
    class AnonymousClass48 implements Runnable {
        AnonymousClass48() {
        }

        @Override // java.lang.Runnable
        public void run() {
            MainActivity.this.crearWidgets();
        }
    }

    void m39lambda$crearWidgets$31$comnebulosacarlauncherMainActivity(View view) {
        enviarMedia(88);
    }

    void m40lambda$crearWidgets$32$comnebulosacarlauncherMainActivity(View view) {
        enviarMedia(126);
    }

    void m41lambda$crearWidgets$33$comnebulosacarlauncherMainActivity(View view) {
        enviarMedia(127);
    }

    void m42lambda$crearWidgets$34$comnebulosacarlauncherMainActivity(View view) {
        enviarMedia(87);
    }

    void m43lambda$crearWidgets$35$comnebulosacarlauncherMainActivity(View view) {
        abrirMapas();
    }

    void m44lambda$crearWidgets$36$comnebulosacarlauncherMainActivity(View view) {
        startActivity(new Intent(this, (Class<?>) RepostajesActivity.class));
    }

    void m45lambda$crearWidgets$37$comnebulosacarlauncherMainActivity(View view) {
        startActivity(new Intent(this, (Class<?>) AjustesActivity.class));
    }

    private void registrarCambiosSplit() {
        if (Build.VERSION.SDK_INT < 25 || this.callbackSplit != null) {
            return;
        }
        try {
            Object systemService = getSystemService("launcherapps");
            if (systemService instanceof LauncherApps) {
                this.launcherAppsSplit = (LauncherApps) systemService;
                LauncherApps.Callback callback = new LauncherApps.Callback() { // from class: com.nebulosa.carlauncher.MainActivity.49
                    @Override // android.content.pm.LauncherApps.Callback
                    public void onPackageRemoved(String str, UserHandle userHandle) {
                        if (AccesosSplit.esPaqueteRelevante(MainActivity.this, str)) {
                            MainActivity.this.refrescarTarjetaSplit();
                        }
                    }

                    @Override // android.content.pm.LauncherApps.Callback
                    public void onPackageAdded(String str, UserHandle userHandle) {
                        if (AccesosSplit.esPaqueteRelevante(MainActivity.this, str)) {
                            MainActivity.this.refrescarTarjetaSplit();
                        }
                    }

                    @Override // android.content.pm.LauncherApps.Callback
                    public void onPackageChanged(String str, UserHandle userHandle) {
                        if (AccesosSplit.esPaqueteRelevante(MainActivity.this, str)) {
                            MainActivity.this.refrescarTarjetaSplit();
                        }
                    }

                    @Override // android.content.pm.LauncherApps.Callback
                    public void onPackagesAvailable(String[] strArr, UserHandle userHandle, boolean z) {
                        if (AccesosSplit.esPaqueteRelevante(MainActivity.this, strArr)) {
                            MainActivity.this.refrescarTarjetaSplit();
                        }
                    }

                    @Override // android.content.pm.LauncherApps.Callback
                    public void onPackagesUnavailable(String[] strArr, UserHandle userHandle, boolean z) {
                        if (AccesosSplit.esPaqueteRelevante(MainActivity.this, strArr)) {
                            MainActivity.this.refrescarTarjetaSplit();
                        }
                    }

                    @Override // android.content.pm.LauncherApps.Callback
                    public void onShortcutsChanged(String str, List<ShortcutInfo> list, UserHandle userHandle) {
                        if (AccesosSplit.esPaqueteRelevante(MainActivity.this, str)) {
                            MainActivity.this.refrescarTarjetaSplit();
                        }
                    }
                };
                this.callbackSplit = callback;
                this.launcherAppsSplit.registerCallback(callback, this.handler);
            }
        } catch (Exception unused) {
            this.callbackSplit = null;
            this.launcherAppsSplit = null;
        }
    }

    private void desregistrarCambiosSplit() {
        LauncherApps.Callback callback;
        try {
            LauncherApps launcherApps = this.launcherAppsSplit;
            if (launcherApps != null && (callback = this.callbackSplit) != null) {
                launcherApps.unregisterCallback(callback);
            }
        } catch (Exception unused) {
        }
        this.callbackSplit = null;
        this.launcherAppsSplit = null;
    }

    public void refrescarTarjetaSplit() {
        Handler handler = this.handler;
        if (handler == null || this.widgetsGrid == null) {
            return;
        }
        handler.post(new Runnable() { // from class: com.nebulosa.carlauncher.MainActivity.50
            @Override // java.lang.Runnable
            public void run() {
                if (MainActivity.this.widgetsGrid != null) {
                    MainActivity.this.crearWidgets();
                }
            }
        });
    }

    private String tituloWidget(String str) {
        for (String[] strArr : Tema.WIDGETS) {
            if (strArr[0].equals(str)) {
                String strSubstring = strArr[1];
                int iIndexOf = strSubstring.indexOf(" (");
                if (iIndexOf > 0) {
                    strSubstring = strSubstring.substring(0, iIndexOf);
                }
                return strSubstring.toUpperCase(this.es);
            }
        }
        return str.toUpperCase(this.es);
    }

    private LinearLayout crearTarjeta(String str, int i) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundResource(this.claro ? R.drawable.card_clara : R.drawable.card);
        linearLayout.setPadding(dp(12), dp(10), dp(12), dp(12));
        GridLayout.LayoutParams layoutParams = new GridLayout.LayoutParams();
        layoutParams.width = 0;
        layoutParams.height = -2;
        layoutParams.columnSpec = GridLayout.spec(Integer.MIN_VALUE, 1.0f);
        layoutParams.setMargins(dp(4), dp(4), dp(4), dp(4));
        linearLayout.setLayoutParams(layoutParams);
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextColor(i);
        textView.setTextSize(11.5f);
        textView.setTypeface(null, 1);
        linearLayout.addView(textView);
        return linearLayout;
    }

    private TextView anadirTexto(LinearLayout linearLayout, String str, float f, boolean z) {
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextColor(this.cTexto);
        textView.setTextSize(f);
        textView.setGravity(z ? 17 : 0);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(4);
        textView.setLayoutParams(layoutParams);
        linearLayout.addView(textView);
        return textView;
    }

    public void actualizarInterfaz() {
        this.ultimoPintadoMs = SystemClock.elapsedRealtime();
        this.obdReconectado = false;
        boolean z;
        ObdManager obdManager = ObdManager.get();
        boolean z2 = obdManager.conectado && !Float.isNaN(obdManager.velocidadKmh);
        float f = z2 ? obdManager.velocidadKmh : this.velocidadGpsKmh;
        this.velocidadActualKmh = f;
        /* P2 (B1): mantener la velocidad de la escena de navegación al día para
           que enMarcha() decida bien aunque la pantalla de conducción no esté visible. */
        NavegacionEscena3741 navegacionEscena3741 = this.navegacionEscena3741;
        if (navegacionEscena3741 != null) {
            navegacionEscena3741.setVelocidad(f);
        }
        /* P3 (C3): ajusta el ritmo del GPS según el contexto (ver método). */
        ajustarRitmoGps();
        if (f > this.maxKmh) {
            this.maxKmh = f;
        }
        long jElapsedRealtime = SystemClock.elapsedRealtime();
        if (jElapsedRealtime - this.ultimaMuestraMs > 2000) {
            this.ultimaMuestraMs = jElapsedRealtime;
            if (this.velocidadActualKmh > 0.0f || !this.muestras.isEmpty()) {
                this.muestras.add(Float.valueOf(this.velocidadActualKmh));
                if (this.muestras.size() > 900) {
                    this.muestras.subList(0, 100).clear();
                }
            }
        }
        if (z2) {
            this.fuenteVel.setText(obdManager.demo ? "OBD · DEMO" : "OBD");
        } else {
            int i = this.satelitesUsados;
            if (i > 0) {
                this.fuenteVel.setText("GPS · " + this.satelitesUsados + " sat");
            } else if (i == 0) {
                this.fuenteVel.setText("GPS · buscando…");
            } else {
                this.fuenteVel.setText("GPS");
            }
        }
        float velocidadConvertida = Tema.convertirVelocidad(this, this.velocidadActualKmh);
        if (this.gaugeVel != null) {
            this.gaugeVel.setValor(velocidadConvertida);
        }
        TextView textViewVelocidadDigital = this.velocidadDigitalTxt;
        if (textViewVelocidadDigital != null) {
            textViewVelocidadDigital.setText(String.valueOf(Math.round(velocidadConvertida)));
        }
        TextView textViewVelocidadUnidad = this.velocidadUnidadTxt;
        if (textViewVelocidadUnidad != null) {
            textViewVelocidadUnidad.setText(Tema.unidadVelocidad(this));
        }
        boolean zUsarMph = Tema.usarMph(this);
        CarreteraAnimadaView carreteraAnimadaView = this.carreteraAnimada;
        if (carreteraAnimadaView != null) {
            carreteraAnimadaView.setVelocidadKmh(this.velocidadActualKmh, zUsarMph);
        }
        Iterator<CarreteraAnimadaView> it = this.carreterasWidget.iterator();
        while (it.hasNext()) {
            it.next().setVelocidadKmh(this.velocidadActualKmh, zUsarMph);
        }
        publicarAvisosCarretera();
        actualizarEscenaCarretera();
        pintarMarchas();
        this.qDist.setText(Tema.fmtDistancia(this, this.distanciaM));
        this.qMax.setText("Máx " + Math.round(Tema.convertirVelocidad(this, this.maxKmh)));
        long j = this.tiempoMovimientoMs;
        float f2 = j > 0 ? (this.distanciaM / 1000.0f) / (j / 3600000.0f) : 0.0f;
        this.qMedia.setText("Media " + Math.round(Tema.convertirVelocidad(this, f2)));
        if (Tema.esEv(this)) {
            /* P1 (A1): OBD real → estimación por ancla ("~") → "--". Nunca demo. */
            EstadoBateriaEv bat = EstadoBateriaEv.obtener(this, Tema.prefs(this).getFloat(Tema.K_DIST_TOTAL, 0.0f) + (this.distanciaM - this.distanciaGuardadaM));
            TextView textView = this.lblEnergia;
            if (textView != null) {
                textView.setText("Batería");
            }
            if (Float.isNaN(bat.pct)) {
                /* v196: sin ancla no se inventa nada, pero sí se recuerda lo
                   último que había cuando se paró, marcado como guardado. */
                MemoriaEnergia.Recuerdo rec = recuerdoEnergiaValido();
                if (rec != null) {
                    this.valAutonomia.setText(rec.textoKm(this));
                    this.valCombustible.setText(rec.textoPct());
                } else {
                    this.valAutonomia.setText("--");
                    this.valCombustible.setText("-- %");
                }
            } else {
                this.valCombustible.setText((bat.estimada ? "~" : "") + Math.round(bat.pct) + " %");
                float kmAutonomia = EstadoBateriaEv.autonomiaKm(this, bat.pct);
                if (Tema.usarMph(this)) {
                    this.valAutonomia.setText(Math.round(kmAutonomia * 0.621371f) + " mi");
                } else {
                    this.valAutonomia.setText(Math.round(kmAutonomia) + " km");
                }
            }
            registrarMuestraSoc(bat.pct);
        } else if (Float.isNaN(obdManager.combustiblePct)) {
            this.valAutonomia.setText("--");
            this.valCombustible.setText("-- %");
            TextView textView0 = this.lblEnergia;
            if (textView0 != null) {
                textView0.setText("Combustible");
            }
        } else {
            int i2 = Tema.prefs(this).getInt(Tema.K_DEPOSITO, 50);
            float fConsumoMedioLitros100 = Tema.consumoMedioLitros100(this);
            if (fConsumoMedioLitros100 <= 0.0f) {
                fConsumoMedioLitros100 = 7.0f;
            }
            double d = (obdManager.combustiblePct * i2) / fConsumoMedioLitros100;
            if (Tema.usarMph(this)) {
                this.valAutonomia.setText(Math.round(d * 0.621371d) + " mi");
            } else {
                this.valAutonomia.setText(Math.round(d) + " km");
            }
            TextView textView2 = this.lblEnergia;
            if (textView2 != null) {
                textView2.setText("Combustible");
            }
            this.valCombustible.setText(Math.round(obdManager.combustiblePct) + " %");
        }
        this.valVoltaje.setText(Float.isNaN(obdManager.voltaje) ? "-- V" : String.format(this.es, "%.1f V", Float.valueOf(obdManager.voltaje)));
        /* v195: latido honesto — dice si los datos están entrando ahora mismo,
           cuánto hace de la última lectura y si está en modo demo. */
        pintarLatidoDatos();
        /* v176: el cuadro pequeño se refresca con cada vuelta de datos. */
        publicarFichaGps();
        /* v131: si no hay ningún dato, la fila de autonomía/batería no se enseña:
           así la tarjeta no queda con hueco vacío debajo del velocímetro. */
        ajustarFilaDatosTarjeta();
        alimentarAlasGauge();
        String[] strArr = {"DI", "DD", "TI", "TD"};
        int i3 = 0;
        for (int i4 = 4; i3 < i4; i4 = 4) {
            float f3 = obdManager.presionBar[i3];
            this.ruedas[i3].setText(Float.isNaN(f3) ? strArr[i3] + " -- bar" : String.format(this.es, "%s %.1f bar", strArr[i3], Float.valueOf(f3)));
            i3++;
        }
        /* P1 (A4): la fila de neumáticos solo se muestra con presión real (no demo). */
        View filaRuedas = findViewById(R.id.fila_ruedas);
        if (filaRuedas != null) {
            int visRuedas = (this.compacto3742 || !hayNeumaticosReales()) ? 8 : 0;
            if (filaRuedas.getVisibility() != visRuedas) {
                filaRuedas.setVisibility(visRuedas);
            }
        }
        comprobar0100(this.velocidadActualKmh);
        comprobarLimite(this.velocidadActualKmh);
        if (this.gaugeRpm != null) {
            if (Float.isNaN(obdManager.rpm)) {
                this.gaugeRpm.setValor(0.0f);
                this.gaugeRpm.setValorTexto("--");
            } else {
                this.gaugeRpm.setValor(obdManager.rpm / 1000.0f);
            }
        }
        if (this.gaugeTemp != null) {
            boolean z3 = Tema.prefs(this).getBoolean(Tema.K_TEMP_F, false);
            this.gaugeTemp.setRango(z3 ? 32.0f : 0.0f, z3 ? 266.0f : 130.0f, z3 ? 230.0f : 110.0f);
            this.gaugeTemp.setEtiqueta("Refrigerante", z3 ? "°F" : "°C", 0);
            if (Float.isNaN(obdManager.refrigeranteC)) {
                this.gaugeTemp.setValor(z3 ? 32.0f : 0.0f);
                this.gaugeTemp.setValorTexto("--");
            } else {
                this.gaugeTemp.setValor(z3 ? ((obdManager.refrigeranteC * 9.0f) / 5.0f) + 32.0f : obdManager.refrigeranteC);
            }
        }
        ponerTexto("w_voltaje", Float.isNaN(obdManager.voltaje) ? "-- V" : String.format(this.es, "%.1f V", Float.valueOf(obdManager.voltaje)));
        if (Tema.esEv(this)) {
            /* P1 (A2): fuera carga/mariposa/MAP/MAF/admisión en eléctrico. */
            EstadoBateriaEv batW = EstadoBateriaEv.obtener(this, Tema.prefs(this).getFloat(Tema.K_DIST_TOTAL, 0.0f) + (this.distanciaM - this.distanciaGuardadaM));
            String txtBat = Float.isNaN(batW.pct) ? "—" : (batW.estimada ? "~" : "") + Math.round(batW.pct) + " %";
            float kmW = EstadoBateriaEv.autonomiaKm(this, batW.pct);
            String txtAut = Float.isNaN(kmW) ? "—" : (Tema.usarMph(this) ? Math.round(kmW * 0.621371f) + " mi" : Math.round(kmW) + " km");
            ponerTexto("w_motor", "Batería: " + txtBat + "  ·  Autonomía: " + txtAut + "\nCapacidad: " + String.format(this.es, "%.1f kWh", Float.valueOf(Tema.capacidadEvKwh(this))) + "  ·  Ref.: " + Math.round(Tema.consumoEvWhKm(this)) + " Wh/km");
        } else {
            ponerTexto("w_motor", "Carga: " + entero(obdManager.cargaPct, " %") + "  ·  Mariposa: " + entero(obdManager.mariposaPct, " %") + "\nMAP: " + entero(obdManager.mapKpa, " kPa") + "  ·  MAF: " + entero(obdManager.mafGs, " g/s") + "\nAdmisión: " + (Float.isNaN(obdManager.admisionC) ? "—" : Tema.fmtTemperatura(this, obdManager.admisionC)) + "  ·  Combustible: " + entero(obdManager.combustiblePct, " %"));
        }
        String strConstruirResumenViaje = construirResumenViaje(f2);
        ponerTexto("w_viaje", strConstruirResumenViaje);
        if (this.pagina == 2) {
            this.viajeStats.setText(strConstruirResumenViaje.replace("\n", "   ·   "));
            this.grafica.setDatos(this.muestras, Tema.colorAcento(this), this.claro);
            pintarRangoViaje();
        }
        pintarEnergia();
        if (this.textos.containsKey("w_gps")) {
            Location location = this.ultimaUbicacion;
            if (location == null) {
                ponerTexto("w_gps", "Sin señal GPS");
            } else {
                ponerTexto("w_gps", String.format(this.es, "Altitud: %s\nPrecisión: %s\n%.5f, %.5f", location.hasAltitude() ? String.format(this.es, "%.0f m", Double.valueOf(this.ultimaUbicacion.getAltitude())) : "—", this.ultimaUbicacion.hasAccuracy() ? String.format(this.es, "±%.0f m", Float.valueOf(this.ultimaUbicacion.getAccuracy())) : "—", Double.valueOf(this.ultimaUbicacion.getLatitude()), Double.valueOf(this.ultimaUbicacion.getLongitude())));
            }
        }
        if (this.textos.containsKey("w_brujula")) {
            Location location2 = this.ultimaUbicacion;
            if (location2 != null && location2.hasBearing() && this.velocidadGpsKmh > 3.0f) {
                float bearing = this.ultimaUbicacion.getBearing();
                z = true;
                ponerTexto("w_brujula", new String[]{"N", "NE", "E", "SE", "S", "SO", "O", "NO"}[Math.round(bearing / 45.0f) % 8] + " · " + Math.round(bearing) + "°");
            } else {
                z = true;
                ponerTexto("w_brujula", "—");
            }
        } else {
            z = true;
        }
        if (this.textos.containsKey("w_limite")) {
            float f4 = Tema.prefs(this).getInt(Tema.K_LIMITE, 120);
            ponerTexto("w_limite", String.valueOf(Math.round(Tema.convertirVelocidad(this, f4))));
            TextView textView3 = this.textos.get("w_limite_estado");
            boolean z4 = this.velocidadActualKmh > f4 ? z : false;
            ponerTexto("w_limite_estado", z4 ? "¡Por encima del límite!" : Tema.unidadVelocidad(this));
            if (textView3 != null) {
                textView3.setTextColor(z4 ? -495247 : this.cSec);
            }
            TextView textView4 = this.textos.get("w_limite");
            if (textView4 != null) {
                textView4.setTextColor(z4 ? -495247 : Tema.colorAcento(this));
            }
        }
    }

    /**
     * v187: la tarjeta de energía da datos reales, pero necesita una referencia.
     * Con OBD (PID 015B) el SOC es del coche; sin OBD, Nebulosa estima descontando
     * los km recorridos con la capacidad y el consumo configurados. Este diálogo
     * sirve para decirle el porcentaje real que marca el coche (ancla) y para
     * meter a mano el consumo medio si no hay OBD.
     */
    private void dialogoEnergia() {
        LinearLayout cajaDialogo = new LinearLayout(this);
        cajaDialogo.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        cajaDialogo.setPadding(pad, pad, pad, pad);

        ObdManager obd = ObdManager.get();
        boolean hayObd = obd.conectado && !obd.demo && !Float.isNaN(obd.bateriaEvPct);
        EstadoBateriaEv bat = EstadoBateriaEv.obtener(this,
                Tema.prefs(this).getFloat(Tema.K_DIST_TOTAL, 0.0f) + (this.distanciaM - this.distanciaGuardadaM));
        TextView estado = new TextView(this);
        estado.setText(hayObd
                ? "OBD conectado: el porcentaje se lee del coche (PID 015B). La autonomía se calcula con la capacidad y el consumo configurados."
                : (Float.isNaN(bat.pct)
                    ? "Sin OBD y sin referencia: escribe el porcentaje que marca el coche y Nebulosa descontará lo que conduzcas."
                    : "Estimado a partir de tu última referencia (" + Math.round(bat.pct) + " % ahora). Escribe el porcentaje real del coche para recalibrar."));
        MemoriaEnergia.Recuerdo guardado = MemoriaEnergia.leer(this);
        if (guardado != null && guardado.valido()) {
            estado.append("\n\nGuardado " + guardado.antiguedad() + ": " + guardado.textoKm(this)
                    + " · " + guardado.textoPct() + ". Se recupera al arrancar si no hay dato nuevo.");
        }
        estado.setTextColor(0xFF9FB0C4);
        estado.setTextSize(13.0f);
        cajaDialogo.addView(estado);

        TextView etSocTxt = new TextView(this);
        etSocTxt.setText("Porcentaje que marca el coche");
        etSocTxt.setTextSize(13.0f);
        cajaDialogo.addView(etSocTxt);
        final EditText etSoc = new EditText(this);
        etSoc.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        etSoc.setHint("p. ej. 68");
        cajaDialogo.addView(etSoc);

        TextView etKmTxt = new TextView(this);
        etKmTxt.setText("Kilómetros que marca el coche (opcional)");
        etKmTxt.setTextSize(13.0f);
        cajaDialogo.addView(etKmTxt);
        final EditText etKm = new EditText(this);
        etKm.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        etKm.setHint("p. ej. 312");
        cajaDialogo.addView(etKm);

        TextView etConsumoTxt = new TextView(this);
        etConsumoTxt.setText("Consumo medio (kWh/100 km)");
        etConsumoTxt.setTextSize(13.0f);
        cajaDialogo.addView(etConsumoTxt);
        final EditText etConsumo = new EditText(this);
        etConsumo.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        etConsumo.setText(String.format(this.es, "%.1f", Tema.consumoEvWhKm(this) / 100.0f));
        cajaDialogo.addView(etConsumo);

        TextView capTxt = new TextView(this);
        capTxt.setText("Batería útil: " + String.format(this.es, "%.1f kWh", Tema.capacidadEvKwh(this))
                + "  ·  cámbiala en el planificador de rutas EV.");
        capTxt.setTextColor(0xFF9FB0C4);
        capTxt.setTextSize(11.5f);
        cajaDialogo.addView(capTxt);

        /* v197: reset pedido por el usuario. Borra el dato guardado y la
           referencia, y vuelve a «—» para meterlo de nuevo desde cero. */
        final AlertDialog[] holder = new AlertDialog[1];
        TextView btnCero = new TextView(this);
        btnCero.setText("⟲  Empezar de cero (borrar el dato guardado)");
        btnCero.setTextSize(13.0f);
        btnCero.setTextColor(0xFFFF8A8A);
        btnCero.setPadding(0, dp(14), 0, dp(2));
        btnCero.setClickable(true);
        btnCero.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmarEmpezarDeCero(holder[0]);
            }
        });
        cajaDialogo.addView(btnCero);

        AlertDialog dialogoEnergiaAbierto = new AlertDialog.Builder(this)
                .setTitle("Batería y autonomía")
                .setView(cajaDialogo)
                .setPositiveButton("Guardar", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogo, int boton) {
                        String soc = etSoc.getText() == null ? "" : etSoc.getText().toString().trim().replace(',', '.');
                        if (soc.length() > 0) {
                            try {
                                EstadoBateriaEv.fijarAncla(MainActivity.this, Float.parseFloat(soc));
                            } catch (NumberFormatException ignorado) {
                                Toast.makeText(MainActivity.this, "Porcentaje no válido", Toast.LENGTH_SHORT).show();
                            }
                        }
                        String consumo = etConsumo.getText() == null ? "" : etConsumo.getText().toString().trim().replace(',', '.');
                        if (consumo.length() > 0) {
                            try {
                                float kwh100 = Float.parseFloat(consumo);
                                if (kwh100 >= 5.0f && kwh100 <= 45.0f) {
                                    Tema.prefs(MainActivity.this).edit()
                                            .putFloat(Tema.K_EV_CONSUMO, kwh100 * 100.0f).apply();
                                }
                            } catch (NumberFormatException ignorado) {
                                // se queda el consumo anterior
                            }
                        }
                        String km = etKm.getText() == null ? "" : etKm.getText().toString().trim().replace(',', '.');
                        float kmManual = Float.NaN;
                        if (km.length() > 0) {
                            try {
                                kmManual = Float.parseFloat(km);
                            } catch (NumberFormatException ignorado) {
                                kmManual = Float.NaN;
                            }
                        }
                        float kmTot = Tema.prefs(MainActivity.this).getFloat(Tema.K_DIST_TOTAL, 0.0f);
                        EstadoBateriaEv batAhora = EstadoBateriaEv.obtener(MainActivity.this, kmTot);
                        float pctApunte = batAhora.pct;
                        float kmApunte = Float.isNaN(kmManual) ? EstadoBateriaEv.autonomiaKm(MainActivity.this, pctApunte) : kmManual;
                        /* v196: el apunte se escribe ya, con el dato recién metido. */
                        MemoriaEnergia.apuntar(MainActivity.this, kmApunte, pctApunte, batAhora.estimada, kmTot);
                        recuerdoEnergia = null;
                        Toast.makeText(MainActivity.this, "Guardado en el log de energía", Toast.LENGTH_SHORT).show();
                        pintarEnergia();
                        publicarFichaGps();
                        Toast.makeText(MainActivity.this, "Batería actualizada", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNeutralButton("Cargas", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogo, int boton) {
                        startActivity(new Intent(MainActivity.this, (Class<?>) RepostajesActivity.class));
                    }
                })
                .setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null)
                .create();
        holder[0] = dialogoEnergiaAbierto;
        dialogoEnergiaAbierto.show();
    }

    /**
     * v197: empieza de cero con la energía. Borra el log de apuntes y la
     * referencia manual (ancla), y deja la pantalla en «—» hasta que se meta
     * un dato nuevo. Pide confirmación porque no se puede deshacer.
     */
    private void confirmarEmpezarDeCero(final DialogInterface padre) {
        new AlertDialog.Builder(this)
                .setTitle("¿Empezar de cero?")
                .setMessage("Se borra el dato guardado (kilómetros y batería) y la referencia manual.\n\n"
                        + "La distancia total del coche y los viajes NO se tocan. "
                        + "Después tendrás que volver a escribir el porcentaje que marca el coche.")
                .setPositiveButton("Sí, borrar", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int boton) {
                        MemoriaEnergia.olvidar(MainActivity.this);
                        Tema.prefs(MainActivity.this).edit()
                                .remove(Tema.K_EV_SOC_ANCLA)
                                .remove(Tema.K_EV_SOC_ANCLA_M)
                                .remove(Tema.K_EV_SOC_ANCLA_TS)
                                .apply();
                        recuerdoEnergia = null;
                        if (padre != null) {
                            try {
                                padre.dismiss();
                            } catch (Throwable ignorado) {
                                // si ya estaba cerrado, nada
                            }
                        }
                        actualizarInterfaz();
                        pintarEnergia();
                        publicarFichaGps();
                        Toast.makeText(MainActivity.this, "Empezado de cero: escribe el % del coche", Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null)
                .show();
    }

    /** v184: vuelca batería, autonomía y costes de carga en la caja y el widget. */
    private void pintarEnergia() {
        if (this.widgetEnergia == null && this.widgetEnergiaCaja == null) {
            return;
        }
        float metrosTotales = Tema.prefs(this).getFloat(Tema.K_DIST_TOTAL, 0.0f)
                + (this.distanciaM - this.distanciaGuardadaM);
        EstadoBateriaEv bat = EstadoBateriaEv.obtener(this, metrosTotales);
        float autonomia = EstadoBateriaEv.autonomiaKm(this, bat.pct);
        /* v196: sin dato vivo, el widget enseña el último apunte guardado. */
        float socWidget = bat.pct;
        boolean estimadoWidget = bat.estimada;
        if (Float.isNaN(socWidget)) {
            MemoriaEnergia.Recuerdo rec = recuerdoEnergiaValido();
            if (rec != null && !Float.isNaN(rec.pct)) {
                socWidget = rec.pct;
                autonomia = rec.km;
                estimadoWidget = true;
            }
        }
        float ref = Tema.consumoEvWhKm(this);
        float obs = Tema.prefs(this).getFloat(Tema.K_EV_CALIB_OBS,
                Tema.prefs(this).getFloat(Tema.K_EV_CONSUMO_OBS, Float.NaN));
        double[] costes = costesDeCarga();
        boolean mph = Tema.usarMph(this);
        float viaje = consumoViajeWhKm();
        if (this.widgetEnergia != null) {
            this.widgetEnergia.setDatos(socWidget, estimadoWidget, autonomia, ref, obs, viaje,
                    costes[0], costes[1], costes[2] > 0.5d, mph);
        }
        if (this.widgetEnergiaCaja != null) {
            this.widgetEnergiaCaja.setDatos(socWidget, estimadoWidget, autonomia, ref, obs, viaje,
                    costes[0], costes[1], costes[2] > 0.5d, mph);
        }
    }

    /** Coste de la última carga y del mes: {última, mes, número de registros}. */
    private double[] costesDeCarga() {
        double ultima = 0.0d;
        double mes = 0.0d;
        double cuantas = 0.0d;
        String regs = Tema.prefs(this).getString(Tema.K_REPOSTAJES, "");
        if (regs == null || regs.isEmpty()) {
            return new double[]{0.0d, 0.0d, 0.0d};
        }
        Calendar calendario = Calendar.getInstance();
        int mesActual = calendario.get(Calendar.MONTH);
        int anyoActual = calendario.get(Calendar.YEAR);
        for (String linea : regs.split("\n")) {
            if (!linea.startsWith("E;")) {
                continue;
            }
            String[] partes = linea.split(";");
            if (partes.length < 6) {
                continue;
            }
            try {
                long millis = Long.parseLong(partes[1]);
                double coste = Double.parseDouble(partes[2]) * Double.parseDouble(partes[3]);
                cuantas += 1.0d;
                ultima = coste;
                calendario.setTimeInMillis(millis);
                if (calendario.get(Calendar.MONTH) == mesActual && calendario.get(Calendar.YEAR) == anyoActual) {
                    mes += coste;
                }
            } catch (NumberFormatException ignorado) {
                // registro corrupto: se salta
            }
        }
        return new double[]{ultima, mes, cuantas};
    }

    private String construirResumenViaje(float f) {
        float f2 = Tema.prefs(this).getFloat(Tema.K_DIST_TOTAL, 0.0f) + (this.distanciaM - this.distanciaGuardadaM);
        long j = Tema.prefs(this).getLong(Tema.K_RECORD_0100, -1L);
        StringBuilder sb = new StringBuilder("Distancia: ");
        sb.append(Tema.fmtDistancia(this, this.distanciaM)).append("\nEn marcha: ");
        sb.append(formatoTiempo(this.tiempoMovimientoMs)).append("\nMedia: ");
        sb.append(Tema.fmtVelocidad(this, f)).append("\n0–100: ");
        long j2 = this.ultimo0100Ms;
        sb.append(j2 > 0 ? String.format(this.es, "%.1f s", Float.valueOf(j2 / 1000.0f)) : "—");
        if (j > 0) {
            sb.append(String.format(this.es, "  (récord %.1f s)", Float.valueOf(j / 1000.0f)));
        }
        sb.append("\nTotal acumulado: ").append(Tema.fmtDistancia(this, f2));
        if (Tema.esEv(this)) {
            /* P1 (A7): consumo del viaje y de los últimos 5 km, o n/d. */
            float whKm = consumoViajeWhKm();
            float wh5 = consumoUltimos5kmWhKm();
            sb.append("\nConsumo: ").append(Float.isNaN(whKm) ? "n/d" : Math.round(whKm) + " Wh/km");
            sb.append("  ·  Últ. 5 km: ").append(Float.isNaN(wh5) ? "n/d" : Math.round(wh5) + " Wh/km");
        }
        return sb.toString();
    }

    private void pintarMarchas() {
        /* P1 (A5): indicador de marchas eliminado (no hay dato real). El contenedor
           se oculta en onCreate; aquí no se pinta nada. */
    }

    /* P1 (A4): ¿hay presión de neumáticos real (OBD conectado, no demo)? */
    private boolean hayNeumaticosReales() {
        ObdManager obd = ObdManager.get();
        if (!obd.conectado || obd.demo) {
            return false;
        }
        for (float f : obd.presionBar) {
            if (!Float.isNaN(f)) {
                return true;
            }
        }
        return false;
    }

    /* P1 (A7): registra SOC en vivo para el consumo del viaje y últimos 5 km. */
    private void registrarMuestraSoc(float pct) {
        if (Float.isNaN(pct)) {
            return;
        }
        if (Float.isNaN(this.socInicioViaje)) {
            this.socInicioViaje = pct;
        }
        long ahora = System.currentTimeMillis();
        if (ahora - this.ultimaMuestraSocMs < 2000L) {
            return;
        }
        this.ultimaMuestraSocMs = ahora;
        float mTotal = Tema.prefs(this).getFloat(Tema.K_DIST_TOTAL, 0.0f) + (this.distanciaM - this.distanciaGuardadaM);
        this.historialSoc.add(new float[]{mTotal, pct});
        while (!this.historialSoc.isEmpty() && mTotal - this.historialSoc.get(0)[0] > 6000.0f) {
            this.historialSoc.remove(0);
        }
        if (this.historialSoc.size() > 4000) {
            this.historialSoc.remove(0);
        }
    }

    private float consumoViajeWhKm() {
        if (!Tema.esEv(this) || Float.isNaN(this.socInicioViaje) || this.distanciaM < 500.0f) {
            return Float.NaN;
        }
        EstadoBateriaEv bat = EstadoBateriaEv.obtener(this, Tema.prefs(this).getFloat(Tema.K_DIST_TOTAL, 0.0f) + (this.distanciaM - this.distanciaGuardadaM));
        if (Float.isNaN(bat.pct)) {
            return Float.NaN;
        }
        float wh = ((this.socInicioViaje - bat.pct) / 100.0f) * Tema.capacidadEvKwh(this) * 1000.0f;
        if (wh < 0.0f) {
            return Float.NaN;
        }
        return wh / (this.distanciaM / 1000.0f);
    }

    private float consumoUltimos5kmWhKm() {
        if (this.historialSoc.size() < 2) {
            return Float.NaN;
        }
        float[] primera = this.historialSoc.get(0);
        float[] ultima = this.historialSoc.get(this.historialSoc.size() - 1);
        float m = ultima[0] - primera[0];
        if (m < 4500.0f) {
            return Float.NaN;
        }
        float wh = ((primera[1] - ultima[1]) / 100.0f) * Tema.capacidadEvKwh(this) * 1000.0f;
        if (wh < 0.0f) {
            return Float.NaN;
        }
        return wh / (m / 1000.0f);
    }

    private void ponerTexto(String str, String str2) {
        TextView textView = this.textos.get(str);
        if (textView != null) {
            textView.setText(str2);
        }
    }

    private String entero(float f, String str) {
        return Float.isNaN(f) ? "—" : Math.round(f) + str;
    }

    private String formatoTiempo(long j) {
        long j2 = j / 1000;
        long j3 = j2 / 3600;
        long j4 = (j2 % 3600) / 60;
        long j5 = j2 % 60;
        if (j3 > 0) {
            return String.format(this.es, "%d:%02d:%02d", Long.valueOf(j3), Long.valueOf(j4), Long.valueOf(j5));
        }
        return String.format(this.es, "%d:%02d", Long.valueOf(j4), Long.valueOf(j5));
    }

    private void comprobar0100(float f) {
        if (f < 2.0f) {
            this.estado0100 = 0;
            return;
        }
        int i = this.estado0100;
        if (i == 0) {
            this.estado0100 = 1;
            this.inicio0100 = SystemClock.elapsedRealtime();
        } else {
            if (i != 1 || f < 100.0f) {
                return;
            }
            this.ultimo0100Ms = SystemClock.elapsedRealtime() - this.inicio0100;
            this.estado0100 = 2;
            long j = Tema.prefs(this).getLong(Tema.K_RECORD_0100, -1L);
            if (j < 0 || this.ultimo0100Ms < j) {
                Tema.prefs(this).edit().putLong(Tema.K_RECORD_0100, this.ultimo0100Ms).apply();
            }
            Toast.makeText(this, String.format(this.es, "0–100: %.1f s", Float.valueOf(this.ultimo0100Ms / 1000.0f)), 0).show();
        }
    }

    private void comprobarLimite(float f) {
        SharedPreferences sharedPreferencesPrefs = Tema.prefs(this);
        int i = sharedPreferencesPrefs.getInt(Tema.K_LIMITE, 120);
        long jElapsedRealtime = SystemClock.elapsedRealtime();
        if (f <= i || !sharedPreferencesPrefs.getBoolean(Tema.K_AVISO, true) || jElapsedRealtime - this.ultimoAvisoMs <= 10000) {
            return;
        }
        this.ultimoAvisoMs = jElapsedRealtime;
        try {
            final ToneGenerator toneGenerator = new ToneGenerator(3, 80);
            toneGenerator.startTone(24, 250);
            Handler handler = this.handler;
            Objects.requireNonNull(toneGenerator);
            handler.postDelayed(new Runnable() { // from class: com.nebulosa.carlauncher.MainActivity.51
                @Override // java.lang.Runnable
                public final void run() {
                    toneGenerator.release();
                }
            }, 400L);
        } catch (Exception unused) {
        }
    }

    private void guardarViaje() {
        float f = this.distanciaM;
        if (f < 100.0f) {
            Toast.makeText(this, "Viaje demasiado corto para guardar", 0).show();
            return;
        }
        long j = this.tiempoMovimientoMs;
        String str = System.currentTimeMillis() + ";" + (this.distanciaM / 1000.0f) + ";" + this.tiempoMovimientoMs + ";" + this.maxKmh + ";" + (j > 0 ? (f / 1000.0f) / (j / 3600000.0f) : 0.0f) + ";" + this.ultimo0100Ms;
        /* P1 (A7): campos aditivos SOC inicio/fin (-1 si no hay dato). Los
           registros antiguos de 6 campos siguen siendo válidos. */
        float socFin = Tema.esEv(this) ? EstadoBateriaEv.obtener(this).pct : Float.NaN;
        str = str + ";" + (Float.isNaN(this.socInicioViaje) ? -1.0f : this.socInicioViaje) + ";" + (Float.isNaN(socFin) ? -1.0f : socFin);
        String string = Tema.prefs(this).getString(Tema.K_VIAJES, "");
        if (string != null && !string.isEmpty()) {
            str = string + "\n" + str;
        }
        Tema.prefs(this).edit().putString(Tema.K_VIAJES, str).apply();
        guardarDistanciaTotal();
        this.distanciaM = 0.0f;
        this.distanciaGuardadaM = 0.0f;
        this.maxKmh = 0.0f;
        this.tiempoMovimientoMs = 0L;
        this.muestras.clear();
        this.socInicioViaje = Float.NaN;
        this.historialSoc.clear();
        this.ultimo0100Ms = -1L;
        this.estado0100 = 0;
        this.ultimaUbicacion = null;
        actualizarInterfaz();
        Toast.makeText(this, "Viaje guardado ✔", 0).show();
    }

    /* v195: la app se quedaba «congelada»: cuando el adaptador OBD perdía el
       enlace, el bucle de lectura moría y los datos de autonomía, batería y
       voltaje se quedaban clavados en el último valor, sin que nada volviera a
       intentarlo hasta reiniciar. Este botón —y una vigilancia automática cada
       15 s— vuelve a enganchar el adaptador y repinta todo. */
    private void engancharDespertar() {
        View boton = findViewById(R.id.btn_despertar);
        if (boton == null) {
            return;
        }
        boton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                despertarNebulosa(true);
            }
        });
    }

    /** Reconecta el OBD si el enlace se cayó, refresca el GPS y repinta. */
    private void despertarNebulosa(boolean avisar) {
        ObdManager obd = ObdManager.get();
        boolean reconectado = false;
        try {
            /* Solo se reintenta si el adaptador está configurado y el enlace no
               está vivo: es la causa real del «frizz congelado». */
            boolean estabaCaido = !obd.conectado || obd.demo;
            if (estabaCaido && !obd.demo) {
                String mac = Tema.prefs(this).getString(Tema.K_OBD_MAC, "");
                if (mac != null && !mac.isEmpty()) {
                    intentarConexionAutomatica();
                    this.obdReconectado = true;
                    reconectado = true;
                }
            }
            if (!this.escuchando) {
                iniciarUbicacion();
            }
        } catch (Throwable ignorado) {
            // sin Bluetooth o sin permisos: se sigue repintando lo que haya
        }
        this.ultimoPintadoMs = SystemClock.elapsedRealtime();
        actualizarInterfaz();
        pintarEnergia();
        pintarEstadoObd();
        crearWidgets();
        cambiarPagina(this.pagina);
        actualizarFechaYBateria();
        if (avisar) {
            String texto = reconectado ? "Nebulosa despierta: reconectando datos"
                    : "Nebulosa despierta: pantalla y datos al día";
            Toast.makeText(this, texto, Toast.LENGTH_SHORT).show();
        }
    }

    /* v195: el «frizz congelado» se veía como datos parados sin avisar. Esta
       línea dice la verdad: cuánto hace de la última lectura y si el enlace
       está en modo demo o caído. */
    private void pintarLatidoDatos() {
        TextView tv = this.latidoDatos;
        if (tv == null) {
            return;
        }
        ObdManager obd = ObdManager.get();
        String texto;
        if (obd.demo) {
            texto = "datos de demo (no reales)";
            tv.setTextColor(0xFFE0A030);
        } else if (!obd.conectado) {
            MemoriaEnergia.Recuerdo rec = recuerdoEnergiaValido();
            texto = rec == null ? "sin OBD · pulsa Despertar"
                    : "guardado " + rec.antiguedad() + " · último valor";
            tv.setTextColor(0xFF8A9AAE);
        } else {
            long ms = SystemClock.elapsedRealtime() - this.ultimoPintadoMs;
            long s = Math.max(0L, ms / 1000L);
            if (s <= 3) {
                texto = "datos en vivo · ahora";
                tv.setTextColor(0xFF5AB4F0);
            } else {
                texto = "datos en vivo · hace " + s + " s";
                tv.setTextColor(s > 12 ? 0xFFE0A030 : 0xFF5AB4F0);
            }
        }
        if (!texto.contentEquals(tv.getText())) {
            tv.setText(texto);
        }
    }

    public void pintarEstadoObd() {
        ObdManager obdManager = ObdManager.get();
        /* P1 (A8): la demo se señaliza de forma visible y en color de aviso;
           los datos de demo nunca alimentan batería/autonomía (ver EstadoBateriaEv). */
        if (obdManager.demo) {
            this.obdEstado.setText("⚠ OBD · DEMO");
            this.obdEstado.setTextColor(-23296);
        } else if (this.obdReconectado) {
            /* v195: se ha tenido que reconectar desde el botón Despertar. */
            this.obdEstado.setText("OBD: reconectado");
            this.obdEstado.setTextColor(-14506651);
        } else {
            this.obdEstado.setText("OBD: " + obdManager.estado);
            this.obdEstado.setTextColor(obdManager.conectado ? -14506651 : this.cSec);
        }
    }

    public void actualizarFechaYBateria() {
        String str = new SimpleDateFormat("EEEE, d 'de' MMMM", this.es).format(new Date());
        if (!str.isEmpty()) {
            str = Character.toUpperCase(str.charAt(0)) + str.substring(1);
        }
        ponerTexto("w_fecha", str);
        Intent intentRegisterReceiver = registerReceiver(null, new IntentFilter("android.intent.action.BATTERY_CHANGED"));
        if (intentRegisterReceiver != null) {
            int intExtra = intentRegisterReceiver.getIntExtra("level", -1);
            int intExtra2 = intentRegisterReceiver.getIntExtra("scale", -1);
            if (intExtra < 0 || intExtra2 <= 0) {
                return;
            }
            this.bateriaTxt.setText("Bat. " + ((intExtra * 100) / intExtra2) + " %");
        }
    }

    private void alTocarMusica() {
        if (!ServicioMusica.activo) {
            new AlertDialog.Builder(this).setTitle("«Ahora suena»").setMessage("Para mostrar la canción, la carátula y el progreso, Android pide que actives Nebulosa en «Acceso a notificaciones». Nebulosa solo lee las sesiones de música; no guarda ni envía nada.").setPositiveButton("Activar", new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.52
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    MainActivity.this.m25lambda$alTocarMusica$38$comnebulosacarlauncherMainActivity(dialogInterface, i);
                }
            }).setNegativeButton("Ahora no", (DialogInterface.OnClickListener) null).show();
        } else {
            abrirMusica();
        }
    }

    void m25lambda$alTocarMusica$38$comnebulosacarlauncherMainActivity(DialogInterface dialogInterface, int i) {
        try {
            startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
        } catch (ActivityNotFoundException unused) {
            Toast.makeText(this, "Abre Ajustes → Notificaciones → Acceso", 1).show();
        }
    }

    public void actualizarMusica() {
        pintarIconoMedia(this.mPrev, android.R.drawable.ic_media_previous);
        pintarIconoMedia(this.mPlay, android.R.drawable.ic_media_play);
        pintarIconoMedia(this.mPause, android.R.drawable.ic_media_pause);
        pintarIconoMedia(this.mNext, android.R.drawable.ic_media_next);
        TextView textView = this.textos.get("w_musica");
        /* v148: cada segundo se apunta lo que suena, para la pantalla de Música. */
        if (ServicioMusica.haySesion) {
            HistorialMusica.anotar(this, ServicioMusica.titulo, ServicioMusica.artista,
                    ServicioMusica.paquete);
        }
        if (ServicioMusica.activo && ServicioMusica.haySesion) {
            this.mPrev.setAlpha(ServicioMusica.puedeAnterior() ? 1.0f : 0.62f);
            this.mNext.setAlpha(ServicioMusica.puedeSiguiente() ? 1.0f : 0.62f);
            this.mPlay.setAlpha(ServicioMusica.sonando ? 0.62f : 1.0f);
            this.mPause.setAlpha(ServicioMusica.sonando ? 1.0f : 0.62f);
            String str = "Sin título";
            if (textView != null) {
                textView.setText((ServicioMusica.titulo.isEmpty() ? "Sin título" : ServicioMusica.titulo) + (ServicioMusica.artista.isEmpty() ? "" : "\n" + ServicioMusica.artista));
            }
            TextView textView2 = this.musTitulo;
            if (!ServicioMusica.titulo.isEmpty()) {
                str = ServicioMusica.titulo;
            }
            textView2.setText(str);
            this.musArtista.setText(ServicioMusica.artista);
            if (ServicioMusica.caratula != null) {
                this.musArte.setImageBitmap(ServicioMusica.caratula);
                this.musArte.clearColorFilter();
                this.musArte.setPadding(0, 0, 0, 0);
                this.musArte.setScaleType(ImageView.ScaleType.CENTER_CROP);
            } else {
                iconoMusicaDefecto();
            }
            long j = ServicioMusica.duracionMs;
            long jPosicionActualMs = ServicioMusica.posicionActualMs();
            this.musProgreso.setProgress(j > 0 ? (int) ((100 * jPosicionActualMs) / j) : 0);
            this.musTIzq.setText(minutosSegundos(jPosicionActualMs));
            this.musTDer.setText(j > 0 ? minutosSegundos(j) : "--:--");
            return;
        }
        this.mPrev.setAlpha(0.55f);
        this.mNext.setAlpha(0.55f);
        this.mPlay.setAlpha(0.75f);
        this.mPause.setAlpha(0.55f);
        String str2 = "Nada en reproducción";
        if (textView != null) {
            textView.setText("Nada en reproducción");
        }
        this.musTitulo.setText("Música");
        TextView textView3 = this.musArtista;
        if (!ServicioMusica.activo) {
            str2 = "Toca para activar «Ahora suena»";
        }
        textView3.setText(str2);
        iconoMusicaDefecto();
        this.musProgreso.setProgress(0);
        this.musTIzq.setText("0:00");
        this.musTDer.setText("0:00");
        pintarIconoMedia(this.mPlay, android.R.drawable.ic_media_play);
        pintarIconoMedia(this.mPause, android.R.drawable.ic_media_pause);
    }

    private void iconoMusicaDefecto() {
        this.musArte.setImageResource(android.R.drawable.ic_media_play);
        this.musArte.setColorFilter(-1);
        this.musArte.setPadding(dp(14), dp(14), dp(14), dp(14));
        this.musArte.setScaleType(ImageView.ScaleType.FIT_CENTER);
    }

    private String minutosSegundos(long j) {
        long jMax = Math.max(0L, j / 1000);
        return String.format(this.es, "%d:%02d", Long.valueOf(jMax / 60), Long.valueOf(jMax % 60));
    }

    private void pintarIconoMedia(ImageView imageView, int i) {
        imageView.setImageResource(i);
        imageView.setColorFilter(-1);
    }

    private boolean tienePermisoUbicacion() {
        return checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") == 0 || checkSelfPermission("android.permission.ACCESS_COARSE_LOCATION") == 0;
    }

    @Override // android.app.Activity
    public void onRequestPermissionsResult(int i, String[] strArr, int[] iArr) {
        super.onRequestPermissionsResult(i, strArr, iArr);
        if (i == REQ_UBICACION) {
            if (tienePermisoUbicacion()) {
                iniciarUbicacion();
                return;
            } else {
                Toast.makeText(this, "Sin permiso de ubicación no hay velocímetro GPS ni viaje.", 1).show();
                return;
            }
        }
        if (i == 4318) {
            Telefono.alRecibirPermisos(this);
            return;
        }
        if (i == 4317) {
            if (LlamadasTelegram.tienePermisosDirecto(this)) {
                LlamadasTelegram.fijarDirecto(this, true);
                Toast.makeText(this, "Modo directo de Telegram activado. Haz la primera prueba con el coche parado.", 1).show();
            } else {
                LlamadasTelegram.fijarDirecto(this, false);
                Toast.makeText(this, "Faltan permisos del modo directo; Telegram seguirá pidiendo confirmación.", 1).show();
            }
            crearWidgets();
        }
    }

    private void registrarGnss() {
        if (this.locationManager != null && this.gnssCallback == null && tienePermisoUbicacion()) {
            try {
                C0001AnonymousClass6 c0001AnonymousClass6 = new C0001AnonymousClass6();
                this.gnssCallback = c0001AnonymousClass6;
                this.locationManager.registerGnssStatusCallback(c0001AnonymousClass6);
            } catch (Exception unused) {
                this.gnssCallback = null;
            }
        }
    }

    class C0001AnonymousClass6 extends GnssStatus.Callback {
        C0001AnonymousClass6() {
        }

        @Override // android.location.GnssStatus.Callback
        public void onSatelliteStatusChanged(GnssStatus gnssStatus) {
            int i = 0;
            for (int i2 = 0; i2 < gnssStatus.getSatelliteCount(); i2++) {
                if (gnssStatus.usedInFix(i2)) {
                    i++;
                }
            }
            MainActivity.this.satelitesUsados = i;
            MainActivity.this.runOnUiThread(new Runnable() { // from class: com.nebulosa.carlauncher.MainActivity.C0001AnonymousClass6.1
                @Override // java.lang.Runnable
                public final void run() {
                    C0001AnonymousClass6.this.m67x55aa2284();
                }
            });
        }

        void m67x55aa2284() {
            if (ObdManager.get().conectado) {
                return;
            }
            MainActivity.this.actualizarInterfaz();
        }

        @Override // android.location.GnssStatus.Callback
        public void onStopped() {
            MainActivity.this.satelitesUsados = 0;
        }
    }

    private void desregistrarGnss() {
        GnssStatus.Callback callback;
        LocationManager locationManager = this.locationManager;
        if (locationManager == null || (callback = this.gnssCallback) == null) {
            return;
        }
        try {
            locationManager.unregisterGnssStatusCallback(callback);
        } catch (Exception unused) {
        }
        this.gnssCallback = null;
    }

    /* P3 (C3): el GPS solo va rápido (250 ms) cuando la pantalla de conducción
       está visible y el coche se mueve. En la pantalla principal o con el coche
       parado se baja a 1000 ms / 5 m para ahorrar CPU/batería. El listener solo
       se re-registra cuando cambia el contexto, no en cada muestra. */
    private void ajustarRitmoGps() {
        if (this.locationManager == null || !this.escuchando || !tienePermisoUbicacion()) {
            return;
        }
        boolean conduccionVisible = this.pantallaConduccion379 != null && this.pantallaConduccion379.getVisibility() == 0;
        boolean deseadoRapido = conduccionVisible && this.velocidadActualKmh > 1.5f;
        if (deseadoRapido == this.gpsRapidoActivo) {
            return;
        }
        this.gpsRapidoActivo = deseadoRapido;
        try {
            this.locationManager.removeUpdates(this.listenerUbicacion);
        } catch (Exception unused) {
        }
        long minTiempo = deseadoRapido ? 250L : 1000L;
        float minDistancia = deseadoRapido ? 0.0f : 5.0f;
        boolean ok = false;
        try {
            this.locationManager.requestLocationUpdates("gps", minTiempo, minDistancia, this.listenerUbicacion);
            ok = true;
        } catch (Exception unused2) {
        }
        try {
            this.locationManager.requestLocationUpdates("network", 5000L, 10.0f, this.listenerUbicacion);
            ok = true;
        } catch (Exception unused3) {
        }
        this.escuchando = ok;
    }

    private void iniciarUbicacion() {
        boolean z;
        boolean z2;
        Location lastKnownLocation;
        if (this.escuchando || this.locationManager == null || !tienePermisoUbicacion()) {
            return;
        }
        try {
            this.locationManager.requestLocationUpdates("gps", 250L, 0.0f, this.listenerUbicacion);
            z = true;
        } catch (Exception unused) {
            z = false;
        }
        try {
            this.locationManager.requestLocationUpdates("network", 5000L, 10.0f, this.listenerUbicacion);
            z2 = true;
        } catch (Exception unused2) {
            z2 = false;
        }
        this.escuchando = z || z2;
        /* P3 (C3): iniciarUbicacion registra siempre a 250 ms; ajustarRitmoGps
           lo bajará a 1000 ms si el contexto no necesita ritmo rápido. */
        this.gpsRapidoActivo = true;
        try {
            lastKnownLocation = this.locationManager.getLastKnownLocation("gps");
        } catch (Exception unused3) {
            lastKnownLocation = null;
        }
        if (lastKnownLocation == null) {
            try {
                lastKnownLocation = this.locationManager.getLastKnownLocation("network");
            } catch (Exception unused4) {
            }
        }
        if (lastKnownLocation != null && this.ultimaUbicacion == null) {
            long jCurrentTimeMillis = System.currentTimeMillis() - lastKnownLocation.getTime();
            if (jCurrentTimeMillis >= -5000 && jCurrentTimeMillis < 120000) {
                this.ultimaUbicacion = lastKnownLocation;
                if (jCurrentTimeMillis >= 0 && jCurrentTimeMillis < 10000 && lastKnownLocation.hasSpeed()) {
                    float speed = lastKnownLocation.getSpeed() * 3.6f;
                    this.velocidadGpsCrudaKmh = speed;
                    this.velocidadGpsKmh = speed;
                    this.velocidadFiltradaKmh = speed;
                    if ("gps".equals(lastKnownLocation.getProvider())) {
                        this.ultimoFixGpsMs = SystemClock.elapsedRealtime();
                    }
                } else {
                    this.velocidadGpsCrudaKmh = 0.0f;
                    this.velocidadGpsKmh = 0.0f;
                    this.velocidadFiltradaKmh = 0.0f;
                }
            }
        }
        registrarGnss();
    }

    /* v195: vigilancia del enlace de datos. Si el OBD está conectado pero lleva
       más de 20 s sin entregar una lectura (el socket vivo pero mudo, que es
       justo cuando la autonomía se queda helada), se vuelve a enganchar. */
    private void vigilarDatos() {
        ObdManager obd = ObdManager.get();
        long ahora = SystemClock.elapsedRealtime();
        if (obd.demo) {
            this.ultimoPintadoMs = ahora;
            return;
        }
        /* v196: cada 5 min se deja apuntado el estado, por si el coche corta la
           corriente de golpe sin pasar por onStop. */
        if (ahora - this.ultimoApunteMs > 300000L) {
            this.ultimoApunteMs = ahora;
            apuntarMemoriaEnergia(Tema.prefs(this).getFloat(Tema.K_DIST_TOTAL, 0.0f)
                    + (this.distanciaM - this.distanciaGuardadaM));
        }
        boolean enlaceMuerto = obd.conectado && ahora - this.ultimoPintadoMs > 20000L;
        boolean enlaceCaido = !obd.conectado && ahora - this.ultimoPintadoMs > 60000L;
        if (enlaceMuerto || enlaceCaido) {
            despertarNebulosa(false);
        }
    }

    private void intentarConexionAutomatica() {
        BluetoothAdapter defaultAdapter;
        try {
            String string = Tema.prefs(this).getString(Tema.K_OBD_MAC, "");
            if (string != null && !string.isEmpty()) {
                if ((Build.VERSION.SDK_INT < 31 || checkSelfPermission("android.permission.BLUETOOTH_CONNECT") == 0) && (defaultAdapter = BluetoothAdapter.getDefaultAdapter()) != null && defaultAdapter.isEnabled()) {
                    ObdManager.get().conectar(defaultAdapter.getRemoteDevice(string));
                }
            }
        } catch (Exception unused) {
        }
    }

    /* v180: el hueco libre de la derecha (cabecera de ESTADO) es donde van los
       accesos directos: así la pantalla deja de estar vacía por la derecha y el
       cuadro se queda limpio. Se reconstruye al final de onCreate y de
       onActivityResult para no duplicar iconos. */
    private void montarPanelFavoritos() {
        /* v194: el hueco de favoritas es ahora la rejilla de accesos del centro. */
        this.favGridDer = null;
        this.panelFavDer = null;
        montarAccesosRapidos();
    }

    private void cargarFavoritos() {
        LinearLayout gridLayout = this.favGridDer;
        if (gridLayout == null) {
            return;
        }
        gridLayout.removeAllViews();
        List<String> listCargar = Favoritos.cargar(this);
        /* v128: hasta 6 accesos directos (antes 4). */
        List<String> visibles = listCargar.size() > 6 ? listCargar.subList(0, 6) : listCargar;
        this.favoritosCompactos = visibles.size() > 4;
        if (this.favHint != null) {
            this.favHint.setVisibility(listCargar.isEmpty() ? 0 : 8);
        }
        PackageManager packageManager = getPackageManager();
        int iColorAcento = Tema.colorAcento(this);
        for (final String str : visibles) {
            try {
                ApplicationInfo applicationInfo = packageManager.getApplicationInfo(str, 0);
                Drawable applicationIcon = packageManager.getApplicationIcon(str);
                final String string = packageManager.getApplicationLabel(applicationInfo).toString();
                LinearLayout linearLayoutCrearCeldaFavorita = crearCeldaFavorita(applicationIcon, string, false, iColorAcento);
                linearLayoutCrearCeldaFavorita.setContentDescription(string);
                linearLayoutCrearCeldaFavorita.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.53
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        MainActivity.this.m26lambda$cargarFavoritos$39$comnebulosacarlauncherMainActivity(str, view);
                    }
                });
                linearLayoutCrearCeldaFavorita.setOnLongClickListener(new View.OnLongClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.54
                    @Override // android.view.View.OnLongClickListener
                    public final boolean onLongClick(View view) {
                        return MainActivity.this.m27lambda$cargarFavoritos$40$comnebulosacarlauncherMainActivity(str, string, view);
                    }
                });
                anadirCeldaFavorito(linearLayoutCrearCeldaFavorita);
            } catch (PackageManager.NameNotFoundException unused) {
            }
        }
        if (visibles.size() < 6) {
            LinearLayout linearLayoutCrearCeldaFavorita2 = crearCeldaFavorita(getDrawable(android.R.drawable.ic_input_add), "Añadir", true, iColorAcento);
            linearLayoutCrearCeldaFavorita2.setContentDescription("Añadir aplicación favorita");
            linearLayoutCrearCeldaFavorita2.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.MainActivity.55
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m28lambda$cargarFavoritos$41$comnebulosacarlauncherMainActivity(view);
                }
            });
            anadirCeldaFavorito(linearLayoutCrearCeldaFavorita2);
        }
    }

    void m26lambda$cargarFavoritos$39$comnebulosacarlauncherMainActivity(String str, View view) {
        lanzarPaquete(new String[]{str}, "No se pudo abrir la app");
    }

    boolean m27lambda$cargarFavoritos$40$comnebulosacarlauncherMainActivity(String str, String str2, View view) {
        Favoritos.alternar(this, str);
        Toast.makeText(this, str2 + " quitada de favoritas", 0).show();
        cargarFavoritos();
        return true;
    }

    void m28lambda$cargarFavoritos$41$comnebulosacarlauncherMainActivity(View view) {
        Toast.makeText(this, "Mantén pulsada una app para fijarla aquí", 1).show();
        startActivity(new Intent(this, (Class<?>) AppsActivity.class));
    }

    /* v135: los accesos directos se rellenan de ARRIBA a ABAJO: tres iconos por
       columna y, al llenarse, se empieza otra columna a la derecha. */
    private void anadirCeldaFavorito(View celda) {
        LinearLayout grid = this.favGridDer;
        if (grid == null || celda == null) {
            return;
        }
        grid.setOrientation(LinearLayout.HORIZONTAL);
        int total = 0;
        for (int i = 0; i < grid.getChildCount(); i++) {
            View columna = grid.getChildAt(i);
            if (columna instanceof ViewGroup) {
                total += ((ViewGroup) columna).getChildCount();
            }
        }
        int columnaNecesaria = total / 3;
        LinearLayout columna;
        if (columnaNecesaria >= grid.getChildCount()) {
            columna = new LinearLayout(this);
            columna.setOrientation(LinearLayout.VERTICAL);
            columna.setGravity(1);
            grid.addView(columna, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        } else {
            columna = (LinearLayout) grid.getChildAt(columnaNecesaria);
        }
        columna.addView(celda);
    }

    private boolean favoritosCompactos;

    private LinearLayout crearCeldaFavorita(Drawable drawable, String str, boolean z, int i) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setClickable(true);
        linearLayout.setFocusable(true);
        linearLayout.setGravity(17);
        /* v205: los accesos van en un cuadro con su nombre debajo; el icono solo
           no se reconocía en el coche, así que ahora se lee. */
        linearLayout.setOrientation(1);
        linearLayout.setPadding(dp(2), dp(1), dp(2), dp(1));
        ImageView imageView = new ImageView(this);
        imageView.setLayoutParams(new LinearLayout.LayoutParams(dp(26), dp(26)));
        imageView.setImageDrawable(drawable);
        if (z) {
            imageView.setColorFilter(i);
        }
        linearLayout.addView(imageView);
        TextView nombre = new TextView(this);
        nombre.setText(str == null ? "" : recortarNombre(str));
        nombre.setTextSize(9.5f);
        nombre.setTextColor(z ? i : 0xFFDCE6F2);
        nombre.setGravity(17);
        nombre.setSingleLine(true);
        nombre.setEllipsize(android.text.TextUtils.TruncateAt.END);
        nombre.setPadding(dp(1), dp(2), dp(1), 0);
        linearLayout.addView(nombre, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        return linearLayout;
    }

    private void abrirRutaEv() {
        if (lanzarPaquete(new String[]{PAQUETE_ABRP}, null)) {
            return;
        }
        Toast.makeText(this, "ABRP no está instalado: abro el planificador de Nebulosa", 1).show();
        startActivity(new Intent(this, (Class<?>) RutaEvActivity.class));
    }

    private void elegirModoMapas() {
        int modo = Tema.prefs(this).getInt("nav_mapas_modo", 0);
        if (modo == 1) {
            abrirMapas();
            return;
        }
        if (modo == 2) {
            abrirNavegacionDividida();
            return;
        }
        if (modo == 3) {
            abrirMapas();
            return;
        }
        if (modo == 4) {
            abrirMapas();
            return;
        }
        LinearLayout raiz = new LinearLayout(this);
        raiz.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        raiz.setPadding(pad, pad, pad, pad);

        android.widget.Button propio = new android.widget.Button(this);
        propio.setText("1 · Abrir GPS del coche (Magic Earth, Maps…)");
        propio.setTextSize(18.0f);
        android.widget.Button elegir = new android.widget.Button(this);
        elegir.setText("Elegir la app de GPS del coche…");
        elegir.setTextSize(15.0f);
        final android.widget.CheckBox recordar = new android.widget.CheckBox(this);
        recordar.setText("Recordar elección");
        recordar.setTextSize(15.0f);

        raiz.addView(propio, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams lpElegir = new LinearLayout.LayoutParams(-1, -2);
        lpElegir.topMargin = dp(14);
        raiz.addView(elegir, lpElegir);
        LinearLayout.LayoutParams lpRecordar = new LinearLayout.LayoutParams(-1, -2);
        lpRecordar.topMargin = dp(10);
        raiz.addView(recordar, lpRecordar);

        final AlertDialog dlg = new AlertDialog.Builder(this).setTitle("Mapas").setView(raiz).create();
        propio.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (recordar.isChecked()) {
                    Tema.prefs(MainActivity.this).edit().putInt("nav_mapas_modo", 1).apply();
                }
                dlg.dismiss();
                abrirMapas();
            }
        });
        elegir.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                dlg.dismiss();
                elegirAppGps();
            }
        });
        dlg.show();
    }

    /* v93: lista las apps instaladas que saben navegar (incluida la del propio
       coche, p. ej. la de BYD) y la guarda como app de navegación de Nebulosa.
       Después la abre con el panel flotando encima. */
    private void elegirAppGps() {
        java.util.LinkedHashMap<String, String> paquetes = new java.util.LinkedHashMap<>();
        PackageManager pm = getPackageManager();
        try {
            Intent geo = new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q="));
            List<ResolveInfo> lista = pm.queryIntentActivities(geo, 0);
            if (lista != null) {
                for (ResolveInfo info : lista) {
                    if (info.activityInfo != null && info.activityInfo.packageName != null) {
                        paquetes.put(info.activityInfo.packageName, etiquetaDe(pm, info));
                    }
                }
            }
        } catch (Throwable unused) {
        }
        try {
            Intent mapas = new Intent(Intent.ACTION_MAIN);
            mapas.addCategory(Intent.CATEGORY_APP_MAPS);
            List<ResolveInfo> lista = pm.queryIntentActivities(mapas, 0);
            if (lista != null) {
                for (ResolveInfo info : lista) {
                    if (info.activityInfo != null && info.activityInfo.packageName != null) {
                        paquetes.put(info.activityInfo.packageName, etiquetaDe(pm, info));
                    }
                }
            }
        } catch (Throwable unused) {
        }
        for (String conocido : new String[]{"com.google.android.apps.maps", "com.Waze", "com.generalmagic.magicearth",
                "com.autonavi.amapauto", "com.baidu.BaiduMap", "net.osmand.plus"}) {
            try {
                if (paquetes.containsKey(conocido)) {
                    continue;
                }
                pm.getApplicationInfo(conocido, 0);
                paquetes.put(conocido, pm.getApplicationLabel(pm.getApplicationInfo(conocido, 0)).toString());
            } catch (Throwable unused) {
            }
        }
        if (paquetes.isEmpty()) {
            Toast.makeText(this, "No hay ninguna app de navegación instalada", 1).show();
            return;
        }
        final String[] valores = paquetes.keySet().toArray(new String[0]);
        String[] nombres = new String[valores.length];
        for (int i = 0; i < valores.length; i++) {
            String etiqueta = paquetes.get(valores[i]);
            nombres[i] = etiqueta == null || etiqueta.trim().isEmpty() ? valores[i] : etiqueta + "\n" + valores[i];
        }
        new AlertDialog.Builder(this)
                .setTitle("App de GPS del coche")
                .setItems(nombres, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int i) {
                        Tema.prefs(MainActivity.this).edit().putString(Tema.K_APP_NAV, valores[i]).apply();
                        Toast.makeText(MainActivity.this, "GPS de Nebulosa: " + valores[i], 0).show();
                        abrirGpsConPanel();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private static String etiquetaDe(PackageManager pm, ResolveInfo info) {
        try {
            CharSequence etiqueta = info.loadLabel(pm);
            if (etiqueta != null && etiqueta.length() > 0) {
                return etiqueta.toString();
            }
        } catch (Throwable unused) {
        }
        return info.activityInfo.packageName;
    }

    /* v102: el GPS real va SIEMPRE a pantalla completa con nuestro panel
       flotante encima. Antes se le pedía a Android una pantalla dividida y en
       muchos equipos el GPS acababa en una franja estrecha con su interfaz
       cortada (reportado con Magic Earth). El panel flotante no reajusta la app
       del coche: la deja entera y solo ocupa una columna a la izquierda. */
    private void abrirGpsConPanel() {
        try {
            /* Sin cortinilla izquierda: abre el GPS externo (Magic Earth,
               Google Maps, Waze…) a pantalla completa y ya está. */
            abrirMapas();
        } catch (Throwable t) {
            Toast.makeText(this, "No se pudo abrir el GPS del coche", 1).show();
        }
    }

    private void abrirGpsRealDividido() {
        try {
            if (SplitGps.abrirPanelDividido(this)) {
                return;
            }
        } catch (Throwable unused) {
        }
        Toast.makeText(this, "Este equipo no admite pantalla dividida: abro el GPS completo", 1).show();
        abrirMapas();
    }

    /* v87: si la vista dividida no se puede abrir (p. ej. el equipo no la
       admite), no se queda en negro ni en silencio: se abre el GPS completo. */
    private void abrirNavegacionDividida() {
        try {
            startActivity(new Intent(this, (Class<?>) NavegacionGeneralActivity.class));
        } catch (Throwable t) {
            Toast.makeText(this, "No se pudo abrir la vista dividida: abro el GPS a pantalla completa", 1).show();
            try {
                abrirMapas();
            } catch (Throwable unused) {
                Toast.makeText(this, "No se pudo abrir ninguna app de mapas", 1).show();
            }
        }
    }

    private void abrirMapas() {
        String string = Tema.prefs(this).getString(Tema.K_APP_NAV, "");
        if ((string == null || string.isEmpty() || !lanzarPaquete(new String[]{string}, null)) && !lanzarPaquete(new String[]{"com.google.android.apps.maps", "com.Waze"}, null)) {
            lanzar(new Intent("android.intent.action.VIEW", Uri.parse("geo:0,0?q=")), "No hay ninguna app de mapas instalada");
        }
    }

    private void abrirMusica() {
        /* v148: el botón Música abre la pantalla propia de Nebulosa, que además
           deja abrir la app externa si hace falta. */
        try {
            startActivity(new Intent(this, MusicaActivity.class));
            return;
        } catch (Throwable ignorado) {
            // si algo falla, se sigue con el comportamiento de siempre
        }
        String string = Tema.prefs(this).getString(Tema.K_APP_MUSICA, "");
        if ((string == null || string.isEmpty() || !lanzarPaquete(new String[]{string}, null)) && !lanzarPaquete(new String[]{PAQUETE_MELD, "com.spotify.music", "com.google.android.apps.youtube.music"}, null)) {
            Intent intent = new Intent("android.intent.action.MAIN");
            intent.addCategory("android.intent.category.APP_MUSIC");
            intent.addFlags(268435456);
            lanzar(intent, "No hay reproductor de música instalado");
        }
    }

    /**
     * v194: el hueco que dejó el velocímetro redondo se llena con accesos
     * directos a aplicaciones: 4 por fila y hasta 8. Se toman de las favoritas
     * si las hay; si no, se pone RadioVM y Waze ya enlazados.
     */
    /**
     * v201: devuelve el paquete de la app cuyo NOMBRE visible coincide con el
     * texto (ignorando mayúsculas). Es la forma fiable en estos coches, donde
     * el paquete instalado no es el de la tienda habitual.
     */
    private String paquetePorNombre(String buscado) {
        String objetivo = buscado.toLowerCase(Locale.ROOT).trim();
        if (objetivo.isEmpty()) {
            return null;
        }
        try {
            Intent intencion = new Intent(Intent.ACTION_MAIN);
            intencion.addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> lista = getPackageManager().queryIntentActivities(intencion, 0);
            String parcial = null;
            for (ResolveInfo ri : lista) {
                if (ri == null || ri.activityInfo == null) {
                    continue;
                }
                String nombre = String.valueOf(ri.loadLabel(getPackageManager())).toLowerCase(Locale.ROOT);
                String pkg = ri.activityInfo.packageName;
                if (pkg == null || pkg.equals(getPackageName())) {
                    continue;
                }
                if (nombre.equals(objetivo)) {
                    return pkg;
                }
                if (parcial == null && nombre.contains(objetivo)) {
                    parcial = pkg;
                }
            }
            return parcial;
        } catch (Throwable ignorado) {
            return null;
        }
    }

    private boolean instalada(String paquete) {
        try {
            getPackageManager().getApplicationInfo(paquete, 0);
            return true;
        } catch (Throwable ignorado) {
            return false;
        }
    }

    private void montarAccesosRapidos() {
        LinearLayout fila1 = (LinearLayout) findViewById(R.id.fila_accesos_1);
        LinearLayout fila2 = (LinearLayout) findViewById(R.id.fila_accesos_2);
        if (fila1 == null || fila2 == null) {
            return;
        }
        fila1.removeAllViews();
        fila2.removeAllViews();
        int acento = Tema.colorAcento(this);
        this.accesosPintados = 0;
        this.accesosSinPermiso = false;
        try {
            List<String> validas = new ArrayList<>();
            String radio = Tema.prefs(this).getString(Tema.K_APP_RADIO, "");
            if (radio != null && radio.length() > 0 && instalada(radio)) {
                validas.add(radio);
            }
            for (String p : new ArrayList<>(Favoritos.cargar(this))) {
                if (p != null && !p.isEmpty() && instalada(p) && !validas.contains(p)) {
                    validas.add(p);
                }
            }
            /* v205: seis huecos, tres arriba y tres abajo. Las apps que haya van
               primero; el resto de huecos se quedan con su número y un «+» para
               añadir, que es el sitio para las apps nuevas. */
            if (validas.isEmpty()) {
                validas.addAll(appsDelCoche(6));
                if (validas.size() > 6) {
                    validas = new ArrayList<>(validas.subList(0, 6));
                }
                if (validas.isEmpty()) {
                    this.accesosSinPermiso = true;
                }
            }
            for (int hueco = 0; hueco < 6; hueco++) {
                LinearLayout fila = hueco < 3 ? fila1 : fila2;
                LinearLayout celda;
                if (hueco < validas.size()) {
                    String paquete = validas.get(hueco);
                    Drawable icono;
                    String nombre;
                    try {
                        icono = getPackageManager().getApplicationIcon(paquete);
                        nombre = String.valueOf(getPackageManager()
                                .getApplicationInfo(paquete, 0).loadLabel(getPackageManager()));
                    } catch (Throwable ignorado) {
                        continue;
                    }
                    final String destino = paquete;
                    celda = crearCeldaFavorita(icono, nombre, false, acento);
                    celda.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            lanzarPaquete(new String[]{destino}, "No se pudo abrir la app");
                        }
                    });
                    celda.setOnLongClickListener(new View.OnLongClickListener() {
                        @Override
                        public boolean onLongClick(View v) {
                            m28lambda$cargarFavoritos$41$comnebulosacarlauncherMainActivity(v);
                            return true;
                        }
                    });
                    this.accesosPintados++;
                } else {
                    /* Hueco libre: se numera para que se vea que hay sitio. */
                    celda = crearCeldaFavorita(getDrawable(android.R.drawable.ic_input_add),
                            "+", true, acento);
                    celda.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            m28lambda$cargarFavoritos$41$comnebulosacarlauncherMainActivity(v);
                        }
                    });
                }
                /* v206: tamaño fijo, nunca 0dp con peso: con el contenedor sin
                   medir, las celdas salían invisibles (el fallo de v194-v198). */
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(48), dp(54));
                lp.setMargins(dp(2), dp(2), dp(2), dp(2));
                fila.addView(celda, lp);
            }
        } catch (Throwable fallo) {
            TextView aviso = new TextView(this);
            aviso.setText("No se pudieron leer las apps · pulsa + para elegir");
            aviso.setTextSize(11.0f);
            aviso.setTextColor(0xFFE0A030);
            aviso.setPadding(0, dp(4), 0, dp(4));
            fila1.addView(aviso);
        }
    }

    /** v202: tocar el rótulo de accesos lo explica (y sirve de prueba de vida). */
    private void engancharRotuloAccesos() {
        View rotulo = findViewById(R.id.rotulo_accesos);
        if (rotulo == null) {
            return;
        }
        rotulo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String texto;
                if (accesosPintados > 0) {
                    texto = "Accesos: " + accesosPintados + " de 6 huecos con app. Mantén pulsada una para cambiarla.";
                } else if (accesosSinPermiso) {
                    texto = "Este coche no deja ver su lista de apps. Usa «+» para elegir a mano las que quieras.";
                } else {
                    texto = "Sin apps detectadas. Usa «+» para elegir a mano.";
                }
                Toast.makeText(MainActivity.this, texto, Toast.LENGTH_LONG).show();
            }
        });
    }

    /** v203: nombre legible en una celda pequeña (12 caracteres y sin la cola). */
    private String recortarNombre(String bruto) {
        String n = bruto == null ? "" : bruto.trim();
        int corte = n.indexOf('\n');
        if (corte > 0) {
            n = n.substring(0, corte);
        }
        if (n.length() > 12) {
            n = n.substring(0, 11) + "…";
        }
        return n;
    }

    private List<String> appsDelCoche(int maximo) {
        List<String> salida = new ArrayList<>();
        try {
            Intent intencion = new Intent(Intent.ACTION_MAIN);
            intencion.addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> lista = getPackageManager().queryIntentActivities(intencion, 0);
            List<String[]> pares = new ArrayList<>();
            for (ResolveInfo ri : lista) {
                if (ri == null || ri.activityInfo == null) {
                    continue;
                }
                String pkg = ri.activityInfo.packageName;
                if (pkg == null || pkg.equals(getPackageName()) || salida.contains(pkg)) {
                    continue;
                }
                String nombre = String.valueOf(ri.loadLabel(getPackageManager()));
                /* Lo primero, lo que pidió el usuario: radio y navegación. */
                String bajo = nombre.toLowerCase(Locale.ROOT);
                int prioridad = 3;
                if (bajo.contains("radio")) {
                    prioridad = 0;
                } else if (bajo.contains("waze") || bajo.contains("mapa") || bajo.contains("maps")) {
                    prioridad = 1;
                } else if (bajo.contains("música") || bajo.contains("musica") || bajo.contains("spotify")) {
                    prioridad = 2;
                }
                pares.add(new String[]{String.valueOf(prioridad), nombre, pkg});
            }
            java.util.Collections.sort(pares, new java.util.Comparator<String[]>() {
                @Override
                public int compare(String[] a, String[] b) {
                    int pa = Integer.parseInt(a[0]);
                    int pb = Integer.parseInt(b[0]);
                    if (pa != pb) {
                        return pa - pb;
                    }
                    return a[1].compareToIgnoreCase(b[1]);
                }
            });
            for (String[] par : pares) {
                if (salida.size() >= maximo) {
                    break;
                }
                salida.add(par[2]);
            }
        } catch (Throwable ignorado) {
            // sin lista: la rejilla se queda con lo que haya
        }
        return salida;
    }

    /**
     * v192: accesos directos RadioVM y Waze, justo a la derecha del botón 3D.
     * Se busca la app instalada por sus paquetes habituales; si no aparece, se
     * avisa y se abre Ajustes → Apps para elegirla a mano (RadioVM tiene varios
     * identificadores según la versión).
     */
    private void engancharAccesosDirectos() {
        View radio = findViewById(R.id.btn_radiovm);
        if (radio != null) {
            radio.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    abrirRadioVm();
                }
            });
            radio.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    elegirAppPara(APPS_RADIOVM);
                    return true;
                }
            });
        }
        View waze = findViewById(R.id.btn_waze);
        if (waze != null) {
            waze.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    /* v194: antes caía en Google Maps, que es lo que confundía.
                       Ahora se busca Waze de verdad (su paquete y, si el coche
                       tiene la versión «auto», el alias de navegación) y, si no
                       aparece, se avisa sin abrir nada más. */
                    /* v201: en el coche el paquete de Waze no es el de siempre
                       (y por eso caía en Google Maps). Se busca por el NOMBRE
                       de la app instalada y se lanza esa. */
                    String waze = paquetePorNombre("waze");
                    if (waze != null) {
                        if (!lanzarPaquete(new String[]{waze}, "No se pudo abrir Waze")) {
                            Toast.makeText(MainActivity.this, "Waze no responde", Toast.LENGTH_LONG).show();
                        }
                    } else {
                        Toast.makeText(MainActivity.this, "No encuentro Waze instalado", Toast.LENGTH_LONG).show();
                    }
                }
            });
        }
    }

    /** Apps que pueden ser «RadioVM» según la versión instalada. */
    private static final String APPS_RADIOVM = "radiovm";

    private void abrirRadioVm() {
        /* v201: lo primero, la app cuyo nombre es RadioVM; el paquete del coche
           no tiene por qué ser ninguno de los de la lista. */
        String porNombre = paquetePorNombre("radiovm");
        if (porNombre == null) {
            porNombre = paquetePorNombre("radio");
        }
        if (porNombre != null) {
            Tema.prefs(this).edit().putString(Tema.K_APP_RADIO, porNombre).apply();
            if (lanzarPaquete(new String[]{porNombre}, "No se pudo abrir RadioVM")) {
                return;
            }
        }
        String elegida = Tema.prefs(this).getString(Tema.K_APP_RADIO, "");
        if (elegida != null && !elegida.isEmpty() && lanzarPaquete(new String[]{elegida}, null)) {
            return;
        }
        if (lanzarPaquete(PAQUETES_RADIOVM, null)) {
            return;
        }
        /* v194: en vez de solo avisar, se abre la lista de apps para que el
           usuario elija RadioVM una vez y quede guardada. */
        Toast.makeText(this, "Elige RadioVM en la lista (solo hace falta una vez)", Toast.LENGTH_LONG).show();
        elegirAppPara(APPS_RADIOVM);
    }

    /** Deja elegir a mano qué app abre el botón (RadioVM cambia de paquete). */
    private void elegirAppPara(String clave) {
        Intent intent = new Intent(this, (Class<?>) AppsActivity.class);
        intent.putExtra("elegir_para", clave);
        try {
            startActivity(intent);
        } catch (Throwable ignorado) {
            startActivity(new Intent(this, (Class<?>) AjustesActivity.class));
        }
    }

    private Intent intentDePaquete(String str) {
        if (str != null && !str.trim().isEmpty()) {
            PackageManager packageManager = getPackageManager();
            try {
                Intent launchIntentForPackage = packageManager.getLaunchIntentForPackage(str);
                if (launchIntentForPackage != null) {
                    return launchIntentForPackage;
                }
            } catch (Exception unused) {
            }
            try {
                Intent intent = new Intent("android.intent.action.MAIN");
                intent.addCategory("android.intent.category.LAUNCHER");
                intent.setPackage(str);
                List<ResolveInfo> listQueryIntentActivities = packageManager.queryIntentActivities(intent, 0);
                if (listQueryIntentActivities == null) {
                    return null;
                }
                for (ResolveInfo resolveInfo : listQueryIntentActivities) {
                    if (resolveInfo.activityInfo != null && resolveInfo.activityInfo.enabled && resolveInfo.activityInfo.exported) {
                        Intent intent2 = new Intent("android.intent.action.MAIN");
                        intent2.addCategory("android.intent.category.LAUNCHER");
                        intent2.setClassName(str, resolveInfo.activityInfo.name);
                        intent2.addFlags(268435456);
                        return intent2;
                    }
                }
            } catch (Exception unused2) {
            }
        }
        return null;
    }

    private boolean lanzarPaquete(String[] strArr, String str) {
        for (String str2 : strArr) {
            Intent intentIntentDePaquete = intentDePaquete(str2);
            if (intentIntentDePaquete != null) {
                try {
                    startActivity(intentIntentDePaquete);
                    return true;
                } catch (Exception unused) {
                    continue;
                }
            }
        }
        if (str != null) {
            Toast.makeText(this, str, 0).show();
        }
        return false;
    }

    private void lanzar(Intent intent, String str) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException unused) {
            Toast.makeText(this, str, 0).show();
        }
    }

    private void enviarMedia(int i) {
        if (!ControlMusica.enviar(this, i)) {
            Toast.makeText(this, "No hay ningún reproductor activo", 0).show();
        }
        this.handler.postDelayed(new MainActivity$$ExternalSyntheticLambda0(this), 350L);
    }

    private void entrarModoNoche() {
        this.overlayNoche.setVisibility(0);
        WindowManager.LayoutParams attributes = getWindow().getAttributes();
        attributes.screenBrightness = 0.01f;
        getWindow().setAttributes(attributes);
    }

    private void salirModoNoche() {
        this.overlayNoche.setVisibility(8);
        WindowManager.LayoutParams attributes = getWindow().getAttributes();
        attributes.screenBrightness = -1.0f;
        getWindow().setAttributes(attributes);
        aplicarBrilloAutomatico();
    }

    public void aplicarBrilloAutomatico() {
        if (this.overlayNoche.getVisibility() == 0) {
            return;
        }
        boolean z = Tema.prefs(this).getBoolean(Tema.K_NOCHE_AUTO, false);
        int i = Calendar.getInstance().get(11);
        boolean z2 = i >= 21 || i < 7;
        WindowManager.LayoutParams attributes = getWindow().getAttributes();
        attributes.screenBrightness = (z && z2) ? 0.35f : -1.0f;
        getWindow().setAttributes(attributes);
    }

    private void aplicarPantallaEncendida() {
        if (Tema.prefs(this).getBoolean(Tema.K_PANTALLA, true)) {
            getWindow().addFlags(128);
        } else {
            getWindow().clearFlags(128);
        }
    }

    private int dp(int i) {
        return Math.round(i * getResources().getDisplayMetrics().density);
    }

    /* --------------------------------------------------------- v174 cluster */

    /** Rellena el cuadro pequeño (coche + GPS) con los datos de la pantalla. */
    private void publicarFichaGps() {
        CuadroClusterView cluster = this.cuadroCluster;
        if (cluster == null) {
            return;
        }
        cluster.setVelocidad(Tema.convertirVelocidad(this, this.velocidadActualKmh), Tema.unidadVelocidad(this));
        cluster.setAcento(Tema.colorAcento(this));
        String autonomia = this.valAutonomia == null ? "" : String.valueOf(this.valAutonomia.getText()).trim();
        if (autonomia.startsWith("--")) {
            autonomia = "";
        }
        float pct = Float.NaN;
        if (this.valCombustible != null) {
            String crudo = String.valueOf(this.valCombustible.getText()).replace("~", "").replace("%", "").trim();
            try {
                pct = Float.parseFloat(crudo);
            } catch (NumberFormatException ignorado) {
                pct = Float.NaN;
            }
        }
        cluster.setBateria(pct, autonomia);
        cluster.setLimite(this.limiteViaKmh);
        /* Marcha y modo como en el cuadro del coche: en marcha, HIGH; parado, ECO. */
        cluster.setMarcha("D", this.velocidadActualKmh > 0.7f ? "HIGH" : "ECO");
        /* v184: la caja de energía se refresca junto al cuadro. */
        pintarEnergia();

        NavegacionEscena3741 nav = this.navegacionEscena3741;
        boolean visible = nav != null && nav.gps() != null && nav.gps().tieneDestino() && !this.gpsMinimizadoDescartado;
        if (!visible) {
            cluster.setGps(false, null, null, null, null, null, null, null, Float.NaN, 0, false);
            return;
        }
        GpsConduccion3718 gps = nav.gps();
        String flecha = flechaManiobra(gps == null ? 0 : gps.maniobraCodigo());
        String distancia = gps == null ? "" : distanciaCorta(gps.maniobraDistM());
        String via = gps == null ? "" : viaCorta(gps.maniobraTexto());
        String calle = gps == null ? "" : gps.destinoNombre();
        String tiempo = "";
        String restante = "";
        String llegada = "";
        float batLlegada = Float.NaN;
        int progreso = 0;
        boolean calculando = false;
        if (gps != null) {
            double eta = gps.etaS();
            if (eta > 0.0d && eta < 86400.0d) {
                tiempo = (Math.round(eta / 60.0d)) + " min";
                llegada = CuadroClusterView.horaCorta(System.currentTimeMillis() + ((long) (eta * 1000.0d)));
            }
            double restanteM = gps.restanteM();
            if (restanteM > 0.0d) {
                restante = Math.round(restanteM / 1000.0d) + " km";
            }
            if (gps.totalM() > 0.0d) {
                progreso = (int) Math.round(100.0d * (1.0d - (restanteM / gps.totalM())));
            }
            calculando = gps.ruta().isEmpty();
            /* Batería estimada al llegar: consumo de referencia sobre los km que quedan. */
            if (!Float.isNaN(pct) && restanteM > 0.0d && Tema.esEv(this)) {
                float consumo = Tema.prefs(this).getFloat(Tema.K_EV_CONSUMO, 18.0f);
                if (consumo <= 0.0f) {
                    consumo = 18.0f;
                }
                float capacidad = Tema.prefs(this).getFloat(Tema.K_EV_CAPACIDAD, 87.0f);
                if (capacidad <= 1.0f) {
                    capacidad = 87.0f;
                }
                float gastado = (float) ((restanteM / 1000.0d) * consumo / capacidad * 100.0d);
                batLlegada = Math.max(0.0f, pct - gastado);
            }
            cluster.setCurva(nav.curvatura());
        }
        cluster.setGps(true, flecha, distancia, via, calle, tiempo, restante, llegada,
                batLlegada, progreso, calculando);
    }

    /** Abre (o vuelve a) la navegación desde la ficha del GPS del cuadro. */
    private void abrirNavegacionDesdeCluster() {
        this.gpsMinimizadoDescartado = false;
        try {
            startActivity(new Intent(this, NavegacionGeneralActivity.class));
        } catch (Throwable th) {
            Toast.makeText(this, "No se ha podido abrir el navegador", Toast.LENGTH_SHORT).show();
        }
    }

    /** Flecha de la maniobra según el código del GPS. */
    private static String flechaManiobra(int codigo) {
        switch (codigo) {
            case GpsConduccion3718.IZQUIERDA:
                return "\u2190";
            case GpsConduccion3718.SUAVE_IZQ:
                return "\u2196";
            case GpsConduccion3718.DERECHA:
                return "\u2192";
            case GpsConduccion3718.SUAVE_DER:
                return "\u2197";
            case GpsConduccion3718.ROTONDA:
                return "\u21bb";
            case GpsConduccion3718.CAMBIO_SENTIDO:
                return "\u21ba";
            case GpsConduccion3718.INCORPORACION:
                return "\u2197";
            case GpsConduccion3718.SALIDA:
                return "\u2197";
            case GpsConduccion3718.BIFURCACION:
                return "\u2197";
            default:
                return "\u2191";
        }
    }

    private static String distanciaCorta(double metros) {
        if (metros < 0.0d) {
            return "";
        }
        if (metros >= 1000.0d) {
            return String.format(Locale.US, "%.0f km", Double.valueOf(metros / 1000.0d));
        }
        return Math.round(metros / 10.0d) * 10 + " m";
    }

    /** Texto de la maniobra recortado a lo que es la vía (quita «Gira a la…»). */
    private static String viaCorta(String instruccion) {
        if (instruccion == null) {
            return "";
        }
        String limpio = instruccion.trim();
        int idx = limpio.indexOf(" a ");
        if (idx > 0 && idx < limpio.length() - 3) {
            return limpio.substring(idx + 3).trim();
        }
        idx = limpio.indexOf(" en ");
        if (idx > 0 && idx < limpio.length() - 4) {
            return limpio.substring(idx + 4).trim();
        }
        return "";
    }
}
