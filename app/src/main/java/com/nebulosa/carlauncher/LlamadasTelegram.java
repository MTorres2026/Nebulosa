package com.nebulosa.carlauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.ContactsContract;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

/* JADX INFO: loaded from: classes.dex */
public final class LlamadasTelegram {
    private static final String K_CONTACTOS = "telegram_call_contactos_v1";
    private static final String K_DIRECTO = "telegram_call_directo_v1";
    private static final int MAX_CONTACTOS = 6;
    private static final String MIME_LLAMADA_VIDEO = "vnd.android.cursor.item/vnd.org.telegram.messenger.android.call.video";
    private static final String MIME_LLAMADA_VOZ = "vnd.android.cursor.item/vnd.org.telegram.messenger.android.call";
    private static final String PERM_LEER_CONTACTOS = "android.permission.READ_CONTACTS";
    private static final String PERM_LLAMAR = "android.permission.CALL_PHONE";
    private static final String PKG_TELEGRAM = "org.telegram.messenger";
    private static final String PKG_TELEGRAM_X = "org.thunderdog.challegram";
    static final int REQ_PERMISOS_DIRECTO = 4317;

    static final class Contacto {
        String nombre = "";
        String telefono = "";
        String usuario = "";

        Contacto() {
        }
    }

    private static final class ResultadoDirecto {
        int candidatas;
        String detalle;
        Uri uri;

        private ResultadoDirecto() {
            this.detalle = "";
        }
    }

    private LlamadasTelegram() {
    }

    public static void rellenarTarjeta(final Activity activity, LinearLayout linearLayout, int i, int i2, final Runnable runnable) {
        String str;
        List<Contacto> listLeerContactos = leerContactos(activity);
        boolean z = !paqueteTelegram(activity).isEmpty();
        boolean zDirectoActivado = directoActivado(activity);
        boolean zTienePermisosDirecto = tienePermisosDirecto(activity);
        if (!z) {
            anadirTexto(activity, linearLayout, "Telegram no se ve instalado en este Android. Instálalo e inicia sesión dentro del Carlinkit para probar las llamadas por internet.", i, 13.0f);
        } else if (listLeerContactos.isEmpty()) {
            anadirTexto(activity, linearLayout, "Añade a tus personas con su teléfono internacional (+34…) o su @usuario. Por defecto Nebulosa no lee tu agenda: esos datos se quedan guardados solo en esta tarjeta.", i, 13.0f);
        } else if (zDirectoActivado && zTienePermisosDirecto) {
            anadirTexto(activity, linearLayout, "Modo directo ACTIVO: un toque puede empezar a llamar si Telegram/Android encuentran la acción sincronizada. Configura y prueba solo parado.", i2, 12.5f);
        } else if (zDirectoActivado) {
            anadirTexto(activity, linearLayout, "Modo directo elegido, pero faltan permisos; de momento Telegram pedirá confirmar la llamada.", i2, 12.5f);
        } else {
            anadirTexto(activity, linearLayout, "Toca una persona y Telegram pedirá confirmar la llamada. Configura la tarjeta solo con el coche parado.", i2, 12.5f);
        }
        for (int i3 = 0; i3 < listLeerContactos.size(); i3 += 2) {
            LinearLayout linearLayout2 = new LinearLayout(activity);
            linearLayout2.setOrientation(0);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
            layoutParams.topMargin = dp(activity, 6);
            linearLayout2.setLayoutParams(layoutParams);
            linearLayout.addView(linearLayout2);
            linearLayout2.addView(crearBotonContacto(activity, listLeerContactos.get(i3), runnable));
            int i4 = i3 + 1;
            if (i4 < listLeerContactos.size()) {
                linearLayout2.addView(crearBotonContacto(activity, listLeerContactos.get(i4), runnable));
            } else {
                View view = new View(activity);
                view.setVisibility(4);
                view.setLayoutParams(new LinearLayout.LayoutParams(0, dp(activity, 64), 1.0f));
                linearLayout2.addView(view);
            }
        }
        LinearLayout linearLayout3 = new LinearLayout(activity);
        linearLayout3.setOrientation(0);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = dp(activity, 8);
        linearLayout3.setLayoutParams(layoutParams2);
        linearLayout.addView(linearLayout3);
        Button buttonCrearBotonAccion = crearBotonAccion(activity, "+ Persona");
        buttonCrearBotonAccion.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.LlamadasTelegram.1
            @Override // android.view.View.OnClickListener
            public void onClick(View view2) {
                if (LlamadasTelegram.leerContactos(activity).size() < 6) {
                    LlamadasTelegram.editarContacto(activity, null, runnable);
                } else {
                    Toast.makeText(activity, "La tarjeta admite hasta 6 personas", 1).show();
                }
            }
        });
        linearLayout3.addView(buttonCrearBotonAccion);
        Button buttonCrearBotonAccion2 = crearBotonAccion(activity, z ? "Abrir Telegram" : "Instalar Telegram");
        buttonCrearBotonAccion2.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.LlamadasTelegram.2
            @Override // android.view.View.OnClickListener
            public void onClick(View view2) {
                LlamadasTelegram.abrirTelegram(activity);
            }
        });
        linearLayout3.addView(buttonCrearBotonAccion2);
        Button buttonCrearBotonAccion3 = crearBotonAccion(activity, "Ayuda");
        buttonCrearBotonAccion3.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.LlamadasTelegram.3
            @Override // android.view.View.OnClickListener
            public void onClick(View view2) {
                LlamadasTelegram.mostrarAyuda(activity);
            }
        });
        linearLayout3.addView(buttonCrearBotonAccion3);
        LinearLayout linearLayout4 = new LinearLayout(activity);
        linearLayout4.setOrientation(0);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams3.topMargin = dp(activity, 4);
        linearLayout4.setLayoutParams(layoutParams3);
        linearLayout.addView(linearLayout4);
        if (zDirectoActivado) {
            str = zTienePermisosDirecto ? "Directo: Sí" : "Directo: permisos";
        } else {
            str = "Directo: No";
        }
        Button buttonCrearBotonAccion4 = crearBotonAccion(activity, str);
        buttonCrearBotonAccion4.setContentDescription("Modo directo experimental sin confirmación de Telegram. ".concat(zDirectoActivado ? "Actualmente activado" : "Actualmente desactivado"));
        buttonCrearBotonAccion4.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.LlamadasTelegram.4
            @Override // android.view.View.OnClickListener
            public void onClick(View view2) {
                if (!LlamadasTelegram.directoActivado(activity) || !LlamadasTelegram.tienePermisosDirecto(activity)) {
                    LlamadasTelegram.confirmarActivarDirecto(activity, runnable);
                    return;
                }
                LlamadasTelegram.fijarDirecto(activity, false);
                Toast.makeText(activity, "Modo directo desactivado. Telegram volverá a pedir confirmación.", 1).show();
                Runnable runnable2 = runnable;
                if (runnable2 != null) {
                    runnable2.run();
                }
            }
        });
        linearLayout4.addView(buttonCrearBotonAccion4);
        Button buttonCrearBotonAccion5 = crearBotonAccion(activity, "Diagnóstico");
        buttonCrearBotonAccion5.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.LlamadasTelegram.5
            @Override // android.view.View.OnClickListener
            public void onClick(View view2) {
                LlamadasTelegram.mostrarDiagnostico(activity);
            }
        });
        linearLayout4.addView(buttonCrearBotonAccion5);
        Button buttonCrearBotonAccion6 = crearBotonAccion(activity, "Historial");
        buttonCrearBotonAccion6.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.LlamadasTelegram.6
            @Override // android.view.View.OnClickListener
            public void onClick(View view2) {
                LlamadasTelegram.abrirHistorial(activity);
            }
        });
        linearLayout4.addView(buttonCrearBotonAccion6);
    }

    public static boolean tieneContactos(Context context) {
        return !leerContactos(context).isEmpty();
    }

    public static void alPulsarTelefono(final Activity activity, final Runnable runnable, final Runnable runnable2) {
        List<Contacto> listLeerContactos = leerContactos(activity);
        if (listLeerContactos.size() == 1) {
            llamar(activity, listLeerContactos.get(0), false);
            return;
        }
        ArrayList arrayList = new ArrayList();
        final ArrayList arrayList2 = new ArrayList();
        for (Contacto contacto : listLeerContactos) {
            String strDetalleContacto = detalleContacto(contacto);
            arrayList.add("📞 " + contacto.nombre + (strDetalleContacto.isEmpty() ? "" : " · " + strDetalleContacto));
            arrayList2.add(contacto);
        }
        arrayList.add("➕ Añadir persona");
        arrayList2.add("add");
        arrayList.add(paqueteTelegram(activity).isEmpty() ? "Instalar Telegram" : "Abrir Telegram");
        arrayList2.add("open");
        if (!paqueteTelegram(activity).isEmpty()) {
            arrayList.add("Historial de llamadas de Telegram");
            arrayList2.add("history");
        }
        arrayList.add("Marcador del sistema");
        arrayList2.add("dial");
        new AlertDialog.Builder(activity).setTitle(listLeerContactos.isEmpty() ? "Teléfono" : "Llamar con Telegram").setItems((CharSequence[]) arrayList.toArray(new CharSequence[0]), new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.LlamadasTelegram.7
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                Object obj = arrayList2.get(i);
                if (obj instanceof Contacto) {
                    LlamadasTelegram.llamar(activity, (Contacto) obj, false);
                    return;
                }
                if ("add".equals(obj)) {
                    if (LlamadasTelegram.leerContactos(activity).size() < 6) {
                        LlamadasTelegram.editarContacto(activity, null, runnable);
                        return;
                    } else {
                        Toast.makeText(activity, "La tarjeta admite hasta 6 personas", 1).show();
                        return;
                    }
                }
                if ("open".equals(obj)) {
                    LlamadasTelegram.abrirTelegram(activity);
                    return;
                }
                if ("history".equals(obj)) {
                    LlamadasTelegram.abrirHistorial(activity);
                    return;
                }
                if ("dial".equals(obj)) {
                    Runnable runnable3 = runnable2;
                    if (runnable3 == null) {
                        LlamadasTelegram.abrirMarcadorSistema(activity);
                    } else {
                        runnable3.run();
                    }
                }
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void abrirMarcadorSistema(Activity activity) {
        try {
            Intent intent = new Intent("android.intent.action.DIAL");
            intent.addFlags(268435456);
            activity.startActivity(intent);
        } catch (Exception unused) {
            Toast.makeText(activity, "No hay app de teléfono", 1).show();
        }
    }

    private static Button crearBotonContacto(final Activity activity, final Contacto contacto, final Runnable runnable) {
        Button button = new Button(activity);
        String strDetalleContacto = detalleContacto(contacto);
        button.setText("📞 " + contacto.nombre + (strDetalleContacto.isEmpty() ? "" : "\n" + strDetalleContacto));
        button.setAllCaps(false);
        button.setTextSize(15.0f);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setMaxLines(2);
        button.setContentDescription("Llamar con Telegram a " + contacto.nombre + ". Mantén pulsado para más opciones");
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, dp(activity, 64), 1.0f);
        layoutParams.setMargins(dp(activity, 3), 0, dp(activity, 3), 0);
        button.setLayoutParams(layoutParams);
        button.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.LlamadasTelegram.8
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                LlamadasTelegram.llamar(activity, contacto, false);
            }
        });
        button.setOnLongClickListener(new View.OnLongClickListener() { // from class: com.nebulosa.carlauncher.LlamadasTelegram.9
            @Override // android.view.View.OnLongClickListener
            public boolean onLongClick(View view) {
                LlamadasTelegram.mostrarOpciones(activity, contacto, runnable);
                return true;
            }
        });
        return button;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void mostrarOpciones(final Activity activity, final Contacto contacto, final Runnable runnable) {
        new AlertDialog.Builder(activity).setTitle(contacto.nombre).setItems(new String[]{"Llamada de voz", "Videollamada", "Abrir perfil en Telegram", "Editar", "Eliminar"}, new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.LlamadasTelegram.10
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                if (i == 0) {
                    LlamadasTelegram.llamar(activity, contacto, false);
                    return;
                }
                if (i == 1) {
                    LlamadasTelegram.llamar(activity, contacto, true);
                    return;
                }
                if (i == 2) {
                    LlamadasTelegram.abrirPerfil(activity, contacto);
                } else if (i == 3) {
                    LlamadasTelegram.editarContacto(activity, contacto, runnable);
                } else if (i == 4) {
                    LlamadasTelegram.confirmarEliminar(activity, contacto, runnable);
                }
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    static void llamar(Activity activity, Contacto contacto, boolean z) {
        String strPaqueteTelegram = paqueteTelegram(activity);
        if (directoActivado(activity) && PKG_TELEGRAM.equals(strPaqueteTelegram) && !contacto.telefono.isEmpty()) {
            if (tienePermisosDirecto(activity)) {
                if (intentarLlamadaDirecta(activity, contacto, z)) {
                    return;
                } else {
                    Toast.makeText(activity, "El modo directo no ha encontrado una acción única; abro la confirmación de Telegram.", 1).show();
                }
            } else {
                Toast.makeText(activity, "Faltan permisos del modo directo; uso la confirmación de Telegram.", 1).show();
            }
        }
        Intent intent = new Intent("android.intent.action.VIEW", uriLlamada(contacto, z));
        if (!strPaqueteTelegram.isEmpty()) {
            intent.setPackage(strPaqueteTelegram);
        }
        intent.addFlags(268435456);
        try {
            if (intent.resolveActivity(activity.getPackageManager()) == null) {
                mostrarNoInstalado(activity);
            } else {
                activity.startActivity(intent);
                Toast.makeText(activity, "Abriendo Telegram…", 0).show();
            }
        } catch (Exception unused) {
            if (abrirPerfil(activity, contacto)) {
                return;
            }
            mostrarNoInstalado(activity);
        }
    }

    public static boolean directoActivado(Context context) {
        return Tema.prefs(context).getBoolean(K_DIRECTO, false);
    }

    public static void fijarDirecto(Context context, boolean z) {
        Tema.prefs(context).edit().putBoolean(K_DIRECTO, z).apply();
    }

    public static boolean tienePermisosDirecto(Context context) {
        return tienePermiso(context, PERM_LEER_CONTACTOS) && tienePermiso(context, PERM_LLAMAR);
    }

    private static boolean tienePermiso(Context context, String str) {
        try {
            return context.checkSelfPermission(str) == 0;
        } catch (Exception unused) {
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void confirmarActivarDirecto(final Activity activity, final Runnable runnable) {
        if (!PKG_TELEGRAM.equals(paqueteTelegram(activity))) {
            Toast.makeText(activity, "El modo directo necesita la app oficial de Telegram instalada en este Android.", 1).show();
        } else {
            new AlertDialog.Builder(activity).setTitle("Modo directo experimental").setMessage("Está pensado para intentar saltarse la confirmación «Call / Cancel» de Telegram.\n\nSi lo activas, al llamar Nebulosa consultará en ContactsContract solo si Telegram ha sincronizado una acción «Telegram Voice/Video Call» para los números que ya has guardado en esta tarjeta. No mostrará tu agenda ni enviará contactos a ningún sitio.\n\nAndroid pedirá Contactos y Teléfono porque Telegram protege esa entrada con el permiso de llamar. Nebulosa no usará ese permiso para hacer llamadas a la red telefónica normal.\n\nSi funciona, tocar una persona puede empezar a llamar. Actívalo y pruébalo solo con el coche parado. Para que la acción exista, Telegram también necesita su permiso de Contactos y haber sincronizado a esa persona en este Carlinkit; el botón Diagnóstico lo comprueba. Si no hay una única acción o Android/Telegram lo bloquean, Nebulosa volverá automáticamente al modo con confirmación.").setPositiveButton("Activar", new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.LlamadasTelegram.11
                @Override // android.content.DialogInterface.OnClickListener
                public void onClick(DialogInterface dialogInterface, int i) {
                    LlamadasTelegram.fijarDirecto(activity, true);
                    if (!LlamadasTelegram.tienePermisosDirecto(activity)) {
                        LlamadasTelegram.pedirPermisosDirecto(activity);
                        return;
                    }
                    Toast.makeText(activity, "Modo directo activado. Haz la primera prueba parado.", 1).show();
                    Runnable runnable2 = runnable;
                    if (runnable2 != null) {
                        runnable2.run();
                    }
                }
            }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void pedirPermisosDirecto(Activity activity) {
        try {
            activity.requestPermissions(new String[]{PERM_LEER_CONTACTOS, PERM_LLAMAR}, REQ_PERMISOS_DIRECTO);
        } catch (Exception unused) {
            Toast.makeText(activity, "Android no ha permitido pedir los permisos del modo directo.", 1).show();
        }
    }

    private static boolean intentarLlamadaDirecta(Activity activity, Contacto contacto, boolean z) {
        ResultadoDirecto resultadoDirectoBuscarAccionDirecta = buscarAccionDirecta(activity, contacto, z);
        if (resultadoDirectoBuscarAccionDirecta.uri == null) {
            return false;
        }
        try {
            Intent intent = new Intent("android.intent.action.VIEW");
            intent.setDataAndType(resultadoDirectoBuscarAccionDirecta.uri, z ? MIME_LLAMADA_VIDEO : MIME_LLAMADA_VOZ);
            intent.setPackage(PKG_TELEGRAM);
            intent.addFlags(268435457);
            activity.startActivity(intent);
            Toast.makeText(activity, z ? "Iniciando videollamada de Telegram…" : "Llamando con Telegram…", 0).show();
            return true;
        } catch (Exception unused) {
            return false;
        }
    }

    private static ResultadoDirecto buscarAccionDirecta(Context context, Contacto contacto, boolean z) {
        ResultadoDirecto resultadoDirecto = new ResultadoDirecto();
        if (contacto == null || contacto.telefono.isEmpty()) {
            resultadoDirecto.detalle = "sin teléfono; el modo directo necesita el número";
            return resultadoDirecto;
        }
        if (!tienePermisosDirecto(context)) {
            resultadoDirecto.detalle = "faltan permisos de Contactos y/o Teléfono";
            return resultadoDirecto;
        }
        String strReplaceAll = contacto.telefono.replaceAll("[^0-9]", "");
        if (strReplaceAll.length() < 7) {
            resultadoDirecto.detalle = "número no válido para buscar la acción";
            return resultadoDirecto;
        }
        String str = z ? MIME_LLAMADA_VIDEO : MIME_LLAMADA_VOZ;
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        LinkedHashSet linkedHashSet = new LinkedHashSet();
        LinkedHashSet linkedHashSet2 = new LinkedHashSet();
        try {
            ContentResolver contentResolver = context.getContentResolver();
            buscarRawContactsTelegram(contentResolver, linkedHashSet, linkedHashSet2, "account_type=? AND deleted=0 AND sync1=?", new String[]{PKG_TELEGRAM, strReplaceAll});
            int i = 9;
            if (linkedHashSet.isEmpty() && strReplaceAll.length() > 9) {
                buscarRawContactsTelegram(contentResolver, linkedHashSet, linkedHashSet2, "account_type=? AND deleted=0 AND sync1 LIKE ?", new String[]{PKG_TELEGRAM, "%" + strReplaceAll.substring(strReplaceAll.length() - 9)});
            }
            Iterator it = linkedHashSet.iterator();
            while (it.hasNext()) {
                anadirAccionesDirectas(contentResolver, linkedHashMap, "raw_contact_id", ((Long) it.next()).longValue(), str);
                i = i;
            }
            int i2 = i;
            buscarContactosPorTelefono(contentResolver, linkedHashSet2, contacto.telefono);
            buscarContactosPorTelefono(contentResolver, linkedHashSet2, strReplaceAll);
            if (strReplaceAll.length() > i2) {
                buscarContactosPorTelefono(contentResolver, linkedHashSet2, strReplaceAll.substring(strReplaceAll.length() - i2));
            }
            Iterator it2 = linkedHashSet2.iterator();
            while (it2.hasNext()) {
                anadirAccionesDirectas(contentResolver, linkedHashMap, "contact_id", ((Long) it2.next()).longValue(), str);
            }
            resultadoDirecto.candidatas = linkedHashMap.size();
            if (linkedHashMap.size() == 1) {
                resultadoDirecto.uri = (Uri) linkedHashMap.values().iterator().next();
                resultadoDirecto.detalle = "acción directa lista";
            } else if (linkedHashMap.isEmpty()) {
                resultadoDirecto.detalle = "Telegram no ha sincronizado una acción para ese número";
            } else {
                resultadoDirecto.detalle = "hay varias acciones para ese número; no elijo a ciegas";
            }
            return resultadoDirecto;
        } catch (SecurityException unused) {
            resultadoDirecto.detalle = "Android no ha permitido consultar la acción de Telegram";
            return resultadoDirecto;
        } catch (Exception unused2) {
            resultadoDirecto.detalle = "error al consultar la acción de Telegram";
            return resultadoDirecto;
        }
    }

    private static void buscarRawContactsTelegram(ContentResolver contentResolver, LinkedHashSet<Long> linkedHashSet, LinkedHashSet<Long> linkedHashSet2, String str, String[] strArr) {
        try {
            Cursor cursorQuery = contentResolver.query(ContactsContract.RawContacts.CONTENT_URI, new String[]{"_id", "contact_id"}, str, strArr, null);
            if (cursorQuery != null) {
                int columnIndex = cursorQuery.getColumnIndex("_id");
                int columnIndex2 = cursorQuery.getColumnIndex("contact_id");
                while (cursorQuery.moveToNext()) {
                    if (columnIndex >= 0) {
                        linkedHashSet.add(Long.valueOf(cursorQuery.getLong(columnIndex)));
                    }
                    if (columnIndex2 >= 0) {
                        linkedHashSet2.add(Long.valueOf(cursorQuery.getLong(columnIndex2)));
                    }
                }
                cerrarCursor(cursorQuery);
                return;
            }
            cerrarCursor(cursorQuery);
        } catch (Throwable th) {
            cerrarCursor(null);
            throw th;
        }
    }

    private static void buscarContactosPorTelefono(ContentResolver contentResolver, LinkedHashSet<Long> linkedHashSet, String str) {
        if (str == null || str.isEmpty()) {
            return;
        }
        try {
            Cursor cursorQuery = contentResolver.query(Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(str)), new String[]{"_id"}, null, null, null);
            if (cursorQuery != null) {
                int columnIndex = cursorQuery.getColumnIndex("_id");
                while (cursorQuery.moveToNext()) {
                    if (columnIndex >= 0) {
                        linkedHashSet.add(Long.valueOf(cursorQuery.getLong(columnIndex)));
                    }
                }
                cerrarCursor(cursorQuery);
                return;
            }
            cerrarCursor(cursorQuery);
        } catch (Throwable th) {
            cerrarCursor(null);
            throw th;
        }
    }

    private static void anadirAccionesDirectas(ContentResolver contentResolver, LinkedHashMap<Long, Uri> linkedHashMap, String str, long j, String str2) {
        try {
            Cursor cursorQuery = contentResolver.query(ContactsContract.Data.CONTENT_URI, new String[]{"_id"}, str + "=? AND mimetype=?", new String[]{String.valueOf(j), str2}, null);
            if (cursorQuery == null) {
                cerrarCursor(cursorQuery);
                return;
            }
            int columnIndex = cursorQuery.getColumnIndex("_id");
            while (cursorQuery.moveToNext()) {
                if (columnIndex >= 0) {
                    long j2 = cursorQuery.getLong(columnIndex);
                    linkedHashMap.put(Long.valueOf(j2), ContentUris.withAppendedId(ContactsContract.Data.CONTENT_URI, j2));
                }
            }
            cerrarCursor(cursorQuery);
        } catch (Throwable th) {
            cerrarCursor(null);
            throw th;
        }
    }

    private static void cerrarCursor(Cursor cursor) {
        if (cursor != null) {
            try {
                cursor.close();
            } catch (Exception unused) {
            }
        }
    }

    static Uri uriLlamada(Contacto contacto, boolean z) {
        String str;
        Uri.Builder builderAuthority = new Uri.Builder().scheme("tg").authority("call");
        if (!contacto.usuario.isEmpty()) {
            str = contacto.usuario;
        } else {
            str = contacto.nombre;
        }
        if (!str.isEmpty()) {
            builderAuthority.appendQueryParameter("name", str);
        }
        if (!contacto.telefono.isEmpty()) {
            builderAuthority.appendQueryParameter("phone", contacto.telefono);
        }
        if (z) {
            builderAuthority.appendQueryParameter("format", "video");
        }
        return builderAuthority.build();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean abrirPerfil(Activity activity, Contacto contacto) {
        String str;
        if (!contacto.usuario.isEmpty()) {
            str = "tg://resolve?domain=" + Uri.encode(contacto.usuario) + "&profile";
        } else if (!contacto.telefono.isEmpty()) {
            str = "tg://resolve?phone=" + Uri.encode(contacto.telefono) + "&profile";
        } else {
            Toast.makeText(activity, "Esa persona no tiene teléfono ni @usuario", 1).show();
            return false;
        }
        Intent intent = new Intent("android.intent.action.VIEW", Uri.parse(str));
        String strPaqueteTelegram = paqueteTelegram(activity);
        if (!strPaqueteTelegram.isEmpty()) {
            intent.setPackage(strPaqueteTelegram);
        }
        intent.addFlags(268435456);
        try {
            if (intent.resolveActivity(activity.getPackageManager()) == null) {
                return false;
            }
            activity.startActivity(intent);
            return true;
        } catch (Exception unused) {
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void abrirTelegram(Activity activity) {
        String strPaqueteTelegram = paqueteTelegram(activity);
        if (strPaqueteTelegram.isEmpty()) {
            mostrarNoInstalado(activity);
            return;
        }
        try {
            Intent launchIntentForPackage = activity.getPackageManager().getLaunchIntentForPackage(strPaqueteTelegram);
            if (launchIntentForPackage == null) {
                launchIntentForPackage = new Intent("android.intent.action.VIEW", Uri.parse("tg://resolve?domain=Telegram"));
                launchIntentForPackage.setPackage(strPaqueteTelegram);
            }
            launchIntentForPackage.addFlags(268435456);
            activity.startActivity(launchIntentForPackage);
        } catch (Exception unused) {
            Toast.makeText(activity, "No he podido abrir Telegram", 1).show();
        }
    }

    private static void mostrarNoInstalado(final Activity activity) {
        new AlertDialog.Builder(activity).setTitle("Telegram no está disponible").setMessage("Para probar esta vía, Telegram debe estar instalado e iniciado dentro del Carlinkit, con internet del punto de acceso del teléfono.\n\nNebulosa solo abre Telegram; la llamada, el altavoz y el micrófono los gestionan Telegram y el Carlinkit.").setPositiveButton("Instalar", new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.LlamadasTelegram.12
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                LlamadasTelegram.abrirInstalador(activity);
            }
        }).setNegativeButton("Ahora no", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void abrirInstalador(Activity activity) {
        try {
            try {
                Intent intent = new Intent("android.intent.action.VIEW", Uri.parse("market://details?id=org.telegram.messenger"));
                intent.addFlags(268435456);
                activity.startActivity(intent);
            } catch (Exception unused) {
                Toast.makeText(activity, "Instala Telegram desde la tienda de aplicaciones", 1).show();
            }
        } catch (Exception unused2) {
            Intent intent2 = new Intent("android.intent.action.VIEW", Uri.parse("https://play.google.com/store/apps/details?id=org.telegram.messenger"));
            intent2.addFlags(268435456);
            activity.startActivity(intent2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void abrirHistorial(Activity activity) {
        String strPaqueteTelegram = paqueteTelegram(activity);
        if (strPaqueteTelegram.isEmpty()) {
            mostrarNoInstalado(activity);
            return;
        }
        try {
            Intent intent = new Intent("android.intent.action.VIEW", Uri.parse("tg://calllog"));
            intent.setPackage(strPaqueteTelegram);
            intent.addFlags(268435456);
            if (intent.resolveActivity(activity.getPackageManager()) == null) {
                abrirTelegram(activity);
            } else {
                activity.startActivity(intent);
            }
        } catch (Exception unused) {
            abrirTelegram(activity);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void mostrarDiagnostico(final Activity activity) {
        String strPaqueteTelegram = paqueteTelegram(activity);
        List<Contacto> listLeerContactos = leerContactos(activity);
        boolean zDirectoActivado = directoActivado(activity);
        StringBuilder sb = new StringBuilder("Telegram oficial: ");
        sb.append(versionPaquete(activity, PKG_TELEGRAM)).append("\nTelegram X: ");
        sb.append(versionPaquete(activity, PKG_TELEGRAM_X)).append("\nPaquete que abrirá Nebulosa: ");
        if (strPaqueteTelegram.isEmpty()) {
            strPaqueteTelegram = "ninguno";
        }
        sb.append(strPaqueteTelegram).append("\n\nModo directo: ");
        sb.append(zDirectoActivado ? "activado" : "desactivado").append("\nPermiso Contactos: ");
        sb.append(tienePermiso(activity, PERM_LEER_CONTACTOS) ? "sí" : "no").append("\nPermiso Teléfono: ");
        sb.append(tienePermiso(activity, PERM_LLAMAR) ? "sí" : "no").append("\n\n");
        if (listLeerContactos.isEmpty()) {
            sb.append("Todavía no hay personas guardadas en esta tarjeta.\n");
        } else {
            sb.append("Personas guardadas:\n");
            for (Contacto contacto : listLeerContactos) {
                sb.append("• ").append(contacto.nombre);
                String strDetalleContacto = detalleContacto(contacto);
                if (!strDetalleContacto.isEmpty()) {
                    sb.append(" (").append(strDetalleContacto).append(")");
                }
                sb.append(": ");
                if (contacto.telefono.isEmpty()) {
                    sb.append("el directo necesita teléfono; se usará tg://call por @usuario");
                } else if (!zDirectoActivado) {
                    sb.append("directo desactivado; se usará la confirmación de Telegram");
                } else {
                    ResultadoDirecto resultadoDirectoBuscarAccionDirecta = buscarAccionDirecta(activity, contacto, false);
                    sb.append(resultadoDirectoBuscarAccionDirecta.detalle).append(" (").append(resultadoDirectoBuscarAccionDirecta.candidatas).append(")");
                }
                sb.append("\n");
            }
        }
        sb.append("\nQué hacer según el resultado:\n• «acción directa lista (1)»: prueba un toque, parado.\n• «no sincronizada (0)»: concede a Telegram el permiso de Contactos de Android dentro del Carlinkit, abre Contactos en Telegram y deja que termine de cargar/sincronizar; confirma que esa persona está en Telegram y que el número guardado aquí coincide.\n• «varias»: Nebulosa no elige una cuenta/contacto a ciegas y usa la confirmación normal.\n• Si tg://call abre búsqueda o «nuevo contacto», Telegram aún no identifica a esa persona entre sus contactos internos.\n\nEste diagnóstico no prueba todavía altavoz ni micrófono del coche: eso solo se sabe haciendo una llamada Telegram real, parado.");
        new AlertDialog.Builder(activity).setTitle("Diagnóstico Telegram").setMessage(sb.toString()).setPositiveButton("Vale", (DialogInterface.OnClickListener) null).setNeutralButton("Historial", new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.LlamadasTelegram.14
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                LlamadasTelegram.abrirHistorial(activity);
            }
        }).setNegativeButton("Abrir Telegram", new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.LlamadasTelegram.13
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                LlamadasTelegram.abrirTelegram(activity);
            }
        }).show();
    }

    private static String versionPaquete(Context context, String str) {
        long longVersionCode;
        if (!estaInstalado(context, str)) {
            return "no instalado o no visible";
        }
        try {
            PackageInfo packageInfo = context.getPackageManager().getPackageInfo(str, 0);
            if (Build.VERSION.SDK_INT >= 28) {
                longVersionCode = packageInfo.getLongVersionCode();
            } else {
                longVersionCode = packageInfo.versionCode;
            }
            return (packageInfo.versionName == null ? "sin nombre" : packageInfo.versionName) + " (" + longVersionCode + ")";
        } catch (Exception unused) {
            return "instalado; versión no leída";
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void mostrarAyuda(Activity activity) {
        new AlertDialog.Builder(activity).setTitle("Llamadas con Telegram").setMessage("Cómo prepararlo (con el coche parado):\n\n1. Instala Telegram dentro del Carlinkit e inicia sesión.\n2. Deja que Telegram cargue tus contactos y comprueba manualmente que puedes llamar a esa persona.\n3. Aquí, añade a la persona con el nombre tal como aparece en Telegram y, sobre todo, su teléfono internacional (+34…). El @usuario es opcional.\n\nAl tocar su botón, Telegram busca a esa persona y muestra su confirmación de llamada. Si no la encuentra entre sus contactos, puede abrir la búsqueda o proponer guardar el número; haz esa primera comprobación parado. La otra persona también debe usar Telegram: esto no llama a la red telefónica normal.\n\nEl botón «Directo» es opcional y experimental: intenta usar la acción de llamada que Telegram puede sincronizar en Android para saltarse su confirmación. Solo entonces Nebulosa consulta esa acción para los números ya guardados aquí; con el modo normal no lee tu agenda. Si no aparece una única acción, vuelve automáticamente a la confirmación.\n\nNebulosa no hace la llamada VoIP por sí misma. El sonido y el micrófono dependerán de cómo el Carlinkit entregue el audio de Telegram al coche.").setPositiveButton("Vale", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void editarContacto(final Activity activity, final Contacto contacto, final Runnable runnable) {
        LinearLayout linearLayout = new LinearLayout(activity);
        linearLayout.setOrientation(1);
        int iDp = dp(activity, 18);
        linearLayout.setPadding(iDp, dp(activity, 8), iDp, 0);
        final EditText editTextCrearCampo = crearCampo(activity, linearLayout, "Nombre, tal como aparece en Telegram", 8192);
        final EditText editTextCrearCampo2 = crearCampo(activity, linearLayout, "Teléfono internacional: +34 600 123 456 (recomendado)", 3);
        final EditText editTextCrearCampo3 = crearCampo(activity, linearLayout, "@usuario de Telegram (opcional)", 1);
        TextView textView = new TextView(activity);
        textView.setText("Hace falta el teléfono o el @usuario. Si escribes un móvil español de 9 cifras sin prefijo, Nebulosa añadirá +34.");
        textView.setTextSize(12.5f);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(activity, 6);
        textView.setLayoutParams(layoutParams);
        linearLayout.addView(textView);
        if (contacto != null) {
            editTextCrearCampo.setText(contacto.nombre);
            editTextCrearCampo2.setText(contacto.telefono);
            editTextCrearCampo3.setText(contacto.usuario.isEmpty() ? "" : "@" + contacto.usuario);
        }
        final AlertDialog alertDialogCreate = new AlertDialog.Builder(activity).setTitle(contacto == null ? "Añadir persona" : "Editar persona").setView(linearLayout).setPositiveButton("Guardar", (DialogInterface.OnClickListener) null).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).create();
        alertDialogCreate.show();
        alertDialogCreate.getButton(-1).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.LlamadasTelegram.15
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                String strTrim = editTextCrearCampo.getText().toString().trim();
                String strTrim2 = editTextCrearCampo2.getText().toString().trim();
                String strTrim3 = editTextCrearCampo3.getText().toString().trim();
                String strNormalizarTelefono = LlamadasTelegram.normalizarTelefono(strTrim2);
                String strNormalizarUsuario = LlamadasTelegram.normalizarUsuario(strTrim3);
                if (strTrim.isEmpty()) {
                    editTextCrearCampo.setError("Escribe un nombre");
                    editTextCrearCampo.requestFocus();
                    return;
                }
                if (!strTrim2.isEmpty() && strNormalizarTelefono.isEmpty()) {
                    editTextCrearCampo2.setError("Usa el formato internacional, por ejemplo +34 600 123 456");
                    editTextCrearCampo2.requestFocus();
                    return;
                }
                if (!strTrim3.isEmpty() && strNormalizarUsuario.isEmpty()) {
                    editTextCrearCampo3.setError("El @usuario no parece válido");
                    editTextCrearCampo3.requestFocus();
                    return;
                }
                if (!strNormalizarTelefono.isEmpty() || !strNormalizarUsuario.isEmpty()) {
                    List listLeerContactos = LlamadasTelegram.leerContactos(activity);
                    Contacto contacto2 = contacto;
                    if (contacto2 == null) {
                        if (listLeerContactos.size() >= 6) {
                            Toast.makeText(activity, "La tarjeta admite hasta 6 personas", 1).show();
                            return;
                        } else {
                            contacto2 = new Contacto();
                            listLeerContactos.add(contacto2);
                        }
                    }
                    contacto2.nombre = strTrim;
                    contacto2.telefono = strNormalizarTelefono;
                    contacto2.usuario = strNormalizarUsuario;
                    LlamadasTelegram.guardarContactos(activity, listLeerContactos);
                    alertDialogCreate.dismiss();
                    Toast.makeText(activity, "Persona guardada en la tarjeta Telegram", 0).show();
                    Runnable runnable2 = runnable;
                    if (runnable2 != null) {
                        runnable2.run();
                        return;
                    }
                    return;
                }
                Toast.makeText(activity, "Añade el teléfono o el @usuario", 1).show();
                editTextCrearCampo2.requestFocus();
            }
        });
    }

    private static EditText crearCampo(Activity activity, LinearLayout linearLayout, String str, int i) {
        EditText editText = new EditText(activity);
        editText.setHint(str);
        editText.setSingleLine(true);
        editText.setInputType(i);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(activity, 7);
        editText.setLayoutParams(layoutParams);
        linearLayout.addView(editText);
        return editText;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void confirmarEliminar(final Activity activity, final Contacto contacto, final Runnable runnable) {
        new AlertDialog.Builder(activity).setTitle("Eliminar de la tarjeta").setMessage("Se quitará «" + contacto.nombre + "» de Nebulosa. No se borra nada de Telegram.").setPositiveButton("Eliminar", new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.LlamadasTelegram.16
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                List listLeerContactos = LlamadasTelegram.leerContactos(activity);
                for (int size = listLeerContactos.size() - 1; size >= 0; size--) {
                    Contacto contacto2 = (Contacto) listLeerContactos.get(size);
                    if (contacto2.nombre.equals(contacto.nombre) && contacto2.telefono.equals(contacto.telefono) && contacto2.usuario.equals(contacto.usuario)) {
                        listLeerContactos.remove(size);
                        break;
                    }
                }
                LlamadasTelegram.guardarContactos(activity, listLeerContactos);
                Runnable runnable2 = runnable;
                if (runnable2 != null) {
                    runnable2.run();
                }
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static List<Contacto> leerContactos(Context context) {
        ArrayList arrayList = new ArrayList();
        String string = Tema.prefs(context).getString(K_CONTACTOS, "");
        if (string != null && !string.isEmpty()) {
            for (String str : string.split("\n")) {
                if (!str.isEmpty()) {
                    String[] strArrSplit = str.split("\t", -1);
                    if (strArrSplit.length < 3) {
                        continue;
                    } else {
                        Contacto contacto = new Contacto();
                        contacto.nombre = Uri.decode(strArrSplit[0]).trim();
                        contacto.telefono = normalizarTelefono(Uri.decode(strArrSplit[1]));
                        contacto.usuario = normalizarUsuario(Uri.decode(strArrSplit[2]));
                        if (!contacto.nombre.isEmpty() && (!contacto.telefono.isEmpty() || !contacto.usuario.isEmpty())) {
                            arrayList.add(contacto);
                            if (arrayList.size() >= 6) {
                                break;
                            }
                        }
                    }
                }
            }
        }
        return arrayList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void guardarContactos(Context context, List<Contacto> list) {
        StringBuilder sb = new StringBuilder();
        for (Contacto contacto : list) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(Uri.encode(contacto.nombre)).append('\t').append(Uri.encode(contacto.telefono)).append('\t').append(Uri.encode(contacto.usuario));
        }
        Tema.prefs(context).edit().putString(K_CONTACTOS, sb.toString()).apply();
    }

    static String normalizarTelefono(String str) {
        if (str == null) {
            return "";
        }
        String strReplaceAll = str.trim().replaceAll("[\\s\\-().]", "");
        if (strReplaceAll.isEmpty()) {
            return "";
        }
        if (strReplaceAll.startsWith("00")) {
            strReplaceAll = "+" + strReplaceAll.substring(2);
        }
        if (!strReplaceAll.matches("\\+?[0-9]+")) {
            return "";
        }
        boolean zStartsWith = strReplaceAll.startsWith("+");
        String strReplaceAll2 = strReplaceAll.replaceAll("[^0-9]", "");
        if (!zStartsWith && strReplaceAll2.length() == 9 && strReplaceAll2.matches("[6789][0-9]{8}")) {
            strReplaceAll2 = "34" + strReplaceAll2;
            zStartsWith = true;
        }
        if (!zStartsWith || strReplaceAll2.length() < 7 || strReplaceAll2.length() > 15) {
            return "";
        }
        return "+" + strReplaceAll2;
    }

    static String normalizarUsuario(String str) {
        if (str == null) {
            return "";
        }
        String strTrim = str.trim();
        if (strTrim.isEmpty()) {
            return "";
        }
        int iIndexOf = strTrim.toLowerCase(Locale.ROOT).indexOf("t.me/");
        if (iIndexOf >= 0) {
            strTrim = strTrim.substring(iIndexOf + 5);
        }
        int length = strTrim.length();
        char[] cArr = {'/', '?', '#', '&', ' ', '\t'};
        for (int i = 0; i < 6; i++) {
            int iIndexOf2 = strTrim.indexOf(cArr[i]);
            if (iIndexOf2 >= 0 && iIndexOf2 < length) {
                length = iIndexOf2;
            }
        }
        String strTrim2 = strTrim.substring(0, length).trim();
        while (strTrim2.startsWith("@")) {
            strTrim2 = strTrim2.substring(1);
        }
        return !strTrim2.matches("[A-Za-z0-9_]{5,32}") ? "" : strTrim2;
    }

    private static String detalleContacto(Contacto contacto) {
        StringBuilder sb = new StringBuilder();
        if (!contacto.usuario.isEmpty()) {
            sb.append('@').append(contacto.usuario);
        }
        if (!contacto.telefono.isEmpty()) {
            if (sb.length() > 0) {
                sb.append(" · ");
            }
            String str = contacto.telefono;
            sb.append("••• ").append(str.substring(Math.max(0, str.length() - 3)));
        }
        return sb.toString();
    }

    private static String paqueteTelegram(Context context) {
        if (estaInstalado(context, PKG_TELEGRAM)) {
            return PKG_TELEGRAM;
        }
        if (estaInstalado(context, PKG_TELEGRAM_X)) {
            return PKG_TELEGRAM_X;
        }
        return "";
    }

    private static boolean estaInstalado(Context context, String str) {
        try {
            PackageManager packageManager = context.getPackageManager();
            packageManager.getApplicationInfo(str, 0);
            return packageManager.getLaunchIntentForPackage(str) != null;
        } catch (Exception unused) {
            return false;
        }
    }

    private static Button crearBotonAccion(Context context, String str) {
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
