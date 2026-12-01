package com.nebulosa.carlauncher;

import android.content.Context;
import android.content.SharedPreferences;

/* P1 (A1): estado de batería para vehículo eléctrico.
   Prioridad: SOC real por OBD (PID 015B, válido y no demo) → estimación por
   ancla manual persistida (marcada como estimada) → NaN (sin dato, "--").
   La estimación descuenta la energía consumida desde el ancla usando los km
   acumulados de la app, la capacidad y el consumo de referencia configurados.
   No inventa datos: sin OBD y sin ancla no hay porcentaje. */
public final class EstadoBateriaEv {
    public final float pct;
    public final boolean estimada;

    private EstadoBateriaEv(float pct, boolean estimada) {
        this.pct = pct;
        this.estimada = estimada;
    }

    public static EstadoBateriaEv obtener(Context context) {
        return obtener(context, Tema.prefs(context).getFloat(Tema.K_DIST_TOTAL, 0.0f));
    }

    /* metrosTotales permite pasar el acumulado en vivo (incluida la parte del
       viaje aún no persistida) para que la estimación no se quede congelada. */
    public static EstadoBateriaEv obtener(Context context, float metrosTotales) {
        ObdManager obd = ObdManager.get();
        if (obd.conectado && !obd.demo && !Float.isNaN(obd.bateriaEvPct)
                && obd.bateriaEvPct >= 0.0f && obd.bateriaEvPct <= 100.0f) {
            return new EstadoBateriaEv(obd.bateriaEvPct, false);
        }
        SharedPreferences p = Tema.prefs(context);
        float ancla = p.getFloat(Tema.K_EV_SOC_ANCLA, Float.NaN);
        if (Float.isNaN(ancla) || ancla < 0.0f || ancla > 100.0f) {
            return new EstadoBateriaEv(Float.NaN, false);
        }
        float mAncla = p.getFloat(Tema.K_EV_SOC_ANCLA_M, 0.0f);
        float kmDesde = Math.max(0.0f, (metrosTotales - mAncla) / 1000.0f);
        float kwh = Tema.capacidadEvKwh(context);
        float whKm = Tema.consumoEvWhKm(context);
        float pct = ancla - ((kmDesde * whKm) / (kwh * 1000.0f)) * 100.0f;
        return new EstadoBateriaEv(Math.max(0.0f, Math.min(100.0f, pct)), true);
    }

    /* Guarda el ancla manual (porcentaje que muestra el coche) junto con el
       acumulado de distancia en ese instante. Claves nuevas; no pisa nada. */
    public static void fijarAncla(Context context, float pct) {
        if (Float.isNaN(pct) || pct < 0.0f || pct > 100.0f) {
            return;
        }
        SharedPreferences p = Tema.prefs(context);
        p.edit()
                .putFloat(Tema.K_EV_SOC_ANCLA, pct)
                .putFloat(Tema.K_EV_SOC_ANCLA_M, p.getFloat(Tema.K_DIST_TOTAL, 0.0f))
                .putLong(Tema.K_EV_SOC_ANCLA_TS, System.currentTimeMillis())
                .commit();
        /* v213: el % puesto a mano va al log de batería al momento. */
        RegistroBateria.guardar(context, pct, autonomiaKm(context, pct),
                p.getFloat(Tema.K_DIST_TOTAL, 0.0f), "manual");
    }

    /* Autonomía = SOC × capacidad / consumo. NaN si no hay SOC. */
    public static float autonomiaKm(Context context, float pct) {
        if (Float.isNaN(pct)) {
            return Float.NaN;
        }
        float kwh = Tema.capacidadEvKwh(context);
        float whKm = Tema.consumoEvWhKm(context);
        return ((pct / 100.0f) * kwh) / (whKm / 1000.0f);
    }
}
