package com.nebulosa.carlauncher.ticker.core;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * JSON mínimo (objetos planos de texto, números enteros/decimales, booleanos y null).
 * Java puro, sin dependencias: el mismo código corre en el móvil, en Nebulosa y en las pruebas.
 */
public final class MiniJson {
    private MiniJson() {
    }

    public static String escribir(Map<String, Object> mapa) {
        StringBuilder sb = new StringBuilder(128);
        sb.append('{');
        boolean primero = true;
        for (Map.Entry<String, Object> e : mapa.entrySet()) {
            if (!primero) {
                sb.append(',');
            }
            primero = false;
            texto(sb, e.getKey());
            sb.append(':');
            Object v = e.getValue();
            if (v == null) {
                sb.append("null");
            } else if (v instanceof Boolean || v instanceof Integer || v instanceof Long) {
                sb.append(v.toString());
            } else if (v instanceof Double || v instanceof Float) {
                double d = ((Number) v).doubleValue();
                if (Double.isNaN(d) || Double.isInfinite(d)) {
                    sb.append("null");
                } else {
                    sb.append(Double.toString(d));
                }
            } else {
                texto(sb, v.toString());
            }
        }
        sb.append('}');
        return sb.toString();
    }

    private static void texto(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                case '\b':
                    sb.append("\\b");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        sb.append('"');
    }

    public static Map<String, Object> leer(String s) {
        Lector l = new Lector(s);
        l.espacios();
        Map<String, Object> r = l.objeto();
        l.espacios();
        if (l.pos != s.length()) {
            throw new IllegalArgumentException("Texto sobrante tras el JSON");
        }
        return r;
    }

    private static final class Lector {
        final String s;
        int pos;

        Lector(String s) {
            this.s = s;
        }

        void espacios() {
            while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) {
                pos++;
            }
        }

        char ver() {
            if (pos >= s.length()) {
                throw new IllegalArgumentException("JSON incompleto");
            }
            return s.charAt(pos);
        }

        void esperar(char c) {
            if (ver() != c) {
                throw new IllegalArgumentException("Se esperaba '" + c + "' en " + pos);
            }
            pos++;
        }

        Map<String, Object> objeto() {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            esperar('{');
            espacios();
            if (ver() == '}') {
                pos++;
                return m;
            }
            while (true) {
                espacios();
                String k = cadena();
                espacios();
                esperar(':');
                espacios();
                m.put(k, valor());
                espacios();
                char c = ver();
                pos++;
                if (c == '}') {
                    return m;
                }
                if (c != ',') {
                    throw new IllegalArgumentException("Se esperaba ',' o '}' en " + (pos - 1));
                }
            }
        }

        Object valor() {
            char c = ver();
            if (c == '"') {
                return cadena();
            }
            if (s.startsWith("true", pos)) {
                pos += 4;
                return Boolean.TRUE;
            }
            if (s.startsWith("false", pos)) {
                pos += 5;
                return Boolean.FALSE;
            }
            if (s.startsWith("null", pos)) {
                pos += 4;
                return null;
            }
            if (c == '-' || (c >= '0' && c <= '9')) {
                return numero();
            }
            throw new IllegalArgumentException("Valor no admitido en " + pos);
        }

        Object numero() {
            int ini = pos;
            boolean decimal = false;
            if (ver() == '-') {
                pos++;
            }
            while (pos < s.length()) {
                char c = s.charAt(pos);
                if (c >= '0' && c <= '9') {
                    pos++;
                } else if (c == '.' || c == 'e' || c == 'E' || c == '+' || c == '-') {
                    decimal = true;
                    pos++;
                } else {
                    break;
                }
            }
            String t = s.substring(ini, pos);
            try {
                return decimal ? (Object) Double.valueOf(t) : (Object) Long.valueOf(t);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Número inválido: " + t);
            }
        }

        String cadena() {
            esperar('"');
            StringBuilder sb = new StringBuilder();
            while (true) {
                char c = ver();
                pos++;
                if (c == '"') {
                    return sb.toString();
                }
                if (c != '\\') {
                    sb.append(c);
                    continue;
                }
                char e = ver();
                pos++;
                switch (e) {
                    case '"':
                        sb.append('"');
                        break;
                    case '\\':
                        sb.append('\\');
                        break;
                    case '/':
                        sb.append('/');
                        break;
                    case 'n':
                        sb.append('\n');
                        break;
                    case 'r':
                        sb.append('\r');
                        break;
                    case 't':
                        sb.append('\t');
                        break;
                    case 'b':
                        sb.append('\b');
                        break;
                    case 'f':
                        sb.append('\f');
                        break;
                    case 'u':
                        if (pos + 4 > s.length()) {
                            throw new IllegalArgumentException("Escape \\u incompleto");
                        }
                        try {
                            sb.append((char) Integer.parseInt(s.substring(pos, pos + 4), 16));
                        } catch (NumberFormatException ex) {
                            throw new IllegalArgumentException("Escape \\u inválido");
                        }
                        pos += 4;
                        break;
                    default:
                        throw new IllegalArgumentException("Escape desconocido: \\" + e);
                }
            }
        }
    }

    public static String texto(Map<String, Object> m, String clave, String porDefecto) {
        Object v = m.get(clave);
        return v instanceof String ? (String) v : porDefecto;
    }

    public static long entero(Map<String, Object> m, String clave, long porDefecto) {
        Object v = m.get(clave);
        return v instanceof Number ? ((Number) v).longValue() : porDefecto;
    }

    public static boolean booleano(Map<String, Object> m, String clave, boolean porDefecto) {
        Object v = m.get(clave);
        return v instanceof Boolean ? ((Boolean) v).booleanValue() : porDefecto;
    }
}
