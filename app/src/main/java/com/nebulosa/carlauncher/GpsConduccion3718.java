package com.nebulosa.carlauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.location.Location;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/* JADX INFO: loaded from: classes4.dex */
public final class GpsConduccion3718 {
    public static final int BIFURCACION = 13;
    public static final int CAMBIO_SENTIDO = 7;
    public static final int CERRADA_DER = 6;
    public static final int CERRADA_IZQ = 5;
    public static final int DERECHA = 2;
    public static final int INCORPORACION = 11;
    public static final int IZQUIERDA = 1;
    public static final int LLEGADA = 9;
    public static final int RAMAL = 12;
    public static final int RECTO = 0;
    public static final int ROTONDA = 8;
    public static final int SALIDA = 10;
    public static final int SUAVE_DER = 4;
    public static final int SUAVE_IZQ = 3;
    private final Path arrow;
    private String calle;
    private boolean cargando;
    private final Context ctx;
    private double curva;
    private double destLat;
    private double destLon;
    private String destNombre;
    private boolean error;
    private String estado;
    private double etaS;
    private int limite;
    private boolean llegado;
    private final Paint lp;
    private int maniobraCodigo;
    private int maniobraExit;
    private double maniobraDistM;
    private String maniobraTexto;
    private int pasoIndex;
    private boolean recalculando;
    private final Runnable repintar;
    private double restM;
    private final RectF rr;
    private int rutaVersion;
    private double siguienteDistM;
    private String siguienteTexto;
    private boolean tieneDestino;
    private double totalM;
    private double totalS;
    private double traveledM;
    private Location ultima;
    private long ultimaOff;
    private long ultimaPeticion;
    private long ultimoFixElapsed;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final ArrayList<double[]> ruta = new ArrayList<>();
    private final ArrayList<Double> acum = new ArrayList<>();
    private final ArrayList<Paso> pasos = new ArrayList<>();

    private static final class Paso {
        double atM;
        int codigo;
        int exit;
        String instruccion;
        double lat;
        double lon;
        String mod;
        String nombre;
        String tipo;

        private Paso() {
            this.mod = "";
            this.tipo = "";
            this.nombre = "";
            this.instruccion = "Sigue recto";
            this.codigo = 0;
        }
    }

    public GpsConduccion3718(Context context, Runnable runnable) {
        Paint paint = new Paint(1);
        this.lp = paint;
        this.arrow = new Path();
        this.rr = new RectF();
        this.limite = -1;
        this.pasoIndex = -1;
        this.maniobraCodigo = 0;
        this.maniobraExit = 0;
        this.destNombre = "";
        this.estado = "Sin destino";
        this.calle = "";
        this.maniobraTexto = "";
        this.siguienteTexto = "";
        this.ctx = context.getApplicationContext();
        this.repintar = runnable;
        paint.setTypeface(Typeface.DEFAULT_BOLD);
    }

    public void setDestino(double d, double d2, String str) {
        if (Double.isNaN(d) || Double.isNaN(d2) || Math.abs(d) > 90.0d || Math.abs(d2) > 180.0d) {
            return;
        }
        this.rutaVersion++;
        this.destLat = d;
        this.destLon = d2;
        this.destNombre = (str == null || str.trim().isEmpty()) ? "Destino" : str.trim();
        this.tieneDestino = true;
        this.llegado = false;
        this.error = false;
        this.recalculando = false;
        this.ruta.clear();
        this.acum.clear();
        this.pasos.clear();
        this.pasoIndex = -1;
        this.maniobraDistM = 0.0d;
        this.siguienteDistM = 0.0d;
        this.maniobraCodigo = 0;
        this.maniobraExit = 0;
        this.maniobraTexto = "";
        this.siguienteTexto = "";
        this.estado = this.ultima == null ? "Esperando GPS…" : "Calculando ruta…";
        pedirRuta(true);
        this.repintar.run();
    }

    public void setLimite(int i) {
        this.limite = i;
    }

    public void ubicacion(Location location) {
        if (location == null) {
            return;
        }
        if (this.ultima == null || location.getTime() <= 0 || this.ultima.getTime() <= 0 || location.getTime() >= this.ultima.getTime() - 1500) {
            this.ultima = location;
            this.ultimoFixElapsed = SystemClock.elapsedRealtime();
            if (!this.tieneDestino) {
                this.estado = gpsAntiguo() ? "Sin señal GPS reciente" : "GPS activo";
                this.repintar.run();
                return;
            }
            if (this.llegado) {
                return;
            }
            if (this.ruta.isEmpty()) {
                if (SystemClock.elapsedRealtime() - this.ultimaPeticion > 15000) {
                    pedirRuta(false);
                }
            } else if (senalBuena()) {
                actualizarProgreso(location);
                this.repintar.run();
            }
        }
    }

    public void tick() {
        if (!this.tieneDestino) {
            if (this.ultima != null) {
                this.estado = gpsAntiguo() ? "Sin señal GPS reciente" : "GPS activo";
            }
        } else {
            if (this.llegado || this.ultima == null) {
                return;
            }
            if (this.ruta.isEmpty()) {
                if (SystemClock.elapsedRealtime() - this.ultimaPeticion > 15000) {
                    pedirRuta(false);
                }
            } else if (senalBuena()) {
                actualizarProgreso(this.ultima);
            }
        }
    }

    private void pedirRuta(boolean z) {
        if (this.cargando || this.ultima == null || this.io.isShutdown()) {
            return;
        }
        long jElapsedRealtime = SystemClock.elapsedRealtime();
        if (z || jElapsedRealtime - this.ultimaPeticion >= 15000) {
            this.ultimaPeticion = jElapsedRealtime;
            this.cargando = true;
            if (!this.recalculando) {
                this.estado = "Calculando ruta…";
            }
            this.repintar.run();
            final int i = this.rutaVersion;
            final double latitude = this.ultima.getLatitude();
            final double longitude = this.ultima.getLongitude();
            final double d = this.destLat;
            final double d2 = this.destLon;
            this.io.execute(new Runnable() { // from class: com.nebulosa.carlauncher.GpsConduccion3718.1
                @Override // java.lang.Runnable
                public void run() {
                    try {
                        JSONObject jSONObject = new JSONObject(GpsConduccion3718.leer(String.format(Locale.US, "https://router.project-osrm.org/route/v1/driving/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=geojson&steps=true", Double.valueOf(longitude), Double.valueOf(latitude), Double.valueOf(d2), Double.valueOf(d))));
                        if (!"Ok".equalsIgnoreCase(jSONObject.optString("code", "Ok"))) {
                            throw new Exception("OSRM no Ok");
                        }
                        JSONArray jSONArray = jSONObject.getJSONArray("routes");
                        if (jSONArray.length() == 0) {
                            throw new Exception("sin ruta");
                        }
                        JSONObject jSONObject2 = jSONArray.getJSONObject(0);
                        final ArrayList arrayList = new ArrayList();
                        JSONArray jSONArray2 = jSONObject2.getJSONObject("geometry").getJSONArray("coordinates");
                        for (int i2 = 0; i2 < jSONArray2.length(); i2++) {
                            JSONArray jSONArray3 = jSONArray2.getJSONArray(i2);
                            arrayList.add(new double[]{jSONArray3.getDouble(1), jSONArray3.getDouble(0)});
                        }
                        final ArrayList arrayList2 = new ArrayList();
                        JSONArray jSONArrayOptJSONArray = jSONObject2.optJSONArray("legs");
                        if (jSONArrayOptJSONArray != null && jSONArrayOptJSONArray.length() > 0) {
                            JSONArray jSONArray4 = jSONArrayOptJSONArray.getJSONObject(0).getJSONArray("steps");
                            for (int i3 = 0; i3 < jSONArray4.length(); i3++) {
                                arrayList2.add(GpsConduccion3718.crearPaso(jSONArray4.getJSONObject(i3)));
                            }
                        }
                        final double d3 = jSONObject2.getDouble("distance");
                        final double d4 = jSONObject2.getDouble("duration");
                        GpsConduccion3718.this.main.post(new Runnable() { // from class: com.nebulosa.carlauncher.GpsConduccion3718.1.1
                            @Override // java.lang.Runnable
                            public void run() {
                                if (i == GpsConduccion3718.this.rutaVersion && GpsConduccion3718.this.tieneDestino && GpsConduccion3718.this.coincideDestino(d, d2)) {
                                    GpsConduccion3718.this.ruta.clear();
                                    GpsConduccion3718.this.ruta.addAll(arrayList);
                                    GpsConduccion3718.this.pasos.clear();
                                    GpsConduccion3718.this.pasos.addAll(arrayList2);
                                    GpsConduccion3718.this.totalM = d3;
                                    GpsConduccion3718.this.totalS = d4;
                                    GpsConduccion3718.this.reconstruir();
                                    GpsConduccion3718.this.cargando = false;
                                    GpsConduccion3718.this.error = false;
                                    GpsConduccion3718.this.llegado = false;
                                    GpsConduccion3718.this.recalculando = false;
                                    GpsConduccion3718.this.estado = "";
                                    if (GpsConduccion3718.this.ultima != null) {
                                        GpsConduccion3718.this.actualizarProgreso(GpsConduccion3718.this.ultima);
                                    }
                                    GpsConduccion3718.this.repintar.run();
                                }
                            }
                        });
                    } catch (Exception e) {
                        GpsConduccion3718.this.main.post(new Runnable() { // from class: com.nebulosa.carlauncher.GpsConduccion3718.1.2
                            @Override // java.lang.Runnable
                            public void run() {
                                if (i == GpsConduccion3718.this.rutaVersion && GpsConduccion3718.this.tieneDestino && GpsConduccion3718.this.coincideDestino(d, d2)) {
                                    GpsConduccion3718.this.cargando = false;
                                    GpsConduccion3718.this.recalculando = false;
                                    GpsConduccion3718.this.error = true;
                                    GpsConduccion3718.this.estado = "Ruta no disponible";
                                    GpsConduccion3718.this.repintar.run();
                                }
                            }
                        });
                    }
                }
            });
        }
    }

    public static Paso crearPaso(JSONObject jSONObject) throws Exception {
        String str;
        Paso paso = new Paso();
        JSONObject jSONObject2 = jSONObject.getJSONObject("maneuver");
        JSONArray jSONArray = jSONObject2.getJSONArray("location");
        paso.lon = jSONArray.getDouble(0);
        paso.lat = jSONArray.getDouble(1);
        paso.nombre = jSONObject.optString("name", "");
        paso.tipo = jSONObject2.optString("type", "");
        paso.mod = jSONObject2.optString("modifier", "");
        paso.exit = jSONObject2.optInt("exit", 0);
        String str2 = paso.tipo;
        String str3 = paso.mod;
        if ("roundabout".equals(str2) || "rotary".equals(str2)) {
            paso.codigo = 8;
            paso.instruccion = paso.exit > 0 ? "En la rotonda, toma la salida " + paso.exit : "En la rotonda";
        } else if ("arrive".equals(str2)) {
            paso.codigo = 9;
            paso.instruccion = "Llegada";
        } else if ("depart".equals(str2)) {
            paso.codigo = 10;
            paso.instruccion = "Sal";
        } else if ("merge".equals(str2)) {
            paso.codigo = 11;
            paso.instruccion = "Incorpórate";
        } else if ("on ramp".equals(str2) || "off ramp".equals(str2)) {
            paso.codigo = 12;
            if (str3.contains("left")) {
                str = "Toma la salida a la izquierda";
            } else {
                str = str3.contains("right") ? "Toma la salida a la derecha" : "Toma la salida";
            }
            paso.instruccion = str;
        } else {
            String str4 = "Continúa";
            if ("fork".equals(str2)) {
                paso.codigo = 13;
                if (str3.contains("left")) {
                    str4 = "Mantente a la izquierda";
                } else if (str3.contains("right")) {
                    str4 = "Mantente a la derecha";
                }
                paso.instruccion = str4;
            } else if ("new name".equals(str2)) {
                paso.codigo = 0;
                paso.instruccion = "Continúa";
            } else if (str3.contains("uturn")) {
                paso.codigo = 7;
                paso.instruccion = "Cambio de sentido";
            } else if (str3.contains("sharp left")) {
                paso.codigo = 5;
                paso.instruccion = "Giro cerrado a la izquierda";
            } else if (str3.contains("sharp right")) {
                paso.codigo = 6;
                paso.instruccion = "Giro cerrado a la derecha";
            } else if (str3.contains("slight left")) {
                paso.codigo = 3;
                paso.instruccion = "Giro suave a la izquierda";
            } else if (str3.contains("slight right")) {
                paso.codigo = 4;
                paso.instruccion = "Giro suave a la derecha";
            } else if (str3.contains("left")) {
                paso.codigo = 1;
                paso.instruccion = "Gira a la izquierda";
            } else if (str3.contains("right")) {
                paso.codigo = 2;
                paso.instruccion = "Gira a la derecha";
            } else {
                paso.codigo = 0;
                paso.instruccion = "Sigue recto";
            }
        }
        return paso;
    }

    public void reconstruir() {
        this.acum.clear();
        this.acum.add(Double.valueOf(0.0d));
        double dDist = 0.0d;
        for (int i = 1; i < this.ruta.size(); i++) {
            dDist += dist(this.ruta.get(i - 1), this.ruta.get(i));
            this.acum.add(Double.valueOf(dDist));
        }
        if (this.totalM <= 0.0d) {
            this.totalM = dDist;
        }
        for (Paso paso : this.pasos) {
            double d = Double.MAX_VALUE;
            double dDoubleValue = 0.0d;
            for (int i2 = 0; i2 < this.ruta.size(); i2++) {
                double dDist2 = dist(new double[]{paso.lat, paso.lon}, this.ruta.get(i2));
                if (dDist2 < d) {
                    dDoubleValue = this.acum.get(i2).doubleValue();
                    d = dDist2;
                }
            }
            paso.atM = dDoubleValue;
        }
    }

    public void actualizarProgreso(Location location) {
        Paso paso;
        int size;
        if (this.ruta.size() < 2) {
            return;
        }
        double[] dArr = {location.getLatitude(), location.getLongitude()};
        double d = Double.MAX_VALUE;
        double dDoubleValue = 0.0d;
        int i = 1;
        for (int i2 = 1; i2 < this.ruta.size(); i2++) {
            int i3 = i2 - 1;
            double[] dArr2 = this.ruta.get(i3);
            double[] dArrProyectar = proyectar(dArr, dArr2, this.ruta.get(i2));
            double dDist = dist(dArr, dArrProyectar);
            if (dDist < d) {
                dDoubleValue = this.acum.get(i3).doubleValue() + dist(dArr2, dArrProyectar);
                i = i2;
                d = dDist;
            }
        }
        double dMax = Math.max(0.0d, Math.min(this.totalM, dDoubleValue));
        this.traveledM = dMax;
        this.restM = Math.max(0.0d, this.totalM - dMax);
        double dCurrentTimeMillis = System.currentTimeMillis() / 1000.0d;
        double d2 = this.totalS;
        double d3 = this.totalM;
        this.etaS = dCurrentTimeMillis + (d2 * (d3 > 0.0d ? this.restM / d3 : 1.0d));
        if (this.restM < 28.0d) {
            this.llegado = true;
            this.estado = "Has llegado";
            this.calle = this.destNombre;
            this.curva = 0.0d;
            this.maniobraCodigo = 9;
            this.maniobraTexto = "Has llegado";
            this.maniobraDistM = 0.0d;
            this.siguienteTexto = "";
            return;
        }
        if (d > 65.0d && (!location.hasAccuracy() || location.getAccuracy() < 45.0f)) {
            long jElapsedRealtime = SystemClock.elapsedRealtime();
            if (this.ultimaOff == 0) {
                this.ultimaOff = jElapsedRealtime;
            }
            if (jElapsedRealtime - this.ultimaOff > 4000 && !this.cargando && jElapsedRealtime - this.ultimaPeticion > 10000) {
                this.ultimaOff = 0L;
                this.recalculando = true;
                this.estado = "Recalculando…";
                pedirRuta(false);
            }
        } else {
            this.ultimaOff = 0L;
        }
        int i4 = 0;
        while (true) {
            if (i4 >= this.pasos.size()) {
                paso = null;
                size = -1;
                break;
            } else {
                if (this.pasos.get(i4).atM > this.traveledM + 15.0d) {
                    size = i4;
                    paso = this.pasos.get(i4);
                    break;
                }
                i4++;
            }
        }
        if (paso == null && !this.pasos.isEmpty()) {
            size = this.pasos.size() - 1;
            paso = this.pasos.get(size);
        }
        this.pasoIndex = size;
        if (paso != null) {
            this.maniobraDistM = Math.max(0.0d, paso.atM - this.traveledM);
            this.maniobraCodigo = paso.codigo;
            this.maniobraExit = paso.exit;
            this.maniobraTexto = paso.instruccion;
            this.estado = paso.instruccion + " · " + distTxt(this.maniobraDistM);
            this.calle = (paso.nombre == null || paso.nombre.isEmpty()) ? this.destNombre : paso.nombre;
            int i5 = size + 1;
            if (i5 >= this.pasos.size()) {
                this.siguienteDistM = 0.0d;
                this.siguienteTexto = "";
            } else {
                Paso paso2 = this.pasos.get(i5);
                this.siguienteDistM = Math.max(0.0d, paso2.atM - this.traveledM);
                this.siguienteTexto = "Luego: " + paso2.instruccion;
            }
        } else {
            this.maniobraDistM = this.restM;
            this.maniobraCodigo = 0;
        this.maniobraExit = 0;
            this.maniobraTexto = "Continúa";
            this.estado = "Continúa · " + distTxt(this.restM);
            this.calle = this.destNombre;
            this.siguienteTexto = "";
        }
        this.curva = curvatura(i);
    }

    private double curvatura(int i) {
        if (this.ruta.size() < 3) {
            return 0.0d;
        }
        int i2 = i;
        double dDist = 0.0d;
        while (i2 < this.ruta.size() - 1 && dDist < 35.0d) {
            double[] dArr = this.ruta.get(i2);
            i2++;
            dDist += dist(dArr, this.ruta.get(i2));
        }
        int i3 = i;
        double dDist2 = 0.0d;
        while (i3 < this.ruta.size() - 1 && dDist2 < 130.0d) {
            double[] dArr2 = this.ruta.get(i3);
            i3++;
            dDist2 += dist(dArr2, this.ruta.get(i3));
        }
        if (i3 <= i2) {
            return 0.0d;
        }
        return Math.max(-1.0d, Math.min(1.0d, ((((bearing(this.ruta.get(i2), this.ruta.get(i3)) - bearing(this.ruta.get(i), this.ruta.get(i2))) + 540.0d) % 360.0d) - 180.0d) / 55.0d));
    }

    public void limpiar() {
        this.rutaVersion++;
        this.tieneDestino = false;
        this.llegado = false;
        this.error = false;
        this.recalculando = false;
        this.cargando = false;
        this.ruta.clear();
        this.acum.clear();
        this.pasos.clear();
        this.pasoIndex = -1;
        this.destNombre = "";
        this.calle = "";
        this.estado = "Sin destino";
        this.maniobraTexto = "";
        this.siguienteTexto = "";
        this.maniobraDistM = 0.0d;
        this.siguienteDistM = 0.0d;
        this.curva = 0.0d;
        this.etaS = 0.0d;
        this.traveledM = 0.0d;
        this.restM = 0.0d;
        this.totalS = 0.0d;
        this.totalM = 0.0d;
        this.repintar.run();
    }

    public boolean coincideDestino(double d, double d2) {
        return this.tieneDestino && Math.abs(this.destLat - d) < 1.0E-9d && Math.abs(this.destLon - d2) < 1.0E-9d;
    }

    public void cerrar() {
        this.io.shutdownNow();
        this.main.removeCallbacksAndMessages(null);
    }

    public ArrayList<double[]> ruta() {
        return this.ruta;
    }

    public String estado() {
        return this.estado;
    }

    public String calle() {
        return this.calle;
    }

    public String destinoNombre() {
        return this.destNombre;
    }

    public double restanteM() {
        return this.restM;
    }

    public double etaS() {
        return this.etaS;
    }

    public double totalM() {
        return this.totalM;
    }

    public boolean tieneDestino() {
        return this.tieneDestino;
    }

    public boolean llegado() {
        return this.llegado;
    }

    public boolean error() {
        return this.error;
    }

    public boolean recalculando() {
        return this.recalculando;
    }

    public Location ultima() {
        return this.ultima;
    }

    public double destLat() {
        return this.destLat;
    }

    public double destLon() {
        return this.destLon;
    }

    public float curva() {
        return (float) this.curva;
    }

    public int rutaVersion() {
        return this.rutaVersion;
    }

    public int pasoIndex() {
        return this.pasoIndex;
    }

    public double maniobraDistM() {
        return this.maniobraDistM;
    }

    public double siguienteDistM() {
        return this.siguienteDistM;
    }

    public int maniobraExit() {
        return this.maniobraExit;
    }

    public int maniobraCodigo() {
        return this.maniobraCodigo;
    }

    public String maniobraTexto() {
        return this.maniobraTexto;
    }

    public String siguienteTexto() {
        return this.siguienteTexto;
    }

    public int limite() {
        return this.limite;
    }

    public boolean gpsAntiguo() {
        if (this.ultima == null) {
            return true;
        }
        if (this.ultimoFixElapsed <= 0 || SystemClock.elapsedRealtime() - this.ultimoFixElapsed <= 10000) {
            return this.ultima.getTime() > 0 && System.currentTimeMillis() - this.ultima.getTime() > 12000;
        }
        return true;
    }

    public boolean senalBuena() {
        return (this.ultima == null || gpsAntiguo() || (this.ultima.hasAccuracy() && this.ultima.getAccuracy() > 80.0f)) ? false : true;
    }

    public float precisionM() {
        Location location = this.ultima;
        if (location == null || !location.hasAccuracy()) {
            return Float.NaN;
        }
        return this.ultima.getAccuracy();
    }

    public void dibujar(Canvas canvas, float f, float f2, float f3, Paint paint) {
        float fMin = Math.min(0.44f * f, 520.0f * f3);
        float f4 = (f - fMin) / 2.0f;
        float f5 = 18.0f * f3;
        this.lp.setStyle(Paint.Style.FILL);
        this.lp.setColor(-435482080);
        this.rr.set(f4, f5, fMin + f4, (56.0f * f3) + f5);
        float f6 = 16.0f * f3;
        canvas.drawRoundRect(this.rr, f6, f6, this.lp);
        this.lp.setColor(-1);
        this.lp.setTextSize(f5);
        this.lp.setTextAlign(Paint.Align.LEFT);
        String str = this.estado;
        if (str == null) {
            str = "";
        }
        float f7 = f4 + f5;
        canvas.drawText(str, f7, (24.0f * f3) + f5, this.lp);
        this.lp.setColor(-13058568);
        this.lp.setTextSize(13.0f * f3);
        String str2 = this.calle;
        canvas.drawText(str2 != null ? str2 : "", f7, f5 + (f3 * 45.0f), this.lp);
    }

    private static String distTxt(double d) {
        return d >= 1000.0d ? String.format(Locale.US, "%.1f km", Double.valueOf(d / 1000.0d)) : String.format(Locale.US, "%.0f m", Double.valueOf(d));
    }

    public static String leer(String str) throws Exception {
        HttpURLConnection httpURLConnection = (HttpURLConnection) new URL(str).openConnection();
        httpURLConnection.setConnectTimeout(8000);
        httpURLConnection.setReadTimeout(12000);
        httpURLConnection.setRequestProperty("User-Agent", Tema.USER_AGENT);
        try {
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(httpURLConnection.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            while (true) {
                String line = bufferedReader.readLine();
                if (line == null) {
                    return sb.toString();
                }
                sb.append(line);
            }
        } finally {
            httpURLConnection.disconnect();
        }
    }

    private static double dist(double[] dArr, double[] dArr2) {
        return Math.hypot((dArr[1] - dArr2[1]) * 111320.0d * Math.cos(Math.toRadians((dArr[0] + dArr2[0]) / 2.0d)), (dArr[0] - dArr2[0]) * 110540.0d);
    }

    private static double bearing(double[] dArr, double[] dArr2) {
        double radians = Math.toRadians(dArr2[1] - dArr[1]);
        return (Math.toDegrees(Math.atan2(Math.sin(radians) * Math.cos(Math.toRadians(dArr2[0])), (Math.cos(Math.toRadians(dArr[0])) * Math.sin(Math.toRadians(dArr2[0]))) - ((Math.sin(Math.toRadians(dArr[0])) * Math.cos(Math.toRadians(dArr2[0]))) * Math.cos(radians)))) + 360.0d) % 360.0d;
    }

    private static double[] proyectar(double[] dArr, double[] dArr2, double[] dArr3) {
        double d = dArr2[1];
        double d2 = dArr2[0];
        double d3 = dArr3[1] - d;
        double d4 = dArr3[0] - d2;
        double dMax = Math.max(0.0d, Math.min(1.0d, (((dArr[1] - d) * d3) + ((dArr[0] - d2) * d4)) / (((d3 * d3) + (d4 * d4)) + 1.0E-12d)));
        return new double[]{d2 + (d4 * dMax), d + (d3 * dMax)};
    }
}
