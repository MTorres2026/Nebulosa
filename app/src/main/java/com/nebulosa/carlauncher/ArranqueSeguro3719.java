package com.nebulosa.carlauncher;

import android.content.Context;

/* JADX INFO: loaded from: classes.dex */
public class ArranqueSeguro3719 {
    public static void actualizarSplit(MainActivity mainActivity, int i) {
        try {
            Principal3718.actualizarSplit(mainActivity, i);
        } catch (Throwable th) {
        }
    }

    public static boolean debeOcultarCoche(Context context) {
        try {
            return Principal3718.debeOcultarCoche(context);
        } catch (Throwable th) {
            return false;
        }
    }

    public static boolean escena3DActiva(Context context) {
        try {
            return Principal3718.escena3DActiva(context);
        } catch (Throwable th) {
            return false;
        }
    }

    public static void preparar(MainActivity mainActivity) {
        try {
            Principal3718.preparar(mainActivity);
        } catch (Throwable th) {
        }
    }

    public static void refrescarSplit(MainActivity mainActivity) {
        try {
            Principal3718.refrescarSplit(mainActivity);
        } catch (Throwable th) {
        }
    }

    public static int vehiculoAnimado(Context context) {
        try {
            return Principal3718.vehiculoAnimado(context);
        } catch (Throwable th) {
            return 0;
        }
    }
}
