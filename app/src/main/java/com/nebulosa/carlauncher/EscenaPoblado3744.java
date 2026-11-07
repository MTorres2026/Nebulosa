package com.nebulosa.carlauncher;

import java.util.Random;

/* JADX INFO: loaded from: classes4.dex */
public final class EscenaPoblado3744 {
    private static final float[] BASE_ARBOL = {0.0f, 0.16f, 0.23f, 0.52f, 0.79f};
    private static final float[] BASE_EDIF = {0.0f, 0.21f, 0.47f, 0.78f};
    private static final int SLOTS = 16;
    private static final float[] jitA = new float[SLOTS];
    private static final float[] prevA = new float[SLOTS];
    private static final float[] jitE = new float[SLOTS];
    private static final float[] prevE = new float[SLOTS];
    private static final Random RND = new Random(20261106);
    private static boolean listo = false;

    private EscenaPoblado3744() {
    }

    private static void preparar() {
        if (listo) {
            return;
        }
        listo = true;
        for (int i = 0; i < SLOTS; i++) {
            prevA[i] = -1.0f;
            prevE[i] = -1.0f;
        }
    }

    public static float posArbol(int i, float f, int i2) {
        return pos(BASE_ARBOL, jitA, prevA, i, f, i2, 0.1f);
    }

    public static float posEdificio(int i, float f, int i2) {
        return pos(BASE_EDIF, jitE, prevE, i, f, i2, 0.09f);
    }

    private static float pos(float[] fArr, float[] fArr2, float[] fArr3, int i, float f, int i2, float f2) {
        preparar();
        int length = i % fArr.length;
        if (length < 0) {
            length += fArr.length;
        }
        int length2 = (i2 > 0 ? fArr.length : 0) + length;
        if (length2 < 0 || length2 >= SLOTS) {
            length2 = length;
        }
        float f3 = fArr[length];
        float fFrac = frac(fArr2[length2] + f3 + f);
        float f4 = fArr3[length2];
        if (f4 >= 0.0f && fFrac < f4) {
            float fNextFloat = (RND.nextFloat() - 0.5f) * f2;
            fArr2[length2] = fNextFloat;
            fFrac = frac(fNextFloat + f3 + f);
        }
        fArr3[length2] = fFrac;
        return f3 + fArr2[length2];
    }

    private static float frac(float f) {
        float f2 = f % 1.0f;
        return f2 < 0.0f ? f2 + 1.0f : f2;
    }
}
