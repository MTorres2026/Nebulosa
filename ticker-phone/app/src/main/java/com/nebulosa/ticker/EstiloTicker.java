package com.nebulosa.ticker;

/** Estilos visuales propios del ticker. Colores en ARGB. */
public enum EstiloTicker {
    //            nombre       fondo       borde       texto       acento      mono   radioDp escala
    MINIMO("Mínimo", 0xE6141A22, 0x00000000, 0xFFF2F5F8, 0xFF4FC3F7, false, 26f, 1.00f),
    CRISTAL("Cristal", 0xCCFFFFFF, 0x66FFFFFF, 0xFF10161D, 0xFF1E88E5, false, 26f, 1.00f),
    NEON("Neón", 0xF2060A12, 0xFF00E5FF, 0xFFE6FBFF, 0xFFFF4081, false, 14f, 1.00f),
    TERMINAL("Terminal", 0xF2120C02, 0xFFFFB300, 0xFFFFC947, 0xFFFFB300, true, 6f, 0.95f),
    COCHE("Coche", 0xFF0B1220, 0xFF2B3A55, 0xFFFFFFFF, 0xFF4FC3F7, false, 18f, 1.25f);

    public final String nombre;
    public final int fondo;
    public final int borde;
    public final int texto;
    public final int acento;
    public final boolean monoespaciada;
    public final float radioDp;
    public final float escalaTexto;

    EstiloTicker(String nombre, int fondo, int borde, int texto, int acento,
                 boolean monoespaciada, float radioDp, float escalaTexto) {
        this.nombre = nombre;
        this.fondo = fondo;
        this.borde = borde;
        this.texto = texto;
        this.acento = acento;
        this.monoespaciada = monoespaciada;
        this.radioDp = radioDp;
        this.escalaTexto = escalaTexto;
    }

    public static EstiloTicker de(int indice) {
        EstiloTicker[] v = values();
        return v[Math.max(0, Math.min(v.length - 1, indice))];
    }
}
