package com.nebulosa.carlauncher;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/* JADX INFO: loaded from: classes3.dex */
public final class VehiculosDetallados3732 {
    private static final Paint P = new Paint(1);
    private static final Path PATH = new Path();
    private static final RectF R = new RectF();

    private VehiculosDetallados3732() {
    }

    private static void fill(int i) {
        Paint paint = P;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(i);
        paint.setShader(null);
    }

    private static void stroke(int i, float f) {
        Paint paint = P;
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(i);
        paint.setStrokeWidth(f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setShader(null);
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
        return ((int) (i5 + (((i2 & 255) - i5) * f))) | (-16777216) | (((int) (i3 + ((((i2 >> 16) & 255) - i3) * f))) << 16) | (((int) (i4 + ((((i2 >> 8) & 255) - i4) * f))) << 8);
    }

    private static void round(Canvas canvas, float f, float f2, float f3, float f4, float f5, int i) {
        RectF rectF = R;
        rectF.set(f, f2, f3, f4);
        fill(i);
        canvas.drawRoundRect(rectF, f5, f5, P);
    }

    private static void oval(Canvas canvas, float f, float f2, float f3, float f4, int i) {
        RectF rectF = R;
        rectF.set(f, f2, f3, f4);
        fill(i);
        canvas.drawOval(rectF, P);
    }

    public static void coche(Canvas canvas, float f, float f2, float f3, int i) {
        if (canvas == null || f3 <= 0.0f) {
            return;
        }
        float f4 = f3 * 0.78f;
        int iMix = mix(i, -16777216, 0.42f);
        int iMix2 = mix(i, -16777216, 0.18f);
        int iMix3 = mix(i, -1, 0.4f);
        float f5 = 0.56f * f3;
        float f6 = f - f5;
        float f7 = f3 * 0.045f;
        float f8 = f2 - f7;
        float f9 = f + f5;
        float f10 = f3 * 0.075f;
        oval(canvas, f6, f8, f9, f2 + f10, 855638016);
        float f11 = f3 * 0.5f;
        float f12 = f - f11;
        float f13 = f2 - (0.24f * f4);
        float f14 = f3 * 0.34f;
        float f15 = f - f14;
        float f16 = f3 * 0.015f;
        float f17 = f2 + f16;
        round(canvas, f12, f13, f15, f17, f7, -15724010);
        float f18 = f + f14;
        float f19 = f + f11;
        round(canvas, f18, f13, f19, f17, f7, -15724010);
        float f20 = f3 * 0.465f;
        float f21 = f - f20;
        float f22 = f2 - (0.17f * f4);
        float f23 = f3 * 0.375f;
        float f24 = f2 - f16;
        float f25 = f3 * 0.025f;
        round(canvas, f21, f22, f - f23, f24, f25, -7497818);
        float f26 = f + f20;
        round(canvas, f + f23, f22, f26, f24, f25, -7497818);
        float f27 = f2 - (0.055f * f3);
        round(canvas, f12, f2 - (0.64f * f4), f19, f27, f3 * 0.11f, i);
        float f28 = f2 - (0.58f * f4);
        float f29 = f3 * 0.43f;
        float f30 = f2 - (0.08f * f3);
        float f31 = f3 * 0.05f;
        round(canvas, f12, f28, f - f29, f30, f31, iMix2);
        round(canvas, f + f29, f28, f19, f30, f31, iMix2);
        Path path = PATH;
        path.reset();
        float f32 = f3 * 0.42f;
        float f33 = f2 - (0.6f * f4);
        path.moveTo(f - f32, f33);
        float f34 = f3 * 0.3f;
        float f35 = f - f34;
        float f36 = f2 - (0.97f * f4);
        path.lineTo(f35, f36);
        float f37 = f34 + f;
        path.quadTo(f, f2 - (1.055f * f4), f37, f36);
        path.lineTo(f32 + f, f33);
        path.close();
        fill(iMix2);
        Paint paint = P;
        canvas.drawPath(path, paint);
        path.reset();
        float f38 = f3 * 0.335f;
        float f39 = f2 - (0.635f * f4);
        path.moveTo(f - f38, f39);
        float f40 = 0.245f * f3;
        float f41 = f2 - (0.915f * f4);
        path.lineTo(f - f40, f41);
        path.quadTo(f, f2 - (0.975f * f4), f40 + f, f41);
        path.lineTo(f38 + f, f39);
        path.close();
        fill(-14932171);
        canvas.drawPath(path, paint);
        path.reset();
        float f42 = f3 * 0.2f;
        float f43 = f - f42;
        path.moveTo(f43, f2 - (0.89f * f4));
        path.lineTo(f - f31, f2 - (0.93f * f4));
        path.lineTo((f3 * 0.16f) + f, f2 - (0.68f * f4));
        float f44 = f3 * 0.02f;
        float f45 = f + f44;
        float f46 = f2 - (0.66f * f4);
        path.lineTo(f45, f46);
        path.close();
        fill(872415231);
        canvas.drawPath(path, paint);
        float f47 = f3 * 0.018f;
        stroke(iMix3, Math.max(1.0f, f47));
        float f48 = 0.26f * f3;
        float f49 = f - f48;
        float f50 = f2 - (0.965f * f4);
        float f51 = f + f48;
        canvas.drawLine(f49, f50, f51, f50, paint);
        float f52 = f3 * 0.014f;
        stroke(iMix, Math.max(1.0f, f52));
        float f53 = f3 * 0.4f;
        canvas.drawLine(f - f53, f33, f + f53, f33, paint);
        float f54 = 0.38f * f3;
        float f55 = f2 - (0.585f * f4);
        round(canvas, f - f54, f55, f + f54, f2 - (0.345f * f4), f7, mix(i, -1, 0.1f));
        stroke(iMix2, Math.max(1.0f, 0.012f * f3));
        float f56 = f2 - (0.46f * f4);
        canvas.drawLine(f15, f56, f18, f56, paint);
        float f57 = f2 - (0.545f * f4);
        float f58 = f4 * 0.115f;
        float f59 = f3 * 0.235f;
        float f60 = f57 + f58;
        float f61 = f3 * 0.03f;
        round(canvas, f21, f57, f - f59, f60, f61, -6221280);
        round(canvas, f + f59, f57, f26, f60, f61, -6221280);
        float f62 = f3 * 0.44f;
        float f63 = f57 + (0.22f * f58);
        float f64 = f57 + (0.78f * f58);
        round(canvas, f - f62, f63, f49, f64, f47, -50361);
        round(canvas, f51, f63, f + f62, f64, f47, -50361);
        float f65 = f57 + (f58 * 0.3f);
        float f66 = f57 + (f58 * 0.7f);
        float f67 = f3 * 0.01f;
        round(canvas, f35, f65, f49, f66, f67, -15968);
        round(canvas, f51, f65, f37, f66, f67, -15968);
        float f68 = 0.48f * f3;
        round(canvas, f - f68, f2 - (0.3f * f4), f + f68, f8, f3 * 0.06f, iMix2);
        round(canvas, f35, f2 - (0.16f * f4), f37, f27, f61, iMix);
        float f69 = f3 * 0.016f;
        stroke(-15724010, Math.max(1.0f, f69));
        for (int i2 = -2; i2 <= 2; i2++) {
            float f70 = f + (i2 * f3 * 0.095f);
            canvas.drawLine(f70, f2 - (0.145f * f4), f70, f2 - (0.065f * f3), P);
        }
        float f71 = 0.135f * f3;
        float f72 = f - f71;
        float f73 = f2 - (f4 * 0.4f);
        float f74 = f + f71;
        float f75 = f2 - (f4 * 0.285f);
        round(canvas, f72, f73, f74, f75, f47, -1446413);
        stroke(-13945790, Math.max(1.0f, f67));
        RectF rectF = R;
        rectF.set(f72, f73, f74, f75);
        canvas.drawRoundRect(rectF, f47, f47, P);
        fill(-13945790);
        for (int i3 = -2; i3 <= 2; i3++) {
            float f76 = (i3 * f3 * 0.045f) + f;
            canvas.drawRect(f76 - f67, f2 - (0.365f * f4), f76 + f67, f2 - (0.32f * f4), P);
        }
        float f77 = f3 * 0.035f;
        oval(canvas, f - f77, f2 - (0.515f * f4), f + f77, f2 - (0.465f * f4), iMix3);
        oval(canvas, f - f44, f2 - (0.505f * f4), f45, f2 - (0.475f * f4), iMix);
        float f78 = f3 * 0.285f;
        float f79 = f2 - (0.085f * f3);
        float f80 = f3 * 0.185f;
        float f81 = f2 - f77;
        oval(canvas, f - f78, f79, f - f80, f81, -14670805);
        oval(canvas, f + f80, f79, f + f78, f81, -14670805);
        float f82 = f3 * 0.27f;
        float f83 = f2 - f10;
        oval(canvas, f - f82, f83, f43, f8, -16118769);
        oval(canvas, f + f42, f83, f + f82, f8, -16118769);
        float f84 = f3 * 0.45f;
        round(canvas, f6, f46, f - f84, f55, f25, iMix2);
        round(canvas, f + f84, f46, f9, f55, f25, iMix2);
        stroke(1442840575, Math.max(1.0f, f69));
        float f85 = f3 * 0.455f;
        float f86 = f - f85;
        float f87 = f2 - (0.565f * f4);
        float f88 = f2 - (0.335f * f4);
        Paint paint2 = P;
        canvas.drawLine(f86, f87, f86, f88, paint2);
        float f89 = f + f85;
        canvas.drawLine(f89, f87, f89, f88, paint2);
        stroke(1157627903, Math.max(1.0f, f52));
        float f90 = 0.36f * f3;
        float f91 = f2 - (f4 * 0.575f);
        canvas.drawLine(f - f90, f91, f + f90, f91, paint2);
    }

    public static void moto(Canvas canvas, float f, float f2, float f3) {
        if (canvas == null || f3 <= 0.0f) {
            return;
        }
        float f4 = f3 * 1.42f;
        float f5 = 0.42f * f3;
        oval(canvas, f - f5, f2 - (0.035f * f3), f + f5, f2 + (0.065f * f3), 855638016);
        float f6 = f3 * 0.105f;
        float f7 = f - f6;
        float f8 = f + f6;
        float f9 = f3 * 0.055f;
        round(canvas, f7, f2 - (0.24f * f4), f8, f2 + (0.01f * f3), f9, -15855597);
        float f10 = f3 * 0.018f;
        float f11 = 1.0f;
        stroke(-13881030, Math.max(1.0f, f10));
        int i = 0;
        while (i < 4) {
            float f12 = (f2 - (0.2f * f4)) + (i * f4 * 0.05f);
            float f13 = f3 * 0.075f;
            canvas.drawLine(f - f13, f12, f + f13, f12, P);
            i++;
            f11 = f11;
        }
        float f14 = f11;
        float f15 = f3 * 0.05f;
        oval(canvas, f - f15, f2 - (f4 * 0.155f), f + f15, f2 - (f4 * 0.075f), -6642510);
        float f16 = 0.025f * f3;
        float f17 = f2 - (f4 * 0.135f);
        float f18 = f2 - (0.095f * f4);
        oval(canvas, f - f16, f17, f + f16, f18, -12893360);
        Path path = PATH;
        path.reset();
        float f19 = f3 * 0.18f;
        float f20 = f2 - (f4 * 0.245f);
        path.moveTo(f - f19, f20);
        float f21 = f2 - (0.345f * f4);
        path.quadTo(f, f21, f19 + f, f20);
        float f22 = 0.145f * f3;
        float f23 = f + f22;
        float f24 = f2 - (0.18f * f4);
        path.lineTo(f23, f24);
        float f25 = f - f22;
        path.quadTo(f, f2 - (0.255f * f4), f25, f24);
        path.close();
        fill(-10520408);
        Paint paint = P;
        canvas.drawPath(path, paint);
        float f26 = 0.165f * f3;
        round(canvas, f - f26, f2 - (0.455f * f4), f + f26, f2 - (0.275f * f4), f3 * 0.06f, -13483157);
        float f27 = f3 * 0.135f;
        float f28 = f + f27;
        float f29 = f2 - (0.335f * f4);
        round(canvas, f - f27, f2 - (0.435f * f4), f28, f29, f3 * 0.045f, -10520408);
        float f30 = 0.085f * f3;
        float f31 = f - f30;
        float f32 = f + f30;
        round(canvas, f31, f21, f32, f2 - (0.295f * f4), f3 * 0.02f, -3006672);
        float f33 = f - f9;
        float f34 = f + f9;
        float f35 = f2 - (0.305f * f4);
        float f36 = f3 * 0.012f;
        round(canvas, f33, f29, f34, f35, f36, -42138);
        round(canvas, f31, f2 - (0.265f * f4), f32, f2 - (f4 * 0.205f), f36, -1446413);
        float f37 = f3 * 0.04f;
        round(canvas, f28, f2 - (0.235f * f4), f + (f3 * 0.245f), f2 - (0.105f * f4), f37, -6642510);
        float f38 = f3 * 0.155f;
        float f39 = f + f38;
        oval(canvas, f39, f2 - (f4 * 0.125f), f + (0.225f * f3), f18, -14670805);
        float f40 = f3 * 0.014f;
        stroke(-2630170, Math.max(f14, f40));
        float f41 = f3 * 0.22f;
        float f42 = f + f41;
        canvas.drawLine(f + (0.16f * f3), f2 - (f4 * 0.215f), f42, f17, paint);
        float f43 = 0.215f * f3;
        oval(canvas, f - f43, f21, f25, f35, -24279);
        oval(canvas, f23, f21, f + f43, f35, -24279);
        path.reset();
        float f44 = f3 * 0.205f;
        float f45 = f2 - (0.47f * f4);
        path.moveTo(f - f44, f45);
        float f46 = 0.26f * f3;
        float f47 = f2 - (0.72f * f4);
        float f48 = f2 - (0.815f * f4);
        path.quadTo(f - f46, f47, f25, f48);
        path.lineTo(f23, f48);
        path.quadTo(f46 + f, f47, f44 + f, f45);
        path.close();
        fill(-14339510);
        canvas.drawPath(path, paint);
        path.reset();
        float f49 = f2 - (0.8f * f4);
        path.moveTo(f33, f49);
        path.lineTo(f34, f49);
        float f50 = f3 * 0.075f;
        float f51 = f2 - (0.5f * f4);
        path.lineTo(f + f50, f51);
        path.lineTo(f - f50, f51);
        path.close();
        fill(-12560772);
        canvas.drawPath(path, paint);
        stroke(-14339510, Math.max(1.0f, f50));
        float f52 = f3 * 0.17f;
        float f53 = f2 - (0.74f * f4);
        float f54 = f3 * 0.28f;
        float f55 = f2 - (0.6f * f4);
        canvas.drawLine(f - f52, f53, f - f54, f55, paint);
        canvas.drawLine(f + f52, f53, f + f54, f55, paint);
        oval(canvas, f - f38, f2 - (0.995f * f4), f39, f2 - (0.795f * f4), -14998736);
        float f56 = f3 * 0.125f;
        oval(canvas, f - f56, f2 - (0.965f * f4), f + f56, f2 - (0.835f * f4), -13681323);
        path.reset();
        float f57 = f2 - (0.885f * f4);
        path.moveTo(f7, f57);
        path.quadTo(f, f2 - (0.935f * f4), f8, f57);
        float f58 = f2 - (0.85f * f4);
        path.lineTo(f32, f58);
        path.quadTo(f, f57, f31, f58);
        path.close();
        fill(-8408616);
        canvas.drawPath(path, paint);
        stroke(1728053247, Math.max(1.0f, f40));
        canvas.drawLine(f - (0.08f * f3), f2 - (0.955f * f4), f + f37, f2 - (0.975f * f4), paint);
        stroke(-14670805, Math.max(1.0f, f10));
        float f59 = f2 - (0.66f * f4);
        float f60 = f3 * 0.32f;
        float f61 = f2 - (0.735f * f4);
        canvas.drawLine(f - f41, f59, f - f60, f61, paint);
        canvas.drawLine(f42, f59, f + f60, f61, paint);
        float f62 = f3 * 0.37f;
        float f63 = f2 - (0.775f * f4);
        float f64 = f3 * 0.27f;
        float f65 = f2 - (0.715f * f4);
        oval(canvas, f - f62, f63, f - f64, f65, -13483157);
        oval(canvas, f + f64, f63, f + f62, f65, -13483157);
        float f66 = f3 * 0.35f;
        float f67 = f2 - (0.765f * f4);
        float f68 = f3 * 0.29f;
        float f69 = f2 - (f4 * 0.725f);
        oval(canvas, f - f66, f67, f - f68, f69, -5653022);
        oval(canvas, f + f68, f67, f + f66, f69, -5653022);
    }
}
