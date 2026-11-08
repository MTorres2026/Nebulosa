package com.nebulosa.ticker;

import android.app.PendingIntent;
import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

import com.nebulosa.ticker.core.ColaTicker;
import com.nebulosa.ticker.core.Mensaje;

/**
 * Gestiona la ventana superpuesta del ticker. Todo se ejecuta en el hilo principal.
 * La ventana solo existe mientras hay avisos en cola: al vaciarse se quita y no gasta nada.
 */
final class TickerOverlay {
    private static final String ETIQUETA = "NebulosaTicker";

    private final Context contexto;
    private final Ajustes ajustes;
    private final WindowManager ventana;
    private final Handler hilo = new Handler(Looper.getMainLooper());
    private final ColaTicker cola = new ColaTicker(12);

    private TickerView vista;
    private boolean agregada;
    private boolean mostrando;

    TickerOverlay(Context c, Ajustes ajustes) {
        this.contexto = c.getApplicationContext();
        this.ajustes = ajustes;
        this.ventana = (WindowManager) contexto.getSystemService(Context.WINDOW_SERVICE);
    }

    boolean puedeDibujar() {
        return Settings.canDrawOverlays(contexto);
    }

    /** Se puede llamar desde cualquier hilo. */
    void encolar(final Mensaje m, final PendingIntent abrir) {
        hilo.post(new Runnable() {
            @Override
            public void run() {
                if (!puedeDibujar()) {
                    return;
                }
                cola.anadir(m, abrir);
                if (!mostrando) {
                    siguiente();
                }
            }
        });
    }

    void limpiar() {
        hilo.post(new Runnable() {
            @Override
            public void run() {
                cola.vaciar();
                mostrando = false;
                quitarVista();
            }
        });
    }

    private void siguiente() {
        final ColaTicker.Item item = cola.siguiente();
        if (item == null) {
            mostrando = false;
            quitarVista();
            return;
        }
        mostrando = true;
        try {
            prepararVista(item);
        } catch (RuntimeException e) {
            // Sin permiso o ventana no disponible: se abandona la cola para no quedar en bucle
            Log.w(ETIQUETA, "No se pudo mostrar el aviso: " + e);
            cola.vaciar();
            mostrando = false;
            quitarVista();
            return;
        }
        vista.mostrar(item, new Runnable() {
            @Override
            public void run() {
                hilo.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        siguiente();
                    }
                }, 180);
            }
        });
    }

    private void prepararVista(final ColaTicker.Item item) {
        DisplayMetrics dm = contexto.getResources().getDisplayMetrics();
        float d = dm.density;
        EstiloTicker estilo = EstiloTicker.de(ajustes.estilo());
        if (vista == null) {
            vista = new TickerView(contexto);
        }
        vista.configurar(estilo, ajustes.tamTexto(), ajustes.opacidad(), ajustes.velocidad());
        int alto = Math.round(ajustes.alto() * d * (estilo == EstiloTicker.COCHE ? 1.2f : 1f));
        int ancho = dm.widthPixels - Math.round(24 * d);

        int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED;
        boolean tocable = ajustes.tocable() && item.etiqueta instanceof PendingIntent;
        if (!tocable) {
            flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        }
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                ancho, alto, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, flags, PixelFormat.TRANSLUCENT);
        lp.gravity = (ajustes.posicion() == 0 ? Gravity.TOP : Gravity.BOTTOM) | Gravity.CENTER_HORIZONTAL;
        lp.y = Math.round(ajustes.margen() * d);
        lp.setTitle("NebulosaTicker");

        if (tocable) {
            vista.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    try {
                        ((PendingIntent) item.etiqueta).send();
                    } catch (PendingIntent.CanceledException e) {
                        // la notificación ya no existe
                    }
                    cola.vaciar();
                    vista.detener();
                    mostrando = false;
                    quitarVista();
                }
            });
        } else {
            vista.setOnClickListener(null);
            vista.setClickable(false);
        }

        if (agregada) {
            ventana.updateViewLayout(vista, lp);
        } else {
            ventana.addView(vista, lp);
            agregada = true;
        }
    }

    private void quitarVista() {
        if (vista != null) {
            vista.detener();
        }
        if (agregada && vista != null) {
            try {
                ventana.removeView(vista);
            } catch (RuntimeException e) {
                // ya no estaba
            }
        }
        agregada = false;
    }
}
