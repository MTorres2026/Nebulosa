package com.nebulosa.carlauncher;

import android.content.Context;
import android.media.AudioManager;
import android.os.SystemClock;
import android.view.KeyEvent;

/* JADX INFO: loaded from: classes.dex */
public final class ControlMusica {
    private static int normalizar(int i) {
        if (i == 79 || i == 85) {
            return 85;
        }
        int i2 = 87;
        if (i != 87) {
            i2 = 88;
            if (i != 88) {
                i2 = 126;
                if (i != 126) {
                    i2 = 127;
                    if (i != 127) {
                        switch (i) {
                            case 272:
                            case 273:
                            case 274:
                            case 275:
                                break;
                            default:
                                return 0;
                        }
                    }
                }
            }
        }
        return i2;
    }

    private ControlMusica() {
    }

    public static boolean enviar(Context context, int i) {
        boolean zAlternarPlayPause;
        int iNormalizar = normalizar(i);
        if (iNormalizar == 0) {
            return false;
        }
        if (iNormalizar == 87) {
            zAlternarPlayPause = ServicioMusica.siguiente();
        } else if (iNormalizar == 88) {
            zAlternarPlayPause = ServicioMusica.anterior();
        } else if (iNormalizar == 126) {
            zAlternarPlayPause = ServicioMusica.reproducir();
        } else if (iNormalizar == 127) {
            zAlternarPlayPause = ServicioMusica.pausar();
        } else {
            zAlternarPlayPause = ServicioMusica.alternarPlayPause();
        }
        if (zAlternarPlayPause) {
            return true;
        }
        try {
            AudioManager audioManager = (AudioManager) context.getSystemService("audio");
            if (audioManager == null) {
                return false;
            }
            long jUptimeMillis = SystemClock.uptimeMillis();
            audioManager.dispatchMediaKeyEvent(new KeyEvent(jUptimeMillis, jUptimeMillis, 0, iNormalizar, 0));
            audioManager.dispatchMediaKeyEvent(new KeyEvent(jUptimeMillis, jUptimeMillis, 1, iNormalizar, 0));
            return true;
        } catch (Exception unused) {
            return false;
        }
    }

    public static boolean alPulsarTecla(Context context, KeyEvent keyEvent) {
        int iNormalizar;
        if (keyEvent == null || keyEvent.getAction() != 0 || keyEvent.getRepeatCount() != 0 || (iNormalizar = normalizar(keyEvent.getKeyCode())) == 0) {
            return false;
        }
        enviar(context, iNormalizar);
        return true;
    }
}
