package com.nebulosa.carlauncher;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;

/* JADX INFO: loaded from: classes4.dex */
public final class UiBotones3743 {
    private static final Paint P = new Paint(1);
    private static final RectF R = new RectF();
    private static LinearGradient grad = null;
    private static float gTop = -1.0f;
    private static float gBot = -1.0f;

    private UiBotones3743() {
    }

    public static void pegatina(Canvas canvas, RectF rectF, float f) {
        if (canvas == null || rectF == null) {
            return;
        }
        float fWidth = rectF.width();
        float fHeight = rectF.height();
        if (fWidth <= 1.0f || fHeight <= 1.0f) {
            return;
        }
        float f2 = fHeight * 0.5f;
        if (f <= f2) {
            f2 = f;
        }
        Paint paint = P;
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(335544320);
        RectF rectF2 = R;
        float f3 = fWidth * 0.012f;
        rectF2.set(rectF.left + f3, rectF.top + (0.07f * fHeight), rectF.right - f3, rectF.bottom + (0.07f * fHeight));
        canvas.drawRoundRect(rectF2, f2, f2, paint);
        if (grad == null || gTop != rectF.top || gBot != rectF.bottom) {
            grad = new LinearGradient(0.0f, rectF.top, 0.0f, rectF.bottom, -1944179640, 1930435116, Shader.TileMode.CLAMP);
            gTop = rectF.top;
            gBot = rectF.bottom;
        }
        paint.setShader(grad);
        canvas.drawRoundRect(rectF, f2, f2, paint);
        paint.setShader(null);
        float fMax = Math.max(1.0f, 0.02f * fHeight);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(fMax);
        paint.setColor(956301311);
        float f4 = fMax * 0.5f;
        rectF2.set(rectF.left + f4, rectF.top + f4, rectF.right - f4, rectF.bottom - f4);
        canvas.drawRoundRect(rectF2, f2, f2, paint);
        paint.setColor(654311423);
        paint.setStrokeWidth(Math.max(1.0f, 0.018f * fHeight));
        float f5 = f2 * 0.8f;
        float f6 = fHeight * 0.06f;
        float fMax2 = rectF.top + Math.max(1.5f, f6);
        canvas.drawLine(rectF.left + f5, fMax2, rectF.right - f5, fMax2, paint);
        paint.setColor(0);
        float fMax3 = rectF.bottom - Math.max(1.5f, f6);
        canvas.drawLine(rectF.left + f5, fMax3, rectF.right - f5, fMax3, paint);
        paint.setStyle(Paint.Style.FILL);
    }
}
