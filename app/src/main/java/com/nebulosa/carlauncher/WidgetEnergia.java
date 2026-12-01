package com.nebulosa.carlauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

/**
 * v184 · Widget «Batería y consumos»: ocupa el sitio del antiguo widget de GPS,
 * que no daba ninguna utilidad real.
 *
 * Enseña, de un vistazo y sin inventar nada:
 *  · anillo con el estado de carga (SOC), estimado se marca con «~»;
 *  · autonomía restante en km o mi, según las unidades;
 *  · consumo de referencia (Wh/km) y consumo observado, si lo hay;
 *  · coste de la última carga registrada y coste del mes.
 *
 * Sin OBD y sin ancla manual, el SOC sale «—»: el widget lo dice en vez de
 * rellenar el hueco con números falsos.
 */
public class WidgetEnergia extends View {

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF caja = new RectF();

    private float soc = Float.NaN;
    private boolean estimado;
    private float autonomiaKm = Float.NaN;
    private float whKm = Float.NaN;
    private float observadoWhKm = Float.NaN;
    private float viajeWhKm = Float.NaN;
    private double costeUltima;
    private double costeMes;
    private boolean hayCoste;
    private boolean mph;
    private int acento = 0xFF2E9BE6;
    private int texto = 0xFFEAF2FA;
    private int suave = 0xFF9FB0C4;

    public WidgetEnergia(Context context) {
        this(context, null);
    }

    /* v186: Android infla las vistas del XML con este constructor. Sin él la
       pantalla de inicio se caía al arrancar con «Error al inflar». */
    public WidgetEnergia(Context context, AttributeSet attrs) {
        super(context, attrs);
        this.t.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        setContentDescription("Batería, autonomía y consumos del coche");
    }

    public void setColores(int acento, int texto, int suave) {
        this.acento = acento;
        this.texto = texto;
        this.suave = suave;
        invalidate();
    }

    /** Rellena el widget. Cualquier dato desconocido se pasa como NaN. */
    public void setDatos(float soc, boolean estimado, float autonomiaKm, float whKm,
                         float observadoWhKm, float viajeWhKm,
                         double costeUltima, double costeMes, boolean hayCoste,
                         boolean mph) {
        this.soc = soc;
        this.estimado = estimado;
        this.autonomiaKm = autonomiaKm;
        this.whKm = whKm;
        this.observadoWhKm = observadoWhKm;
        this.viajeWhKm = viajeWhKm;
        this.costeUltima = costeUltima;
        this.costeMes = costeMes;
        this.hayCoste = hayCoste;
        this.mph = mph;
        invalidate();
    }

    private float densidad() {
        return getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        float pad = 10.0f * densidad();
        float lado = Math.min(h - (pad * 2.0f), w * 0.42f);
        if (lado < 40.0f) {
            lado = Math.max(28.0f, Math.min(h - (pad * 2.0f), w * 0.42f));
        }
        float cx = pad + (lado / 2.0f);
        float cy = pad + (lado / 2.0f);
        float r = lado / 2.0f;

        /* --- anillo del SOC --- */
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(4.0f, r * 0.14f));
        p.setColor(0xFF1B2A3C);
        canvas.drawCircle(cx, cy, r * 0.82f, p);

        p.setColor(acento);
        float barrido = 0.0f;
        if (!Float.isNaN(soc)) {
            barrido = 360.0f * Math.max(0.0f, Math.min(100.0f, soc)) / 100.0f;
        }
        caja.set(cx - (r * 0.82f), cy - (r * 0.82f), cx + (r * 0.82f), cy + (r * 0.82f));
        if (barrido > 0.0f) {
            canvas.drawArc(caja, -90.0f, barrido, false, p);
        }

        /* --- número central --- */
        t.setTextAlign(Paint.Align.CENTER);
        t.setTextSize(r * (Float.isNaN(soc) ? 0.62f : 0.55f));
        t.setColor(texto);
        String centro = Float.isNaN(soc) ? "—" : Math.round(soc) + "%";
        canvas.drawText(centro, cx, cy + (r * 0.20f), t);
        if (!Float.isNaN(soc) && estimado) {
            t.setTextSize(r * 0.24f);
            t.setColor(suave);
            canvas.drawText("~", cx - (r * 0.42f), cy - (r * 0.24f), t);
        }

        /* --- columna de datos a la derecha --- */
        float x = (pad * 2.0f) + lado;
        float ancho = w - x - pad;
        if (ancho < 40.0f) {
            return;
        }
        float base = pad;

        String aut = Float.isNaN(autonomiaKm) ? "—"
                : (mph ? Math.round(autonomiaKm * 0.621371f) + " mi" : Math.round(autonomiaKm) + " km");
        t.setTextAlign(Paint.Align.LEFT);
        t.setTextSize(Math.max(11.0f, r * 0.44f));
        t.setColor(texto);
        canvas.drawText(aut, x, base + (r * 0.44f), t);

        t.setTextSize(Math.max(9.0f, r * 0.28f));
        t.setColor(suave);
        canvas.drawText("autonomía", x, base + (r * 0.86f), t);

        float y = base + (r * 1.30f);
        String consumo;
        if (!Float.isNaN(viajeWhKm)) {
            /* Medido de verdad: SOC inicial menos SOC final por los km del viaje. */
            consumo = Math.round(viajeWhKm) + " Wh/km (viaje)";
        } else if (!Float.isNaN(observadoWhKm)) {
            consumo = Math.round(observadoWhKm) + " Wh/km (calibrado)";
        } else if (!Float.isNaN(whKm)) {
            consumo = Math.round(whKm) + " Wh/km ref.";
        } else {
            consumo = "sin consumo";
        }
        t.setTextSize(Math.max(9.0f, r * 0.28f));
        t.setColor(suave);
        canvas.drawText(consumo, x, y, t);

        if (hayCoste) {
            y += r * 0.42f;
            String coste = String.format(java.util.Locale.getDefault(),
                    "Última carga %.2f €  ·  Mes %.2f €", costeUltima, costeMes);
            canvas.drawText(coste, x, y, t);
        }

        /* --- barra fina inferior con la autonomía relativa --- */
        if (!Float.isNaN(soc)) {
            float alto = Math.max(3.0f, h * 0.05f);
            float yy = h - pad - alto;
            caja.set(x, yy, w - pad, yy + alto);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF1B2A3C);
            canvas.drawRoundRect(caja, alto, alto, p);
            float avance = (w - pad - x) * Math.max(0.0f, Math.min(100.0f, soc)) / 100.0f;
            if (avance > 0.0f) {
                caja.set(x, yy, x + avance, yy + alto);
                p.setShader(new LinearGradient(x, 0, x + avance, 0, acento, acento, Shader.TileMode.CLAMP));
                canvas.drawRoundRect(caja, alto, alto, p);
                p.setShader(null);
            }
        }
    }
}
