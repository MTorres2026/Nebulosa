package com.nebulosa.carlauncher;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import java.util.Locale;

/* v86: dibujos grandes de maniobra tipo iGO/Here WeGo.
   Diagramas vectoriales genéricos y claros; no inventa geometría exacta
   cuando OSM/OSRM no aporta carriles/bearings. */
public final class ManiobraGrande3746 {
    private static final Paint p = new Paint(1);
    private static final Paint txt = new Paint(1);
    private static final Path path = new Path();
    private static final RectF oval = new RectF();

    private ManiobraGrande3746() {
    }

    public static void dibujar(Canvas canvas, RectF r, int codigo, int exit, String texto, int acento, boolean claro, float dens) {
        if (r == null || r.width() <= 0 || r.height() <= 0) {
            return;
        }
                float pad = 10.0f * dens;
        int fondo = claro ? 0xFFF4F7FB : 0xFF101820;
        int gris = claro ? 0xFFB8C4D0 : 0xFF3A4654;
        int grisSuave = claro ? 0xFFD0D9E2 : 0xFF2A3644;
        p.setStyle(Paint.Style.FILL);
        p.setColor(fondo);
        canvas.drawRoundRect(r, 18.0f * dens, 18.0f * dens, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.0f * dens);
        p.setColor(grisSuave);
        canvas.drawRoundRect(r, 18.0f * dens, 18.0f * dens, p);

        float w = r.width() - (pad * 2.0f);
        float h = r.height() - (pad * 2.0f);
        float cx = r.left + pad + (w / 2.0f);
        float cy = r.top + pad + (h / 2.0f);
        float s = Math.min(w, h);
        float stroke = Math.max(6.0f * dens, s * 0.11f);
        p.setStrokeWidth(stroke);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        txt.setTypeface(Typeface.DEFAULT_BOLD);
        txt.setTextAlign(Paint.Align.CENTER);
        txt.setColor(claro ? 0xFF2A3540 : 0xFFD1D1D1);

        String t = texto == null ? "" : texto.toLowerCase(Locale.ROOT);
        boolean izq = t.contains("izquierda") || t.contains("izq");
        boolean der = t.contains("derecha") || t.contains("der");
        boolean recto = t.contains("recto") || t.contains("continúa") || t.contains("continue");

        if (codigo == 8) {
            rotonda(canvas, r, cx, cy, s, stroke, exit, acento, gris, dens);
            return;
        }
        if (codigo == 9) {
            llegada(canvas, cx, cy, s, stroke, acento, gris, dens);
            return;
        }
        if (codigo == 7) {
            cambioSentido(canvas, cx, cy, s, stroke, acento, gris);
            return;
        }
        if (codigo == 13 || codigo == 11 || codigo == 12 || codigo == 10) {
            bifurcacion(canvas, cx, cy, s, stroke, codigo, izq, der, recto, acento, gris, t);
            return;
        }
        if (codigo >= 1 && codigo <= 6) {
            giro(canvas, cx, cy, s, stroke, codigo, izq || codigo == 1 || codigo == 3 || codigo == 5, acento, gris);
            return;
        }
        recto(canvas, cx, cy, s, stroke, acento, gris, t.contains("salida") || t.contains("desvío") || t.contains("desvio"));
    }

    private static void rotonda(Canvas canvas, RectF r, float cx, float cy, float s, float stroke, int exit, int acento, int gris, float dens) {
        float radio = s * 0.27f;
        float cyR = cy - (s * 0.05f);
        oval.set(cx - radio, cyR - radio, cx + radio, cyR + radio);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(gris);
        canvas.drawCircle(cx, cyR, radio, p);
        // Entrada desde abajo
        canvas.drawLine(cx, cyR + (s * 0.55f), cx, cyR + radio, p);
        int n = Math.max(1, exit);
        float ang;
        if (n == 1) ang = 0.0f;
        else if (n == 2) ang = 270.0f;
        else if (n == 3) ang = 180.0f;
        else if (n == 4) ang = 90.0f;
        else ang = (270.0f + ((n - 2) * 45.0f)) % 360.0f;
        double rad = Math.toRadians(ang);
        float ex = (float) (cx + (Math.cos(rad) * radio));
        float ey = (float) (cyR + (Math.sin(rad) * radio));
        float ox = (float) (cx + (Math.cos(rad) * (radio + (s * 0.28f))));
        float oy = (float) (cyR + (Math.sin(rad) * (radio + (s * 0.28f))));
        // Salidas genéricas
        p.setColor(gris);
        for (int a : new int[]{0, 90, 180, 270}) {
            double rr = Math.toRadians(a);
            float x1 = (float) (cx + (Math.cos(rr) * radio));
            float y1 = (float) (cyR + (Math.sin(rr) * radio));
            float x2 = (float) (cx + (Math.cos(rr) * (radio + (s * 0.22f))));
            float y2 = (float) (cyR + (Math.sin(rr) * (radio + (s * 0.22f))));
            canvas.drawLine(x1, y1, x2, y2, p);
        }
        // Ruta correcta
        p.setColor(acento);
        path.reset();
        path.moveTo(cx, cyR + (s * 0.55f));
        path.lineTo(cx, cyR + radio);
        float sweep = ang - 90.0f;
        while (sweep > 180.0f) sweep -= 360.0f;
        while (sweep < -180.0f) sweep += 360.0f;
        path.arcTo(oval, 90.0f, sweep, false);
        path.lineTo(ox, oy);
        canvas.drawPath(path, p);
        flecha(canvas, ox, oy, ang, stroke * 0.9f, acento);
        txt.setTextSize(Math.max(12.0f * dens, s * 0.12f));
        txt.setColor(acento);
        canvas.drawText("Salida " + n, cx, r.bottom - (12.0f * dens), txt);
    }

    private static void bifurcacion(Canvas canvas, float cx, float cy, float s, float stroke, int codigo, boolean izq, boolean der, boolean recto, int acento, int gris, String t) {
        float bottom = cy + (s * 0.5f);
        float top = cy - (s * 0.45f);
        float midY = cy + (s * 0.05f);
        boolean ramaIzq = izq && !der;
        boolean ramaDer = der && !izq;
        if (!ramaIzq && !ramaDer) {
            ramaDer = true;
        }
        boolean seguirRecto = recto || t.contains("mantente") || t.contains("mantén") || t.contains("keep");
        // Carretera principal
        p.setColor(seguirRecto ? acento : gris);
        path.reset();
        path.moveTo(cx, bottom);
        path.lineTo(cx, midY);
        path.lineTo(cx + (ramaIzq ? s * 0.10f : -s * 0.10f), top);
        canvas.drawPath(path, p);
        if (seguirRecto) flecha(canvas, cx + (ramaIzq ? s * 0.10f : -s * 0.10f), top, 270.0f, stroke * 0.9f, acento);
        // Rama / desvío
        p.setColor(seguirRecto ? gris : acento);
        path.reset();
        path.moveTo(cx, midY);
        float branchX = ramaIzq ? cx - (s * 0.42f) : cx + (s * 0.42f);
        path.lineTo(branchX, top + (s * 0.10f));
        canvas.drawPath(path, p);
        if (!seguirRecto) flecha(canvas, branchX, top + (s * 0.10f), ramaIzq ? 225.0f : 315.0f, stroke * 0.9f, acento);
        // Entrada
        p.setColor(acento);
        canvas.drawLine(cx, bottom, cx, midY, p);
    }

    private static void giro(Canvas canvas, float cx, float cy, float s, float stroke, int codigo, boolean izquierda, int acento, int gris) {
        float bottom = cy + (s * 0.5f);
        float midY = cy + (s * 0.05f);
        float dir = izquierda ? -1.0f : 1.0f;
        float endX = cx + (dir * s * 0.45f);
        float endY = codigo >= 5 ? cy - (s * 0.10f) : midY - (s * 0.25f);
        p.setColor(gris);
        canvas.drawLine(cx - (s * 0.45f), midY, cx + (s * 0.45f), midY, p);
        p.setColor(acento);
        path.reset();
        path.moveTo(cx, bottom);
        path.lineTo(cx, midY);
        path.lineTo(endX, endY);
        canvas.drawPath(path, p);
        flecha(canvas, endX, endY, izquierda ? 180.0f : 0.0f, stroke * 0.9f, acento);
    }

    private static void cambioSentido(Canvas canvas, float cx, float cy, float s, float stroke, int acento, int gris) {
        float bottom = cy + (s * 0.5f);
        float top = cy - (s * 0.35f);
        p.setColor(gris);
        canvas.drawLine(cx + (s * 0.25f), bottom, cx + (s * 0.25f), top, p);
        p.setColor(acento);
        path.reset();
        path.moveTo(cx - (s * 0.25f), bottom);
        path.lineTo(cx - (s * 0.25f), cy);
        oval.set(cx - (s * 0.25f), top, cx + (s * 0.25f), cy + (s * 0.0f));
        path.arcTo(oval, 180.0f, -180.0f, false);
        path.lineTo(cx + (s * 0.25f), bottom);
        canvas.drawPath(path, p);
        flecha(canvas, cx + (s * 0.25f), bottom, 90.0f, stroke * 0.9f, acento);
    }

    private static void recto(Canvas canvas, float cx, float cy, float s, float stroke, int acento, int gris, boolean conDesvio) {
        float bottom = cy + (s * 0.5f);
        float top = cy - (s * 0.45f);
        if (conDesvio) {
            p.setColor(gris);
            path.reset();
            path.moveTo(cx, cy + (s * 0.1f));
            path.lineTo(cx + (s * 0.4f), top + (s * 0.15f));
            canvas.drawPath(path, p);
        }
        p.setColor(acento);
        canvas.drawLine(cx, bottom, cx, top, p);
        flecha(canvas, cx, top, 270.0f, stroke * 0.9f, acento);
    }

    private static void llegada(Canvas canvas, float cx, float cy, float s, float stroke, int acento, int gris, float dens) {
        p.setColor(gris);
        canvas.drawLine(cx - (s * 0.2f), cy + (s * 0.45f), cx - (s * 0.2f), cy - (s * 0.4f), p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(acento);
        path.reset();
        path.moveTo(cx - (s * 0.2f), cy - (s * 0.4f));
        path.lineTo(cx + (s * 0.35f), cy - (s * 0.25f));
        path.lineTo(cx - (s * 0.2f), cy - (s * 0.1f));
        path.close();
        canvas.drawPath(path, p);
        p.setStyle(Paint.Style.STROKE);
    }

    private static void flecha(Canvas canvas, float x, float y, float angDeg, float tam, int color) {
        double rad = Math.toRadians(angDeg);
        float dx = (float) Math.cos(rad);
        float dy = (float) Math.sin(rad);
        float px = -dy;
        float py = dx;
        path.reset();
        path.moveTo(x + (dx * tam), y + (dy * tam));
        path.lineTo(x - (dx * tam * 0.4f) + (px * tam * 0.6f), y - (dy * tam * 0.4f) + (py * tam * 0.6f));
        path.lineTo(x - (dx * tam * 0.4f) - (px * tam * 0.6f), y - (dy * tam * 0.4f) - (py * tam * 0.6f));
        path.close();
        Paint.Style old = p.getStyle();
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        canvas.drawPath(path, p);
        p.setStyle(old);
    }
}
