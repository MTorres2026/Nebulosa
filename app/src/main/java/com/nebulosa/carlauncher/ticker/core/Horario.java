package com.nebulosa.carlauncher.ticker.core;

/** Franja horaria de silencio, en minutos desde medianoche. Admite franjas que cruzan la medianoche. */
public final class Horario {
    private Horario() {
    }

    public static boolean enSilencio(boolean activo, int desdeMin, int hastaMin, int ahoraMin) {
        if (!activo || desdeMin == hastaMin) {
            return false;
        }
        if (desdeMin < hastaMin) {
            return ahoraMin >= desdeMin && ahoraMin < hastaMin;
        }
        return ahoraMin >= desdeMin || ahoraMin < hastaMin;
    }

    public static String formato(int minutos) {
        int h = (minutos / 60) % 24;
        int m = minutos % 60;
        return (h < 10 ? "0" : "") + h + ":" + (m < 10 ? "0" : "") + m;
    }
}
