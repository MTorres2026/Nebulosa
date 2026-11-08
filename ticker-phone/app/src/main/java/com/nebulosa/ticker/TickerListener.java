package com.nebulosa.ticker;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Parcelable;
import android.os.PowerManager;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;

import com.nebulosa.ticker.core.Filtro;
import com.nebulosa.ticker.core.Horario;
import com.nebulosa.ticker.core.Mensaje;
import com.nebulosa.ticker.core.ServidorTicker;

import java.io.IOException;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

/**
 * Lee las notificaciones del móvil, las filtra, las enseña en el ticker y las reenvía a Nebulosa.
 * El propio servidor de Nebulosa vive aquí: mientras el acceso a notificaciones esté activo, el sistema
 * mantiene este servicio vivo.
 */
public class TickerListener extends NotificationListenerService {
    private static final String ETIQUETA = "NebulosaTicker";

    static volatile TickerListener instancia;
    static volatile String estadoServidor = "Detenido";
    static volatile boolean clienteConectado;
    static volatile String clienteNombre = "";

    private Ajustes ajustes;
    private TickerOverlay overlay;
    private Filtro filtro;
    private HistorialStore historial;
    private ServidorTicker servidor;
    private final Map<String, String> etiquetas = new HashMap<String, String>();

    @Override
    public void onCreate() {
        super.onCreate();
        ajustes = new Ajustes(this);
        overlay = new TickerOverlay(this, ajustes);
        filtro = new Filtro(getPackageName());
        historial = new HistorialStore(this);
        instancia = this;
        arrancarServidor();
    }

    @Override
    public void onListenerConnected() {
        arrancarServidor();
    }

    @Override
    public void onListenerDisconnected() {
        try {
            NotificationListenerService.requestRebind(new ComponentName(this, TickerListener.class));
        } catch (RuntimeException e) {
            Log.w(ETIQUETA, "No se pudo pedir el reenganche: " + e);
        }
    }

    @Override
    public void onDestroy() {
        instancia = null;
        pararServidor();
        if (overlay != null) {
            overlay.limpiar();
        }
        super.onDestroy();
    }

    // ------------------------------------------------------------ servidor

    private synchronized void arrancarServidor() {
        if (servidor != null || !ajustes.reenviar()) {
            if (!ajustes.reenviar()) {
                estadoServidor = "Reenvío a Nebulosa desactivado";
            }
            return;
        }
        ServidorTicker nuevo = new ServidorTicker(ajustes.puerto(), ajustes.codigo(),
                android.os.Build.MODEL, new ServidorTicker.Oyente() {
            @Override
            public void estado(String texto) {
                estadoServidor = texto;
            }

            @Override
            public void cliente(boolean conectado, String detalle) {
                clienteConectado = conectado;
                clienteNombre = conectado ? detalle : "";
            }
        });
        try {
            nuevo.iniciar();
            servidor = nuevo;
        } catch (IOException e) {
            estadoServidor = "No se pudo abrir el puerto " + ajustes.puerto() + ": " + e.getMessage();
            Log.w(ETIQUETA, estadoServidor);
        }
    }

    private synchronized void pararServidor() {
        if (servidor != null) {
            servidor.parar();
            servidor = null;
        }
        clienteConectado = false;
        estadoServidor = "Detenido";
    }

    /** Lo llama la pantalla de ajustes tras cambiar el código o el interruptor de reenvío. */
    static void reiniciarServidor() {
        TickerListener t = instancia;
        if (t != null) {
            t.pararServidor();
            t.arrancarServidor();
        }
    }

    /** Envía un aviso de prueba a Nebulosa. Devuelve false si el servicio no está activo. */
    static boolean enviarPrueba(Mensaje m) {
        TickerListener t = instancia;
        if (t == null || t.servidor == null) {
            return false;
        }
        t.servidor.publicar(m);
        return true;
    }

    // ------------------------------------------------------- notificaciones

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        try {
            procesar(sbn);
        } catch (RuntimeException e) {
            // Una notificación rara nunca debe tumbar el servicio
            Log.w(ETIQUETA, "Notificación ignorada por error: " + e);
        }
    }

    private void procesar(StatusBarNotification sbn) {
        if (sbn == null || sbn.getNotification() == null) {
            return;
        }
        Notification n = sbn.getNotification();
        Bundle ex = n.extras != null ? n.extras : new Bundle();

        Filtro.Entrada e = new Filtro.Entrada();
        e.paquete = sbn.getPackageName();
        e.app = etiqueta(e.paquete);
        e.enCurso = (n.flags & Notification.FLAG_ONGOING_EVENT) != 0
                || (n.flags & Notification.FLAG_FOREGROUND_SERVICE) != 0;
        e.resumenGrupo = (n.flags & Notification.FLAG_GROUP_SUMMARY) != 0;
        e.categoria = n.category;
        e.ts = sbn.getPostTime();
        e.titulo = cadena(ex.getCharSequence(Notification.EXTRA_TITLE));
        e.texto = cadena(ex.getCharSequence(Notification.EXTRA_TEXT));
        String convTitulo = cadena(ex.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE));
        e.conversacion = convTitulo;
        e.grupoConversacion = ex.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION, false);

        // Notificaciones tipo mensajería: el último mensaje manda
        Parcelable[] msgs = ex.getParcelableArray(Notification.EXTRA_MESSAGES);
        if (msgs != null && msgs.length > 0 && msgs[msgs.length - 1] instanceof Bundle) {
            Bundle ultimo = (Bundle) msgs[msgs.length - 1];
            String t = cadena(ultimo.getCharSequence("text"));
            if (t.length() > 0) {
                e.texto = t;
            }
        }
        if (e.texto.length() == 0) {
            e.texto = cadena(ex.getCharSequence(Notification.EXTRA_BIG_TEXT));
        }
        if (e.texto.length() == 0) {
            CharSequence[] lineas = ex.getCharSequenceArray(Notification.EXTRA_TEXT_LINES);
            if (lineas != null && lineas.length > 0) {
                e.texto = cadena(lineas[lineas.length - 1]);
            }
        }
        if (e.titulo.length() == 0) {
            e.titulo = convTitulo;
        }

        Mensaje m = filtro.evaluar(e, ajustes, System.currentTimeMillis());
        if (m == null) {
            return;
        }
        historial.anadir(m);
        ServidorTicker s;
        synchronized (this) {
            s = servidor;
        }
        if (s != null && ajustes.reenviar()) {
            s.publicar(m);
        }
        if (mostrarEnElMovil()) {
            overlay.encolar(m, n.contentIntent);
        }
    }

    private boolean mostrarEnElMovil() {
        if (!ajustes.activo() || ajustes.pausa()) {
            return false;
        }
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        if (pm != null && !pm.isInteractive()) {
            return false;
        }
        Calendar c = Calendar.getInstance();
        int ahora = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
        if (Horario.enSilencio(ajustes.silencioActivo(), ajustes.silencioDesde(), ajustes.silencioHasta(), ahora)) {
            return false;
        }
        if (ajustes.respetarNoMolestar()) {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                int f = nm.getCurrentInterruptionFilter();
                if (f != NotificationManager.INTERRUPTION_FILTER_ALL && f != NotificationManager.INTERRUPTION_FILTER_UNKNOWN) {
                    return false;
                }
            }
        }
        return true;
    }

    private String etiqueta(String paquete) {
        String r = etiquetas.get(paquete);
        if (r != null) {
            return r;
        }
        try {
            PackageManager pm = getPackageManager();
            r = String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(paquete, 0)));
        } catch (PackageManager.NameNotFoundException | RuntimeException ex) {
            int i = paquete.lastIndexOf('.');
            r = i >= 0 ? paquete.substring(i + 1) : paquete;
        }
        etiquetas.put(paquete, r);
        return r;
    }

    private static String cadena(CharSequence c) {
        return c == null ? "" : c.toString();
    }
}
