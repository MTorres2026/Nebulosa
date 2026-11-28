package com.nebulosa.carlauncher.ticker;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.nebulosa.carlauncher.ticker.core.Mensaje;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedList;
import java.util.Locale;

/**
 * Barra de avisos que baja desde arriba, estilo del salpicadero: fondo oscuro, nombre de la app
 * en azul y el texto en blanco. Se esconde sola y no tapa nada: flota sobre la pantalla que
 * estés viendo (inicio, GPS, música…).
 */
public final class BarraTicker implements TickerReceptor.Observador {

    private static final int COLOR_FONDO = 0xF20B1220;
    private static final int COLOR_BORDE = 0x334FC3F7;
    private static final int COLOR_ACENTO = 0xFF4FC3F7;
    private static final int COLOR_TEXTO = 0xFFF2F5F8;
    private static final int COLOR_SUAVE = 0xFF9FB0C4;

    private final Activity actividad;
    private final TickerReceptor receptor;
    private final Handler manejador = new Handler(Looper.getMainLooper());
    private final LinkedList<Mensaje> cola = new LinkedList<Mensaje>();

    private final LinearLayout barra;
    private final TextView etiquetaApp;
    private final TextView titulo;
    private final TextView texto;
    private final TextView hora;

    private boolean mostrando;
    private boolean cerrada;

    private final Runnable ocultar = new Runnable() {
        @Override
        public void run() {
            siguiente();
        }
    };

    /** Crea la barra y la añade encima de la pantalla de la actividad. */
    public static BarraTicker crear(Activity actividad) {
        return new BarraTicker(actividad);
    }

    private BarraTicker(Activity actividad) {
        this.actividad = actividad;
        this.receptor = TickerReceptor.get(actividad);

        barra = new LinearLayout(actividad);
        barra.setOrientation(LinearLayout.HORIZONTAL);
        barra.setGravity(Gravity.CENTER_VERTICAL);
        int pad = dp(12);
        barra.setPadding(pad, dp(8), pad, dp(8));
        GradientDrawable fondo = new GradientDrawable();
        fondo.setColor(COLOR_FONDO);
        fondo.setCornerRadius(dp(16));
        fondo.setStroke(Math.max(1, dp(1)), COLOR_BORDE);
        barra.setBackground(fondo);
        barra.setElevation(dp(10));
        barra.setAlpha(0f);
        barra.setTranslationY(-dp(90));
        barra.setVisibility(View.GONE);

        etiquetaApp = new TextView(actividad);
        etiquetaApp.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
        etiquetaApp.setTextColor(COLOR_ACENTO);
        etiquetaApp.setTypeface(null, 1);
        etiquetaApp.setAllCaps(true);
        etiquetaApp.setSingleLine(true);
        etiquetaApp.setPadding(dp(7), dp(2), dp(7), dp(2));
        GradientDrawable pastilla = new GradientDrawable();
        pastilla.setColor(0x1A4FC3F7);
        pastilla.setCornerRadius(dp(9));
        etiquetaApp.setBackground(pastilla);
        barra.addView(etiquetaApp);

        LinearLayout centro = new LinearLayout(actividad);
        centro.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams paramCentro = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        paramCentro.leftMargin = dp(10);
        paramCentro.rightMargin = dp(10);
        centro.setLayoutParams(paramCentro);

        titulo = new TextView(actividad);
        titulo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        titulo.setTextColor(COLOR_TEXTO);
        titulo.setTypeface(null, 1);
        titulo.setSingleLine(true);
        titulo.setEllipsize(TextUtils.TruncateAt.END);
        centro.addView(titulo);

        texto = new TextView(actividad);
        texto.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        texto.setTextColor(COLOR_SUAVE);
        texto.setSingleLine(true);
        texto.setEllipsize(TextUtils.TruncateAt.END);
        centro.addView(texto);
        barra.addView(centro);

        hora = new TextView(actividad);
        hora.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        hora.setTextColor(COLOR_SUAVE);
        hora.setSingleLine(true);
        barra.addView(hora);

        barra.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                actividad.startActivity(new android.content.Intent(actividad, TickerAjustesActivity.class));
            }
        });

        ViewGroup raiz = (ViewGroup) actividad.findViewById(android.R.id.content);
        if (raiz != null) {
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.gravity = Gravity.TOP;
            lp.leftMargin = dp(10);
            lp.rightMargin = dp(10);
            lp.topMargin = dp(6);
            barra.setLayoutParams(lp);
            raiz.addView(barra);
        }

        receptor.registrar(this);
    }

    // --------------------------------------------------------------- avisos

    @Override
    public void aviso(Mensaje mensaje) {
        if (cerrada || mensaje == null) {
            return;
        }
        if (mensaje.texto == null || mensaje.texto.trim().length() == 0) {
            if (mensaje.titulo == null || mensaje.titulo.trim().length() == 0) {
                return;
            }
        }
        cola.addLast(mensaje);
        while (cola.size() > 4) {
            cola.removeFirst();
        }
        if (!mostrando) {
            siguiente();
        }
    }

    @Override
    public void estado(com.nebulosa.carlauncher.ticker.core.ClienteTicker.Estado estado, String detalle) {
        // el estado se ve en Ajustes; la barra solo muestra avisos
    }

    private void siguiente() {
        manejador.removeCallbacks(ocultar);
        Mensaje mensaje = cola.isEmpty() ? null : cola.removeFirst();
        if (mensaje == null) {
            esconder();
            return;
        }
        pintar(mensaje);
        mostrar();
        long ms = 3600L + Math.min(9000L, (mensaje.texto == null ? 0 : mensaje.texto.length()) * 70L);
        manejador.postDelayed(ocultar, ms);
    }

    private void pintar(Mensaje m) {
        String app = m.app == null || m.app.length() == 0 ? m.pkg : m.app;
        if (app == null || app.length() == 0) {
            app = "aviso";
        }
        if (m.grupo && m.conv != null && m.conv.length() > 0) {
            app = app + " · " + m.conv;
        }
        if (app.length() > 18) {
            app = app.substring(0, 18);
        }
        etiquetaApp.setText(app);

        String cabecera = m.titulo == null ? "" : m.titulo.trim();
        if (cabecera.length() == 0) {
            cabecera = m.conv != null ? m.conv : "";
        }
        titulo.setText(cabecera);
        titulo.setVisibility(cabecera.length() > 0 ? View.VISIBLE : View.GONE);

        String cuerpo = m.texto == null ? "" : m.texto.trim();
        if (cuerpo.length() == 0 && cabecera.length() > 0) {
            cuerpo = "";
        }
        texto.setText(cuerpo);
        texto.setVisibility(cuerpo.length() > 0 ? View.VISIBLE : View.GONE);

        String cuando = "";
        if (m.ts > 0) {
            cuando = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(m.ts));
        } else {
            cuando = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
        }
        hora.setText(cuando);
    }

    private void mostrar() {
        mostrando = true;
        if (cerrada) {
            return;
        }
        barra.setVisibility(View.VISIBLE);
        barra.animate().cancel();
        barra.animate().translationY(0f).alpha(1f).setDuration(240).start();
    }

    private void esconder() {
        mostrando = false;
        if (cerrada) {
            return;
        }
        barra.animate().cancel();
        barra.animate().translationY(-dp(90)).alpha(0f).setDuration(200)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        if (!mostrando && !cerrada) {
                            barra.setVisibility(View.GONE);
                        }
                    }
                }).start();
    }

    /** Quita la barra de la pantalla (al cerrar la actividad). */
    public void cerrar() {
        cerrada = true;
        manejador.removeCallbacksAndMessages(null);
        receptor.quitar(this);
        ViewGroup padre = (ViewGroup) barra.getParent();
        if (padre != null) {
            padre.removeView(barra);
        }
    }

    private int dp(int valor) {
        return Math.round(valor * actividad.getResources().getDisplayMetrics().density);
    }
}
