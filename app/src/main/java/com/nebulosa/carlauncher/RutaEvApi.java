package com.nebulosa.carlauncher;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;
import org.json.JSONObject;

/* JADX INFO: loaded from: classes.dex */
public final class RutaEvApi {
    private static long ultimaViaAvisoMs = 0;
    private static String ultimaViaClaseAviso = "";
    private static long ultimaViaIdAviso = 0;
    private static String ultimaViaRefAviso = "";

    public static final class AvisoCarretera {
        public int limiteKmh = -1;
        public String via = "";
        public long viaId = 0;
        public String viaClase = "";
        public String viaRef = "";
        public boolean viaIdentificada = false;
        public float confianzaLimite = 0.0f;
        public float distanciaViaM = -1.0f;
        public double radarLat = Double.NaN;
        public double radarLon = Double.NaN;
        public String radarNombre = "";
        public float radarDistanciaM = -1.0f;
    }

    public interface Progreso {
        void mensaje(String str);
    }

    /* v111: sitios cercanos para las ayudas a la conducción (cargadores, radares,
       gasolineras, aparcamientos y señales). Una sola consulta a Overpass por tipo. */
    private static final String[] SERVIDORES_OVERPASS = {
            "https://overpass-api.de/api/interpreter",
            "https://overpass.kumi.systems/api/interpreter",
            "https://overpass.private.coffee/api/interpreter"
    };

    public static final class PuntoCercano {
        public String tipo = "";
        public String id = "";
        public String nombre = "";
        public String detalle = "";
        /** Subtipo para elegir el icono en el mapa: stop, ceda, semaforo, baden… */
        public String sub = "";
        public double lat;
        public double lon;
        public float distanciaM = -1.0f;
    }

    public static List<PuntoCercano> buscarCercanos(double lat, double lon, String tipo, int radioM) throws Exception {
        List<PuntoCercano> salida = new ArrayList<PuntoCercano>();
        if (!Double.isFinite(lat) || !Double.isFinite(lon) || lat < -90.0d || lat > 90.0d) {
            return salida;
        }
        /* v128: antes se recortaba a 6 km; ahora se puede buscar lejos cuando no
           hay cargadores cerca (10, 20, 40 km). */
        final int radio = Math.max(200, Math.min(60000, radioM));
        /* v121: se pregunta a la vez a los tres servidores de Overpass y a Photon,
           y se recoge lo que llegue en 12 s. Antes iban en fila con 30 s cada uno y
           el panel se quedaba en «Buscando…» minuto y medio. */
        java.util.concurrent.ExecutorService pool =
                java.util.concurrent.Executors.newFixedThreadPool(4);
        java.util.List<java.util.concurrent.Future<List<PuntoCercano>>> trabajos =
                new ArrayList<java.util.concurrent.Future<List<PuntoCercano>>>();
        final boolean conPhoton = !"senal".equals(tipo);
        try {
            for (final String servidor : SERVIDORES_OVERPASS) {
                trabajos.add(pool.submit(new java.util.concurrent.Callable<List<PuntoCercano>>() {
                    @Override
                    public List<PuntoCercano> call() throws Exception {
                        return cercanosOverpass(lat, lon, tipo, radio, servidor);
                    }
                }));
            }
            if (conPhoton) {
                trabajos.add(pool.submit(new java.util.concurrent.Callable<List<PuntoCercano>>() {
                    @Override
                    public List<PuntoCercano> call() throws Exception {
                        return cercanosPhoton(lat, lon, tipo, radio);
                    }
                }));
            }
            long limite = System.currentTimeMillis() + 12000L;
            boolean hayOverpass = false;
            String ultimoError = null;
            for (java.util.concurrent.Future<List<PuntoCercano>> trabajo : trabajos) {
                if (hayOverpass) {
                    trabajo.cancel(true);
                    continue;
                }
                long quedan = limite - System.currentTimeMillis();
                if (quedan <= 0L) {
                    trabajo.cancel(true);
                    continue;
                }
                try {
                    List<PuntoCercano> parcial = trabajo.get(quedan, java.util.concurrent.TimeUnit.MILLISECONDS);
                    if (parcial != null && !parcial.isEmpty()) {
                        boolean esPhoton = trabajo == trabajos.get(trabajos.size() - 1) && conPhoton;
                        if (!esPhoton) {
                            /* Overpass trae todo lo que hay: con eso basta. */
                            hayOverpass = true;
                        }
                        salida.addAll(parcial);
                    }
                } catch (Exception e) {
                    ultimoError = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                }
            }
            if (salida.isEmpty() && ultimoError != null) {
                throw new Exception(ultimoError);
            }
        } finally {
            pool.shutdownNow();
        }
        sinDuplicados(salida);
        ordenarCercanos(salida);
        return salida;
    }

    /* El mismo cargador puede llegar de Overpass y de Photon: se queda uno. */
    private static void sinDuplicados(List<PuntoCercano> lista) {
        java.util.LinkedHashMap<String, PuntoCercano> unicos =
                new java.util.LinkedHashMap<String, PuntoCercano>();
        for (PuntoCercano punto : lista) {
            String clave = Math.round(punto.lat * 10000.0d) + ":" + Math.round(punto.lon * 10000.0d);
            PuntoCercano previo = unicos.get(clave);
            if (previo == null || (previo.detalle == null || previo.detalle.length() == 0)
                    && punto.detalle != null && punto.detalle.length() > 0) {
                unicos.put(clave, punto);
            }
        }
        lista.clear();
        lista.addAll(unicos.values());
    }

    /* v115: «¿dónde estoy?». Dirección legible del punto exacto del GPS.
       Nominatim primero (es el que ya usa la app para buscar y responde bien),
       Photon como respaldo y, si los dos fallan, se lanza el error para poder
       enseñarlo en pantalla. */
    public static String direccion(double lat, double lon) throws Exception {
        if (!Double.isFinite(lat) || !Double.isFinite(lon)) {
            return "";
        }
        Exception primero = null;
        try {
            String texto = direccionNominatim(lat, lon);
            if (texto != null && texto.length() > 0) {
                return texto;
            }
        } catch (Exception e) {
            primero = e;
        }
        try {
            String texto = direccionPhoton(lat, lon);
            if (texto != null && texto.length() > 0) {
                return texto;
            }
        } catch (Exception e) {
            if (primero == null) {
                primero = e;
            }
        }
        if (primero != null) {
            throw primero;
        }
        return "";
    }

    private static String direccionNominatim(double lat, double lon) throws Exception {
        JSONObject raiz = getJson("https://nominatim.openstreetmap.org/reverse?format=jsonv2&zoom=18"
                + "&addressdetails=1&accept-language=es&lat=" + num(lat) + "&lon=" + num(lon), 12000);
        JSONObject direccion = raiz.optJSONObject("address");
        String nombre = raiz.optString("display_name", "");
        if (direccion == null) {
            return nombre;
        }
        String via = primeroNoVacio(direccion, "road", "pedestrian", "footway", "residential", "path");
        String numero = direccion.optString("house_number", "");
        String postal = direccion.optString("postcode", "");
        String poblacion = primeroNoVacio(direccion, "city", "town", "village", "municipality", "hamlet");
        if (poblacion.isEmpty()) {
            poblacion = primeroNoVacio(direccion, "suburb", "county", "state");
        }
        StringBuilder linea = new StringBuilder();
        if (via.isEmpty()) {
            String lugar = primeroNoVacio(direccion, "amenity", "building", "leisure", "tourism", "shop");
            if (!lugar.isEmpty()) {
                linea.append(lugar);
            } else if (!nombre.isEmpty()) {
                int coma = nombre.indexOf(',');
                linea.append(coma > 0 ? nombre.substring(0, coma) : nombre);
            }
        } else {
            linea.append(via);
            if (!numero.isEmpty()) {
                linea.append(' ').append(numero);
            }
        }
        if (!poblacion.isEmpty() && !poblacion.equalsIgnoreCase(linea.toString())) {
            if (linea.length() > 0) {
                linea.append(", ");
            }
            if (!postal.isEmpty()) {
                linea.append(postal).append(' ');
            }
            linea.append(poblacion);
        }
        return linea.toString();
    }

    private static String primeroNoVacio(JSONObject objeto, String... claves) {
        for (String clave : claves) {
            String valor = objeto.optString(clave, "");
            if (valor != null && valor.trim().length() > 0) {
                return valor.trim();
            }
        }
        return "";
    }

    private static String direccionPhoton(double lat, double lon) throws Exception {
        JSONArray features = getJson("https://photon.komoot.io/reverse?lat=" + num(lat)
                + "&lon=" + num(lon) + "&limit=1", 12000).optJSONArray("features");
        if (features == null || features.length() == 0) {
            return "";
        }
        JSONObject propiedades = features.optJSONObject(0) == null ? null
                : features.optJSONObject(0).optJSONObject("properties");
        if (propiedades == null) {
            return "";
        }
        String nombre = propiedades.optString("name", "");
        String calle = propiedades.optString("street", "");
        String numero = propiedades.optString("housenumber", "");
        String ciudad = propiedades.optString("city", "");
        String provincia = propiedades.optString("state", "");
        String postal = propiedades.optString("postcode", "");
        StringBuilder linea = new StringBuilder();
        if (calle != null && !calle.isEmpty()) {
            linea.append(calle);
            if (numero != null && !numero.isEmpty()) {
                linea.append(' ').append(numero);
            }
        } else if (nombre != null && !nombre.isEmpty()) {
            linea.append(nombre);
        }
        String poblacion = ciudad != null && !ciudad.isEmpty() ? ciudad : provincia;
        if (poblacion != null && !poblacion.isEmpty() && !poblacion.equalsIgnoreCase(linea.toString())) {
            if (linea.length() > 0) {
                linea.append(", ");
            }
            if (postal != null && !postal.isEmpty()) {
                linea.append(postal).append(' ');
            }
            linea.append(poblacion);
        }
        return linea.toString();
    }

    /** Photon: una sola consulta por etiqueta de OSM, muy estable. */
    private static List<PuntoCercano> cercanosPhoton(double lat, double lon, String tipo, int radioM) throws Exception {
        List<PuntoCercano> salida = new ArrayList<PuntoCercano>();
        String etiqueta;
        if ("cargador".equals(tipo)) {
            etiqueta = "amenity%3Acharging_station";
        } else if ("gasolinera".equals(tipo)) {
            etiqueta = "amenity%3Afuel";
        } else if ("parking".equals(tipo)) {
            etiqueta = "amenity%3Aparking";
        } else if ("radar".equals(tipo)) {
            etiqueta = "highway%3Aspeed_camera";
        } else {
            return salida;
        }
        double km = Math.max(0.5d, Math.min(5.0d, radioM / 1000.0d));
        String url = "https://photon.komoot.io/reverse?lat=" + num(lat) + "&lon=" + num(lon)
                + "&radius=" + num(km) + "&limit=50&osm_tag=" + etiqueta;
        JSONArray features = getJson(url, 15000).optJSONArray("features");
        if (features == null) {
            return salida;
        }
        for (int i = 0; i < features.length(); i++) {
            JSONObject feature = features.optJSONObject(i);
            if (feature == null) {
                continue;
            }
            JSONObject geometria = feature.optJSONObject("geometry");
            JSONArray coordenadas = geometria == null ? null : geometria.optJSONArray("coordinates");
            if (coordenadas == null || coordenadas.length() < 2) {
                continue;
            }
            double pLon = coordenadas.optDouble(0, Double.NaN);
            double pLat = coordenadas.optDouble(1, Double.NaN);
            if (Double.isNaN(pLat) || Double.isNaN(pLon)) {
                continue;
            }
            JSONObject propiedades = feature.optJSONObject("properties");
            HashMap<String, String> etiquetas = new HashMap<String, String>();
            if (propiedades != null) {
                Iterator<String> claves = propiedades.keys();
                while (claves.hasNext()) {
                    String clave = claves.next();
                    etiquetas.put(clave, propiedades.optString(clave, ""));
                }
                if (!etiquetas.containsKey("name")) {
                    String calle = etiquetas.get("street");
                    if (calle != null && !calle.isEmpty()) {
                        etiquetas.put("name", calle);
                    }
                }
            }
            PuntoCercano punto = new PuntoCercano();
            punto.tipo = tipo;
            punto.lat = pLat;
            punto.lon = pLon;
            punto.id = "P" + etiquetas.get("osm_type") + etiquetas.get("osm_id");
            punto.distanciaM = (float) distanciaMetros(lat, lon, pLat, pLon);
            rellenarPunto(punto, tipo, etiquetas);
            if (punto.nombre == null || punto.nombre.trim().isEmpty()) {
                punto.nombre = nombrePorDefecto(tipo);
            }
            if (punto.detalle == null || punto.detalle.trim().isEmpty()) {
                String ciudad = etiquetas.get("city");
                punto.detalle = ciudad == null ? "" : ciudad;
            }
            salida.add(punto);
        }
        return salida;
    }

    private static void ordenarCercanos(List<PuntoCercano> lista) {
        java.util.Collections.sort(lista, new java.util.Comparator<PuntoCercano>() {
            @Override
            public int compare(PuntoCercano a, PuntoCercano b) {
                return Float.compare(a.distanciaM, b.distanciaM);
            }
        });
        while (lista.size() > 25) {
            lista.remove(lista.size() - 1);
        }
    }

    private static List<PuntoCercano> cercanosOverpass(double lat, double lon, String tipo, int radio, String servidor) throws Exception {
        List<PuntoCercano> salida = new ArrayList<PuntoCercano>();
        String filtro;
        if ("cargador".equals(tipo)) {
            filtro = "nwr[\"amenity\"=\"charging_station\"]";
        } else if ("gasolinera".equals(tipo)) {
            filtro = "nwr[\"amenity\"=\"fuel\"]";
        } else if ("parking".equals(tipo)) {
            filtro = "nwr[\"amenity\"=\"parking\"]";
        } else if ("radar".equals(tipo)) {
            filtro = "nwr[\"highway\"=\"speed_camera\"]";
        } else if ("senal".equals(tipo)) {
            filtro = "nwr[\"highway\"~\"^(stop|give_way|traffic_signals)$\"];"
                    + "nwr[\"traffic_sign\"];nwr[\"traffic_calming\"]";
        } else {
            return salida;
        }
        if ("cargador".equals(tipo)) {
            /* también los puntos sueltos de carga y las gasolineras con electricidad */
            filtro = filtro + ";nwr[\"man_made\"=\"charge_point\"];nwr[\"amenity\"]"
                    + "[\"fuel:electricity\"=\"yes\"]";
        }
        String consulta = "[out:json][timeout:25];(";
        StringBuilder cuerpo = new StringBuilder();
        for (String trozo : filtro.split(";")) {
            if (trozo.trim().isEmpty()) {
                continue;
            }
            cuerpo.append(trozo).append("(around:").append(radio).append(',')
                    .append(num(lat)).append(',').append(num(lon)).append(");");
        }
        /* v128: como ahora se busca lejos, se pide un tope de resultados para no
           descargar media provincia. */
        consulta = consulta + cuerpo + ");out tags center " + (radio > 8000 ? 150 : 300) + ";";
        JSONArray elementos = getJson(servidor + "?data=" + enc(consulta), 11000).optJSONArray("elements");
        if (elementos == null) {
            return salida;
        }
        for (int i = 0; i < elementos.length(); i++) {
            JSONObject elemento = elementos.optJSONObject(i);
            if (elemento == null) {
                continue;
            }
            double pLat = elemento.optDouble("lat", Double.NaN);
            double pLon = elemento.optDouble("lon", Double.NaN);
            JSONObject centro = elemento.optJSONObject("center");
            if ((Double.isNaN(pLat) || Double.isNaN(pLon)) && centro != null) {
                pLat = centro.optDouble("lat", Double.NaN);
                pLon = centro.optDouble("lon", Double.NaN);
            }
            if (Double.isNaN(pLat) || Double.isNaN(pLon)) {
                continue;
            }
            HashMap<String, String> etiquetas = new HashMap<String, String>();
            JSONObject tags = elemento.optJSONObject("tags");
            if (tags != null) {
                Iterator<String> claves = tags.keys();
                while (claves.hasNext()) {
                    String clave = claves.next();
                    etiquetas.put(clave, tags.optString(clave, ""));
                }
            }
            PuntoCercano punto = new PuntoCercano();
            punto.tipo = tipo;
            punto.lat = pLat;
            punto.lon = pLon;
            punto.id = elemento.optString("type", "") + elemento.optLong("id", 0L);
            punto.distanciaM = (float) distanciaMetros(lat, lon, pLat, pLon);
            rellenarPunto(punto, tipo, etiquetas);
            if (punto.nombre == null || punto.nombre.trim().isEmpty()) {
                punto.nombre = nombrePorDefecto(tipo);
            }
            salida.add(punto);
        }
        return salida;
    }

    private static String nombrePorDefecto(String tipo) {
        if ("cargador".equals(tipo)) {
            return "Cargador";
        }
        if ("radar".equals(tipo)) {
            return "Radar";
        }
        if ("gasolinera".equals(tipo)) {
            return "Gasolinera";
        }
        if ("parking".equals(tipo)) {
            return "Aparcamiento";
        }
        return "Señal";
    }

    private static void rellenarPunto(PuntoCercano punto, String tipo, Map<String, String> tags) {
        String nombre = texto(tags, "name");
        if (nombre.isEmpty()) {
            nombre = texto(tags, "brand");
        }
        if (nombre.isEmpty()) {
            nombre = texto(tags, "operator");
        }
        punto.nombre = nombre;
        if ("cargador".equals(tipo)) {
            RutaEvPlanner.Cargador cargador = new RutaEvPlanner.Cargador();
            cargador.lat = punto.lat;
            cargador.lon = punto.lon;
            aplicarTags(cargador, tags);
            if (punto.nombre.isEmpty()) {
                punto.nombre = cargador.titulo();
            }
            StringBuilder detalle = new StringBuilder();
            if (cargador.potenciaKw > 0.0d) {
                detalle.append(Math.round(cargador.potenciaKw)).append(" kW");
            }
            if (cargador.conectores != null && !cargador.conectores.trim().isEmpty()) {
                if (detalle.length() > 0) {
                    detalle.append(" · ");
                }
                detalle.append(cargador.conectores.trim());
            }
            if (cargador.numPuntos > 0) {
                if (detalle.length() > 0) {
                    detalle.append(" · ");
                }
                detalle.append(cargador.numPuntos).append(" puntos");
            }
            if (detalle.length() == 0) {
                detalle.append("Potencia sin datos");
            }
            punto.detalle = detalle.toString();
        } else if ("radar".equals(tipo)) {
            String limite = texto(tags, "maxspeed");
            String fiscal = texto(tags, "enforcement");
            StringBuilder detalle = new StringBuilder("Radar");
            if (!limite.isEmpty()) {
                detalle.append(" · límite ").append(limite);
            }
            if (fiscal.contains("average")) {
                detalle.append(" · de tramo");
            }
            punto.detalle = detalle.toString();
        } else if ("senal".equals(tipo)) {
            String via = texto(tags, "highway");
            String senal = texto(tags, "traffic_sign");
            String calma = texto(tags, "traffic_calming");
            String textoDetalle = "";
            punto.sub = "senal";
            if ("stop".equals(via)) {
                textoDetalle = "Stop";
                punto.sub = "stop";
            } else if ("give_way".equals(via)) {
                textoDetalle = "Ceda el paso";
                punto.sub = "ceda";
            } else if ("traffic_signals".equals(via)) {
                textoDetalle = "Semáforo";
                punto.sub = "semaforo";
            } else if (!calma.isEmpty()) {
                textoDetalle = "Baden / lomo de asno";
                punto.sub = "baden";
            } else if (!senal.isEmpty()) {
                textoDetalle = "Señal " + senal.replace(';', ',');
                if (senal.contains("stop")) {
                    punto.sub = "stop";
                } else if (senal.contains("give_way")) {
                    punto.sub = "ceda";
                }
            }
            punto.detalle = textoDetalle;
            if (punto.nombre.isEmpty()) {
                punto.nombre = textoDetalle.isEmpty() ? "Señal" : textoDetalle;
            }
        } else if ("gasolinera".equals(tipo)) {
            StringBuilder detalle = new StringBuilder("Gasolinera");
            String combustible = texto(tags, "fuel:diesel");
            if ("yes".equals(combustible)) {
                detalle.append(" · gasóleo");
            }
            String precio = texto(tags, "charge");
            if (!precio.isEmpty()) {
                detalle.append(" · ").append(precio);
            }
            punto.detalle = detalle.toString();
        } else if ("parking".equals(tipo)) {
            StringBuilder detalle = new StringBuilder("Aparcamiento");
            String plazas = texto(tags, "capacity");
            if (!plazas.isEmpty()) {
                detalle.append(" · ").append(plazas).append(" plazas");
            }
            String tarifa = texto(tags, "fee");
            if ("no".equals(tarifa)) {
                detalle.append(" · gratis");
            } else if ("yes".equals(tarifa)) {
                detalle.append(" · de pago");
            }
            punto.detalle = detalle.toString();
        }
    }


    public static final class RutaBase {
        public double distanciaM;
        public double duracionS;
        public List<double[]> coords = new ArrayList();
        public List<Double> velocidadesKmh = new ArrayList();
    }

    static final class ViaCandidata {
        String clase;
        double distanciaM;
        double distanciaOsrmM;
        long id;
        int limiteKmh;
        List<Long> nodosSegmento;
        List<Long> nodosVia;
        String nombre;
        String ref;
        double rumboSegmento;
        double score;
        boolean segmentoOsrm;
        Map<String, String> tags;

        private ViaCandidata() {
            this.tags = new HashMap();
            this.clase = "";
            this.nombre = "";
            this.ref = "";
            this.nodosVia = new ArrayList();
            this.nodosSegmento = new ArrayList();
            this.distanciaOsrmM = Double.MAX_VALUE;
            this.distanciaM = Double.MAX_VALUE;
            this.rumboSegmento = Double.NaN;
            this.score = Double.MAX_VALUE;
            this.limiteKmh = -1;
            this.segmentoOsrm = false;
        }
    }

    public static final class Lugar {
        public double lat;
        public double lon;
        public String nombre = "";
        public String detalle = "";

        public String etiqueta() {
            String str = this.detalle;
            if (str == null || str.isEmpty() || this.detalle.equals(this.nombre)) {
                return this.nombre;
            }
            return this.nombre + "\n" + this.detalle;
        }
    }

    private RutaEvApi() {
    }

    /* Reconstruido desde el bytecode original (jadx dejó el catch sin convertir).
       Misma lógica: GET con timeouts, UA y Accept; lee cuerpo UTF-8; 2xx -> devuelve;
       si no, Exception("HTTP code: cuerpo<=140"); finally desconecta y relanza. */
    private static String leerUrl(String str, int i) throws Exception {
        HttpURLConnection httpURLConnection2 = null;
        try {
            httpURLConnection2 = (HttpURLConnection) new URL(str).openConnection();
            httpURLConnection2.setConnectTimeout(i);
            httpURLConnection2.setReadTimeout(i);
            httpURLConnection2.setRequestMethod("GET");
            httpURLConnection2.setRequestProperty("User-Agent", Tema.USER_AGENT);
            httpURLConnection2.setRequestProperty("Accept", "application/json, application/xml;q=0.8");
            httpURLConnection2.setRequestProperty("Accept-Language", "es");
            int responseCode = httpURLConnection2.getResponseCode();
            InputStream errorStream = (responseCode < 200 || responseCode >= 300) ? httpURLConnection2.getErrorStream() : httpURLConnection2.getInputStream();
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            if (errorStream != null) {
                byte[] bArr = new byte[8192];
                while (true) {
                    int i2 = errorStream.read(bArr);
                    if (i2 < 0) {
                        break;
                    }
                    byteArrayOutputStream.write(bArr, 0, i2);
                }
                errorStream.close();
            }
            String str2 = new String(byteArrayOutputStream.toByteArray(), StandardCharsets.UTF_8);
            if (responseCode >= 200 && responseCode < 300) {
                httpURLConnection2.disconnect();
                return str2;
            }
            if (str2.length() > 140) {
                str2 = str2.substring(0, 140);
            }
            throw new Exception("HTTP " + responseCode + ": " + str2);
        } catch (Throwable th) {
            if (httpURLConnection2 != null) {
                try {
                    httpURLConnection2.disconnect();
                } catch (Throwable th2) {
                    th = th2;
                }
            }
            if (th instanceof Exception) {
                throw ((Exception) th);
            }
            if (th instanceof Error) {
                throw ((Error) th);
            }
            throw new Exception(th);
        }
    }

    private static JSONObject getJson(String str, int i) throws Exception {
        return new JSONObject(leerUrl(str, i));
    }

    private static String enc(String str) throws Exception {
        if (str == null) {
            str = "";
        }
        return URLEncoder.encode(str, "UTF-8");
    }

    private static String num(double d) {
        return String.format(Locale.US, "%.6f", Double.valueOf(d));
    }

    /* Reconstruido desde el bytecode: Photon primero; si vacío o falla, Nominatim;
       si ambos vacíos, relanza la excepción de Photon si la hubo; si no, lista vacía. */
    public static List<Lugar> buscarLugares(String str, double d, double d2) throws Exception {
        Exception e = null;
        try {
            List<Lugar> listBuscarLugaresPhoton = buscarLugaresPhoton(str, d, d2);
            if (!listBuscarLugaresPhoton.isEmpty()) {
                return listBuscarLugaresPhoton;
            }
        } catch (Exception ex) {
            e = ex;
        }
        try {
            List<Lugar> listBuscarLugaresNominatim = buscarLugaresNominatim(str);
            if (!listBuscarLugaresNominatim.isEmpty()) {
                return listBuscarLugaresNominatim;
            }
        } catch (Exception unused) {
        }
        if (e != null) {
            throw e;
        }
        return new ArrayList();
    }

    private static List<Lugar> buscarLugaresNominatim(String str) throws Exception {
        JSONArray jSONArray = new JSONArray(leerUrl("https://nominatim.openstreetmap.org/search?format=jsonv2&limit=7&addressdetails=0&q=" + enc(str), 20000));
        ArrayList arrayList = new ArrayList();
        for (int i = 0; i < jSONArray.length(); i++) {
            JSONObject jSONObjectOptJSONObject = jSONArray.optJSONObject(i);
            if (jSONObjectOptJSONObject != null) {
                try {
                    Lugar lugar = new Lugar();
                    lugar.lat = Double.parseDouble(jSONObjectOptJSONObject.optString("lat", "0"));
                    lugar.lon = Double.parseDouble(jSONObjectOptJSONObject.optString("lon", "0"));
                    String strTrim = jSONObjectOptJSONObject.optString("display_name", "").trim();
                    lugar.nombre = jSONObjectOptJSONObject.optString("name", "").trim();
                    if (lugar.nombre.isEmpty() && !strTrim.isEmpty()) {
                        int iIndexOf = strTrim.indexOf(44);
                        lugar.nombre = iIndexOf > 0 ? strTrim.substring(0, iIndexOf).trim() : strTrim;
                    }
                    if (lugar.nombre.isEmpty()) {
                        lugar.nombre = str;
                    }
                    lugar.detalle = strTrim;
                    arrayList.add(lugar);
                } catch (Exception unused) {
                }
            }
        }
        return arrayList;
    }

    private static List<Lugar> buscarLugaresPhoton(String str, double d, double d2) throws Exception {
        JSONArray jSONArrayOptJSONArray;
        StringBuilder sb = new StringBuilder("https://photon.komoot.io/api/?q=");
        sb.append(enc(str)).append("&limit=7");
        if (!Double.isNaN(d) && !Double.isNaN(d2)) {
            sb.append("&lat=").append(num(d)).append("&lon=").append(num(d2));
        }
        JSONObject json = getJson(sb.toString(), 20000);
        ArrayList arrayList = new ArrayList();
        JSONArray jSONArrayOptJSONArray2 = json.optJSONArray("features");
        if (jSONArrayOptJSONArray2 == null) {
            return arrayList;
        }
        for (int i = 0; i < jSONArrayOptJSONArray2.length(); i++) {
            JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray2.optJSONObject(i);
            if (jSONObjectOptJSONObject != null) {
                JSONObject jSONObjectOptJSONObject2 = jSONObjectOptJSONObject.optJSONObject("geometry");
                JSONObject jSONObjectOptJSONObject3 = jSONObjectOptJSONObject.optJSONObject("properties");
                if (jSONObjectOptJSONObject2 != null && jSONObjectOptJSONObject3 != null && (jSONArrayOptJSONArray = jSONObjectOptJSONObject2.optJSONArray("coordinates")) != null && jSONArrayOptJSONArray.length() >= 2) {
                    Lugar lugar = new Lugar();
                    lugar.lon = jSONArrayOptJSONArray.optDouble(0);
                    lugar.lat = jSONArrayOptJSONArray.optDouble(1);
                    lugar.nombre = primerTexto(jSONObjectOptJSONObject3, "name", "street", "city", "county", "state");
                    if (lugar.nombre.isEmpty()) {
                        lugar.nombre = str;
                    }
                    lugar.detalle = detallePhoton(jSONObjectOptJSONObject3, lugar.nombre);
                    arrayList.add(lugar);
                }
            }
        }
        return arrayList;
    }

    private static String primerTexto(JSONObject jSONObject, String... strArr) {
        for (String str : strArr) {
            String strTrim = jSONObject.optString(str, "").trim();
            if (!strTrim.isEmpty()) {
                return strTrim;
            }
        }
        return "";
    }

    private static String detallePhoton(JSONObject jSONObject, String str) {
        ArrayList arrayList = new ArrayList();
        String strTrim = jSONObject.optString("street", "").trim();
        String strTrim2 = jSONObject.optString("housenumber", "").trim();
        if (!strTrim.isEmpty()) {
            if (!strTrim2.isEmpty()) {
                strTrim = strTrim + " " + strTrim2;
            }
            arrayList.add(strTrim);
        }
        String[] strArr = {"postcode", "city", "county", "state", "country"};
        for (int i = 0; i < 5; i++) {
            String strTrim3 = jSONObject.optString(strArr[i], "").trim();
            if (!strTrim3.isEmpty() && !arrayList.contains(strTrim3) && !strTrim3.equalsIgnoreCase(str)) {
                arrayList.add(strTrim3);
            }
        }
        return unir(arrayList, ", ");
    }

    private static String unir(List<String> list, String str) {
        StringBuilder sb = new StringBuilder();
        for (String str2 : list) {
            if (str2 != null && !str2.trim().isEmpty()) {
                if (sb.length() > 0) {
                    sb.append(str);
                }
                sb.append(str2.trim());
            }
        }
        return sb.toString();
    }

    public static RutaBase calcularRuta(List<double[]> list) throws Exception {
        if (list == null || list.size() < 2) {
            throw new Exception("Faltan origen o destino");
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(';');
            }
            sb.append(num(list.get(i)[1])).append(',').append(num(list.get(i)[0]));
        }
        int i2 = 3;
        String[] strArr = {"https://router.project-osrm.org/route/v1/driving/" + ((Object) sb) + "?overview=full&geometries=geojson&steps=false&annotations=duration,distance,speed", "https://routing.openstreetmap.de/routed-car/route/v1/driving/" + ((Object) sb) + "?overview=full&geometries=geojson&steps=false&annotations=duration,distance,speed", "https://router.project-osrm.org/route/v1/driving/" + ((Object) sb) + "?overview=full&geometries=geojson&steps=false"};
        Exception e = null;
        for (int i3 = 0; i3 < i2; i3++) {
            try {
                return descargarRutaOsrm(strArr[i3]);
            } catch (Exception e2) {
                e = e2;
            }
        }
        throw new Exception("No pude obtener la ruta por carretera" + (e == null ? "" : ": " + e.getMessage()));
    }

    private static RutaBase descargarRutaOsrm(String str) throws Exception {
        JSONObject json = getJson(str, 20000);
        if (!"Ok".equals(json.optString("code"))) {
            throw new Exception("OSRM no encontró ruta (" + json.optString("code") + ")");
        }
        JSONArray jSONArrayOptJSONArray = json.optJSONArray("routes");
        if (jSONArrayOptJSONArray == null || jSONArrayOptJSONArray.length() == 0) {
            throw new Exception("OSRM devolvió una ruta vacía");
        }
        JSONObject jSONObject = jSONArrayOptJSONArray.getJSONObject(0);
        RutaBase rutaBase = new RutaBase();
        rutaBase.distanciaM = jSONObject.optDouble("distance");
        rutaBase.duracionS = jSONObject.optDouble("duration");
        JSONObject jSONObjectOptJSONObject = jSONObject.optJSONObject("geometry");
        JSONArray jSONArrayOptJSONArray2 = jSONObjectOptJSONObject == null ? null : jSONObjectOptJSONObject.optJSONArray("coordinates");
        if (jSONArrayOptJSONArray2 != null) {
            for (int i = 0; i < jSONArrayOptJSONArray2.length(); i++) {
                JSONArray jSONArrayOptJSONArray3 = jSONArrayOptJSONArray2.optJSONArray(i);
                if (jSONArrayOptJSONArray3 != null && jSONArrayOptJSONArray3.length() >= 2) {
                    rutaBase.coords.add(new double[]{jSONArrayOptJSONArray3.optDouble(1), jSONArrayOptJSONArray3.optDouble(0)});
                }
            }
        }
        JSONArray jSONArrayOptJSONArray4 = jSONObject.optJSONArray("legs");
        if (jSONArrayOptJSONArray4 != null) {
            for (int i2 = 0; i2 < jSONArrayOptJSONArray4.length(); i2++) {
                JSONObject jSONObjectOptJSONObject2 = jSONArrayOptJSONArray4.optJSONObject(i2);
                JSONObject jSONObjectOptJSONObject3 = jSONObjectOptJSONObject2 == null ? null : jSONObjectOptJSONObject2.optJSONObject("annotation");
                JSONArray jSONArrayOptJSONArray5 = jSONObjectOptJSONObject3 == null ? null : jSONObjectOptJSONObject3.optJSONArray("speed");
                if (jSONArrayOptJSONArray5 != null) {
                    for (int i3 = 0; i3 < jSONArrayOptJSONArray5.length(); i3++) {
                        rutaBase.velocidadesKmh.add(Double.valueOf(jSONArrayOptJSONArray5.optDouble(i3) * 3.6d));
                    }
                }
            }
        }
        if (rutaBase.coords.size() >= 2) {
            return rutaBase;
        }
        throw new Exception("La geometría de ruta está vacía");
    }

    public static List<double[]> elevaciones(List<RutaEvPlanner.MuestraDistancia> list) throws Exception {
        int i;
        ArrayList arrayList = new ArrayList();
        int i2 = 0;
        while (i2 < list.size()) {
            int i3 = i2 + 100;
            int iMin = Math.min(list.size(), i3);
            StringBuilder sb = new StringBuilder();
            StringBuilder sb2 = new StringBuilder();
            for (int i4 = i2; i4 < iMin; i4++) {
                if (i4 > i2) {
                    sb.append(',');
                    sb2.append(',');
                }
                sb.append(num(list.get(i4).lat));
                sb2.append(num(list.get(i4).lon));
            }
            JSONArray jSONArrayOptJSONArray = getJson("https://api.open-meteo.com/v1/elevation?latitude=" + ((Object) sb) + "&longitude=" + ((Object) sb2), 25000).optJSONArray("elevation");
            if (jSONArrayOptJSONArray == null) {
                throw new Exception("Open-Meteo no devolvió altitudes");
            }
            for (int i5 = 0; i5 < jSONArrayOptJSONArray.length() && (i = i2 + i5) < iMin; i5++) {
                arrayList.add(new double[]{list.get(i).km, jSONArrayOptJSONArray.optDouble(i5)});
            }
            i2 = i3;
        }
        return arrayList;
    }

    public static List<RutaEvPlanner.ClimaPunto> clima(List<RutaEvPlanner.MuestraDistancia> list, long j) throws Exception {
        JSONArray jSONArray;
        JSONObject jSONObjectOptJSONObject;
        JSONArray jSONArrayOptJSONArray;
        ArrayList arrayList = new ArrayList();
        if (list != null && !list.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            StringBuilder sb2 = new StringBuilder();
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) {
                    sb.append(',');
                    sb2.append(',');
                }
                sb.append(num(list.get(i).lat));
                sb2.append(num(list.get(i).lon));
            }
            String strTrim = leerUrl("https://api.open-meteo.com/v1/forecast?latitude=" + ((Object) sb) + "&longitude=" + ((Object) sb2) + "&hourly=temperature_2m,wind_speed_10m,wind_direction_10m,precipitation&forecast_days=3&timezone=auto&timeformat=unixtime", 30000).trim();
            if (strTrim.startsWith("[")) {
                jSONArray = new JSONArray(strTrim);
            } else {
                jSONArray = new JSONArray();
                jSONArray.put(new JSONObject(strTrim));
            }
            long j2 = j / 1000;
            for (int i2 = 0; i2 < Math.min(jSONArray.length(), list.size()); i2++) {
                JSONObject jSONObjectOptJSONObject2 = jSONArray.optJSONObject(i2);
                if (jSONObjectOptJSONObject2 != null && (jSONObjectOptJSONObject = jSONObjectOptJSONObject2.optJSONObject("hourly")) != null && (jSONArrayOptJSONArray = jSONObjectOptJSONObject.optJSONArray("time")) != null && jSONArrayOptJSONArray.length() != 0) {
                    long j3 = Long.MAX_VALUE;
                    int i3 = 0;
                    for (int i4 = 0; i4 < jSONArrayOptJSONArray.length(); i4++) {
                        long jAbs = Math.abs(jSONArrayOptJSONArray.optLong(i4) - j2);
                        if (jAbs < j3) {
                            i3 = i4;
                            j3 = jAbs;
                        }
                    }
                    RutaEvPlanner.ClimaPunto climaPunto = new RutaEvPlanner.ClimaPunto();
                    climaPunto.lat = list.get(i2).lat;
                    climaPunto.lon = list.get(i2).lon;
                    climaPunto.temperaturaC = valor(jSONObjectOptJSONObject, "temperature_2m", i3, 20.0d);
                    climaPunto.vientoKmh = valor(jSONObjectOptJSONObject, "wind_speed_10m", i3, 0.0d);
                    climaPunto.vientoDesdeGrados = valor(jSONObjectOptJSONObject, "wind_direction_10m", i3, 0.0d);
                    climaPunto.precipMm = valor(jSONObjectOptJSONObject, "precipitation", i3, 0.0d);
                    arrayList.add(climaPunto);
                }
            }
        }
        return arrayList;
    }

    private static double valor(JSONObject jSONObject, String str, int i, double d) {
        JSONArray jSONArrayOptJSONArray = jSONObject.optJSONArray(str);
        return (jSONArrayOptJSONArray == null || i < 0 || i >= jSONArrayOptJSONArray.length() || jSONArrayOptJSONArray.isNull(i)) ? d : jSONArrayOptJSONArray.optDouble(i, d);
    }

    /* JADX WARN: Code duplicated, block: B:90:0x0255  */
    public static List<RutaEvPlanner.Cargador> buscarCargadoresRuta(List<double[]> list, List<Double> list2, double d, Progreso progreso) throws Exception {
        ArrayList arrayList;
        double d2;
        double d3;
        JSONArray jSONArray = null;
        int i;
        double dMax = Math.max(20.0d, Math.min(32.0d, 5.0d * d));
        double dMax2 = Math.max(6.0d, Math.min(25.0d, Math.sqrt(Math.pow(dMax / 2.0d, 2.0d) + Math.pow(d + 2.0d, 2.0d)) + 1.0d));
        List<RutaEvPlanner.MuestraDistancia> listMuestrearCadaKm = RutaEvPlanner.muestrearCadaKm(list, list2, dMax);
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        if (progreso != null) {
            progreso.mensaje("Buscando cargadores junto a la ruta en " + listMuestrearCadaKm.size() + " tramos…");
        }
        long jNanoTime = System.nanoTime() + TimeUnit.SECONDS.toNanos(50L);
        int i2 = 0;
        int size = 0;
        long j = 0;
        while (i2 < listMuestrearCadaKm.size()) {
            if (i2 > 0 && System.nanoTime() > jNanoTime) {
                size += listMuestrearCadaKm.size() - i2;
                if (progreso == null) {
                    break;
                }
                progreso.mensaje("La búsqueda de cargadores está tardando: sigo con los tramos ya revisados…");
                break;
            }
            RutaEvPlanner.MuestraDistancia muestraDistancia = listMuestrearCadaKm.get(i2);
            try {
                long j2 = jNanoTime;
                try {
                    JSONArray jSONArrayOptJSONArray = getJson("https://photon.komoot.io/reverse?lat=" + num(muestraDistancia.lat) + "&lon=" + num(muestraDistancia.lon) + "&radius=" + String.format(Locale.US, "%.1f", Double.valueOf(dMax2)) + "&limit=50&osm_tag=amenity%3Acharging_station", 12000).optJSONArray("features");
                    if (jSONArrayOptJSONArray != null) {
                        int i3 = 0;
                        while (i3 < jSONArrayOptJSONArray.length()) {
                            try {
                                JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(i3);
                                if (jSONObjectOptJSONObject == null) {
                                    d3 = dMax2;
                                    jSONArray = jSONArrayOptJSONArray;
                                    i = 1;
                                } else {
                                    JSONObject jSONObjectOptJSONObject2 = jSONObjectOptJSONObject.optJSONObject("geometry");
                                    try {
                                        JSONObject jSONObjectOptJSONObject3 = jSONObjectOptJSONObject.optJSONObject("properties");
                                        JSONArray jSONArrayOptJSONArray2 = jSONObjectOptJSONObject2 != null ? jSONObjectOptJSONObject2.optJSONArray("coordinates") : null;
                                        if (jSONObjectOptJSONObject3 == null || jSONArrayOptJSONArray2 == null || jSONArrayOptJSONArray2.length() < 2) {
                                            d3 = dMax2;
                                            jSONArray = jSONArrayOptJSONArray;
                                        } else {
                                            try {
                                                d3 = dMax2;
                                                try {
                                                    jSONArray = jSONArrayOptJSONArray;
                                                    try {
                                                        String str = jSONObjectOptJSONObject3.optString("osm_type", "N") + jSONObjectOptJSONObject3.optLong("osm_id", 0L);
                                                        if (!linkedHashMap.containsKey(str)) {
                                                            RutaEvPlanner.Cargador cargador = new RutaEvPlanner.Cargador();
                                                            cargador.id = str;
                                                            cargador.lat = jSONArrayOptJSONArray2.optDouble(1);
                                                            try {
                                                                cargador.lon = jSONArrayOptJSONArray2.optDouble(0);
                                                                cargador.nombre = jSONObjectOptJSONObject3.optString("name", "Cargador");
                                                                cargador.direccion = detallePhoton(jSONObjectOptJSONObject3, cargador.nombre);
                                                                cargador.fuente = "OpenStreetMap/Photon";
                                                                linkedHashMap.put(str, cargador);
                                                            } catch (Exception unused) {
                                                            }
                                                        }
                                                    } catch (Exception unused2) {
                                                    }
                                                } catch (Exception unused3) {
                                                    jSONArray = jSONArrayOptJSONArray;
                                                }
                                            } catch (Exception unused4) {
                                                d3 = dMax2;
                                            }
                                            i3++;
                                        }
                                    } catch (Exception unused5) {
                                        d3 = dMax2;
                                        jSONArray = jSONArrayOptJSONArray;
                                        j2 = j;
                                    }
                                    i = 1;
                                    i3++;
                                }
                                j = j2;
                            } catch (Exception unused6) {
                                d3 = dMax2;
                                jSONArray = jSONArrayOptJSONArray;
                                i = 1;
                            }
                            i3 += i;
                            jSONArrayOptJSONArray = jSONArray;
                            j2 = j;
                            dMax2 = d3;
                        }
                    }
                    d2 = dMax2;
                    jNanoTime = j2;
                } catch (Exception unused7) {
                    d2 = dMax2;
                    jNanoTime = j2;
                    size++;
                    try {
                        if (linkedHashMap.isEmpty() && size >= 3) {
                            size = listMuestrearCadaKm.size();
                            if (progreso != null) {
                                progreso.mensaje("Photon no está respondiendo; cambio al respaldo…");
                                break;
                            }
                            break;
                        }
                    } catch (Exception unused8) {
                    }
                }
            } catch (Exception unused9) {
                d2 = dMax2;
            }
            if (progreso != null) {
                progreso.mensaje("Buscando cargadores junto a la ruta… " + (i2 + 1) + "/" + listMuestrearCadaKm.size() + " tramos · " + linkedHashMap.size() + " encontrados");
            }
            try {
                Thread.sleep(80L);
            } catch (InterruptedException unused10) {
            }
            i2++;
            dMax2 = d2;
        }
        if (linkedHashMap.isEmpty() && !listMuestrearCadaKm.isEmpty() && size >= listMuestrearCadaKm.size()) {
            if (progreso != null) {
                progreso.mensaje("Photon no devolvió cargadores; probando Overpass/OpenStreetMap…");
            }
            List<RutaEvPlanner.Cargador> listBuscarCargadoresOverpass = buscarCargadoresOverpass(list, d);
            if (listBuscarCargadoresOverpass.isEmpty()) {
                throw new Exception("Photon/OpenStreetMap no respondió en ningún tramo de la ruta");
            }
            return listBuscarCargadoresOverpass;
        }
        arrayList = new ArrayList(linkedHashMap.values());
        if (progreso != null) {
            progreso.mensaje("Completando potencia y conectores de " + arrayList.size() + " cargadores…");
        }
        completarTagsOsm(arrayList);
        return arrayList;
    }

    private static List<RutaEvPlanner.Cargador> buscarCargadoresOverpass(List<double[]> list, double d) throws Exception {
        String str;
        if (list == null || list.isEmpty()) {
            return new ArrayList();
        }
        double dMin = 90.0d;
        double dMax = -90.0d;
        double dMin2 = 180.0d;
        double dMax2 = -180.0d;
        for (double[] dArr : list) {
            dMin = Math.min(dMin, dArr[0]);
            dMax = Math.max(dMax, dArr[0]);
            dMin2 = Math.min(dMin2, dArr[1]);
            dMax2 = Math.max(dMax2, dArr[1]);
        }
        double dMax3 = Math.max(3.0d, d + 2.0d);
        double d2 = dMax3 / 111.0d;
        double dMax4 = dMax3 / (Math.max(0.2d, Math.cos(Math.toRadians((dMin + dMax) / 2.0d))) * 111.0d);
        JSONArray jSONArrayOptJSONArray = getJson("https://overpass-api.de/api/interpreter?data=" + enc("[out:json][timeout:35];nwr[\"amenity\"=\"charging_station\"](" + num(Math.max(-89.0d, dMin - d2)) + "," + num(Math.max(-179.0d, dMin2 - dMax4)) + "," + num(Math.min(89.0d, dMax + d2)) + "," + num(Math.min(179.0d, dMax2 + dMax4)) + ");out center tags;"), 45000).optJSONArray("elements");
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        if (jSONArrayOptJSONArray == null) {
            return new ArrayList();
        }
        for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
            JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(i);
            if (jSONObjectOptJSONObject != null) {
                String strOptString = jSONObjectOptJSONObject.optString("type", "");
                if ("node".equals(strOptString)) {
                    str = "N";
                } else {
                    str = "way".equals(strOptString) ? "W" : "R";
                }
                double dOptDouble = jSONObjectOptJSONObject.optDouble("lat", Double.NaN);
                double dOptDouble2 = jSONObjectOptJSONObject.optDouble("lon", Double.NaN);
                JSONObject jSONObjectOptJSONObject2 = jSONObjectOptJSONObject.optJSONObject("center");
                if ((Double.isNaN(dOptDouble) || Double.isNaN(dOptDouble2)) && jSONObjectOptJSONObject2 != null) {
                    dOptDouble = jSONObjectOptJSONObject2.optDouble("lat", Double.NaN);
                    dOptDouble2 = jSONObjectOptJSONObject2.optDouble("lon", Double.NaN);
                }
                if (!Double.isNaN(dOptDouble) && !Double.isNaN(dOptDouble2)) {
                    RutaEvPlanner.Cargador cargador = new RutaEvPlanner.Cargador();
                    cargador.id = str + jSONObjectOptJSONObject.optLong("id", 0L);
                    if (!linkedHashMap.containsKey(cargador.id)) {
                        cargador.lat = dOptDouble;
                        cargador.lon = dOptDouble2;
                        cargador.fuente = "OpenStreetMap/Overpass";
                        HashMap map = new HashMap();
                        JSONObject jSONObjectOptJSONObject3 = jSONObjectOptJSONObject.optJSONObject("tags");
                        if (jSONObjectOptJSONObject3 != null) {
                            Iterator<String> itKeys = jSONObjectOptJSONObject3.keys();
                            while (itKeys.hasNext()) {
                                String next = itKeys.next();
                                map.put(next, jSONObjectOptJSONObject3.optString(next, ""));
                            }
                        }
                        aplicarTags(cargador, map);
                        linkedHashMap.put(cargador.id, cargador);
                    }
                }
            }
        }
        return new ArrayList(linkedHashMap.values());
    }

    private static void completarTagsOsm(List<RutaEvPlanner.Cargador> list) throws Exception {
        HashMap map = new HashMap();
        HashMap map2 = new HashMap();
        for (RutaEvPlanner.Cargador cargador : list) {
            map.put(cargador.id, cargador);
            if (cargador.id != null && cargador.id.length() >= 2) {
                String strSubstring = cargador.id.substring(0, 1);
                String strSubstring2 = cargador.id.substring(1);
                List arrayList = (List) map2.get(strSubstring);
                if (arrayList == null) {
                    arrayList = new ArrayList();
                    map2.put(strSubstring, arrayList);
                }
                arrayList.add(strSubstring2);
            }
        }
        for (Object objEntry : map2.entrySet()) {
            Map.Entry entry = (Map.Entry) objEntry;
            String str = (String) entry.getKey();
            String str2 = "N".equals(str) ? "nodes" : "W".equals(str) ? "ways" : "relations";
            List list2 = (List) entry.getValue();
            int i = 0;
            while (i < list2.size()) {
                int i2 = i + 80;
                int iMin = Math.min(list2.size(), i2);
                StringBuilder sb = new StringBuilder();
                for (int i3 = i; i3 < iMin; i3++) {
                    if (i3 > i) {
                        sb.append(',');
                    }
                    sb.append((String) list2.get(i3));
                }
                try {
                    parsearOsmJson(leerUrl("https://www.openstreetmap.org/api/0.6/" + str2 + ".json?" + str2 + "=" + ((Object) sb), 20000), str, map);
                } catch (Exception unused) {
                }
                i = i2;
            }
        }
    }

    private static void parsearOsmJson(String str, String str2, Map<String, RutaEvPlanner.Cargador> map) throws Exception {
        String str3;
        RutaEvPlanner.Cargador cargador;
        JSONArray jSONArrayOptJSONArray = new JSONObject(str).optJSONArray("elements");
        if (jSONArrayOptJSONArray == null) {
            return;
        }
        if ("N".equals(str2)) {
            str3 = "node";
        } else {
            str3 = "W".equals(str2) ? "way" : "relation";
        }
        for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
            JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(i);
            if (jSONObjectOptJSONObject != null && str3.equals(jSONObjectOptJSONObject.optString("type", "")) && (cargador = map.get(str2 + jSONObjectOptJSONObject.optLong("id", 0L))) != null) {
                if ("node".equals(str3)) {
                    if (jSONObjectOptJSONObject.has("lat")) {
                        cargador.lat = jSONObjectOptJSONObject.optDouble("lat", cargador.lat);
                    }
                    if (jSONObjectOptJSONObject.has("lon")) {
                        cargador.lon = jSONObjectOptJSONObject.optDouble("lon", cargador.lon);
                    }
                }
                HashMap map2 = new HashMap();
                JSONObject jSONObjectOptJSONObject2 = jSONObjectOptJSONObject.optJSONObject("tags");
                if (jSONObjectOptJSONObject2 != null) {
                    Iterator<String> itKeys = jSONObjectOptJSONObject2.keys();
                    while (itKeys.hasNext()) {
                        String next = itKeys.next();
                        map2.put(next, jSONObjectOptJSONObject2.optString(next, ""));
                    }
                }
                aplicarTags(cargador, map2);
            }
        }
    }

    private static void aplicarTags(RutaEvPlanner.Cargador cargador, Map<String, String> map) {
        String strTexto = texto(map, "name");
        if (!strTexto.isEmpty()) {
            cargador.nombre = strTexto;
        }
        String strTexto2 = texto(map, "operator");
        if (strTexto2.isEmpty()) {
            strTexto2 = texto(map, "brand");
        }
        if (strTexto2.isEmpty()) {
            strTexto2 = texto(map, "network");
        }
        if (!strTexto2.isEmpty()) {
            cargador.operador = strTexto2;
        }
        if ((cargador.nombre == null || cargador.nombre.isEmpty() || "Cargador".equals(cargador.nombre)) && !strTexto2.isEmpty()) {
            cargador.nombre = strTexto2;
        }
        ArrayList arrayList = new ArrayList();
        String strTexto3 = texto(map, "addr:street");
        String strTexto4 = texto(map, "addr:housenumber");
        if (!strTexto3.isEmpty()) {
            if (!strTexto4.isEmpty()) {
                strTexto3 = strTexto3 + " " + strTexto4;
            }
            arrayList.add(strTexto3);
        }
        String[] strArr = {"addr:postcode", "addr:city", "addr:state"};
        for (int i = 0; i < 3; i++) {
            String strTexto5 = texto(map, strArr[i]);
            if (!strTexto5.isEmpty() && !arrayList.contains(strTexto5)) {
                arrayList.add(strTexto5);
            }
        }
        if (!arrayList.isEmpty()) {
            cargador.direccion = unir(arrayList, ", ");
        }
        cargador.acceso = texto(map, "access");
        cargador.horario = texto(map, "opening_hours");
        String lowerCase = texto(map, "motorcar").toLowerCase(Locale.ROOT);
        String lowerCase2 = texto(map, "scooter").toLowerCase(Locale.ROOT);
        if ("no".equals(lowerCase) || ("only".equals(lowerCase2) && lowerCase.isEmpty())) {
            cargador.aptoCoche = false;
        }
        int iEntero = entero(texto(map, "capacity"), 0);
        if (iEntero <= 0) {
            iEntero = entero(texto(map, "capacity:motorcar"), 0);
        }
        double kw = parseKw(texto(map, "charging_station:output"));
        ArrayList arrayList2 = new ArrayList();
        boolean z = false;
        boolean z2 = false;
        int iEntero2 = 0;
        for (Map.Entry<String, String> entry : map.entrySet()) {
            String key = entry.getKey();
            if (key.startsWith("socket:")) {
                String[] strArrSplit = key.split(":");
                String str = strArrSplit.length > 1 ? strArrSplit[1] : "";
                if (!str.isEmpty() && !arrayList2.contains(str)) {
                    arrayList2.add(str);
                }
                String lowerCase3 = str.toLowerCase(Locale.ROOT);
                if (lowerCase3.equals("type2_combo") || lowerCase3.equals("ccs") || lowerCase3.equals("type2_ccs") || lowerCase3.contains("combo2") || lowerCase3.contains("supercharger_ccs")) {
                    z2 = true;
                }
                if (key.endsWith(":output")) {
                    kw = Math.max(kw, parseKw(entry.getValue()));
                } else {
                    iEntero2 += entero(entry.getValue(), 0);
                }
                z = true;
            }
        }
        cargador.conectoresConocidos = z;
        cargador.tieneCcs = z2;
        cargador.conectores = unir(arrayList2, ", ");
        if (iEntero <= 0) {
            iEntero = iEntero2;
        }
        cargador.numPuntos = iEntero;
        if (kw > 0.0d) {
            cargador.potenciaKw = kw;
        }
    }

    private static String texto(Map<String, String> map, String str) {
        String str2 = map.get(str);
        return str2 == null ? "" : str2.trim();
    }

    private static int entero(String str, int i) {
        if (str == null) {
            return i;
        }
        try {
            for (String str2 : str.replaceAll("[^0-9]", " ").trim().split("\\s+")) {
                if (!str2.isEmpty()) {
                    return Integer.parseInt(str2);
                }
            }
        } catch (Exception unused) {
        }
        return i;
    }

    private static double parseKw(String str) {
        double d = 0.0d;
        if (str != null && !str.trim().isEmpty()) {
            for (String str2 : str.toLowerCase(Locale.ROOT).split(";")) {
                for (String str3 : str2.replace(',', '.').replaceAll("[^0-9.]", " ").trim().split("\\s+")) {
                    if (!str3.isEmpty()) {
                        try {
                            double d2 = Double.parseDouble(str3);
                            if (d2 > 1000.0d) {
                                d2 /= 1000.0d;
                            }
                            if (d2 > d && d2 < 1000.0d) {
                                d = d2;
                            }
                        } catch (NumberFormatException unused) {
                        }
                    }
                }
            }
        }
        return d;
    }

    public static AvisoCarretera consultarAvisos(double d, double d2, double d3) {
        return consultarAvisos(d, d2, d3, Double.NaN, Float.NaN);
    }

    public static AvisoCarretera consultarAvisos(double d, double d2, double d3, double d4, float f) {
        int i;
        int i2;
        String strPrimerTexto;
        AvisoCarretera avisoCarretera = new AvisoCarretera();
        if (Double.isFinite(d) && Double.isFinite(d2) && d >= -90.0d && d <= 90.0d && d2 >= -180.0d && d2 <= 180.0d) {
            try {
                List<ViaCandidata> listCandidatasOsrm = candidatasOsrm(d, d2);
                if (listCandidatasOsrm.isEmpty()) {
                    listCandidatasOsrm = candidatasPhoton(d, d2);
                }
                seleccionarVia(listCandidatasOsrm, d, d2, d3, d4, f, avisoCarretera);
            } catch (Exception unused) {
            }
            try {
                JSONArray jSONArrayOptJSONArray = getJson("https://photon.komoot.io/reverse?lat=" + num(d) + "&lon=" + num(d2) + "&radius=5&limit=40&osm_tag=highway%3Aspeed_camera", 12000).optJSONArray("features");
                if (jSONArrayOptJSONArray != null) {
                    boolean zIsFinite = Double.isFinite(d3);
                    float f2 = zIsFinite ? 1200.0f : 500.0f;
                    int i3 = 0;
                    float f3 = Float.MAX_VALUE;
                    int i4 = 0;
                    while (i4 < jSONArrayOptJSONArray.length()) {
                        JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(i4);
                        if (jSONObjectOptJSONObject != null) {
                            JSONObject jSONObjectOptJSONObject2 = jSONObjectOptJSONObject.optJSONObject("geometry");
                            JSONObject jSONObjectOptJSONObject3 = jSONObjectOptJSONObject.optJSONObject("properties");
                            JSONArray jSONArrayOptJSONArray2 = jSONObjectOptJSONObject2 == null ? null : jSONObjectOptJSONObject2.optJSONArray("coordinates");
                            if (jSONArrayOptJSONArray2 == null || jSONArrayOptJSONArray2.length() < 2) {
                                i = i3;
                            } else {
                                double dOptDouble = jSONArrayOptJSONArray2.optDouble(i3);
                                double dOptDouble2 = jSONArrayOptJSONArray2.optDouble(1);
                                float fDistanciaMetros = (float) distanciaMetros(d, d2, dOptDouble2, dOptDouble);
                                if (fDistanciaMetros >= 20.0f && fDistanciaMetros <= f2 && fDistanciaMetros < f3) {
                                    if (!zIsFinite || diferenciaAngular(d3, rumboGrados(d, d2, dOptDouble2, dOptDouble)) <= 42.0d) {
                                        avisoCarretera.radarLat = dOptDouble2;
                                        avisoCarretera.radarLon = dOptDouble;
                                        avisoCarretera.radarDistanciaM = fDistanciaMetros;
                                        if (jSONObjectOptJSONObject3 == null) {
                                            strPrimerTexto = "";
                                            i = 0;
                                        } else {
                                            i = 0;
                                            strPrimerTexto = primerTexto(jSONObjectOptJSONObject3, "name", "street");
                                        }
                                        avisoCarretera.radarNombre = strPrimerTexto;
                                        f3 = fDistanciaMetros;
                                    }
                                }
                                i = 0;
                            }
                            i4++;
                            i2 = 1;
                        } else {
                            i = i3;
                            i2 = 1;
                        }
                        i4 += i2;
                        i3 = i;
                    }
                }
            } catch (Exception unused2) {
            }
        }
        return avisoCarretera;
    }

    /* JADX WARN: Code duplicated, block: B:27:0x008e A[PHI: r1 r7 r8
      0x008e: PHI (r1v5 int) = (r1v2 int), (r1v2 int), (r1v2 int), (r1v2 int), (r1v9 int) binds: [B:18:0x006f, B:20:0x0077, B:26:0x008c, B:30:0x00c3, B:69:0x0178] A[DONT_GENERATE, DONT_INLINE]
      0x008e: PHI (r7v3 org.json.JSONArray) = 
      (r7v2 org.json.JSONArray)
      (r7v2 org.json.JSONArray)
      (r7v2 org.json.JSONArray)
      (r7v2 org.json.JSONArray)
      (r7v5 org.json.JSONArray)
     binds: [B:18:0x006f, B:20:0x0077, B:26:0x008c, B:30:0x00c3, B:69:0x0178] A[DONT_GENERATE, DONT_INLINE]
      0x008e: PHI (r8v2 org.json.JSONArray) = 
      (r8v1 org.json.JSONArray)
      (r8v1 org.json.JSONArray)
      (r8v1 org.json.JSONArray)
      (r8v1 org.json.JSONArray)
      (r8v5 org.json.JSONArray)
     binds: [B:18:0x006f, B:20:0x0077, B:26:0x008c, B:30:0x00c3, B:69:0x0178] A[DONT_GENERATE, DONT_INLINE]] */
    /* JADX WARN: Code duplicated, block: B:61:0x0159  */
    /* JADX WARN: Unreachable blocks removed: 1, instructions: 1 */
    private static List<ViaCandidata> candidatasOsrm(double d, double d2) {
        int i;
        JSONArray jSONArrayOptJSONArray;
        JSONArray jSONArrayOptJSONArray2;
        long j;
        int i2;
        int i3 = 0;
        int i4 = 1;
        String[] strArr = {"https://router.project-osrm.org/nearest/v1/driving/", "https://routing.openstreetmap.de/routed-car/nearest/v1/driving/"};
        int i5 = 0;
        while (true) {
            i = 8000;
            if (i5 >= 2) {
                jSONArrayOptJSONArray = null;
                break;
            }
            try {
                jSONArrayOptJSONArray = getJson(strArr[i5] + num(d2) + "," + num(d) + "?number=5", 8000).optJSONArray("waypoints");
                if (jSONArrayOptJSONArray != null && jSONArrayOptJSONArray.length() > 0) {
                    break;
                }
                i5++;
                i4 = i4;
                i3 = 0;
            } catch (Exception unused) {
            }
        }
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        if (jSONArrayOptJSONArray == null) {
            return new ArrayList(linkedHashMap.values());
        }
        int i6 = i3;
        JSONArray jSONArray = null;
        JSONArray jSONArray2 = null;
        while (i6 < jSONArrayOptJSONArray.length()) {
            JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(i6);
            if (jSONObjectOptJSONObject == null || (jSONArrayOptJSONArray2 = jSONObjectOptJSONObject.optJSONArray("nodes")) == null) {
                jSONArray = jSONArrayOptJSONArray;
            } else {
                ArrayList arrayList = new ArrayList();
                int i7 = i3;
                while (true) {
                    j = 0;
                    if (i7 >= jSONArrayOptJSONArray2.length()) {
                        break;
                    }
                    long jOptLong = jSONArrayOptJSONArray2.optLong(i7, 0L);
                    if (jOptLong > 0 && !arrayList.contains(Long.valueOf(jOptLong))) {
                        arrayList.add(Long.valueOf(jOptLong));
                    }
                    i7++;
                    i3 = 0;
                    i4 = 1;
                    i = 8000;
                }
                if (arrayList.isEmpty()) {
                    jSONArray = jSONArrayOptJSONArray;
                } else {
                    double dOptDouble = jSONObjectOptJSONObject.optDouble("distance", 999.0d);
                    try {
                        JSONArray jSONArrayOptJSONArray3 = getJson("https://www.openstreetmap.org/api/0.6/node/" + arrayList.get(i3) + "/ways.json", i).optJSONArray("elements");
                        if (jSONArrayOptJSONArray3 != null) {
                            int i8 = i3;
                            while (i8 < jSONArrayOptJSONArray3.length()) {
                                JSONObject jSONObjectOptJSONObject2 = jSONArrayOptJSONArray3.optJSONObject(i8);
                                if (jSONObjectOptJSONObject2 != null) {
                                    try {
                                        if ("way".equals(jSONObjectOptJSONObject2.optString("type", ""))) {
                                            Map<String, String> mapTagsDeElementoOsm = tagsDeElementoOsm(jSONObjectOptJSONObject2);
                                            String strTexto = texto(mapTagsDeElementoOsm, "highway");
                                            if (esViaConducible(strTexto)) {
                                                List<Long> listNodosDeElementoOsm = nodosDeElementoOsm(jSONObjectOptJSONObject2);
                                                if (listNodosDeElementoOsm.containsAll(arrayList)) {
                                                    JSONArray jSONArray3 = jSONArrayOptJSONArray;
                                                    try {
                                                        long jOptLong2 = jSONObjectOptJSONObject2.optLong("id", j);
                                                        if (jOptLong2 > j) {
                                                            ViaCandidata viaCandidata = (ViaCandidata) linkedHashMap.get(Long.valueOf(jOptLong2));
                                                            if (viaCandidata == null) {
                                                                try {
                                                                    try {
                                                                        ViaCandidata viaCandidata2 = new ViaCandidata();
                                                                        try {
                                                                            viaCandidata2.id = jOptLong2;
                                                                            viaCandidata2.tags = mapTagsDeElementoOsm;
                                                                            viaCandidata2.clase = strTexto;
                                                                            viaCandidata2.nodosVia = listNodosDeElementoOsm;
                                                                            viaCandidata2.nombre = texto(mapTagsDeElementoOsm, "name");
                                                                            viaCandidata2.ref = texto(mapTagsDeElementoOsm, "ref");
                                                                            linkedHashMap.put(Long.valueOf(jOptLong2), viaCandidata2);
                                                                        } catch (Exception unused2) {
                                                                        }
                                                                        viaCandidata = viaCandidata2;
                                                                    } catch (Exception unused3) {
                                                                    }
                                                                } catch (Exception unused4) {
                                                                }
                                                            }
                                                            try {
                                                                if (dOptDouble < viaCandidata.distanciaOsrmM) {
                                                                    viaCandidata.distanciaOsrmM = dOptDouble;
                                                                    viaCandidata.distanciaM = dOptDouble;
                                                                    viaCandidata.nodosSegmento = new ArrayList(arrayList);
                                                                    viaCandidata.segmentoOsrm = true;
                                                                }
                                                            } catch (Exception unused5) {
                                                            }
                                                        }
                                                    } catch (Exception unused6) {
                                                    }
                                                    jSONArrayOptJSONArray = jSONArray3;
                                                } else {
                                                    jSONArrayOptJSONArray = jSONArray2;
                                                }
                                            } else {
                                                jSONArrayOptJSONArray = jSONArray2;
                                            }
                                            i8++;
                                        }
                                        jSONArray2 = jSONArrayOptJSONArray;
                                    } catch (Exception unused7) {
                                        i6++;
                                    }
                                    i2 = 1;
                                } else {
                                    i2 = i4;
                                    jSONArray2 = jSONArrayOptJSONArray;
                                }
                                i8 += i2;
                                i4 = i2;
                                jSONArrayOptJSONArray = jSONArray2;
                                j = 0;
                            }
                        }
                        jSONArray = jSONArrayOptJSONArray;
                    } catch (Exception unused8) {
                    }
                }
            }
            i6++;
            jSONArrayOptJSONArray = jSONArray;
            i4 = 1;
            i3 = 0;
            i = 8000;
        }
        completarGeometriaOsrm(new ArrayList(linkedHashMap.values()), d, d2);
        return new ArrayList(linkedHashMap.values());
    }

    private static void completarGeometriaOsrm(List<ViaCandidata> list, double d, double d2) {
        HashMap map = new HashMap();
        HashSet hashSet = new HashSet();
        for (ViaCandidata viaCandidata : list) {
            List<Long> listTramoParaGeometria = tramoParaGeometria(viaCandidata);
            map.put(Long.valueOf(viaCandidata.id), listTramoParaGeometria);
            hashSet.addAll(listTramoParaGeometria);
            if (hashSet.size() > 500) {
                break;
            }
        }
        if (hashSet.isEmpty()) {
            return;
        }
        Map<Long, double[]> mapCoordenadasNodosOsm = coordenadasNodosOsm(hashSet);
        for (ViaCandidata viaCandidata2 : list) {
            ArrayList arrayList = new ArrayList();
            Iterator it = ((List) map.getOrDefault(Long.valueOf(viaCandidata2.id), Collections.emptyList())).iterator();
            while (it.hasNext()) {
                double[] dArr = mapCoordenadasNodosOsm.get((Long) it.next());
                if (dArr != null) {
                    arrayList.add(dArr);
                }
            }
            if (arrayList.size() >= 2) {
                actualizarDistanciaYRumbo(viaCandidata2, arrayList, d, d2);
            }
        }
    }

    private static List<Long> tramoParaGeometria(ViaCandidata viaCandidata) {
        ArrayList arrayList = new ArrayList();
        if (!viaCandidata.nodosVia.isEmpty() && !viaCandidata.nodosSegmento.isEmpty()) {
            if (viaCandidata.nodosSegmento.size() >= 2) {
                int iIndexOf = viaCandidata.nodosVia.indexOf(viaCandidata.nodosSegmento.get(0));
                int iLastIndexOf = viaCandidata.nodosVia.lastIndexOf(viaCandidata.nodosSegmento.get(viaCandidata.nodosSegmento.size() - 1));
                if (iIndexOf >= 0 && iLastIndexOf >= 0) {
                    int iMax = Math.max(iIndexOf, iLastIndexOf);
                    for (int iMin = Math.min(iIndexOf, iLastIndexOf); iMin <= iMax; iMin++) {
                        arrayList.add(viaCandidata.nodosVia.get(iMin));
                    }
                    if (arrayList.size() >= 2) {
                        return arrayList;
                    }
                }
                return new ArrayList(viaCandidata.nodosSegmento);
            }
            int iIndexOf2 = viaCandidata.nodosVia.indexOf(viaCandidata.nodosSegmento.get(0));
            if (iIndexOf2 < 0) {
                return new ArrayList(viaCandidata.nodosSegmento);
            }
            if (iIndexOf2 > 0) {
                arrayList.add(viaCandidata.nodosVia.get(iIndexOf2 - 1));
            }
            arrayList.add(viaCandidata.nodosVia.get(iIndexOf2));
            int i = iIndexOf2 + 1;
            if (i < viaCandidata.nodosVia.size()) {
                arrayList.add(viaCandidata.nodosVia.get(i));
            }
        }
        return arrayList;
    }

    /* JADX WARN: Multi-variable type inference failed */
    private static List<ViaCandidata> candidatasPhoton(double d, double d2) throws Exception {
        Object[] objArr;
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        JSONArray jSONArrayOptJSONArray = getJson("https://photon.komoot.io/reverse?lat=" + num(d) + "&lon=" + num(d2) + "&radius=0.15&limit=25&osm_tag=highway", 9000).optJSONArray("features");
        if (jSONArrayOptJSONArray == null) {
            return new ArrayList();
        }
        ArrayList arrayList = new ArrayList();
        int i = 0;
        while (true) {
            objArr = null;
            if (i >= jSONArrayOptJSONArray.length() || arrayList.size() >= 6) {
                break;
            }
            JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(i);
            JSONObject jSONObjectOptJSONObject2 = jSONObjectOptJSONObject != null ? jSONObjectOptJSONObject.optJSONObject("properties") : null;
            if (jSONObjectOptJSONObject2 != null && "W".equals(jSONObjectOptJSONObject2.optString("osm_type", ""))) {
                long jOptLong = jSONObjectOptJSONObject2.optLong("osm_id", 0L);
                if (jOptLong > 0 && !arrayList.contains(Long.valueOf(jOptLong))) {
                    arrayList.add(Long.valueOf(jOptLong));
                }
            }
            i++;
        }
        HashSet hashSet = new HashSet();
        Iterator it = arrayList.iterator();
        while (it.hasNext()) {
            long jLongValue = ((Long) it.next()).longValue();
            try {
                JSONArray jSONArrayOptJSONArray2 = getJson("https://www.openstreetmap.org/api/0.6/way/" + jLongValue + ".json", 9000).optJSONArray("elements");
                if (jSONArrayOptJSONArray2 != null) {
                    for (int i2 = 0; i2 < jSONArrayOptJSONArray2.length(); i2++) {
                        JSONObject jSONObjectOptJSONObject3 = jSONArrayOptJSONArray2.optJSONObject(i2);
                        if (jSONObjectOptJSONObject3 != null && "way".equals(jSONObjectOptJSONObject3.optString("type", ""))) {
                            Map<String, String> mapTagsDeElementoOsm = tagsDeElementoOsm(jSONObjectOptJSONObject3);
                            String strTexto = texto(mapTagsDeElementoOsm, "highway");
                            if (esViaConducible(strTexto)) {
                                ViaCandidata viaCandidata = new ViaCandidata();
                                viaCandidata.id = jLongValue;
                                viaCandidata.tags = mapTagsDeElementoOsm;
                                viaCandidata.clase = strTexto;
                                viaCandidata.nombre = texto(mapTagsDeElementoOsm, "name");
                                viaCandidata.ref = texto(mapTagsDeElementoOsm, "ref");
                                viaCandidata.nodosVia = nodosDeElementoOsm(jSONObjectOptJSONObject3);
                                linkedHashMap.put(Long.valueOf(jLongValue), viaCandidata);
                                for (Long l : viaCandidata.nodosVia) {
                                    if (hashSet.size() < 500) {
                                        hashSet.add(l);
                                    }
                                }
                                break;
                            }
                        }
                    }
                }
            } catch (Exception unused) {
            }
        }
        Map<Long, double[]> mapCoordenadasNodosOsm = coordenadasNodosOsm(hashSet);
        for (Object objVia : linkedHashMap.values()) {
            ViaCandidata viaCandidata2 = (ViaCandidata) objVia;
            ArrayList arrayList2 = new ArrayList();
            Iterator<Long> it2 = viaCandidata2.nodosVia.iterator();
            while (it2.hasNext()) {
                double[] dArr = mapCoordenadasNodosOsm.get(it2.next());
                if (dArr != null) {
                    arrayList2.add(dArr);
                }
            }
            if (arrayList2.size() >= 2) {
                actualizarDistanciaYRumbo(viaCandidata2, arrayList2, d, d2);
            }
        }
        return new ArrayList(linkedHashMap.values());
    }

    private static Map<Long, double[]> coordenadasNodosOsm(Set<Long> set) {
        HashMap map = new HashMap();
        ArrayList arrayList = new ArrayList(set);
        int i = 0;
        while (i < arrayList.size()) {
            int i2 = i + 50;
            int iMin = Math.min(arrayList.size(), i2);
            StringBuilder sb = new StringBuilder();
            for (int i3 = i; i3 < iMin; i3++) {
                if (i3 > i) {
                    sb.append(',');
                }
                sb.append(arrayList.get(i3));
            }
            try {
                JSONArray jSONArrayOptJSONArray = getJson("https://www.openstreetmap.org/api/0.6/nodes.json?nodes=" + ((Object) sb), 9000).optJSONArray("elements");
                if (jSONArrayOptJSONArray != null) {
                    for (int i4 = 0; i4 < jSONArrayOptJSONArray.length(); i4++) {
                        JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(i4);
                        if (jSONObjectOptJSONObject != null && "node".equals(jSONObjectOptJSONObject.optString("type", ""))) {
                            long jOptLong = jSONObjectOptJSONObject.optLong("id", 0L);
                            if (jOptLong > 0) {
                                map.put(Long.valueOf(jOptLong), new double[]{jSONObjectOptJSONObject.optDouble("lat"), jSONObjectOptJSONObject.optDouble("lon")});
                            } else {
                                continue;
                            }
                        }
                    }
                }
            } catch (Exception unused) {
            }
            i = i2;
        }
        return map;
    }

    private static void actualizarDistanciaYRumbo(ViaCandidata viaCandidata, List<double[]> list, double d, double d2) {
        double dRumboGrados = Double.NaN;
        double d3 = Double.MAX_VALUE;
        for (int i = 1; i < list.size(); i++) {
            double[] dArr = list.get(i - 1);
            double[] dArr2 = list.get(i);
            double dDistanciaPuntoSegmentoM = distanciaPuntoSegmentoM(d, d2, dArr, dArr2);
            if (dDistanciaPuntoSegmentoM < d3) {
                dRumboGrados = rumboGrados(dArr[0], dArr[1], dArr2[0], dArr2[1]);
                d3 = dDistanciaPuntoSegmentoM;
            }
        }
        if (d3 < Double.MAX_VALUE) {
            viaCandidata.distanciaM = d3;
            viaCandidata.rumboSegmento = dRumboGrados;
        }
    }

    private static double distanciaPuntoSegmentoM(double d, double d2, double[] dArr, double[] dArr2) {
        double dCos = Math.cos(Math.toRadians(d)) * 111320.0d;
        double d3 = (dArr[1] - d2) * dCos;
        double d4 = (dArr[0] - d) * 111320.0d;
        double d5 = ((dArr2[1] - d2) * dCos) - d3;
        double d6 = ((dArr2[0] - d) * 111320.0d) - d4;
        double d7 = (d5 * d5) + (d6 * d6);
        double dMax = d7 > 1.0E-9d ? Math.max(0.0d, Math.min(1.0d, (-((d3 * d5) + (d4 * d6))) / d7)) : 0.0d;
        return Math.hypot(d3 + (d5 * dMax), d4 + (dMax * d6));
    }

    private static void seleccionarVia(List<ViaCandidata> list, double d, double d2, double d3, double d4, float f, AvisoCarretera avisoCarretera) {
        ArrayList arrayList;
        double d5;
        long j;
        double d6;
        double d7;
        long j2 = 4634978072750194688L;
        double d8 = 35.0d;
        double dMax = Float.isFinite(f) ? Math.max(35.0d, Math.min(75.0d, ((double) f) + 25.0d)) : 55.0d;
        long jCurrentTimeMillis = System.currentTimeMillis();
        ArrayList arrayList2 = new ArrayList();
        for (ViaCandidata viaCandidata : list) {
            if (!Double.isFinite(viaCandidata.distanciaM) || viaCandidata.distanciaM > dMax) {
                arrayList = arrayList2;
                d5 = d8;
                j = j2;
            } else {
                ArrayList arrayList3 = arrayList2;
                d5 = 35.0d;
                viaCandidata.limiteKmh = limiteSegunSentido(viaCandidata.tags, viaCandidata.clase, viaCandidata.rumboSegmento, d3);
                double dMin = Math.min(80.0d, viaCandidata.distanciaM);
                if (Double.isFinite(d3) && Double.isFinite(viaCandidata.rumboSegmento)) {
                    double dDiferenciaAngular = diferenciaAngular(d3, viaCandidata.rumboSegmento);
                    if (dDiferenciaAngular > 90.0d) {
                        dDiferenciaAngular = 180.0d - dDiferenciaAngular;
                    }
                    d6 = dMin + (dDiferenciaAngular * 0.55d);
                } else {
                    d6 = dMin + 12.0d;
                }
                double dPenalizacionClase = d6 + penalizacionClase(viaCandidata.clase, d4);
                if (viaCandidata.segmentoOsrm) {
                    dPenalizacionClase -= 3.0d;
                }
                if (Double.isFinite(d4)) {
                    j = 4634978072750194688L;
                    if (d4 >= 75.0d && viaCandidata.limiteKmh > 0 && d4 > ((double) viaCandidata.limiteKmh) + 35.0d) {
                        dPenalizacionClase += Math.min(18.0d, ((d4 - ((double) viaCandidata.limiteKmh)) - 35.0d) * 0.3d);
                    }
                } else {
                    j = 4634978072750194688L;
                }
                if (jCurrentTimeMillis - ultimaViaAvisoMs < 300000) {
                    if (viaCandidata.id == ultimaViaIdAviso) {
                        d7 = 35.0d;
                    } else {
                        d7 = (!viaCandidata.ref.isEmpty() && viaCandidata.ref.equals(ultimaViaRefAviso) && claseBase(viaCandidata.clase).equals(claseBase(ultimaViaClaseAviso))) ? 10.0d : -16.0d;
                    }
                    dPenalizacionClase -= d7;
                }
                viaCandidata.score = dPenalizacionClase;
                arrayList = arrayList3;
                arrayList.add(viaCandidata);
            }
            j2 = j;
            d8 = d5;
            arrayList2 = arrayList;
        }
        ArrayList arrayList4 = arrayList2;
        double d9 = d8;
        if (arrayList4.isEmpty()) {
            return;
        }
        Collections.sort(arrayList4, new Comparator<ViaCandidata>() { // from class: com.nebulosa.carlauncher.RutaEvApi.1
            @Override // java.util.Comparator
            public int compare(ViaCandidata viaCandidata2, ViaCandidata viaCandidata3) {
                return Double.compare(viaCandidata2.score, viaCandidata3.score);
            }
        });
        ViaCandidata viaCandidata2 = (ViaCandidata) arrayList4.get(0);
        ViaCandidata viaCandidata3 = arrayList4.size() > 1 ? (ViaCandidata) arrayList4.get(1) : null;
        double dMin2 = 0.96d - Math.min(0.55d, viaCandidata2.distanciaM * 0.011d);
        if (Double.isFinite(d3) && Double.isFinite(viaCandidata2.rumboSegmento)) {
            double dDiferenciaAngular2 = diferenciaAngular(d3, viaCandidata2.rumboSegmento);
            if (dDiferenciaAngular2 > 90.0d) {
                dDiferenciaAngular2 = 180.0d - dDiferenciaAngular2;
            }
            dMin2 = dDiferenciaAngular2 <= 20.0d ? dMin2 + 0.03d : dDiferenciaAngular2 <= d9 ? dMin2 - 0.12d : dMin2 - (((dDiferenciaAngular2 - d9) * 0.006d) + 0.12d);
        }
        if (viaCandidata3 != null) {
            double d10 = viaCandidata3.score - viaCandidata2.score;
            if (d10 < 5.0d) {
                dMin2 -= 0.25d;
            } else if (d10 < 12.0d) {
                dMin2 -= 0.12d;
            } else if (d10 >= 25.0d) {
                dMin2 += 0.03d;
            }
        }
        if (Double.isFinite(d4) && d4 >= 70.0d && ("motorway".equals(claseBase(viaCandidata2.clase)) || "trunk".equals(claseBase(viaCandidata2.clase)))) {
            dMin2 += 0.03d;
        }
        double dMax2 = Math.max(0.05d, Math.min(0.98d, dMin2));
        avisoCarretera.distanciaViaM = (float) viaCandidata2.distanciaM;
        avisoCarretera.confianzaLimite = (float) dMax2;
        if (dMax2 < 0.52d) {
            return;
        }
        avisoCarretera.viaIdentificada = true;
        avisoCarretera.viaId = viaCandidata2.id;
        avisoCarretera.viaClase = viaCandidata2.clase;
        avisoCarretera.viaRef = viaCandidata2.ref;
        if (!viaCandidata2.ref.isEmpty() && !viaCandidata2.nombre.isEmpty()) {
            avisoCarretera.via = viaCandidata2.ref + " · " + viaCandidata2.nombre;
        } else if (!viaCandidata2.ref.isEmpty()) {
            avisoCarretera.via = viaCandidata2.ref;
        } else {
            avisoCarretera.via = viaCandidata2.nombre;
        }
        if (viaCandidata2.limiteKmh > 0 && dMax2 >= 0.58d) {
            avisoCarretera.limiteKmh = viaCandidata2.limiteKmh;
        }
        ultimaViaIdAviso = viaCandidata2.id;
        ultimaViaRefAviso = viaCandidata2.ref;
        ultimaViaClaseAviso = viaCandidata2.clase;
        ultimaViaAvisoMs = jCurrentTimeMillis;
    }

    private static int limiteSegunSentido(Map<String, String> map, String str, double d, double d2) {
        int maxspeed = parseMaxspeed(texto(map, "maxspeed"));
        if (maxspeed > 0) {
            return maxspeed;
        }
        int maxspeed2 = parseMaxspeed(texto(map, "maxspeed:forward"));
        int maxspeed3 = parseMaxspeed(texto(map, "maxspeed:backward"));
        if (Double.isFinite(d) && Double.isFinite(d2)) {
            if (diferenciaAngular(d, d2) > 90.0d) {
                maxspeed2 = maxspeed3;
            }
            if (maxspeed2 > 0) {
                return maxspeed2;
            }
        } else if (maxspeed2 > 0 && maxspeed2 == maxspeed3) {
            return maxspeed2;
        }
        int maxspeed4 = parseMaxspeed(texto(map, "zone:maxspeed"));
        if (maxspeed4 > 0) {
            return maxspeed4;
        }
        String lowerCase = texto(map, "maxspeed:type").toLowerCase(Locale.ROOT);
        if (lowerCase.contains("motorway") || lowerCase.contains("trunk")) {
            return ("motorway".equals(claseBase(str)) || "trunk".equals(claseBase(str))) ? 120 : -1;
        }
        return -1;
    }

    private static String claseBase(String str) {
        if (str == null) {
            return "";
        }
        return str.endsWith("_link") ? str.substring(0, str.length() - 5) : str;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:87:0x00ef  */
    private static double penalizacionClase(String str, double d) {
        byte b;
        double d2;
        String strClaseBase = claseBase(str);
        byte b2 = 1;
        boolean z = Double.isFinite(d) && d >= 70.0d;
        boolean z2 = Double.isFinite(d) && d >= 60.0d;
        strClaseBase.hashCode();
        switch (strClaseBase.hashCode()) {
            case -2014090663:
                b2 = strClaseBase.equals("living_street") ? (byte) 0 : (byte) -1;
                break;
            case -1377715089:
                if (!strClaseBase.equals("busway")) {
                    b2 = -1;
                }
                break;
            case -1174796206:
                if (!strClaseBase.equals("tertiary")) {
                    b2 = -1;
                } else {
                    b = 2;
                    b2 = b;
                }
                break;
            case -817598092:
                if (!strClaseBase.equals("secondary")) {
                    b2 = -1;
                } else {
                    b = 3;
                    b2 = b;
                }
                break;
            case -314765822:
                if (!strClaseBase.equals("primary")) {
                    b2 = -1;
                } else {
                    b = 4;
                    b2 = b;
                }
                break;
            case -151535014:
                if (!strClaseBase.equals("motorway")) {
                    b2 = -1;
                } else {
                    b = 5;
                    b2 = b;
                }
                break;
            case 3505952:
                if (!strClaseBase.equals("road")) {
                    b2 = -1;
                } else {
                    b = 6;
                    b2 = b;
                }
                break;
            case 110640564:
                if (!strClaseBase.equals("trunk")) {
                    b2 = -1;
                } else {
                    b = 7;
                    b2 = b;
                }
                break;
            case 1098352388:
                if (!strClaseBase.equals("residential")) {
                    b2 = -1;
                } else {
                    b = 8;
                    b2 = b;
                }
                break;
            case 1840151916:
                if (!strClaseBase.equals("unclassified")) {
                    b2 = -1;
                } else {
                    b = 9;
                    b2 = b;
                }
                break;
            case 1984153269:
                if (!strClaseBase.equals("service")) {
                    b2 = -1;
                } else {
                    b = 10;
                    b2 = b;
                }
                break;
            default:
                b2 = -1;
                break;
        }
        double d3 = -4.0d;
        switch (b2) {
            case 0:
                d2 = z2 ? 24.0d : 12.0d;
                d3 = d2;
                break;
            case 1:
                d3 = 20.0d;
                break;
            case 2:
                d3 = 1.0d;
                break;
            case 3:
                break;
            case 4:
                d2 = z ? -9.0d : -2.0d;
                d3 = d2;
                break;
            case 5:
                d2 = z ? -18.0d : -6.0d;
                d3 = d2;
                break;
            case 6:
                d3 = 8.0d;
                break;
            case 7:
                if (z) {
                    d3 = -14.0d;
                }
                break;
            case 8:
                if (!z2) {
                    d3 = 10.0d;
                } else {
                    d3 = 22.0d;
                }
                break;
            case 9:
                d3 = 6.0d;
                break;
            case 10:
                d2 = z2 ? 36.0d : 18.0d;
                d3 = d2;
                break;
            default:
                d3 = 10.0d;
                break;
        }
        return (str == null || !str.endsWith("_link")) ? d3 : d3 + 9.0d;
    }

    private static boolean esViaConducible(String str) {
        if (str == null || str.isEmpty()) {
            return false;
        }
        String strClaseBase = claseBase(str);
        strClaseBase.hashCode();
        strClaseBase.hashCode();
        strClaseBase.hashCode();
        strClaseBase.hashCode();
        switch (strClaseBase) {
            case "living_street":
            case "busway":
            case "tertiary":
            case "secondary":
            case "primary":
            case "motorway":
            case "road":
            case "trunk":
            case "residential":
            case "unclassified":
            case "service":
                return true;
            default:
                return false;
        }
    }

    private static Map<String, String> tagsDeElementoOsm(JSONObject jSONObject) {
        HashMap map = new HashMap();
        JSONObject jSONObjectOptJSONObject = jSONObject == null ? null : jSONObject.optJSONObject("tags");
        if (jSONObjectOptJSONObject == null) {
            return map;
        }
        Iterator<String> itKeys = jSONObjectOptJSONObject.keys();
        while (itKeys.hasNext()) {
            String next = itKeys.next();
            map.put(next, jSONObjectOptJSONObject.optString(next, ""));
        }
        return map;
    }

    private static List<Long> nodosDeElementoOsm(JSONObject jSONObject) {
        ArrayList arrayList = new ArrayList();
        JSONArray jSONArrayOptJSONArray = jSONObject == null ? null : jSONObject.optJSONArray("nodes");
        if (jSONArrayOptJSONArray == null) {
            return arrayList;
        }
        for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
            long jOptLong = jSONArrayOptJSONArray.optLong(i, 0L);
            if (jOptLong > 0) {
                arrayList.add(Long.valueOf(jOptLong));
            }
        }
        return arrayList;
    }

    private static Map<String, String> tagsPrimerElementoOsm(String str, String str2) throws Exception {
        HashMap map = new HashMap();
        JSONArray jSONArrayOptJSONArray = new JSONObject(str).optJSONArray("elements");
        if (jSONArrayOptJSONArray == null) {
            return map;
        }
        for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
            JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(i);
            if (jSONObjectOptJSONObject != null && str2.equals(jSONObjectOptJSONObject.optString("type", ""))) {
                JSONObject jSONObjectOptJSONObject2 = jSONObjectOptJSONObject.optJSONObject("tags");
                if (jSONObjectOptJSONObject2 == null) {
                    break;
                }
                Iterator<String> itKeys = jSONObjectOptJSONObject2.keys();
                while (itKeys.hasNext()) {
                    String next = itKeys.next();
                    map.put(next, jSONObjectOptJSONObject2.optString(next, ""));
                }
                break;
            }
        }
        return map;
    }

    private static int parseMaxspeed(String str) {
        String strTrim;
        int iEntero;
        if (str != null && !str.trim().isEmpty() && (iEntero = entero((strTrim = str.toLowerCase(Locale.ROOT).trim()), -1)) > 0) {
            if (strTrim.contains("mph")) {
                iEntero = Math.round(iEntero * 1.609344f);
            }
            if (iEntero >= 5 && iEntero <= 180) {
                return iEntero;
            }
        }
        return -1;
    }

    public static double distanciaMetros(double d, double d2, double d3, double d4) {
        double radians = Math.toRadians(d3 - d) / 2.0d;
        double radians2 = Math.toRadians(d4 - d2) / 2.0d;
        double dSin = (Math.sin(radians) * Math.sin(radians)) + (Math.cos(Math.toRadians(d)) * Math.cos(Math.toRadians(d3)) * Math.sin(radians2) * Math.sin(radians2));
        return Math.atan2(Math.sqrt(dSin), Math.sqrt(Math.max(0.0d, 1.0d - dSin))) * 1.2742E7d;
    }

    private static double rumboGrados(double d, double d2, double d3, double d4) {
        double radians = Math.toRadians(d4 - d2);
        return (Math.toDegrees(Math.atan2(Math.sin(radians) * Math.cos(Math.toRadians(d3)), (Math.cos(Math.toRadians(d)) * Math.sin(Math.toRadians(d3))) - ((Math.sin(Math.toRadians(d)) * Math.cos(Math.toRadians(d3))) * Math.cos(radians)))) + 360.0d) % 360.0d;
    }

    private static double diferenciaAngular(double d, double d2) {
        double dAbs = Math.abs((d - d2) % 360.0d);
        return dAbs > 180.0d ? 360.0d - dAbs : dAbs;
    }
}
