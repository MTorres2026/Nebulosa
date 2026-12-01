package com.nebulosa.carlauncher.ticker.core;

import java.util.LinkedHashMap;
import java.util.Map;

/** Una notificación ya filtrada, tal y como viaja del móvil a Nebulosa. */
public final class Mensaje {
    public String id = "";
    public long ts;
    public String app = "";
    public String pkg = "";
    public String titulo = "";
    public String texto = "";
    /** Título de la conversación (chat o grupo). Vacío si no hay. */
    public String conv = "";
    public boolean grupo;
    /** true si se envió tras reconectar (llegó mientras Nebulosa no estaba conectada). */
    public boolean tarde;
    public long seq;

    public Map<String, Object> aMapa() {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("t", "n");
        m.put("seq", seq);
        m.put("id", id);
        m.put("ts", ts);
        m.put("app", app);
        m.put("pkg", pkg);
        m.put("title", titulo);
        m.put("text", texto);
        m.put("conv", conv);
        m.put("grp", grupo);
        m.put("late", tarde);
        return m;
    }

    public static Mensaje deMapa(Map<String, Object> m) {
        Mensaje r = new Mensaje();
        r.seq = MiniJson.entero(m, "seq", 0);
        r.id = MiniJson.texto(m, "id", "");
        r.ts = MiniJson.entero(m, "ts", 0);
        r.app = MiniJson.texto(m, "app", "");
        r.pkg = MiniJson.texto(m, "pkg", "");
        r.titulo = MiniJson.texto(m, "title", "");
        r.texto = MiniJson.texto(m, "text", "");
        r.conv = MiniJson.texto(m, "conv", "");
        r.grupo = MiniJson.booleano(m, "grp", false);
        r.tarde = MiniJson.booleano(m, "late", false);
        return r;
    }

    public Mensaje copia() {
        Mensaje r = new Mensaje();
        r.id = id;
        r.ts = ts;
        r.app = app;
        r.pkg = pkg;
        r.titulo = titulo;
        r.texto = texto;
        r.conv = conv;
        r.grupo = grupo;
        r.tarde = tarde;
        r.seq = seq;
        return r;
    }
}
