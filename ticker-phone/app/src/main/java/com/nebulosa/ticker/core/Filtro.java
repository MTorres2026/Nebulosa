package com.nebulosa.ticker.core;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Decide qué notificaciones merecen mostrarse y limpia su contenido.
 * Java puro: no sabe nada de Android, recibe los datos ya extraídos.
 */
public final class Filtro {
    public interface Config {
        boolean appPermitida(String paquete);

        /** Sustituye los dígitos de códigos de verificación por puntos. */
        boolean ocultarCodigos();

        /** Muestra solo "Mensaje nuevo" en lugar del contenido. */
        boolean modoPrivado();
    }

    public static final class Entrada {
        public String paquete = "";
        public String app = "";
        public String titulo = "";
        public String texto = "";
        public String conversacion = "";
        public boolean grupoConversacion;
        public boolean enCurso;
        public boolean resumenGrupo;
        /** Categoría de Android (Notification.category), puede ser null. */
        public String categoria;
        public long ts;
    }

    private static final int MAX_TITULO = 80;
    private static final int MAX_TEXTO = 300;
    private static final long VENTANA_DUPLICADOS_MS = 4000;
    private static final long VENTANA_RITMO_MS = 10_000;
    private static final int MAX_POR_VENTANA = 8;

    private static final Pattern PALABRAS_CODIGO = Pattern.compile(
            "(?i)(c[oó]digo|code|otp|verific|contrase|clave|\\bpin\\b|password|token|2fa|autoriz)");
    private static final Pattern DIGITOS = Pattern.compile("\\b\\d{4,8}\\b");

    private final String paquetePropio;
    private final Map<String, Long> vistos = new HashMap<String, Long>();
    private final long[] recientes = new long[MAX_POR_VENTANA];
    private int cabeza;
    private int cuantos;

    public Filtro(String paquetePropio) {
        this.paquetePropio = paquetePropio;
    }

    /** Devuelve el mensaje listo para mostrar y enviar, o null si hay que descartarlo. */
    public synchronized Mensaje evaluar(Entrada e, Config c, long ahora) {
        if (e == null || e.enCurso || e.resumenGrupo) {
            return null;
        }
        if (e.paquete.equals(paquetePropio) || !c.appPermitida(e.paquete)) {
            return null;
        }
        if (categoriaIgnorada(e.categoria)) {
            return null;
        }
        String titulo = limpiar(e.titulo, MAX_TITULO);
        String texto = limpiar(e.texto, MAX_TEXTO);
        if (titulo.length() == 0 && texto.length() == 0) {
            return null;
        }
        String clave = e.paquete + "|" + titulo + "|" + texto;
        purgarVistos(ahora);
        Long antes = vistos.get(clave);
        if (antes != null && ahora - antes < VENTANA_DUPLICADOS_MS) {
            return null;
        }
        vistos.put(clave, ahora);
        if (!permitirRitmo(ahora)) {
            return null;
        }

        if (c.ocultarCodigos()) {
            texto = ocultarCodigos(texto);
            titulo = ocultarCodigos(titulo);
        }
        if (c.modoPrivado()) {
            texto = "Mensaje nuevo";
            titulo = e.app.length() > 0 ? e.app : e.paquete;
        }
        Mensaje m = new Mensaje();
        m.id = Long.toHexString(ahora) + Integer.toHexString(clave.hashCode());
        m.ts = e.ts > 0 ? e.ts : ahora;
        m.app = e.app;
        m.pkg = e.paquete;
        m.titulo = titulo;
        m.texto = texto;
        m.conv = c.modoPrivado() ? "" : limpiar(e.conversacion, MAX_TITULO);
        m.grupo = e.grupoConversacion;
        return m;
    }

    static boolean categoriaIgnorada(String cat) {
        if (cat == null) {
            return false;
        }
        return cat.equals("transport") || cat.equals("progress") || cat.equals("service")
                || cat.equals("sys") || cat.equals("status") || cat.equals("call")
                || cat.equals("alarm") || cat.equals("navigation") || cat.equals("stopwatch");
    }

    static String limpiar(String s, int max) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(s.length());
        boolean espacio = false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (Character.isWhitespace(ch) || Character.isISOControl(ch)
                    || ch == '‎' || ch == '‏' || ch == '‪' || ch == '‬') {
                espacio = sb.length() > 0;
                continue;
            }
            if (espacio) {
                sb.append(' ');
                espacio = false;
            }
            sb.append(ch);
        }
        if (sb.length() > max) {
            int fin = max - 1;
            if (fin > 0 && Character.isHighSurrogate(sb.charAt(fin - 1))) {
                fin--;
            }
            return sb.substring(0, fin) + "…";
        }
        return sb.toString();
    }

    static String ocultarCodigos(String s) {
        if (s.length() == 0 || !PALABRAS_CODIGO.matcher(s).find()) {
            return s;
        }
        return DIGITOS.matcher(s).replaceAll("••••");
    }

    private void purgarVistos(long ahora) {
        if (vistos.size() < 64) {
            return;
        }
        for (Iterator<Map.Entry<String, Long>> it = vistos.entrySet().iterator(); it.hasNext(); ) {
            if (ahora - it.next().getValue() > VENTANA_DUPLICADOS_MS) {
                it.remove();
            }
        }
    }

    private boolean permitirRitmo(long ahora) {
        if (cuantos == MAX_POR_VENTANA) {
            long masAntiguo = recientes[cabeza];
            if (ahora - masAntiguo < VENTANA_RITMO_MS) {
                return false;
            }
        }
        recientes[cabeza] = ahora;
        cabeza = (cabeza + 1) % MAX_POR_VENTANA;
        if (cuantos < MAX_POR_VENTANA) {
            cuantos++;
        }
        return true;
    }
}
