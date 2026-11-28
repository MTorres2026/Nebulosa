package com.nebulosa.carlauncher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.location.Location;
import java.util.ArrayList;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/* JADX INFO: loaded from: classes.dex */
public class MapaRutaView extends View {
    private int acento;
    private final Map<String, Bitmap> cache;
    private double centroX;
    private double centroY;
    private final ScaleGestureDetector escala;
    private final ExecutorService executor;
    private double factorEscala;
    private final GestureDetector gestos;
    private boolean iniciado;
    private double miLat;
    private double miLon;
    private boolean pendienteEncaje;
    private final Set<String> pendientes;
    private final Paint pincel;
    private final Paint pincelTexto;
    private RutaEvPlanner.Resultado plan;
    private int zoom;
    /* v87: modo navegación. Reutiliza este mismo mapa (el del planificador EV,
       que ya funcionaba) para la pantalla de navegación general dividida. */
    private boolean nav;
    private ArrayList<double[]> rutaNav;
    private double destLatNav;
    private double destLonNav;
    private boolean seguirCoche;
    /* v88: rumbo para dibujar la flecha del coche. */
    private float rumbo;
    private double ultLat;
    private double ultLon;
    private boolean hayUlt;
    /* v89: cámara de navegación tipo Waze. Mapa girado al rumbo, coche fijo
       abajo y zoom de calle, en vez de la vista general que se veía antes. */
    private static final int ZOOM_NAV = 17;
    private boolean rotarMapa;
    private boolean rotandoMapa;
    private boolean zoomManual;

    private static double mundoX(double d, int i) {
        return ((d + 180.0d) / 360.0d) * 256.0d * ((double) (1 << i));
    }

    static double access$018(MapaRutaView mapaRutaView, double d) {
        double d2 = mapaRutaView.centroX + d;
        mapaRutaView.centroX = d2;
        return d2;
    }

    static double access$118(MapaRutaView mapaRutaView, double d) {
        double d2 = mapaRutaView.centroY + d;
        mapaRutaView.centroY = d2;
        return d2;
    }

    static double access$434(MapaRutaView mapaRutaView, double d) {
        double d2 = mapaRutaView.factorEscala * d;
        mapaRutaView.factorEscala = d2;
        return d2;
    }

    public MapaRutaView(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
        this.acento = -13722650;
        this.miLat = Double.NaN;
        this.miLon = Double.NaN;
        this.zoom = 6;
        this.pendienteEncaje = true;
        this.destLatNav = Double.NaN;
        this.destLonNav = Double.NaN;
        this.seguirCoche = true;
        this.rotarMapa = true;
        this.rotandoMapa = false;
        this.zoomManual = false;
        this.factorEscala = 1.0d;
        this.pincel = new Paint(1);
        this.pincelTexto = new Paint(1);
        this.executor = Executors.newFixedThreadPool(4);
        this.cache = Collections.synchronizedMap(new LinkedHashMap<String, Bitmap>(32, 0.75f, true) { // from class: com.nebulosa.carlauncher.MapaRutaView.1
            @Override // java.util.LinkedHashMap
            protected boolean removeEldestEntry(Map.Entry<String, Bitmap> entry) {
                return size() > 90;
            }
        });
        this.pendientes = Collections.synchronizedSet(new HashSet());
        this.gestos = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() { // from class: com.nebulosa.carlauncher.MapaRutaView.2
            @Override // android.view.GestureDetector.SimpleOnGestureListener, android.view.GestureDetector.OnGestureListener
            public boolean onDown(MotionEvent motionEvent) {
                return true;
            }

            @Override // android.view.GestureDetector.SimpleOnGestureListener, android.view.GestureDetector.OnGestureListener
            public boolean onScroll(MotionEvent motionEvent, MotionEvent motionEvent2, float f, float f2) {
                /* v88: solo un arrastre de verdad suelta el seguimiento. */
                MapaRutaView.this.seguirCoche = false;
                MapaRutaView.access$018(MapaRutaView.this, f);
                MapaRutaView.access$118(MapaRutaView.this, f2);
                MapaRutaView.this.limitarCentro();
                MapaRutaView.this.invalidate();
                return true;
            }

            @Override // android.view.GestureDetector.SimpleOnGestureListener, android.view.GestureDetector.OnDoubleTapListener
            public boolean onDoubleTap(MotionEvent motionEvent) {
                MapaRutaView.this.zoomAlrededor(1, motionEvent.getX(), motionEvent.getY());
                return true;
            }
        });
        this.escala = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() { // from class: com.nebulosa.carlauncher.MapaRutaView.3
            @Override // android.view.ScaleGestureDetector.SimpleOnScaleGestureListener, android.view.ScaleGestureDetector.OnScaleGestureListener
            public boolean onScale(ScaleGestureDetector scaleGestureDetector) {
                MapaRutaView.this.seguirCoche = false;
                MapaRutaView.access$434(MapaRutaView.this, scaleGestureDetector.getScaleFactor());
                if (MapaRutaView.this.factorEscala > 1.25d) {
                    MapaRutaView.this.zoomAlrededor(1, scaleGestureDetector.getFocusX(), scaleGestureDetector.getFocusY());
                    MapaRutaView.this.factorEscala = 1.0d;
                } else if (MapaRutaView.this.factorEscala < 0.8d) {
                    MapaRutaView.this.zoomAlrededor(-1, scaleGestureDetector.getFocusX(), scaleGestureDetector.getFocusY());
                    MapaRutaView.this.factorEscala = 1.0d;
                }
                return true;
            }

            @Override // android.view.ScaleGestureDetector.SimpleOnScaleGestureListener, android.view.ScaleGestureDetector.OnScaleGestureListener
            public void onScaleEnd(ScaleGestureDetector scaleGestureDetector) {
                MapaRutaView.this.factorEscala = 1.0d;
            }
        });
    }

    public void setPlan(RutaEvPlanner.Resultado resultado, int i) {
        this.plan = resultado;
        this.acento = i;
        this.pendienteEncaje = true;
        if (getWidth() > 0 && getHeight() > 0) {
            encajar();
        }
        invalidate();
    }

    public void setUbicacion(double d, double d2) {
        this.miLat = d;
        this.miLon = d2;
        invalidate();
    }

    public void setAcento(int i) {
        this.acento = i;
        invalidate();
    }

    /* v87: alimenta el mapa con la ruta de navegación activa
       (GpsConduccion3718) en lugar del plan del planificador EV. */
    public void setRutaNavegacion(ArrayList<double[]> arrayList, Location location, double d, double d2) {
        boolean destinoNuevo = this.nav && (Double.compare(this.destLatNav, d) != 0 || Double.compare(this.destLonNav, d2) != 0);
        boolean rutaNueva = this.nav && (this.rutaNav == null || this.rutaNav.size() < 2) && arrayList != null && arrayList.size() > 1;
        this.nav = true;
        this.rutaNav = arrayList;
        this.destLatNav = d;
        this.destLonNav = d2;
        if (destinoNuevo || rutaNueva) {
            /* v88: al aparecer una ruta el mapa se pega al coche (antes se
               quedaba con la ruta completa y no se veía ni el coche ni la flecha). */
            this.seguirCoche = true;
            this.zoomManual = false;
        }
        if (location != null) {
            this.miLat = location.getLatitude();
            this.miLon = location.getLongitude();
            if (location.hasBearing()) {
                this.rumbo = location.getBearing();
            } else if (this.hayUlt) {
                this.rumbo = (float) rumboEntre(this.ultLat, this.ultLon, this.miLat, this.miLon);
            }
            this.ultLat = this.miLat;
            this.ultLon = this.miLon;
            this.hayUlt = true;
        }
        if (getWidth() > 0 && getHeight() > 0) {
            if (this.seguirCoche && !Double.isNaN(this.miLat) && !Double.isNaN(this.miLon)) {
                /* v89: sin zoom manual la cámara se queda SIEMPRE en zoom de
                   calle (17). Antes bastaba con un `max(zoom, 16)` que se
                   quedaba corto y se veía el mapa como una vista general. */
                if (!this.zoomManual) {
                    this.zoom = ZOOM_NAV;
                }
                this.centroX = mundoX(this.miLon, this.zoom);
                /* El coche queda abajo (72 % de la altura): cámara de
                   navegación, con la carretera por delante. */
                this.centroY = mundoY(this.miLat, this.zoom) - (((double) getHeight()) * 0.22d);
                this.iniciado = true;
                limitarCentro();
            } else if (this.pendienteEncaje) {
                encajarNavegacion();
            }
        }
        invalidate();
    }

    private static double rumboEntre(double d, double d2, double d3, double d4) {
        double dAtan2 = Math.toDegrees(Math.atan2(Math.sin(Math.toRadians(d4 - d2)) * Math.cos(Math.toRadians(d3)),
                (Math.cos(Math.toRadians(d)) * Math.sin(Math.toRadians(d3))) - ((Math.sin(Math.toRadians(d)) * Math.cos(Math.toRadians(d3))) * Math.cos(Math.toRadians(d4 - d2)))));
        return (dAtan2 + 360.0d) % 360.0d;
    }

    /* v88: «Vamos»: pega el mapa al coche a zoom de navegación. */
    public void iniciarNavegacion() {
        this.nav = true;
        this.seguirCoche = true;
        this.zoomManual = false;
        this.zoom = ZOOM_NAV;
        centrarEnCoche();
    }

    /* v89: si el usuario ha girado/arrastrado el mapa, «seguir» se puede
       recuperar sin perder el zoom que haya elegido. */
    public void seguirConZoom(int i) {
        this.seguirCoche = true;
        this.zoomManual = true;
        this.zoom = Math.max(4, Math.min(18, i));
        centrarEnCoche();
    }

    public boolean siguiendo() {
        return this.seguirCoche;
    }

    /* v87: vuelve a seguir al coche tras mover el mapa con el dedo. */
    public void centrarEnCoche() {
        this.seguirCoche = true;
        this.pendienteEncaje = true;
        if (!Double.isNaN(this.miLat) && !Double.isNaN(this.miLon)) {
            this.zoom = this.zoomManual ? this.zoom : ZOOM_NAV;
            this.centroX = mundoX(this.miLon, this.zoom);
            this.centroY = mundoY(this.miLat, this.zoom) - (((double) getHeight()) * 0.22d);
            this.iniciado = true;
            limitarCentro();
        } else {
            encajarNavegacion();
        }
        invalidate();
    }

    private void encajarNavegacion() {
        if (this.rutaNav == null || this.rutaNav.size() < 2 || getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        double dMin = 90.0d;
        double dMax = -90.0d;
        double dMin2 = 180.0d;
        double dMax2 = -180.0d;
        for (int i = 0; i < this.rutaNav.size(); i++) {
            double[] dArr = this.rutaNav.get(i);
            dMin = Math.min(dMin, dArr[0]);
            dMax = Math.max(dMax, dArr[0]);
            dMin2 = Math.min(dMin2, dArr[1]);
            dMax2 = Math.max(dMax2, dArr[1]);
        }
        if (!Double.isNaN(this.miLat) && !Double.isNaN(this.miLon)) {
            dMin = Math.min(dMin, this.miLat);
            dMax = Math.max(dMax, this.miLat);
            dMin2 = Math.min(dMin2, this.miLon);
            dMax2 = Math.max(dMax2, this.miLon);
        }
        int i2 = 3;
        for (int i3 = 17; i3 >= 3; i3--) {
            double dAbs = Math.abs(mundoX(dMax2, i3) - mundoX(dMin2, i3));
            double dAbs2 = Math.abs(mundoY(dMin, i3) - mundoY(dMax, i3));
            if (dAbs <= ((double) getWidth()) * 0.86d && dAbs2 <= ((double) getHeight()) * 0.84d) {
                i2 = i3;
                break;
            }
        }
        this.zoom = i2;
        this.centroX = (mundoX(dMin2, i2) + mundoX(dMax2, i2)) / 2.0d;
        this.centroY = (mundoY(dMin, i2) + mundoY(dMax, i2)) / 2.0d;
        this.iniciado = true;
        this.pendienteEncaje = false;
        limitarCentro();
        invalidate();
    }

    public void zoomMas() {
        zoomAlrededor(1, getWidth() / 2.0f, getHeight() / 2.0f);
    }

    public void zoomMenos() {
        zoomAlrededor(-1, getWidth() / 2.0f, getHeight() / 2.0f);
    }

    public void centrarEnMi() {
        if (Double.isNaN(this.miLat) || Double.isNaN(this.miLon)) {
            return;
        }
        this.centroX = mundoX(this.miLon, this.zoom);
        this.centroY = mundoY(this.miLat, this.zoom);
        this.iniciado = true;
        invalidate();
    }

    public void encajar() {
        RutaEvPlanner.Resultado resultado = this.plan;
        if (resultado == null || resultado.ruta == null || this.plan.ruta.isEmpty() || getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        double dMin = 90.0d;
        double dMax = -90.0d;
        double dMin2 = 180.0d;
        double dMax2 = -180.0d;
        for (RutaEvPlanner.PuntoRuta puntoRuta : this.plan.ruta) {
            dMin = Math.min(dMin, puntoRuta.lat);
            dMax = Math.max(dMax, puntoRuta.lat);
            dMin2 = Math.min(dMin2, puntoRuta.lon);
            dMax2 = Math.max(dMax2, puntoRuta.lon);
        }
        for (RutaEvPlanner.Parada parada : this.plan.paradas) {
            if (parada.cargador != null) {
                dMin = Math.min(dMin, parada.cargador.lat);
                dMax = Math.max(dMax, parada.cargador.lat);
                dMin2 = Math.min(dMin2, parada.cargador.lon);
                dMax2 = Math.max(dMax2, parada.cargador.lon);
            }
        }
        for (int i = 17; i >= 3; i--) {
            double dAbs = Math.abs(mundoX(dMax2, i) - mundoX(dMin2, i));
            double dAbs2 = Math.abs(mundoY(dMin, i) - mundoY(dMax, i));
            if (dAbs <= ((double) getWidth()) * 0.88d && dAbs2 <= ((double) getHeight()) * 0.86d) {
                this.zoom = i;
                this.centroX = (mundoX(dMin2, i) + mundoX(dMax2, this.zoom)) / 2.0d;
                this.centroY = (mundoY(dMin, this.zoom) + mundoY(dMax, this.zoom)) / 2.0d;
                this.iniciado = true;
                this.pendienteEncaje = false;
                limitarCentro();
                invalidate();
            }
        }
        this.zoom = 3;
        this.centroX = (mundoX(dMin2, 3) + mundoX(dMax2, this.zoom)) / 2.0d;
        this.centroY = (mundoY(dMin, this.zoom) + mundoY(dMax, this.zoom)) / 2.0d;
        this.iniciado = true;
        this.pendienteEncaje = false;
        limitarCentro();
        invalidate();
    }

    @Override // android.view.View
    protected void onSizeChanged(int i, int i2, int i3, int i4) {
        super.onSizeChanged(i, i2, i3, i4);
        if (!this.iniciado) {
            this.centroX = mundoX(-3.7d, this.zoom);
            this.centroY = mundoY(40.3d, this.zoom);
            this.iniciado = true;
        }
        if (this.pendienteEncaje) {
            if (this.nav) {
                encajarNavegacion();
            } else {
                encajar();
            }
        }
    }

    @Override // android.view.View
    public boolean onTouchEvent(MotionEvent motionEvent) {
        /* v88: aquí NO se suelta el seguimiento (un toque normal también genera
           ACTION_MOVE y dejaba el mapa en vista general para siempre). Lo hacen
           onScroll y onScale, que solo saltan con arrastre o pinch reales. */
        return this.escala.onTouchEvent(motionEvent) || this.gestos.onTouchEvent(motionEvent) || super.onTouchEvent(motionEvent);
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        this.pincel.setStyle(Paint.Style.FILL);
        this.pincel.setColor(-2299666);
        canvas.drawRect(0.0f, 0.0f, getWidth(), getHeight(), this.pincel);
        if (this.iniciado) {
            /* v89: cámara de navegación como Waze/Maps: el mapa gira al rumbo
               del coche y la flecha se queda quieta abajo, apuntando arriba.
               Fuera de la navegación (o si el usuario arrastra) va norte arriba. */
            boolean girado = this.nav && this.seguirCoche && this.rotarMapa
                    && !Double.isNaN(this.miLat) && !Double.isNaN(this.miLon)
                    && Math.abs(this.rumbo) > 3.0f;
            this.rotandoMapa = girado;
            if (girado) {
                float[] ancla = pantalla(this.miLat, this.miLon);
                canvas.save();
                canvas.rotate(-this.rumbo, ancla[0], ancla[1]);
            }
            dibujarTeselas(canvas);
            RutaEvPlanner.Resultado resultado = this.plan;
            if (this.nav) {
                if (this.rutaNav != null && this.rutaNav.size() > 1) {
                    dibujarRutaNavegacion(canvas);
                    if (!Double.isNaN(this.destLatNav) && !Double.isNaN(this.destLonNav)) {
                        dibujarExtremo(canvas, this.destLatNav, this.destLonNav, -1096636, "B");
                    }
                } else {
                    this.pincelTexto.setColor(-13418155);
                    this.pincelTexto.setTextSize(dp(17.0f));
                    this.pincelTexto.setTextAlign(Paint.Align.CENTER);
                    canvas.drawText("Busca un destino para ver la ruta", getWidth() / 2.0f, getHeight() / 2.0f, this.pincelTexto);
                }
            } else if (resultado != null && resultado.ruta != null && !this.plan.ruta.isEmpty()) {
                dibujarRuta(canvas);
                dibujarCargadores(canvas);
                dibujarExtremo(canvas, this.plan.origenLat, this.plan.origenLon, -14498466, "A");
                dibujarExtremo(canvas, this.plan.destinoLat, this.plan.destinoLon, -1096636, "B");
                for (int i = 0; i < this.plan.paradas.size(); i++) {
                    RutaEvPlanner.Cargador cargador = this.plan.paradas.get(i).cargador;
                    if (cargador != null) {
                        dibujarExtremo(canvas, cargador.lat, cargador.lon, this.acento, String.valueOf(i + 1));
                    }
                }
            } else {
                this.pincelTexto.setColor(-13418155);
                this.pincelTexto.setTextSize(dp(17.0f));
                this.pincelTexto.setTextAlign(Paint.Align.CENTER);
                canvas.drawText("Calcula una ruta para verla aquí", getWidth() / 2.0f, getHeight() / 2.0f, this.pincelTexto);
            }
            if (girado) {
                canvas.restore();
                dibujarNorte(canvas);
            }
            this.rotandoMapa = girado;
            if (!Double.isNaN(this.miLat) && !Double.isNaN(this.miLon)) {
                if (this.nav) {
                    dibujarFlechaCoche(canvas);
                } else {
                    float[] fArrPantalla = pantalla(this.miLat, this.miLon);
                    this.pincel.setStyle(Paint.Style.FILL);
                    this.pincel.setColor(-1);
                    canvas.drawCircle(fArrPantalla[0], fArrPantalla[1], dp(10.0f), this.pincel);
                    this.pincel.setColor(-14326805);
                    canvas.drawCircle(fArrPantalla[0], fArrPantalla[1], dp(7.0f), this.pincel);
                }
            }
            dibujarAtribucion(canvas);
        }
    }

    private void dibujarTeselas(Canvas canvas) {
        double ancho = getWidth();
        double alto = getHeight();
        double baseX = this.centroX - (ancho / 2.0d);
        double baseY = this.centroY - (alto / 2.0d);
        /* v89: con el mapa girado las esquinas visibles caen fuera del
           rectángulo recto: hay que pedir teselas de más o quedarían huecos. */
        double margen = this.rotandoMapa ? (Math.hypot(ancho, alto) - Math.min(ancho, alto)) / 2.0d : 0.0d;
        double d = 256.0d;
        int i = 1 << this.zoom;
        int iFloor = (int) Math.floor((baseX - margen) / d);
        int iFloor2 = (int) Math.floor((baseX + ancho + margen) / d);
        int iFloor3 = (int) Math.floor((baseY - margen) / d);
        int iFloor4 = (int) Math.floor((baseY + alto + margen) / d);
        for (int ix = iFloor; ix <= iFloor2; ix++) {
            int tx = ((ix % i) + i) % i;
            for (int iy = iFloor3; iy <= iFloor4; iy++) {
                if (iy < 0 || iy >= i) {
                    continue;
                }
                Bitmap bitmapTesela = tesela(this.zoom, tx, iy);
                if (bitmapTesela != null) {
                    canvas.drawBitmap(bitmapTesela, (float) ((ix * d) - baseX), (float) ((iy * d) - baseY), this.pincel);
                }
            }
        }
    }

    private void dibujarRuta(Canvas canvas) {
        Path path = new Path();
        int iMax = Math.max(1, this.plan.ruta.size() / 1800);
        boolean z = true;
        for (int i = 0; i < this.plan.ruta.size(); i += iMax) {
            RutaEvPlanner.PuntoRuta puntoRuta = this.plan.ruta.get(i);
            float[] fArrPantalla = pantalla(puntoRuta.lat, puntoRuta.lon);
            if (z) {
                path.moveTo(fArrPantalla[0], fArrPantalla[1]);
                z = false;
            } else {
                path.lineTo(fArrPantalla[0], fArrPantalla[1]);
            }
        }
        RutaEvPlanner.PuntoRuta puntoRuta2 = this.plan.ruta.get(this.plan.ruta.size() - 1);
        float[] fArrPantalla2 = pantalla(puntoRuta2.lat, puntoRuta2.lon);
        path.lineTo(fArrPantalla2[0], fArrPantalla2[1]);
        this.pincel.setStyle(Paint.Style.STROKE);
        this.pincel.setStrokeJoin(Paint.Join.ROUND);
        this.pincel.setStrokeCap(Paint.Cap.ROUND);
        this.pincel.setColor(-419430401);
        this.pincel.setStrokeWidth(dp(8.0f));
        canvas.drawPath(path, this.pincel);
        this.pincel.setColor(this.acento);
        this.pincel.setStrokeWidth(dp(4.5f));
        canvas.drawPath(path, this.pincel);
    }

    /* v88: flecha del coche orientada al rumbo, como en un navegador.
       v89: más grande y, si el mapa va girado, siempre apuntando hacia arriba. */
    private void dibujarFlechaCoche(Canvas canvas) {
        float[] fArrPantalla = pantalla(this.miLat, this.miLon);
        int iSave = canvas.save();
        canvas.translate(fArrPantalla[0], fArrPantalla[1]);
        this.pincel.setStyle(Paint.Style.FILL);
        this.pincel.setColor(805306368);
        canvas.drawCircle(0.0f, dp(4.0f), dp(29.0f), this.pincel);
        this.pincel.setColor(872415231);
        canvas.drawCircle(0.0f, 0.0f, dp(32.0f), this.pincel);
        canvas.rotate(this.rotandoMapa ? 0.0f : this.rumbo);
        Path path = new Path();
        float f = dp(27.0f);
        float f2 = dp(18.0f);
        path.moveTo(0.0f, -f);
        path.lineTo(f2, f * 0.72f);
        path.lineTo(0.0f, f * 0.34f);
        path.lineTo(-f2, f * 0.72f);
        path.close();
        this.pincel.setStyle(Paint.Style.STROKE);
        this.pincel.setStrokeWidth(dp(4.0f));
        this.pincel.setStrokeJoin(Paint.Join.ROUND);
        this.pincel.setColor(-1);
        canvas.drawPath(path, this.pincel);
        this.pincel.setStyle(Paint.Style.FILL);
        this.pincel.setColor(-1);
        canvas.drawPath(path, this.pincel);
        canvas.restoreToCount(iSave);
    }

    /* v89: brújula del mapa girado (norte arriba del todo = rumbo 0). */
    private void dibujarNorte(Canvas canvas) {
        float cx = getWidth() - dp(26.0f);
        float cy = dp(26.0f);
        float radio = dp(15.0f);
        this.pincel.setStyle(Paint.Style.FILL);
        this.pincel.setColor(0xCC0B1016);
        canvas.drawCircle(cx, cy, radio, this.pincel);
        this.pincel.setStyle(Paint.Style.STROKE);
        this.pincel.setStrokeWidth(dp(1.5f));
        this.pincel.setColor(0x66FFFFFF);
        canvas.drawCircle(cx, cy, radio, this.pincel);
        int iSave = canvas.save();
        canvas.rotate(-this.rumbo, cx, cy);
        Path path = new Path();
        path.moveTo(cx, cy - dp(9.0f));
        path.lineTo(cx + dp(5.0f), cy + dp(2.0f));
        path.lineTo(cx, cy - dp(1.0f));
        path.lineTo(cx - dp(5.0f), cy + dp(2.0f));
        path.close();
        this.pincel.setStyle(Paint.Style.FILL);
        this.pincel.setColor(this.acento);
        canvas.drawPath(path, this.pincel);
        this.pincelTexto.setFakeBoldText(true);
        this.pincelTexto.setTextSize(dp(8.0f));
        this.pincelTexto.setTextAlign(Paint.Align.CENTER);
        this.pincelTexto.setColor(-1);
        canvas.drawText("N", cx, cy + dp(11.0f), this.pincelTexto);
        canvas.restoreToCount(iSave);
    }

    private void dibujarRutaNavegacion(Canvas canvas) {
        Path path = new Path();
        int iMax = Math.max(1, this.rutaNav.size() / 1800);
        boolean z = true;
        for (int i = 0; i < this.rutaNav.size(); i += iMax) {
            double[] dArr = this.rutaNav.get(i);
            float[] fArrPantalla = pantalla(dArr[0], dArr[1]);
            if (z) {
                path.moveTo(fArrPantalla[0], fArrPantalla[1]);
                z = false;
            } else {
                path.lineTo(fArrPantalla[0], fArrPantalla[1]);
            }
        }
        double[] dArr2 = this.rutaNav.get(this.rutaNav.size() - 1);
        float[] fArrPantalla2 = pantalla(dArr2[0], dArr2[1]);
        path.lineTo(fArrPantalla2[0], fArrPantalla2[1]);
        this.pincel.setStyle(Paint.Style.STROKE);
        this.pincel.setStrokeJoin(Paint.Join.ROUND);
        this.pincel.setStrokeCap(Paint.Cap.ROUND);
        this.pincel.setColor(-419430401);
        this.pincel.setStrokeWidth(dp(8.0f));
        canvas.drawPath(path, this.pincel);
        this.pincel.setColor(this.acento);
        this.pincel.setStrokeWidth(dp(4.5f));
        canvas.drawPath(path, this.pincel);
        this.pincel.setStyle(Paint.Style.FILL);
    }

    private void dibujarCargadores(Canvas canvas) {
        if (this.zoom < 6 || this.plan.candidatos == null) {
            return;
        }
        this.pincel.setStyle(Paint.Style.FILL);
        for (RutaEvPlanner.Cargador cargador : this.plan.candidatos) {
            float[] fArrPantalla = pantalla(cargador.lat, cargador.lon);
            float f = fArrPantalla[0];
            if (f >= -20.0f && fArrPantalla[1] >= -20.0f && f <= getWidth() + 20 && fArrPantalla[1] <= getHeight() + 20) {
                this.pincel.setColor(-1325400065);
                canvas.drawCircle(fArrPantalla[0], fArrPantalla[1], dp(5.5f), this.pincel);
                this.pincel.setColor(-10193781);
                canvas.drawCircle(fArrPantalla[0], fArrPantalla[1], dp(3.8f), this.pincel);
            }
        }
    }

    private void dibujarExtremo(Canvas canvas, double d, double d2, int i, String str) {
        float[] fArrPantalla = pantalla(d, d2);
        this.pincel.setStyle(Paint.Style.FILL);
        this.pincel.setColor(-1);
        canvas.drawCircle(fArrPantalla[0], fArrPantalla[1], dp(15.0f), this.pincel);
        this.pincel.setColor(i);
        canvas.drawCircle(fArrPantalla[0], fArrPantalla[1], dp(12.5f), this.pincel);
        this.pincelTexto.setColor(-1);
        this.pincelTexto.setTextSize(dp(12.0f));
        this.pincelTexto.setTextAlign(Paint.Align.CENTER);
        this.pincelTexto.setFakeBoldText(true);
        canvas.drawText(str, fArrPantalla[0], fArrPantalla[1] - ((this.pincelTexto.descent() + this.pincelTexto.ascent()) / 2.0f), this.pincelTexto);
    }

    private void dibujarAtribucion(Canvas canvas) {
        this.pincelTexto.setFakeBoldText(false);
        this.pincelTexto.setTextSize(dp(10.0f));
        this.pincelTexto.setTextAlign(Paint.Align.RIGHT);
        float fMeasureText = this.pincelTexto.measureText("© OpenStreetMap contributors") + dp(12.0f);
        this.pincel.setStyle(Paint.Style.FILL);
        this.pincel.setColor(-1325400065);
        canvas.drawRect(new Rect((int) (getWidth() - fMeasureText), (int) (getHeight() - dp(20.0f)), getWidth(), getHeight()), this.pincel);
        this.pincelTexto.setColor(-13418155);
        canvas.drawText("© OpenStreetMap contributors", getWidth() - dp(6.0f), getHeight() - dp(6.0f), this.pincelTexto);
    }

    private Bitmap tesela(final int i, final int i2, final int i3) {
        final String str = i + "_" + i2 + "_" + i3;
        Bitmap bitmap = this.cache.get(str);
        if (bitmap != null) {
            return bitmap;
        }
        if (!this.pendientes.add(str)) {
            return null;
        }
        this.executor.execute(new Runnable() { // from class: com.nebulosa.carlauncher.MapaRutaView.4
            @Override // java.lang.Runnable
            public void run() {
                Bitmap bitmapDecodeByteArray;
                try {
                    File file = new File(MapaRutaView.this.getContext().getCacheDir(), "osm_tiles");
                    if (!file.exists()) {
                        file.mkdirs();
                    }
                    File file2 = new File(file, str + ".png");
                    if (!file2.exists() || file2.length() <= 0) {
                        bitmapDecodeByteArray = null;
                    } else {
                        FileInputStream fileInputStream = new FileInputStream(file2);
                        bitmapDecodeByteArray = BitmapFactory.decodeStream(fileInputStream);
                        fileInputStream.close();
                    }
                    if (bitmapDecodeByteArray == null) {
                        HttpURLConnection httpURLConnection = (HttpURLConnection) new URL("https://tile.openstreetmap.org/" + i + "/" + i2 + "/" + i3 + ".png").openConnection();
                        httpURLConnection.setConnectTimeout(10000);
                        httpURLConnection.setReadTimeout(10000);
                        httpURLConnection.setRequestProperty("User-Agent", Tema.USER_AGENT);
                        InputStream inputStream = httpURLConnection.getInputStream();
                        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                        byte[] bArr = new byte[8192];
                        while (true) {
                            int i4 = inputStream.read(bArr);
                            if (i4 < 0) {
                                break;
                            } else {
                                byteArrayOutputStream.write(bArr, 0, i4);
                            }
                        }
                        inputStream.close();
                        httpURLConnection.disconnect();
                        byte[] byteArray = byteArrayOutputStream.toByteArray();
                        bitmapDecodeByteArray = BitmapFactory.decodeByteArray(byteArray, 0, byteArray.length);
                        if (bitmapDecodeByteArray != null) {
                            FileOutputStream fileOutputStream = new FileOutputStream(file2);
                            fileOutputStream.write(byteArray);
                            fileOutputStream.close();
                        }
                    }
                    if (bitmapDecodeByteArray != null) {
                        MapaRutaView.this.cache.put(str, bitmapDecodeByteArray);
                    }
                } catch (Exception unused) {
                } finally {
                    MapaRutaView.this.pendientes.remove(str);
                    MapaRutaView.this.postInvalidate();
                }
            }
        });
        return null;
    }

    public void zoomAlrededor(int i, float f, float f2) {
        int iMax = Math.max(3, Math.min(18, this.zoom + i));
        if (iMax == this.zoom || getWidth() <= 0) {
            return;
        }
        double width = this.centroX - (((double) getWidth()) / 2.0d);
        double d = f;
        double height = this.centroY - (((double) getHeight()) / 2.0d);
        double d2 = f2;
        double dPow = Math.pow(2.0d, iMax - this.zoom);
        this.zoom = iMax;
        this.zoomManual = true;
        this.centroX = (((width + d) * dPow) - d) + (((double) getWidth()) / 2.0d);
        this.centroY = (((height + d2) * dPow) - d2) + (((double) getHeight()) / 2.0d);
        limitarCentro();
        invalidate();
    }

    public void limitarCentro() {
        double d = ((double) (1 << this.zoom)) * 256.0d;
        this.centroY = Math.max(0.0d, Math.min(d, this.centroY));
        while (true) {
            double d2 = this.centroX;
            if (d2 >= 0.0d) {
                break;
            } else {
                this.centroX = d2 + d;
            }
        }
        while (true) {
            double d3 = this.centroX;
            if (d3 < d) {
                return;
            } else {
                this.centroX = d3 - d;
            }
        }
    }

    private float[] pantalla(double d, double d2) {
        double dMundoX = (mundoX(d2, this.zoom) - this.centroX) + (((double) getWidth()) / 2.0d);
        double dMundoY = (mundoY(d, this.zoom) - this.centroY) + (((double) getHeight()) / 2.0d);
        double d3 = ((double) (1 << this.zoom)) * 256.0d;
        while (dMundoX < (-d3) / 2.0d) {
            dMundoX += d3;
        }
        while (dMundoX > ((double) getWidth()) + (d3 / 2.0d)) {
            dMundoX -= d3;
        }
        return new float[]{(float) dMundoX, (float) dMundoY};
    }

    private static double mundoY(double d, int i) {
        double radians = Math.toRadians(Math.max(-85.05112878d, Math.min(85.05112878d, d)));
        return ((1.0d - (Math.log(Math.tan(radians) + (1.0d / Math.cos(radians))) / 3.141592653589793d)) / 2.0d) * ((double) (1 << i)) * 256.0d;
    }

    private float dp(float f) {
        return f * getResources().getDisplayMetrics().density;
    }

    @Override // android.view.View
    protected void onDetachedFromWindow() {
        this.executor.shutdownNow();
        super.onDetachedFromWindow();
    }
}
