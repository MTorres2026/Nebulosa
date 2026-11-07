package com.nebulosa.carlauncher;

import android.content.Context;
import java.util.ArrayList;
import java.util.List;

/* JADX INFO: loaded from: classes.dex */
public final class Favoritos {
    private static final String CLAVE = "favoritos";
    public static final int MAX = 6;
    static final String PREFS = "nebulosa_prefs";

    private Favoritos() {
    }

    public static List<String> cargar(Context context) {
        String string = context.getSharedPreferences(PREFS, 0).getString(CLAVE, "");
        ArrayList arrayList = new ArrayList();
        if (string != null && !string.isEmpty()) {
            for (String str : string.split(",")) {
                if (!str.isEmpty()) {
                    arrayList.add(str);
                }
            }
        }
        return arrayList;
    }

    public static boolean esFavorita(Context context, String str) {
        return cargar(context).contains(str);
    }

    public static int alternar(Context context, String str) {
        int i;
        List<String> listCargar = cargar(context);
        if (listCargar.contains(str)) {
            listCargar.remove(str);
            i = 0;
        } else {
            if (listCargar.size() >= 6) {
                return -1;
            }
            listCargar.add(str);
            i = 1;
        }
        StringBuilder sb = new StringBuilder();
        for (int i2 = 0; i2 < listCargar.size(); i2++) {
            if (i2 > 0) {
                sb.append(',');
            }
            sb.append(listCargar.get(i2));
        }
        context.getSharedPreferences(PREFS, 0).edit().putString(CLAVE, sb.toString()).apply();
        return i;
    }
}
