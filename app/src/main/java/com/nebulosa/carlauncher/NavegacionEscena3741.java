package com.nebulosa.carlauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.speech.RecognizerIntent;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.Window;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/* JADX INFO: loaded from: classes4.dex */
public class NavegacionEscena3741 {
    /* P2 (B2): código de petición del dictado por voz (lo reenvía MainActivity). */
    public static final int REQ_VOZ_DESTINO = 7416;
    /* P2 (B1): estado de histéresis de "en marcha" para no parpadear en el umbral. */
    private boolean enMarchaEstado = false;
    private boolean modoManiobraGrande = false;
    private int acento;
    private boolean arrivedHandled;
    private boolean buscando;
    private final RectF chipCasa;
    private final RectF chipRecientes;
    /* v128: acceso rápido a cargadores cerca del coche. */
    private final RectF chipCargadores;
    private final RectF chipTrabajo;
    private final RectF compactoR;
    private final Context ctx;
    private final DestinosNavegacion3742 destinos;
    private Dialog dialogoBuscar;
    private LinearLayout cajaRecientes;
    private float dpRecientes;
    private TextView barraDeshacer;
    private final Runnable ocultarDeshacer = new Runnable() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741.1
        @Override // java.lang.Runnable
        public void run() {
            NavegacionEscena3741.this.quitarDeshacer();
        }
    };
    private int excesoHold;
    private int excesoMargen;
    private long excesoVisualDesde;
    private final GpsConduccion3718 gps;
    private boolean gpsApagado;
    private final Handler handler;
    private final Path icono;
    private final ExecutorService io;
    private int limiteVia;
    private final RectF mapR;
    private final MiniMapaRuta3741 mapa;
    /* v140: caja del mapa en coordenadas de pantalla (la lee PantallaConduccionView). */
    final RectF rectMapaVisible = new RectF();
    /* v140: si el mapa 3D de MapLibre está encima, no se pintan las teselas. */
    boolean mapaExternoActivo;
    private int mapaModo;
    private int nocheModo;
    private final RectF offR;
    private final Paint p = new Paint(1);
    private final RectF panel;
    private final RectF powerR;
    private final SharedPreferences prefs;
    private float radarM;
    private final RectF repetirR;
    private final Runnable repintar;
    private int satelites;
    private final RectF searchRow;
    private final RectF senalR;
    private final Paint t;
    private final Runnable tick;
    private final RectF tmp;
    private final Context ui;
    private float velocidad;
    private final ArrayList<View> views;
    private final RectF vistaR;
    private final VozNavegacion3742 voz;
    private boolean vozParada;
    private final RectF vozR;

    public NavegacionEscena3741(Context context) {
        Paint paint = new Paint(1);
        this.t = paint;
        this.panel = new RectF();
        this.mapR = new RectF();
        this.vozR = new RectF();
        this.vistaR = new RectF();
        this.searchRow = new RectF();
        this.chipCasa = new RectF();
        this.chipTrabajo = new RectF();
        this.chipRecientes = new RectF();
        this.chipCargadores = new RectF();
        this.senalR = new RectF();
        this.repetirR = new RectF();
        this.powerR = new RectF();
        this.offR = new RectF();
        this.compactoR = new RectF();
        this.tmp = new RectF();
        this.icono = new Path();
        this.views = new ArrayList<>();
        this.handler = new Handler(Looper.getMainLooper());
        this.io = Executors.newSingleThreadExecutor();
        this.acento = -13058568;
        this.limiteVia = -1;
        this.radarM = -1.0f;
        this.excesoMargen = 5;
        this.excesoHold = 3;
        this.nocheModo = 0;
        this.mapaModo = 0;
        Runnable runnable = new Runnable() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741.1
            @Override // java.lang.Runnable
            public void run() {
                Iterator it = NavegacionEscena3741.this.views.iterator();
                while (it.hasNext()) {
                    ((View) it.next()).invalidate();
                }
            }
        };
        this.repintar = runnable;
        this.tick = new Runnable() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741.2
            @Override // java.lang.Runnable
            public void run() {
                if (NavegacionEscena3741.this.views.isEmpty()) {
                    return;
                }
                if (NavegacionEscena3741.this.gpsApagado || !NavegacionEscena3741.this.algoVisible()) {
                    if (!NavegacionEscena3741.this.vozParada) {
                        NavegacionEscena3741.this.vozParada = true;
                        NavegacionEscena3741.this.voz.reset();
                    }
                    NavegacionEscena3741.this.repintar.run();
                    NavegacionEscena3741.this.handler.postDelayed(this, 1000L);
                    return;
                }
                NavegacionEscena3741.this.vozParada = false;
                NavegacionEscena3741.this.gps.tick();
                /* v119: sin ruta activa la voz se calla (antes avisaba de límites y
                   radares sin ir a ningún sitio y parecía que te mandaba órdenes). */
                if (NavegacionEscena3741.this.gps.tieneDestino()) {
                    NavegacionEscena3741.this.voz.procesar(NavegacionEscena3741.this.gps, NavegacionEscena3741.this.velocidad, NavegacionEscena3741.this.limiteVia, NavegacionEscena3741.this.radarM);
                } else if (!NavegacionEscena3741.this.vozParada) {
                    NavegacionEscena3741.this.vozParada = true;
                    NavegacionEscena3741.this.voz.reset();
                }
                if (NavegacionEscena3741.this.gps.llegado() && !NavegacionEscena3741.this.arrivedHandled) {
                    NavegacionEscena3741.this.arrivedHandled = true;
                    NavegacionEscena3741.this.destinos.limpiarActivo();
                }
                NavegacionEscena3741.this.repintar.run();
                NavegacionEscena3741.this.handler.postDelayed(this, 1000L);
            }
        };
        Context applicationContext = context.getApplicationContext();
        this.ctx = applicationContext;
        this.ui = context;
        GpsConduccion3718 gpsConduccion3718 = new GpsConduccion3718(applicationContext, runnable);
        this.gps = gpsConduccion3718;
        this.mapa = new MiniMapaRuta3741(applicationContext, runnable);
        DestinosNavegacion3742 destinosNavegacion3742 = new DestinosNavegacion3742(applicationContext);
        this.destinos = destinosNavegacion3742;
        VozNavegacion3742 vozNavegacion3742 = new VozNavegacion3742(applicationContext);
        this.voz = vozNavegacion3742;
        SharedPreferences sharedPreferences = applicationContext.getSharedPreferences("nebulosa_prefs", 0);
        this.prefs = sharedPreferences;
        vozNavegacion3742.setSilenciado(sharedPreferences.getBoolean("nav5_voz_mute", false));
        this.excesoMargen = sharedPreferences.getInt("nav8_exceso_margen", 5);
        this.excesoHold = sharedPreferences.getInt("nav8_exceso_hold", 3);
        this.nocheModo = sharedPreferences.getInt("nav8_noche", 0);
        this.mapaModo = sharedPreferences.getInt("nav9_mapa", 0);
        this.gpsApagado = sharedPreferences.getBoolean("nav11_gps_off", false);
        vozNavegacion3742.setExcesoConfig(this.excesoMargen, this.excesoHold);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        /* v119: al abrir la app NO se arranca la ruta del último destino (antes se
           restauraba solo, y la voz empezaba a dar órdenes hacia un sitio que el
           usuario no había elegido). Se guarda como propuesta y se retoma solo si
           se pulsa «Iniciar la marcha». */
        this.ultimoDestino = destinosNavegacion3742.activo();
    }

    /** Destino guardado de la última vez, sin arrancar: se ofrece, no se impone. */
    private RutaEvApi.Lugar ultimoDestino;

    public RutaEvApi.Lugar ultimoDestino() {
        return this.ultimoDestino;
    }

    /** Retoma el último destino (solo desde el botón «Iniciar la marcha»). */
    public boolean retomarUltimoDestino() {
        RutaEvApi.Lugar lugar = this.ultimoDestino;
        if (lugar == null) {
            return false;
        }
        this.gps.setDestino(lugar.lat, lugar.lon, lugar.nombre);
        this.destinos.guardarReciente(lugar);
        this.destinos.activo(lugar);
        this.voz.reset();
        this.arrivedHandled = false;
        this.repintar.run();
        return true;
    }

    /* v123: curvatura de la ruta por delante, para que la animación de la
       carretera dibuje las curvas de verdad. -1 = izquierda, +1 = derecha. */
    private float curvaturaValor;
    private long curvaturaMs;
    private int curvaturaIndice;

    public float curvatura() {
        long ahora = System.currentTimeMillis();
        if (ahora - this.curvaturaMs < 400L) {
            return this.curvaturaValor;
        }
        this.curvaturaMs = ahora;
        this.curvaturaValor = calcularCurvatura();
        return this.curvaturaValor;
    }

    private float calcularCurvatura() {
        try {
            if (this.gps == null || !this.gps.tieneDestino()) {
                this.curvaturaIndice = 0;
                return 0.0f;
            }
            ArrayList<double[]> puntos = this.gps.ruta();
            Location aqui = this.gps.ultima();
            if (puntos == null || puntos.size() < 4 || aqui == null) {
                return 0.0f;
            }
            /* Punto de la ruta más cercano al coche, buscando alrededor del
               último encontrado (no se recorre toda la ruta cada vez). */
            int centro = Math.max(0, Math.min(this.curvaturaIndice, puntos.size() - 1));
            int desde = Math.max(0, centro - 60);
            int hasta = Math.min(puntos.size() - 1, centro + 300);
            int mejor = centro;
            double mejorDist = Double.MAX_VALUE;
            double lat = aqui.getLatitude();
            double lon = aqui.getLongitude();
            for (int i = desde; i <= hasta; i++) {
                double[] punto = puntos.get(i);
                double dLat = punto[0] - lat;
                double dLon = (punto[1] - lon) * Math.cos(Math.toRadians(lat));
                double d2 = (dLat * dLat) + (dLon * dLon);
                if (d2 < mejorDist) {
                    mejorDist = d2;
                    mejor = i;
                }
            }
            this.curvaturaIndice = mejor;
            /* 300 m por delante desde ahí. */
            double recorrido = 0.0d;
            int finalIndice = mejor;
            while (finalIndice + 1 < puntos.size() && recorrido < 300.0d) {
                recorrido += distancia(puntos.get(finalIndice), puntos.get(finalIndice + 1));
                finalIndice++;
            }
            int a = Math.max(0, mejor - 2);
            int b = Math.min(puntos.size() - 1, mejor + 2);
            int c = Math.max(0, finalIndice - 2);
            int d = Math.min(puntos.size() - 1, finalIndice);
            double ahora = rumbo(puntos.get(a), puntos.get(b));
            double alli = rumbo(puntos.get(c), puntos.get(d));
            double delta = alli - ahora;
            while (delta > 180.0d) {
                delta -= 360.0d;
            }
            while (delta < -180.0d) {
                delta += 360.0d;
            }
            /* 70° de giro = curvatura máxima en pantalla. */
            return (float) Math.max(-1.0d, Math.min(1.0d, delta / 70.0d));
        } catch (Throwable ignorado) {
            return 0.0f;
        }
    }

    private static double distancia(double[] p1, double[] p2) {
        double dLat = Math.toRadians(p2[0] - p1[0]);
        double dLon = Math.toRadians(p2[1] - p1[1]);
        double a = Math.sin(dLat / 2.0d) * Math.sin(dLat / 2.0d)
                + Math.cos(Math.toRadians(p1[0])) * Math.cos(Math.toRadians(p2[0]))
                * Math.sin(dLon / 2.0d) * Math.sin(dLon / 2.0d);
        return 6371000.0d * 2.0d * Math.atan2(Math.sqrt(a), Math.sqrt(1.0d - a));
    }

    private static double rumbo(double[] p1, double[] p2) {
        double radianes = Math.toRadians(p2[1] - p1[1]);
        double y = Math.sin(radianes) * Math.cos(Math.toRadians(p2[0]));
        double x = Math.cos(Math.toRadians(p1[0])) * Math.sin(Math.toRadians(p2[0]))
                - Math.sin(Math.toRadians(p1[0])) * Math.cos(Math.toRadians(p2[0]))
                * Math.cos(radianes);
        return (Math.toDegrees(Math.atan2(y, x)) + 360.0d) % 360.0d;
    }

    public GpsConduccion3718 gps() {
        return this.gps;
    }

    public void setAcento(int i) {
        if (colorVisible(i)) {
            this.acento = i;
        }
    }

    private static boolean colorVisible(int i) {
        return (i >>> 24) >= 128;
    }

    public void setLimite(int i) {
        this.limiteVia = i;
        this.gps.setLimite(i);
    }

    public void setAvisosCarretera(int i, float f) {
        this.limiteVia = i;
        this.radarM = f;
        this.gps.setLimite(i);
        this.repintar.run();
    }

    public void setModoManiobraGrande(boolean z) {
        this.modoManiobraGrande = z;
        this.repintar.run();
    }

    public void setVelocidad(float f) {
        this.velocidad = Math.max(0.0f, f);
    }

    /* P2 (B1): único punto de decisión de "en marcha". Umbral ~5 km/h con
       histéresis (entra a >=6, sale a <=4) para que el diálogo no parpadee. */
    public boolean enMarcha() {
        if (this.velocidad >= 6.0f) {
            this.enMarchaEstado = true;
        } else if (this.velocidad <= 4.0f) {
            this.enMarchaEstado = false;
        }
        return this.enMarchaEstado;
    }

    public void senalGps(int i, Location location) {
        this.satelites = Math.max(0, i);
        this.repintar.run();
    }

    public void adjuntar(View view) {
        if (view == null) {
            return;
        }
        if (!this.views.contains(view)) {
            this.views.add(view);
        }
        view.setOnTouchListener(new View.OnTouchListener() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741.3
            @Override // android.view.View.OnTouchListener
            public boolean onTouch(View view2, MotionEvent motionEvent) {
                if (motionEvent.getAction() == 1 && NavegacionEscena3741.this.manejarToqueConduccion(motionEvent.getX(), motionEvent.getY())) {
                    view2.performClick();
                    return true;
                }
                return false;
            }
        });
        if (this.views.size() == 1) {
            this.handler.post(this.tick);
        }
        view.invalidate();
    }

    public void desadjuntar(View view) {
        this.views.remove(view);
        if (view != null) {
            view.setOnTouchListener(null);
        }
        if (this.views.isEmpty()) {
            this.handler.removeCallbacks(this.tick);
        }
    }

    public void ubicacion(Location location) {
        if (this.gpsApagado || !algoVisible()) {
            return;
        }
        this.gps.ubicacion(location);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean algoVisible() {
        Iterator<View> it = this.views.iterator();
        while (it.hasNext()) {
            if (it.next().isShown()) {
                return true;
            }
        }
        return false;
    }

    public boolean gpsApagado() {
        return this.gpsApagado;
    }

    public void apagarGps() {
        this.gpsApagado = true;
        this.prefs.edit().putBoolean("nav11_gps_off", true).apply();
        this.vozParada = true;
        this.voz.reset();
        toast("GPS apagado: sin voz, sin rutas y sin datos");
        this.repintar.run();
    }

    public void encenderGps() {
        this.gpsApagado = false;
        this.prefs.edit().putBoolean("nav11_gps_off", false).apply();
        this.vozParada = false;
        this.arrivedHandled = false;
        this.voz.reset();
        this.gps.tick();
        toast("GPS encendido");
        this.repintar.run();
    }

    public void tick() {
        this.gps.tick();
    }

    public void cerrar() {
        this.handler.removeCallbacks(this.tick);
        this.views.clear();
        this.gps.cerrar();
        this.voz.cerrar();
        this.mapa.cerrar();
        this.io.shutdownNow();
    }

    public void dibujar(Canvas canvas, float f, float f2, Paint paint, int i) {
        if (this.views.isEmpty()) {
            return;
        }
        if (colorVisible(i)) {
            this.acento = i;
        }
        dibujarConduccion(canvas, f, f2);
    }

    public void dibujarCompacto(Canvas canvas, float f, float f2, Paint paint, int i) {
        String str;
        if (this.views.isEmpty()) {
            return;
        }
        if (colorVisible(i)) {
            this.acento = i;
        }
        this.compactoR.setEmpty();
        if (this.gpsApagado || !this.gps.tieneDestino()) {
            return;
        }
        float fDp = dp();
        float fMin = Math.min(272.0f * fDp, Math.max(196.0f * fDp, 0.3f * f));
        float f3 = 76.0f * fDp;
        float f4 = fDp * 8.0f;
        float f5 = fDp * 14.0f;
        float fMax = Math.max(f4, (f - fMin) - f5);
        this.compactoR.set(fMax, f5, fMax + fMin, f5 + f3);
        glass(canvas, this.compactoR, 16.0f * fDp);
        float f6 = f5 + (f3 * 0.46f);
        float f7 = fMax + (32.0f * fDp);
        float f8 = fDp * 24.0f;
        badge(canvas, f7, f6, f8, false);
        if (this.gps.llegado()) {
            bandera(canvas, f7, f6, fDp * 18.0f, this.acento);
        } else {
            dibujarManiobra(canvas, f7, f6, fDp * 19.0f, this.gps.maniobraCodigo());
        }
        float f9 = 62.0f * fDp;
        float f10 = fMax + f9;
        float f11 = 12.0f * fDp;
        float f12 = (this.compactoR.right - f10) - f11;
        this.t.setTextAlign(Paint.Align.LEFT);
        if (this.gps.llegado()) {
            this.t.setTextSize(fDp * 19.0f);
            this.t.setColor(-11870592);
            canvas.drawText("Has llegado", f10, (30.0f * fDp) + f5, this.t);
            this.t.setTextSize(11.0f * fDp);
            this.t.setColor(-4799791);
            canvas.drawText(fit(this.gps.destinoNombre(), f12), f10, f5 + (fDp * 50.0f), this.t);
        } else {
            if (this.gps.ruta().isEmpty()) {
                this.t.setTextSize(15.0f * fDp);
                this.t.setColor(this.gps.error() ? -680437 : -1);
                if (this.gps.error()) {
                    str = "Ruta no disponible";
                } else {
                    str = this.gps.recalculando() ? "Recalculando…" : "Calculando ruta…";
                }
                canvas.drawText(fit(str, f12), f10, (30.0f * fDp) + f5, this.t);
                this.t.setTextSize(11.0f * fDp);
                this.t.setColor(-4799791);
                canvas.drawText(fit(this.gps.destinoNombre(), f12), f10, f5 + (fDp * 50.0f), this.t);
            } else {
                this.t.setTextSize(22.0f * fDp);
                this.t.setColor(this.acento);
                canvas.drawText(distTxt(this.gps.maniobraDistM()), f10, (28.0f * fDp) + f5, this.t);
                this.t.setTextSize(12.5f * fDp);
                this.t.setColor(-1);
                canvas.drawText(fit(this.gps.maniobraTexto(), f12), f10, (46.0f * fDp) + f5, this.t);
                this.t.setTextSize(10.0f * fDp);
                this.t.setColor(-4799791);
                String strSiguienteTexto = this.gps.siguienteTexto();
                if (strSiguienteTexto == null || strSiguienteTexto.isEmpty()) {
                    strSiguienteTexto = this.gps.calle();
                }
                canvas.drawText(fit(strSiguienteTexto, f12), f10, f5 + f9, this.t);
            }
        }
        this.p.setStyle(Paint.Style.FILL);
        float f13 = fMax + f11;
        float f14 = fMin - f8;
        float f15 = this.compactoR.bottom - f4;
        float f16 = (3.0f * fDp) + f15;
        this.tmp.set(f13, f15, f13 + f14, f16);
        this.p.setColor(859356664);
        float f17 = fDp * 1.5f;
        canvas.drawRoundRect(this.tmp, f17, f17, this.p);
        this.tmp.set(f13, f15, (f14 * (this.gps.totalM() > 0.0d ? (float) Math.max(0.0d, Math.min(1.0d, 1.0d - (this.gps.restanteM() / this.gps.totalM()))) : 0.0f)) + f13, f16);
        this.p.setColor(this.acento);
        canvas.drawRoundRect(this.tmp, f17, f17, this.p);
    }

    public boolean zonaTactil(float f, float f2) {
        return true;
    }

    public boolean zonaTactilCompacto(float f, float f2) {
        return this.compactoR.contains(f, f2);
    }

    public boolean manejarToqueCompacto(float f, float f2) {
        if (!this.compactoR.contains(f, f2)) {
            return false;
        }
        if (!this.voz.repetirUltimo()) {
            toast("Todavía no hay ningún aviso que repetir");
            return true;
        }
        return true;
    }

    public boolean manejarToque(float f, float f2) {
        return manejarToqueConduccion(f, f2);
    }

    public boolean manejarToqueConduccion(float f, float f2) {
        String str;
        if (this.offR.contains(f, f2)) {
            encenderGps();
            return true;
        }
        if (this.powerR.contains(f, f2)) {
            apagarGps();
            return true;
        }
        if (this.vozR.contains(f, f2)) {
            boolean z = this.voz.toggleSilencio();
            this.prefs.edit().putBoolean("nav5_voz_mute", z).apply();
            if (z) {
                str = "Voz silenciada";
            } else {
                str = this.voz.motorListo() ? "Voz activada" : "Voz activada (sin motor TTS: avisos sonoros)";
            }
            toast(str);
            this.repintar.run();
            return true;
        }
        if (this.vistaR.contains(f, f2)) {
            toast(this.mapa.alternarVista() ? "Vista de ruta completa" : "Vista centrada en el coche");
            this.repintar.run();
            return true;
        }
        if (this.repetirR.contains(f, f2)) {
            if (!this.voz.repetirUltimo()) {
                toast("Nada que repetir todavía");
            }
            return true;
        }
        if (this.senalR.contains(f, f2)) {
            abrirAjustesGps();
            return true;
        }
        if (!this.gps.tieneDestino()) {
            if (this.chipCasa.contains(f, f2)) {
                abrirFavorito("casa");
                return true;
            }
            if (this.chipTrabajo.contains(f, f2)) {
                abrirFavorito("trabajo");
                return true;
            }
            if (this.chipCargadores.contains(f, f2)) {
                abrirCargadores();
                return true;
            }
            if (this.chipRecientes.contains(f, f2)) {
                buscarDestino();
                return true;
            }
            if (!this.searchRow.contains(f, f2) && !this.panel.contains(f, f2)) {
                return false;
            }
            buscarDestino();
            return true;
        }
        return false;
    }

    /* v128: «Cargadores» del panel de inicio. Busca los que hay a menos de 5 km
       (OpenStreetMap) y los ofrece para poner ruta. No depende de que tengan
       nombre: los del parking de un supermercado también salen. */
    private void abrirCargadores() {
        Location aqui = null;
        try {
            if (this.gps != null) {
                aqui = this.gps.ultima();
            }
        } catch (Throwable ignorado) {
            aqui = null;
        }
        if (aqui == null) {
            toast("Todavía no sé dónde estás: espera a que el GPS coja señal");
            return;
        }
        final double lat = aqui.getLatitude();
        final double lon = aqui.getLongitude();
        toast("Buscando cargadores cerca…");
        this.io.execute(new Runnable() {
            @Override
            public void run() {
                /* v128: nunca se queda en «no hay». Se busca a 5 km y, si no hay
                   nada, se va ampliando (10, 20, 40 km) hasta encontrar alguno. */
                int[] radios = {5000, 10000, 20000, 40000};
                List<RutaEvApi.PuntoCercano> lista = null;
                String fallo = null;
                int usado = 0;
                for (int i = 0; i < radios.length; i++) {
                    usado = radios[i];
                    try {
                        List<RutaEvApi.PuntoCercano> prueba =
                                RutaEvApi.buscarCercanos(lat, lon, "cargador", radios[i]);
                        if (prueba != null && !prueba.isEmpty()) {
                            lista = prueba;
                            break;
                        }
                    } catch (Exception e) {
                        fallo = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                    }
                    if (i + 1 < radios.length) {
                        final int siguiente = radios[i + 1];
                        NavegacionEscena3741.this.handler.post(new Runnable() {
                            @Override
                            public void run() {
                                toast("No hay cerca: amplío a " + (siguiente / 1000) + " km…");
                            }
                        });
                    }
                }
                final List<RutaEvApi.PuntoCercano> resultado = lista;
                final String error = fallo;
                final int radioUsado = usado;
                NavegacionEscena3741.this.handler.post(new Runnable() {
                    @Override
                    public void run() {
                        mostrarCargadores(resultado, error, radioUsado);
                    }
                });
            }
        });
    }

    private static String nombreCargador(RutaEvApi.PuntoCercano punto) {
        if (punto.nombre != null && punto.nombre.trim().length() > 0) {
            return punto.nombre.trim();
        }
        return "Cargador";
    }

    private static String distanciaTexto(float metros) {
        if (metros < 0.0f) {
            return "";
        }
        if (metros < 1000.0f) {
            return Math.round(metros) + " m";
        }
        return String.format(Locale.US, "%.1f km", metros / 1000.0f);
    }

    private void mostrarCargadores(final List<RutaEvApi.PuntoCercano> lista, String fallo, int radioM) {
        if (lista == null || lista.isEmpty()) {
            toast(fallo != null
                    ? "No he podido consultar el mapa (" + fallo + ")"
                    : "No hay ningún cargador en 40 km a la redonda");
            return;
        }
        String titulo = radioM > 6000
                ? "Cargadores cerca · hasta " + (radioM / 1000) + " km"
                : "Cargadores cerca";
        int tope = Math.min(10, lista.size());
        CharSequence[] opciones = new CharSequence[tope];
        for (int i = 0; i < tope; i++) {
            RutaEvApi.PuntoCercano punto = lista.get(i);
            String detalle = punto.detalle == null || punto.detalle.trim().length() == 0
                    ? "" : " · " + punto.detalle.trim();
            opciones[i] = "⚡ " + nombreCargador(punto) + " · "
                    + distanciaTexto(punto.distanciaM) + detalle;
        }
        try {
            new AlertDialog.Builder(this.ui)
                    .setTitle(titulo)
                    .setItems(opciones, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialogo, int i) {
                            RutaEvApi.PuntoCercano punto = lista.get(i);
                            seleccionar(DestinosNavegacion3742.lugar(
                                    punto.lat, punto.lon, nombreCargador(punto), "Cargador"));
                        }
                    })
                    .setNegativeButton("Cerrar", (DialogInterface.OnClickListener) null)
                    .show();
        } catch (Throwable ignorado) {
            // sin pantalla donde enseñarlo
        }
    }

    private void abrirFavorito(String str) {
        RutaEvApi.Lugar lugarFavorito = this.destinos.favorito(str);
        if (lugarFavorito != null) {
            seleccionar(lugarFavorito);
        } else {
            toast("Busca un destino y mantén pulsado para guardarlo como " + ("casa".equals(str) ? "Casa" : "Trabajo"));
            buscarDestino();
        }
    }

    private void dibujarConduccion(Canvas canvas, float f, float f2) {
        float fMin;
        float fMin2;
        String str;
        String str2;
        float fDp = dp();
        if (this.gpsApagado) {
            dibujarApagado(canvas, f, f2);
            return;
        }
        this.offR.setEmpty();
        int i = this.mapaModo;
        boolean z = i == 2;
        if (this.modoManiobraGrande) {
            fMin = Math.min(f * 0.58f, Math.max(320.0f * fDp, f * 0.45f));
        } else if (i != 1) {
            /* v172: el cuadro del GPS 3D a la derecha era demasiado pequeño.
               Ahora ocupa al menos un 50 % más: ancho hasta 360 dp (antes 240)
               y alto hasta 375 dp (antes 250). */
            fMin = Math.min(360.0f * fDp, Math.max(fDp * 240.0f, 0.39f * f));
        } else {
            fMin = Math.min(fDp * 180.0f, Math.max(140.0f * fDp, 0.2f * f));
        }
        float f3 = fDp * 14.0f;
        float f4 = (f - fMin) - f3;
        float f5 = 108.0f * fDp;
        if (z) {
            fMin2 = fDp * 66.0f;
        } else if (this.mapaModo == 1) {
            /* v172: modo «Pequeño» también un poco más grande. */
            fMin2 = Math.min(240.0f * fDp, Math.max(170.0f * fDp, (f2 - f5) - (70.0f * fDp)));
        } else {
            fMin2 = Math.min(375.0f * fDp, Math.max(220.0f * fDp, (f2 - f5) - (70.0f * fDp)));
        }
        this.mapR.set(f4, f5, fMin + f4, fMin2 + f5);
        float f6 = fDp * 28.0f;
        float fMin3 = this.modoManiobraGrande ? Math.max(150.0f * fDp, f4 - f6) : Math.min(560.0f * fDp, Math.max(150.0f * fDp, f4 - f6));
        boolean z2 = !this.gps.tieneDestino();
        float panelAlto = z2 ? 118.0f : (this.modoManiobraGrande ? 330.0f : 104.0f);
        this.panel.set(f3, f3, fMin3 + f3, (panelAlto * fDp) + f3);
        glass(canvas, this.panel, 20.0f * fDp);
        if (!z2) {
            this.searchRow.setEmpty();
            this.chipCasa.setEmpty();
            this.chipTrabajo.setEmpty();
            this.chipRecientes.setEmpty();
        this.chipCargadores.setEmpty();
            float f7 = this.panel.top + (44.0f * fDp);
            float f8 = fDp * 40.0f;
            if (!this.modoManiobraGrande || this.gps.ruta().isEmpty() || this.gps.llegado()) {
                badge(canvas, this.panel.left + f8, f7, f6, false);
                if (this.gps.llegado()) {
                    bandera(canvas, this.panel.left + f8, f7, fDp * 21.0f, this.acento);
                } else {
                    dibujarManiobra(canvas, this.panel.left + f8, f7, fDp * 22.0f, this.gps.maniobraCodigo());
                }
            }
            float f9 = this.panel.left + (78.0f * fDp);
            float f10 = (this.panel.right - f9) - (fDp * 16.0f);
            this.t.setTextAlign(Paint.Align.LEFT);
            if (this.gps.llegado()) {
                this.t.setTextSize(fDp * 21.0f);
                this.t.setColor(-11870592);
                canvas.drawText("Has llegado", f9, this.panel.top + (fDp * 42.0f), this.t);
                this.t.setTextSize(12.0f * fDp);
                this.t.setColor(-4799791);
                canvas.drawText(fit(this.gps.destinoNombre(), f10), f9, this.panel.top + (64.0f * fDp), this.t);
            } else if (this.gps.ruta().isEmpty()) {
                this.t.setTextSize(fDp * 17.0f);
                this.t.setColor(this.gps.error() ? -680437 : -1);
                if (this.gps.error()) {
                    str = "Ruta no disponible";
                } else {
                    str = this.gps.recalculando() ? "Recalculando…" : "Calculando ruta…";
                }
                canvas.drawText(fit(str, f10), f9, this.panel.top + f8, this.t);
                this.t.setTextSize(11.5f * fDp);
                this.t.setColor(-4799791);
                canvas.drawText(fit(this.gps.destinoNombre(), f10), f9, this.panel.top + (62.0f * fDp), this.t);
            } else if (this.modoManiobraGrande) {
                RectF bigR = new RectF(this.panel.left + (14.0f * fDp), this.panel.top + (14.0f * fDp), this.panel.right - (14.0f * fDp), this.panel.top + (224.0f * fDp));
                ManiobraGrande3746.dibujar(canvas, bigR, this.gps.maniobraCodigo(), this.gps.maniobraExit(), this.gps.maniobraTexto(), this.acento, !esNoche(), fDp);
                this.t.setTextAlign(Paint.Align.CENTER);
                this.t.setTextSize(26.0f * fDp);
                this.t.setColor(this.acento);
                canvas.drawText(distTxt(this.gps.maniobraDistM()), this.panel.centerX(), bigR.bottom + (30.0f * fDp), this.t);
                this.t.setTextSize(15.0f * fDp);
                this.t.setColor(-1);
                canvas.drawText(fit(this.gps.maniobraTexto(), this.panel.width() - (28.0f * fDp)), this.panel.centerX(), bigR.bottom + (54.0f * fDp), this.t);
                this.t.setTextSize(11.0f * fDp);
                this.t.setColor(-4799791);
                String strSiguienteTexto = this.gps.siguienteTexto();
                if (strSiguienteTexto == null || strSiguienteTexto.isEmpty()) {
                    strSiguienteTexto = this.gps.calle();
                }
                canvas.drawText(fit(strSiguienteTexto, this.panel.width() - (28.0f * fDp)), this.panel.centerX(), bigR.bottom + (74.0f * fDp), this.t);
                float f11 = this.panel.bottom - f3;
                float f12 = (fDp * 4.0f) + f11;
                float px = this.panel.left + (14.0f * fDp);
                float pw = this.panel.width() - (28.0f * fDp);
                this.tmp.set(px, f11, px + pw, f12);
                this.p.setColor(859356664);
                float f13 = 2.0f * fDp;
                canvas.drawRoundRect(this.tmp, f13, f13, this.p);
                this.tmp.set(px, f11, (pw * (this.gps.totalM() > 0.0d ? (float) Math.max(0.0d, Math.min(1.0d, 1.0d - (this.gps.restanteM() / this.gps.totalM()))) : 0.0f)) + px, f12);
                this.p.setColor(this.acento);
                canvas.drawRoundRect(this.tmp, f13, f13, this.p);
            } else {
                this.t.setTextSize(27.0f * fDp);
                this.t.setColor(this.acento);
                canvas.drawText(distTxt(this.gps.maniobraDistM()), f9, this.panel.top + (33.0f * fDp), this.t);
                this.t.setTextSize(15.5f * fDp);
                this.t.setColor(-1);
                canvas.drawText(fit(this.gps.maniobraTexto(), f10), f9, this.panel.top + (56.0f * fDp), this.t);
                this.t.setTextSize(fDp * 11.0f);
                this.t.setColor(-4799791);
                String strSiguienteTexto = this.gps.siguienteTexto();
                if (strSiguienteTexto == null || strSiguienteTexto.isEmpty()) {
                    strSiguienteTexto = this.gps.calle();
                }
                canvas.drawText(fit(strSiguienteTexto, f10), f9, this.panel.top + (76.0f * fDp), this.t);
                float f11 = this.panel.bottom - f3;
                float f12 = (fDp * 4.0f) + f11;
                this.tmp.set(f9, f11, f9 + f10, f12);
                this.p.setColor(859356664);
                float f13 = 2.0f * fDp;
                canvas.drawRoundRect(this.tmp, f13, f13, this.p);
                this.tmp.set(f9, f11, (f10 * (this.gps.totalM() > 0.0d ? (float) Math.max(0.0d, Math.min(1.0d, 1.0d - (this.gps.restanteM() / this.gps.totalM()))) : 0.0f)) + f9, f12);
                this.p.setColor(this.acento);
                canvas.drawRoundRect(this.tmp, f13, f13, this.p);
            }
        } else {
            float f14 = fDp * 10.0f;
            this.searchRow.set(this.panel.left + f14, this.panel.top + f14, this.panel.right - f14, this.panel.top + (66.0f * fDp));
            float f15 = fDp * 40.0f;
            float f16 = fDp * 38.0f;
            badge(canvas, this.panel.left + f15, this.panel.top + f16, fDp * 22.0f, true);
            float f17 = fDp * 18.0f;
            lupa(canvas, this.panel.left + f15, this.panel.top + f16, f17, -16379361);
            this.t.setTextAlign(Paint.Align.LEFT);
            this.t.setTextSize(f17);
            this.t.setColor(-1);
            float f18 = 90.0f * fDp;
            float f19 = 74.0f * fDp;
            canvas.drawText(fit("¿A dónde vamos?", this.searchRow.width() - f18), this.panel.left + f19, this.panel.top + (34.0f * fDp), this.t);
            this.t.setTextSize(fDp * 11.0f);
            this.t.setColor(-4799791);
            canvas.drawText(fit("Busca un lugar o elige un acceso rápido", this.searchRow.width() - f18), this.panel.left + f19, this.panel.top + (fDp * 54.0f), this.t);
            chevron(canvas, this.panel.right - (fDp * 26.0f), this.panel.top + f16, fDp * 7.0f, -10193781);
            dibujarChips(canvas, fDp);
        }
        int i2 = this.limiteVia;
        boolean z3 = i2 > 0 && this.velocidad > ((float) (i2 + this.excesoMargen));
        if (!z3) {
            this.excesoVisualDesde = 0L;
        } else if (this.excesoVisualDesde == 0) {
            this.excesoVisualDesde = SystemClock.elapsedRealtime();
        }
        if (z3 && SystemClock.elapsedRealtime() - this.excesoVisualDesde >= ((long) this.excesoHold) * 1000) {
            int iAbs = ((int) (Math.abs(Math.sin(((double) ((SystemClock.uptimeMillis() % 900) / 900.0f)) * 3.141592653589793d)) * 120.0d)) + 110;
            this.p.setStyle(Paint.Style.STROKE);
            this.p.setStrokeWidth(fDp * 4.0f);
            this.p.setColor((iAbs << 24) | 15680580);
            float f20 = fDp * 54.0f;
            canvas.drawCircle(f - f20, f20, 37.0f * fDp, this.p);
            this.p.setStyle(Paint.Style.FILL);
        }
        float f21 = fDp * 16.0f;
        glass(canvas, this.mapR, f21);
        float f22 = 8.0f * fDp;
        /* v140: la zona del mapa se guarda para que el mapa 3D de verdad
           (MapLibre) se coloque justo encima de esta caja. */
        this.rectMapaVisible.set(this.mapR.left + f22, this.mapR.top + (42.0f * fDp),
                this.mapR.right - f22, this.mapR.bottom - (26.0f * fDp));
        if (!z && !this.mapaExternoActivo) {
            this.mapa.dibujar(canvas, this.rectMapaVisible, this.gps, this.acento);
        }
        float f23 = 60.0f * fDp;
        float f24 = 48.0f * fDp;
        float f25 = fDp * 8.0f;
        float f26 = this.mapR.top + f25;
        float f27 = 9.0f * fDp;
        float f28 = this.mapR.right - f27;
        float f29 = (24.0f * fDp) + f26;
        this.powerR.set(f28 - (30.0f * fDp), f26, f28, f29);
        if (!z) {
            float f30 = fDp * 6.0f;
            this.vistaR.set((this.powerR.left - f30) - f24, f26, this.powerR.left - f30, f29);
            this.vozR.set((this.vistaR.left - f30) - f23, f26, this.vistaR.left - f30, f29);
        } else {
            this.vistaR.setEmpty();
            float f31 = fDp * 6.0f;
            this.vozR.set((this.powerR.left - f31) - f23, f26, this.powerR.left - f31, f29);
        }
        if (this.radarM >= 0.0f) {
            str2 = "RADAR · " + distTxt(this.radarM);
        } else {
            str2 = this.gps.tieneDestino() ? "RUTA GPS" : "GPS";
        }
        this.t.setTextAlign(Paint.Align.LEFT);
        this.t.setTextSize(10.5f * fDp);
        this.t.setColor(this.radarM >= 0.0f ? -680437 : this.acento);
        float f32 = fDp * 11.0f;
        canvas.drawText(fit(str2, (this.vozR.left - this.mapR.left) - f21), this.mapR.left + f32, this.mapR.top + (17.0f * fDp), this.t);
        dibujarPildoraSenal(canvas, fDp);
        botonVoz(canvas, fDp);
        if (!z) {
            boton(canvas, this.vistaR, this.mapa.vistaCompleta() ? "GPS" : "Ruta", -14800581, -1906448);
        }
        this.p.setColor(-12968668);
        canvas.drawRoundRect(this.powerR, f25, f25, this.p);
        this.p.setStyle(Paint.Style.STROKE);
        float f33 = fDp * 1.0f;
        this.p.setStrokeWidth(f33);
        this.p.setColor(1727558001);
        canvas.drawRoundRect(this.powerR, f25, f25, this.p);
        this.p.setStyle(Paint.Style.FILL);
        powerIcon(canvas, this.powerR.centerX(), this.powerR.centerY(), fDp * 6.5f, -219739);
        this.t.setTextAlign(Paint.Align.CENTER);
        this.t.setTextSize(f32);
        this.t.setColor(this.gps.error() ? -680437 : -1906448);
        canvas.drawText(fit(resumenRuta(), this.mapR.width() - f21), this.mapR.centerX(), this.mapR.bottom - f27, this.t);
        if (this.gps.tieneDestino() && !this.gps.ruta().isEmpty() && !this.gps.llegado()) {
            float f34 = 10.0f * fDp;
            this.repetirR.set((this.panel.right - f6) - f34, this.panel.top + f34, this.panel.right - f34, this.panel.top + f34 + f6);
            this.p.setColor(-15326406);
            canvas.drawRoundRect(this.repetirR, f27, f27, this.p);
            this.p.setStyle(Paint.Style.STROKE);
            this.p.setStrokeWidth(f33);
            this.p.setColor(1714994680);
            canvas.drawRoundRect(this.repetirR, f27, f27, this.p);
            this.p.setStyle(Paint.Style.FILL);
            speaker(canvas, this.repetirR.centerX() - (2.0f * fDp), this.repetirR.centerY(), fDp * 6.0f, false, this.acento);
        } else {
            this.repetirR.setEmpty();
        }
        if (esNoche()) {
            this.p.setStyle(Paint.Style.FILL);
            this.p.setColor(1509949440);
            canvas.drawRect(0.0f, 0.0f, f, f2, this.p);
        }
    }

    private void glass(Canvas canvas, RectF rectF, float f) {
        float fDp = dp();
        this.p.setStyle(Paint.Style.FILL);
        this.p.setShader(null);
        this.p.setColor(1073741824);
        float f2 = 1.5f * fDp;
        float f3 = 2.5f * fDp;
        this.tmp.set(rectF.left + f2, rectF.top + f3, rectF.right + f2, rectF.bottom + f3);
        canvas.drawRoundRect(this.tmp, f, f, this.p);
        this.p.setShader(new LinearGradient(0.0f, rectF.top, 0.0f, rectF.bottom, -233957850, -234155488, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(rectF, f, f, this.p);
        this.p.setShader(null);
        this.p.setStyle(Paint.Style.STROKE);
        this.p.setStrokeWidth(fDp * 1.2f);
        this.p.setColor(1429782008);
        canvas.drawRoundRect(rectF, f, f, this.p);
        this.p.setStyle(Paint.Style.FILL);
    }

    private void badge(Canvas canvas, float f, float f2, float f3, boolean z) {
        this.p.setStyle(Paint.Style.FILL);
        if (z) {
            this.p.setColor(this.acento);
            canvas.drawCircle(f, f2, f3, this.p);
            return;
        }
        this.p.setColor(-16379361);
        canvas.drawCircle(f, f2, f3, this.p);
        this.p.setStyle(Paint.Style.STROKE);
        this.p.setStrokeWidth(dp() * 1.6f);
        this.p.setColor(this.acento);
        canvas.drawCircle(f, f2, f3, this.p);
        this.p.setStyle(Paint.Style.FILL);
    }

    private void lupa(Canvas canvas, float f, float f2, float f3, int i) {
        this.p.setStyle(Paint.Style.STROKE);
        this.p.setStrokeWidth(dp() * 2.4f);
        this.p.setStrokeCap(Paint.Cap.ROUND);
        this.p.setColor(i);
        float f4 = 0.15f * f3;
        canvas.drawCircle(f - f4, f2 - f4, 0.45f * f3, this.p);
        float f5 = 0.2f * f3;
        float f6 = f3 * 0.65f;
        canvas.drawLine(f + f5, f2 + f5, f + f6, f2 + f6, this.p);
        this.p.setStyle(Paint.Style.FILL);
    }

    private void chevron(Canvas canvas, float f, float f2, float f3, int i) {
        this.p.setStyle(Paint.Style.STROKE);
        this.p.setStrokeWidth(dp() * 2.0f);
        this.p.setStrokeCap(Paint.Cap.ROUND);
        this.p.setColor(i);
        float f4 = f - (0.4f * f3);
        float f5 = f + (0.5f * f3);
        canvas.drawLine(f4, f2 - f3, f5, f2, this.p);
        canvas.drawLine(f5, f2, f4, f2 + f3, this.p);
        this.p.setStyle(Paint.Style.FILL);
    }

    private void dibujarChips(Canvas canvas, float f) {
        float f2 = this.panel.top + (76.0f * f);
        float f3 = f * 30.0f;
        float f4 = this.panel.left + (14.0f * f);
        float f5 = f * 8.0f;
        RutaEvApi.Lugar lugarFavorito = this.destinos.favorito("casa");
        RutaEvApi.Lugar lugarFavorito2 = this.destinos.favorito("trabajo");
        float fChip = chip(canvas, chip(canvas, f4, f2, f3, this.chipCasa, 0, lugarFavorito != null ? "Casa" : "+ Casa", lugarFavorito != null) + f5, f2, f3, this.chipTrabajo, 1, lugarFavorito2 != null ? "Trabajo" : "+ Trabajo", lugarFavorito2 != null) + f5;
        /* v128: «Cargadores» va antes que «Recientes»; si no cabe, se cae
           Recientes (a Cargadores se llega igual desde las ayudas). */
        if ((96.0f * f) + fChip < this.panel.right - (12.0f * f)) {
            fChip = chip(canvas, fChip, f2, f3, this.chipCargadores, 3, "Cargadores", false) + f5;
        } else {
            this.chipCargadores.setEmpty();
        }
        if ((90.0f * f) + fChip < this.panel.right - (12.0f * f)) {
            chip(canvas, fChip, f2, f3, this.chipRecientes, 2, "Recientes", false);
        } else {
            this.chipRecientes.setEmpty();
        this.chipCargadores.setEmpty();
        }
    }

    private float chip(Canvas canvas, float f, float f2, float f3, RectF rectF, int i, String str, boolean z) {
        float fDp = dp();
        this.t.setTextSize(12.0f * fDp);
        rectF.set(f, f2, (14.0f * fDp) + (6.0f * fDp) + this.t.measureText(str) + (14.0f * fDp) + f, f2 + f3);
        this.p.setColor(z ? -15326406 : -15656404);
        float f4 = f3 / 2.0f;
        canvas.drawRoundRect(rectF, f4, f4, this.p);
        this.p.setStyle(Paint.Style.STROKE);
        this.p.setStrokeWidth(1.0f * fDp);
        this.p.setColor(z ? 1714994680 : 859356664);
        canvas.drawRoundRect(rectF, f4, f4, this.p);
        this.p.setStyle(Paint.Style.FILL);
        float f5 = (15.0f * fDp) + f;
        float f6 = f2 + f4;
        int i2 = z ? this.acento : -7035976;
        if (i == 0) {
            casaIcon(canvas, f5, f6, fDp * 4.6f, i2);
        } else if (i == 1) {
            maletinIcon(canvas, f5, f6, fDp * 4.6f, i2);
        } else if (i == 3) {
            rayoIcon(canvas, f5, f6, fDp * 4.6f, i2);
        } else {
            relojIcon(canvas, f5, f6, fDp * 4.6f, i2);
        }
        this.t.setTextAlign(Paint.Align.LEFT);
        this.t.setColor(z ? -1906448 : -4799791);
        canvas.drawText(str, f + (fDp * 23.0f), f6 + (this.t.getTextSize() * 0.35f), this.t);
        return rectF.right;
    }

    /* v128: rayo del chip «Cargadores». */
    private void rayoIcon(Canvas canvas, float f, float f2, float f3, int i) {
        this.p.setColor(i);
        this.p.setStyle(Paint.Style.FILL);
        this.icono.reset();
        this.icono.moveTo(f + (0.25f * f3), f2 - f3);
        this.icono.lineTo(f - (0.55f * f3), f2 + (0.1f * f3));
        this.icono.lineTo(f - (0.05f * f3), f2 + (0.1f * f3));
        this.icono.lineTo(f - (0.3f * f3), f2 + f3);
        this.icono.lineTo(f + (0.55f * f3), f2 - (0.15f * f3));
        this.icono.lineTo(f + (0.05f * f3), f2 - (0.15f * f3));
        this.icono.close();
        canvas.drawPath(this.icono, this.p);
    }

    private void casaIcon(Canvas canvas, float f, float f2, float f3, int i) {
        this.p.setColor(i);
        this.icono.reset();
        this.icono.moveTo(f, f2 - f3);
        float f4 = f2 - (0.1f * f3);
        this.icono.lineTo(f + f3, f4);
        float f5 = 0.6f * f3;
        float f6 = f + f5;
        this.icono.lineTo(f6, f4);
        float f7 = f2 + f3;
        this.icono.lineTo(f6, f7);
        float f8 = f - f5;
        this.icono.lineTo(f8, f7);
        this.icono.lineTo(f8, f4);
        this.icono.lineTo(f - f3, f4);
        this.icono.close();
        canvas.drawPath(this.icono, this.p);
    }

    private void maletinIcon(Canvas canvas, float f, float f2, float f3, int i) {
        this.p.setColor(i);
        float f4 = f2 - (0.5f * f3);
        canvas.drawRoundRect(f - f3, f4, f + f3, f2 + (0.8f * f3), dp() * 2.0f, dp() * 2.0f, this.p);
        this.p.setStyle(Paint.Style.STROKE);
        this.p.setStrokeWidth(dp() * 1.4f);
        float f5 = 0.4f * f3;
        canvas.drawRect(f - f5, f2 - (f3 * 0.9f), f + f5, f4, this.p);
        this.p.setStyle(Paint.Style.FILL);
    }

    private void relojIcon(Canvas canvas, float f, float f2, float f3, int i) {
        this.p.setStyle(Paint.Style.STROKE);
        this.p.setStrokeWidth(dp() * 1.6f);
        this.p.setColor(i);
        canvas.drawCircle(f, f2, f3, this.p);
        canvas.drawLine(f, f2, f, f2 - (0.55f * f3), this.p);
        canvas.drawLine(f, f2, f + (0.45f * f3), f2 + (f3 * 0.2f), this.p);
        this.p.setStyle(Paint.Style.FILL);
    }

    private void dibujarPildoraSenal(Canvas canvas, float f) {
        String strSenalCorta = senalCorta();
        int iSenalColor = senalColor();
        this.t.setTextSize(9.5f * f);
        float f2 = 40.0f * f;
        float f3 = 16.0f * f;
        float fMin = Math.min(this.t.measureText(strSenalCorta) + f2, (this.vozR.left - this.mapR.left) - f3);
        float f4 = 10.0f * f;
        this.tmp.set(this.mapR.left + f4, this.mapR.top + (20.0f * f), this.mapR.left + f4 + fMin, this.mapR.top + f2);
        this.senalR.set(this.tmp);
        this.p.setColor(-15656404);
        canvas.drawRoundRect(this.tmp, f4, f4, this.p);
        this.p.setStyle(Paint.Style.STROKE);
        this.p.setStrokeWidth(1.0f * f);
        this.p.setColor(1714994680);
        canvas.drawRoundRect(this.tmp, f4, f4, this.p);
        this.p.setStyle(Paint.Style.FILL);
        this.p.setColor(iSenalColor);
        float f5 = 9.0f * f;
        canvas.drawCircle(this.tmp.left + f5, this.tmp.centerY(), 3.0f * f, this.p);
        this.t.setTextAlign(Paint.Align.LEFT);
        this.t.setColor(-1906448);
        canvas.drawText(fit(strSenalCorta, fMin - (36.0f * f)), this.tmp.left + f3, this.tmp.centerY() + (this.t.getTextSize() * 0.35f), this.t);
        chevron(canvas, this.tmp.right - f5, this.tmp.centerY(), f * 4.0f, -7035976);
    }

    private void botonVoz(Canvas canvas, float f) {
        boolean zSilenciado = this.voz.silenciado();
        int i = zSilenciado ? -14405052 : this.acento;
        int i2 = zSilenciado ? -1906448 : -16379361;
        this.p.setColor(i);
        float f2 = 8.0f * f;
        canvas.drawRoundRect(this.vozR, f2, f2, this.p);
        speaker(canvas, this.vozR.left + (14.0f * f), this.vozR.centerY(), f * 7.0f, zSilenciado, i2);
        this.t.setTextAlign(Paint.Align.LEFT);
        this.t.setTextSize(10.5f * f);
        this.t.setColor(i2);
        canvas.drawText(zSilenciado ? "Sil" : "Voz", this.vozR.left + (f * 26.0f), this.vozR.centerY() + (this.t.getTextSize() * 0.35f), this.t);
    }

    private void speaker(Canvas canvas, float f, float f2, float f3, boolean z, int i) {
        this.p.setColor(i);
        this.icono.reset();
        float f4 = 0.9f * f3;
        float f5 = f - f4;
        float f6 = 0.35f * f3;
        float f7 = f2 - f6;
        this.icono.moveTo(f5, f7);
        float f8 = f - (0.4f * f3);
        this.icono.lineTo(f8, f7);
        float f9 = f + (0.1f * f3);
        float f10 = 0.8f * f3;
        this.icono.lineTo(f9, f2 - f10);
        this.icono.lineTo(f9, f2 + f10);
        float f11 = f2 + f6;
        this.icono.lineTo(f8, f11);
        this.icono.lineTo(f5, f11);
        this.icono.close();
        canvas.drawPath(this.icono, this.p);
        this.p.setStyle(Paint.Style.STROKE);
        this.p.setStrokeWidth(dp() * 1.5f);
        this.p.setStrokeCap(Paint.Cap.ROUND);
        if (z) {
            float f12 = f + f6;
            float f13 = 0.5f * f3;
            float f14 = f2 - f13;
            float f15 = f + (0.95f * f3);
            float f16 = f2 + f13;
            canvas.drawLine(f12, f14, f15, f16, this.p);
            canvas.drawLine(f15, f14, f12, f16, this.p);
        } else {
            float f17 = 0.7f * f3;
            canvas.drawArc(f - (0.2f * f3), f2 - f17, f + f4, f2 + f17, -45.0f, 90.0f, false, this.p);
        }
        this.p.setStyle(Paint.Style.FILL);
    }

    private void bandera(Canvas canvas, float f, float f2, float f3, int i) {
        this.p.setColor(i);
        this.p.setStyle(Paint.Style.STROKE);
        this.p.setStrokeWidth(dp() * 2.2f);
        float f4 = f - (0.4f * f3);
        float f5 = f2 - f3;
        canvas.drawLine(f4, f2 + f3, f4, f5, this.p);
        this.p.setStyle(Paint.Style.FILL);
        canvas.drawRect(f4, f5, f + (0.7f * f3), f2 - (f3 * 0.3f), this.p);
    }

    private void dibujarManiobra(Canvas canvas, float f, float f2, float f3, int i) {
        this.p.setColor(this.acento);
        this.p.setStyle(Paint.Style.FILL);
        canvas.save();
        canvas.translate(f, f2);
        float f4 = f3 * 0.3f;
        if (i == 9) {
            bandera(canvas, 0.0f, 0.0f, f3, this.acento);
        } else if (i == 8) {
            this.p.setStyle(Paint.Style.STROKE);
            this.p.setStrokeWidth(f4);
            this.p.setStrokeCap(Paint.Cap.BUTT);
            this.p.setStrokeJoin(Paint.Join.ROUND);
            float f5 = -f3;
            float f6 = f5 * 0.08f;
            float f7 = f3 * 0.14f;
            canvas.drawCircle(f6, f7, f3 * 0.42f, this.p);
            canvas.drawLine(f6, f3 * 0.96f, f6, f3 * 0.56f, this.p);
            canvas.drawLine(f3 * 0.34f, f7, f3 * 0.58f, f7, this.p);
            this.p.setStyle(Paint.Style.FILL);
            this.icono.reset();
            float f8 = 0.52f * f3;
            this.icono.moveTo(f8, f5 * 0.24f);
            this.icono.lineTo(0.99f * f3, f7);
            this.icono.lineTo(f8, f8);
            this.icono.close();
            canvas.drawPath(this.icono, this.p);
        } else {
            float f9 = 0.62f;
            if (i == 7) {
                this.p.setStyle(Paint.Style.STROKE);
                this.p.setStrokeWidth(f4);
                this.p.setStrokeCap(Paint.Cap.BUTT);
                this.icono.reset();
                float f10 = f3 * 0.42f;
                float f11 = f3 * 0.96f;
                this.icono.moveTo(f10, f11);
                this.icono.lineTo(f10, 0.02f * f3);
                float f12 = -f3;
                float f13 = 0.42f * f12;
                this.icono.arcTo(new RectF(f13, 0.62f * f12, f10, 0.66f * f3), 0.0f, -180.0f, false);
                this.icono.lineTo(f13, 0.28f * f3);
                canvas.drawPath(this.icono, this.p);
                this.p.setStyle(Paint.Style.FILL);
                this.icono.reset();
                float f14 = f3 * 0.24f;
                this.icono.moveTo(0.8f * f12, f14);
                this.icono.lineTo(f12 * 0.04f, f14);
                this.icono.lineTo(f13, f11);
                this.icono.close();
                canvas.drawPath(this.icono, this.p);
            } else {
                if (i == 1 || i == 2) {
                    float f15 = i == 1 ? -1.0f : 1.0f;
                    float f16 = (-f3) * 0.1f;
                    this.p.setStyle(Paint.Style.STROKE);
                    this.p.setStrokeWidth(f4);
                    this.p.setStrokeCap(Paint.Cap.BUTT);
                    this.p.setStrokeJoin(Paint.Join.ROUND);
                    this.icono.reset();
                    float f17 = (-f15) * f3 * 0.36f;
                    this.icono.moveTo(f17, 0.96f * f3);
                    this.icono.lineTo(f17, f16);
                    float f18 = f15 * f3;
                    this.icono.lineTo(0.24f * f18, f16);
                    canvas.drawPath(this.icono, this.p);
                    this.p.setStyle(Paint.Style.FILL);
                    this.icono.reset();
                    float f19 = 0.2f * f18;
                    float f20 = 0.46f * f3;
                    this.icono.moveTo(f19, f16 - f20);
                    this.icono.lineTo(f18 * 0.98f, f16);
                    this.icono.lineTo(f19, f16 + f20);
                    this.icono.close();
                    canvas.drawPath(this.icono, this.p);
                } else if (i == 13) {
                    this.p.setStyle(Paint.Style.STROKE);
                    this.p.setStrokeWidth(f4);
                    this.p.setStrokeCap(Paint.Cap.BUTT);
                    this.p.setStrokeJoin(Paint.Join.ROUND);
                    float f21 = 0.34f * f3;
                    canvas.drawLine(0.0f, f3 * 0.96f, 0.0f, f21, this.p);
                    int i2 = -1;
                    for (int i3 = 1; i2 <= i3; i3 = 1) {
                        float f22 = i2 * f3;
                        float f23 = f22 * 0.26f;
                        float f24 = -f3;
                        float f25 = f24 * 0.18f;
                        float f26 = f22 * f9;
                        float f27 = f24 * f9;
                        canvas.drawLine(0.0f, f21, f23, f25, this.p);
                        float f28 = f26 - f23;
                        float f29 = f27 - f25;
                        float fHypot = (float) Math.hypot(f28, f29);
                        float f30 = ((-f29) / fHypot) * f3 * 0.3f;
                        float f31 = (f28 / fHypot) * f3 * 0.3f;
                        this.p.setStyle(Paint.Style.FILL);
                        this.icono.reset();
                        this.icono.moveTo(f26, f27);
                        this.icono.lineTo(f23 + f30, f25 + f31);
                        this.icono.lineTo(f23 - f30, f25 - f31);
                        this.icono.close();
                        canvas.drawPath(this.icono, this.p);
                        this.p.setStyle(Paint.Style.STROKE);
                        i2 += 2;
                        f9 = 0.62f;
                    }
                    this.p.setStyle(Paint.Style.FILL);
                } else {
                    float f32 = i == 3 ? -40.0f : 0.0f;
                    if (i == 4) {
                        f32 = 40.0f;
                    }
                    if (i == 5) {
                        f32 = -140.0f;
                    }
                    if (i == 6) {
                        f32 = 140.0f;
                    }
                    if (i == 10 || i == 12 || i == 11) {
                        f32 = 35.0f;
                    }
                    canvas.rotate(f32);
                    flechaRecta(canvas, f3);
                }
            }
        }
        canvas.restore();
        this.p.setStyle(Paint.Style.FILL);
        this.p.setStrokeCap(Paint.Cap.BUTT);
    }

    private void flechaRecta(Canvas canvas, float f) {
        this.p.setStyle(Paint.Style.FILL);
        this.icono.reset();
        float f2 = -f;
        this.icono.moveTo(0.0f, f2 * 0.96f);
        float f3 = 0.14f * f2;
        this.icono.lineTo(f * 0.64f, f3);
        float f4 = f * 0.26f;
        this.icono.lineTo(f4, f3);
        float f5 = f * 0.96f;
        this.icono.lineTo(f4, f5);
        float f6 = 0.26f * f2;
        this.icono.lineTo(f6, f5);
        this.icono.lineTo(f6, f3);
        this.icono.lineTo(f2 * 0.64f, f3);
        this.icono.close();
        canvas.drawPath(this.icono, this.p);
    }

    private void powerIcon(Canvas canvas, float f, float f2, float f3, int i) {
        this.p.setStyle(Paint.Style.STROKE);
        this.p.setStrokeWidth(dp() * 1.9f);
        this.p.setStrokeCap(Paint.Cap.ROUND);
        this.p.setColor(i);
        canvas.drawArc(f - f3, f2 - f3, f + f3, f2 + f3, -60.0f, 300.0f, false, this.p);
        canvas.drawLine(f, f2 - (1.25f * f3), f, f2 - (f3 * 0.15f), this.p);
        this.p.setStyle(Paint.Style.FILL);
        this.p.setStrokeCap(Paint.Cap.BUTT);
    }

    private void dibujarApagado(Canvas canvas, float f, float f2) {
        float fDp = dp();
        this.panel.setEmpty();
        this.mapR.setEmpty();
        /* GPS apagado: la caja del mapa ya no existe. Sin esto, rectMapaVisible
           conservaba la última posición y el mapa 3D seguía pintado encima. */
        this.rectMapaVisible.setEmpty();
        this.vozR.setEmpty();
        this.vistaR.setEmpty();
        this.senalR.setEmpty();
        this.repetirR.setEmpty();
        this.powerR.setEmpty();
        this.searchRow.setEmpty();
        this.chipCasa.setEmpty();
        this.chipTrabajo.setEmpty();
        this.chipRecientes.setEmpty();
        this.chipCargadores.setEmpty();
        float f3 = 14.0f * fDp;
        this.offR.set(f3, f3, (212.0f * fDp) + f3, (48.0f * fDp) + f3);
        glass(canvas, this.offR, 16.0f * fDp);
        powerIcon(canvas, this.offR.left + (26.0f * fDp), this.offR.centerY(), fDp * 9.0f, -7035976);
        this.t.setTextAlign(Paint.Align.LEFT);
        this.t.setTextSize(f3);
        this.t.setColor(-1906448);
        float f4 = 46.0f * fDp;
        canvas.drawText("GPS apagado", this.offR.left + f4, this.offR.centerY() - (2.0f * fDp), this.t);
        this.t.setTextSize(10.5f * fDp);
        this.t.setColor(this.acento);
        canvas.drawText("Toca para encender", this.offR.left + f4, this.offR.centerY() + (13.0f * fDp), this.t);
        chevron(canvas, this.offR.right - (15.0f * fDp), this.offR.centerY(), fDp * 5.0f, -10193781);
        if (esNoche()) {
            this.p.setStyle(Paint.Style.FILL);
            this.p.setColor(1509949440);
            canvas.drawRect(0.0f, 0.0f, f, f2, this.p);
        }
    }

    private String resumenRuta() {
        String str;
        ArrayList<double[]> arrayListRuta = this.gps.ruta();
        if (this.gps.llegado()) {
            return "Has llegado";
        }
        if (this.gps.tieneDestino() && arrayListRuta != null && !arrayListRuta.isEmpty()) {
            long jMax = Math.max(0L, Math.round((this.gps.etaS() - (System.currentTimeMillis() / 1000.0d)) / 60.0d));
            if (this.gps.etaS() > 0.0d) {
                str = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date((long) (this.gps.etaS() * 1000.0d)));
            } else {
                str = "--:--";
            }
            return distTxt(this.gps.restanteM()) + " · " + jMax + " min · " + str;
        }
        if (this.gps.tieneDestino()) {
            return this.gps.error() ? "Ruta no disponible" : "Calculando ruta…";
        }
        return "Sin ruta activa";
    }

    private String senalCorta() {
        if (this.gps.ultima() == null) {
            return "Sin GPS";
        }
        if (this.gps.gpsAntiguo()) {
            return "Sin señal";
        }
        return this.gps.precisionM() > 80.0f ? "GPS débil" : "GPS OK";
    }

    private int senalColor() {
        if (this.gps.ultima() == null || this.gps.gpsAntiguo()) {
            return -495247;
        }
        return this.gps.precisionM() > 80.0f ? -680437 : -11870592;
    }

    private void boton(Canvas canvas, RectF rectF, String str, int i, int i2) {
        this.p.setColor(i);
        canvas.drawRoundRect(rectF, dp() * 8.0f, dp() * 8.0f, this.p);
        this.t.setTextAlign(Paint.Align.CENTER);
        this.t.setTextSize(dp() * 10.5f);
        this.t.setColor(i2);
        canvas.drawText(str, rectF.centerX(), rectF.centerY() + (this.t.getTextSize() * 0.35f), this.t);
    }

    public void buscarDestino() {
        Dialog dialog;
        float f;
        boolean z;
        if (this.buscando) {
            return;
        }
        Context context = this.ui;
        if ((context instanceof Activity) && ((Activity) context).isFinishing()) {
            return;
        }
        this.buscando = true;
        /* P2 (B1): en marcha, diálogo simplificado sin teclado ni EditText. */
        if (enMarcha()) {
            buscarDestinoEnMarcha();
            return;
        }
        final float fDp = dp();
        Dialog dialog2 = new Dialog(this.ui);
        dialog2.requestWindowFeature(1);
        LinearLayout linearLayout = new LinearLayout(this.ui);
        linearLayout.setOrientation(1);
        int i = (int) (fDp * 18.0f);
        linearLayout.setPadding(i, i, i, i);
        linearLayout.setBackground(rounded(-233957850, 24.0f * fDp, 1429782008, 1.2f * fDp));
        LinearLayout linearLayout2 = new LinearLayout(this.ui);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        TextView textView = new TextView(this.ui);
        textView.setText("¿A dónde vamos?");
        textView.setTextSize(20.0f);
        textView.setTextColor(-1);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout2.addView(textView, new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView textView2 = new TextView(this.ui);
        textView2.setText("✕");
        textView2.setTextSize(18.0f);
        textView2.setTextColor(-7035976);
        int i2 = (int) (10.0f * fDp);
        int i3 = (int) (4.0f * fDp);
        textView2.setPadding(i2, i3, i2, i3);
        textView2.setOnClickListener(new NavegacionEscena3741$$ExternalSyntheticLambda7(dialog2));
        linearLayout2.addView(textView2);
        linearLayout.addView(linearLayout2);
        TextView textView3 = new TextView(this.ui);
        textView3.setText("Busca un lugar o elige un acceso rápido. Mantén pulsado un destino para guardarlo.");
        textView3.setTextSize(11.5f);
        textView3.setTextColor(-7035976);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = i3;
        linearLayout.addView(textView3, layoutParams);
        LinearLayout linearLayout3 = new LinearLayout(this.ui);
        linearLayout3.setOrientation(0);
        linearLayout3.setGravity(16);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        float f2 = fDp * 14.0f;
        int i4 = (int) f2;
        layoutParams2.topMargin = i4;
        final EditText editText = new EditText(this.ui);
        editText.setHint("Dirección o lugar");
        editText.setSingleLine(true);
        editText.setTextSize(16.0f);
        editText.setTextColor(-1);
        editText.setHintTextColor(-10193781);
        int i5 = (int) (fDp * 12.0f);
        editText.setPadding(i4, i5, i4, i5);
        float f3 = fDp * 1.0f;
        editText.setBackground(rounded(-15656404, f2, 859356664, f3));
        editText.setImeOptions(3);
        linearLayout3.addView(editText, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button = new Button(this.ui);
        button.setText("Buscar");
        button.setAllCaps(false);
        button.setTextSize(15.0f);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setTextColor(-16379361);
        button.setBackground(rounded(this.acento, f2, 0, 0.0f));
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-2, -2);
        layoutParams3.leftMargin = i2;
        linearLayout3.addView(button, layoutParams3);
        linearLayout.addView(linearLayout3, layoutParams2);
        final ProgressBar progressBar = new ProgressBar(this.ui, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setIndeterminate(true);
        progressBar.setVisibility(8);
        try {
            progressBar.getIndeterminateDrawable().setColorFilter(this.acento, PorterDuff.Mode.SRC_IN);
        } catch (Exception e) {
        }
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-1, (int) (6.0f * fDp));
        layoutParams4.topMargin = i2;
        linearLayout.addView(progressBar, layoutParams4);
        LinearLayout linearLayout4 = new LinearLayout(this.ui);
        linearLayout4.setOrientation(0);
        LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams5.topMargin = i5;
        final RutaEvApi.Lugar lugarFavorito = this.destinos.favorito("casa");
        final RutaEvApi.Lugar lugarFavorito2 = this.destinos.favorito("trabajo");
        Button buttonQuickButton = quickButton(lugarFavorito == null ? "+ Casa" : "Casa", lugarFavorito != null);
        Button buttonQuickButton2 = quickButton(lugarFavorito2 == null ? "+ Trabajo" : "Trabajo", lugarFavorito2 != null);
        linearLayout4.addView(buttonQuickButton, new LinearLayout.LayoutParams(0, -2, 1.0f));
        LinearLayout.LayoutParams layoutParams6 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams6.leftMargin = i2;
        linearLayout4.addView(buttonQuickButton2, layoutParams6);
        Button buttonCargadores = quickButton("Cargadores", false);
        LinearLayout.LayoutParams layoutParamsCarga = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParamsCarga.leftMargin = i2;
        linearLayout4.addView(buttonCargadores, layoutParamsCarga);
        layoutParams5.topMargin = i5;
        linearLayout.addView(linearLayout4, layoutParams5);
        buttonQuickButton.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741$$ExternalSyntheticLambda11
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                NavegacionEscena3741.this.m8xb8293624(lugarFavorito, view);
            }
        });
        buttonQuickButton2.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741$$ExternalSyntheticLambda12
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                NavegacionEscena3741.this.m9x2da35c65(lugarFavorito2, view);
            }
        });
        buttonCargadores.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                NavegacionEscena3741.this.abrirCargadores();
            }
        });
        ScrollView scrollView = new ScrollView(this.ui);
        scrollView.setFillViewport(true);
        LinearLayout linearLayout5 = new LinearLayout(this.ui);
        linearLayout5.setOrientation(1);
        scrollView.addView(linearLayout5);
        LinearLayout.LayoutParams layoutParams7 = new LinearLayout.LayoutParams(-1, (int) Math.min(280.0f * fDp, this.ctx.getResources().getDisplayMetrics().heightPixels * 0.42f));
        layoutParams7.topMargin = i4;
        linearLayout.addView(scrollView, layoutParams7);
        this.dpRecientes = fDp;
        this.cajaRecientes = new LinearLayout(this.ui);
        this.cajaRecientes.setOrientation(1);
        linearLayout5.addView(this.cajaRecientes);
        pintarRecientes();
        final TextView textViewSection = section("Resultados", fDp);
        textViewSection.setVisibility(8);
        linearLayout5.addView(textViewSection);
        final LinearLayout linearLayout6 = new LinearLayout(this.ui);
        linearLayout6.setOrientation(1);
        linearLayout5.addView(linearLayout6);
        LinearLayout linearLayout7 = new LinearLayout(this.ui);
        linearLayout7.setOrientation(0);
        linearLayout7.setGravity(16);
        LinearLayout.LayoutParams layoutParams8 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams8.topMargin = i4;
        if (this.gps.tieneDestino()) {
            Button button2 = new Button(this.ui);
            button2.setText("Borrar ruta");
            button2.setAllCaps(false);
            button2.setTextSize(14.0f);
            button2.setTextColor(-495247);
            f = f3;
            button2.setBackground(rounded(871919985, f2, 1442345329, f));
            final Dialog dialog3 = dialog2;
            button2.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741$$ExternalSyntheticLambda13
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    NavegacionEscena3741.this.m10xa31d82a6(dialog3, view);
                }
            });
            z = false;
            linearLayout7.addView(button2, new LinearLayout.LayoutParams(0, -2, 1.0f));
            dialog = dialog3;
        } else {
            dialog = dialog2;
            f = f3;
            z = false;
            linearLayout7.addView(new TextView(this.ui), new LinearLayout.LayoutParams(0, -2, 1.0f));
        }
        Button button3 = new Button(this.ui);
        button3.setText("Cerrar");
        button3.setAllCaps(z);
        button3.setTextSize(14.0f);
        button3.setTextColor(-1906448);
        button3.setBackground(rounded(-14800581, f2, 859356664, f));
        button3.setOnClickListener(new NavegacionEscena3741$$ExternalSyntheticLambda7(dialog));
        LinearLayout.LayoutParams layoutParams9 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams9.leftMargin = i2;
        linearLayout7.addView(button3, layoutParams9);
        linearLayout.addView(linearLayout7, layoutParams8);
        dialog.setContentView(linearLayout);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(0));
            window.setDimAmount(0.65f);
            window.setLayout((int) Math.min(620.0f * fDp, this.ctx.getResources().getDisplayMetrics().widthPixels * 0.92f), -2);
            window.setSoftInputMode(16);
        }
        dialog.setOnDismissListener(new DialogInterface.OnDismissListener() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741$$ExternalSyntheticLambda14
            @Override // android.content.DialogInterface.OnDismissListener
            public final void onDismiss(DialogInterface dialogInterface) {
                NavegacionEscena3741.this.m11x8e11cf28(dialogInterface);
            }
        });
        this.dialogoBuscar = dialog;
        final Dialog dialog4 = dialog;
        final Runnable runnable = new Runnable() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741$$ExternalSyntheticLambda15
            @Override // java.lang.Runnable
            public final void run() {
                NavegacionEscena3741.this.m15x63fa682c(editText, progressBar, linearLayout6, textViewSection, dialog4, fDp);
            }
        };
        button.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741$$ExternalSyntheticLambda16
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                runnable.run();
            }
        });
        editText.setOnEditorActionListener(new TextView.OnEditorActionListener() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741$$ExternalSyntheticLambda17
            @Override // android.widget.TextView.OnEditorActionListener
            public final boolean onEditorAction(TextView textView5, int i9, KeyEvent keyEvent) {
                return NavegacionEscena3741.lambda$buscarDestino$11(runnable, textView5, i9, keyEvent);
            }
        });
        dialog.show();
    }

    /* JADX INFO: renamed from: lambda$buscarDestino$1$com-nebulosa-carlauncher-NavegacionEscena3741, reason: not valid java name */
    /* synthetic */ void m8xb8293624(RutaEvApi.Lugar lugar, View view) {
        if (lugar != null) {
            seleccionar(lugar);
        } else {
            toast("Busca un destino y mantén pulsado para guardarlo como Casa");
        }
    }

    /* JADX INFO: renamed from: lambda$buscarDestino$2$com-nebulosa-carlauncher-NavegacionEscena3741, reason: not valid java name */
    /* synthetic */ void m9x2da35c65(RutaEvApi.Lugar lugar, View view) {
        if (lugar != null) {
            seleccionar(lugar);
        } else {
            toast("Busca un destino y mantén pulsado para guardarlo como Trabajo");
        }
    }

    /* JADX INFO: renamed from: lambda$buscarDestino$3$com-nebulosa-carlauncher-NavegacionEscena3741, reason: not valid java name */
    /* synthetic */ void m10xa31d82a6(Dialog dialog, View view) {
        borrarRuta();
        dialog.dismiss();
    }

    /* JADX INFO: renamed from: lambda$buscarDestino$5$com-nebulosa-carlauncher-NavegacionEscena3741, reason: not valid java name */
    /* synthetic */ void m11x8e11cf28(DialogInterface dialogInterface) {
        this.buscando = false;
        this.dialogoBuscar = null;
        this.handler.removeCallbacks(this.ocultarDeshacer);
        this.barraDeshacer = null;
        this.cajaRecientes = null;
    }

    /* JADX INFO: renamed from: lambda$buscarDestino$9$com-nebulosa-carlauncher-NavegacionEscena3741, reason: not valid java name */
    /* synthetic */ void m15x63fa682c(EditText editText, final ProgressBar progressBar, final LinearLayout linearLayout, final TextView textView, final Dialog dialog, final float f) {
        InputMethodManager inputMethodManager = (InputMethodManager) editText.getContext().getSystemService("input_method");
        if (inputMethodManager != null) {
            inputMethodManager.hideSoftInputFromWindow(editText.getWindowToken(), 0);
            editText.clearFocus();
        }
        final String strTrim = editText.getText().toString().trim();
        if (strTrim.isEmpty()) {
            return;
        }
        ViewParent parent = linearLayout.getParent();
        if (parent instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup) parent;
            int childCount = viewGroup.getChildCount() - 2;
            for (int i = 0; i < childCount; i++) {
                View childAt = viewGroup.getChildAt(i);
                if (childAt != null) {
                    childAt.setVisibility(8);
                }
            }
        }
        progressBar.setVisibility(0);
        linearLayout.removeAllViews();
        textView.setVisibility(8);
        this.io.execute(new Runnable() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                NavegacionEscena3741.this.m14xee8041eb(strTrim, progressBar, dialog, textView, linearLayout, f);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$buscarDestino$8$com-nebulosa-carlauncher-NavegacionEscena3741, reason: not valid java name */
    /* synthetic */ void m14xee8041eb(String str, final ProgressBar progressBar, final Dialog dialog, final TextView textView, final LinearLayout linearLayout, final float f) {
        try {
            Location locationUltima = this.gps.ultima();
            final List<RutaEvApi.Lugar> listBuscarLugares = RutaEvApi.buscarLugares(str, locationUltima != null ? locationUltima.getLatitude() : 40.4168d, locationUltima != null ? locationUltima.getLongitude() : -3.7038d);
            uiMain(new Runnable() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741$$ExternalSyntheticLambda20
                @Override // java.lang.Runnable
                public final void run() {
                    NavegacionEscena3741.this.m12x38bf569(progressBar, dialog, listBuscarLugares, textView, linearLayout, f);
                }
            });
        } catch (Exception e) {
            uiMain(new Runnable() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741$$ExternalSyntheticLambda21
                @Override // java.lang.Runnable
                public final void run() {
                    NavegacionEscena3741.this.m13x79061baa(progressBar);
                }
            });
        }
    }

    /* JADX INFO: renamed from: lambda$buscarDestino$6$com-nebulosa-carlauncher-NavegacionEscena3741, reason: not valid java name */
    /* synthetic */ void m12x38bf569(ProgressBar progressBar, Dialog dialog, List list, TextView textView, LinearLayout linearLayout, float f) {
        progressBar.setVisibility(8);
        if (dialog.isShowing()) {
            if (list == null || list.isEmpty()) {
                textView.setText("Sin resultados. Prueba a añadir la ciudad.");
                textView.setVisibility(0);
                toast("Sin resultados");
            } else {
                textView.setVisibility(0);
                Iterator it = list.iterator();
                while (it.hasNext()) {
                    linearLayout.addView(filaDestino((RutaEvApi.Lugar) it.next(), f));
                }
            }
        }
    }

    /* JADX INFO: renamed from: lambda$buscarDestino$7$com-nebulosa-carlauncher-NavegacionEscena3741, reason: not valid java name */
    /* synthetic */ void m13x79061baa(ProgressBar progressBar) {
        progressBar.setVisibility(8);
        toast("No se pudo buscar. Revisa la conexión.");
    }

    static /* synthetic */ boolean lambda$buscarDestino$11(Runnable runnable, TextView textView, int i, KeyEvent keyEvent) {
        if (i == 3) {
            runnable.run();
            return true;
        }
        return false;
    }

    /* --- P2 (B1): diálogo de destino simplificado mientras se está en marcha.
       Sin EditText ni teclado: Casa/Trabajo grandes, hasta 4 recientes grandes
       y dictado por voz (B2). Con el coche parado se usa el diálogo completo. --- */
    private void buscarDestinoEnMarcha() {
        final float fDp = dp();
        final Dialog dialog = new Dialog(this.ui);
        dialog.requestWindowFeature(1);
        LinearLayout linearLayout = new LinearLayout(this.ui);
        linearLayout.setOrientation(1);
        int i = (int) (fDp * 18.0f);
        linearLayout.setPadding(i, i, i, i);
        linearLayout.setBackground(rounded(-233957850, 24.0f * fDp, 1429782008, 1.2f * fDp));
        LinearLayout linearLayout2 = new LinearLayout(this.ui);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        TextView textView = new TextView(this.ui);
        textView.setText("¿A dónde vamos?");
        textView.setTextSize(20.0f);
        textView.setTextColor(-1);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout2.addView(textView, new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView textView2 = new TextView(this.ui);
        textView2.setText("✕");
        textView2.setTextSize(18.0f);
        textView2.setTextColor(-7035976);
        int i2 = (int) (10.0f * fDp);
        textView2.setPadding(i2, i2, i2, i2);
        textView2.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                dialog.dismiss();
            }
        });
        linearLayout2.addView(textView2);
        linearLayout.addView(linearLayout2);
        TextView textView3 = new TextView(this.ui);
        textView3.setText("En marcha: elige un acceso rápido o dicta el destino. Detén el coche para escribir.");
        textView3.setTextSize(13.0f);
        textView3.setTextColor(-7035976);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = (int) (4.0f * fDp);
        linearLayout.addView(textView3, layoutParams);
        final RutaEvApi.Lugar lugarCasa = this.destinos.favorito("casa");
        final RutaEvApi.Lugar lugarTrabajo = this.destinos.favorito("trabajo");
        LinearLayout linearLayout3 = new LinearLayout(this.ui);
        linearLayout3.setOrientation(0);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = (int) (12.0f * fDp);
        Button buttonCasa = botonFavoritoGrande(lugarCasa == null ? "+ Casa" : "Casa", lugarCasa != null, fDp);
        Button buttonTrabajo = botonFavoritoGrande(lugarTrabajo == null ? "+ Trabajo" : "Trabajo", lugarTrabajo != null, fDp);
        buttonCasa.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                if (lugarCasa != null) {
                    NavegacionEscena3741.this.seleccionar(lugarCasa);
                } else {
                    NavegacionEscena3741.this.toast("Busca un destino y mantén pulsado para guardarlo como Casa");
                }
            }
        });
        buttonTrabajo.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                if (lugarTrabajo != null) {
                    NavegacionEscena3741.this.seleccionar(lugarTrabajo);
                } else {
                    NavegacionEscena3741.this.toast("Busca un destino y mantén pulsado para guardarlo como Trabajo");
                }
            }
        });
        linearLayout3.addView(buttonCasa, new LinearLayout.LayoutParams(0, -2, 1.0f));
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams3.leftMargin = i2;
        linearLayout3.addView(buttonTrabajo, layoutParams3);
        linearLayout.addView(linearLayout3, layoutParams2);
        List<RutaEvApi.Lugar> listRecientes = this.destinos.recientes();
        int i3 = 0;
        for (RutaEvApi.Lugar lugar : listRecientes) {
            if (i3 >= 4) {
                break;
            }
            LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-1, -2);
            layoutParams4.topMargin = (int) (8.0f * fDp);
            linearLayout.addView(botonDestinoGrande(lugar, fDp), layoutParams4);
            i3++;
        }
        LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams5.topMargin = (int) (12.0f * fDp);
        if (hayReconocedorVoz()) {
            Button buttonMic = new Button(this.ui);
            buttonMic.setAllCaps(false);
            buttonMic.setText("🎤 Dictar destino");
            buttonMic.setTextSize(18.0f);
            buttonMic.setTypeface(Typeface.DEFAULT_BOLD);
            buttonMic.setTextColor(-16379361);
            buttonMic.setBackground(rounded(this.acento, 16.0f * fDp, 0, 0.0f));
            buttonMic.setMinHeight((int) (64.0f * fDp));
            buttonMic.setOnClickListener(new View.OnClickListener() {
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    NavegacionEscena3741.this.dictarDestino();
                }
            });
            linearLayout.addView(buttonMic, layoutParams5);
        } else {
            TextView textView4 = new TextView(this.ui);
            textView4.setText("Detén el coche para escribir");
            textView4.setTextSize(15.0f);
            textView4.setTextColor(-7035976);
            textView4.setGravity(17);
            linearLayout.addView(textView4, layoutParams5);
        }
        Button buttonCerrar = new Button(this.ui);
        buttonCerrar.setAllCaps(false);
        buttonCerrar.setText("Cerrar");
        buttonCerrar.setTextSize(16.0f);
        buttonCerrar.setTextColor(-1906448);
        buttonCerrar.setBackground(rounded(-14800581, 16.0f * fDp, 859356664, 1.0f * fDp));
        buttonCerrar.setMinHeight((int) (56.0f * fDp));
        buttonCerrar.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                dialog.dismiss();
            }
        });
        LinearLayout.LayoutParams layoutParams6 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams6.topMargin = (int) (12.0f * fDp);
        linearLayout.addView(buttonCerrar, layoutParams6);
        dialog.setContentView(linearLayout);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(0));
            window.setDimAmount(0.65f);
            window.setLayout((int) Math.min(620.0f * fDp, this.ctx.getResources().getDisplayMetrics().widthPixels * 0.92f), -2);
            window.setSoftInputMode(16);
        }
        dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override // android.content.DialogInterface.OnDismissListener
            public final void onDismiss(DialogInterface dialogInterface) {
                NavegacionEscena3741.this.m11x8e11cf28(dialogInterface);
            }
        });
        this.dialogoBuscar = dialog;
        dialog.show();
    }

    private Button botonFavoritoGrande(String str, boolean z, float f) {
        Button button = new Button(this.ui);
        button.setAllCaps(false);
        button.setText(str);
        button.setTextSize(18.0f);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setTextColor(z ? this.acento : -4799791);
        button.setBackground(rounded(z ? -15326406 : -15656404, 16.0f * f, z ? 1714994680 : 859356664, 1.0f * f));
        button.setMinHeight((int) (64.0f * f));
        int i = (int) (12.0f * f);
        button.setPadding(i, i, i, i);
        return button;
    }

    private Button botonDestinoGrande(final RutaEvApi.Lugar lugar, float f) {
        Button button = new Button(this.ui);
        button.setAllCaps(false);
        button.setText(lugar.nombre != null ? lugar.nombre : "Destino");
        button.setTextSize(18.0f);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setTextColor(-1);
        button.setBackground(rounded(-15656404, 16.0f * f, 859356664, 1.0f * f));
        button.setMinHeight((int) (64.0f * f));
        int i = (int) (12.0f * f);
        button.setPadding(i, i, i, i);
        button.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                NavegacionEscena3741.this.seleccionar(lugar);
            }
        });
        return button;
    }

    /* --- P2 (B2): dictado por voz en español, solo si existe un reconocedor. --- */
    private boolean hayReconocedorVoz() {
        try {
            return this.ctx.getPackageManager().resolveActivity(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH), 0) != null;
        } catch (Exception e) {
            return false;
        }
    }

    private void dictarDestino() {
        if (!hayReconocedorVoz()) {
            toast("Detén el coche para escribir");
            return;
        }
        if (!(this.ui instanceof Activity)) {
            return;
        }
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES");
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Di el destino");
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
        Dialog dialog = this.dialogoBuscar;
        if (dialog != null) {
            try {
                dialog.dismiss();
            } catch (Exception e) {
            }
        }
        try {
            ((Activity) this.ui).startActivityForResult(intent, REQ_VOZ_DESTINO);
        } catch (Exception e) {
            toast("No se pudo abrir el dictado por voz");
        }
    }

    /* Lo llama MainActivity.onActivityResult con el resultado del reconocedor. */
    public void alResultadoVoz(int i, Intent intent) {
        if (i != Activity.RESULT_OK || intent == null) {
            return;
        }
        ArrayList<String> stringArrayListExtra = intent.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (stringArrayListExtra == null || stringArrayListExtra.isEmpty() || stringArrayListExtra.get(0) == null) {
            return;
        }
        final String strTrim = stringArrayListExtra.get(0).trim();
        if (strTrim.isEmpty()) {
            return;
        }
        toast("Buscando: " + strTrim);
        this.io.execute(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                Location locationUltima = NavegacionEscena3741.this.gps.ultima();
                final List<RutaEvApi.Lugar> listBuscarLugares;
                try {
                    listBuscarLugares = RutaEvApi.buscarLugares(strTrim, locationUltima != null ? locationUltima.getLatitude() : 40.4168d, locationUltima != null ? locationUltima.getLongitude() : -3.7038d);
                } catch (Exception e) {
                    NavegacionEscena3741.this.uiMain(new Runnable() {
                        @Override // java.lang.Runnable
                        public final void run() {
                            NavegacionEscena3741.this.toast("No se pudo buscar. Revisa la conexión.");
                        }
                    });
                    return;
                }
                NavegacionEscena3741.this.uiMain(new Runnable() {
                    @Override // java.lang.Runnable
                    public final void run() {
                        NavegacionEscena3741.this.mostrarResultadosVoz(listBuscarLugares, strTrim);
                    }
                });
            }
        });
    }

    private void mostrarResultadosVoz(List<RutaEvApi.Lugar> list, String str) {
        if (list == null || list.isEmpty()) {
            toast("Sin resultados para «" + str + "»");
            return;
        }
        final float fDp = dp();
        final Dialog dialog = new Dialog(this.ui);
        dialog.requestWindowFeature(1);
        LinearLayout linearLayout = new LinearLayout(this.ui);
        linearLayout.setOrientation(1);
        int i = (int) (fDp * 18.0f);
        linearLayout.setPadding(i, i, i, i);
        linearLayout.setBackground(rounded(-233957850, 24.0f * fDp, 1429782008, 1.2f * fDp));
        TextView textView = new TextView(this.ui);
        textView.setText("Resultados de voz");
        textView.setTextSize(20.0f);
        textView.setTextColor(-1);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout.addView(textView);
        TextView textView2 = new TextView(this.ui);
        textView2.setText("«" + str + "» — elige un destino");
        textView2.setTextSize(13.0f);
        textView2.setTextColor(-7035976);
        linearLayout.addView(textView2);
        ScrollView scrollView = new ScrollView(this.ui);
        LinearLayout linearLayout2 = new LinearLayout(this.ui);
        linearLayout2.setOrientation(1);
        scrollView.addView(linearLayout2);
        int i2 = 0;
        for (RutaEvApi.Lugar lugar : list) {
            if (i2 >= 6) {
                break;
            }
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
            layoutParams.topMargin = (int) (8.0f * fDp);
            linearLayout2.addView(botonDestinoGrande(lugar, fDp), layoutParams);
            i2++;
        }
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, (int) Math.min(320.0f * fDp, this.ctx.getResources().getDisplayMetrics().heightPixels * 0.5f));
        layoutParams2.topMargin = (int) (8.0f * fDp);
        linearLayout.addView(scrollView, layoutParams2);
        Button button = new Button(this.ui);
        button.setAllCaps(false);
        button.setText("Cerrar");
        button.setTextSize(16.0f);
        button.setTextColor(-1906448);
        button.setBackground(rounded(-14800581, 16.0f * fDp, 859356664, 1.0f * fDp));
        button.setMinHeight((int) (56.0f * fDp));
        button.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                dialog.dismiss();
            }
        });
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams3.topMargin = (int) (12.0f * fDp);
        linearLayout.addView(button, layoutParams3);
        dialog.setContentView(linearLayout);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(0));
            window.setDimAmount(0.65f);
            window.setLayout((int) Math.min(620.0f * fDp, this.ctx.getResources().getDisplayMetrics().widthPixels * 0.92f), -2);
        }
        dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override // android.content.DialogInterface.OnDismissListener
            public final void onDismiss(DialogInterface dialogInterface) {
                NavegacionEscena3741.this.m11x8e11cf28(dialogInterface);
            }
        });
        this.buscando = true;
        this.dialogoBuscar = dialog;
        dialog.show();
    }

    private Button quickButton(String str, boolean z) {
        float fDp = dp();
        Button button = new Button(this.ui);
        button.setText(str);
        button.setAllCaps(false);
        button.setTextSize(14.0f);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setTextColor(z ? this.acento : -4799791);
        button.setBackground(rounded(z ? -15326406 : -15656404, 16.0f * fDp, z ? 1714994680 : 859356664, 1.0f * fDp));
        int i = (int) (fDp * 12.0f);
        button.setPadding(i, i, i, i);
        return button;
    }

    /* --- B5: repintado de recientes con borrado manual + deshacer --- */
    private void pintarRecientes() {
        LinearLayout linearLayout = this.cajaRecientes;
        if (linearLayout == null) {
            return;
        }
        float f = this.dpRecientes;
        linearLayout.removeAllViews();
        List<RutaEvApi.Lugar> listRecientes = this.destinos.recientes();
        if (listRecientes.isEmpty()) {
            TextView textView = new TextView(this.ui);
            textView.setText("Aquí te quedarán a mano los sitios que uses. Busca uno para empezar.");
            textView.setTextSize(12.5f);
            textView.setTextColor(-10193781);
            int i = (int) (8.0f * f);
            textView.setPadding(0, i, 0, i);
            linearLayout.addView(textView);
            return;
        }
        LinearLayout linearLayout2 = new LinearLayout(this.ui);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        linearLayout2.addView(section("Usados últimamente", f), new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView textView2 = new TextView(this.ui);
        textView2.setText("Borrar todo");
        textView2.setTextSize(11.5f);
        textView2.setTextColor(-495247);
        int i2 = (int) (6.0f * f);
        textView2.setPadding(i2, i2, i2, i2);
        textView2.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741.3
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                NavegacionEscena3741.this.confirmarBorrarTodos();
            }
        });
        linearLayout2.addView(textView2);
        linearLayout.addView(linearLayout2);
        int i3 = 0;
        for (RutaEvApi.Lugar lugar : listRecientes) {
            if (i3 >= 8) {
                break;
            }
            linearLayout.addView(filaDestino(lugar, f, true));
            i3++;
        }
    }

    private void borrarRecienteConDeshacer(RutaEvApi.Lugar lugar) {
        String strSnapshot = this.destinos.snapshotRecientes();
        this.destinos.borrarReciente(lugar);
        pintarRecientes();
        ofrecerDeshacer(strSnapshot, "Quitado de recientes");
    }

    private void confirmarBorrarTodos() {
        new AlertDialog.Builder(this.ui).setTitle("Borrar todos los recientes").setMessage("Se quitarán los destinos usados últimamente. Casa y Trabajo no se tocan. Podrás deshacer durante unos segundos.").setPositiveButton("Borrar", new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741.4
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                String strSnapshot = NavegacionEscena3741.this.destinos.snapshotRecientes();
                NavegacionEscena3741.this.destinos.borrarTodosRecientes();
                NavegacionEscena3741.this.pintarRecientes();
                NavegacionEscena3741.this.ofrecerDeshacer(strSnapshot, "Recientes borrados");
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    private void ofrecerDeshacer(final String str, String str2) {
        quitarDeshacer();
        this.handler.removeCallbacks(this.ocultarDeshacer);
        final TextView textView = new TextView(this.ui);
        textView.setText(str2 + " · Deshacer");
        textView.setTextSize(12.5f);
        textView.setTextColor(this.acento);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        float f = this.dpRecientes;
        int i = (int) (8.0f * f);
        textView.setPadding(i, i, i, i);
        textView.setBackground(rounded(-15656404, 12.0f * f, 859356664, f));
        textView.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741.5
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                NavegacionEscena3741.this.destinos.restaurarRecientes(str);
                NavegacionEscena3741.this.pintarRecientes();
                NavegacionEscena3741.this.quitarDeshacer();
                NavegacionEscena3741.this.toast("Recientes restaurados");
            }
        });
        this.barraDeshacer = textView;
        LinearLayout linearLayout = this.cajaRecientes;
        if (linearLayout != null) {
            linearLayout.addView(textView, 0);
        }
        this.handler.postDelayed(this.ocultarDeshacer, 4000L);
    }

    private void quitarDeshacer() {
        TextView textView = this.barraDeshacer;
        if (textView == null) {
            return;
        }
        LinearLayout linearLayout = this.cajaRecientes;
        if (linearLayout != null) {
            linearLayout.removeView(textView);
        }
        this.barraDeshacer = null;
    }

    private TextView section(String str, float f) {
        TextView textView = new TextView(this.ui);
        textView.setText(str.toUpperCase(Locale.getDefault()));
        textView.setTextSize(11.0f);
        textView.setTextColor(-10193781);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        int i = (int) (f * 6.0f);
        textView.setPadding(0, i, 0, i);
        return textView;
    }

    private GradientDrawable rounded(int i, float f, int i2, float f2) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(i);
        gradientDrawable.setCornerRadius(f);
        if (f2 > 0.0f) {
            gradientDrawable.setStroke((int) f2, i2);
        }
        return gradientDrawable;
    }

    private View filaDestino(final RutaEvApi.Lugar lugar, float f) {
        return filaDestino(lugar, f, false);
    }

    private View filaDestino(final RutaEvApi.Lugar lugar, float f, boolean conBorrar) {
        LinearLayout linearLayout = new LinearLayout(this.ui);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setBackground(rounded(-15656404, 14.0f * f, 574143992, f * 1.0f));
        int i = (int) (f * 12.0f);
        linearLayout.setPadding(i, i, i, i);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.bottomMargin = (int) (8.0f * f);
        linearLayout.setLayoutParams(layoutParams);
        TextView textView = new TextView(this.ui);
        textView.setText("●");
        textView.setTextSize(10.0f);
        textView.setTextColor(this.acento);
        textView.setPadding(0, 0, i, 0);
        linearLayout.addView(textView);
        LinearLayout linearLayout2 = new LinearLayout(this.ui);
        linearLayout2.setOrientation(1);
        TextView textView2 = new TextView(this.ui);
        textView2.setText(lugar.nombre);
        textView2.setTextSize(15.0f);
        textView2.setTextColor(-1906448);
        textView2.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout2.addView(textView2);
        if (lugar.detalle != null && !lugar.detalle.isEmpty()) {
            TextView textView3 = new TextView(this.ui);
            textView3.setText(lugar.detalle);
            textView3.setTextSize(12.0f);
            textView3.setTextColor(-7035976);
            linearLayout2.addView(textView3);
        }
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        if (conBorrar) {
            TextView textViewX = new TextView(this.ui);
            textViewX.setText("✕");
            textViewX.setTextSize(14.0f);
            textViewX.setTextColor(-7035976);
            int iX = (int) (f * 10.0f);
            textViewX.setPadding(iX, iX, iX, iX);
            textViewX.setContentDescription("Quitar de recientes");
            textViewX.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741.2
                @Override // android.view.View.OnClickListener
                public void onClick(View view) {
                    NavegacionEscena3741.this.borrarRecienteConDeshacer(lugar);
                }
            });
            linearLayout.addView(textViewX);
        }
        TextView textView4 = new TextView(this.ui);
        textView4.setText("›");
        textView4.setTextSize(22.0f);
        textView4.setTextColor(-10193781);
        textView4.setPadding((int) (f * 10.0f), 0, 0, 0);
        linearLayout.addView(textView4);
        linearLayout.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741$$ExternalSyntheticLambda18
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                NavegacionEscena3741.this.m16x6cc48b32(lugar, view);
            }
        });
        linearLayout.setOnLongClickListener(new View.OnLongClickListener() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741$$ExternalSyntheticLambda19
            @Override // android.view.View.OnLongClickListener
            public final boolean onLongClick(View view) {
                return NavegacionEscena3741.this.m17xe23eb173(lugar, view);
            }
        });
        return linearLayout;
    }

    /* JADX INFO: renamed from: lambda$filaDestino$12$com-nebulosa-carlauncher-NavegacionEscena3741, reason: not valid java name */
    /* synthetic */ void m16x6cc48b32(RutaEvApi.Lugar lugar, View view) {
        seleccionar(lugar);
    }

    /* JADX INFO: renamed from: lambda$filaDestino$13$com-nebulosa-carlauncher-NavegacionEscena3741, reason: not valid java name */
    /* synthetic */ boolean m17xe23eb173(RutaEvApi.Lugar lugar, View view) {
        mostrarGuardar(lugar);
        return true;
    }

    private void mostrarGuardar(final RutaEvApi.Lugar lugar) {
        float fDp = dp();
        final Dialog dialog = new Dialog(this.ui);
        dialog.requestWindowFeature(1);
        LinearLayout linearLayout = new LinearLayout(this.ui);
        linearLayout.setOrientation(1);
        int i = (int) (fDp * 18.0f);
        linearLayout.setPadding(i, i, i, i);
        linearLayout.setBackground(rounded(-233957850, 24.0f * fDp, 1429782008, 1.2f * fDp));
        TextView textView = new TextView(this.ui);
        textView.setText("Guardar destino");
        textView.setTextSize(18.0f);
        textView.setTextColor(-1);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout.addView(textView);
        TextView textView2 = new TextView(this.ui);
        textView2.setText(lugar.nombre);
        textView2.setTextSize(13.0f);
        textView2.setTextColor(-7035976);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = (int) (4.0f * fDp);
        linearLayout.addView(textView2, layoutParams);
        Button buttonQuickButton = quickButton("Casa", true);
        Button buttonQuickButton2 = quickButton("Trabajo", true);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = (int) (16.0f * fDp);
        linearLayout.addView(buttonQuickButton, layoutParams2);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams3.topMargin = (int) (10.0f * fDp);
        linearLayout.addView(buttonQuickButton2, layoutParams3);
        buttonQuickButton.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741$$ExternalSyntheticLambda9
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                NavegacionEscena3741.this.m18x84da4594(lugar, dialog, view);
            }
        });
        buttonQuickButton2.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741$$ExternalSyntheticLambda10
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                NavegacionEscena3741.this.m19xfa546bd5(lugar, dialog, view);
            }
        });
        Button button = new Button(this.ui);
        button.setText("Cancelar");
        button.setAllCaps(false);
        button.setTextSize(14.0f);
        button.setTextColor(-7035976);
        float f = 14.0f * fDp;
        button.setBackground(rounded(-15656404, f, 859356664, 1.0f * fDp));
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams4.topMargin = (int) f;
        linearLayout.addView(button, layoutParams4);
        button.setOnClickListener(new NavegacionEscena3741$$ExternalSyntheticLambda7(dialog));
        dialog.setContentView(linearLayout);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(0));
            window.setDimAmount(0.65f);
            window.setLayout((int) Math.min(fDp * 420.0f, this.ctx.getResources().getDisplayMetrics().widthPixels * 0.86f), -2);
        }
        dialog.show();
    }

    /* JADX INFO: renamed from: lambda$mostrarGuardar$14$com-nebulosa-carlauncher-NavegacionEscena3741, reason: not valid java name */
    /* synthetic */ void m18x84da4594(RutaEvApi.Lugar lugar, Dialog dialog, View view) {
        this.destinos.setFavorito("casa", lugar);
        toast("Guardado como Casa");
        dialog.dismiss();
    }

    /* JADX INFO: renamed from: lambda$mostrarGuardar$15$com-nebulosa-carlauncher-NavegacionEscena3741, reason: not valid java name */
    /* synthetic */ void m19xfa546bd5(RutaEvApi.Lugar lugar, Dialog dialog, View view) {
        this.destinos.setFavorito("trabajo", lugar);
        toast("Guardado como Trabajo");
        dialog.dismiss();
    }

    /* v108: cancelar la ruta activa desde el panel. */
    public void cancelarDestino() {
        try {
            borrarRuta();
        } catch (Throwable unused) {
        }
    }

    /* v108: Casa y Trabajo (un toque para ir, pulsación larga para guardar). */
    public RutaEvApi.Lugar favorito(String clave) {
        try {
            return this.destinos.favorito(clave);
        } catch (Throwable unused) {
            return null;
        }
    }

    public boolean guardarFavoritoAqui(String clave) {
        try {
            Location ubicacion = this.gps.ultima();
            if (ubicacion == null) {
                return false;
            }
            String nombre = "casa".equals(clave) ? "Casa" : "Trabajo";
            this.destinos.setFavorito(clave, DestinosNavegacion3742.lugar(
                    ubicacion.getLatitude(), ubicacion.getLongitude(), nombre, ""));
            return true;
        } catch (Throwable unused) {
            return false;
        }
    }

    /* v99: últimos destinos para el buscador del panel. */
    public java.util.List<RutaEvApi.Lugar> recientes() {
        try {
            return this.destinos.recientes();
        } catch (Throwable unused) {
            return new java.util.ArrayList<RutaEvApi.Lugar>();
        }
    }

    /* v98: voz y velocidad para el panel. */
    public boolean vozSilenciada() {
        try {
            return this.voz.silenciado();
        } catch (Throwable unused) {
            return false;
        }
    }

    public boolean alternarVoz() {
        try {
            return this.voz.toggleSilencio();
        } catch (Throwable unused) {
            return false;
        }
    }

    public float velocidadKmh() {
        return this.velocidad;
    }

    /* v97: desde el panel flotante se elige destino sin usar el diálogo. */
    public void elegirDestino(RutaEvApi.Lugar lugar) {
        seleccionar(lugar);
    }

    private void seleccionar(RutaEvApi.Lugar lugar) {
        if (lugar == null) {
            return;
        }
        this.gps.setDestino(lugar.lat, lugar.lon, lugar.nombre);
        this.destinos.guardarReciente(lugar);
        this.destinos.activo(lugar);
        this.voz.reset();
        this.arrivedHandled = false;
        Dialog dialog = this.dialogoBuscar;
        if (dialog != null) {
            try {
                dialog.dismiss();
            } catch (Exception e) {
            }
        }
        this.repintar.run();
    }

    private void borrarRuta() {
        this.gps.limpiar();
        this.destinos.limpiarActivo();
        this.voz.reset();
        this.arrivedHandled = false;
        this.repintar.run();
    }

    private void uiMain(Runnable runnable) {
        Context context = this.ui;
        if (!(context instanceof Activity)) {
            runnable.run();
        } else {
            ((Activity) context).runOnUiThread(runnable);
        }
    }

    private void toast(String str) {
        Toast.makeText(this.ctx, str, 0).show();
    }

    private String fit(String str, float f) {
        if (str == null || f <= 0.0f) {
            return "";
        }
        if (this.t.measureText(str) <= f) {
            return str;
        }
        while (str.length() > 0 && this.t.measureText(str + "…") > f) {
            str = str.substring(0, str.length() - 1);
        }
        return str + "…";
    }

    private boolean esNoche() {
        int i = this.nocheModo;
        if (i == 1) {
            return true;
        }
        if (i == 2) {
            return false;
        }
        int i2 = Calendar.getInstance().get(11);
        return i2 >= 20 || i2 < 7;
    }

    private void abrirAjustesGps() {
        float fDp = dp();
        Dialog dialog = new Dialog(this.ui);
        dialog.requestWindowFeature(1);
        LinearLayout linearLayout = new LinearLayout(this.ui);
        linearLayout.setOrientation(1);
        int i = (int) (fDp * 18.0f);
        linearLayout.setPadding(i, i, i, i);
        linearLayout.setBackground(rounded(-233957850, 24.0f * fDp, 1429782008, 1.2f * fDp));
        TextView textView = new TextView(this.ui);
        textView.setText("Ajustes GPS");
        textView.setTextSize(18.0f);
        textView.setTextColor(-1);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout.addView(textView);
        final TextView textView2 = new TextView(this.ui);
        Button buttonRowButton = rowButton(linearLayout, "GPS", textView2, fDp);
        textView2.setText(this.gpsApagado ? "Apagado" : "Encendido");
        buttonRowButton.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                NavegacionEscena3741.this.m1xcac7c11e(textView2, view);
            }
        });
        final TextView textView3 = new TextView(this.ui);
        Button buttonRowButton2 = rowButton(linearLayout, "Modo noche", textView3, fDp);
        textView3.setText(nocheTexto());
        buttonRowButton2.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                NavegacionEscena3741.this.m2x4041e75f(textView3, view);
            }
        });
        final TextView textView4 = new TextView(this.ui);
        Button buttonRowButton3 = rowButton(linearLayout, "Mapa", textView4, fDp);
        textView4.setText(mapaTexto());
        buttonRowButton3.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                NavegacionEscena3741.this.m3xb5bc0da0(textView4, view);
            }
        });
        final TextView textView5 = new TextView(this.ui);
        LinearLayout linearLayoutStepper = stepper(linearLayout, "Margen exceso", textView5, fDp);
        textView5.setText("+" + this.excesoMargen + " km/h");
        ((Button) linearLayoutStepper.getChildAt(1)).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                NavegacionEscena3741.this.m4xce3b5736(textView5, view);
            }
        });
        ((Button) linearLayoutStepper.getChildAt(3)).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741$$ExternalSyntheticLambda4
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                NavegacionEscena3741.this.m5x43b57d77(textView5, view);
            }
        });
        final TextView textView6 = new TextView(this.ui);
        LinearLayout linearLayoutStepper2 = stepper(linearLayout, "Sostenido", textView6, fDp);
        textView6.setText(this.excesoHold + " s");
        ((Button) linearLayoutStepper2.getChildAt(1)).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741$$ExternalSyntheticLambda5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                NavegacionEscena3741.this.m6xb92fa3b8(textView6, view);
            }
        });
        ((Button) linearLayoutStepper2.getChildAt(3)).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.NavegacionEscena3741$$ExternalSyntheticLambda6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                NavegacionEscena3741.this.m7x2ea9c9f9(textView6, view);
            }
        });
        TextView textView7 = new TextView(this.ui);
        textView7.setText("«GPS → Apagado» detiene del todo la navegación: sin voz, sin cálculo de rutas y sin descarga de mapa. También se pausa solo al salir de la pantalla de conducción. El botón rojo del panel GPS hace lo mismo.");
        textView7.setTextSize(11.5f);
        textView7.setTextColor(-7035976);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = (int) (12.0f * fDp);
        linearLayout.addView(textView7, layoutParams);
        Button button = new Button(this.ui);
        button.setText("Cerrar");
        button.setAllCaps(false);
        button.setTextSize(14.0f);
        button.setTextColor(-1906448);
        float f = 14.0f * fDp;
        button.setBackground(rounded(-14800581, f, 859356664, 1.0f * fDp));
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = (int) f;
        linearLayout.addView(button, layoutParams2);
        button.setOnClickListener(new NavegacionEscena3741$$ExternalSyntheticLambda7(dialog));
        ScrollView scrollView = new ScrollView(this.ui);
        scrollView.setFillViewport(true);
        scrollView.addView(linearLayout);
        dialog.setContentView(scrollView);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(0));
            window.setDimAmount(0.65f);
            int iMin = (int) Math.min(fDp * 460.0f, this.ctx.getResources().getDisplayMetrics().widthPixels * 0.88f);
            int i2 = (int) (this.ctx.getResources().getDisplayMetrics().heightPixels * 0.88f);
            linearLayout.measure(View.MeasureSpec.makeMeasureSpec(iMin, Integer.MIN_VALUE), View.MeasureSpec.makeMeasureSpec(i2, Integer.MIN_VALUE));
            window.setLayout(iMin, Math.min(linearLayout.getMeasuredHeight(), i2));
        }
        dialog.show();
    }

    /* JADX INFO: renamed from: lambda$abrirAjustesGps$17$com-nebulosa-carlauncher-NavegacionEscena3741, reason: not valid java name */
    /* synthetic */ void m1xcac7c11e(TextView textView, View view) {
        if (this.gpsApagado) {
            encenderGps();
        } else {
            apagarGps();
        }
        textView.setText(this.gpsApagado ? "Apagado" : "Encendido");
    }

    /* JADX INFO: renamed from: lambda$abrirAjustesGps$18$com-nebulosa-carlauncher-NavegacionEscena3741, reason: not valid java name */
    /* synthetic */ void m2x4041e75f(TextView textView, View view) {
        this.nocheModo = (this.nocheModo + 1) % 3;
        this.prefs.edit().putInt("nav8_noche", this.nocheModo).apply();
        textView.setText(nocheTexto());
        this.repintar.run();
    }

    /* JADX INFO: renamed from: lambda$abrirAjustesGps$19$com-nebulosa-carlauncher-NavegacionEscena3741, reason: not valid java name */
    /* synthetic */ void m3xb5bc0da0(TextView textView, View view) {
        this.mapaModo = (this.mapaModo + 1) % 3;
        this.prefs.edit().putInt("nav9_mapa", this.mapaModo).apply();
        textView.setText(mapaTexto());
        this.repintar.run();
    }

    /* JADX INFO: renamed from: lambda$abrirAjustesGps$20$com-nebulosa-carlauncher-NavegacionEscena3741, reason: not valid java name */
    /* synthetic */ void m4xce3b5736(TextView textView, View view) {
        this.excesoMargen = Math.max(0, this.excesoMargen - 1);
        this.prefs.edit().putInt("nav8_exceso_margen", this.excesoMargen).apply();
        this.voz.setExcesoConfig(this.excesoMargen, this.excesoHold);
        textView.setText("+" + this.excesoMargen + " km/h");
    }

    /* JADX INFO: renamed from: lambda$abrirAjustesGps$21$com-nebulosa-carlauncher-NavegacionEscena3741, reason: not valid java name */
    /* synthetic */ void m5x43b57d77(TextView textView, View view) {
        this.excesoMargen = Math.min(30, this.excesoMargen + 1);
        this.prefs.edit().putInt("nav8_exceso_margen", this.excesoMargen).apply();
        this.voz.setExcesoConfig(this.excesoMargen, this.excesoHold);
        textView.setText("+" + this.excesoMargen + " km/h");
    }

    /* JADX INFO: renamed from: lambda$abrirAjustesGps$22$com-nebulosa-carlauncher-NavegacionEscena3741, reason: not valid java name */
    /* synthetic */ void m6xb92fa3b8(TextView textView, View view) {
        this.excesoHold = Math.max(0, this.excesoHold - 1);
        this.prefs.edit().putInt("nav8_exceso_hold", this.excesoHold).apply();
        this.voz.setExcesoConfig(this.excesoMargen, this.excesoHold);
        textView.setText(this.excesoHold + " s");
    }

    /* JADX INFO: renamed from: lambda$abrirAjustesGps$23$com-nebulosa-carlauncher-NavegacionEscena3741, reason: not valid java name */
    /* synthetic */ void m7x2ea9c9f9(TextView textView, View view) {
        this.excesoHold = Math.min(15, this.excesoHold + 1);
        this.prefs.edit().putInt("nav8_exceso_hold", this.excesoHold).apply();
        this.voz.setExcesoConfig(this.excesoMargen, this.excesoHold);
        textView.setText(this.excesoHold + " s");
    }

    private String mapaTexto() {
        int i = this.mapaModo;
        if (i == 1) {
            return "Pequeño";
        }
        return i == 2 ? "Oculto" : "Normal";
    }

    private String nocheTexto() {
        int i = this.nocheModo;
        if (i == 0) {
            return "Auto";
        }
        return i == 1 ? "Siempre" : "Apagado";
    }

    private Button rowButton(LinearLayout linearLayout, String str, TextView textView, float f) {
        LinearLayout linearLayout2 = new LinearLayout(this.ui);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = (int) (f * 14.0f);
        TextView textView2 = new TextView(this.ui);
        textView2.setText(str);
        textView2.setTextSize(14.0f);
        textView2.setTextColor(-1906448);
        linearLayout2.addView(textView2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        textView.setTextSize(14.0f);
        textView.setTextColor(this.acento);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        float f2 = 12.0f * f;
        int i = (int) f2;
        int i2 = (int) (10.0f * f);
        textView.setPadding(i, i2, i, i2);
        textView.setBackground(rounded(-15326406, f2, 859356664, 1.0f * f));
        linearLayout2.addView(textView);
        linearLayout.addView(linearLayout2, layoutParams);
        Button button = new Button(this.ui);
        button.setText("Cambiar");
        button.setAllCaps(false);
        button.setTextSize(13.0f);
        button.setTextColor(-16379361);
        button.setBackground(rounded(this.acento, f2, 0, 0.0f));
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = (int) (f * 8.0f);
        linearLayout.addView(button, layoutParams2);
        return button;
    }

    private LinearLayout stepper(LinearLayout linearLayout, String str, TextView textView, float f) {
        LinearLayout linearLayout2 = new LinearLayout(this.ui);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = (int) (f * 14.0f);
        TextView textView2 = new TextView(this.ui);
        textView2.setText(str);
        textView2.setTextSize(14.0f);
        textView2.setTextColor(-1906448);
        linearLayout2.addView(textView2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button = new Button(this.ui);
        button.setText("−");
        button.setTextSize(16.0f);
        button.setTextColor(-1906448);
        float f2 = 12.0f * f;
        button.setBackground(rounded(-14800581, f2, 859356664, 1.0f * f));
        int i = (int) (44.0f * f);
        int i2 = (int) (40.0f * f);
        linearLayout2.addView(button, new LinearLayout.LayoutParams(i, i2));
        textView.setTextSize(14.0f);
        textView.setTextColor(this.acento);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setGravity(17);
        linearLayout2.addView(textView, new LinearLayout.LayoutParams((int) (f * 90.0f), -2));
        Button button2 = new Button(this.ui);
        button2.setText("+");
        button2.setTextSize(16.0f);
        button2.setTextColor(-16379361);
        button2.setBackground(rounded(this.acento, f2, 0, 0.0f));
        linearLayout2.addView(button2, new LinearLayout.LayoutParams(i, i2));
        linearLayout.addView(linearLayout2, layoutParams);
        return linearLayout2;
    }

    private float dp() {
        return this.ctx.getResources().getDisplayMetrics().density;
    }

    private static String distTxt(double d) {
        if (d >= 1000.0d) {
            return String.format(Locale.US, "%.1f km", Double.valueOf(d / 1000.0d));
        }
        return String.format(Locale.US, "%.0f m", Double.valueOf(d));
    }
}
