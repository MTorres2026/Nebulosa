package com.nebulosa.carlauncher;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/* v213: log de batería (bateria_log.txt, en la carpeta interna de la app).

   El coche no da la batería por OBD, así que el % se mete a mano tocando el
   cuadro de autonomía. Para no perderlo:
   - Se apunta una línea al fijar el % a mano, cada minuto si el valor cambia,
     al salir de la pantalla y al apagar.
   - El Carlinkit suele quedarse sin corriente de golpe al apagar el coche: por
     eso se apunta a menudo y cada escritura se fuerza al disco (fsync) y se hace
     sobre un archivo temporal que luego se renombra, para que un corte nunca
     deje el log a medias.
   - Al encender, se lee la última línea y se restaura ese % como referencia;
     a partir de ahí Nebulosa vuelve a descontar con los km del GPS. */
public final class RegistroBateria {

    private static final String ARCHIVO = "bateria_log.txt";
    private static final int MAX_LINEAS = 300;
    private static final long INTERVALO_MS = 60_000L;

    private static long ultimoMs = 0L;
    private static float ultimoPct = Float.NaN;

    /** Último apunte leído del log. */
    public static final class Apunte {
        public final long cuandoMs;
        public final float pct;
        public final float km;
        public final float metrosTotales;

        Apunte(long cuandoMs, float pct, float km, float metrosTotales) {
            this.cuandoMs = cuandoMs;
            this.pct = pct;
            this.km = km;
            this.metrosTotales = metrosTotales;
        }

        public String antiguedad() {
            long s = Math.max(0L, (System.currentTimeMillis() - cuandoMs) / 1000L);
            if (s < 90L) return "hace un momento";
            long min = s / 60L;
            if (min < 60L) return "hace " + min + " min";
            long h = min / 60L;
            if (h < 24L) return "hace " + h + " h";
            long d = h / 24L;
            return d == 1L ? "ayer" : "hace " + d + " días";
        }
    }

    private RegistroBateria() {
    }

    private static File archivo(Context c) {
        return new File(c.getFilesDir(), ARCHIVO);
    }

    public static String ruta(Context c) {
        return archivo(c).getAbsolutePath();
    }

    /** Apunte con límite: solo si ha pasado un minuto y el % ha cambiado. */
    public static void quizaGuardar(Context c, float pct, float km, float metrosTotales) {
        if (Float.isNaN(pct)) return;
        long ahora = System.currentTimeMillis();
        if (!Float.isNaN(ultimoPct) && Math.abs(ultimoPct - pct) < 0.1f) return;
        if (ahora - ultimoMs < INTERVALO_MS && !Float.isNaN(ultimoPct)
                && Math.abs(ultimoPct - pct) < 1.0f) return;
        guardar(c, pct, km, metrosTotales, "auto");
    }

    /** Apunte inmediato (al fijar a mano, al pausar, al apagar). */
    public static synchronized void guardar(Context c, float pct, float km, float metrosTotales, String motivo) {
        if (c == null || Float.isNaN(pct) || pct < 0f || pct > 100f) return;
        ultimoMs = System.currentTimeMillis();
        ultimoPct = pct;
        String fecha = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(new Date(ultimoMs));
        String linea = fecha
                + " | ts=" + ultimoMs
                + " | bateria=" + String.format(Locale.ROOT, "%.1f", pct)
                + " | km_restantes=" + (Float.isNaN(km) ? "--" : String.format(Locale.ROOT, "%.0f", km))
                + " | m_totales=" + String.format(Locale.ROOT, "%.0f", metrosTotales)
                + " | " + motivo;
        List<String> lineas = leerLineas(c);
        lineas.add(linea);
        int desde = Math.max(0, lineas.size() - MAX_LINEAS);
        StringBuilder sb = new StringBuilder();
        for (int i = desde; i < lineas.size(); i++) {
            sb.append(lineas.get(i)).append('\n');
        }
        escribirSeguro(c, sb.toString());
    }

    /** Última línea válida del log, o null. */
    public static Apunte ultimo(Context c) {
        List<String> lineas = leerLineas(c);
        for (int i = lineas.size() - 1; i >= 0; i--) {
            Apunte a = analizar(lineas.get(i));
            if (a != null) return a;
        }
        return null;
    }

    /**
     * Al encender: si el log es más reciente que la referencia guardada (o no
     * hay referencia), se restaura su % como nueva referencia. Los metros de
     * referencia son los del apunte, salvo que el contador de distancia se haya
     * perdido (entonces, los actuales), para no descontar dos veces.
     */
    public static void restaurar(Context c) {
        Apunte a = ultimo(c);
        if (a == null) return;
        SharedPreferences p = Tema.prefs(c);
        float ancla = p.getFloat(Tema.K_EV_SOC_ANCLA, Float.NaN);
        long anclaTs = p.getLong(Tema.K_EV_SOC_ANCLA_TS, 0L);
        if (!Float.isNaN(ancla) && anclaTs > a.cuandoMs) return; // la referencia es más nueva
        float distActual = p.getFloat(Tema.K_DIST_TOTAL, 0.0f);
        float mRef = Float.isNaN(a.metrosTotales) ? distActual : Math.min(a.metrosTotales, distActual);
        p.edit()
                .putFloat(Tema.K_EV_SOC_ANCLA, a.pct)
                .putFloat(Tema.K_EV_SOC_ANCLA_M, mRef)
                .putLong(Tema.K_EV_SOC_ANCLA_TS, a.cuandoMs)
                .commit();
        ultimoPct = a.pct;
        ultimoMs = System.currentTimeMillis();
    }

    /** Borra el log. */
    public static void borrar(Context c) {
        try {
            File f = archivo(c);
            if (f.exists()) f.delete();
        } catch (Exception ignorado) {
            // nada
        }
        ultimoPct = Float.NaN;
        ultimoMs = 0L;
    }

    // ------------------------------------------------------------------

    private static Apunte analizar(String linea) {
        if (linea == null || !linea.contains("bateria=")) return null;
        long ts = -1L;
        float pct = Float.NaN, km = Float.NaN, m = Float.NaN;
        for (String trozo : linea.split("\\|")) {
            String t = trozo.trim();
            try {
                if (t.startsWith("ts=")) ts = Long.parseLong(t.substring(3).trim());
                else if (t.startsWith("bateria=")) pct = num(t.substring(8));
                else if (t.startsWith("km_restantes=")) km = num(t.substring(13));
                else if (t.startsWith("m_totales=")) m = num(t.substring(10));
            } catch (Exception ignorado) {
                // trozo ilegible: se ignora
            }
        }
        if (Float.isNaN(pct) || pct < 0f || pct > 100f) return null;
        if (ts <= 0L) {
            try {
                Date d = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).parse(linea.split("\\|")[0].trim());
                ts = d == null ? 0L : d.getTime();
            } catch (Exception e) {
                ts = 0L;
            }
        }
        return new Apunte(ts, pct, km, m);
    }

    private static float num(String s) {
        String t = s.trim().replace(',', '.');
        if (t.isEmpty() || t.startsWith("--")) return Float.NaN;
        return Float.parseFloat(t);
    }

    private static List<String> leerLineas(Context c) {
        List<String> out = new ArrayList<>();
        File f = archivo(c);
        if (!f.exists()) return out;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"))) {
            String l;
            while ((l = br.readLine()) != null) {
                if (!l.trim().isEmpty()) out.add(l);
            }
        } catch (Exception ignorado) {
            // log ilegible: se empieza de nuevo
        }
        return out;
    }

    private static void escribirSeguro(Context c, String texto) {
        File destino = archivo(c);
        File tmp = new File(c.getFilesDir(), ARCHIVO + ".tmp");
        try (FileOutputStream fos = new FileOutputStream(tmp)) {
            fos.write(texto.getBytes("UTF-8"));
            fos.flush();
            fos.getFD().sync();
        } catch (Exception e) {
            return; // sin espacio o sin permiso: se pierde el apunte, nunca la app
        }
        if (!tmp.renameTo(destino)) {
            destino.delete();
            tmp.renameTo(destino);
        }
    }
}
