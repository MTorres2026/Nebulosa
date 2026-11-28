package com.nebulosa.ticker;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;

import com.nebulosa.ticker.core.Cripto;
import com.nebulosa.ticker.core.Filtro;
import com.nebulosa.ticker.core.ServidorTicker;

import java.util.HashSet;
import java.util.Set;

/** Preferencias de la app. Implementa Filtro.Config para que el filtro lea los ajustes en vivo. */
public final class Ajustes implements Filtro.Config {
    private static final String[] APPS_HABITUALES = {
            "com.whatsapp", "com.whatsapp.w4b", "org.telegram.messenger", "org.telegram.messenger.web",
            "org.thoughtcrime.securesms", "com.google.android.apps.messaging", "com.android.mms",
            "com.samsung.android.messaging", "com.facebook.orca", "com.google.android.gm",
            "com.discord", "com.instagram.android"
    };

    private final Context contexto;
    private final SharedPreferences p;

    public Ajustes(Context c) {
        this.contexto = c.getApplicationContext();
        this.p = contexto.getSharedPreferences("ticker", Context.MODE_PRIVATE);
    }

    // ---- general
    public boolean activo() {
        return p.getBoolean("activo", true);
    }

    public void activo(boolean v) {
        p.edit().putBoolean("activo", v).apply();
    }

    public boolean pausa() {
        return p.getBoolean("pausa", false);
    }

    public void pausa(boolean v) {
        p.edit().putBoolean("pausa", v).apply();
    }

    // ---- apariencia
    public int estilo() {
        return p.getInt("estilo", 0);
    }

    public void estilo(int v) {
        p.edit().putInt("estilo", v).apply();
    }

    /** Velocidad de desplazamiento en dp por segundo. */
    public int velocidad() {
        return p.getInt("velocidad", 120);
    }

    public void velocidad(int v) {
        p.edit().putInt("velocidad", v).apply();
    }

    /** 0 = arriba, 1 = abajo. */
    public int posicion() {
        return p.getInt("posicion", 0);
    }

    public void posicion(int v) {
        p.edit().putInt("posicion", v).apply();
    }

    /** Distancia al borde en dp. */
    public int margen() {
        return p.getInt("margen", 28);
    }

    public void margen(int v) {
        p.edit().putInt("margen", v).apply();
    }

    public int alto() {
        return p.getInt("alto", 52);
    }

    public void alto(int v) {
        p.edit().putInt("alto", v).apply();
    }

    /** Tamaño de letra en sp. */
    public int tamTexto() {
        return p.getInt("tamTexto", 16);
    }

    public void tamTexto(int v) {
        p.edit().putInt("tamTexto", v).apply();
    }

    /** Opacidad del fondo, 30–100. */
    public int opacidad() {
        return p.getInt("opacidad", 92);
    }

    public void opacidad(int v) {
        p.edit().putInt("opacidad", v).apply();
    }

    // ---- comportamiento
    public boolean tocable() {
        return p.getBoolean("tocable", false);
    }

    public void tocable(boolean v) {
        p.edit().putBoolean("tocable", v).apply();
    }

    public boolean respetarNoMolestar() {
        return p.getBoolean("dnd", true);
    }

    public void respetarNoMolestar(boolean v) {
        p.edit().putBoolean("dnd", v).apply();
    }

    public boolean silencioActivo() {
        return p.getBoolean("silencio", false);
    }

    public void silencioActivo(boolean v) {
        p.edit().putBoolean("silencio", v).apply();
    }

    public int silencioDesde() {
        return p.getInt("silencioDesde", 23 * 60);
    }

    public void silencioDesde(int minutos) {
        p.edit().putInt("silencioDesde", minutos).apply();
    }

    public int silencioHasta() {
        return p.getInt("silencioHasta", 7 * 60);
    }

    public void silencioHasta(int minutos) {
        p.edit().putInt("silencioHasta", minutos).apply();
    }

    // ---- privacidad (Filtro.Config)
    @Override
    public boolean ocultarCodigos() {
        return p.getBoolean("ocultarCodigos", true);
    }

    public void ocultarCodigos(boolean v) {
        p.edit().putBoolean("ocultarCodigos", v).apply();
    }

    @Override
    public boolean modoPrivado() {
        return p.getBoolean("privado", false);
    }

    public void modoPrivado(boolean v) {
        p.edit().putBoolean("privado", v).apply();
    }

    // ---- apps
    @Override
    public boolean appPermitida(String paquete) {
        return apps().contains(paquete);
    }

    public Set<String> apps() {
        Set<String> guardadas = p.getStringSet("apps", null);
        if (guardadas == null) {
            guardadas = appsInstaladasHabituales();
            p.edit().putStringSet("apps", new HashSet<String>(guardadas)).apply();
        }
        return new HashSet<String>(guardadas);
    }

    public void apps(Set<String> v) {
        p.edit().putStringSet("apps", new HashSet<String>(v)).apply();
    }

    private Set<String> appsInstaladasHabituales() {
        Set<String> r = new HashSet<String>();
        PackageManager pm = contexto.getPackageManager();
        for (String pkg : APPS_HABITUALES) {
            try {
                pm.getPackageInfo(pkg, 0);
                r.add(pkg);
            } catch (PackageManager.NameNotFoundException e) {
                // no instalada o no visible
            }
        }
        return r;
    }

    // ---- reenvío a Nebulosa
    public boolean reenviar() {
        return p.getBoolean("reenviar", true);
    }

    public void reenviar(boolean v) {
        p.edit().putBoolean("reenviar", v).apply();
    }

    /** Código de emparejamiento normalizado (16 caracteres). Se genera la primera vez. */
    public String codigo() {
        String c = Cripto.normalizar(p.getString("codigo", ""));
        if (c == null) {
            c = Cripto.normalizar(Cripto.generarCodigo());
            p.edit().putString("codigo", c).apply();
        }
        return c;
    }

    public String regenerarCodigo() {
        String c = Cripto.normalizar(Cripto.generarCodigo());
        p.edit().putString("codigo", c).apply();
        return c;
    }

    public int puerto() {
        return p.getInt("puerto", ServidorTicker.PUERTO_POR_DEFECTO);
    }
}
