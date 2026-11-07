package com.nebulosa.carlauncher;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/* JADX INFO: loaded from: classes4.dex */
final class DestinosNavegacion3742 {
    private static final long ACTIVO_MAX_MS = 600000;
    private static final String K_ACTIVO = "nav5_activo";
    private static final String K_CASA = "nav5_casa";
    private static final String K_RECIENTES = "nav5_recientes";
    private static final String K_TRABAJO = "nav5_trabajo";
    private static final String PREFS = "nebulosa_prefs";
    private static RutaEvApi.Lugar enMemoria;
    private final SharedPreferences prefs;

    DestinosNavegacion3742(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS, 0);
    }

    static RutaEvApi.Lugar lugar(double d, double d2, String str, String str2) {
        RutaEvApi.Lugar lugar = new RutaEvApi.Lugar();
        lugar.lat = d;
        lugar.lon = d2;
        lugar.nombre = (str == null || str.trim().isEmpty()) ? "Destino" : str.trim();
        if (str2 == null) {
            str2 = "";
        }
        lugar.detalle = str2;
        return lugar;
    }

    List<RutaEvApi.Lugar> recientes() {
        ArrayList arrayList = new ArrayList();
        try {
            JSONArray jSONArray = new JSONArray(this.prefs.getString(K_RECIENTES, "[]"));
            for (int i = 0; i < jSONArray.length() && arrayList.size() < 8; i++) {
                RutaEvApi.Lugar lugarDesde = desde(jSONArray.optJSONObject(i));
                if (lugarDesde != null) {
                    arrayList.add(lugarDesde);
                }
            }
        } catch (Exception e) {
        }
        return arrayList;
    }

    void guardarReciente(RutaEvApi.Lugar lugar) {
        if (lugar == null) {
            return;
        }
        try {
            JSONArray jSONArray = new JSONArray(this.prefs.getString(K_RECIENTES, "[]"));
            JSONArray jSONArray2 = new JSONArray();
            jSONArray2.put(aJson(lugar));
            for (int i = 0; i < jSONArray.length() && jSONArray2.length() < 8; i++) {
                JSONObject jSONObjectOptJSONObject = jSONArray.optJSONObject(i);
                RutaEvApi.Lugar lugarDesde = desde(jSONObjectOptJSONObject);
                if (lugarDesde != null && !mismo(lugarDesde, lugar)) {
                    jSONArray2.put(jSONObjectOptJSONObject);
                }
            }
            this.prefs.edit().putString(K_RECIENTES, jSONArray2.toString()).apply();
        } catch (Exception e) {
        }
    }

    /* --- B5: borrado MANUAL de recientes (nunca automático) ---
       El autoguardado y el tope de 8 siguen exactamente igual que antes;
       estos métodos solo los usa la UI cuando el usuario lo pide. */
    String snapshotRecientes() {
        return this.prefs.getString(K_RECIENTES, "[]");
    }

    void restaurarRecientes(String str) {
        if (str != null) {
            this.prefs.edit().putString(K_RECIENTES, str).apply();
        }
    }

    void borrarReciente(RutaEvApi.Lugar lugar) {
        if (lugar == null) {
            return;
        }
        try {
            JSONArray jSONArray = new JSONArray(this.prefs.getString(K_RECIENTES, "[]"));
            JSONArray jSONArray2 = new JSONArray();
            for (int i = 0; i < jSONArray.length(); i++) {
                JSONObject jSONObjectOptJSONObject = jSONArray.optJSONObject(i);
                RutaEvApi.Lugar lugarDesde = desde(jSONObjectOptJSONObject);
                if (lugarDesde != null && !mismo(lugarDesde, lugar)) {
                    jSONArray2.put(jSONObjectOptJSONObject);
                }
            }
            this.prefs.edit().putString(K_RECIENTES, jSONArray2.toString()).apply();
        } catch (Exception e) {
        }
    }

    void borrarTodosRecientes() {
        this.prefs.edit().putString(K_RECIENTES, "[]").apply();
    }

    RutaEvApi.Lugar favorito(String str) {
        try {
            return desde(new JSONObject(this.prefs.getString("casa".equals(str) ? K_CASA : K_TRABAJO, "{}")));
        } catch (Exception e) {
            return null;
        }
    }

    void setFavorito(String str, RutaEvApi.Lugar lugar) {
        if (lugar == null) {
            return;
        }
        this.prefs.edit().putString("casa".equals(str) ? K_CASA : K_TRABAJO, aJson(lugar).toString()).apply();
    }

    void activo(RutaEvApi.Lugar lugar) {
        if (lugar == null) {
            return;
        }
        enMemoria = lugar;
        try {
            JSONObject jSONObjectAJson = aJson(lugar);
            jSONObjectAJson.put("ts", System.currentTimeMillis());
            this.prefs.edit().putString(K_ACTIVO, jSONObjectAJson.toString()).apply();
        } catch (Exception e) {
        }
    }

    /*  JADX ERROR: JadxRuntimeException in pass: BlockSplitter
        jadx.core.utils.exceptions.JadxRuntimeException: Unexpected missing predecessor for block: B:7:0x0008
        	at jadx.core.dex.visitors.blocks.BlockSplitter.addTempConnectionsForExcHandlers(BlockSplitter.java:280)
        	at jadx.core.dex.visitors.blocks.BlockSplitter.visit(BlockSplitter.java:79)
        */
    /* Reconstruido desde el bytecode original (jadx no pudo decompilarlo).
       Verificado contra el smali: enMemoria -> prefs(nav5_activo) con caducidad
       de ACTIVO_MAX_MS (10 min) -> limpiarActivo() si caducó; null ante error. */
    com.nebulosa.carlauncher.RutaEvApi.Lugar activo() {
        if (enMemoria != null) {
            return enMemoria;
        }
        try {
            JSONObject jSONObject = new JSONObject(this.prefs.getString(K_ACTIVO, "{}"));
            long jOptLong = jSONObject.optLong("ts", 0L);
            if (jOptLong > 0 && System.currentTimeMillis() - jOptLong <= ACTIVO_MAX_MS) {
                return desde(jSONObject);
            }
            limpiarActivo();
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    void limpiarActivo() {
        this.prefs.edit().remove(K_ACTIVO).apply();
        enMemoria = null;
    }

    private static boolean mismo(RutaEvApi.Lugar lugar, RutaEvApi.Lugar lugar2) {
        return Math.abs(lugar.lat - lugar2.lat) < 1.0E-5d && Math.abs(lugar.lon - lugar2.lon) < 1.0E-5d;
    }

    private static JSONObject aJson(RutaEvApi.Lugar lugar) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("lat", lugar.lat);
            jSONObject.put("lon", lugar.lon);
            jSONObject.put("nombre", lugar.nombre == null ? "Destino" : lugar.nombre);
            jSONObject.put("detalle", lugar.detalle == null ? "" : lugar.detalle);
        } catch (Exception e) {
        }
        return jSONObject;
    }

    private static RutaEvApi.Lugar desde(JSONObject jSONObject) {
        if (jSONObject == null || !jSONObject.has("lat") || !jSONObject.has("lon")) {
            return null;
        }
        double dOptDouble = jSONObject.optDouble("lat", Double.NaN);
        double dOptDouble2 = jSONObject.optDouble("lon", Double.NaN);
        if (Double.isNaN(dOptDouble) || Double.isNaN(dOptDouble2)) {
            return null;
        }
        return lugar(dOptDouble, dOptDouble2, jSONObject.optString("nombre", "Destino"), jSONObject.optString("detalle", ""));
    }
}
