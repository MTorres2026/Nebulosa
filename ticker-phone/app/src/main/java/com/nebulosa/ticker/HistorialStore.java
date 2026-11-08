package com.nebulosa.ticker;

import android.content.Context;
import android.content.SharedPreferences;

import com.nebulosa.ticker.core.MiniJson;
import com.nebulosa.ticker.core.Mensaje;

import java.util.ArrayList;
import java.util.List;

/** Últimos avisos que han pasado por el ticker (máx. 50, el más reciente primero). */
final class HistorialStore {
    private static final int MAXIMO = 50;
    private final SharedPreferences p;

    HistorialStore(Context c) {
        p = c.getApplicationContext().getSharedPreferences("historial", Context.MODE_PRIVATE);
    }

    synchronized void anadir(Mensaje m) {
        List<String> lineas = leerLineas();
        lineas.add(0, MiniJson.escribir(m.aMapa()));
        while (lineas.size() > MAXIMO) {
            lineas.remove(lineas.size() - 1);
        }
        StringBuilder sb = new StringBuilder();
        for (String l : lineas) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(l);
        }
        p.edit().putString("lineas", sb.toString()).apply();
    }

    synchronized List<Mensaje> listar() {
        List<Mensaje> r = new ArrayList<Mensaje>();
        for (String l : leerLineas()) {
            try {
                r.add(Mensaje.deMapa(MiniJson.leer(l)));
            } catch (IllegalArgumentException e) {
                // línea dañada: se ignora
            }
        }
        return r;
    }

    synchronized void vaciar() {
        p.edit().remove("lineas").apply();
    }

    private List<String> leerLineas() {
        List<String> r = new ArrayList<String>();
        String todo = p.getString("lineas", "");
        if (todo.length() > 0) {
            for (String l : todo.split("\n")) {
                if (l.length() > 0) {
                    r.add(l);
                }
            }
        }
        return r;
    }
}
