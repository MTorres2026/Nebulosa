package com.nebulosa.carlauncher;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;

/* JADX INFO: loaded from: classes.dex */
public final class AnimacionDracula3718 {
    private static final Paint P = new Paint(1);
    private static final Path W = new Path();

    private AnimacionDracula3718() {
    }

    public static void murcielago(Canvas canvas, float f, float f2, float f3) {
        float fSin = ((((float) Math.sin(SystemClock.uptimeMillis() * 0.012d)) * 0.16f) + 0.42f) * f3;
        Paint paint = P;
        paint.setColor(-301528818);
        paint.setStyle(Paint.Style.FILL);
        Path path = W;
        path.reset();
        path.moveTo(f, f2);
        float f4 = f2 - (0.34f * f3);
        float f5 = 1.25f * fSin;
        float f6 = 0.05f * f3;
        float f7 = f2 - f6;
        path.quadTo(f - fSin, f4, f - f5, f7);
        float f8 = 0.75f * fSin;
        float f9 = (0.1f * f3) + f2;
        float f10 = 0.45f * fSin;
        float f11 = (0.18f * f3) + f2;
        path.quadTo(f - f8, f9, f - f10, f11);
        float f12 = 0.2f * fSin;
        float f13 = f6 + f2;
        path.quadTo(f - f12, f13, f, f2 + (0.22f * f3));
        path.quadTo(f + f12, f13, f + f10, f11);
        path.quadTo(f + f8, f9, f + f5, f7);
        path.quadTo(f + fSin, f4, f, f2);
        path.close();
        canvas.drawPath(path, paint);
        canvas.drawCircle(f, f13, 0.12f * f3, paint);
    }
}
