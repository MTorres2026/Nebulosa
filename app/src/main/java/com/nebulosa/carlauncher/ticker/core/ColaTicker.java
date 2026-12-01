package com.nebulosa.carlauncher.ticker.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Cola de avisos pendientes de mostrar. Si llegan varios seguidos de la misma conversación
 * que aún no se han enseñado, se funden en uno (con contador) en lugar de repetirse.
 */
public final class ColaTicker {
    public static final class Item {
        public final Mensaje mensaje;
        /** Cuántos avisos adicionales se han fundido con este. */
        public int masAvisos;
        /** Dato opcional del llamador (por ejemplo el PendingIntent para abrir la notificación). */
        public final Object etiqueta;

        Item(Mensaje mensaje, Object etiqueta) {
            this.mensaje = mensaje;
            this.etiqueta = etiqueta;
        }
    }

    private final int maximo;
    private final List<Item> items = new ArrayList<Item>();

    public ColaTicker(int maximo) {
        this.maximo = Math.max(1, maximo);
    }

    public synchronized void anadir(Mensaje m, Object etiqueta) {
        if (!items.isEmpty()) {
            Item ultimo = items.get(items.size() - 1);
            if (mismaConversacion(ultimo.mensaje, m)) {
                Item nuevo = new Item(m, etiqueta != null ? etiqueta : ultimo.etiqueta);
                nuevo.masAvisos = ultimo.masAvisos + 1;
                items.set(items.size() - 1, nuevo);
                return;
            }
        }
        while (items.size() >= maximo) {
            items.remove(0);
        }
        items.add(new Item(m, etiqueta));
    }

    public synchronized Item siguiente() {
        return items.isEmpty() ? null : items.remove(0);
    }

    public synchronized int tamano() {
        return items.size();
    }

    public synchronized void vaciar() {
        items.clear();
    }

    private static boolean mismaConversacion(Mensaje a, Mensaje b) {
        if (a.pkg == null || !a.pkg.equals(b.pkg)) {
            return false;
        }
        String ca = a.conv != null && a.conv.length() > 0 ? a.conv : a.titulo;
        String cb = b.conv != null && b.conv.length() > 0 ? b.conv : b.titulo;
        return ca != null && ca.length() > 0 && ca.equals(cb);
    }
}
