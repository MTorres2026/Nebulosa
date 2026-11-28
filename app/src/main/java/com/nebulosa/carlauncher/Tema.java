package com.nebulosa.carlauncher;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/* JADX INFO: loaded from: classes.dex */
public final class Tema {
    public static final int FONDO_ALIEN = 8;
    public static final int FONDO_BAILE_VAMPIROS = 10;
    public static final int FONDO_CIUDAD = 5;
    public static final int FONDO_DESIERTO = 4;
    public static final int FONDO_DRACULA = 7;
    public static final int FONDO_DRACULA_II = 11;
    /* v175: «Tech nocturno», fondo de fábrica de la pantalla de inicio (oscuro
       con nebulosa y circuito). Va al final para no mover los demás índices. */
    public static final int FONDO_TECH = 14;
    public static final int FONDO_EV_NOCTURNO = 13;
    public static final int FONDO_EXPOSITOR = 4;
    public static final int FONDO_FIORDO = 6;
    public static final int FONDO_INVIERNO = 3;
    public static final int FONDO_LA_COSA = 9;
    public static final int FONDO_OTONO = 2;
    public static final int FONDO_POR_DEFECTO = 0;
    public static final int FONDO_PRIMAVERA = 0;
    public static final int FONDO_VERANO = 1;
    /* v184: azul marino oscuro con el logotipo de BYD. Sustituye a Drácula. */
    public static final int FONDO_MARINO = 12;
    public static final int FONDO_MARINO_BYD = 12;
    public static final String K_ACENTO = "acento";
    public static final String K_APP_MUSICA = "app_musica";
    public static final String K_APP_NAV = "app_navegacion";
    /* v192: app que abre el acceso directo RadioVM. */
    public static final String K_APP_RADIO = "app_radio";
    public static final String K_AVISO = "aviso_sonoro";
    public static final String K_DEMO = "demo_obd";
    public static final String K_DEPOSITO = "deposito_litros";
    public static final String K_DIST_TOTAL = "distancia_total_m";
    public static final String K_EV_AC = "ev_permitir_ac";
    public static final String K_EV_CAPACIDAD = "ev_capacidad_kwh";
    public static final String K_EV_CARGA_KG = "ev_carga_kg";
    public static final String K_EV_CLIMA = "ev_usar_clima";
    public static final String K_EV_CONSUMO = "ev_consumo_ref";
    /* v85: consumo observado por el usuario (kWh/100 km) y calibración real. */
    public static final String K_EV_CONSUMO_OBS = "ev_consumo_obs_kwh100";
    public static final String K_EV_CONSUMO_ACUM = "ev_consumo_acum_kwh100";
    public static final String K_EV_CALIB_OBS = "ev_calib_obs_kwh100";
    public static final String K_EV_CALIB_VEL = "ev_calib_vel_kmh";
    public static final String K_EV_CALIB_TEMP = "ev_calib_temp_c";
    public static final String K_EV_CALIB_REF = "ev_calib_ref_whkm";
    public static final String K_EV_CALIB_TS = "ev_calib_ts";
    public static final String K_EV_CONSERVADOR = "ev_plan_conservador";
    public static final String K_EV_DC = "ev_dc_kw";
    public static final String K_EV_DESTINO_COORD = "ev_destino_coord";
    public static final String K_EV_DESTINO_TXT = "ev_destino_txt";
    public static final String K_EV_DESVIO = "ev_desvio_idx";
    public static final String K_EV_EVITAR = "ev_operadores_evitar";
    public static final String K_EV_EXCLUIDOS = "ev_cargadores_excluidos";
    public static final String K_EV_INTER_COORD = "ev_inter_coord";
    public static final String K_EV_INTER_TXT = "ev_inter_txt";
    public static final String K_EV_MARGEN = "ev_margen_pct";
    public static final String K_EV_OBJETIVO = "ev_objetivo";
    public static final String K_EV_ORIGEN_COORD = "ev_origen_coord";
    public static final String K_EV_ORIGEN_TXT = "ev_origen_txt";
    public static final String K_EV_POTENCIA_MIN = "ev_potencia_min_idx";
    public static final String K_EV_SALIDA = "ev_modo_salida";
    public static final String K_EV_SOC_CARGADOR = "ev_soc_cargador";
    public static final String K_EV_SOC_DESTINO = "ev_soc_destino";
    public static final String K_EV_SOC_MAX = "ev_soc_max_carga";
    public static final String K_EV_SOC_SALIDA = "ev_soc_salida";
    public static final String K_EV_VARIANTE = "ev_variante";
    public static final String K_EV_VELMAX = "ev_velmax";
    public static final String K_FONDO = "fondo";
    public static final String K_LIMITE = "limite_kmh";
    public static final String K_MPH = "usar_mph";
    public static final String K_NOCHE_AUTO = "noche_auto";
    public static final String K_OBD_MAC = "obd_mac";
    public static final String K_OBD_NOMBRE = "obd_nombre";
    public static final String K_PANTALLA = "pantalla_encendida";
    public static final String K_RECORD_0100 = "record_0100_ms";
    public static final String K_REPOSTAJES = "repostajes_csv";
    public static final String K_TEMP_F = "temp_f";
    public static final String K_VEHICULO_ANIMADO = "vehiculo_animado";
    public static final String K_VIAJES = "viajes_csv";
    public static final String K_WIDGETS = "widgets";
    public static final String K_WIDGET_SPLIT_V1 = "widget_split_v1";
    public static final String K_WIDGET_TELEGRAM_V1 = "widget_telegram_v1";
    /* v184: el widget de GPS no daba utilidad; se cambia por batería y consumos. */
    public static final String K_WIDGET_ENERGIA_V1 = "widget_energia_v1";
    /* P1 (v81): claves nuevas, aditivas. No se toca ninguna clave existente. */
    public static final String K_TIPO_VEHICULO = "tipo_vehiculo_v1";
    public static final String K_EV_SOC_ANCLA = "ev_soc_ancla_pct";
    public static final String K_EV_SOC_ANCLA_M = "ev_soc_ancla_m_total";
    public static final String K_EV_SOC_ANCLA_TS = "ev_soc_ancla_ts";
    public static final String K_OBD_PIDS_SOPORTADOS = "obd_pids_soportados_v1";
    public static final String K_OBD_PIDS_EXTRA = "obd_pids_extra_v1";
    /* P2 (B4): tráfico decorativo de la pantalla de conducción. ON por defecto. */
    public static final String K_TRAFICO_DECORATIVO = "trafico_decorativo_v1";
    /* P4: User-Agent único y actualizado para todas las llamadas de red
       (mapas, Nominatim/Overpass, rutas EV). Antes había 4 UAs obsoletos. */
    public static final String USER_AGENT = "NebulosaCarLauncher/3.7.42-gps22 (personal Android car launcher)";
    public static final int VEHICULO_BYD = 0;
    public static final int VEHICULO_CARROZA = 1;
    public static final String WIDGETS_DEFECTO = "reloj,viaje,voltaje,energia,musica,split,telegram";
    public static final int[] ACENTOS = {-13722650, -5796870, -13254034, -290244, -757066, -495247};
    public static final String[] NOMBRES_ACENTO = {"Azul", "Morado", "Verde", "Naranja", "Rosa", "Rojo"};
    public static final int[][] FONDOS = {new int[]{-2697514, -6053486, -9803424, -6184808, -9803424}, new int[]{-6315115, -8091786, -10135737, -8159120, -10135737}, new int[]{-8959443, -9613250, -10664389, -9745609, -10664389}, new int[]{-13737062, -11967614, -12362632, -12689273, -12362632}, new int[]{-5141370, -7773109, -11321293, -8100521, -11321293}, new int[]{-6051657, -5988954, -5461836, -5856079, -5461836}, new int[]{-10192768, -12694194, -11443860, -11443608, -12694194}, new int[]{-12296850, -13021088, -14076095, -13153190, -14076095}, new int[]{-14933469, -13419973, -14737118, -14341590, -14737118}, new int[]{-15519666, -12231306, -11374713, -13020050, -11374713}, new int[]{-15315365, -12694196, -10718594, -12887455, -10718594}, new int[]{-14935012, -13816532, -12566464, -14211288, -12566464}, new int[]{-16513266, -16313824, -16048082, -12135716, -16048082}, new int[]{-15786962, -15393223, -15065705, -10325975, -15065705}, new int[]{-16250872, -15461355, -13487566, -12755181, -9868951},
            /* v184 · Azul marino BYD: marino profundo, niebla azul y acento cian. */
            new int[]{-16117224, -16182205, -15722298, -14793975, -15722298}};
    /* Paleta de respaldo (azul marino) para índices sin definir: nunca negro. */
    public static final int[] FONDO_MARINO_PALETA = {-16117224, -16182205, -15722298, -14793975, -15722298};
    /* v188: un fondo solo se ofrece si tiene paleta, nombre y recurso. */
    public static final boolean[] VALIDOS = {
            true, true, true, true, true, true, true, true, true, true, true, true, true, true, true, true
    };
    public static final String[] NOMBRES_FONDO = {"Primavera", "Verano", "Otoño", "Invierno", "Desierto", "Ciudad", "Fjord", "Drácula", "Alien", "La cosa", "Vampiros", "Drácula II", "Marino BYD", "EV Nocturno", "Tech nocturno"};
    public static final String[][] WIDGETS = {new String[]{"reloj", "Reloj y fecha"}, new String[]{"viaje", "Viaje y 0-100"}, new String[]{"rpm", "RPM del motor (OBD)"}, new String[]{"temp", "Temperatura (OBD)"}, new String[]{"voltaje", "Voltaje y motor (OBD)"}, new String[]{"gps", "GPS: altitud y posición"},
            new String[]{"energia", "Batería y consumos"}, new String[]{"brujula", "Brújula"}, new String[]{"carretera", "Coche en movimiento"}, new String[]{"musica", "Controles de música"}, new String[]{"atajos", "Atajos rápidos"}, new String[]{"limite", "Límite de velocidad"}, new String[]{"split", "Pantalla dividida (accesos Split)"}, new String[]{"telegram", "Llamadas Telegram"}};

    /** Paleta del fondo, con respaldo si el índice no existe. */
    public static int[] paleta(int i) {
        if (i >= 0 && i < FONDOS.length) {
            return FONDOS[i];
        }
        return FONDO_MARINO_PALETA;
    }

    /**
     * v189: el fondo propio de la app es el marino con el logotipo de BYD y la
     * escena del coche. El resto de fondos (Drácula, playas, bosques…) son otra
     * cosa: van solos, sin la escena encima, para que nada se mezcle.
     */
    public static boolean fondoConEscenaCoche(int i) {
        return i == FONDO_MARINO || i == FONDO_TECH;
    }

    public static boolean esClaroFondo(int i) {
        return i == 5;
    }

    /* v190: el fondo de fábrica es el azul marino con el logotipo de BYD, que es
       el que va con la escena del coche. Tech nocturno queda como alternativa. */
    public static int fondoPorDefecto() {
        return FONDO_MARINO;
    }

    /* Drácula II (fondo 11): mismo carruaje integrado pero vista trasera
       sobre el camino al castillo (concepto aprobado, película de 1931). */
    public static boolean esDracula(int i) {
        /* v184: el 12 ya no es Drácula III, es el azul marino con el logo de BYD. */
        return i == 7 || i == 11;
    }

    public static boolean esDraculaCamino(int i) {
        return i == 11;
    }

    public static int fondo(Context context) {
        try {
            return FondosUsuario.fondoActual(context);
        } catch (Throwable th) {
            int i = prefs(context).getInt(K_FONDO, fondoPorDefecto());
            if (i < 0 || i >= FONDOS.length) {
                return fondoPorDefecto();
            }
            return i;
        }
    }

    public static int vehiculoAnimadoEfectivo(Context context) {
        return ArranqueSeguro3719.vehiculoAnimado(context);
    }

    private Tema() {
    }

    public static int colorAcento(Context context) {
        int i = 0;
        int i2 = prefs(context).getInt(K_ACENTO, 0);
        if (i2 >= 0 && i2 < ACENTOS.length) {
            i = i2;
        }
        return ACENTOS[i];
    }

    public static float consumoMedioLitros100(Context context) {
        String string = prefs(context).getString(K_REPOSTAJES, "");
        if (string != null && !string.isEmpty()) {
            float f = -1.0f;
            float f2 = 0.0f;
            float f3 = 0.0f;
            for (String str : string.split("\n")) {
                /* P1 (A6): los registros de carga EV ("E;...") no son litros. */
                if (str.startsWith("E;")) {
                    continue;
                }
                String[] strArrSplit = str.split(";");
                if (strArrSplit.length >= 4) {
                    try {
                        float f4 = Float.parseFloat(strArrSplit[1]);
                        float f5 = Float.parseFloat(strArrSplit[3]);
                        if (f >= 0.0f && f5 > f) {
                            f3 += f4;
                            f2 += f5 - f;
                        }
                        f = f5;
                    } catch (NumberFormatException unused) {
                    }
                }
            }
            if (f2 > 0.0f && f3 > 0.0f) {
                return (f3 / f2) * 100.0f;
            }
        }
        return -1.0f;
    }

    public static float convertirVelocidad(Context context, float f) {
        return usarMph(context) ? f * 0.621371f : f;
    }

    public static boolean esClaro(Context context) {
        return esClaroFondo(fondo(context));
    }

    public static String fmtDistancia(Context context, float f) {
        Locale locale = new Locale("es", "ES");
        return usarMph(context) ? String.format(locale, "%.1f mi", Double.valueOf(((double) f) * 6.21371E-4d)) : String.format(locale, "%.1f km", Double.valueOf(((double) f) / 1000.0d));
    }

    public static String fmtTemperatura(Context context, float f) {
        Locale locale = new Locale("es", "ES");
        return prefs(context).getBoolean(K_TEMP_F, false) ? String.format(locale, "%.0f °F", Float.valueOf(((f * 9.0f) / 5.0f) + 32.0f)) : String.format(locale, "%.0f °C", Float.valueOf(f));
    }

    public static String fmtVelocidad(Context context, float f) {
        return Math.round(convertirVelocidad(context, f)) + " " + unidadVelocidad(context);
    }

    public static int vehiculoAnimado(Context context) {
        return prefs(context).getInt(K_VEHICULO_ANIMADO, 0) == 1 ? 1 : 0;
    }

    /* P1 (A2): tipo de vehículo. 0 = Eléctrico (por defecto), 1 = Combustión. */
    public static boolean esEv(Context context) {
        return prefs(context).getInt(K_TIPO_VEHICULO, 0) == 0;
    }

    /* P1 (A1): capacidad y consumo de referencia, con los mismos valores por
       defecto que usa el planificador de rutas EV. */
    public static float capacidadEvKwh(Context context) {
        int i = prefs(context).getInt(K_EV_VARIANTE, 0);
        float f = prefs(context).getFloat(K_EV_CAPACIDAD, i == 1 ? 87.0f : 71.8f);
        return f >= 20.0f && f <= 220.0f ? f : (i == 1 ? 87.0f : 71.8f);
    }

    public static float consumoEvWhKm(Context context) {
        float f = prefs(context).getFloat(K_EV_CONSUMO, 190.0f);
        return f >= 70.0f && f <= 450.0f ? f : 190.0f;
    }

    /* P2 (B4): tráfico decorativo. Activado por defecto (decisión del usuario). */
    public static boolean traficoDecorativo(Context context) {
        return prefs(context).getBoolean(K_TRAFICO_DECORATIVO, true);
    }

    public static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("nebulosa_prefs", 0);
    }

    public static int recursoFondo(int i) {
        if (i == 1) {
            return R.drawable.fondo_verano_costa_seal;
        }
        if (i == 2) {
            return R.drawable.fondo_otono_bosque_seal;
        }
        if (i == 3) {
            return R.drawable.fondo_invierno_nieve_seal;
        }
        if (i == 4) {
            return R.drawable.fondo_desierto_seal;
        }
        if (i == 5) {
            return R.drawable.fondo_ciudad_amanecer_seal;
        }
        if (i == 6) {
            return R.drawable.fondo_fiordo_cascada_seal;
        }
        if (i == 7) {
            return R.drawable.fondo_dracula_castillo_seal;
        }
        if (i == 8) {
            return R.drawable.fondo_alien_nave_seal;
        }
        if (i == 9) {
            return R.drawable.fondo_antartida_cosa_seal;
        }
        if (i == 10) {
            return R.drawable.fondo_baile_vampiros_seal;
        }
        if (i == 11) {
            return R.drawable.fondo_dracula_ii_camino_seal;
        }
        if (i == 12) {
            /* v184: el azul marino con el logotipo de BYD ocupa el hueco que
               dejó Drácula, que no pintaba nada en esta pantalla. */
            return R.drawable.fondo_marino_byd;
        }
        if (i == 13) {
            return R.drawable.fondo_ev_nocturno_seal;
        }
        return i == 14 ? R.drawable.fondo_tech_nocturno : R.drawable.fondo_primavera_seal;
    }

    public static String unidadVelocidad(Context context) {
        return usarMph(context) ? "mph" : "km/h";
    }

    public static boolean usarMph(Context context) {
        return prefs(context).getBoolean(K_MPH, false);
    }

    public static List<String> widgetsActivos(Context context) {
        SharedPreferences sharedPreferencesPrefs = prefs(context);
        String string = sharedPreferencesPrefs.getString(K_WIDGETS, "reloj,viaje,voltaje,energia,musica,split,telegram");
        ArrayList arrayList = new ArrayList();
        if (string != null) {
            for (String str : string.split(",")) {
                if (!str.isEmpty()) {
                    arrayList.add(str);
                }
            }
        }
        if (!sharedPreferencesPrefs.getBoolean(K_WIDGET_SPLIT_V1, false)) {
            if (!arrayList.contains("split")) {
                arrayList.add("split");
            }
            sharedPreferencesPrefs.edit().putString(K_WIDGETS, TextUtils.join(",", arrayList)).putBoolean(K_WIDGET_SPLIT_V1, true).apply();
        }
        if (!sharedPreferencesPrefs.getBoolean(K_WIDGET_ENERGIA_V1, false)) {
            /* Una sola vez: el GPS se cae (no servía) y entra batería/consumos. */
            arrayList.remove("gps");
            if (!arrayList.contains("energia")) {
                arrayList.add("energia");
            }
            sharedPreferencesPrefs.edit().putString(K_WIDGETS, TextUtils.join(",", arrayList))
                    .putBoolean(K_WIDGET_ENERGIA_V1, true).apply();
        }
        if (!sharedPreferencesPrefs.getBoolean(K_WIDGET_TELEGRAM_V1, false)) {
            if (!arrayList.contains("telegram")) {
                arrayList.add("telegram");
            }
            sharedPreferencesPrefs.edit().putString(K_WIDGETS, TextUtils.join(",", arrayList)).putBoolean(K_WIDGET_TELEGRAM_V1, true).apply();
        }
        return arrayList;
    }
}
