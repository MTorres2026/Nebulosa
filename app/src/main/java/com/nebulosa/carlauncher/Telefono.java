package com.nebulosa.carlauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothProfile;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.telecom.PhoneAccount;
import android.telecom.PhoneAccountHandle;
import android.telecom.TelecomManager;
import android.telephony.TelephonyManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/* JADX INFO: loaded from: classes.dex */
public final class Telefono {
    private static final String K_APP = "telefono_app_v1";
    private static final String K_CUENTA = "telefono_cuenta_v1";
    private static final String K_FAVORITOS = "telefono_favoritos_v1";
    private static final int MAX_FAVORITOS = 8;
    private static final int PERFIL_HFP_CLIENTE = 16;
    private static final String PKG_BT_CARSYSO = "com.carsyso.bluetooth";
    static final int REQ_PERMISOS = 4318;
    private static boolean diagnosticoPendiente;
    private static String numeroPendiente;

    private Telefono() {
    }

    public static void alPulsar(Activity activity, Runnable runnable, Runnable runnable2) {
        String strPaqueteApp = paqueteApp(activity);
        if (strPaqueteApp.isEmpty() && lanzable(activity, PKG_BT_CARSYSO)) {
            Tema.prefs(activity).edit().putString(K_APP, PKG_BT_CARSYSO).apply();
            strPaqueteApp = PKG_BT_CARSYSO;
        }
        if (!strPaqueteApp.isEmpty() && lanzable(activity, strPaqueteApp)) {
            abrirAppElegida(activity);
        } else {
            abrir(activity, runnable, runnable2);
        }
    }

    private static boolean lanzable(Context context, String str) {
        try {
            return context.getPackageManager().getLaunchIntentForPackage(str) != null;
        } catch (RuntimeException unused) {
            return false;
        }
    }

    public static void abrir(final Activity activity, final Runnable runnable, final Runnable runnable2) {
        ArrayList arrayList = new ArrayList();
        final ArrayList arrayList2 = new ArrayList();
        for (String[] strArr : leerFavoritos(activity)) {
            arrayList.add("📞 " + strArr[0] + " · " + strArr[1]);
            arrayList2.add(strArr);
        }
        arrayList.add("🔢 Marcar un número");
        arrayList2.add("marcar");
        String strPaqueteApp = paqueteApp(activity);
        if (!strPaqueteApp.isEmpty()) {
            arrayList.add("📲 Abrir «" + nombreApp(activity, strPaqueteApp) + "»");
            arrayList2.add("app");
        }
        arrayList.add(strPaqueteApp.isEmpty() ? "📲 Elegir app de llamadas…" : "📲 Cambiar la app de llamadas…");
        arrayList2.add("elegirApp");
        arrayList.add("➕ Añadir favorito");
        arrayList2.add("anadir");
        if (!leerFavoritos(activity).isEmpty()) {
            arrayList.add("🗑 Quitar favorito…");
            arrayList2.add("quitar");
        }
        arrayList.add("✈ Telegram (opcional)…");
        arrayList2.add("telegram");
        arrayList.add("🔍 Diagnóstico de llamadas");
        arrayList2.add("diagnostico");
        arrayList.add("🚗 Teléfono del BYD");
        arrayList2.add("byd");
        arrayList.add("Marcador del sistema");
        arrayList2.add("marcador");
        new AlertDialog.Builder(activity).setTitle("Teléfono").setItems((CharSequence[]) arrayList.toArray(new CharSequence[0]), new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.Telefono.1
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                Runnable runnable3;
                Object obj = arrayList2.get(i);
                if (obj instanceof String[]) {
                    Telefono.llamar(activity, ((String[]) obj)[1]);
                    return;
                }
                if ("marcar".equals(obj)) {
                    Telefono.marcarNumero(activity);
                    return;
                }
                if ("app".equals(obj)) {
                    Telefono.abrirAppElegida(activity);
                    return;
                }
                if ("elegirApp".equals(obj)) {
                    Telefono.elegirApp(activity);
                    return;
                }
                if ("anadir".equals(obj)) {
                    Telefono.anadirFavorito(activity);
                    return;
                }
                if ("quitar".equals(obj)) {
                    Telefono.quitarFavorito(activity);
                    return;
                }
                if ("telegram".equals(obj)) {
                    LlamadasTelegram.alPulsarTelefono(activity, runnable, runnable2);
                    return;
                }
                if ("diagnostico".equals(obj)) {
                    Telefono.diagnostico(activity);
                    return;
                }
                if ("byd".equals(obj)) {
                    Telefono.infoByd(activity);
                } else {
                    if (!"marcador".equals(obj) || (runnable3 = runnable2) == null) {
                        return;
                    }
                    runnable3.run();
                }
            }
        }).setNegativeButton("Cerrar", (DialogInterface.OnClickListener) null).show();
    }

    static void llamar(Activity activity, String str) {
        String strNormalizar = normalizar(str);
        if (strNormalizar.isEmpty()) {
            Toast.makeText(activity, "Ese número no es válido", 1).show();
        } else if (!tienePermisosLlamada(activity)) {
            numeroPendiente = strNormalizar;
            pedirPermisos(activity);
        } else {
            llamarConPermisos(activity, strNormalizar);
        }
    }

    private static void llamarConPermisos(Activity activity, String str) {
        TelecomManager telecomManager = (TelecomManager) activity.getSystemService("telecom");
        if (telecomManager == null) {
            sinCuentas(activity);
            return;
        }
        List<PhoneAccountHandle> listCuentasDeLlamada = cuentasDeLlamada(telecomManager);
        if (listCuentasDeLlamada.isEmpty()) {
            sinCuentas(activity);
            return;
        }
        PhoneAccountHandle phoneAccountHandleCuentaGuardada = cuentaGuardada(activity, listCuentasDeLlamada);
        if (phoneAccountHandleCuentaGuardada == null && listCuentasDeLlamada.size() == 1) {
            phoneAccountHandleCuentaGuardada = listCuentasDeLlamada.get(0);
        }
        if (phoneAccountHandleCuentaGuardada == null) {
            elegirCuenta(activity, telecomManager, listCuentasDeLlamada, str);
        } else {
            colocarLlamada(activity, telecomManager, phoneAccountHandleCuentaGuardada, str);
        }
    }

    private static List<PhoneAccountHandle> cuentasDeLlamada(TelecomManager telecomManager) {
        try {
            List<PhoneAccountHandle> callCapablePhoneAccounts = telecomManager.getCallCapablePhoneAccounts();
            if (callCapablePhoneAccounts != null) {
                return callCapablePhoneAccounts;
            }
        } catch (RuntimeException unused) {
        }
        return new ArrayList();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void colocarLlamada(Activity activity, TelecomManager telecomManager, PhoneAccountHandle phoneAccountHandle, String str) {
        try {
            Bundle bundle = new Bundle();
            bundle.putParcelable("android.telecom.extra.PHONE_ACCOUNT_HANDLE", phoneAccountHandle);
            telecomManager.placeCall(Uri.fromParts("tel", str, null), bundle);
            Toast.makeText(activity, "Llamando con «" + etiquetaCuenta(telecomManager, phoneAccountHandle) + "»…", 0).show();
        } catch (SecurityException unused) {
            Toast.makeText(activity, "Android no deja llamar: falta el permiso de Teléfono", 1).show();
        } catch (RuntimeException e) {
            Toast.makeText(activity, "No se pudo iniciar la llamada: " + e.getMessage(), 1).show();
        }
    }

    private static void elegirCuenta(final Activity activity, final TelecomManager telecomManager, final List<PhoneAccountHandle> list, final String str) {
        int size = list.size();
        CharSequence[] charSequenceArr = new CharSequence[size];
        for (int i = 0; i < size; i++) {
            charSequenceArr[i] = etiquetaCuenta(telecomManager, list.get(i));
        }
        new AlertDialog.Builder(activity).setTitle("¿Con qué cuenta llamo? (se recordará)").setItems(charSequenceArr, new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.Telefono.2
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i2) {
                PhoneAccountHandle phoneAccountHandle = (PhoneAccountHandle) list.get(i2);
                Tema.prefs(activity).edit().putString(Telefono.K_CUENTA, Telefono.clave(phoneAccountHandle)).apply();
                Telefono.colocarLlamada(activity, telecomManager, phoneAccountHandle, str);
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    private static PhoneAccountHandle cuentaGuardada(Context context, List<PhoneAccountHandle> list) {
        String string = Tema.prefs(context).getString(K_CUENTA, "");
        if (string != null && !string.isEmpty()) {
            for (PhoneAccountHandle phoneAccountHandle : list) {
                if (string.equals(clave(phoneAccountHandle))) {
                    return phoneAccountHandle;
                }
            }
        }
        return null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String clave(PhoneAccountHandle phoneAccountHandle) {
        return phoneAccountHandle.getComponentName().flattenToString() + "|" + phoneAccountHandle.getId();
    }

    private static String etiquetaCuenta(TelecomManager telecomManager, PhoneAccountHandle phoneAccountHandle) {
        try {
            PhoneAccount phoneAccount = telecomManager.getPhoneAccount(phoneAccountHandle);
            if (phoneAccount != null && phoneAccount.getLabel() != null && phoneAccount.getLabel().length() > 0) {
                return phoneAccount.getLabel().toString();
            }
        } catch (RuntimeException unused) {
        }
        return phoneAccountHandle.getComponentName().getPackageName();
    }

    private static void sinCuentas(final Activity activity) {
        new AlertDialog.Builder(activity).setTitle("Este Android no tiene con qué llamar").setMessage("Android del Carlinkit no ofrece ninguna cuenta de llamadas: ni una SIM con voz ni manos libres Bluetooth. Por eso el marcador dice que falta algo.\n\nLo que sí puedes hacer:\n• «Diagnóstico de llamadas» para ver qué trae el Carlinkit.\n• «Elegir app de llamadas» (la proyección del móvil del Carlinkit, una app SIP…).\n• Llamar con el teléfono del BYD.").setPositiveButton("Diagnóstico", new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.Telefono.3
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                Telefono.diagnostico(activity);
            }
        }).setNegativeButton("Cerrar", (DialogInterface.OnClickListener) null).show();
    }

    static boolean tienePermisosLlamada(Context context) {
        return tienePermiso(context, "android.permission.CALL_PHONE") && tienePermiso(context, "android.permission.READ_PHONE_STATE");
    }

    private static boolean tienePermiso(Context context, String str) {
        try {
            return context.checkSelfPermission(str) == 0;
        } catch (RuntimeException unused) {
            return false;
        }
    }

    private static void pedirPermisos(Activity activity) {
        ArrayList arrayList = new ArrayList();
        if (!tienePermiso(activity, "android.permission.CALL_PHONE")) {
            arrayList.add("android.permission.CALL_PHONE");
        }
        if (!tienePermiso(activity, "android.permission.READ_PHONE_STATE")) {
            arrayList.add("android.permission.READ_PHONE_STATE");
        }
        if (Build.VERSION.SDK_INT >= 31 && !tienePermiso(activity, "android.permission.BLUETOOTH_CONNECT")) {
            arrayList.add("android.permission.BLUETOOTH_CONNECT");
        }
        if (arrayList.isEmpty()) {
            alRecibirPermisos(activity);
            return;
        }
        try {
            activity.requestPermissions((String[]) arrayList.toArray(new String[0]), REQ_PERMISOS);
        } catch (RuntimeException unused) {
            Toast.makeText(activity, "No se pudieron pedir los permisos de Teléfono", 1).show();
        }
    }

    public static void alRecibirPermisos(Activity activity) {
        String str = numeroPendiente;
        boolean z = diagnosticoPendiente;
        numeroPendiente = null;
        diagnosticoPendiente = false;
        if (str == null) {
            if (z) {
                mostrarDiagnostico(activity);
            }
        } else if (tienePermisosLlamada(activity)) {
            llamarConPermisos(activity, str);
        } else {
            Toast.makeText(activity, "Sin los permisos de Teléfono no puedo llamar desde Nebulosa.", 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static List<String[]> leerFavoritos(Context context) {
        ArrayList arrayList = new ArrayList();
        String string = Tema.prefs(context).getString(K_FAVORITOS, "");
        if (string != null && !string.isEmpty()) {
            for (String str : string.split("\n")) {
                String[] strArrSplit = str.split("\t", -1);
                if (strArrSplit.length >= 2) {
                    String strTrim = Uri.decode(strArrSplit[0]).trim();
                    String strNormalizar = normalizar(Uri.decode(strArrSplit[1]));
                    if (!strTrim.isEmpty() && !strNormalizar.isEmpty()) {
                        arrayList.add(new String[]{strTrim, strNormalizar});
                    }
                    if (arrayList.size() >= 8) {
                        break;
                    }
                }
            }
        }
        return arrayList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void guardarFavoritos(Context context, List<String[]> list) {
        StringBuilder sb = new StringBuilder();
        for (String[] strArr : list) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(Uri.encode(strArr[0])).append('\t').append(Uri.encode(strArr[1]));
        }
        Tema.prefs(context).edit().putString(K_FAVORITOS, sb.toString()).apply();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void anadirFavorito(final Activity activity) {
        if (leerFavoritos(activity).size() >= 8) {
            Toast.makeText(activity, "Hay un máximo de 8 favoritos", 1).show();
            return;
        }
        LinearLayout linearLayout = new LinearLayout(activity);
        linearLayout.setOrientation(1);
        int iDp = dp(activity, 20);
        linearLayout.setPadding(iDp, dp(activity, 8), iDp, 0);
        final EditText editText = new EditText(activity);
        editText.setHint("Nombre");
        editText.setSingleLine(true);
        editText.setInputType(8193);
        linearLayout.addView(editText, new LinearLayout.LayoutParams(-1, -2));
        final EditText editText2 = new EditText(activity);
        editText2.setHint("Teléfono (con +34 si quieres)");
        editText2.setSingleLine(true);
        editText2.setInputType(3);
        linearLayout.addView(editText2, new LinearLayout.LayoutParams(-1, -2));
        new AlertDialog.Builder(activity).setTitle("Añadir favorito").setView(linearLayout).setPositiveButton("Guardar", new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.Telefono.4
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                String strTrim = editText.getText().toString().trim();
                String strNormalizar = Telefono.normalizar(editText2.getText().toString());
                if (!strTrim.isEmpty() && !strNormalizar.isEmpty()) {
                    List listLeerFavoritos = Telefono.leerFavoritos(activity);
                    listLeerFavoritos.add(new String[]{strTrim, strNormalizar});
                    Telefono.guardarFavoritos(activity, listLeerFavoritos);
                    Toast.makeText(activity, "Favorito guardado", 0).show();
                    return;
                }
                Toast.makeText(activity, "Hace falta un nombre y un teléfono válido", 1).show();
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void quitarFavorito(final Activity activity) {
        final List<String[]> listLeerFavoritos = leerFavoritos(activity);
        if (listLeerFavoritos.isEmpty()) {
            return;
        }
        int size = listLeerFavoritos.size();
        CharSequence[] charSequenceArr = new CharSequence[size];
        for (int i = 0; i < size; i++) {
            charSequenceArr[i] = listLeerFavoritos.get(i)[0] + " · " + listLeerFavoritos.get(i)[1];
        }
        new AlertDialog.Builder(activity).setTitle("¿Qué favorito quito?").setItems(charSequenceArr, new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.Telefono.5
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i2) {
                listLeerFavoritos.remove(i2);
                Telefono.guardarFavoritos(activity, listLeerFavoritos);
                Toast.makeText(activity, "Favorito quitado", 0).show();
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void marcarNumero(final Activity activity) {
        final EditText editText = new EditText(activity);
        editText.setHint("Teléfono");
        editText.setSingleLine(true);
        editText.setInputType(3);
        LinearLayout linearLayout = new LinearLayout(activity);
        int iDp = dp(activity, 20);
        linearLayout.setPadding(iDp, dp(activity, 8), iDp, 0);
        linearLayout.addView(editText, new LinearLayout.LayoutParams(-1, -2));
        new AlertDialog.Builder(activity).setTitle("Marcar un número").setView(linearLayout).setPositiveButton("Llamar", new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.Telefono.6
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                Telefono.llamar(activity, editText.getText().toString());
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    static String normalizar(String str) {
        if (str == null) {
            return "";
        }
        String strReplaceAll = str.trim().replaceAll("[\\s\\-().]", "");
        if (strReplaceAll.startsWith("00")) {
            strReplaceAll = "+" + strReplaceAll.substring(2);
        }
        return strReplaceAll.matches("\\+?[0-9*#]{3,20}") ? strReplaceAll : "";
    }

    private static String paqueteApp(Context context) {
        String string = Tema.prefs(context).getString(K_APP, "");
        return string == null ? "" : string;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String nombreApp(Context context, String str) {
        try {
            PackageManager packageManager = context.getPackageManager();
            return packageManager.getApplicationLabel(packageManager.getApplicationInfo(str, 0)).toString();
        } catch (PackageManager.NameNotFoundException | RuntimeException unused) {
            return str;
        }
    }

    private static List<ResolveInfo> appsConIcono(Context context) {
        Intent intent = new Intent("android.intent.action.MAIN");
        intent.addCategory("android.intent.category.LAUNCHER");
        final PackageManager packageManager = context.getPackageManager();
        ArrayList arrayList = new ArrayList(packageManager.queryIntentActivities(intent, 0));
        Collections.sort(arrayList, new Comparator<ResolveInfo>() { // from class: com.nebulosa.carlauncher.Telefono.7
            @Override // java.util.Comparator
            public int compare(ResolveInfo resolveInfo, ResolveInfo resolveInfo2) {
                return resolveInfo.loadLabel(packageManager).toString().toLowerCase(Locale.ROOT).compareTo(resolveInfo2.loadLabel(packageManager).toString().toLowerCase(Locale.ROOT));
            }
        });
        return arrayList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void abrirAppElegida(Activity activity) {
        String strPaqueteApp = paqueteApp(activity);
        Intent launchIntentForPackage = strPaqueteApp.isEmpty() ? null : activity.getPackageManager().getLaunchIntentForPackage(strPaqueteApp);
        if (launchIntentForPackage == null) {
            Toast.makeText(activity, "Esa app ya no está instalada; elige otra", 1).show();
            elegirApp(activity);
        } else {
            try {
                launchIntentForPackage.addFlags(268435456);
                activity.startActivity(launchIntentForPackage);
            } catch (RuntimeException unused) {
                Toast.makeText(activity, "No se pudo abrir la app", 1).show();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void elegirApp(final Activity activity) {
        PackageManager packageManager = activity.getPackageManager();
        final List<ResolveInfo> listAppsConIcono = appsConIcono(activity);
        int size = listAppsConIcono.size();
        CharSequence[] charSequenceArr = new CharSequence[size];
        for (int i = 0; i < size; i++) {
            charSequenceArr[i] = listAppsConIcono.get(i).loadLabel(packageManager).toString();
        }
        new AlertDialog.Builder(activity).setTitle("App para llamar (se abrirá con «Teléfono»)").setItems(charSequenceArr, new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.Telefono.8
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i2) {
                String str = ((ResolveInfo) listAppsConIcono.get(i2)).activityInfo.packageName;
                Tema.prefs(activity).edit().putString(Telefono.K_APP, str).apply();
                Toast.makeText(activity, "«" + Telefono.nombreApp(activity, str) + "» guardada para llamar", 1).show();
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void infoByd(Activity activity) {
        new AlertDialog.Builder(activity).setTitle("Teléfono del BYD").setMessage("Nebulosa funciona dentro del Android del Carlinkit y desde ahí no puede dar órdenes al sistema del BYD (ni abrir su teléfono ni cambiar su pantalla).\n\nPara llamar con el teléfono del coche, que sí funciona, usa los controles del propio BYD (volante o menú de su pantalla) y vuelve a Nebulosa cuando acabes.\n\nUsa el coche parado para configurar cualquier cosa.").setPositiveButton("Vale", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void diagnostico(Activity activity) {
        if (!tienePermisosLlamada(activity)) {
            diagnosticoPendiente = true;
            pedirPermisos(activity);
        } else {
            mostrarDiagnostico(activity);
        }
    }

    private static void mostrarDiagnostico(Activity activity) {
        TextView textView = new TextView(activity);
        textView.setTextSize(15.0f);
        textView.setTextIsSelectable(true);
        int iDp = dp(activity, 20);
        textView.setPadding(iDp, dp(activity, 8), iDp, dp(activity, 8));
        String strInformeBase = informeBase(activity);
        textView.setText(strInformeBase + "\nManos libres Bluetooth (HFP cliente): comprobando…");
        ScrollView scrollView = new ScrollView(activity);
        scrollView.addView(textView);
        new AlertDialog.Builder(activity).setTitle("Diagnóstico de llamadas").setView(scrollView).setPositiveButton("Cerrar", (DialogInterface.OnClickListener) null).show();
        probarHfp(activity, textView, strInformeBase);
    }

    private static String informeBase(Activity activity) {
        BluetoothAdapter defaultAdapter;
        StringBuilder sb = new StringBuilder("Equipo: ");
        PackageManager packageManager = activity.getPackageManager();
        sb.append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append(" · Android ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n\nTelefonía (módem): ");
        sb.append(packageManager.hasSystemFeature("android.hardware.telephony") ? "sí" : "NO").append("\nTarjeta SIM: ");
        TelephonyManager telephonyManager = (TelephonyManager) activity.getSystemService("phone");
        sb.append(telephonyManager == null ? "sin servicio" : estadoSim(telephonyManager.getSimState())).append('\n');
        TelecomManager telecomManager = (TelecomManager) activity.getSystemService("telecom");
        String defaultDialerPackage = "";
        if (telecomManager != null) {
            try {
                defaultDialerPackage = telecomManager.getDefaultDialerPackage();
            } catch (RuntimeException unused) {
            }
        }
        CharSequence charSequence = "ninguno";
        sb.append("Marcador del sistema: ").append((defaultDialerPackage == null || defaultDialerPackage.isEmpty()) ? "ninguno" : nombreApp(activity, defaultDialerPackage) + " (" + defaultDialerPackage + ")").append("\nPermisos de Nebulosa: Teléfono ");
        sb.append(tienePermiso(activity, "android.permission.CALL_PHONE") ? "sí" : "no").append(" · Estado del teléfono ").append(tienePermiso(activity, "android.permission.READ_PHONE_STATE") ? "sí" : "no").append("\n\nCuentas con las que Android puede llamar: ");
        List<PhoneAccountHandle> arrayList = telecomManager == null ? new ArrayList() : cuentasDeLlamada(telecomManager);
        sb.append(arrayList.size()).append('\n');
        for (PhoneAccountHandle phoneAccountHandle : arrayList) {
            sb.append("  • ").append(etiquetaCuenta(telecomManager, phoneAccountHandle)).append(" (").append(phoneAccountHandle.getComponentName().getPackageName()).append(")\n");
        }
        sb.append("\nBluetooth: ");
        try {
            defaultAdapter = BluetoothAdapter.getDefaultAdapter();
        } catch (RuntimeException unused2) {
            defaultAdapter = null;
        }
        if (defaultAdapter == null) {
            sb.append("este equipo no tiene\n");
        } else {
            sb.append(defaultAdapter.isEnabled() ? "activado" : "apagado").append('\n');
            try {
                StringBuilder sb2 = new StringBuilder();
                for (BluetoothDevice bluetoothDevice : defaultAdapter.getBondedDevices()) {
                    if (sb2.length() > 0) {
                        sb2.append(", ");
                    }
                    String name = bluetoothDevice.getName();
                    if (name == null) {
                        name = bluetoothDevice.getAddress();
                    }
                    sb2.append(name);
                }
                StringBuilder sbAppend = sb.append("Vinculados: ");
                if (sb2.length() != 0) {
                    charSequence = sb2;
                }
                sbAppend.append(charSequence).append('\n');
            } catch (SecurityException unused3) {
                sb.append("Vinculados: sin permiso Bluetooth\n");
            }
        }
        sb.append("\nApps relacionadas con llamadas o proyección del móvil:\n");
        int i = PERFIL_HFP_CLIENTE;
        String[] strArr = {"carplay", "carlink", "gearhead", "android auto", "androidauto", "autokit", "zlink", "hicar", "linphone", "zoiper", "sip", "dialer", "phone", "telefon", "teléfon", "bluetooth"};
        int i2 = 0;
        for (ResolveInfo resolveInfo : appsConIcono(activity)) {
            String str = resolveInfo.activityInfo.packageName;
            String string = resolveInfo.loadLabel(packageManager).toString();
            String lowerCase = (str + " " + string).toLowerCase(Locale.ROOT);
            int i3 = 0;
            while (i3 < i) {
                if (lowerCase.contains(strArr[i3])) {
                    sb.append("  • ").append(string).append(" (").append(str).append(")\n");
                    i2++;
                    break;
                }
                i3++;
                i = PERFIL_HFP_CLIENTE;
            }
            if (i2 >= 20) {
                break;
            }
            i = PERFIL_HFP_CLIENTE;
        }
        if (i2 == 0) {
            sb.append("  ninguna\n");
        }
        sb.append('\n');
        if (arrayList.isEmpty()) {
            sb.append("➜ Android no tiene ninguna cuenta con la que llamar: por eso el marcador dice que falta algo. Haría falta una SIM con voz en el Carlinkit, manos libres Bluetooth en su firmware o una app de llamadas por internet (SIP). Prueba «Elegir app de llamadas».\n");
        } else {
            sb.append("➜ Hay cuentas de llamada: prueba «Marcar un número» o un favorito. La primera vez elegirás cuenta y Nebulosa la recordará.\n");
        }
        return sb.toString();
    }

    private static String estadoSim(int i) {
        switch (i) {
            case 0:
                return "desconocido";
            case 1:
                return "no hay SIM";
            case 2:
                return "pide PIN";
            case 3:
                return "pide PUK";
            case 4:
                return "bloqueada por red";
            case 5:
                return "lista";
            case 6:
                return "no está lista";
            default:
                return "estado " + i;
        }
    }

    private static void probarHfp(Activity activity, final TextView textView, String str) {
        boolean profileProxy;
        final String str2 = str + "\nManos libres Bluetooth (HFP cliente): ";
        try {
            final BluetoothAdapter defaultAdapter = BluetoothAdapter.getDefaultAdapter();
            if (defaultAdapter == null) {
                textView.setText(str2 + "sin Bluetooth");
                return;
            }
            final boolean[] zArr = {false};
            final Handler handler = new Handler(Looper.getMainLooper());
            final Runnable runnable = new Runnable() { // from class: com.nebulosa.carlauncher.Telefono.9
                @Override // java.lang.Runnable
                public void run() {
                    boolean[] zArr2 = zArr;
                    if (zArr2[0]) {
                        return;
                    }
                    zArr2[0] = true;
                    textView.setText(str2 + "NO DISPONIBLE para apps: o no existe en este Android o este no deja usarlo. Nebulosa no puede usar el móvil como teléfono por Bluetooth.");
                }
            };
            try {
                profileProxy = defaultAdapter.getProfileProxy(activity, new BluetoothProfile.ServiceListener() { // from class: com.nebulosa.carlauncher.Telefono.10
                    @Override // android.bluetooth.BluetoothProfile.ServiceListener
                    public void onServiceDisconnected(int i) {
                    }

                    @Override // android.bluetooth.BluetoothProfile.ServiceListener
                    public void onServiceConnected(int i, BluetoothProfile bluetoothProfile) {
                        String str3;
                        boolean[] zArr2 = zArr;
                        if (zArr2[0]) {
                            return;
                        }
                        zArr2[0] = true;
                        handler.removeCallbacks(runnable);
                        try {
                            List<BluetoothDevice> connectedDevices = bluetoothProfile.getConnectedDevices();
                            if (connectedDevices == null || connectedDevices.isEmpty()) {
                                str3 = "EXISTE, pero no hay ningún móvil conectado por manos libres.";
                            } else {
                                StringBuilder sb = new StringBuilder();
                                for (BluetoothDevice bluetoothDevice : connectedDevices) {
                                    if (sb.length() > 0) {
                                        sb.append(", ");
                                    }
                                    String name = bluetoothDevice.getName();
                                    if (name == null) {
                                        name = bluetoothDevice.getAddress();
                                    }
                                    sb.append(name);
                                }
                                str3 = "EXISTE y está conectado con: " + ((Object) sb) + ".";
                            }
                        } catch (SecurityException unused) {
                            str3 = "EXISTE, pero falta el permiso Bluetooth para ver los móviles conectados.";
                        } catch (RuntimeException unused2) {
                            str3 = "EXISTE, pero Android no deja consultarlo.";
                        }
                        textView.setText(str2 + str3);
                        try {
                            defaultAdapter.closeProfileProxy(i, bluetoothProfile);
                        } catch (RuntimeException unused3) {
                        }
                    }
                }, PERFIL_HFP_CLIENTE);
            } catch (RuntimeException unused) {
                profileProxy = false;
            }
            if (!profileProxy) {
                zArr[0] = true;
                textView.setText(str2 + "NO DISPONIBLE para apps en este Android.");
            } else {
                handler.postDelayed(runnable, 4000L);
            }
        } catch (RuntimeException unused2) {
            textView.setText(str2 + "no se pudo comprobar");
        }
    }

    private static int dp(Context context, int i) {
        return Math.round(i * context.getResources().getDisplayMetrics().density);
    }
}
