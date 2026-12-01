package com.nebulosa.carlauncher;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Build;
import android.util.DisplayMetrics;
import java.lang.reflect.Method;
import java.util.List;

/* v90: «Nebulosa + GPS real a la derecha».

   Lo que pide el usuario es la app de siempre (Waze, Google Maps, Magic Earth…)
   en la mitad derecha, con el panel de instrucciones de Nebulosa a la izquierda.
   Eso NO se puede dibujar dentro de Nebulosa: hay que pedirle a Android una
   ventana dividida de verdad, con la app de mapas como ventana propia.

   Orden de intentos:
     1. Pantalla dividida nativa (ActivityOptions.setLaunchWindowingMode, API
        oculta: se llama por reflexión). El panel se abre en la mitad primaria
        (izquierda) y el GPS con FLAG_ACTIVITY_LAUNCH_ADJACENT en la otra.
     2. Ventanas libres (freeform) con setLaunchBounds: panel a la izquierda,
        GPS a la derecha.
     3. Si nada de lo anterior funciona, el panel avisa y ofrece abrir el GPS a
        pantalla completa o volver al mapa propio de Nebulosa (nunca se queda
        en negro ni en silencio). */
public final class SplitGps {

    public static final String EXTRA_SOLO_PANEL = "solo_panel";

    /* android.app.WindowConfiguration.WINDOWING_MODE_* (API oculta). */
    private static final int VENTANA_DIVIDIDA_PRIMARIA = 3;
    private static final int VENTANA_DIVIDIDA_SECUNDARIA = 4;

    private static final String[] PAQUETES_GPS = {
            "com.google.android.apps.maps",
            "com.Waze",
            "com.generalmagic.magicearth",
            "net.osmand.plus",
            "net.osmand",
            "com.sygic.aura"
    };

    private SplitGps() {
    }

    /* Panel de instrucciones: estrecho, sin mapa propio (el mapa es el GPS). */
    static Intent intentPanel(Context context) {
        Intent intent = new Intent(context, NavegacionGeneralActivity.class);
        intent.putExtra(EXTRA_SOLO_PANEL, true);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return intent;
    }

    /* App de GPS real: la elegida en Ajustes, o la primera de las conocidas. */
    static Intent intentGps(Context context) {
        String preferida = "";
        try {
            preferida = Tema.prefs(context).getString(Tema.K_APP_NAV, "");
        } catch (Throwable unused) {
        }
        if (preferida != null && !preferida.trim().isEmpty()) {
            Intent intent = intentDePaquete(context, preferida.trim());
            if (intent != null) {
                return intent;
            }
        }
        for (String paquete : PAQUETES_GPS) {
            Intent intent = intentDePaquete(context, paquete);
            if (intent != null) {
                return intent;
            }
        }
        try {
            Intent geo = new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q="));
            geo.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            return geo;
        } catch (Throwable unused) {
            return null;
        }
    }

    static boolean estaInstalado(Context context, String paquete) {
        if (paquete == null || paquete.trim().isEmpty()) {
            return false;
        }
        try {
            context.getPackageManager().getApplicationInfo(paquete, 0);
            return true;
        } catch (Throwable unused) {
            return false;
        }
    }

    static Intent intentDePaquete(Context context, String paquete) {
        if (paquete == null || paquete.trim().isEmpty()) {
            return null;
        }
        PackageManager pm = context.getPackageManager();
        try {
            Intent lanzar = pm.getLaunchIntentForPackage(paquete);
            if (lanzar != null) {
                return lanzar;
            }
        } catch (Throwable unused) {
        }
        try {
            Intent buscar = new Intent(Intent.ACTION_MAIN);
            buscar.addCategory(Intent.CATEGORY_LAUNCHER);
            buscar.setPackage(paquete);
            List<ResolveInfo> lista = pm.queryIntentActivities(buscar, 0);
            if (lista == null) {
                return null;
            }
            for (ResolveInfo info : lista) {
                if (info.activityInfo != null && info.activityInfo.enabled && info.activityInfo.exported) {
                    Intent intent = new Intent(Intent.ACTION_MAIN);
                    intent.addCategory(Intent.CATEGORY_LAUNCHER);
                    intent.setClassName(paquete, info.activityInfo.name);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    return intent;
                }
            }
        } catch (Throwable unused2) {
        }
        return null;
    }

    static String nombreGps(Context context) {
        Intent intent = intentGps(context);
        if (intent == null || intent.getPackage() == null) {
            return "GPS";
        }
        try {
            PackageManager pm = context.getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(intent.getPackage(), 0)).toString();
        } catch (Throwable unused) {
            return intent.getPackage();
        }
    }

    /* 1 + 2: intenta abrir el panel en la mitad izquierda de la pantalla. */
    static boolean abrirPanelDividido(Activity actividad) {
        /* v96: si la pantalla es estrecha (un teléfono, sobre todo en vertical)
           partirla deja una franja de 3 dedos y el sistema acaba girando la
           vista. En ese caso no se intenta: se usa el panel flotante, que
           funciona en cualquier orientación. En la pantalla del coche (ancha)
           se sigue probando la pantalla dividida de verdad. */
        try {
            android.util.DisplayMetrics dm = actividad.getResources().getDisplayMetrics();
            float anchoDp = dm.widthPixels / dm.density;
            if (anchoDp < 560.0f) {
                return false;
            }
        } catch (Throwable unused) {
        }
        Intent panel = intentPanel(actividad);
        if (arrancarConModo(actividad, panel, VENTANA_DIVIDIDA_PRIMARIA)) {
            return true;
        }
        try {
            ActivityOptions opciones = ActivityOptions.makeBasic();
            opciones.setLaunchBounds(mitad(actividad, true));
            actividad.startActivity(panel, opciones.toBundle());
            return true;
        } catch (Throwable unused) {
            return false;
        }
    }

    /* 1 + 2: abre la app de GPS real en la otra mitad. */
    static boolean abrirGpsAlLado(Activity actividad) {
        Intent gps = intentGps(actividad);
        if (gps == null) {
            return false;
        }
        gps.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT
                | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
        if (arrancarConModo(actividad, gps, VENTANA_DIVIDIDA_SECUNDARIA)) {
            return true;
        }
        try {
            ActivityOptions opciones = ActivityOptions.makeBasic();
            if (Build.VERSION.SDK_INT >= 24) {
                opciones.setLaunchBounds(mitad(actividad, false));
            }
            actividad.startActivity(gps, opciones.toBundle());
            return true;
        } catch (Throwable unused) {
        }
        try {
            actividad.startActivity(gps);
            return true;
        } catch (Throwable unused2) {
            return false;
        }
    }

    /* ActivityOptions.setLaunchWindowingMode es API oculta: se llama por
       reflexión y, si el equipo no la deja, se devuelve false sin romper nada. */
    private static boolean arrancarConModo(Activity actividad, Intent intent, int modo) {
        try {
            ActivityOptions opciones = ActivityOptions.makeBasic();
            Method metodo = ActivityOptions.class.getMethod("setLaunchWindowingMode", int.class);
            metodo.invoke(opciones, modo);
            actividad.startActivity(intent, opciones.toBundle());
            return true;
        } catch (Throwable unused) {
            return false;
        }
    }

    private static Rect mitad(Activity actividad, boolean izquierda) {
        Rect rect = new Rect();
        try {
            DisplayMetrics metricas = actividad.getResources().getDisplayMetrics();
            int ancho = metricas.widthPixels;
            int alto = metricas.heightPixels;
            int corte = (int) (ancho * 0.42f);
            if (izquierda) {
                rect.set(0, 0, corte, alto);
            } else {
                rect.set(corte, 0, ancho, alto);
            }
        } catch (Throwable unused) {
            rect.set(0, 0, 0, 0);
        }
        return rect;
    }
}
