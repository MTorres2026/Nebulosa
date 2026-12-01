package com.nebulosa.carlauncher;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.List;

/* v148: lo último que ha sonado, para la pantalla de Música.
   Solo se guardan título, artista y paquete: nada de datos personales. */
final class HistorialMusica {

    private static final String PREFS = "nebulosa_musica";
    private static final String CLAVE = "historial";
    private static final String SEPARADOR = "\u001F";
    private static final int MAXIMO = 12;

    private static String ultimaLinea = "";

    private HistorialMusica() {
    }

    /** Apunta lo que está sonando. Se llama cada segundo: solo guarda si cambia. */
    static synchronized void anotar(Context contexto, String titulo, String artista, String paquete) {
        try {
            if (contexto == null || titulo == null) {
                return;
            }
            String t = titulo.trim();
            if (t.length() == 0) {
                return;
            }
            String a = artista == null ? "" : artista.trim();
            String p = paquete == null ? "" : paquete;
            String linea = t + SEPARADOR + a + SEPARADOR + p;
            if (linea.equals(ultimaLinea)) {
                return;
            }
            ultimaLinea = linea;
            SharedPreferences prefs = contexto.getSharedPreferences(PREFS, 0);
            List<String> previas = trocear(prefs.getString(CLAVE, ""));
            ArrayList<String> nuevas = new ArrayList<>();
            nuevas.add(linea);
            for (int i = 0; i < previas.size() && nuevas.size() < MAXIMO; i++) {
                String otra = previas.get(i);
                if (!otra.equals(linea)) {
                    nuevas.add(otra);
                }
            }
            StringBuilder texto = new StringBuilder();
            for (int i = 0; i < nuevas.size(); i++) {
                if (i > 0) {
                    texto.append('\n');
                }
                texto.append(nuevas.get(i));
            }
            prefs.edit().putString(CLAVE, texto.toString()).apply();
        } catch (Throwable ignorado) {
            // sin historial, la pantalla sigue funcionando
        }
    }

    /** Devuelve {titulo, artista, paquete} de lo más reciente a lo más antiguo. */
    static List<String[]> leer(Context contexto) {
        ArrayList<String[]> salida = new ArrayList<>();
        try {
            SharedPreferences prefs = contexto.getSharedPreferences(PREFS, 0);
            List<String> lineas = trocear(prefs.getString(CLAVE, ""));
            for (int i = 0; i < lineas.size(); i++) {
                String[] partes = lineas.get(i).split(SEPARADOR, -1);
                if (partes.length < 1 || partes[0].trim().length() == 0) {
                    continue;
                }
                salida.add(new String[]{
                        partes[0],
                        partes.length > 1 ? partes[1] : "",
                        partes.length > 2 ? partes[2] : ""});
            }
        } catch (Throwable ignorado) {
        }
        return salida;
    }

    /** Firma del historial, para saber si hay que repintar la rejilla. */
    static String firma(Context contexto) {
        StringBuilder texto = new StringBuilder();
        List<String[]> lista = leer(contexto);
        for (int i = 0; i < lista.size(); i++) {
            texto.append(lista.get(i)[0]).append('|');
        }
        return texto.toString();
    }

    private static List<String> trocear(String crudo) {
        ArrayList<String> lineas = new ArrayList<>();
        if (crudo == null || crudo.length() == 0) {
            return lineas;
        }
        String[] partes = crudo.split("\n");
        for (int i = 0; i < partes.length; i++) {
            if (partes[i].trim().length() > 0) {
                lineas.add(partes[i]);
            }
        }
        return lineas;
    }
}
