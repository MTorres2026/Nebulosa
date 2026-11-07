package com.nebulosa.carlauncher;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.PriorityQueue;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/* JADX INFO: loaded from: classes.dex */
public final class RutaEvPlanner {

    public static final class ClimaPunto {
        public double lat;
        public double lon;
        public double precipMm;
        public double temperaturaC = 20.0d;
        public double vientoDesdeGrados;
        public double vientoKmh;
    }

    public static final class MuestraDistancia {
        public int indice;
        public double km;
        public double lat;
        public double lon;
    }

    public static final class Parada {
        public Cargador cargador;
        public double kmDesdeAnterior;
        public double kwh;
        public int llegadaSoc;
        public double minutosCarga;
        public double minutosDesdeAnterior;
        public int salidaSoc;
        /* v85: plan B cercano a la parada (texto listo para mostrar). */
        public List<String> alternativas = new ArrayList();
    }

    private static int codificar(int i, int i2, int i3) {
        return (((i * 101) + i2) * 2) + i3;
    }

    private RutaEvPlanner() {
    }

    public static final class PuntoRuta {
        public double elevacion = Double.NaN;
        public double energiaKwh;
        public double km;
        public double lat;
        public double lon;
        public double minutos;
        public double velocidadKmh;

        public PuntoRuta(double d, double d2) {
            this.lat = d;
            this.lon = d2;
        }
    }

    public static final class Vehiculo {
        public String nombre = "BYD Seal U";
        public double capacidadKwh = 87.0d;
        public double maxDcKw = 140.0d;
        public double masaKg = 2140.0d;
        public double consumoRefWhKm = 190.0d;

        public Vehiculo copia() {
            Vehiculo vehiculo = new Vehiculo();
            vehiculo.nombre = this.nombre;
            vehiculo.capacidadKwh = this.capacidadKwh;
            vehiculo.maxDcKw = this.maxDcKw;
            vehiculo.masaKg = this.masaKg;
            vehiculo.consumoRefWhKm = this.consumoRefWhKm;
            return vehiculo;
        }

        JSONObject aJson() throws JSONException {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("nombre", this.nombre);
            jSONObject.put("capacidad", this.capacidadKwh);
            jSONObject.put("dc", this.maxDcKw);
            jSONObject.put("masa", this.masaKg);
            jSONObject.put("consumo", this.consumoRefWhKm);
            return jSONObject;
        }

        static Vehiculo desdeJson(JSONObject jSONObject) {
            Vehiculo vehiculo = new Vehiculo();
            if (jSONObject == null) {
                return vehiculo;
            }
            vehiculo.nombre = jSONObject.optString("nombre", vehiculo.nombre);
            vehiculo.capacidadKwh = jSONObject.optDouble("capacidad", vehiculo.capacidadKwh);
            vehiculo.maxDcKw = jSONObject.optDouble("dc", vehiculo.maxDcKw);
            vehiculo.masaKg = jSONObject.optDouble("masa", vehiculo.masaKg);
            vehiculo.consumoRefWhKm = jSONObject.optDouble("consumo", vehiculo.consumoRefWhKm);
            return vehiculo;
        }
    }

    public static final class Opciones {
        public int socInicial = 90;
        public int socDestino = 15;
        public int socMinCargador = 10;
        public int socMaxCarga = 85;
        public double potenciaMinKw = 50.0d;
        public double maxDesvioKm = 4.0d;
        public double velocidadMaxKmh = 120.0d;
        public double factorVelocidad = 1.0d;
        public double cargaKg = 150.0d;
        public double margenEnergia = 1.05d;
        public int objetivo = 1;
        public double minutosFijosCarga = 3.0d;
        public boolean permitirAcRespaldo = false;
        public boolean usarClima = true;
        /* v85: banda de incertidumbre del consumo y plan conservador. */
        public double incertidumbreConsumo = 0.15d;
        public boolean planConservador = true;
        public String operadoresEvitar = "";

        public Opciones copia() {
            Opciones opciones = new Opciones();
            opciones.socInicial = this.socInicial;
            opciones.socDestino = this.socDestino;
            opciones.socMinCargador = this.socMinCargador;
            opciones.socMaxCarga = this.socMaxCarga;
            opciones.potenciaMinKw = this.potenciaMinKw;
            opciones.maxDesvioKm = this.maxDesvioKm;
            opciones.velocidadMaxKmh = this.velocidadMaxKmh;
            opciones.factorVelocidad = this.factorVelocidad;
            opciones.cargaKg = this.cargaKg;
            opciones.margenEnergia = this.margenEnergia;
            opciones.objetivo = this.objetivo;
            opciones.minutosFijosCarga = this.minutosFijosCarga;
            opciones.permitirAcRespaldo = this.permitirAcRespaldo;
            opciones.usarClima = this.usarClima;
            opciones.incertidumbreConsumo = this.incertidumbreConsumo;
            opciones.planConservador = this.planConservador;
            opciones.operadoresEvitar = this.operadoresEvitar;
            return opciones;
        }

        JSONObject aJson() throws JSONException {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("soc0", this.socInicial);
            jSONObject.put("socd", this.socDestino);
            jSONObject.put("socc", this.socMinCargador);
            jSONObject.put("socm", this.socMaxCarga);
            jSONObject.put("kw", this.potenciaMinKw);
            jSONObject.put("desvio", this.maxDesvioKm);
            jSONObject.put("vmax", this.velocidadMaxKmh);
            jSONObject.put("fv", this.factorVelocidad);
            jSONObject.put("carga", this.cargaKg);
            jSONObject.put("margen", this.margenEnergia);
            jSONObject.put("objetivo", this.objetivo);
            jSONObject.put("fijos", this.minutosFijosCarga);
            jSONObject.put("ac", this.permitirAcRespaldo);
            jSONObject.put("clima", this.usarClima);
            jSONObject.put("inc", this.incertidumbreConsumo);
            jSONObject.put("cons", this.planConservador);
            String str = this.operadoresEvitar;
            if (str == null) {
                str = "";
            }
            jSONObject.put("evitar", str);
            return jSONObject;
        }

        static Opciones desdeJson(JSONObject jSONObject) {
            Opciones opciones = new Opciones();
            if (jSONObject == null) {
                return opciones;
            }
            opciones.socInicial = jSONObject.optInt("soc0", opciones.socInicial);
            opciones.socDestino = jSONObject.optInt("socd", opciones.socDestino);
            opciones.socMinCargador = jSONObject.optInt("socc", opciones.socMinCargador);
            opciones.socMaxCarga = jSONObject.optInt("socm", opciones.socMaxCarga);
            opciones.potenciaMinKw = jSONObject.optDouble("kw", opciones.potenciaMinKw);
            opciones.maxDesvioKm = jSONObject.optDouble("desvio", opciones.maxDesvioKm);
            opciones.velocidadMaxKmh = jSONObject.optDouble("vmax", opciones.velocidadMaxKmh);
            opciones.factorVelocidad = jSONObject.optDouble("fv", opciones.factorVelocidad);
            opciones.cargaKg = jSONObject.optDouble("carga", opciones.cargaKg);
            opciones.margenEnergia = jSONObject.optDouble("margen", opciones.margenEnergia);
            opciones.objetivo = jSONObject.optInt("objetivo", opciones.objetivo);
            opciones.minutosFijosCarga = jSONObject.optDouble("fijos", opciones.minutosFijosCarga);
            opciones.permitirAcRespaldo = jSONObject.optBoolean("ac", opciones.permitirAcRespaldo);
            opciones.usarClima = jSONObject.optBoolean("clima", opciones.usarClima);
            opciones.incertidumbreConsumo = Math.max(0.0d, Math.min(0.4d, jSONObject.optDouble("inc", opciones.incertidumbreConsumo)));
            opciones.planConservador = jSONObject.optBoolean("cons", opciones.planConservador);
            opciones.operadoresEvitar = jSONObject.optString("evitar", "");
            return opciones;
        }
    }

    public static final class Cargador {
        public boolean conectoresConocidos;
        public double lat;
        public double lon;
        public int numPuntos;
        public double potenciaCalculoKw;
        public double potenciaKw;
        public boolean tieneCcs;
        public String id = "";
        public String nombre = "Cargador";
        public String operador = "";
        public String direccion = "";
        public String conectores = "";
        public boolean aptoCoche = true;
        public String acceso = "";
        public String horario = "";
        public String fuente = "OSM";
        public double alongKm = -1.0d;
        public double lateralKm = 999.0d;

        public String titulo() {
            String str = this.nombre;
            if (str != null && !str.trim().isEmpty() && !"Cargador".equalsIgnoreCase(this.nombre.trim())) {
                return this.nombre.trim();
            }
            String str2 = this.operador;
            return (str2 == null || str2.trim().isEmpty()) ? "Cargador" : this.operador.trim();
        }

        JSONObject aJson() throws JSONException {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("id", this.id);
            jSONObject.put("n", this.nombre);
            jSONObject.put("op", this.operador);
            jSONObject.put("dir", this.direccion);
            jSONObject.put("lat", this.lat);
            jSONObject.put("lon", this.lon);
            jSONObject.put("kw", this.potenciaKw);
            jSONObject.put("kwc", this.potenciaCalculoKw);
            jSONObject.put("con", this.conectores);
            jSONObject.put("ccs", this.tieneCcs);
            jSONObject.put("conocidos", this.conectoresConocidos);
            jSONObject.put("coche", this.aptoCoche);
            jSONObject.put("puntos", this.numPuntos);
            jSONObject.put("acceso", this.acceso);
            jSONObject.put("horario", this.horario);
            jSONObject.put("fuente", this.fuente);
            jSONObject.put("along", this.alongKm);
            jSONObject.put("latkm", this.lateralKm);
            return jSONObject;
        }

        static Cargador desdeJson(JSONObject jSONObject) {
            Cargador cargador = new Cargador();
            cargador.id = jSONObject.optString("id", "");
            cargador.nombre = jSONObject.optString("n", "Cargador");
            cargador.operador = jSONObject.optString("op", "");
            cargador.direccion = jSONObject.optString("dir", "");
            cargador.lat = jSONObject.optDouble("lat", 0.0d);
            cargador.lon = jSONObject.optDouble("lon", 0.0d);
            double dOptDouble = jSONObject.optDouble("kw", 0.0d);
            cargador.potenciaKw = dOptDouble;
            cargador.potenciaCalculoKw = jSONObject.optDouble("kwc", dOptDouble);
            cargador.conectores = jSONObject.optString("con", "");
            cargador.tieneCcs = jSONObject.optBoolean("ccs", false);
            cargador.conectoresConocidos = jSONObject.optBoolean("conocidos", false);
            cargador.aptoCoche = jSONObject.optBoolean("coche", true);
            cargador.numPuntos = jSONObject.optInt("puntos", 0);
            cargador.acceso = jSONObject.optString("acceso", "");
            cargador.horario = jSONObject.optString("horario", "");
            cargador.fuente = jSONObject.optString("fuente", "OSM");
            cargador.alongKm = jSONObject.optDouble("along", -1.0d);
            cargador.lateralKm = jSONObject.optDouble("latkm", 999.0d);
            return cargador;
        }
    }

    public static final class Resultado {
        public double bajadaM;
        public double destinoLat;
        public double destinoLon;
        public double distanciaKm;
        public double energiaConducidaKwh;
        /* v85: energía central y banda de incertidumbre; la energía usada para
           planificar puede ser la conservadora (factorPlanEnergia > 1). */
        public double energiaCentralKwh;
        public double energiaMinKwh;
        public double energiaMaxKwh;
        public double factorPlanEnergia = 1.0d;
        public double minutosCarga;
        public double minutosConduccion;
        public double origenLat;
        public double origenLon;
        public double subidaM;
        public boolean viable;
        public long creadoMs = System.currentTimeMillis();
        public String origenNombre = "Origen";
        public String destinoNombre = "Destino";
        public Vehiculo vehiculo = new Vehiculo();
        public Opciones opciones = new Opciones();
        public List<PuntoRuta> ruta = new ArrayList();
        public List<Cargador> candidatos = new ArrayList();
        public List<Parada> paradas = new ArrayList();
        public List<String> avisos = new ArrayList();
        public int socLlegada = -1;

        public double minutosTotal() {
            return this.minutosConduccion + this.minutosCarga;
        }

        public double energiaEnKm(double d) {
            return RutaEvPlanner.energiaEnKm(this.ruta, d);
        }

        public double socPlanificadoEnKm(double d) {
            if (this.ruta.isEmpty()) {
                return this.opciones.socInicial;
            }
            double d2 = this.opciones.socInicial;
            double d3 = 0.0d;
            for (Parada parada : this.paradas) {
                if (parada.cargador != null && parada.cargador.alongKm <= d) {
                    d3 = parada.cargador.alongKm;
                    d2 = parada.salidaSoc;
                }
            }
            return Math.max(0.0d, Math.min(100.0d, d2 - ((Math.max(0.0d, energiaEnKm(d) - energiaEnKm(d3)) * 100.0d) / Math.max(1.0d, this.vehiculo.capacidadKwh))));
        }

        public JSONObject aJson() throws JSONException {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("v", 1);
            jSONObject.put("viable", this.viable);
            jSONObject.put("creado", this.creadoMs);
            jSONObject.put("origen", this.origenNombre);
            jSONObject.put("destino", this.destinoNombre);
            jSONObject.put("olat", this.origenLat);
            jSONObject.put("olon", this.origenLon);
            jSONObject.put("dlat", this.destinoLat);
            jSONObject.put("dlon", this.destinoLon);
            jSONObject.put("vehiculo", this.vehiculo.aJson());
            jSONObject.put("opciones", this.opciones.aJson());
            JSONArray jSONArray = new JSONArray();
            for (PuntoRuta puntoRuta : this.ruta) {
                JSONArray jSONArray2 = new JSONArray();
                jSONArray2.put(puntoRuta.lat);
                jSONArray2.put(puntoRuta.lon);
                jSONArray2.put(puntoRuta.km);
                jSONArray2.put(puntoRuta.minutos);
                jSONArray2.put(puntoRuta.energiaKwh);
                jSONArray2.put(Double.isNaN(puntoRuta.elevacion) ? -9999.0d : puntoRuta.elevacion);
                jSONArray2.put(puntoRuta.velocidadKmh);
                jSONArray.put(jSONArray2);
            }
            jSONObject.put("ruta", jSONArray);
            JSONArray jSONArray3 = new JSONArray();
            Iterator<Cargador> it = this.candidatos.iterator();
            while (it.hasNext()) {
                jSONArray3.put(it.next().aJson());
            }
            jSONObject.put("candidatos", jSONArray3);
            JSONArray jSONArray4 = new JSONArray();
            for (Parada parada : this.paradas) {
                JSONObject jSONObject2 = new JSONObject();
                jSONObject2.put("cid", parada.cargador == null ? "" : parada.cargador.id);
                jSONObject2.put("llegada", parada.llegadaSoc);
                jSONObject2.put("salida", parada.salidaSoc);
                jSONObject2.put("kwh", parada.kwh);
                jSONObject2.put("min", parada.minutosCarga);
                jSONObject2.put("km", parada.kmDesdeAnterior);
                jSONObject2.put("mind", parada.minutosDesdeAnterior);
                JSONArray jSONArrayAlt = new JSONArray();
                for (String alt : parada.alternativas) {
                    jSONArrayAlt.put(alt);
                }
                jSONObject2.put("alt", jSONArrayAlt);
                jSONArray4.put(jSONObject2);
            }
            jSONObject.put("paradas", jSONArray4);
            JSONArray jSONArray5 = new JSONArray();
            Iterator<String> it2 = this.avisos.iterator();
            while (it2.hasNext()) {
                jSONArray5.put(it2.next());
            }
            jSONObject.put("avisos", jSONArray5);
            jSONObject.put("dist", this.distanciaKm);
            jSONObject.put("mincond", this.minutosConduccion);
            jSONObject.put("mincarga", this.minutosCarga);
            jSONObject.put("energia", this.energiaConducidaKwh);
            jSONObject.put("energiaCentral", this.energiaCentralKwh);
            jSONObject.put("energiaMin", this.energiaMinKwh);
            jSONObject.put("energiaMax", this.energiaMaxKwh);
            jSONObject.put("factorPlan", this.factorPlanEnergia);
            jSONObject.put("socfin", this.socLlegada);
            jSONObject.put("subida", this.subidaM);
            jSONObject.put("bajada", this.bajadaM);
            return jSONObject;
        }

        public static Resultado desdeJson(String str) throws JSONException {
            JSONObject jSONObject = new JSONObject(str);
            Resultado resultado = new Resultado();
            resultado.viable = jSONObject.optBoolean("viable", false);
            resultado.creadoMs = jSONObject.optLong("creado", System.currentTimeMillis());
            resultado.origenNombre = jSONObject.optString("origen", "Origen");
            resultado.destinoNombre = jSONObject.optString("destino", "Destino");
            resultado.origenLat = jSONObject.optDouble("olat", 0.0d);
            resultado.origenLon = jSONObject.optDouble("olon", 0.0d);
            resultado.destinoLat = jSONObject.optDouble("dlat", 0.0d);
            resultado.destinoLon = jSONObject.optDouble("dlon", 0.0d);
            resultado.vehiculo = Vehiculo.desdeJson(jSONObject.optJSONObject("vehiculo"));
            resultado.opciones = Opciones.desdeJson(jSONObject.optJSONObject("opciones"));
            JSONArray jSONArrayOptJSONArray = jSONObject.optJSONArray("ruta");
            if (jSONArrayOptJSONArray != null) {
                for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
                    JSONArray jSONArray = jSONArrayOptJSONArray.getJSONArray(i);
                    PuntoRuta puntoRuta = new PuntoRuta(jSONArray.optDouble(0), jSONArray.optDouble(1));
                    puntoRuta.km = jSONArray.optDouble(2);
                    puntoRuta.minutos = jSONArray.optDouble(3);
                    puntoRuta.energiaKwh = jSONArray.optDouble(4);
                    double dOptDouble = jSONArray.optDouble(5, -9999.0d);
                    if (dOptDouble <= -9000.0d) {
                        dOptDouble = Double.NaN;
                    }
                    puntoRuta.elevacion = dOptDouble;
                    puntoRuta.velocidadKmh = jSONArray.optDouble(6);
                    resultado.ruta.add(puntoRuta);
                }
            }
            HashMap map = new HashMap();
            JSONArray jSONArrayOptJSONArray2 = jSONObject.optJSONArray("candidatos");
            if (jSONArrayOptJSONArray2 != null) {
                for (int i2 = 0; i2 < jSONArrayOptJSONArray2.length(); i2++) {
                    Cargador cargadorDesdeJson = Cargador.desdeJson(jSONArrayOptJSONArray2.getJSONObject(i2));
                    resultado.candidatos.add(cargadorDesdeJson);
                    map.put(cargadorDesdeJson.id, cargadorDesdeJson);
                }
            }
            JSONArray jSONArrayOptJSONArray3 = jSONObject.optJSONArray("paradas");
            if (jSONArrayOptJSONArray3 != null) {
                for (int i3 = 0; i3 < jSONArrayOptJSONArray3.length(); i3++) {
                    JSONObject jSONObject2 = jSONArrayOptJSONArray3.getJSONObject(i3);
                    Parada parada = new Parada();
                    parada.cargador = (Cargador) map.get(jSONObject2.optString("cid", ""));
                    parada.llegadaSoc = jSONObject2.optInt("llegada");
                    parada.salidaSoc = jSONObject2.optInt("salida");
                    parada.kwh = jSONObject2.optDouble("kwh");
                    parada.minutosCarga = jSONObject2.optDouble("min");
                    parada.kmDesdeAnterior = jSONObject2.optDouble("km");
                    parada.minutosDesdeAnterior = jSONObject2.optDouble("mind");
                    JSONArray jSONArrayAlt = jSONObject2.optJSONArray("alt");
                    if (jSONArrayAlt != null) {
                        for (int ia = 0; ia < jSONArrayAlt.length(); ia++) {
                            parada.alternativas.add(jSONArrayAlt.optString(ia));
                        }
                    }
                    if (parada.cargador != null) {
                        resultado.paradas.add(parada);
                    }
                }
            }
            JSONArray jSONArrayOptJSONArray4 = jSONObject.optJSONArray("avisos");
            if (jSONArrayOptJSONArray4 != null) {
                for (int i4 = 0; i4 < jSONArrayOptJSONArray4.length(); i4++) {
                    resultado.avisos.add(jSONArrayOptJSONArray4.optString(i4));
                }
            }
            resultado.distanciaKm = jSONObject.optDouble("dist");
            resultado.minutosConduccion = jSONObject.optDouble("mincond");
            resultado.minutosCarga = jSONObject.optDouble("mincarga");
            resultado.energiaConducidaKwh = jSONObject.optDouble("energia");
            resultado.energiaCentralKwh = jSONObject.optDouble("energiaCentral", resultado.energiaConducidaKwh);
            resultado.energiaMinKwh = jSONObject.optDouble("energiaMin", resultado.energiaCentralKwh);
            resultado.energiaMaxKwh = jSONObject.optDouble("energiaMax", resultado.energiaCentralKwh);
            resultado.factorPlanEnergia = jSONObject.optDouble("factorPlan", 1.0d);
            resultado.socLlegada = jSONObject.optInt("socfin", -1);
            resultado.subidaM = jSONObject.optDouble("subida");
            resultado.bajadaM = jSONObject.optDouble("bajada");
            return resultado;
        }
    }

    public static double distanciaKm(double d, double d2, double d3, double d4) {
        double radians = Math.toRadians(d3 - d);
        double d5 = radians / 2.0d;
        double radians2 = Math.toRadians(d4 - d2) / 2.0d;
        double dSin = (Math.sin(d5) * Math.sin(d5)) + (Math.cos(Math.toRadians(d)) * Math.cos(Math.toRadians(d3)) * Math.sin(radians2) * Math.sin(radians2));
        return 12742.0176d * Math.atan2(Math.sqrt(dSin), Math.sqrt(1.0d - dSin));
    }

    public static double rumboGrados(double d, double d2, double d3, double d4) {
        double d5 = d4 - d2;
        return (Math.toDegrees(Math.atan2(Math.sin(Math.toRadians(d5)) * Math.cos(Math.toRadians(d3)), (Math.cos(Math.toRadians(d)) * Math.sin(Math.toRadians(d3))) - ((Math.sin(Math.toRadians(d)) * Math.cos(Math.toRadians(d3))) * Math.cos(Math.toRadians(d5))))) + 360.0d) % 360.0d;
    }

    public static List<Double> distanciasAcumuladas(List<double[]> list) {
        ArrayList arrayList = new ArrayList();
        double dDistanciaKm = 0.0d;
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                int i2 = i - 1;
                dDistanciaKm += distanciaKm(list.get(i2)[0], list.get(i2)[1], list.get(i)[0], list.get(i)[1]);
            }
            arrayList.add(Double.valueOf(dDistanciaKm));
        }
        return arrayList;
    }

    public static List<MuestraDistancia> muestrear(List<double[]> list, List<Double> list2, int i) {
        double d;
        int i2;
        long j;
        ArrayList arrayList = new ArrayList();
        if (!list.isEmpty() && !list2.isEmpty()) {
            int i3 = 1;
            double dDoubleValue = list2.get(list2.size() - 1).doubleValue();
            long j2 = 4607182418800017408L;
            double d2 = i <= 1 ? dDoubleValue : dDoubleValue / (((double) i) - 1.0d);
            double d3 = 0.0d;
            int i4 = 0;
            while (i4 < list.size()) {
                if (list2.get(i4).doubleValue() + 1.0E-9d >= d3 || i4 == list.size() - i3) {
                    MuestraDistancia muestraDistancia = new MuestraDistancia();
                    muestraDistancia.indice = i4;
                    muestraDistancia.km = list2.get(i4).doubleValue();
                    d = dDoubleValue;
                    muestraDistancia.lat = list.get(i4)[0];
                    i2 = 1;
                    muestraDistancia.lon = list.get(i4)[1];
                    arrayList.add(muestraDistancia);
                    d3 += d2;
                    if (arrayList.size() < i || i4 == list.size() - 1) {
                        j = 4607182418800017408L;
                    } else {
                        j = 4607182418800017408L;
                        d3 = d + 1.0d;
                    }
                } else {
                    d = dDoubleValue;
                    j = j2;
                    i2 = i3;
                }
                i4++;
                i3 = i2;
                j2 = j;
                dDoubleValue = d;
            }
            double d4 = dDoubleValue;
            int i5 = i3;
            if (((MuestraDistancia) arrayList.get(arrayList.size() - i5)).indice != list.size() - i5) {
                MuestraDistancia muestraDistancia2 = new MuestraDistancia();
                muestraDistancia2.indice = list.size() - i5;
                muestraDistancia2.km = d4;
                muestraDistancia2.lat = list.get(muestraDistancia2.indice)[0];
                muestraDistancia2.lon = list.get(muestraDistancia2.indice)[i5];
                arrayList.add(muestraDistancia2);
            }
        }
        return arrayList;
    }

    public static List<MuestraDistancia> muestrearCadaKm(List<double[]> list, List<Double> list2, double d) {
        ArrayList arrayList = new ArrayList();
        if (list.isEmpty()) {
            return arrayList;
        }
        double dMax = 0.0d;
        for (int i = 0; i < list.size(); i++) {
            if (list2.get(i).doubleValue() + 1.0E-9d >= dMax || i == list.size() - 1) {
                MuestraDistancia muestraDistancia = new MuestraDistancia();
                muestraDistancia.indice = i;
                muestraDistancia.km = list2.get(i).doubleValue();
                muestraDistancia.lat = list.get(i)[0];
                muestraDistancia.lon = list.get(i)[1];
                arrayList.add(muestraDistancia);
                while (dMax <= list2.get(i).doubleValue()) {
                    dMax += Math.max(1.0d, d);
                }
            }
        }
        return arrayList;
    }

    /* JADX WARN: Code duplicated, block: B:47:0x0149  */
    public static Resultado prepararRuta(List<double[]> list, List<Double> list2, List<double[]> list3, List<ClimaPunto> list4, Vehiculo vehiculo, Opciones opciones) {
        int i;
        double d;
        double dMax;
        int i2;
        long j;
        List<Double> list5 = list2;
        Opciones opciones2 = opciones;
        Resultado resultado = new Resultado();
        resultado.vehiculo = vehiculo.copia();
        resultado.opciones = opciones.copia();
        if (list == null || list.size() < 2) {
            resultado.avisos.add("La ruta no contiene suficientes puntos.");
            return resultado;
        }
        ArrayList arrayList = new ArrayList();
        Iterator<double[]> it = list.iterator();
        while (true) {
            i = 0;
            if (!it.hasNext()) {
                break;
            }
            double[] next = it.next();
            if (arrayList.isEmpty() || distanciaKm(((double[]) arrayList.get(arrayList.size() - 1))[0], ((double[]) arrayList.get(arrayList.size() - 1))[1], next[0], next[1]) > 0.001d) {
                arrayList.add(next);
            }
        }
        List<Double> listDistanciasAcumuladas = distanciasAcumuladas(arrayList);
        double dDoubleValue = listDistanciasAcumuladas.get(listDistanciasAcumuladas.size() - 1).doubleValue();
        int i3 = 0;
        while (i3 < arrayList.size()) {
            PuntoRuta puntoRuta = new PuntoRuta(((double[]) arrayList.get(i3))[0], ((double[]) arrayList.get(i3))[1]);
            puntoRuta.km = listDistanciasAcumuladas.get(i3).doubleValue();
            puntoRuta.elevacion = interpolarElevacion(list3, puntoRuta.km);
            resultado.ruta.add(puntoRuta);
            i3++;
            dDoubleValue = dDoubleValue;
        }
        double d2 = dDoubleValue;
        if (list3 != null) {
            double d3 = Double.NaN;
            for (double[] dArr : list3) {
                if (!Double.isNaN(d3)) {
                    double d4 = dArr[1] - d3;
                    if (d4 > 3.0d) {
                        resultado.subidaM += d4;
                    } else if (d4 < -3.0d) {
                        resultado.bajadaM += -d4;
                    }
                }
                d3 = dArr[1];
            }
        }
        resultado.ruta.get(0).energiaKwh = 0.0d;
        resultado.ruta.get(0).minutos = 0.0d;
        if (list5 == null || list2.isEmpty()) {
            d = 70.0d;
        } else {
            double dDoubleValue2 = 0.0d;
            for (Double d5 : list2) {
                if (d5 != null && d5.doubleValue() > 1.0d) {
                    dDoubleValue2 += d5.doubleValue();
                    i++;
                }
            }
            if (i > 0) {
                d = dDoubleValue2 / ((double) i);
            } else {
                d = 70.0d;
            }
        }
        double d6 = 0.0d;
        double d7 = 0.0d;
        int i4 = 1;
        while (i4 < resultado.ruta.size()) {
            int i5 = i4 - 1;
            PuntoRuta puntoRuta2 = resultado.ruta.get(i5);
            PuntoRuta puntoRuta3 = resultado.ruta.get(i4);
            double d8 = d;
            double d9 = d6;
            double dMax2 = Math.max(0.0d, puntoRuta3.km - puntoRuta2.km);
            double d10 = d7;
            double dMax3 = Math.max(5.0d, Math.min(opciones2.velocidadMaxKmh, ((list5 == null || i5 >= list2.size() || list5.get(i5) == null || list5.get(i5).doubleValue() <= 1.0d) ? d8 : list5.get(i5).doubleValue()) * Math.max(0.5d, opciones2.factorVelocidad)));
            puntoRuta3.velocidadKmh = dMax3;
            if (i4 == 1) {
                puntoRuta2.velocidadKmh = dMax3;
            }
            double dMax4 = vehiculo.consumoRefWhKm * Math.max(0.45d, Math.min(2.4d, (Math.pow(dMax3 / 100.0d, 2.0d) * 0.57d) + 0.38d + ((100.0d / dMax3) * 0.05d)));
            if (!opciones2.usarClima || list4 == null || list4.isEmpty()) {
                dMax = dMax4;
                i2 = i4;
            } else {
                ClimaPunto climaPuntoClimaCercano = climaCercano(list4, (puntoRuta2.lat + puntoRuta3.lat) / 2.0d, (puntoRuta2.lon + puntoRuta3.lon) / 2.0d);
                i2 = i4;
                dMax = dMax4 * Math.max(0.75d, Math.min(1.35d, (Math.pow(Math.max(10.0d, dMax3 - (climaPuntoClimaCercano.vientoKmh * Math.cos(Math.toRadians(((climaPuntoClimaCercano.vientoDesdeGrados + 180.0d) % 360.0d) - rumboGrados(puntoRuta2.lat, puntoRuta2.lon, puntoRuta3.lat, puntoRuta3.lon))))) / Math.max(10.0d, dMax3), 2.0d) * 0.57d) + 0.43d)) * factorTemperatura(climaPuntoClimaCercano.temperaturaC) * (Math.min(0.08d, Math.max(0.0d, climaPuntoClimaCercano.precipMm) * 0.02d) + 1.0d);
            }
            double dMax5 = dMax * dMax2 * Math.max(0.8d, opciones.margenEnergia);
            if (Double.isNaN(puntoRuta2.elevacion) || Double.isNaN(puntoRuta3.elevacion)) {
                j = 0;
            } else {
                double d11 = puntoRuta3.elevacion - puntoRuta2.elevacion;
                double dMax6 = ((Math.max(800.0d, vehiculo.masaKg + opciones.cargaKg) * 9.80665d) * d11) / 3600.0d;
                j = 0;
                dMax5 = Math.max(22.0d * dMax2, dMax5 + (d11 > 0.0d ? dMax6 / 0.82d : dMax6 * 0.55d));
            }
            double d12 = d10 + (dMax5 / 1000.0d);
            d6 = d9 + ((dMax2 / dMax3) * 60.0d);
            puntoRuta3.energiaKwh = d12;
            puntoRuta3.minutos = d6;
            i4 = i2 + 1;
            d7 = d12;
            opciones2 = opciones;
            d = d8;
            resultado = resultado;
            list5 = list2;
        }
        Resultado resultado2 = resultado;
        Opciones opciones3 = opciones2;
        resultado2.distanciaKm = d2;
        resultado2.minutosConduccion = d6;
        /* v85: se conserva la estimación central y se muestra una banda ±incertidumbre.
           Si el plan es conservador, las paradas se calculan con el extremo alto. */
        double energiaCentral = d7;
        double inc = Math.max(0.0d, Math.min(0.4d, opciones3.incertidumbreConsumo));
        double factorPlan = opciones3.planConservador ? (1.0d + inc) : 1.0d;
        resultado2.energiaCentralKwh = energiaCentral;
        resultado2.energiaMinKwh = energiaCentral * (1.0d - inc);
        resultado2.energiaMaxKwh = energiaCentral * (1.0d + inc);
        resultado2.factorPlanEnergia = factorPlan;
        if (factorPlan != 1.0d) {
            for (PuntoRuta pr : resultado2.ruta) {
                pr.energiaKwh *= factorPlan;
            }
            energiaCentral *= factorPlan;
            resultado2.avisos.add(String.format(java.util.Locale.US, "Plan conservador: se añade +%.0f%% de energía al calcular las paradas.", inc * 100.0d));
        }
        resultado2.energiaConducidaKwh = energiaCentral;
        if (list3 == null || list3.isEmpty()) {
            resultado2.avisos.add("Sin datos de altitud: el cálculo usa solo velocidad y consumo de referencia.");
        }
        if (!opciones3.usarClima || list4 == null || list4.isEmpty()) {
            resultado2.avisos.add("Sin corrección meteorológica en este cálculo.");
        }
        return resultado2;
    }

    private static double interpolarElevacion(List<double[]> list, double d) {
        if (list == null || list.isEmpty()) {
            return Double.NaN;
        }
        if (d <= list.get(0)[0]) {
            return list.get(0)[1];
        }
        for (int i = 1; i < list.size(); i++) {
            double[] dArr = list.get(i - 1);
            double[] dArr2 = list.get(i);
            double d2 = dArr2[0];
            if (d <= d2) {
                if (Math.abs(d2 - dArr[0]) < 1.0E-9d) {
                    return dArr2[1];
                }
                double d3 = dArr[0];
                double d4 = (d - d3) / (dArr2[0] - d3);
                double d5 = dArr[1];
                return d5 + (d4 * (dArr2[1] - d5));
            }
        }
        return list.get(list.size() - 1)[1];
    }

    private static ClimaPunto climaCercano(List<ClimaPunto> list, double d, double d2) {
        ClimaPunto climaPunto = list.get(0);
        double d3 = Double.MAX_VALUE;
        for (ClimaPunto climaPunto2 : list) {
            double dDistanciaKm = distanciaKm(d, d2, climaPunto2.lat, climaPunto2.lon);
            if (dDistanciaKm < d3) {
                climaPunto = climaPunto2;
                d3 = dDistanciaKm;
            }
        }
        return climaPunto;
    }

    /* v85: factores expuestos para calibrar el consumo de referencia con un viaje real. */
    public static double factorConsumoVelocidad(double velocidadKmh) {
        double v = Math.max(5.0d, velocidadKmh);
        return Math.max(0.45d, Math.min(2.4d, (Math.pow(v / 100.0d, 2.0d) * 0.57d) + 0.38d + ((100.0d / v) * 0.05d)));
    }

    public static double factorConsumoTemperatura(double temperaturaC) {
        return factorTemperatura(temperaturaC);
    }

    public static double referenciaDesdeObservacion(double observadoWhKm, double velocidadMediaKmh, double temperaturaC) {
        double ref = observadoWhKm / (factorConsumoVelocidad(velocidadMediaKmh) * factorConsumoTemperatura(temperaturaC));
        return Math.max(70.0d, Math.min(450.0d, ref));
    }

    private static double factorTemperatura(double d) {
        double[][] dArr = {new double[]{-10.0d, 1.3d}, new double[]{0.0d, 1.2d}, new double[]{5.0d, 1.14d}, new double[]{10.0d, 1.08d}, new double[]{15.0d, 1.03d}, new double[]{20.0d, 1.0d}, new double[]{25.0d, 1.01d}, new double[]{30.0d, 1.05d}, new double[]{35.0d, 1.09d}, new double[]{42.0d, 1.15d}};
        double[] dArr2 = dArr[0];
        if (d <= dArr2[0]) {
            return dArr2[1];
        }
        for (int i = 1; i < 10; i++) {
            double[] dArr3 = dArr[i];
            double d2 = dArr3[0];
            if (d <= d2) {
                double[] dArr4 = dArr[i - 1];
                double d3 = dArr4[0];
                double d4 = (d - d3) / (d2 - d3);
                double d5 = dArr4[1];
                return d5 + (d4 * (dArr3[1] - d5));
            }
        }
        return dArr[9][1];
    }

    public static double energiaEnKm(List<PuntoRuta> list, double d) {
        if (list == null || list.isEmpty() || d <= 0.0d) {
            return 0.0d;
        }
        int size = list.size() - 1;
        if (d >= list.get(size).km) {
            return list.get(size).energiaKwh;
        }
        int i = 0;
        while (i < size) {
            int i2 = (i + size) / 2;
            if (list.get(i2).km < d) {
                i = i2 + 1;
            } else {
                size = i2;
            }
        }
        PuntoRuta puntoRuta = list.get(i);
        PuntoRuta puntoRuta2 = list.get(Math.max(0, i - 1));
        if (Math.abs(puntoRuta.km - puntoRuta2.km) < 1.0E-9d) {
            return puntoRuta.energiaKwh;
        }
        return puntoRuta2.energiaKwh + (((d - puntoRuta2.km) / (puntoRuta.km - puntoRuta2.km)) * (puntoRuta.energiaKwh - puntoRuta2.energiaKwh));
    }

    public static double tiempoEnKm(List<PuntoRuta> list, double d) {
        if (list == null || list.isEmpty() || d <= 0.0d) {
            return 0.0d;
        }
        int size = list.size() - 1;
        if (d >= list.get(size).km) {
            return list.get(size).minutos;
        }
        int i = 0;
        while (i < size) {
            int i2 = (i + size) / 2;
            if (list.get(i2).km < d) {
                i = i2 + 1;
            } else {
                size = i2;
            }
        }
        PuntoRuta puntoRuta = list.get(i);
        PuntoRuta puntoRuta2 = list.get(Math.max(0, i - 1));
        if (Math.abs(puntoRuta.km - puntoRuta2.km) < 1.0E-9d) {
            return puntoRuta.minutos;
        }
        return puntoRuta2.minutos + (((d - puntoRuta2.km) / (puntoRuta.km - puntoRuta2.km)) * (puntoRuta.minutos - puntoRuta2.minutos));
    }

    public static Resultado planificar(Resultado resultado, List<Cargador> list, Vehiculo vehiculo, Opciones opciones) {
        Resultado resultadoCopiarBase = copiarBase(resultado, vehiculo, opciones);
        if (resultadoCopiarBase.ruta.size() < 2) {
            return resultadoCopiarBase;
        }
        ArrayList arrayList = new ArrayList();
        arrayList.add(opciones.copia());
        Opciones opcionesCopia = opciones.copia();
        opcionesCopia.potenciaMinKw = Math.min(opcionesCopia.potenciaMinKw, 22.0d);
        arrayList.add(opcionesCopia);
        Opciones opcionesCopia2 = opcionesCopia.copia();
        opcionesCopia2.socMinCargador = Math.max(5, opcionesCopia2.socMinCargador - 5);
        opcionesCopia2.socDestino = Math.max(5, opcionesCopia2.socDestino - 5);
        arrayList.add(opcionesCopia2);
        Opciones opcionesCopia3 = opcionesCopia2.copia();
        opcionesCopia3.permitirAcRespaldo = true;
        arrayList.add(opcionesCopia3);
        for (int i = 0; i < arrayList.size(); i++) {
            Opciones opciones2 = (Opciones) arrayList.get(i);
            List<Cargador> listFiltrarCandidatos = filtrarCandidatos(resultadoCopiarBase.ruta, list, opciones2);
            Resultado resultadoOptimizar = optimizar(resultadoCopiarBase, listFiltrarCandidatos, vehiculo, opciones2);
            if (resultadoOptimizar != null) {
                resultadoOptimizar.candidatos = listFiltrarCandidatos;
                if (i == 1) {
                    resultadoOptimizar.avisos.add("He tenido que aceptar cargadores de menor potencia o potencia no indicada en OSM.");
                }
                if (i == 2) {
                    resultadoOptimizar.avisos.add("He reducido 5 puntos la reserva de llegada para encontrar una ruta viable.");
                }
                if (i == 3) {
                    resultadoOptimizar.avisos.add("La única solución encontrada puede usar carga AC lenta como respaldo. Revisa cada parada.");
                }
                if (listFiltrarCandidatos.isEmpty() && !resultadoOptimizar.paradas.isEmpty()) {
                    resultadoOptimizar.avisos.add("No se han encontrado cargadores útiles junto a la ruta.");
                }
                anadirAlternativas(resultadoOptimizar, listFiltrarCandidatos);
                resultadoOptimizar.avisos.add("OpenStreetMap no confirma si un cargador está libre o averiado en este momento: verifica cada parada en la app del operador o Electromaps y lleva un plan B.");
                return resultadoOptimizar;
            }
        }
        resultadoCopiarBase.viable = false;
        resultadoCopiarBase.candidatos = filtrarCandidatos(resultadoCopiarBase.ruta, list, opciones);
        resultadoCopiarBase.socLlegada = (int) Math.floor(((double) opciones.socInicial) - ((resultadoCopiarBase.energiaConducidaKwh * 100.0d) / Math.max(1.0d, vehiculo.capacidadKwh)));
        resultadoCopiarBase.avisos.add("No he encontrado una combinación viable con los cargadores y reservas elegidos. Prueba a aumentar el desvío, bajar la potencia mínima o reducir las reservas.");
        return resultadoCopiarBase;
    }

    /* v85: propone hasta 2 cargadores alternativos cercanos a cada parada. */
    private static void anadirAlternativas(Resultado resultado, List<Cargador> candidatos) {
        if (resultado == null || candidatos == null) {
            return;
        }
        for (Parada parada : resultado.paradas) {
            parada.alternativas.clear();
            if (parada.cargador == null) {
                continue;
            }
            List<Cargador> cerca = new ArrayList();
            for (Cargador c : candidatos) {
                if (c == null || c.id.equals(parada.cargador.id) || !c.aptoCoche) {
                    continue;
                }
                double dAlong = Math.abs(c.alongKm - parada.cargador.alongKm);
                if (dAlong <= 25.0d && c.lateralKm <= Math.max(6.0d, resultado.opciones.maxDesvioKm)) {
                    cerca.add(c);
                }
            }
            Collections.sort(cerca, (a, b) -> Double.compare(Math.abs(a.alongKm - parada.cargador.alongKm) + a.lateralKm, Math.abs(b.alongKm - parada.cargador.alongKm) + b.lateralKm));
            for (int i = 0; i < Math.min(2, cerca.size()); i++) {
                Cargador c = cerca.get(i);
                String kw = c.potenciaKw > 0.0d ? String.format(java.util.Locale.US, "%.0f kW", c.potenciaKw) : "potencia no indicada";
                parada.alternativas.add(String.format(java.util.Locale.US, "%s · %s · a %.0f km de la parada", c.titulo(), kw, Math.abs(c.alongKm - parada.cargador.alongKm)));
            }
        }
    }

    private static Resultado copiarBase(Resultado resultado, Vehiculo vehiculo, Opciones opciones) {
        Resultado resultado2 = new Resultado();
        resultado2.creadoMs = System.currentTimeMillis();
        resultado2.origenNombre = resultado.origenNombre;
        resultado2.destinoNombre = resultado.destinoNombre;
        resultado2.origenLat = resultado.origenLat;
        resultado2.origenLon = resultado.origenLon;
        resultado2.destinoLat = resultado.destinoLat;
        resultado2.destinoLon = resultado.destinoLon;
        resultado2.vehiculo = vehiculo.copia();
        resultado2.opciones = opciones.copia();
        resultado2.ruta = resultado.ruta;
        resultado2.avisos.addAll(resultado.avisos);
        resultado2.distanciaKm = resultado.distanciaKm;
        resultado2.minutosConduccion = resultado.minutosConduccion;
        resultado2.energiaConducidaKwh = resultado.energiaConducidaKwh;
        resultado2.energiaCentralKwh = resultado.energiaCentralKwh;
        resultado2.energiaMinKwh = resultado.energiaMinKwh;
        resultado2.energiaMaxKwh = resultado.energiaMaxKwh;
        resultado2.factorPlanEnergia = resultado.factorPlanEnergia;
        resultado2.subidaM = resultado.subidaM;
        resultado2.bajadaM = resultado.bajadaM;
        return resultado2;
    }

    public static List<Cargador> filtrarCandidatos(List<PuntoRuta> list, List<Cargador> list2, Opciones opciones) {
        Cargador cargador;
        ArrayList<Cargador> arrayList = new ArrayList();
        if (list == null || list.isEmpty() || list2 == null) {
            return arrayList;
        }
        double d = list.get(list.size() - 1).km;
        ArrayList arrayList2 = new ArrayList();
        if (opciones.operadoresEvitar != null) {
            for (String str : opciones.operadoresEvitar.split(",")) {
                String lowerCase = str.trim().toLowerCase(Locale.ROOT);
                if (!lowerCase.isEmpty()) {
                    arrayList2.add(lowerCase);
                }
            }
        }
        for (Cargador cargador2 : list2) {
            if (cargador2 != null && cargador2.aptoCoche) {
                double[] dArrProyectar = proyectar(list, cargador2.lat, cargador2.lon);
                cargador2.alongKm = dArrProyectar[0];
                cargador2.lateralKm = dArrProyectar[1];
                if (cargador2.lateralKm <= opciones.maxDesvioKm && cargador2.alongKm >= 0.3d && cargador2.alongKm <= d - 0.3d) {
                    String lowerCase2 = cargador2.acceso == null ? "" : cargador2.acceso.toLowerCase(Locale.ROOT);
                    if (!lowerCase2.equals("private") && !lowerCase2.equals("no")) {
                        String lowerCase3 = ((cargador2.operador == null ? "" : cargador2.operador) + " " + (cargador2.nombre != null ? cargador2.nombre : "")).toLowerCase(Locale.ROOT);
                        Iterator it = arrayList2.iterator();
                        do {
                            if (!it.hasNext()) {
                                if (cargador2.conectoresConocidos && !cargador2.tieneCcs && !opciones.permitirAcRespaldo) {
                                    break;
                                }
                                if (cargador2.potenciaKw > 0.0d) {
                                    cargador2.potenciaCalculoKw = cargador2.potenciaKw;
                                } else if (!cargador2.conectoresConocidos || cargador2.tieneCcs) {
                                    cargador2.potenciaCalculoKw = 50.0d;
                                } else {
                                    cargador2.potenciaCalculoKw = 11.0d;
                                }
                                if (cargador2.potenciaCalculoKw >= opciones.potenciaMinKw) {
                                    arrayList.add(cargador2);
                                    break;
                                }
                                break;
                            }
                        } while (!lowerCase3.contains((String) it.next()));
                    }
                }
            }
        }
        Collections.sort(arrayList, new Comparator<Cargador>() { // from class: com.nebulosa.carlauncher.RutaEvPlanner.1
            @Override // java.util.Comparator
            public int compare(Cargador cargador3, Cargador cargador4) {
                int iCompare = Double.compare(cargador3.alongKm, cargador4.alongKm);
                return iCompare != 0 ? iCompare : Double.compare(cargador4.potenciaCalculoKw, cargador3.potenciaCalculoKw);
            }
        });
        ArrayList<Cargador> arrayList3 = new ArrayList();
        for (Cargador cargador3 : arrayList) {
            Iterator it2 = arrayList3.iterator();
            do {
                if (!it2.hasNext()) {
                    cargador = null;
                    break;
                }
                cargador = (Cargador) it2.next();
            } while (distanciaKm(cargador3.lat, cargador3.lon, cargador.lat, cargador.lon) >= 0.2d);
            if (cargador == null) {
                arrayList3.add(cargador3);
            } else if (puntuacion(cargador3) > puntuacion(cargador)) {
                arrayList3.remove(cargador);
                arrayList3.add(cargador3);
            }
        }
        Collections.sort(arrayList3, new Comparator<Cargador>() { // from class: com.nebulosa.carlauncher.RutaEvPlanner.2
            @Override // java.util.Comparator
            public int compare(Cargador cargador4, Cargador cargador5) {
                return Double.compare(cargador4.alongKm, cargador5.alongKm);
            }
        });
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        for (Cargador cargador4 : arrayList3) {
            int iFloor = (int) Math.floor(cargador4.alongKm / 8.0d);
            List arrayList4 = (List) linkedHashMap.get(Integer.valueOf(iFloor));
            if (arrayList4 == null) {
                arrayList4 = new ArrayList();
                linkedHashMap.put(Integer.valueOf(iFloor), arrayList4);
            }
            arrayList4.add(cargador4);
        }
        ArrayList arrayList5 = new ArrayList();
        for (Object objList : linkedHashMap.values()) {
            List list3 = (List) objList;
            Collections.sort(list3, new Comparator<Cargador>() { // from class: com.nebulosa.carlauncher.RutaEvPlanner.3
                @Override // java.util.Comparator
                public int compare(Cargador cargador5, Cargador cargador6) {
                    return Double.compare(RutaEvPlanner.puntuacion(cargador6), RutaEvPlanner.puntuacion(cargador5));
                }
            });
            for (int i = 0; i < Math.min(3, list3.size()); i++) {
                arrayList5.add((Cargador) list3.get(i));
            }
        }
        Collections.sort(arrayList5, new Comparator<Cargador>() { // from class: com.nebulosa.carlauncher.RutaEvPlanner.4
            @Override // java.util.Comparator
            public int compare(Cargador cargador5, Cargador cargador6) {
                return Double.compare(cargador5.alongKm, cargador6.alongKm);
            }
        });
        return arrayList5.size() > 160 ? new ArrayList(arrayList5.subList(0, 160)) : arrayList5;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static double puntuacion(Cargador cargador) {
        double dMin = (Math.min(180.0d, cargador.potenciaCalculoKw) * 1.4d) - (cargador.lateralKm * 18.0d);
        if (cargador.tieneCcs) {
            dMin += 30.0d;
        }
        double dMin2 = dMin + (((double) Math.min(12, Math.max(0, cargador.numPuntos))) * 2.0d);
        return cargador.potenciaKw <= 0.0d ? dMin2 - 18.0d : dMin2;
    }

    public static double[] proyectar(List<PuntoRuta> list, double d, double d2) {
        double d3;
        double dMax;
        double d4 = Double.MAX_VALUE;
        int i = 1;
        double d5 = 0.0d;
        while (i < list.size()) {
            PuntoRuta puntoRuta = list.get(i - 1);
            PuntoRuta puntoRuta2 = list.get(i);
            double radians = Math.toRadians((puntoRuta.lat + puntoRuta2.lat) / 2.0d);
            int i2 = i;
            double radians2 = Math.toRadians(puntoRuta2.lon - puntoRuta.lon) * Math.cos(radians) * 6371.0088d;
            double radians3 = Math.toRadians(puntoRuta2.lat - puntoRuta.lat) * 6371.0088d;
            double radians4 = Math.toRadians(d2 - puntoRuta.lon) * Math.cos(radians) * 6371.0088d;
            double radians5 = Math.toRadians(d - puntoRuta.lat) * 6371.0088d;
            double d6 = (radians2 * radians2) + (radians3 * radians3);
            if (d6 <= 1.0E-12d) {
                dMax = 0.0d;
                d3 = 0.0d;
            } else {
                d3 = 0.0d;
                dMax = Math.max(0.0d, Math.min(1.0d, (((radians4 - 0.0d) * radians2) + ((radians5 - 0.0d) * radians3)) / d6));
            }
            double d7 = radians4 - ((radians2 * dMax) + d3);
            double d8 = radians5 - ((radians3 * dMax) + d3);
            double dSqrt = Math.sqrt((d7 * d7) + (d8 * d8));
            if (dSqrt < d4) {
                d5 = (dMax * (puntoRuta2.km - puntoRuta.km)) + puntoRuta.km;
                d4 = dSqrt;
            } else {
                d5 = d5;
            }
            i = i2 + 1;
        }
        return new double[]{d5, d4};
    }

    private static final class Nodo {
        double accesoKm;
        double accesoKwh;
        double accesoMin;
        double alongKm;
        int cargadorIdx;
        double lateralKm;
        int tipo;

        private Nodo() {
            this.cargadorIdx = -1;
        }
    }

    private static final class Item implements Comparable<Item> {
        double coste;
        int estado;

        Item(int i, double d) {
            this.estado = i;
            this.coste = d;
        }

        @Override // java.lang.Comparable
        public int compareTo(Item item) {
            return Double.compare(this.coste, item.coste);
        }
    }

    /* JADX WARN: Code duplicated, block: B:119:0x0459  */
    /* JADX WARN: Code duplicated, block: B:120:0x047e  */
    /* JADX WARN: Code duplicated, block: B:123:0x0488  */
    private static Resultado optimizar(Resultado resultado, List<Cargador> list, Vehiculo vehiculo, Opciones opciones) {
        double d;
        double d2 = 0.0d;
        HashMap map;
        double dMax;
        Resultado resultado2;
        HashMap map2;
        double dMax2;
        HashMap map3;
        HashMap map4;
        int i;
        char c;
        int iIntValue;
        Resultado resultado3;
        ArrayList arrayList;
        int i2;
        byte[] bArr;
        PriorityQueue priorityQueue;
        Vehiculo vehiculo2;
        int i3;
        Resultado resultado4 = resultado;
        List<Cargador> list2 = list;
        Vehiculo vehiculo3 = vehiculo;
        Opciones opciones2 = opciones;
        ArrayList arrayList2 = new ArrayList();
        int i4 = 1;
        double d3 = resultado4.ruta.get(resultado4.ruta.size() - 1).km;
        Nodo nodo = new Nodo();
        nodo.tipo = 0;
        double d4 = 0.0d;
        nodo.alongKm = 0.0d;
        arrayList2.add(nodo);
        int i5 = 0;
        while (i5 < list.size()) {
            Cargador cargador = list2.get(i5);
            Nodo nodo2 = new Nodo();
            nodo2.tipo = i4;
            nodo2.cargadorIdx = i5;
            nodo2.alongKm = cargador.alongKm;
            nodo2.lateralKm = cargador.lateralKm;
            nodo2.accesoKm = Math.max(d4, cargador.lateralKm) * 1.3d;
            nodo2.accesoMin = (nodo2.accesoKm / 32.0d) * 60.0d;
            nodo2.accesoKwh = ((nodo2.accesoKm * consumoLocalWhKm(resultado4.ruta, cargador.alongKm, vehiculo3.consumoRefWhKm)) / 1000.0d) * resultado4.factorPlanEnergia;
            arrayList2.add(nodo2);
            i5++;
            i4 = 1;
            d4 = 0.0d;
        }
        Nodo nodo3 = new Nodo();
        int i6 = 2;
        nodo3.tipo = 2;
        nodo3.alongKm = d3;
        arrayList2.add(nodo3);
        int size = arrayList2.size();
        int i7 = size * 202;
        double[] dArr = new double[i7];
        int[] iArr = new int[i7];
        byte[] bArr2 = new byte[i7];
        for (int i8 = 0; i8 < i7; i8++) {
            dArr[i8] = Double.POSITIVE_INFINITY;
            iArr[i8] = -1;
        }
        int iCodificar = codificar(0, Math.max(0, Math.min(100, opciones2.socInicial)), 0);
        dArr[iCodificar] = 0.0d;
        PriorityQueue priorityQueue2 = new PriorityQueue();
        priorityQueue2.add(new Item(iCodificar, 0.0d));
        double d5 = opciones2.objetivo == 0 ? 3.0d : opciones2.objetivo == 2 ? 22 : 8;
        while (!priorityQueue2.isEmpty()) {
            Item item = (Item) priorityQueue2.poll();
            d5 = d5;
            if (item.coste <= dArr[item.estado] + 1.0E-9d) {
                int i9 = item.estado % i6;
                int i10 = item.estado / i6;
                int i11 = i10 % 101;
                int i12 = i10 / 101;
                Nodo nodo4 = (Nodo) arrayList2.get(i12);
                int i13 = iCodificar;
                if (nodo4.tipo == 1 && i11 < Math.min(100, opciones2.socMaxCarga)) {
                    Cargador cargador2 = list2.get(nodo4.cargadorIdx);
                    int i14 = i11 + 1;
                    double dMinutosCarga = minutosCarga(i11, i14, cargador2, vehiculo3);
                    if (i9 == 0) {
                        dMinutosCarga += opciones2.minutosFijosCarga + d5;
                        if (cargador2.potenciaKw <= 0.0d) {
                            dMinutosCarga += 4.0d;
                        }
                        if (cargador2.acceso != null && cargador2.acceso.toLowerCase(Locale.ROOT).contains("customer")) {
                            dMinutosCarga += 6.0d;
                        }
                        i3 = 1;
                        if (cargador2.numPuntos == 1) {
                            dMinutosCarga += 2.0d;
                        }
                    } else {
                        i3 = 1;
                    }
                    if (opciones2.objetivo == i3 && i11 >= 80) {
                        dMinutosCarga += 0.25d;
                    }
                    relajar(dArr, iArr, bArr2, priorityQueue2, item.estado, codificar(i12, i14, i3), item.coste + dMinutosCarga, (byte) 1);
                }
                if (nodo4.tipo == 2) {
                    resultado3 = resultado;
                    arrayList = arrayList2;
                    i2 = size;
                    bArr = bArr2;
                    priorityQueue = priorityQueue2;
                    vehiculo2 = vehiculo;
                    break;
                }
                int i15 = i12 + 1;
                while (true) {
                    if (i15 >= size) {
                        resultado3 = resultado;
                        arrayList = arrayList2;
                        i2 = size;
                        bArr = bArr2;
                        priorityQueue = priorityQueue2;
                        vehiculo2 = vehiculo;
                        break;
                    }
                    Nodo nodo5 = (Nodo) arrayList2.get(i15);
                    resultado3 = resultado;
                    ArrayList arrayList3 = arrayList2;
                    i2 = size;
                    double dEnergiaEnKm = energiaEnKm(resultado3.ruta, nodo5.alongKm) - energiaEnKm(resultado3.ruta, nodo4.alongKm);
                    vehiculo2 = vehiculo;
                    if (dEnergiaEnKm > vehiculo2.capacidadKwh * 1.05d) {
                        bArr = bArr2;
                        arrayList = arrayList3;
                        if (nodo5.alongKm - nodo4.alongKm > 40.0d) {
                            opciones2 = opciones;
                            priorityQueue = priorityQueue2;
                            break;
                        }
                    } else {
                        bArr = bArr2;
                        arrayList = arrayList3;
                    }
                    int i16 = i11;
                    PriorityQueue priorityQueue3 = priorityQueue2;
                    int iFloor = (int) Math.floor((((double) i11) - ((((dEnergiaEnKm + nodo4.accesoKwh) + nodo5.accesoKwh) * 100.0d) / Math.max(1.0d, vehiculo2.capacidadKwh))) + 1.0E-9d);
                    if (iFloor < 0) {
                        opciones2 = opciones;
                    } else {
                        if (nodo5.tipo == 1) {
                            opciones2 = opciones;
                            if (iFloor < opciones2.socMinCargador) {
                            }
                        } else {
                            opciones2 = opciones;
                        }
                        if (nodo5.tipo != 2 || iFloor >= opciones2.socDestino) {
                            relajar(dArr, iArr, bArr, priorityQueue3, item.estado, codificar(i15, iFloor, 0), item.coste + Math.max(0.0d, (tiempoEnKm(resultado3.ruta, nodo5.alongKm) - tiempoEnKm(resultado3.ruta, nodo4.alongKm)) + nodo4.accesoMin + nodo5.accesoMin), (byte) 2);
                        }
                    }
                    i15++;
                    size = i2;
                    bArr2 = bArr;
                    arrayList2 = arrayList;
                    priorityQueue2 = priorityQueue3;
                    i11 = i16;
                }
                resultado4 = resultado3;
                vehiculo3 = vehiculo2;
                iCodificar = i13;
                size = i2;
                bArr2 = bArr;
                arrayList2 = arrayList;
                priorityQueue2 = priorityQueue;
                i6 = 2;
                list2 = list;
            }
        }
        Resultado resultado5 = resultado4;
        ArrayList arrayList4 = arrayList2;
        int i17 = size;
        int i18 = iCodificar;
        byte[] bArr3 = bArr2;
        Vehiculo vehiculo4 = vehiculo3;
        int i19 = -1;
        double d6 = Double.POSITIVE_INFINITY;
        for (int i20 = opciones2.socDestino; i20 <= 100; i20++) {
            int iCodificar2 = codificar(i17 - 1, i20, 0);
            double d7 = dArr[iCodificar2];
            if (d7 < d6) {
                i19 = iCodificar2;
                d6 = d7;
            }
        }
        if (i19 < 0 || Double.isInfinite(d6)) {
            return null;
        }
        ArrayList arrayList5 = new ArrayList();
        while (i19 != -1) {
            arrayList5.add(new int[]{i19, bArr3[i19]});
            int i21 = i18;
            if (i19 == i21) {
                break;
            }
            i19 = iArr[i19];
            i18 = i21;
        }
        Collections.reverse(arrayList5);
        Resultado resultadoCopiarBase = copiarBase(resultado5, vehiculo4, opciones2);
        resultadoCopiarBase.viable = true;
        List<Cargador> list3 = list;
        resultadoCopiarBase.candidatos = list3;
        HashMap map5 = new HashMap();
        HashMap map6 = new HashMap();
        double d8 = 0.0d;
        double d9 = 0.0d;
        double d10 = 0.0d;
        int i22 = 1;
        double dMax3 = 0.0d;
        double d11 = 0.0d;
        double dMax4 = 0.0d;
        while (i22 < arrayList5.size()) {
            int i23 = ((int[]) arrayList5.get(i22 - 1))[0];
            int i24 = ((int[]) arrayList5.get(i22))[0];
            int i25 = ((int[]) arrayList5.get(i22))[1];
            int[] iArrDecodificar = decodificar(i23);
            int[] iArrDecodificar2 = decodificar(i24);
            ArrayList arrayList6 = arrayList5;
            if (i25 != 2) {
                map3 = map6;
                dMax = d8;
                resultado = resultado5;
                resultado2 = resultadoCopiarBase;
                map4 = map5;
            } else {
                Nodo nodo6 = (Nodo) arrayList4.get(iArrDecodificar[0]);
                Nodo nodo7 = (Nodo) arrayList4.get(iArrDecodificar2[0]);
                Nodo nodo8 = nodo6;
                if (nodo6.tipo == 1) {
                    d = d10;
                    if (iArrDecodificar[2] == 1) {
                        Cargador cargador3 = list3.get(nodo8.cargadorIdx);
                        Parada parada = new Parada();
                        parada.cargador = cargador3;
                        if (map5.containsKey(Integer.valueOf(iArrDecodificar[0]))) {
                            iIntValue = ((Integer) map5.get(Integer.valueOf(iArrDecodificar[0]))).intValue();
                            c = 1;
                        } else {
                            c = 1;
                            iIntValue = iArrDecodificar[1];
                        }
                        parada.llegadaSoc = iIntValue;
                        parada.salidaSoc = iArrDecodificar[c];
                        d8 = d8;
                        nodo8 = nodo8;
                        parada.kwh = Math.max(0.0d, (((double) (parada.salidaSoc - parada.llegadaSoc)) * vehiculo4.capacidadKwh) / 100.0d);
                        parada.minutosCarga = minutosCarga(parada.llegadaSoc, parada.salidaSoc, cargador3, vehiculo4) + opciones2.minutosFijosCarga;
                        double[] dArr2 = (double[]) map6.get(Integer.valueOf(iArrDecodificar[0]));
                        if (dArr2 != null) {
                            dMax3 = dArr2[0];
                        }
                        parada.kmDesdeAnterior = dMax3;
                        if (dArr2 != null) {
                            d11 = dArr2[1];
                        }
                        parada.minutosDesdeAnterior = d11;
                        resultadoCopiarBase.paradas.add(parada);
                        d9 += parada.minutosCarga;
                        d2 = 0.0d;
                        dMax3 = 0.0d;
                    }
                    double d12 = d9;
                    Nodo nodo9 = nodo8;
                    double dEnergiaEnKm2 = (energiaEnKm(resultado.ruta, nodo7.alongKm) - energiaEnKm(resultado.ruta, nodo9.alongKm)) + nodo9.accesoKwh + nodo7.accesoKwh;
                    double dTiempoEnKm = (tiempoEnKm(resultado.ruta, nodo7.alongKm) - tiempoEnKm(resultado.ruta, nodo9.alongKm)) + nodo9.accesoMin + nodo7.accesoMin;
                    map = map6;
                    double d13 = (nodo7.alongKm - nodo9.alongKm) + nodo9.accesoKm + nodo7.accesoKm;
                    dMax = d8 + Math.max(0.0d, dTiempoEnKm);
                    double dMax5 = d + Math.max(0.0d, d13);
                    resultado2 = resultadoCopiarBase;
                    map2 = map5;
                    dMax4 += Math.max(0.0d, dEnergiaEnKm2);
                    dMax3 += Math.max(0.0d, d13);
                    dMax2 = Math.max(0.0d, dTiempoEnKm) + d2;
                    if (nodo7.tipo == 1) {
                        map4 = map2;
                        map4.put(Integer.valueOf(iArrDecodificar2[0]), Integer.valueOf(iArrDecodificar2[1]));
                        i = 2;
                        map3 = map;
                        map3.put(Integer.valueOf(iArrDecodificar2[0]), new double[]{dMax3, dMax2});
                    } else {
                        map3 = map;
                        map4 = map2;
                        i = 2;
                    }
                    if (nodo7.tipo == i) {
                        resultado2.socLlegada = iArrDecodificar2[1];
                    }
                    d9 = d12;
                    d10 = dMax5;
                    d11 = dMax2;
                } else {
                    d = d10;
                }
                d2 = d11;
                double d14 = d9;
                Nodo nodo10 = nodo8;
                double dEnergiaEnKm3 = (energiaEnKm(resultado.ruta, nodo7.alongKm) - energiaEnKm(resultado.ruta, nodo10.alongKm)) + nodo10.accesoKwh + nodo7.accesoKwh;
                double dTiempoEnKm2 = (tiempoEnKm(resultado.ruta, nodo7.alongKm) - tiempoEnKm(resultado.ruta, nodo10.alongKm)) + nodo10.accesoMin + nodo7.accesoMin;
                map = map6;
                double d15 = (nodo7.alongKm - nodo10.alongKm) + nodo10.accesoKm + nodo7.accesoKm;
                dMax = d8 + Math.max(0.0d, dTiempoEnKm2);
                double dMax6 = d + Math.max(0.0d, d15);
                resultado2 = resultadoCopiarBase;
                map2 = map5;
                dMax4 += Math.max(0.0d, dEnergiaEnKm3);
                dMax3 += Math.max(0.0d, d15);
                dMax2 = Math.max(0.0d, dTiempoEnKm2) + d2;
                if (nodo7.tipo == 1) {
                    map4 = map2;
                    map4.put(Integer.valueOf(iArrDecodificar2[0]), Integer.valueOf(iArrDecodificar2[1]));
                    i = 2;
                    map3 = map;
                    map3.put(Integer.valueOf(iArrDecodificar2[0]), new double[]{dMax3, dMax2});
                } else {
                    map3 = map;
                    map4 = map2;
                    i = 2;
                }
                if (nodo7.tipo == i) {
                    resultado2.socLlegada = iArrDecodificar2[1];
                }
                d9 = d14;
                d10 = dMax6;
                d11 = dMax2;
            }
            i22++;
            list3 = list;
            vehiculo4 = vehiculo;
            opciones2 = opciones;
            resultado5 = resultado;
            map5 = map4;
            resultadoCopiarBase = resultado2;
            map6 = map3;
            arrayList5 = arrayList6;
            d8 = dMax;
        }
        Resultado resultado6 = resultadoCopiarBase;
        resultado6.distanciaKm = d10;
        resultado6.minutosConduccion = d8;
        resultado6.minutosCarga = d9;
        resultado6.energiaConducidaKwh = dMax4;
        if (resultado6.paradas.isEmpty() && resultado6.energiaConducidaKwh > vehiculo.capacidadKwh) {
            resultado6.avisos.add("La ruta directa supera la energía nominal del perfil; revisa capacidad y consumo.");
        }
        Iterator<Parada> it = resultado6.paradas.iterator();
        boolean z = false;
        while (it.hasNext()) {
            if (it.next().cargador.potenciaKw <= 0.0d) {
                z = true;
            }
        }
        if (z) {
            resultado6.avisos.add("Alguna parada no indica potencia en OpenStreetMap; la he calculado de forma conservadora a 50 kW. Verifícala en la app del operador.");
        }
        return resultado6;
    }

    private static int[] decodificar(int i) {
        int i2 = i % 2;
        int i3 = i / 2;
        return new int[]{i3 / 101, i3 % 101, i2};
    }

    private static void relajar(double[] dArr, int[] iArr, byte[] bArr, PriorityQueue<Item> priorityQueue, int i, int i2, double d, byte b) {
        if (1.0E-9d + d < dArr[i2]) {
            dArr[i2] = d;
            iArr[i2] = i;
            bArr[i2] = b;
            priorityQueue.add(new Item(i2, d));
        }
    }

    private static double consumoLocalWhKm(List<PuntoRuta> list, double d, double d2) {
        if (list != null && !list.isEmpty()) {
            double d3 = list.get(list.size() - 1).km;
            double dMax = Math.max(0.0d, d - 3.0d);
            double dMin = Math.min(d3, d + 3.0d);
            double d4 = dMin - dMax;
            if (d4 < 0.5d) {
                return d2;
            }
            double dEnergiaEnKm = ((energiaEnKm(list, dMin) - energiaEnKm(list, dMax)) * 1000.0d) / d4;
            if (dEnergiaEnKm >= 60.0d && dEnergiaEnKm <= 600.0d) {
                return dEnergiaEnKm;
            }
        }
        return d2;
    }

    public static double potenciaVehiculoKw(double d, Vehiculo vehiculo) {
        double d2 = 0.78d;
        if (d >= 10.0d) {
            if (d < 25.0d) {
                d2 = 0.9d;
            } else if (d >= 40.0d) {
                if (d < 55.0d) {
                    d2 = 0.63d;
                } else if (d < 70.0d) {
                    d2 = 0.5d;
                } else if (d < 80.0d) {
                    d2 = 0.4d;
                } else {
                    d2 = d < 90.0d ? 0.25d : 0.15d;
                }
            }
        }
        return Math.max(3.0d, vehiculo.maxDcKw * d2);
    }

    public static double minutosCarga(int i, int i2, Cargador cargador, Vehiculo vehiculo) {
        double dMax = 0.0d;
        if (i2 <= i) {
            return 0.0d;
        }
        double d = 50.0d;
        if (cargador != null && cargador.potenciaCalculoKw > 0.0d) {
            d = cargador.potenciaCalculoKw;
        }
        while (i < i2) {
            dMax += ((vehiculo.capacidadKwh / 100.0d) / (Math.max(3.0d, Math.min(d, potenciaVehiculoKw(((double) i) + 0.5d, vehiculo))) * 0.93d)) * 60.0d;
            i++;
        }
        return dMax;
    }
}
