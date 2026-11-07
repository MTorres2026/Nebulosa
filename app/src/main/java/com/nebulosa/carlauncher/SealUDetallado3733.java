package com.nebulosa.carlauncher;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/* JADX INFO: loaded from: classes3.dex */
public final class SealUDetallado3733 {
    private static final Paint P = new Paint(1);
    private static final Path PATH = new Path();
    private static final RectF R = new RectF();

    private SealUDetallado3733() {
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

    private static void text(Canvas canvas, String str, float f, float f2, float f3, int i) {
        fill(i);
        Paint paint = P;
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(f3);
        paint.setFakeBoldText(true);
        canvas.drawText(str, f, f2, paint);
        paint.setFakeBoldText(false);
    }

    public static void sealU(Canvas canvas, float f, float f2, float f3) {
        if (canvas == null || f3 <= 0.0f) {
            return;
        }
        float f4 = f3 * 0.84f;
        int iMix = mix(-4601882, -16777216, 0.45f);
        int iMix2 = mix(-4601882, -16777216, 0.2f);
        int iMix3 = mix(-4601882, -1, 0.45f);
        float f5 = 0.57f * f3;
        float f6 = f - f5;
        float f7 = f2 - (0.045f * f3);
        float f8 = f + f5;
        float f9 = f3 * 0.08f;
        oval(canvas, f6, f7, f8, f2 + f9, 939524096);
        float f10 = f3 * 0.51f;
        float f11 = f2 - (0.25f * f4);
        float f12 = f3 * 0.34f;
        float f13 = f - f12;
        float f14 = f3 * 0.015f;
        float f15 = f2 + f14;
        float f16 = f3 * 0.05f;
        round(canvas, f - f10, f11, f13, f15, f16, -15789803);
        float f17 = f + f12;
        round(canvas, f17, f11, f + f10, f15, f16, -15789803);
        float f18 = f3 * 0.475f;
        float f19 = f2 - (0.18f * f4);
        float f20 = f3 * 0.375f;
        float f21 = f2 - f14;
        float f22 = f3 * 0.028f;
        round(canvas, f - f18, f19, f - f20, f21, f22, -6642510);
        round(canvas, f + f20, f19, f + f18, f21, f22, -6642510);
        float f23 = f3 * 0.012f;
        stroke(-12893360, Math.max(1.0f, f23));
        float f24 = f3 * 0.425f;
        float f25 = f - f24;
        float f26 = f2 - (0.165f * f4);
        float f27 = f3 * 0.03f;
        float f28 = f2 - f27;
        Paint paint = P;
        canvas.drawLine(f25, f26, f25, f28, paint);
        float f29 = f + f24;
        canvas.drawLine(f29, f26, f29, f28, paint);
        float f30 = 0.5f * f3;
        float f31 = f - f30;
        float f32 = f + f30;
        float f33 = f3 * 0.055f;
        float f34 = f2 - f33;
        float f35 = f3 * 0.12f;
        round(canvas, f31, f2 - (0.66f * f4), f32, f34, f35, -4601882);
        float f36 = f2 - (0.6f * f4);
        float f37 = f3 * 0.43f;
        float f38 = f - f37;
        float f39 = f2 - f9;
        round(canvas, f31, f36, f38, f39, f16, iMix2);
        float f40 = f + f37;
        round(canvas, f40, f36, f32, f39, f16, iMix2);
        Path path = PATH;
        path.reset();
        float f41 = f2 - (0.62f * f4);
        path.moveTo(f38, f41);
        float f42 = 0.32f * f3;
        float f43 = f - f42;
        float f44 = f2 - (0.97f * f4);
        path.lineTo(f43, f44);
        float f45 = f + f42;
        path.quadTo(f, f2 - (1.05f * f4), f45, f44);
        path.lineTo(f40, f41);
        path.close();
        fill(iMix2);
        canvas.drawPath(path, paint);
        path.reset();
        float f46 = f3 * 0.345f;
        float f47 = f2 - (0.655f * f4);
        path.moveTo(f - f46, f47);
        float f48 = 0.26f * f3;
        float f49 = f - f48;
        float f50 = f2 - (0.915f * f4);
        path.lineTo(f49, f50);
        float f51 = f48 + f;
        path.quadTo(f, f2 - (0.975f * f4), f51, f50);
        path.lineTo(f46 + f, f47);
        path.close();
        fill(-15195601);
        canvas.drawPath(path, paint);
        path.reset();
        path.moveTo(f - (0.21f * f3), f2 - (0.89f * f4));
        path.lineTo(f - f16, f2 - (0.935f * f4));
        float f52 = f2 - (0.69f * f4);
        path.lineTo((f3 * 0.17f) + f, f52);
        float f53 = f3 * 0.02f;
        path.lineTo(f + f53, f2 - (0.67f * f4));
        path.close();
        fill(872415231);
        canvas.drawPath(path, paint);
        float f54 = f3 * 0.016f;
        stroke(-15724010, Math.max(1.0f, f54));
        canvas.drawLine(f - (0.16f * f3), f52, f + f35, f2 - (0.735f * f4), paint);
        stroke(iMix, Math.max(1.0f, 0.022f * f3));
        float f55 = 0.28f * f3;
        float f56 = f2 - (0.985f * f4);
        canvas.drawLine(f - f55, f56, f + f55, f56, paint);
        stroke(iMix3, Math.max(1.0f, f23));
        float f57 = f2 - (0.995f * f4);
        canvas.drawLine(f49, f57, f51, f57, paint);
        round(canvas, f13, f47, f17, f2 - (0.615f * f4), f53, iMix);
        float f58 = f3 * 0.1f;
        float f59 = f3 * 0.008f;
        round(canvas, f - f58, f2 - (0.645f * f4), f + f58, f2 - (0.625f * f4), f59, -50361);
        float f60 = 0.39f * f3;
        float f61 = f2 - (0.345f * f4);
        round(canvas, f - f60, f36, f + f60, f61, f16, mix(-4601882, -1, 0.1f));
        stroke(iMix2, Math.max(1.0f, f23));
        float f62 = 0.35f * f3;
        float f63 = f2 - (0.47f * f4);
        canvas.drawLine(f - f62, f63, f + f62, f63, paint);
        float f64 = f2 - (0.565f * f4);
        float f65 = f4 * 0.105f;
        float f66 = 0.465f * f3;
        float f67 = f - f66;
        float f68 = f + f66;
        round(canvas, f67, f64, f68, f64 + (0.34f * f65), f14, -7532512);
        float f69 = f3 * 0.235f;
        float f70 = f64 + f65;
        round(canvas, f67, f64, f - f69, f70, f27, -6221280);
        round(canvas, f + f69, f64, f68, f70, f27, -6221280);
        float f71 = f3 * 0.44f;
        float f72 = f - f71;
        float f73 = f64 + (0.22f * f65);
        float f74 = f64 + (0.78f * f65);
        float f75 = f3 * 0.018f;
        round(canvas, f72, f73, f49, f74, f75, -50361);
        float f76 = f + f71;
        round(canvas, f51, f73, f76, f74, f75, -50361);
        float f77 = 0.2f * f3;
        round(canvas, f - f77, f64 + (0.12f * f65), f + f77, f64 + (f65 * 0.24f), f59, -38028);
        float f78 = 0.48f * f3;
        round(canvas, f - f78, f2 - (0.31f * f4), f + f78, f7, f3 * 0.06f, iMix2);
        round(canvas, f43, f2 - (0.17f * f4), f45, f34, f3 * 0.035f, iMix);
        stroke(-15789803, Math.max(1.0f, f54));
        for (int i = -2; i <= 2; i++) {
            float f79 = f + (i * f3 * 0.1f);
            canvas.drawLine(f79, f2 - (0.155f * f4), f79, f2 - (0.065f * f3), P);
        }
        float f80 = f2 - (0.235f * f4);
        float f81 = f2 - (0.205f * f4);
        round(canvas, f72, f80, f13, f81, f23, -3006672);
        round(canvas, f17, f80, f76, f81, f23, -3006672);
        float f82 = 0.14f * f3;
        float f83 = f - f82;
        float f84 = f2 - (0.415f * f4);
        float f85 = f + f82;
        float f86 = f2 - (0.295f * f4);
        round(canvas, f83, f84, f85, f86, f75, -1446413);
        float f87 = f3 * 0.01f;
        stroke(-13945790, Math.max(1.0f, f87));
        RectF rectF = R;
        rectF.set(f83, f84, f85, f86);
        canvas.drawRoundRect(rectF, f75, f75, P);
        fill(-13945790);
        for (int i2 = -2; i2 <= 2; i2++) {
            float f88 = (i2 * f3 * 0.047f) + f;
            canvas.drawRect(f88 - f87, f2 - (0.38f * f4), f88 + f87, f2 - (0.33f * f4), P);
        }
        text(canvas, "BYD", f, f2 - (0.495f * f4), f3 * 0.075f, -13945790);
        text(canvas, "SEAL U", f, f2 - (0.245f * f4), f33, -1446413);
        float f89 = f2 - (0.68f * f4);
        float f90 = f3 * 0.45f;
        float f91 = f3 * 0.025f;
        round(canvas, f6, f89, f - f90, f36, f91, iMix2);
        round(canvas, f + f90, f89, f8, f36, f91, iMix2);
        stroke(1442840575, Math.max(1.0f, f54));
        float f92 = f3 * 0.455f;
        float f93 = f - f92;
        float f94 = f2 - (0.585f * f4);
        Paint paint2 = P;
        canvas.drawLine(f93, f94, f93, f61, paint2);
        float f95 = f + f92;
        canvas.drawLine(f95, f94, f95, f61, paint2);
        stroke(1157627903, Math.max(1.0f, 0.014f * f3));
        float f96 = 0.37f * f3;
        float f97 = f2 - (f4 * 0.595f);
        canvas.drawLine(f - f96, f97, f + f96, f97, paint2);
    }
}
