package com.nebulosa.carlauncher;

import android.content.ComponentName;
import android.graphics.Bitmap;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.SystemClock;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import java.util.List;

/* JADX INFO: loaded from: classes.dex */
public class ServicioMusica extends NotificationListenerService {
    public static volatile long accionesDisponibles = 0;
    public static volatile boolean activo = false;
    public static volatile String artista = "";
    public static volatile Bitmap caratula = null;
    private static volatile MediaController controladorActual = null;
    public static volatile long duracionMs = 0;
    public static volatile boolean haySesion = false;
    private static volatile long marcaPosicion = 0;
    private static volatile long posicionBaseMs = 0;
    public static volatile boolean sonando = false;
    public static volatile String titulo = "";
    /* v148: qué app suena y qué apps de música hay activas (para la pantalla
       de Música: chips de reproductor y etiqueta "Desde ..."). */
    public static volatile String paquete = "";
    public static volatile java.util.List<String[]> appsMusica = new java.util.ArrayList<>();
    private static volatile java.util.HashMap<String, MediaController> controladores =
            new java.util.HashMap<>();
    private MediaController controlador;
    private MediaSessionManager sesiones;
    private final MediaController.Callback cambios = new MediaController.Callback() { // from class: com.nebulosa.carlauncher.ServicioMusica.1
        @Override // android.media.session.MediaController.Callback
        public void onMetadataChanged(MediaMetadata mediaMetadata) {
            ServicioMusica.this.aplicarMetadata(mediaMetadata);
        }

        @Override // android.media.session.MediaController.Callback
        public void onPlaybackStateChanged(PlaybackState playbackState) {
            ServicioMusica.this.aplicarEstado(playbackState);
        }

        @Override // android.media.session.MediaController.Callback
        public void onSessionDestroyed() {
            ServicioMusica.haySesion = false;
        }
    };
    private final MediaSessionManager.OnActiveSessionsChangedListener alCambiarSesiones = new MediaSessionManager.OnActiveSessionsChangedListener() { // from class: com.nebulosa.carlauncher.ServicioMusica.2
        @Override // android.media.session.MediaSessionManager.OnActiveSessionsChangedListener
        public final void onActiveSessionsChanged(List list) {
            ServicioMusica.this.m46lambda$new$0$comnebulosacarlauncherServicioMusica(list);
        }
    };

    @Override // android.service.notification.NotificationListenerService
    public void onNotificationPosted(StatusBarNotification statusBarNotification) {
    }

    @Override // android.service.notification.NotificationListenerService
    public void onNotificationRemoved(StatusBarNotification statusBarNotification) {
    }

    @Override // android.service.notification.NotificationListenerService
    public void onListenerConnected() {
        super.onListenerConnected();
        activo = true;
        try {
            this.sesiones = (MediaSessionManager) getSystemService("media_session");
            ComponentName componentName = new ComponentName(this, (Class<?>) ServicioMusica.class);
            m46lambda$new$0$comnebulosacarlauncherServicioMusica(this.sesiones.getActiveSessions(componentName));
            this.sesiones.addOnActiveSessionsChangedListener(this.alCambiarSesiones, componentName);
        } catch (Exception unused) {
        }
    }

    @Override // android.service.notification.NotificationListenerService
    public void onListenerDisconnected() {
        super.onListenerDisconnected();
        activo = false;
        haySesion = false;
        controladorActual = null;
        accionesDisponibles = 0L;
        try {
            MediaSessionManager mediaSessionManager = this.sesiones;
            if (mediaSessionManager != null) {
                mediaSessionManager.removeOnActiveSessionsChangedListener(this.alCambiarSesiones);
            }
            MediaController mediaController = this.controlador;
            if (mediaController != null) {
                mediaController.unregisterCallback(this.cambios);
            }
        } catch (Exception unused) {
        }
    }

    public void m46lambda$new$0$comnebulosacarlauncherServicioMusica(List<MediaController> list) {
        try {
            MediaController mediaController = this.controlador;
            if (mediaController != null) {
                mediaController.unregisterCallback(this.cambios);
            }
        } catch (Exception unused) {
        }
        /* v150: si hay un reproductor habitual elegido y tiene sesión, manda él
           aunque no sea el primero de la lista. */
        MediaController mediaController2 = null;
        try {
            String preferido = Tema.prefs(this).getString(Tema.K_APP_MUSICA, "");
            if (list != null && preferido != null && preferido.length() > 0) {
                for (int i = 0; i < list.size(); i++) {
                    MediaController posible = list.get(i);
                    if (posible != null && preferido.equals(posible.getPackageName())) {
                        mediaController2 = posible;
                        break;
                    }
                }
            }
        } catch (Throwable ignorado) {
        }
        if (mediaController2 == null) {
            mediaController2 = (list == null || list.isEmpty()) ? null : list.get(0);
        }
        this.controlador = mediaController2;
        controladorActual = mediaController2;
        haySesion = this.controlador != null;
        try {
            java.util.ArrayList<String[]> lista = new java.util.ArrayList<>();
            java.util.HashMap<String, MediaController> mapa = new java.util.HashMap<>();
            if (list != null) {
                for (int i = 0; i < list.size(); i++) {
                    MediaController control = (MediaController) list.get(i);
                    if (control == null || control.getPackageName() == null) {
                        continue;
                    }
                    String nombrePaquete = control.getPackageName();
                    mapa.put(nombrePaquete, control);
                    lista.add(new String[]{nombrePaquete, nombreDeApp(nombrePaquete)});
                }
            }
            appsMusica = lista;
            controladores = mapa;
            paquete = mediaController2 == null ? "" : String.valueOf(mediaController2.getPackageName());
        } catch (Throwable ignorado) {
        }
        MediaController mediaController3 = this.controlador;
        if (mediaController3 != null) {
            mediaController3.registerCallback(this.cambios);
            aplicarMetadata(this.controlador.getMetadata());
            aplicarEstado(this.controlador.getPlaybackState());
        } else {
            titulo = "";
            artista = "";
            caratula = null;
            sonando = false;
            accionesDisponibles = 0L;
        }
    }

    /* Nombre legible de la app (Spotify, YouTube Music…). */
    private String nombreDeApp(String nombrePaquete) {
        try {
            android.content.pm.PackageManager gestor = getPackageManager();
            android.content.pm.ApplicationInfo info = gestor.getApplicationInfo(nombrePaquete, 0);
            return String.valueOf(gestor.getApplicationLabel(info));
        } catch (Throwable ignorado) {
            return nombrePaquete;
        }
    }

    /** v148: pasa a controlar la sesión de una app concreta. */
    public static boolean controlar(String nombrePaquete) {
        try {
            if (nombrePaquete == null) {
                return false;
            }
            MediaController control = controladores.get(nombrePaquete);
            if (control == null) {
                return false;
            }
            controladorActual = control;
            haySesion = true;
            paquete = nombrePaquete;
            try {
                ServicioMusica.aplicarMetadata(control.getMetadata());
                ServicioMusica.aplicarEstado(control.getPlaybackState());
            } catch (Throwable ignorado) {
            }
            return true;
        } catch (Throwable ignorado) {
            return false;
        }
    }

    public static void aplicarMetadata(MediaMetadata mediaMetadata) {
        if (mediaMetadata == null) {
            return;
        }
        String string = mediaMetadata.getString("android.media.metadata.TITLE");
        if (string == null) {
            string = mediaMetadata.getString("android.media.metadata.DISPLAY_TITLE");
        }
        String string2 = mediaMetadata.getString("android.media.metadata.ARTIST");
        if (string2 == null) {
            string2 = mediaMetadata.getString("android.media.metadata.DISPLAY_SUBTITLE");
        }
        if (string == null) {
            string = "";
        }
        titulo = string;
        if (string2 == null) {
            string2 = "";
        }
        artista = string2;
        duracionMs = mediaMetadata.getLong("android.media.metadata.DURATION");
        Bitmap bitmap = mediaMetadata.getBitmap("android.media.metadata.ALBUM_ART");
        if (bitmap == null) {
            bitmap = mediaMetadata.getBitmap("android.media.metadata.ART");
        }
        if (bitmap == null) {
            bitmap = mediaMetadata.getBitmap("android.media.metadata.DISPLAY_ICON");
        }
        caratula = bitmap;
    }

    public static void aplicarEstado(PlaybackState playbackState) {
        if (playbackState == null) {
            return;
        }
        sonando = playbackState.getState() == 3;
        accionesDisponibles = playbackState.getActions();
        posicionBaseMs = playbackState.getPosition();
        marcaPosicion = playbackState.getLastPositionUpdateTime();
        if (marcaPosicion <= 0) {
            marcaPosicion = SystemClock.elapsedRealtime();
        }
    }

    public static boolean siguiente() {
        MediaController mediaController = controladorActual;
        if (mediaController == null) {
            return false;
        }
        try {
            mediaController.getTransportControls().skipToNext();
            return true;
        } catch (Exception unused) {
            return false;
        }
    }

    public static boolean anterior() {
        MediaController mediaController = controladorActual;
        if (mediaController == null) {
            return false;
        }
        try {
            mediaController.getTransportControls().skipToPrevious();
            return true;
        } catch (Exception unused) {
            return false;
        }
    }

    public static boolean reproducir() {
        MediaController mediaController = controladorActual;
        if (mediaController == null) {
            return false;
        }
        try {
            mediaController.getTransportControls().play();
            return true;
        } catch (Exception unused) {
            return false;
        }
    }

    public static boolean pausar() {
        MediaController mediaController = controladorActual;
        if (mediaController == null) {
            return false;
        }
        try {
            mediaController.getTransportControls().pause();
            return true;
        } catch (Exception unused) {
            return false;
        }
    }

    public static boolean alternarPlayPause() {
        return sonando ? pausar() : reproducir();
    }

    public static boolean puedeSiguiente() {
        return (controladorActual == null || (accionesDisponibles & 32) == 0) ? false : true;
    }

    public static boolean puedeAnterior() {
        return (controladorActual == null || (accionesDisponibles & 16) == 0) ? false : true;
    }

    public static long posicionActualMs() {
        if (!sonando) {
            return posicionBaseMs;
        }
        long jElapsedRealtime = posicionBaseMs + (SystemClock.elapsedRealtime() - marcaPosicion);
        if (duracionMs > 0 && jElapsedRealtime > duracionMs) {
            jElapsedRealtime = duracionMs;
        }
        return Math.max(0L, jElapsedRealtime);
    }
}
