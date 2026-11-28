package com.nebulosa.ticker;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.Choreographer;
import android.view.View;

import com.nebulosa.ticker.core.ColaTicker;
import com.nebulosa.ticker.core.Mensaje;

/**
 * Dibuja un aviso a la vez: insignia de la app + título y texto que se desplazan de derecha a izquierda
 * (o se quedan quietos si caben). Solo pide fotogramas mientras hay un aviso en pantalla.
 */
final class TickerView extends View {
    private static final long ENTRADA_MS = 220;
    private static final long SALIDA_MS = 260;

    private final Paint pFondo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pBorde = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pTitulo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pTexto = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pInsignia = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pInicial = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    private EstiloTicker estilo = EstiloTicker.MINIMO;
    private float velocidadPxS;
    private int opacidad = 92;

    private String titulo = "";
    private String cuerpo = "";
    private String inicial = "?";
    private float anchoTitulo;
    private float anchoCuerpo;
    private float anchoTotal;
    private long duracionMs;
    private long inicioMs;
    private boolean enCurso;
    private Runnable alTerminar;
    private boolean medidoParaAncho = false;
    private float anchoDisponibleUsado = -1;

    private final Choreographer.FrameCallback fotograma = new Choreographer.FrameCallback() {
        @Override
        public void doFrame(long nanos) {
            if (!enCurso) {
                return;
            }
            if (System.currentTimeMillis() - inicioMs >= duracionMs) {
                enCurso = false;
                Runnable r = alTerminar;
                alTerminar = null;
                if (r != null) {
                    r.run();
                }
                return;
            }
            invalidate();
            Choreographer.getInstance().postFrameCallback(this);
        }
    };

    TickerView(Context c) {
        super(c);
    }

    void configurar(EstiloTicker e, int tamSp, int opacidadPct, int velocidadDpS) {
        this.estilo = e;
        float d = getResources().getDisplayMetrics().density;
        float sp = getResources().getDisplayMetrics().scaledDensity;
        this.velocidadPxS = Math.max(20, velocidadDpS) * d;
        this.opacidad = Math.max(30, Math.min(100, opacidadPct));
        float tam = tamSp * sp * e.escalaTexto;
        pTexto.setTextSize(tam);
        pTitulo.setTextSize(tam);
        Typeface base = e.monoespaciada ? Typeface.MONOSPACE : Typeface.DEFAULT;
        pTexto.setTypeface(Typeface.create(base, Typeface.NORMAL));
        pTitulo.setTypeface(Typeface.create(base, Typeface.BOLD));
        pTexto.setColor(e.texto);
        pTitulo.setColor(e.texto);
        pInsignia.setColor(e.acento);
        pInicial.setColor(e.fondo | 0xFF000000);
        pInicial.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        pInicial.setTextAlign(Paint.Align.CENTER);
        pBorde.setStyle(Paint.Style.STROKE);
        pBorde.setStrokeWidth(Math.max(1f, 1.5f * d));
        pBorde.setColor(e.borde);
    }

    void mostrar(ColaTicker.Item item, Runnable alTerminar) {
        Mensaje m = item.mensaje;
        String prefijo = estilo.monoespaciada ? "> " : "";
        titulo = prefijo + (m.titulo.length() > 0 ? m.titulo : m.app);
        StringBuilder cuerpoSb = new StringBuilder();
        if (m.texto.length() > 0) {
            cuerpoSb.append(m.texto);
        }
        if (item.masAvisos > 0) {
            cuerpoSb.append("  (+").append(item.masAvisos).append(")");
        }
        cuerpo = cuerpoSb.toString();
        String nombre = m.app.length() > 0 ? m.app : m.pkg;
        inicial = nombre.length() > 0 ? nombre.substring(0, 1).toUpperCase(java.util.Locale.getDefault()) : "?";
        anchoTitulo = pTitulo.measureText(titulo);
        float sep = cuerpo.length() > 0 ? pTexto.measureText("   ·   ") : 0;
        anchoCuerpo = pTexto.measureText(cuerpo);
        anchoTotal = anchoTitulo + sep + anchoCuerpo;
        this.alTerminar = alTerminar;
        medidoParaAncho = false;
        inicioMs = System.currentTimeMillis();
        duracionMs = 4000;
        enCurso = true;
        Choreographer.getInstance().removeFrameCallback(fotograma);
        Choreographer.getInstance().postFrameCallback(fotograma);
        invalidate();
    }

    void detener() {
        enCurso = false;
        alTerminar = null;
        Choreographer.getInstance().removeFrameCallback(fotograma);
    }

    @Override
    protected void onDetachedFromWindow() {
        detener();
        super.onDetachedFromWindow();
    }

    private float anchoDeTexto() {
        float d = getResources().getDisplayMetrics().density;
        float insignia = getHeight() - 2 * 8 * d;
        return getWidth() - (14 * d) - insignia - (10 * d) - (16 * d);
    }

    private void fijarDuracion(float disponible) {
        if (anchoTotal <= disponible) {
            long porTexto = 2200 + (long) ((titulo.length() + cuerpo.length()) * 45L);
            duracionMs = Math.max(2800, Math.min(7000, porTexto)) + ENTRADA_MS + SALIDA_MS;
        } else {
            float recorrido = disponible + anchoTotal;
            duracionMs = (long) (recorrido / velocidadPxS * 1000f) + ENTRADA_MS + SALIDA_MS;
        }
        medidoParaAncho = true;
        anchoDisponibleUsado = disponible;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0 || titulo.length() == 0 && cuerpo.length() == 0) {
            return;
        }
        float d = getResources().getDisplayMetrics().density;
        float disponible = anchoDeTexto();
        if (!medidoParaAncho || Math.abs(disponible - anchoDisponibleUsado) > 1f) {
            fijarDuracion(disponible);
        }
        long t = System.currentTimeMillis() - inicioMs;
        float alfa = 1f;
        float desplazaY = 0f;
        if (t < ENTRADA_MS) {
            float k = t / (float) ENTRADA_MS;
            alfa = k;
            desplazaY = (1f - k) * -8f * d;
        } else if (t > duracionMs - SALIDA_MS) {
            float k = Math.max(0f, (duracionMs - t) / (float) SALIDA_MS);
            alfa = k;
        }
        float radio = estilo.radioDp * d;
        canvas.save();
        canvas.translate(0, desplazaY);

        // Fondo
        pFondo.setColor(estilo.fondo);
        int alfaFondo = Math.round(((estilo.fondo >>> 24) & 0xFF) * (opacidad / 100f) * alfa);
        pFondo.setAlpha(alfaFondo);
        rect.set(0, 0, w, h);
        float tope = h / 2f;
        canvas.drawRoundRect(rect, Math.min(radio, tope), Math.min(radio, tope), pFondo);
        if ((estilo.borde >>> 24) != 0) {
            pBorde.setColor(estilo.borde);
            pBorde.setAlpha(Math.round(((estilo.borde >>> 24) & 0xFF) * alfa));
            rect.set(pBorde.getStrokeWidth() / 2, pBorde.getStrokeWidth() / 2,
                    w - pBorde.getStrokeWidth() / 2, h - pBorde.getStrokeWidth() / 2);
            canvas.drawRoundRect(rect, Math.min(radio, tope), Math.min(radio, tope), pBorde);
        }

        // Insignia con la inicial de la app
        float lado = h - 2 * 8 * d;
        float izq = 14 * d;
        float arriba = (h - lado) / 2f;
        pInsignia.setColor(estilo.acento);
        pInsignia.setAlpha(Math.round(255 * alfa));
        canvas.drawCircle(izq + lado / 2f, arriba + lado / 2f, lado / 2f, pInsignia);
        pInicial.setTextSize(lado * 0.55f);
        pInicial.setColor(estilo.fondo | 0xFF000000);
        pInicial.setAlpha(Math.round(255 * alfa));
        Paint.FontMetrics fi = pInicial.getFontMetrics();
        canvas.drawText(inicial, izq + lado / 2f, arriba + lado / 2f - (fi.ascent + fi.descent) / 2f, pInicial);

        // Texto (recortado a su zona)
        float zonaIzq = izq + lado + 10 * d;
        float zonaDer = w - 16 * d;
        canvas.save();
        canvas.clipRect(zonaIzq, 0, zonaDer, h);
        float x;
        if (anchoTotal <= disponible) {
            x = zonaIzq;
        } else {
            float tDesp = Math.max(0, t - ENTRADA_MS);
            float tDespMax = duracionMs - ENTRADA_MS - SALIDA_MS;
            float recorrido = disponible + anchoTotal;
            float avance = Math.min(1f, tDespMax <= 0 ? 1f : tDesp / tDespMax) * recorrido;
            // Entra desde el borde derecho de la zona y sale por la izquierda
            x = zonaDer - avance;
            if (t < ENTRADA_MS) {
                x = zonaDer;
            }
        }
        Paint.FontMetrics fm = pTitulo.getFontMetrics();
        float base = h / 2f - (fm.ascent + fm.descent) / 2f;
        pTitulo.setAlpha(Math.round(255 * alfa));
        pTexto.setAlpha(Math.round(255 * alfa));
        canvas.drawText(titulo, x, base, pTitulo);
        if (cuerpo.length() > 0) {
            float xCuerpo = x + anchoTitulo + pTexto.measureText("   ·   ");
            canvas.drawText("·", x + anchoTitulo + pTexto.measureText("   "), base, pTexto);
            canvas.drawText(cuerpo, xCuerpo, base, pTexto);
        }
        canvas.restore();
        canvas.restore();
    }
}
