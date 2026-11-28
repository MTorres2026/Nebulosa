package com.nebulosa.carlauncher;

import android.app.Activity;
import android.app.ActivityOptions;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.util.DisplayMetrics;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/* v101: pares de apps creados por la propia Nebulosa.

   La app Split de terceros no siempre deja crear pares nuevos desde fuera
   (ni expone su pantalla de configuración, o su lista no abre nada). Aquí el
   par se guarda en Nebulosa —dos paquetes— y se lanza con las dos mitades de
   Android mediante `setLaunchBounds` + `FLAG_ACTIVITY_LAUNCH_ADJACENT`. */
public final class ParesNebulosa {
    static final String K = "split_pares_nebulosa";

    static final class Par {
        String nombre = "";
        String a = "";
        String b = "";

        String clave() {
            return this.a + "|" + this.b;
        }
    }

    private ParesNebulosa() {
    }

    static List<Par> leer(Context context) {
        ArrayList<Par> lista = new ArrayList<Par>();
        try {
            String texto = Tema.prefs(context).getString(K, "");
            if (texto == null || texto.isEmpty()) {
                return lista;
            }
            JSONArray array = new JSONArray(texto);
            for (int i = 0; i < array.length(); i++) {
                JSONObject objeto = array.optJSONObject(i);
                if (objeto == null) {
                    continue;
                }
                Par par = new Par();
                par.nombre = objeto.optString("n", "");
                par.a = objeto.optString("a", "");
                par.b = objeto.optString("b", "");
                if (!par.a.isEmpty() && !par.b.isEmpty()) {
                    lista.add(par);
                }
            }
        } catch (Throwable unused) {
        }
        return lista;
    }

    private static void guardar(Context context, List<Par> pares) {
        try {
            JSONArray array = new JSONArray();
            for (Par par : pares) {
                JSONObject objeto = new JSONObject();
                objeto.put("n", par.nombre);
                objeto.put("a", par.a);
                objeto.put("b", par.b);
                array.put(objeto);
            }
            Tema.prefs(context).edit().putString(K, array.toString()).apply();
        } catch (Throwable unused) {
        }
    }

    static void anadir(Context context, String nombre, String paqueteA, String paqueteB) {
        List<Par> pares = leer(context);
        for (Par par : pares) {
            if (par.a.equals(paqueteA) && par.b.equals(paqueteB)) {
                par.nombre = nombre;
                guardar(context, pares);
                return;
            }
        }
        Par nuevo = new Par();
        nuevo.nombre = nombre;
        nuevo.a = paqueteA;
        nuevo.b = paqueteB;
        pares.add(nuevo);
        guardar(context, pares);
    }

    static void borrar(Context context, Par par) {
        List<Par> pares = leer(context);
        for (int i = pares.size() - 1; i >= 0; i--) {
            if (pares.get(i).clave().equals(par.clave())) {
                pares.remove(i);
            }
        }
        guardar(context, pares);
    }

    static Drawable iconoDe(Context context, Par par) {
        try {
            return context.getPackageManager().getApplicationIcon(par.a);
        } catch (Throwable unused) {
            return null;
        }
    }

    private static Rect mitad(Activity activity, boolean izquierda) {
        DisplayMetrics metricas = new DisplayMetrics();
        try {
            activity.getWindowManager().getDefaultDisplay().getRealMetrics(metricas);
        } catch (Throwable unused) {
            metricas = activity.getResources().getDisplayMetrics();
        }
        int ancho = metricas.widthPixels;
        int alto = metricas.heightPixels;
        int corte = ancho / 2;
        return izquierda ? new Rect(0, 0, corte, alto) : new Rect(corte, 0, ancho, alto);
    }

    /* Lanza el par: mitad izquierda / mitad derecha. Si el equipo no admite
       ventanas, se abre la primera app y luego la segunda (queda la de arriba). */
    static boolean lanzar(Activity activity, Par par) {
        if (par == null || activity == null) {
            return false;
        }
        PackageManager pm = activity.getPackageManager();
        Intent primera = null;
        Intent segunda = null;
        try {
            primera = pm.getLaunchIntentForPackage(par.a);
        } catch (Throwable unused) {
        }
        try {
            segunda = pm.getLaunchIntentForPackage(par.b);
        } catch (Throwable unused) {
        }
        if (primera == null && segunda == null) {
            Toast.makeText(activity, "Las apps de este par ya no están instaladas", 1).show();
            return false;
        }
        if (primera == null) {
            activity.startActivity(segunda);
            return true;
        }
        if (segunda == null) {
            activity.startActivity(primera);
            return true;
        }
        if (Build.VERSION.SDK_INT >= 24) {
            try {
                primera.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ActivityOptions opcionesA = ActivityOptions.makeBasic();
                opcionesA.setLaunchBounds(mitad(activity, true));
                activity.startActivity(primera, opcionesA.toBundle());

                Intent derecha = new Intent(segunda);
                derecha.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_MULTIPLE_TASK
                        | Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT);
                ActivityOptions opcionesB = ActivityOptions.makeBasic();
                opcionesB.setLaunchBounds(mitad(activity, false));
                activity.startActivity(derecha, opcionesB.toBundle());
                return true;
            } catch (Throwable unused) {
            }
        }
        try {
            activity.startActivity(primera);
            Intent segundaSuelta = new Intent(segunda);
            segundaSuelta.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
            activity.startActivity(segundaSuelta);
            return true;
        } catch (Throwable unused) {
            Toast.makeText(activity, "No se pudo abrir el par", 1).show();
            return false;
        }
    }

    /* Lista de apps que se pueden abrir, para elegir la mitad izquierda y la
       derecha. Orden alfabético y sin Nebulosa. */
    static List<String[]> appsLanzables(Activity activity) {
        LinkedHashMap<String, String> mapa = new LinkedHashMap<String, String>();
        PackageManager pm = activity.getPackageManager();
        try {
            Intent intent = new Intent("android.intent.action.MAIN");
            intent.addCategory("android.intent.category.LAUNCHER");
            List<ResolveInfo> lista = pm.queryIntentActivities(intent, 131072);
            if (lista != null) {
                for (ResolveInfo info : lista) {
                    if (info == null || info.activityInfo == null || info.activityInfo.packageName == null) {
                        continue;
                    }
                    String paquete = info.activityInfo.packageName;
                    if (paquete.equals(activity.getPackageName()) || mapa.containsKey(paquete)) {
                        continue;
                    }
                    CharSequence etiqueta = info.loadLabel(pm);
                    mapa.put(paquete, etiqueta == null ? paquete : etiqueta.toString());
                }
            }
        } catch (Throwable unused) {
        }
        ArrayList<Map.Entry<String, String>> entradas = new ArrayList<Map.Entry<String, String>>(mapa.entrySet());
        Collections.sort(entradas, new Comparator<Map.Entry<String, String>>() {
            @Override
            public int compare(Map.Entry<String, String> uno, Map.Entry<String, String> dos) {
                return uno.getValue().toLowerCase().compareTo(dos.getValue().toLowerCase());
            }
        });
        ArrayList<String[]> salida = new ArrayList<String[]>();
        for (Map.Entry<String, String> entrada : entradas) {
            salida.add(new String[]{entrada.getKey(), entrada.getValue()});
        }
        return salida;
    }

    /* Crea un par preguntando las dos apps. `alCrear` refresca la pantalla. */
    static void crear(Activity activity, final Runnable alCrear) {
        final List<String[]> apps = appsLanzables(activity);
        if (apps.size() < 2) {
            Toast.makeText(activity, "Hacen falta al menos dos apps instaladas", 1).show();
            return;
        }
        final String[] etiquetas = new String[apps.size()];
        for (int i = 0; i < apps.size(); i++) {
            etiquetas[i] = apps.get(i)[1];
        }
        new AlertDialog.Builder(activity)
                .setTitle("1 · App de la izquierda")
                .setItems(etiquetas, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, final int izquierda) {
                        new AlertDialog.Builder(activity)
                                .setTitle("2 · App de la derecha")
                                .setItems(etiquetas, new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface dialogInterface2, int derecha) {
                                        if (derecha == izquierda) {
                                            Toast.makeText(activity, "Elige dos apps distintas", 1).show();
                                            return;
                                        }
                                        String nombre = etiquetas[izquierda] + " + " + etiquetas[derecha];
                                        anadir(activity, nombre, apps.get(izquierda)[0], apps.get(derecha)[0]);
                                        Toast.makeText(activity, "Par guardado: " + nombre, 0).show();
                                        if (alCrear != null) {
                                            alCrear.run();
                                        }
                                    }
                                })
                                .setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null)
                                .show();
                    }
                })
                .setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null)
                .show();
    }
}
