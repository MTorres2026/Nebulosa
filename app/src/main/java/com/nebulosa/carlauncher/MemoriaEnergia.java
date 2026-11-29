package com.nebulosa.carlauncher;

import android.content.Context;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/* v196: memoria de la autonomía en un archivo de texto.
   El coche no da el estado de batería por OBD en este modelo, así que el
   porcentaje se mete a mano una vez. Para no perderlo al apagar, aquí se
   apunta en un log legible (nebulosa-energia.txt) los km y el % que quedaban
   cuando se paró coche o app, y al volver a arrancar se recupera ese último
   apunte para enseñarlo mientras no haya dato nuevo.

   Honestidad: lo que sale de aquí es un RECUERDO, no una medición. Quien lo
   pinte tiene que marcarlo como «guardado». */
public final class MemoriaEnergia {

    private static final String ARCHIVO = "nebulosa-energia.txt";
    private static final int MAX_LINEAS = 200;

    /** Último apunte guardado. */
    public static final class Recuerdo {
        public final float km;
        public final float pct;
        public final long cuandoMs; // System.currentTimeMillis del apunte
        public final boolean estimado;
        public final float kmTotales;

        Recuerdo(float km, float pct, long cuandoMs, boolean estimado, float kmTotales) {
            this.km = km;
            this.pct = pct;
            this.cuandoMs = cuandoMs;
            this.estimado = estimado;
            this.kmTotales = kmTotales;
        }

        public boolean valido() {
            return !Float.isNaN(this.km) || !Float.isNaN(this.pct);
        }

        /** «hace 2 h 14 min», «hace 3 días»… Texto para la pantalla. */
        public String antiguedad() {
            long s = Math.max(0L, (System.currentTimeMillis() - this.cuandoMs) / 1000L);
            if (s < 90L) {
                return "hace un momento";
            }
            long min = s / 60L;
            if (min < 60L) {
                return "hace " + min + " min";
            }
            long h = min / 60L;
            if (h < 24L) {
                return "hace " + h + " h";
            }
            long d = h / 24L;
            return d == 1L ? "ayer" : "hace " + d + " días";
        }

        /** Kilómetros redondeados con la unidad del tema. */
        public String textoKm(Context contexto) {
            if (Float.isNaN(this.km)) {
                return "—";
            }
            if (Tema.usarMph(contexto)) {
                return Math.round(this.km * 0.621371f) + " mi";
            }
            return Math.round(this.km) + " km";
        }

        public String textoPct() {
            if (Float.isNaN(this.pct)) {
                return "—";
            }
            return (this.estimado ? "~" : "") + Math.round(this.pct) + " %";
        }
    }

    private MemoriaEnergia() {
    }

    private static File archivo(Context contexto) {
        return new File(contexto.getFilesDir(), ARCHIVO);
    }

    /** Ruta del log, para poder enseñarla o copiarla. */
    public static String ruta(Context contexto) {
        return archivo(contexto).getAbsolutePath();
    }

    /**
     * Apunta el estado actual. No escribe si no hay dato o si el último apunte
     * es prácticamente el mismo (evita reescribir el archivo en cada vuelta).
     */
    public static void apuntar(Context contexto, float km, float pct, boolean estimado, float kmTotales) {
        if (Float.isNaN(km) && Float.isNaN(pct)) {
            return;
        }
        Recuerdo anterior = leer(contexto);
        if (anterior != null && Math.abs(anterior.km - km) < 0.5f
                && Math.abs(anterior.pct - pct) < 0.5f
                && System.currentTimeMillis() - anterior.cuandoMs < 60000L) {
            return;
        }
        SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT);
        String kmTxt = Float.isNaN(km) ? "--" : String.format(Locale.ROOT, "%.1f", km);
        String pctTxt = Float.isNaN(pct) ? "--" : String.format(Locale.ROOT, "%s%.1f", estimado ? "~" : "", pct);
        String linea = iso.format(new Date()) + "  |  km_restantes=" + kmTxt
                + "  |  bateria=" + pctTxt
                + "  |  km_totales=" + String.format(Locale.ROOT, "%.1f", kmTotales)
                + "\n";
        /* Una línea = un apunte; la última manda. Se recorta el historial para
           que el archivo no crezca sin freno en un coche que no se apaga nunca. */
        String historial = leerTexto(contexto);
        if (historial == null) {
            historial = "";
        }
        String[] lineas = (historial + linea).split("\n");
        StringBuilder salida = new StringBuilder();
        int desde = Math.max(0, lineas.length - MAX_LINEAS);
        for (int i = desde; i < lineas.length; i++) {
            if (lineas[i].trim().isEmpty()) {
                continue;
            }
            salida.append(lineas[i]).append('\n');
        }
        escribir(contexto, salida.toString());
    }

    /**
     * v196: el apunte no se queda clavado. Si desde que se guardó el coche ha
     * recorrido kilómetros, se descuentan de los km y del porcentaje con la
     * capacidad y el consumo configurados. Sigue siendo un recuerdo («~»).
     */
    public static Recuerdo ajustar(Context contexto, Recuerdo r, float metrosTotales) {
        if (r == null || Float.isNaN(r.kmTotales) || Float.isNaN(metrosTotales)) {
            return r;
        }
        float kmRecorridos = (metrosTotales - r.kmTotales) / 1000.0f;
        if (kmRecorridos <= 0.05f) {
            return r;
        }
        float kwh = Tema.capacidadEvKwh(contexto);
        float whKm = Tema.consumoEvWhKm(contexto);
        float pct = r.pct;
        if (!Float.isNaN(pct) && kwh > 0.0f && whKm > 0.0f) {
            pct = Math.max(0.0f, pct - ((kmRecorridos * whKm) / (kwh * 1000.0f)) * 100.0f);
        }
        float km = Float.isNaN(r.km) ? Float.NaN : Math.max(0.0f, r.km - kmRecorridos);
        return new Recuerdo(km, pct, r.cuandoMs, true, metrosTotales);
    }

    /** Último apunte del log, o null si no hay ninguno legible. */
    public static Recuerdo leer(Context contexto) {
        String texto = leerTexto(contexto);
        if (texto == null) {
            return null;
        }
        String[] lineas = texto.split("\n");
        for (int i = lineas.length - 1; i >= 0; i--) {
            Recuerdo r = analizar(lineas[i]);
            if (r != null) {
                return r;
            }
        }
        return null;
    }

    private static Recuerdo analizar(String linea) {
        if (linea == null || !linea.contains("km_restantes=")) {
            return null;
        }
        try {
            float km = Float.NaN;
            float pct = Float.NaN;
            boolean estimado = false;
            float totales = Float.NaN;
            for (String trozo : linea.split("\\|")) {
                String t = trozo.trim();
                if (t.startsWith("km_restantes=")) {
                    km = numero(t.substring("km_restantes=".length()));
                } else if (t.startsWith("bateria=")) {
                    String v = t.substring("bateria=".length()).trim();
                    estimado = v.startsWith("~");
                    pct = numero(v.replace("~", ""));
                } else if (t.startsWith("km_totales=")) {
                    totales = numero(t.substring("km_totales=".length()));
                }
            }
            long cuando = System.currentTimeMillis();
            String cabecera = linea.split("\\|")[0].trim();
            try {
                Date d = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).parse(cabecera);
                if (d != null) {
                    cuando = d.getTime();
                }
            } catch (Exception ignorada) {
                // sin fecha válida se queda «ahora»
            }
            Recuerdo r = new Recuerdo(km, pct, cuando, estimado, totales);
            return r.valido() ? r : null;
        } catch (Exception ignorado) {
            return null;
        }
    }

    private static float numero(String texto) {
        String t = texto.trim().replace(',', '.');
        if (t.isEmpty() || t.startsWith("--")) {
            return Float.NaN;
        }
        try {
            return Float.parseFloat(t);
        } catch (NumberFormatException ignorado) {
            return Float.NaN;
        }
    }

    /** Borra el log (se vuelve a crear en el siguiente apunte). */
    public static void olvidar(Context contexto) {
        try {
            File f = archivo(contexto);
            if (f.exists()) {
                f.delete();
            }
        } catch (Exception ignorado) {
            // si no se puede borrar, no pasa nada
        }
    }

    private static String leerTexto(Context contexto) {
        File f = archivo(contexto);
        if (!f.exists()) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"))) {
            String l;
            while ((l = br.readLine()) != null) {
                sb.append(l).append('\n');
            }
        } catch (Exception ignorado) {
            return null;
        }
        return sb.toString();
    }

    private static void escribir(Context contexto, String texto) {
        try (FileOutputStream fos = new FileOutputStream(archivo(contexto))) {
            fos.write(texto.getBytes("UTF-8"));
        } catch (Exception ignorado) {
            // sin permiso o sin espacio: se pierde solo el apunte, nunca la app
        }
    }
}
