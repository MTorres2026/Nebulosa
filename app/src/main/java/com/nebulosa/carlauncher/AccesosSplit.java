package com.nebulosa.carlauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.role.RoleManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentSender;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.LauncherApps;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.pm.ShortcutInfo;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Process;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/* JADX INFO: loaded from: classes.dex */
public final class AccesosSplit {
    private static final String K_FIJADOS = "split_accesos_fijados";
    private static final String K_FUENTE = "split_paquete_fuente";
    private static final String K_OCULTOS = "split_accesos_ocultos";
    static final String[] PAQUETES_CONOCIDOS = {"com.ryodev.splitscreen", "com.deehem.splitz", "com.fb.splitscreenlauncher"};
    static final int REQ_CONFIGURAR_SPLIT = 7415;
    private static final String SEP = "\u0001";

    public static List entradasDock3731(Context context) {
        try {
            List<Entrada> listEntradas = entradas(context, paqueteFuente(context));
            return (listEntradas == null || listEntradas.size() <= 0) ? entradasPrincipal3718(context) : listEntradas;
        } catch (Throwable th) {
            return entradasPrincipal3718(context);
        }
    }

    public static List entradasPrincipal3718(Context context) {
        try {
            return leerFijados(context);
        } catch (Throwable th) {
            return new ArrayList();
        }
    }

    static final class Entrada {
        ShortcutInfo info;
        String paquete = "";
        String id = "";
        String etiqueta = "";

        Entrada() {
        }
    }

    private AccesosSplit() {
    }

    static String etiqueta(ShortcutInfo shortcutInfo) {
        if (shortcutInfo == null) {
            return "Acceso";
        }
        CharSequence shortLabel = shortcutInfo.getShortLabel();
        if (shortLabel != null && !shortLabel.toString().trim().isEmpty()) {
            return shortLabel.toString();
        }
        CharSequence longLabel = shortcutInfo.getLongLabel();
        return (longLabel == null || longLabel.toString().trim().isEmpty()) ? shortcutInfo.getId() : longLabel.toString();
    }

    static void guardarFijado(Context context, ShortcutInfo shortcutInfo) {
        if (shortcutInfo == null) {
            return;
        }
        Entrada entrada = new Entrada();
        entrada.paquete = shortcutInfo.getPackage();
        entrada.id = shortcutInfo.getId();
        entrada.etiqueta = etiqueta(shortcutInfo);
        entrada.info = shortcutInfo;
        List<Entrada> listLeerFijados = leerFijados(context);
        String strClave = clave(entrada.paquete, entrada.id);
        for (int size = listLeerFijados.size() - 1; size >= 0; size--) {
            Entrada entrada2 = listLeerFijados.get(size);
            if (clave(entrada2.paquete, entrada2.id).equals(strClave)) {
                listLeerFijados.remove(size);
            }
        }
        listLeerFijados.add(entrada);
        guardarFijados(context, listLeerFijados);
        Tema.prefs(context).edit().putString(K_FUENTE, entrada.paquete).apply();
        desocultar(context, entrada);
    }

    static String paqueteFuente(Context context) {
        String string = Tema.prefs(context).getString(K_FUENTE, "");
        if (string != null && !string.isEmpty() && estaInstalado(context, string)) {
            return string;
        }
        for (String str : PAQUETES_CONOCIDOS) {
            if (estaInstalado(context, str)) {
                return str;
            }
        }
        if (string != null && !string.isEmpty()) {
            return string;
        }
        for (Entrada entrada : leerFijados(context)) {
            if (!entrada.paquete.isEmpty()) {
                return entrada.paquete;
            }
        }
        return "";
    }

    static boolean esPaqueteRelevante(Context context, String str) {
        if (str == null || str.isEmpty()) {
            return false;
        }
        String strPaqueteFuente = paqueteFuente(context);
        if (strPaqueteFuente.isEmpty()) {
            return indiceConocida(str) < 100;
        }
        return strPaqueteFuente.equals(str);
    }

    static boolean esPaqueteRelevante(Context context, String[] strArr) {
        if (strArr == null) {
            return false;
        }
        for (String str : strArr) {
            if (esPaqueteRelevante(context, str)) {
                return true;
            }
        }
        return false;
    }

    static boolean estaInstalado(Context context, String str) {
        if (str != null && !str.isEmpty()) {
            try {
                context.getPackageManager().getApplicationInfo(str, 0);
                return true;
            } catch (Exception unused) {
            }
        }
        return false;
    }

    static String nombreApp(Context context, String str) {
        if (str == null || str.isEmpty()) {
            return "";
        }
        try {
            PackageManager packageManager = context.getPackageManager();
            return packageManager.getApplicationLabel(packageManager.getApplicationInfo(str, 0)).toString();
        } catch (Exception unused) {
            return str;
        }
    }

    static String paqueteHomeResuelto(Context context) {
        try {
            Intent intent = new Intent("android.intent.action.MAIN");
            intent.addCategory("android.intent.category.HOME");
            ResolveInfo resolveInfoResolveActivity = context.getPackageManager().resolveActivity(intent, 65536);
            if (resolveInfoResolveActivity != null && resolveInfoResolveActivity.activityInfo != null && resolveInfoResolveActivity.activityInfo.packageName != null && !"android".equals(resolveInfoResolveActivity.activityInfo.packageName)) {
                return resolveInfoResolveActivity.activityInfo.packageName;
            }
            return "";
        } catch (Exception unused) {
            return "";
        }
    }

    static Boolean rolHomeNebulosa(Context context) {
        if (Build.VERSION.SDK_INT < 29) {
            return null;
        }
        return rolHomeNebulosaApi29(context);
    }

    private static Boolean rolHomeNebulosaApi29(Context context) {
        try {
            Object systemService = context.getSystemService("role");
            if (!(systemService instanceof RoleManager)) {
                return null;
            }
            RoleManager roleManager = (RoleManager) systemService;
            if (roleManager.isRoleAvailable("android.app.role.HOME")) {
                return Boolean.valueOf(roleManager.isRoleHeld("android.app.role.HOME"));
            }
        } catch (Exception unused) {
        }
        return null;
    }

    static boolean nebulosaConstaComoHome(Context context) {
        return Boolean.TRUE.equals(rolHomeNebulosa(context)) || context.getPackageName().equals(paqueteHomeResuelto(context));
    }

    static void pedirNebulosaComoHome(Activity activity) {
        Boolean boolRolHomeNebulosa;
        if (Build.VERSION.SDK_INT < 29 || (boolRolHomeNebulosa = rolHomeNebulosa(activity)) == null || boolRolHomeNebulosa.booleanValue() || !pedirRolHomeApi29(activity)) {
            try {
                try {
                    Intent intent = new Intent("android.settings.HOME_SETTINGS");
                    intent.addFlags(268435456);
                    activity.startActivity(intent);
                } catch (Exception unused) {
                    Intent intent2 = new Intent("android.settings.MANAGE_DEFAULT_APPS_SETTINGS");
                    intent2.addFlags(268435456);
                    activity.startActivity(intent2);
                }
            } catch (Exception unused2) {
                Toast.makeText(activity, "Abre Ajustes → Aplicaciones → Aplicaciones predeterminadas → Pantalla de inicio y elige Nebulosa", 1).show();
            }
        }
    }

    private static boolean pedirRolHomeApi29(Activity activity) {
        Intent intentCreateRequestRoleIntent;
        try {
            Object systemService = activity.getSystemService("role");
            if (!(systemService instanceof RoleManager)) {
                return false;
            }
            RoleManager roleManager = (RoleManager) systemService;
            if (roleManager.isRoleAvailable("android.app.role.HOME") && !roleManager.isRoleHeld("android.app.role.HOME") && (intentCreateRequestRoleIntent = roleManager.createRequestRoleIntent("android.app.role.HOME")) != null) {
                activity.startActivity(intentCreateRequestRoleIntent);
                return true;
            }
        } catch (Exception unused) {
        }
        return false;
    }

    /* v100: icono de un acceso para los diálogos de Split. */
    static Drawable iconoEntrada(Context context, Entrada entrada) {
        try {
            return icono(context, entrada);
        } catch (Throwable unused) {
            return null;
        }
    }

    public static void rellenarTarjeta(final Activity activity, LinearLayout linearLayout, int i, int i2, final Runnable runnable) {
        if (Build.VERSION.SDK_INT < 25) {
            anadirTexto(activity, linearLayout, "La pantalla dividida necesita Android 7.1 o superior.", i2, 12.5f);
            return;
        }
        final String strPaqueteFuente = paqueteFuente(activity);
        final List<Entrada> listEntradas = entradas(activity, strPaqueteFuente);
        boolean zEstaInstalado = estaInstalado(activity, strPaqueteFuente);
        boolean zTienePermisoAnfitrion = tienePermisoAnfitrion(activity);
        String strPaqueteHomeResuelto = paqueteHomeResuelto(activity);
        boolean zNebulosaConstaComoHome = nebulosaConstaComoHome(activity);
        StringBuilder sb = new StringBuilder();
        if (strPaqueteFuente.isEmpty()) {
            sb.append("Elige la app que crea tus pares de pantalla dividida.");
        } else {
            sb.append("App Split: ").append(nombreApp(activity, strPaqueteFuente));
            if (!zEstaInstalado) {
                sb.append(" · no está instalada");
            }
            sb.append("\nPaquete: ").append(strPaqueteFuente);
        }
        sb.append("\nInicio Android: ");
        if (zNebulosaConstaComoHome) {
            sb.append("Nebulosa");
        } else if (!strPaqueteHomeResuelto.isEmpty()) {
            sb.append(nombreApp(activity, strPaqueteHomeResuelto)).append(" (").append(strPaqueteHomeResuelto).append(")");
        } else {
            sb.append("no resuelto");
        }
        sb.append(" · permiso de accesos: ").append(zTienePermisoAnfitrion ? "sí" : "no");
        if (!zTienePermisoAnfitrion) {
            if (zNebulosaConstaComoHome) {
                sb.append("\nNebulosa es HOME, pero Carlinkit aún no la reconoce. Pulsa «Revisar inicio».");
            } else if (!strPaqueteHomeResuelto.isEmpty()) {
                sb.append("\nLas peticiones van al HOME actual, no a Nebulosa.");
            } else {
                sb.append("\nPon Nebulosa como inicio de Android para recibirlas.");
            }
        }
        anadirTexto(activity, linearLayout, sb.toString(), i2, 12.5f);
        int i3 = -2;
        if (listEntradas.isEmpty()) {
            anadirTexto(activity, linearLayout, "Sin pares todavía. Pulsa «+ Crear par», guarda en " + (strPaqueteFuente.isEmpty() ? "la app Split" : nombreApp(activity, strPaqueteFuente)) + ". Al volver aparecerá aquí.", i, 13.0f);
        } else {
            LinearLayout linearLayout2 = new LinearLayout(activity);
            linearLayout2.setOrientation(1);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
            layoutParams.topMargin = dp(activity, 6);
            linearLayout2.setLayoutParams(layoutParams);
            linearLayout.addView(linearLayout2);
            int i4 = 0;
            while (i4 < listEntradas.size()) {
                LinearLayout linearLayout3 = new LinearLayout(activity);
                linearLayout3.setOrientation(0);
                linearLayout3.setLayoutParams(new LinearLayout.LayoutParams(-1, i3));
                linearLayout2.addView(linearLayout3);
                for (int i5 = 0; i5 < 3; i5++) {
                    int i6 = i4 + i5;
                    if (i6 >= listEntradas.size()) {
                        View view = new View(activity);
                        view.setLayoutParams(paramsCelda(activity));
                        view.setVisibility(4);
                        linearLayout3.addView(view);
                    } else {
                        linearLayout3.addView(crearCelda(activity, listEntradas.get(i6), i, runnable));
                    }
                }
                i4 += 3;
                i3 = -2;
            }
        }
        LinearLayout linearLayout4 = new LinearLayout(activity);
        linearLayout4.setOrientation(0);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = dp(activity, 8);
        linearLayout4.setLayoutParams(layoutParams2);
        linearLayout.addView(linearLayout4);
        Button buttonCrearBoton = crearBoton(activity, "+ Crear par");
        buttonCrearBoton.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.AccesosSplit.1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                AccesosSplit.abrirCreador(activity, runnable);
            }
        });
        linearLayout4.addView(buttonCrearBoton);
        Button buttonCrearBoton2 = crearBoton(activity, "Elegir app Split");
        buttonCrearBoton2.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.AccesosSplit.2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                AccesosSplit.elegirFuente(activity, runnable);
            }
        });
        linearLayout4.addView(buttonCrearBoton2);
        Button buttonCrearBoton3 = crearBoton(activity, "Actualizar");
        buttonCrearBoton3.setContentDescription("Actualizar. Mantén pulsado para ver el diagnóstico de accesos Split");
        buttonCrearBoton3.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.AccesosSplit.3
            @Override // android.view.View.OnClickListener
            public void onClick(View view2) {
                Runnable runnable2 = runnable;
                if (runnable2 != null) {
                    runnable2.run();
                }
                Toast.makeText(activity, "Tarjeta Split actualizada", 0).show();
            }
        });
        buttonCrearBoton3.setOnLongClickListener(new View.OnLongClickListener() { // from class: com.nebulosa.carlauncher.AccesosSplit.4
            @Override // android.view.View.OnLongClickListener
            public boolean onLongClick(View view2) {
                AccesosSplit.mostrarDiagnostico(activity, strPaqueteFuente, listEntradas, runnable);
                return true;
            }
        });
        linearLayout4.addView(buttonCrearBoton3);
        if (!zTienePermisoAnfitrion) {
            Button button = new Button(activity);
            button.setText(zNebulosaConstaComoHome ? "Revisar inicio Android" : "Predeterminar Nebulosa");
            button.setAllCaps(false);
            LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, -2);
            layoutParams3.topMargin = dp(activity, 6);
            button.setLayoutParams(layoutParams3);
            button.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.AccesosSplit.5
                @Override // android.view.View.OnClickListener
                public void onClick(View view2) {
                    AccesosSplit.pedirNebulosaComoHome(activity);
                }
            });
            linearLayout.addView(button);
        }
        if (hayOcultosPara(activity, strPaqueteFuente)) {
            Button button2 = new Button(activity);
            button2.setText("Mostrar accesos ocultos");
            button2.setAllCaps(false);
            button2.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
            button2.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.AccesosSplit.6
                @Override // android.view.View.OnClickListener
                public final void onClick(View view2) {
                    AccesosSplit.lambda$rellenarTarjeta$2(activity, strPaqueteFuente, runnable, view2);
                }
            });
            linearLayout.addView(button2);
        }
    }

    static void lambda$rellenarTarjeta$2(Activity activity, String str, Runnable runnable, View view) {
        restaurarOcultos(activity, str);
        if (runnable != null) {
            runnable.run();
        }
    }

    public static void mostrarDiagnostico(final Activity activity, String str, List<Entrada> list, final Runnable runnable) {
        String str2;
        StringBuilder sb = new StringBuilder("Inicio Android resuelto: ");
        String strPaqueteHomeResuelto = paqueteHomeResuelto(activity);
        Boolean boolRolHomeNebulosa = rolHomeNebulosa(activity);
        if (strPaqueteHomeResuelto.isEmpty()) {
            sb.append("no resuelto");
        } else {
            sb.append(nombreApp(activity, strPaqueteHomeResuelto)).append(" (").append(strPaqueteHomeResuelto).append(")");
        }
        StringBuilder sbAppend = sb.append("\nRol HOME de Nebulosa: ");
        if (boolRolHomeNebulosa == null) {
            str2 = "no disponible en esta versión/ROM";
        } else {
            str2 = boolRolHomeNebulosa.booleanValue() ? "sí" : "no";
        }
        sbAppend.append(str2).append("\nPermiso Android para leer/abrir accesos: ").append(tienePermisoAnfitrion(activity) ? "sí" : "no");
        if (str == null || str.isEmpty()) {
            sb.append("\n\nTodavía no hay una app Split seleccionada.");
        } else {
            sb.append("\n\nApp Split: ").append(nombreApp(activity, str)).append("\nPaquete: ").append(str).append("\nInstalada: ").append(estaInstalado(activity, str) ? "sí" : "no").append("\n\nVisibles ahora (").append(list.size()).append("):");
            if (list.isEmpty()) {
                sb.append("\n· ninguno");
            } else {
                for (Entrada entrada : list) {
                    sb.append("\n· ").append(entrada.etiqueta).append(" [").append(entrada.id).append("]");
                }
            }
            ArrayList<Entrada> arrayList = new ArrayList();
            for (Entrada entrada2 : leerFijados(activity)) {
                if (str.equals(entrada2.paquete)) {
                    arrayList.add(entrada2);
                }
            }
            sb.append("\n\nAceptados y guardados por Nebulosa (").append(arrayList.size()).append("):");
            if (arrayList.isEmpty()) {
                sb.append("\n· ninguno");
            } else {
                for (Entrada entrada3 : arrayList) {
                    sb.append("\n· ").append(entrada3.etiqueta).append(" [").append(entrada3.id).append("]");
                }
            }
            sb.append("\n\nSi al crear otro par no aparece «Añadir a Nebulosa», anota el paquete y si el número de aceptados cambia. Puede que la app Split reutilice un ID ya fijado o reserve nuevos accesos de inicio a su versión Pro; en esos casos Android no entrega otra petición a Nebulosa.");
        }
        new AlertDialog.Builder(activity).setTitle("Diagnóstico Split").setMessage(sb.toString()).setPositiveButton("Actualizar", new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.AccesosSplit.8
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                Runnable runnable2 = runnable;
                if (runnable2 != null) {
                    runnable2.run();
                }
            }
        }).setNeutralButton("Inicio Android", new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.AccesosSplit.7
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                AccesosSplit.pedirNebulosaComoHome(activity);
            }
        }).setNegativeButton("Cerrar", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX WARN: Code duplicated, block: B:24:0x007f  */
    private static List<Entrada> entradas(Context context, String str) {
        boolean z = false;
        boolean z2;
        ArrayList arrayList = new ArrayList();
        if (Build.VERSION.SDK_INT >= 25 && str != null && !str.isEmpty()) {
            LinkedHashMap linkedHashMap = new LinkedHashMap();
            HashSet<String> hashSet = new HashSet();
            boolean zTienePermisoAnfitrion = tienePermisoAnfitrion(context);
            LauncherApps launcherApps = launcherApps(context);
            boolean z3 = false;
            if (launcherApps != null) {
                try {
                    LauncherApps.ShortcutQuery shortcutQuery = new LauncherApps.ShortcutQuery();
                    shortcutQuery.setPackage(str);
                    shortcutQuery.setQueryFlags(11);
                    List<ShortcutInfo> shortcuts = launcherApps.getShortcuts(shortcutQuery, Process.myUserHandle());
                    if (shortcuts != null) {
                        try {
                            for (ShortcutInfo shortcutInfo : shortcuts) {
                                if (shortcutInfo != null && str.equals(shortcutInfo.getPackage())) {
                                    String strClave = clave(shortcutInfo.getPackage(), shortcutInfo.getId());
                                    if (shortcutInfo.isEnabled()) {
                                        linkedHashMap.put(strClave, entradaDesdeInfo(shortcutInfo));
                                    } else {
                                        hashSet.add(strClave);
                                    }
                                }
                            }
                        } catch (Exception unused) {
                        }
                        z = true;
                    } else {
                        z = false;
                    }
                } catch (Exception unused2) {
                }
            } else {
                z = false;
            }
            ArrayList arrayList2 = new ArrayList();
            List<Entrada> listLeerFijados = leerFijados(context);
            for (Entrada entrada : listLeerFijados) {
                if (str.equals(entrada.paquete)) {
                    String strClave2 = clave(entrada.paquete, entrada.id);
                    if (hashSet.contains(strClave2)) {
                        olvidarFijado(context, entrada);
                    } else if (!linkedHashMap.containsKey(strClave2)) {
                        arrayList2.add(entrada.id);
                    }
                }
            }
            if (launcherApps != null && !arrayList2.isEmpty()) {
                try {
                    LauncherApps.ShortcutQuery shortcutQuery2 = new LauncherApps.ShortcutQuery();
                    shortcutQuery2.setPackage(str);
                    shortcutQuery2.setShortcutIds(arrayList2);
                    shortcutQuery2.setQueryFlags(Build.VERSION.SDK_INT >= 30 ? 27 : 11);
                    List<ShortcutInfo> shortcuts2 = launcherApps.getShortcuts(shortcutQuery2, Process.myUserHandle());
                    if (shortcuts2 != null) {
                        for (ShortcutInfo shortcutInfo2 : shortcuts2) {
                            if (shortcutInfo2 != null && str.equals(shortcutInfo2.getPackage())) {
                                String strClave3 = clave(shortcutInfo2.getPackage(), shortcutInfo2.getId());
                                if (shortcutInfo2.isEnabled()) {
                                    linkedHashMap.put(strClave3, entradaDesdeInfo(shortcutInfo2));
                                } else {
                                    hashSet.add(strClave3);
                                }
                            }
                        }
                        z2 = true;
                    } else {
                        z2 = false;
                    }
                    z3 = z2;
                } catch (Exception unused3) {
                }
            }
            if ((!zTienePermisoAnfitrion || !z || (!arrayList2.isEmpty() && !z3)) && estaInstalado(context, str)) {
                for (Entrada entrada2 : listLeerFijados) {
                    String strClave4 = clave(entrada2.paquete, entrada2.id);
                    if (str.equals(entrada2.paquete) && !hashSet.contains(strClave4) && !linkedHashMap.containsKey(strClave4)) {
                        linkedHashMap.put(strClave4, entrada2);
                    }
                }
            }
            for (String str2 : hashSet) {
                linkedHashMap.remove(str2);
                for (Entrada entrada3 : listLeerFijados) {
                    if (str2.equals(clave(entrada3.paquete, entrada3.id))) {
                        olvidarFijado(context, entrada3);
                    }
                }
            }
            Set<String> setOcultos = ocultos(context);
            for (Object objEntrada : linkedHashMap.values()) {
                Entrada entrada4 = (Entrada) objEntrada;
                if (!setOcultos.contains(clave(entrada4.paquete, entrada4.id))) {
                    arrayList.add(entrada4);
                }
            }
        }
        return arrayList;
    }

    private static Entrada entradaDesdeInfo(ShortcutInfo shortcutInfo) {
        Entrada entrada = new Entrada();
        entrada.paquete = shortcutInfo.getPackage();
        entrada.id = shortcutInfo.getId();
        entrada.etiqueta = etiqueta(shortcutInfo);
        entrada.info = shortcutInfo;
        return entrada;
    }

    private static void olvidarFijado(Context context, Entrada entrada) {
        List<Entrada> listLeerFijados = leerFijados(context);
        String strClave = clave(entrada.paquete, entrada.id);
        boolean z = false;
        for (int size = listLeerFijados.size() - 1; size >= 0; size--) {
            Entrada entrada2 = listLeerFijados.get(size);
            if (strClave.equals(clave(entrada2.paquete, entrada2.id))) {
                listLeerFijados.remove(size);
                z = true;
            }
        }
        if (z) {
            guardarFijados(context, listLeerFijados);
        }
    }

    private static LinearLayout crearCelda(final Activity activity, final Entrada entrada, int i, final Runnable runnable) {
        LinearLayout linearLayout = new LinearLayout(activity);
        linearLayout.setOrientation(1);
        linearLayout.setGravity(17);
        linearLayout.setClickable(true);
        linearLayout.setFocusable(true);
        linearLayout.setBackgroundResource(Tema.esClaro(activity) ? R.drawable.card_clara : R.drawable.card);
        linearLayout.setPadding(dp(activity, 5), dp(activity, 7), dp(activity, 5), dp(activity, 5));
        linearLayout.setLayoutParams(paramsCelda(activity));
        linearLayout.setContentDescription(entrada.etiqueta);
        ImageView imageView = new ImageView(activity);
        imageView.setLayoutParams(new LinearLayout.LayoutParams(dp(activity, 46), dp(activity, 46)));
        imageView.setImageDrawable(icono(activity, entrada));
        linearLayout.addView(imageView);
        TextView textView = new TextView(activity);
        textView.setText(entrada.etiqueta);
        textView.setTextColor(i);
        textView.setTextSize(11.0f);
        textView.setGravity(17);
        textView.setMaxLines(2);
        textView.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(activity, 3);
        textView.setLayoutParams(layoutParams);
        linearLayout.addView(textView);
        linearLayout.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.AccesosSplit.9
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AccesosSplit.lanzar(activity, entrada);
            }
        });
        linearLayout.setOnLongClickListener(new View.OnLongClickListener() { // from class: com.nebulosa.carlauncher.AccesosSplit.10
            @Override // android.view.View.OnLongClickListener
            public final boolean onLongClick(View view) {
                return AccesosSplit.lambda$crearCelda$4(activity, entrada, runnable, view);
            }
        });
        return linearLayout;
    }

    static boolean lambda$crearCelda$4(Activity activity, Entrada entrada, Runnable runnable, View view) {
        mostrarOpciones(activity, entrada, runnable);
        return true;
    }

    /* v100: la misma hoja de opciones, accesible desde el diálogo de Split. */
    static boolean mostrarOpcionesPublico(Activity activity, Entrada entrada, Runnable runnable) {
        mostrarOpciones(activity, entrada, runnable);
        return true;
    }

    private static void mostrarOpciones(final Activity activity, final Entrada entrada, final Runnable runnable) {
        AlertDialog.Builder items = new AlertDialog.Builder(activity).setTitle(entrada.etiqueta).setItems(new String[]{"Abrir acceso", "Ocultar de esta tarjeta", "Abrir app Split"}, new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.AccesosSplit.11
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                AccesosSplit.lambda$mostrarOpciones$5(activity, entrada, runnable, dialogInterface, i);
            }
        });
        items.setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    static void lambda$mostrarOpciones$5(Activity activity, Entrada entrada, Runnable runnable, DialogInterface dialogInterface, int i) {
        if (i == 0) {
            lanzar(activity, entrada);
            return;
        }
        if (i == 1) {
            ocultar(activity, entrada);
            Toast.makeText(activity, "Acceso oculto de Nebulosa", 0).show();
            if (runnable != null) {
                runnable.run();
                return;
            }
            return;
        }
        abrirCreador(activity, runnable);
    }

    public static boolean lanzar(Activity activity, Entrada entrada) {
        String str;
        if (Build.VERSION.SDK_INT < 25) {
            return false;
        }
        try {
            LauncherApps launcherApps = launcherApps(activity);
            if (launcherApps == null) {
                throw new IllegalStateException("LauncherApps no disponible");
            }
            launcherApps.startShortcut(entrada.paquete, entrada.id, null, null, Process.myUserHandle());
            return true;
        } catch (SecurityException unused) {
            String strPaqueteHomeResuelto = paqueteHomeResuelto(activity);
            if (strPaqueteHomeResuelto.isEmpty()) {
                str = "Android no resuelve un HOME predeterminado.";
            } else {
                str = "HOME actual: " + nombreApp(activity, strPaqueteHomeResuelto) + " (" + strPaqueteHomeResuelto + ").";
            }
            Toast.makeText(activity, "Android no permite abrirlo sin permiso de accesos. " + str + " Predetermina Nebulosa y vuelve a intentarlo.", 1).show();
            return false;
        } catch (Exception unused2) {
            Toast.makeText(activity, "No se pudo abrir «" + entrada.etiqueta + "». Recréalo en la app Split si sigue fallando.", 1).show();
            return false;
        }
    }

    public static void abrirCreador(Activity activity, Runnable runnable) {
        List<LauncherActivityInfo> shortcutConfigActivityList;
        String strPaqueteFuente = paqueteFuente(activity);
        if (strPaqueteFuente.isEmpty()) {
            elegirFuente(activity, runnable);
            return;
        }
        if (!estaInstalado(activity, strPaqueteFuente)) {
            Toast.makeText(activity, "Esa app Split no está instalada en este Android.", 1).show();
            elegirFuente(activity, runnable);
            return;
        }
        IntentSender intentSender = null;
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                LauncherApps launcherApps = launcherApps(activity);
                if (launcherApps != null && (shortcutConfigActivityList = launcherApps.getShortcutConfigActivityList(strPaqueteFuente, Process.myUserHandle())) != null) {
                    Iterator<LauncherActivityInfo> it = shortcutConfigActivityList.iterator();
                    IntentSender shortcutConfigActivityIntent = null;
                    while (it.hasNext()) {
                        try {
                            shortcutConfigActivityIntent = launcherApps.getShortcutConfigActivityIntent(it.next());
                        } catch (Exception unused) {
                            shortcutConfigActivityIntent = null;
                        }
                        if (shortcutConfigActivityIntent != null) {
                            break;
                        }
                    }
                    intentSender = shortcutConfigActivityIntent;
                }
            } catch (Exception unused2) {
            }
        }
        IntentSender intentSender2 = intentSender;
        try {
            if (intentSender2 != null) {
                activity.startIntentSenderForResult(intentSender2, REQ_CONFIGURAR_SPLIT, null, 0, 0, 0);
                return;
            }
            Intent launchIntentForPackage = activity.getPackageManager().getLaunchIntentForPackage(strPaqueteFuente);
            if (launchIntentForPackage != null) {
                launchIntentForPackage.addFlags(268435456);
                activity.startActivity(launchIntentForPackage);
            } else {
                Toast.makeText(activity, "No pude abrir " + nombreApp(activity, strPaqueteFuente), 1).show();
            }
        } catch (Exception unused3) {
            Toast.makeText(activity, "No se pudo abrir la app Split", 1).show();
        }
    }

    static boolean confirmarResultadoConfiguracion(final Activity activity, Intent intent, final Runnable runnable) {
        final LauncherApps.PinItemRequest pinItemRequest;
        final ShortcutInfo shortcutInfo;
        try {
            LauncherApps launcherApps = launcherApps(activity);
            if (launcherApps != null && intent != null && (pinItemRequest = launcherApps.getPinItemRequest(intent)) != null && pinItemRequest.isValid() && pinItemRequest.getRequestType() == 1 && (shortcutInfo = pinItemRequest.getShortcutInfo()) != null) {
                Runnable runnable2 = new Runnable() { // from class: com.nebulosa.carlauncher.AccesosSplit.12
                    @Override // java.lang.Runnable
                    public void run() {
                        if (activity.isFinishing() || activity.isDestroyed()) {
                            return;
                        }
                        new AlertDialog.Builder(activity).setTitle("Añadir a Nebulosa").setIcon(AccesosSplit.icono(activity, shortcutInfo)).setMessage("«" + AccesosSplit.etiqueta(shortcutInfo) + "» de " + AccesosSplit.nombreApp(activity, shortcutInfo.getPackage()) + " se mostrará en la tarjeta «Pantalla dividida» para abrir el par de apps.\n\nPaquete: " + shortcutInfo.getPackage() + "\nID: " + shortcutInfo.getId()).setPositiveButton("Añadir", new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.AccesosSplit.12.3
                            @Override // android.content.DialogInterface.OnClickListener
                            public void onClick(DialogInterface dialogInterface, int i) {
                                String str;
                                int i2 = 0;
                                try {
                                    if (pinItemRequest.isValid() && pinItemRequest.accept()) {
                                        AccesosSplit.guardarFijado(activity, shortcutInfo);
                                        i2 = 1;
                                    }
                                } catch (Exception unused) {
                                }
                                Activity activity2 = activity;
                                if (i2 != 0) {
                                    str = "Acceso Split añadido a Nebulosa";
                                } else {
                                    str = "No se pudo añadir el acceso creado";
                                }
                                Toast.makeText(activity2, str, 1 ^ i2).show();
                                if (runnable != null) {
                                    runnable.run();
                                }
                            }
                        }).setNegativeButton("Cancelar", new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.AccesosSplit.12.2
                            @Override // android.content.DialogInterface.OnClickListener
                            public void onClick(DialogInterface dialogInterface, int i) {
                                Toast.makeText(activity, "Acceso no añadido", 0).show();
                                if (runnable != null) {
                                    runnable.run();
                                }
                            }
                        }).setOnCancelListener(new DialogInterface.OnCancelListener() { // from class: com.nebulosa.carlauncher.AccesosSplit.12.1
                            @Override // android.content.DialogInterface.OnCancelListener
                            public void onCancel(DialogInterface dialogInterface) {
                                if (runnable != null) {
                                    runnable.run();
                                }
                            }
                        }).show();
                    }
                };
                View decorView = activity.getWindow() != null ? activity.getWindow().getDecorView() : null;
                if (decorView != null) {
                    decorView.post(runnable2);
                } else {
                    runnable2.run();
                }
                return true;
            }
        } catch (Exception unused) {
        }
        return false;
    }

    public static void elegirFuente(final Activity activity, final Runnable runnable) {
        String str;
        PackageManager packageManager = activity.getPackageManager();
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        Intent intent = new Intent("android.intent.action.MAIN");
        intent.addCategory("android.intent.category.LAUNCHER");
        try {
            List<ResolveInfo> listQueryIntentActivities = packageManager.queryIntentActivities(intent, 131072);
            if (listQueryIntentActivities != null) {
                for (ResolveInfo resolveInfo : listQueryIntentActivities) {
                    if (resolveInfo.activityInfo != null && (str = resolveInfo.activityInfo.packageName) != null && !str.equals(activity.getPackageName()) && !linkedHashMap.containsKey(str)) {
                        CharSequence charSequenceLoadLabel = resolveInfo.loadLabel(packageManager);
                        linkedHashMap.put(str, charSequenceLoadLabel == null ? str : charSequenceLoadLabel.toString());
                    }
                }
            }
        } catch (Exception unused) {
        }
        for (String str2 : PAQUETES_CONOCIDOS) {
            if (estaInstalado(activity, str2) && !linkedHashMap.containsKey(str2)) {
                linkedHashMap.put(str2, nombreApp(activity, str2));
            }
        }
        for (Entrada entrada : leerFijados(activity)) {
            if (!linkedHashMap.containsKey(entrada.paquete)) {
                linkedHashMap.put(entrada.paquete, nombreApp(activity, entrada.paquete));
            }
        }
        if (linkedHashMap.isEmpty()) {
            Toast.makeText(activity, "No he encontrado apps instaladas para elegir.", 1).show();
            return;
        }
        final ArrayList arrayList = new ArrayList(linkedHashMap.entrySet());
        Collections.sort(arrayList, new Comparator<Map.Entry<String, String>>() { // from class: com.nebulosa.carlauncher.AccesosSplit.13
            @Override // java.util.Comparator
            public int compare(Map.Entry<String, String> entry, Map.Entry<String, String> entry2) {
                int iCompare = Integer.compare(AccesosSplit.indiceConocida(entry.getKey()), AccesosSplit.indiceConocida(entry2.getKey()));
                return iCompare != 0 ? iCompare : entry.getValue().toLowerCase(Locale.ROOT).compareTo(entry2.getValue().toLowerCase(Locale.ROOT));
            }
        });
        String[] strArr = new String[arrayList.size()];
        for (int i = 0; i < arrayList.size(); i++) {
            strArr[i] = ((String) ((Map.Entry) arrayList.get(i)).getValue()) + "\n" + ((String) ((Map.Entry) arrayList.get(i)).getKey());
        }
        AlertDialog.Builder items = new AlertDialog.Builder(activity).setTitle("App que crea los pares Split").setItems(strArr, new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.AccesosSplit.14
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                AccesosSplit.lambda$elegirFuente$6(arrayList, activity, runnable, dialogInterface, i2);
            }
        });
        items.setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    static void lambda$elegirFuente$6(List list, Activity activity, Runnable runnable, DialogInterface dialogInterface, int i) {
        Map.Entry entry = (Map.Entry) list.get(i);
        Tema.prefs(activity).edit().putString(K_FUENTE, (String) entry.getKey()).apply();
        Toast.makeText(activity, "App Split: " + ((String) entry.getValue()), 0).show();
        if (runnable != null) {
            runnable.run();
        }
    }

    static Drawable icono(Context context, ShortcutInfo shortcutInfo) {
        if (shortcutInfo == null) {
            return null;
        }
        Entrada entrada = new Entrada();
        entrada.paquete = shortcutInfo.getPackage();
        entrada.id = shortcutInfo.getId();
        entrada.etiqueta = etiqueta(shortcutInfo);
        entrada.info = shortcutInfo;
        return icono(context, entrada);
    }

    private static Drawable icono(Context context, Entrada entrada) {
        Drawable shortcutIconDrawable;
        if (Build.VERSION.SDK_INT >= 25 && entrada.info != null) {
            try {
                LauncherApps launcherApps = launcherApps(context);
                if (launcherApps != null && (shortcutIconDrawable = launcherApps.getShortcutIconDrawable(entrada.info, context.getResources().getDisplayMetrics().densityDpi)) != null) {
                    return shortcutIconDrawable;
                }
            } catch (Exception unused) {
            }
        }
        try {
            return context.getPackageManager().getApplicationIcon(entrada.paquete);
        } catch (Exception unused2) {
            return context.getDrawable(android.R.drawable.sym_def_app_icon);
        }
    }

    private static boolean tienePermisoAnfitrion(Context context) {
        if (Build.VERSION.SDK_INT < 25) {
            return false;
        }
        try {
            LauncherApps launcherApps = launcherApps(context);
            return launcherApps != null && launcherApps.hasShortcutHostPermission();
        } catch (Exception unused) {
            return false;
        }
    }

    private static LauncherApps launcherApps(Context context) {
        Object systemService = context.getSystemService("launcherapps");
        if (systemService instanceof LauncherApps) {
            return (LauncherApps) systemService;
        }
        return null;
    }

    private static List<Entrada> leerFijados(Context context) {
        ArrayList arrayList = new ArrayList();
        String string = Tema.prefs(context).getString(K_FIJADOS, "");
        if (string != null && !string.isEmpty()) {
            for (String str : string.split("\n")) {
                if (!str.isEmpty()) {
                    String[] strArrSplit = str.split("\t", -1);
                    if (strArrSplit.length >= 2) {
                        Entrada entrada = new Entrada();
                        entrada.paquete = Uri.decode(strArrSplit[0]);
                        entrada.id = Uri.decode(strArrSplit[1]);
                        entrada.etiqueta = strArrSplit.length > 2 ? Uri.decode(strArrSplit[2]) : entrada.id;
                        if (!entrada.paquete.isEmpty() && !entrada.id.isEmpty()) {
                            arrayList.add(entrada);
                        }
                    }
                }
            }
        }
        return arrayList;
    }

    private static void guardarFijados(Context context, List<Entrada> list) {
        StringBuilder sb = new StringBuilder();
        for (Entrada entrada : list) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(Uri.encode(entrada.paquete)).append('\t').append(Uri.encode(entrada.id)).append('\t').append(Uri.encode(entrada.etiqueta));
        }
        Tema.prefs(context).edit().putString(K_FIJADOS, sb.toString()).apply();
    }

    private static Set<String> ocultos(Context context) {
        Set<String> stringSet = Tema.prefs(context).getStringSet(K_OCULTOS, new HashSet());
        return stringSet == null ? new HashSet() : new HashSet(stringSet);
    }

    private static void ocultar(Context context, Entrada entrada) {
        Set<String> setOcultos = ocultos(context);
        setOcultos.add(clave(entrada.paquete, entrada.id));
        Tema.prefs(context).edit().putStringSet(K_OCULTOS, setOcultos).apply();
    }

    private static void desocultar(Context context, Entrada entrada) {
        Set<String> setOcultos = ocultos(context);
        if (setOcultos.remove(clave(entrada.paquete, entrada.id))) {
            Tema.prefs(context).edit().putStringSet(K_OCULTOS, setOcultos).apply();
        }
    }

    private static boolean hayOcultosPara(Context context, String str) {
        if (str != null && !str.isEmpty()) {
            String str2 = str + SEP;
            Iterator<String> it = ocultos(context).iterator();
            while (it.hasNext()) {
                if (it.next().startsWith(str2)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void restaurarOcultos(Context context, String str) {
        Set<String> setOcultos = ocultos(context);
        String str2 = str + SEP;
        boolean z = false;
        for (String str3 : new ArrayList<String>(setOcultos)) {
            if (str3.startsWith(str2)) {
                setOcultos.remove(str3);
                z = true;
            }
        }
        if (z) {
            Tema.prefs(context).edit().putStringSet(K_OCULTOS, setOcultos).apply();
        }
    }

    public static int indiceConocida(String str) {
        int i = 0;
        while (true) {
            String[] strArr = PAQUETES_CONOCIDOS;
            if (i >= strArr.length) {
                return 100;
            }
            if (strArr[i].equals(str)) {
                return i;
            }
            i++;
        }
    }

    private static String clave(String str, String str2) {
        return str + SEP + str2;
    }

    private static LinearLayout.LayoutParams paramsCelda(Context context) {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, dp(context, 92), 1.0f);
        layoutParams.setMargins(dp(context, 3), dp(context, 3), dp(context, 3), dp(context, 3));
        return layoutParams;
    }

    private static Button crearBoton(Context context, String str) {
        Button button = new Button(context);
        button.setText(str);
        button.setAllCaps(false);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.setMargins(dp(context, 3), 0, dp(context, 3), 0);
        button.setLayoutParams(layoutParams);
        return button;
    }

    private static TextView anadirTexto(Context context, LinearLayout linearLayout, String str, int i, float f) {
        TextView textView = new TextView(context);
        textView.setText(str);
        textView.setTextColor(i);
        textView.setTextSize(f);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(context, 5);
        textView.setLayoutParams(layoutParams);
        linearLayout.addView(textView);
        return textView;
    }

    private static int dp(Context context, int i) {
        return Math.round(i * context.getResources().getDisplayMetrics().density);
    }
}
