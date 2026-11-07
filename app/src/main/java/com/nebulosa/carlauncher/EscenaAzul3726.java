package com.nebulosa.carlauncher;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;

/* JADX INFO: loaded from: classes3.dex */
public final class EscenaAzul3726 {
    private static final int CROWN = -9465936;
    private static final int CROWN_LIGHT = -8412992;
    private static final int FRONT = -4601882;
    private static final int GROUND_LOW = -9933608;
    private static final int GROUND_MID = -8749342;
    private static final int HORIZON = -6907666;
    private static final int N_BUILD = 7;
    private static final int N_BUILD_TOTAL = 14;
    private static final int N_TREE = 9;
    private static final int N_TREE_TOTAL = 18;
    private static final int ROOF = -2300166;
    private static final int SIDE = -7891260;
    private static final int SKY_LOW = -9535250;
    private static final int SKY_MID = -14522136;
    private static final int SKY_TOP = -15317290;
    private static final int TRUNK = -10852728;
    private static final int WINDOW = -9534536;
    private static LinearGradient ground;
    private static int shaderH;
    private static int shaderHorizon;
    private static int shaderW;
    private static LinearGradient sky;
    private static final int[] buildOrder = new int[8];
    private static final float[] buildDepth = new float[8];
    private static final float[] BW = {0.95f, 1.15f, 0.85f, 1.25f, 1.0f, 0.9f, 1.1f};
    private static final float[] BH = {0.9f, 1.2f, 0.8f, 1.05f, 1.15f, 0.85f, 1.0f};
    private static final int[] treeOrder = new int[10];
    private static final float[] treeDepth = new float[10];

    private EscenaAzul3726() {
    }

    public static void fondo(Canvas canvas, Paint paint, float f, float f2, float f3) {
        int iMax = Math.max(1, Math.round(f));
        int iMax2 = Math.max(1, Math.round(f2));
        int iMax3 = Math.max(1, Math.round(f3));
        if (sky == null || shaderW != iMax || shaderH != iMax2 || shaderHorizon != iMax3) {
            shaderW = iMax;
            shaderH = iMax2;
            shaderHorizon = iMax3;
            sky = new LinearGradient(0.0f, 0.0f, 0.0f, f3, new int[]{SKY_TOP, SKY_MID, SKY_LOW, HORIZON}, new float[]{0.0f, 0.45f, 0.82f, 1.0f}, Shader.TileMode.CLAMP);
            ground = new LinearGradient(0.0f, f3, 0.0f, f2, new int[]{HORIZON, GROUND_MID, GROUND_LOW}, new float[]{0.0f, 0.35f, 1.0f}, Shader.TileMode.CLAMP);
        }
        paint.setShader(sky);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawRect(0.0f, 0.0f, f, f3 + 1.0f, paint);
        paint.setShader(ground);
        canvas.drawRect(0.0f, f3, f, f2, paint);
        paint.setShader(null);
    }

    public static void edificios(Canvas canvas, Paint paint, Path path, float f, float f2, float f3, float f4, float f5) {
        int i;
        float fRoadR;
        float f6;
        paint.setStyle(Paint.Style.FILL);
        for (int i2 = 0; i2 < 8; i2++) {
            float f7 = f * (i2 / 8.0f);
            float f8 = (f / 8.0f) + 1.0f;
            float f9 = (((((i2 * 7) % 7) * 0.055f) / 4.0f) + 0.035f) * f2;
            paint.setColor((i2 & 1) == 0 ? -5259034 : -3681040);
            canvas.drawRect(f7, f3 - f9, f7 + f8, f3 + 1.0f, paint);
        }
        float fFrac = frac(f4 / 220.0f);
        int i3 = 0;
        while (true) {
            if (i3 >= 8) {
                break;
            }
            int i4 = i3 / 4;
            buildDepth[i3] = frac(EscenaPoblado3744.posEdificio(i3 % 4, fFrac, i4) + fFrac + (i4 * 0.071428575f));
            buildOrder[i3] = i3;
            i3++;
        }
        sort(buildOrder, buildDepth);
        int i5 = 0;
        for (i = 8; i5 < i; i = i) {
            int i6 = buildOrder[i5];
            int i7 = i6 / 4;
            int i8 = i6 % 4;
            float f10 = buildDepth[i6];
            float f11 = f10 * f10;
            float fRoadY = roadY(f11, f2, f3);
            float f12 = BW[i8] * ((0.105f * f11) + 0.016f) * f;
            float f13 = ((0.3f * f11) + 0.035f) * f2 * BH[i8];
            float f14 = ((0.05f * f11) + 0.018f) * f;
            if (i7 == 0) {
                fRoadR = (roadL(f11, f, f5) - f14) - f12;
                f6 = 1.0f;
            } else {
                fRoadR = roadR(f11, f, f5) + f14;
                f6 = -1.0f;
            }
            if (fRoadR <= f && fRoadR + f12 >= 0.0f) {
                if (f12 >= 1.0f) {
                    bloque(canvas, paint, path, fRoadR, fRoadY, f12, f13, f12 * 0.16f, f6, Math.max(0.0f, 0.55f - (f11 * 1.8f)));
                }
            }
            i5++;
        }
    }

    public static void arboles(Canvas canvas, Paint paint, float f, float f2, float f3, float f4, float f5) {
        int i;
        float fFrac = frac(f4 / 85.0f);
        int i2 = 0;
        while (true) {
            if (i2 >= 10) {
                break;
            }
            int i3 = i2 / 5;
            treeDepth[i2] = frac(EscenaPoblado3744.posArbol(i2 % 5, fFrac, i3) + fFrac + (i3 * 0.055555556f));
            treeOrder[i2] = i2;
            i2++;
        }
        sort(treeOrder, treeDepth);
        paint.setStyle(Paint.Style.FILL);
        int i4 = 0;
        for (i = 10; i4 < i; i = 10) {
            int i5 = treeOrder[i4];
            int i6 = i5 / 5;
            float fPow = (float) Math.pow(treeDepth[i5], 1.6d);
            float fRoadY = roadY(fPow, f2, f3);
            float f6 = f2 * ((0.115f * fPow) + 0.02f);
            float f7 = f6 * 0.34f;
            float f8 = (((0.035f * fPow) + 0.012f) * f) + f7;
            float fRoadL = i6 == 0 ? roadL(fPow, f, f5) - f8 : roadR(fPow, f, f5) + f8;
            if (fRoadL >= (-f7) && fRoadL <= f + f7 && f6 >= 2.0f) {
                float fMax = Math.max(1.0f, 0.08f * f6);
                paint.setColor(TRUNK);
                float f9 = fMax * 0.5f;
                canvas.drawRect(fRoadL - f9, fRoadY - (0.5f * f6), fRoadL + f9, fRoadY, paint);
                paint.setColor(CROWN);
                canvas.drawCircle(fRoadL, fRoadY - (0.62f * f6), f7, paint);
                float f10 = f7 * 0.55f;
                float f11 = fRoadY - (0.52f * f6);
                float f12 = 0.78f * f7;
                canvas.drawCircle(fRoadL - f10, f11, f12, paint);
                canvas.drawCircle(fRoadL + f10, f11, f12, paint);
                paint.setColor(CROWN_LIGHT);
                canvas.drawCircle(fRoadL - (0.18f * f7), fRoadY - (f6 * 0.72f), f10, paint);
            }
            i4++;
        }
    }

    private static void bloque(Canvas canvas, Paint paint, Path path, float f, float f2, float f3, float f4, float f5, float f6, float f7) {
        float f8 = f5 * f6;
        float f9 = (-Math.abs(f5)) * 0.45f;
        int iMix = mix(FRONT, HORIZON, f7);
        int iMix2 = mix(SIDE, HORIZON, f7);
        int iMix3 = mix(ROOF, HORIZON, f7);
        int iMix4 = mix(WINDOW, HORIZON, f7 * 0.7f);
        float f10 = f6 > 0.0f ? f + f3 : f;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(iMix2);
        path.reset();
        float f11 = f2 - f4;
        path.moveTo(f10, f11);
        float f12 = f10 + f8;
        float f13 = f11 + f9;
        path.lineTo(f12, f13);
        path.lineTo(f12, f9 + f2);
        path.lineTo(f10, f2);
        path.close();
        canvas.drawPath(path, paint);
        paint.setColor(iMix3);
        path.reset();
        path.moveTo(f, f11);
        path.lineTo(f + f8, f13);
        float f14 = f + f3;
        path.lineTo(f8 + f14, f13);
        path.lineTo(f14, f11);
        path.close();
        canvas.drawPath(path, paint);
        paint.setColor(iMix);
        canvas.drawRect(f, f11, f14, f2, paint);
        paint.setColor(iMix4);
        int iMax = Math.max(1, Math.min(6, Math.round(f4 / 28.0f)));
        int i = f3 > 36.0f ? 3 : 2;
        float f15 = 0.16f * f3;
        float f16 = 0.1f * f4;
        float f17 = (f3 - (f15 * 2.0f)) / i;
        float f18 = 0.55f * f17;
        float f19 = (f4 - (2.0f * f16)) / iMax;
        float f20 = 0.45f * f19;
        if (f18 >= 1.5f && f20 >= 1.5f) {
            for (int i2 = 0; i2 < iMax; i2++) {
                int i3 = 0;
                while (i3 < i) {
                    float f21 = (i3 * f17) + f + f15;
                    int i4 = iMax;
                    float f22 = (i2 * f19) + f11 + f16;
                    canvas.drawRect(f21, f22, f21 + f18, f22 + f20, paint);
                    i3++;
                    iMax = i4;
                }
            }
        }
    }

    private static void sort(int[] iArr, float[] fArr) {
        for (int i = 1; i < iArr.length; i++) {
            int i2 = iArr[i];
            int i3 = i - 1;
            while (i3 >= 0) {
                int i4 = iArr[i3];
                if (fArr[i4] <= fArr[i2]) {
                    break;
                }
                iArr[i3 + 1] = i4;
                i3--;
            }
            iArr[i3 + 1] = i2;
        }
    }

    private static float frac(float f) {
        float f2 = f % 1.0f;
        return f2 < 0.0f ? f2 + 1.0f : f2;
    }

    private static float roadL(float f, float f2, float f3) {
        float f4 = (f3 * 0.1f) + 0.455f;
        return (f4 + ((0.28f - f4) * f)) * f2;
    }

    private static float roadR(float f, float f2, float f3) {
        float f4 = (f3 * 0.1f) + 0.485f;
        return (f4 + ((0.72f - f4) * f)) * f2;
    }

    private static float roadY(float f, float f2, float f3) {
        return f3 + (((f2 * 0.985f) - f3) * f);
    }

    private static int mix(int i, int i2, float f) {
        if (f < 0.0f) {
            f = 0.0f;
        }
        if (f > 1.0f) {
            f = 1.0f;
        }
        int i3 = (i >> 16) & 255;
        int i4 = (i >> 8) & 255;
        int i5 = i & 255;
        return Math.round(i5 + (((i2 & 255) - i5) * f)) | (Math.round(i3 + ((((i2 >> 16) & 255) - i3) * f)) << 16) | (-16777216) | (Math.round(i4 + ((((i2 >> 8) & 255) - i4) * f)) << 8);
    }
}
