package com.nebulosa.carlauncher;

import android.app.Activity;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * v111: ayudas a la conducción sobre el mapa 3D.
 *
 * v122: señales, radares y cargadores se pintan SOLOS en el mapa mientras
 * conduces (radios de 500 m, 2 km y 900 m). Solo cargadores y parking conservan
 * botón, porque ahí sí tiene sentido abrir una lista con su distancia y su «Ir».
 * Los datos salen de OpenStreetMap (Overpass).
 */
final class AyudasConduccion {

    private static final int VERDE = 0xFF3DDC84;
    private static final int ROJO = 0xFFFF4D5A;
    private static final int AMBAR = 0xFFFFB020;
    private static final int AZUL = 0xFF4FA8FF;
    private static final int BLANCO = 0xFFE8EDF5;
    private static final long VIGENCIA_MS = 45000L;
    private static final float MOVER_M = 600.0f;

    private static final String[][] TIPOS = {
            {"cargador", "Cargadores", "3DDC84", "5000"},
            {"radar", "Radares", "FF4D5A", "2000"},
            {"senal", "Señales", "E8EDF5", "800"},
            {"gasolinera", "Gasolineras", "FFB020", "3000"},
            {"parking", "Parking", "4FA8FF", "1500"}
    };

    private final Activity actividad;
    private NavegacionEscena3741 escena;
    /* v216: el mapa 3D se ha retirado; se guarda como Object y se llama a
       ponerPuntos por reflexión (si algún día vuelve el mapa, esto sigue igual). */
    private final Object mapa;
    private final FrameLayout contenedor;

    private final LinearLayout filaBotones;
    private final LinearLayout panel;
    private final ScrollView panelScroll;
    private final TextView panelTitulo;
    private final LinearLayout panelLista;

    private final Handler manejador = new Handler(Looper.getMainLooper());
    private final ExecutorService hilo = Executors.newSingleThreadExecutor();

    /** Lo último que se trajo de cada tipo, para no repetir la consulta. */
    private static final class Cache {
        List<RutaEvApi.PuntoCercano> lista;
        double lat;
        double lon;
        long cuando;
    }

    private final java.util.HashMap<String, Cache> cache = new java.util.HashMap<String, Cache>();

    /** Señales que se pintan solas mientras conduces (sin pulsar nada). */
    /** Pintado automático de un tipo mientras conduces (señales, cargadores…). */
    private static final class Auto {
        boolean activo;
        double lat = Double.NaN;
        double lon = Double.NaN;
        long cuando;
        boolean consultando;
    }

    private final java.util.HashMap<String, Auto> autos = new java.util.HashMap<String, Auto>();
    /** Radio y nombre de cada tipo que se pinta solo, sin pulsar nada. */
    /* v122: señales, radares y cargadores aparecen solos mientras conduces.
       Se quitaron sus botones porque una lista de radares no sirve de nada al
       volante: lo que hace falta es verlos venir en el mapa. */
    private static final String[][] AUTOS = {
            {"senal", "Señales", "500"},
            {"radar", "Radares", "2000"},
            {"cargador", "Cargadores", "900"}
    };

    /** Los únicos tipos que conservan botón (lista a demanda). */
    private static final String[] CON_PASTILLA = {"cargador", "parking"};

    private String tipoActivo = "";
    /* v128: si no hay nada en el radio normal, se amplía en vez de decir «no hay». */
    private int radioAmpliado;
    private int radioPintado;
    private List<RutaEvApi.PuntoCercano> ultimos = new ArrayList<RutaEvApi.PuntoCercano>();
    private double ultimaLat = Double.NaN;
    private double ultimaLon = Double.NaN;
    private long ultimaConsulta;
    private boolean consultando;

    AyudasConduccion(Activity actividad, Object mapa, FrameLayout contenedor) {
        this.actividad = actividad;
        this.mapa = mapa;
        this.contenedor = contenedor;

        filaBotones = new LinearLayout(actividad);
        filaBotones.setOrientation(LinearLayout.HORIZONTAL);
        filaBotones.setGravity(Gravity.CENTER_VERTICAL);

        panelTitulo = new TextView(actividad);
        panelTitulo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        panelTitulo.setTextColor(0xFF9FB0C4);
        panelTitulo.setSingleLine(true);

        panelLista = new LinearLayout(actividad);
        panelLista.setOrientation(LinearLayout.VERTICAL);

        panel = new LinearLayout(actividad);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(10), dp(8), dp(10), dp(8));
        panel.setBackground(redondo(0xF2101A26, 0x334FC3F7));
        panel.setVisibility(View.GONE);
        panel.addView(panelTitulo);
        panelScroll = new ScrollView(actividad);
        panelScroll.addView(panelLista);
        panel.addView(panelScroll);
    }

    /** La escena de navegación nace más tarde en onCreate: se engancha aquí. */
    void setEscena(NavegacionEscena3741 escena) {
        this.escena = escena;
    }

    /** v216: llama a ponerPuntos() del mapa si sigue existiendo. */
    private void ponerPuntosEnMapa(String tipo, String datos) {
        if (this.mapa == null) {
            return;
        }
        try {
            this.mapa.getClass().getMethod("ponerPuntos", String.class, String.class)
                    .invoke(this.mapa, tipo, datos);
        } catch (Throwable ignorado) {
            // sin mapa 3D no hay nada que pintar
        }
    }

    /** Pone los botones y la lista encima del mapa. */
    void enganchar() {
        if (contenedor == null) {
            return;
        }
        for (String tipo : CON_PASTILLA) {
            filaBotones.addView(pastilla(nombreDe(tipo), tipo));
        }
        filaBotones.addView(pastilla("Dónde estoy", "donde"));
        filaBotones.addView(pastilla("Radar aquí", "aqui"));
        android.content.SharedPreferences prefsAyudas =
                actividad.getSharedPreferences("nav_ayudas", Context.MODE_PRIVATE);
        /* v122: primera vez que se abre esta versión, los tres automáticos
           quedan encendidos aunque en versiones anteriores se apagara alguno. */
        if (!prefsAyudas.getBoolean("autos_v122", false)) {
            android.content.SharedPreferences.Editor editor = prefsAyudas.edit();
            editor.putBoolean("autos_v122", true);
            for (String[] definicion : AUTOS) {
                editor.putBoolean(claveAuto(definicion[0]), true);
            }
            editor.apply();
        }
        for (String[] definicion : AUTOS) {
            Auto auto = new Auto();
            auto.activo = prefsAyudas.getBoolean(claveAuto(definicion[0]), true);
            autos.put(definicion[0], auto);
        }

        HorizontalScrollView desplazable = new HorizontalScrollView(actividad);
        desplazable.setHorizontalScrollBarEnabled(false);
        desplazable.addView(filaBotones);

        FrameLayout.LayoutParams lpFila = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpFila.gravity = Gravity.TOP | Gravity.START;
        lpFila.leftMargin = dp(8);
        lpFila.topMargin = dp(8);
        contenedor.addView(desplazable, lpFila);

        FrameLayout.LayoutParams lpPanel = new FrameLayout.LayoutParams(
                dp(300), dp(230));
        lpPanel.gravity = Gravity.TOP | Gravity.START;
        lpPanel.leftMargin = dp(8);
        lpPanel.topMargin = dp(54);
        contenedor.addView(panel, lpPanel);
    }

    private Button pastilla(String texto, final String tipo) {
        Button boton = new Button(actividad);
        boton.setText(texto);
        boton.setAllCaps(false);
        boton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        boton.setTextColor(0xFFEAF1F8);
        boton.setPadding(dp(10), 0, dp(10), 0);
        boton.setMinWidth(0);
        boton.setMinimumWidth(0);
        boton.setMinHeight(0);
        boton.setMinimumHeight(0);
        boton.setBackground(redondo(0xE60E1620, 0x334FC3F7));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(34));
        lp.rightMargin = dp(6);
        boton.setLayoutParams(lp);
        boton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if ("aqui".equals(tipo)) {
                    guardarRadarAqui();
                } else if ("donde".equals(tipo)) {
                    alternarDondeEstoy();
                } else {
                    alternar(tipo);
                }
            }
        });
        if (tieneAuto(tipo)) {
            boton.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    alternarAuto(tipo);
                    return true;
                }
            });
        }
        return boton;
    }

    /* ------------------------------------------------------------- botones */

    private void alternar(String tipo) {
        if (tipo.equals(tipoActivo)) {
            apagar();
            return;
        }
        apagar();
        tipoActivo = tipo;
        radioAmpliado = 0;
        pintarBotones();
        Location aqui = ubicacion();
        if (aqui == null) {
            panelTitulo.setText("Sin GPS: no puedo buscar nada todavía");
            panel.setVisibility(View.VISIBLE);
            return;
        }
        Cache guardado = cache.get(tipo);
        if (guardado != null && guardado.lista != null
                && System.currentTimeMillis() - guardado.cuando < 120000L
                && RutaEvApi.distanciaMetros(guardado.lat, guardado.lon,
                aqui.getLatitude(), aqui.getLongitude()) < 800.0d) {
            /* Lo mismo que ya se trajo hace un par de minutos: se pinta al
               instante y no se molesta a OpenStreetMap otra vez. */
            ultimos = guardado.lista;
            pintarEnMapa(tipo, guardado.lista);
            pintarLista(tipo, guardado.lista);
            return;
        }
        panelTitulo.setText("Buscando…");
        panel.setVisibility(View.VISIBLE);
        consultar(aqui, true);
    }

    private void apagar() {
        dondeAbierto = false;
        String anterior = tipoActivo;
        tipoActivo = "";
        ultimos = new ArrayList<RutaEvApi.PuntoCercano>();
        if (anterior.length() > 0 && mapa != null && !estaEnAuto(anterior)) {
            ponerPuntosEnMapa(anterior, "");
        }
        panel.setVisibility(View.GONE);
        pintarBotones();
    }

    private void pintarBotones() {
        for (int i = 0; i < filaBotones.getChildCount(); i++) {
            View hijo = filaBotones.getChildAt(i);
            if (!(hijo instanceof Button)) {
                continue;
            }
            Button boton = (Button) hijo;
            String texto = boton.getText().toString();
            boolean encendido = false;
            for (String[] tipo : TIPOS) {
                if (tipo[1].equals(texto)) {
                    encendido = tipo[0].equals(tipoActivo);
                }
            }
            if (texto.startsWith("Dónde")) {
                encendido = dondeAbierto;
            }
            if (encendido) {
                boton.setBackground(redondo(0xFF2F6FD0, 0xFF4FC3F7));
                boton.setTextColor(0xFFFFFFFF);
            } else {
                boton.setBackground(redondo(0xE60E1620, 0x334FC3F7));
                boton.setTextColor(0xFFEAF1F8);
            }
        }
    }

    /* -------------------------------------------------------------- datos */

    private Location ubicacion() {
        try {
            if (escena != null && escena.gps() != null) {
                return escena.gps().ultima();
            }
        } catch (Throwable ignored) {
            // sin GPS
        }
        return null;
    }

    /* v114: «¿dónde estoy?». Enseña el punto exacto del GPS, su precisión y la
       dirección, para no dar por hecho que estás en el centro de una ciudad. */
    private boolean dondeAbierto;
    private double dondePintadoLat = Double.NaN;
    private double dondePintadoLon = Double.NaN;
    private long dondePintadoMs;
    private double dondeLat = Double.NaN;
    private double dondeLon = Double.NaN;
    private String dondeDireccion = "";
    private String dondeError = "";
    private boolean dondeConsultando;
    private long dondeUltimoIntento;

    private void alternarDondeEstoy() {
        if (dondeAbierto) {
            dondeAbierto = false;
            panel.setVisibility(View.GONE);
            pintarBotones();
            return;
        }
        apagar();
        dondeAbierto = true;
        pintarBotones();
        pintarDondeEstoy();
    }

    private void pintarDondeEstoy() {
        Location aqui = ubicacion();
        panelLista.removeAllViews();
        panel.setVisibility(View.VISIBLE);
        if (aqui == null) {
            panelTitulo.setText("Todavía no tengo posición del GPS");
            textoPanel("Espera unos segundos. Si sigue así, mira que el GPS esté encendido "
                    + "y con vista al cielo (debajo de un parking no hay señal).", 0xFF9FB0C4);
            return;
        }
        panelTitulo.setText("Estás aquí");
        textoPanel(String.format(java.util.Locale.US, "%.6f, %.6f",
                aqui.getLatitude(), aqui.getLongitude()), 0xFFF2F5F8);
        StringBuilder detalles = new StringBuilder();
        if (aqui.hasAccuracy()) {
            detalles.append("Precisión ±").append(Math.round(aqui.getAccuracy())).append(" m");
        }
        if (aqui.hasSpeed()) {
            if (detalles.length() > 0) {
                detalles.append(" · ");
            }
            detalles.append(Math.round(aqui.getSpeed() * 3.6f)).append(" km/h");
        }
        if (aqui.hasAltitude()) {
            if (detalles.length() > 0) {
                detalles.append(" · ");
            }
            detalles.append(Math.round(aqui.getAltitude())).append(" m de altitud");
        }
        if (detalles.length() > 0) {
            textoPanel(detalles.toString(), 0xFF9FB0C4);
        }
        if (dondeDireccion != null && dondeDireccion.length() > 0) {
            textoPanel(dondeDireccion, 0xFF4FC3F7);
        } else if (dondeError != null && dondeError.length() > 0) {
            textoPanel("No he podido leer la calle (" + dondeError
                    + "). Las coordenadas de arriba son las buenas.", 0xFFFFB020);
            Button reintentar = new Button(actividad);
            reintentar.setText("Reintentar");
            reintentar.setAllCaps(false);
            reintentar.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            reintentar.setTextColor(0xFFFFFFFF);
            reintentar.setBackground(redondo(0xFF2F6FD0, 0xFF4FC3F7));
            reintentar.setMinWidth(0);
            reintentar.setMinimumWidth(0);
            reintentar.setMinHeight(0);
            reintentar.setMinimumHeight(0);
            reintentar.setPadding(dp(12), 0, dp(12), 0);
            LinearLayout.LayoutParams lpRe = new LinearLayout.LayoutParams(dp(120), dp(32));
            lpRe.topMargin = dp(6);
            reintentar.setLayoutParams(lpRe);
            reintentar.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dondeError = "";
                    dondeDireccion = "";
                    dondeUltimoIntento = 0L;
                    Location ahora = ubicacion();
                    if (ahora != null) {
                        pedirDireccion(ahora);
                    }
                    pintarDondeEstoy();
                }
            });
            panelLista.addView(reintentar);
        } else {
            textoPanel("Buscando la calle…", 0xFF9FB0C4);
        }
        textoPanel("La ruta siempre se calcula desde este punto del GPS, no desde "
                + "una ciudad supuesta.", 0xFF9FB0C4);
        pedirDireccion(aqui);
    }

    private void pedirDireccion(Location aqui) {
        if (dondeConsultando) {
            return;
        }
        if (System.currentTimeMillis() - dondeUltimoIntento < 10000L) {
            /* no se insiste más de una vez cada 10 s */
            return;
        }
        boolean mismoSitio = !Double.isNaN(dondeLat)
                && (float) RutaEvApi.distanciaMetros(dondeLat, dondeLon,
                aqui.getLatitude(), aqui.getLongitude()) < 40.0f;
        if (mismoSitio && dondeDireccion != null && dondeDireccion.length() > 0) {
            return;
        }
        dondeConsultando = true;
        dondeUltimoIntento = System.currentTimeMillis();
        final double lat = aqui.getLatitude();
        final double lon = aqui.getLongitude();
        hilo.execute(new Runnable() {
            @Override
            public void run() {
                String direccion = "";
                String fallo = null;
                try {
                    direccion = RutaEvApi.direccion(lat, lon);
                } catch (Throwable t) {
                    String mensaje = t.getMessage();
                    fallo = (mensaje == null || mensaje.trim().length() == 0)
                            ? t.getClass().getSimpleName() : mensaje.trim();
                }
                final String resultado = direccion;
                final String error = fallo;
                manejador.post(new Runnable() {
                    @Override
                    public void run() {
                        dondeConsultando = false;
                        if (resultado != null && resultado.length() > 0) {
                            dondeLat = lat;
                            dondeLon = lon;
                            dondeDireccion = resultado;
                            dondeError = "";
                        } else {
                            dondeError = error == null ? "sin datos en el mapa" : error;
                        }
                        if (dondeAbierto) {
                            pintarDondeEstoySinPedir();
                        }
                    }
                });
            }
        });
    }

    /** Repinta la ficha con la dirección ya sabida (sin volver a pedirla). */
    private void pintarDondeEstoySinPedir() {
        Location aqui = ubicacion();
        if (aqui == null) {
            return;
        }
        panelLista.removeAllViews();
        panelTitulo.setText("Estás aquí");
        textoPanel(String.format(java.util.Locale.US, "%.6f, %.6f",
                aqui.getLatitude(), aqui.getLongitude()), 0xFFF2F5F8);
        if (dondeDireccion != null && dondeDireccion.length() > 0) {
            textoPanel(dondeDireccion, 0xFF4FC3F7);
        } else if (dondeError != null && dondeError.length() > 0) {
            textoPanel("No he podido leer la calle (" + dondeError + ")", 0xFFFFB020);
        }
        textoPanel("La ruta siempre se calcula desde este punto del GPS, no desde "
                + "una ciudad supuesta.", 0xFF9FB0C4);
    }

    private void textoPanel(String texto, int color) {
        TextView vista = new TextView(actividad);
        vista.setText(texto);
        vista.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        vista.setTextColor(color);
        vista.setPadding(0, dp(3), 0, dp(3));
        panelLista.addView(vista);
    }

    private static String claveAuto(String tipo) {
        return ("senal".equals(tipo) ? "senales" : tipo) + "_auto";
    }

    private boolean tieneAuto(String tipo) {
        for (String[] definicion : AUTOS) {
            if (definicion[0].equals(tipo)) {
                return true;
            }
        }
        return false;
    }

    private boolean estaEnAuto(String tipo) {
        Auto auto = autos.get(tipo);
        return auto != null && auto.activo;
    }

    private String nombreAuto(String tipo) {
        for (String[] definicion : AUTOS) {
            if (definicion[0].equals(tipo)) {
                return definicion[1];
            }
        }
        return tipo;
    }

    private int radioAuto(String tipo) {
        for (String[] definicion : AUTOS) {
            if (definicion[0].equals(tipo)) {
                return Integer.parseInt(definicion[2]);
            }
        }
        return 600;
    }

    /** Mantener pulsado un botón: su tipo se pinta solo al conducir, o no. */
    private void alternarAuto(String tipo) {
        Auto auto = autos.get(tipo);
        if (auto == null) {
            auto = new Auto();
            autos.put(tipo, auto);
        }
        auto.activo = !auto.activo;
        actividad.getSharedPreferences("nav_ayudas", Context.MODE_PRIVATE)
                .edit().putBoolean(claveAuto(tipo), auto.activo).apply();
        Toast.makeText(actividad, auto.activo
                ? nombreAuto(tipo) + ": aparecen solos al conducir"
                : nombreAuto(tipo) + ": se apagan (los enciendes con el botón)",
                Toast.LENGTH_SHORT).show();
        if (!auto.activo && tipoActivo.length() == 0 && mapa != null) {
            ponerPuntosEnMapa(tipo, "");
        }
    }

    /** Pinta solo un tipo alrededor del coche, sin tocar el panel ni la lista. */
    private void autoPintar(String tipo, Location aqui) {
        Auto auto = autos.get(tipo);
        if (auto == null || !auto.activo || tipoActivo.length() > 0 || mapa == null || auto.consultando) {
            return;
        }
        boolean lejos = Double.isNaN(auto.lat)
                || (float) RutaEvApi.distanciaMetros(auto.lat, auto.lon,
                aqui.getLatitude(), aqui.getLongitude()) > 400.0f;
        if (!lejos || System.currentTimeMillis() - auto.cuando < 20000L) {
            return;
        }
        auto.consultando = true;
        auto.lat = aqui.getLatitude();
        auto.lon = aqui.getLongitude();
        auto.cuando = System.currentTimeMillis();
        final double lat = aqui.getLatitude();
        final double lon = aqui.getLongitude();
        final int radio = radioAuto(tipo);
        hilo.execute(new Runnable() {
            @Override
            public void run() {
                List<RutaEvApi.PuntoCercano> lista = null;
                try {
                    lista = RutaEvApi.buscarCercanos(lat, lon, tipo, radio);
                } catch (Exception ignorada) {
                    // sin red: se queda lo que hubiera
                }
                final List<RutaEvApi.PuntoCercano> resultado = lista;
                manejador.post(new Runnable() {
                    @Override
                    public void run() {
                        Auto actual = autos.get(tipo);
                        if (actual != null) {
                            actual.consultando = false;
                        }
                        if (resultado == null || tipoActivo.length() > 0 || actual == null || !actual.activo) {
                            return;
                        }
                        pintarEnMapa(tipo, resultado);
                    }
                });
            }
        });
    }

    /** Llamado cada segundo desde la pantalla de navegación. */
    void tick() {
        Location aqui = ubicacion();
        if (aqui == null) {
            return;
        }
        for (String[] definicion : AUTOS) {
            try {
                autoPintar(definicion[0], aqui);
            } catch (Throwable ignorado) {
                // nada
            }
        }
        if (dondeAbierto) {
            /* se repinta solo si te has movido o cada 4 s: así no parpadea */
            boolean movido = Double.isNaN(dondePintadoLat)
                    || (float) RutaEvApi.distanciaMetros(dondePintadoLat, dondePintadoLon,
                    aqui.getLatitude(), aqui.getLongitude()) > 15.0f;
            if (movido || System.currentTimeMillis() - dondePintadoMs > 4000L) {
                dondePintadoLat = aqui.getLatitude();
                dondePintadoLon = aqui.getLongitude();
                dondePintadoMs = System.currentTimeMillis();
                pintarDondeEstoy();
            }
        }
        if (tipoActivo.length() == 0) {
            return;
        }
        boolean lejos = Double.isNaN(ultimaLat)
                || (float) RutaEvApi.distanciaMetros(ultimaLat, ultimaLon, aqui.getLatitude(), aqui.getLongitude()) > MOVER_M;
        boolean caducado = System.currentTimeMillis() - ultimaConsulta > VIGENCIA_MS;
        if ((lejos || (caducado && ultimos.isEmpty())) && !consultando) {
            consultar(aqui, false);
        }
    }

    private void consultar(final Location aqui, final boolean forzar) {
        consultando = true;
        final String tipo = tipoActivo;
        final int radio = radioAmpliado > 0 ? radioAmpliado : radioDe(tipo);
        radioPintado = radio;
        ultimaLat = aqui.getLatitude();
        ultimaLon = aqui.getLongitude();
        ultimaConsulta = System.currentTimeMillis();
        hilo.execute(new Runnable() {
            @Override
            public void run() {
                List<RutaEvApi.PuntoCercano> lista = null;
                String error = null;
                try {
                    lista = RutaEvApi.buscarCercanos(aqui.getLatitude(), aqui.getLongitude(), tipo, radio);
                } catch (Exception e) {
                    String mensaje = e.getMessage();
                    error = (mensaje == null || mensaje.trim().isEmpty())
                            ? e.getClass().getSimpleName() : mensaje.trim();
                }
                final List<RutaEvApi.PuntoCercano> resultado = lista;
                final String fallo = error;
                manejador.post(new Runnable() {
                    @Override
                    public void run() {
                        consultando = false;
                        if (tipoActivo.length() == 0 || !tipo.equals(tipoActivo)) {
                            return;
                        }
                        if (resultado == null) {
                            panelLista.removeAllViews();
                            panelTitulo.setText("OpenStreetMap no contesta (" + (fallo == null ? "sin red" : fallo)
                                    + "). Toca el botón otra vez.");
                            panel.setVisibility(View.VISIBLE);
                            return;
                        }
                        List<RutaEvApi.PuntoCercano> definitiva = resultado;
                        if (definitiva.isEmpty() && radio < 20000
                                && ("cargador".equals(tipo) || "gasolinera".equals(tipo))) {
                            /* v128: en vez de «no hay», se busca más lejos. */
                            radioAmpliado = radio < 10000 ? 10000 : 20000;
                            panelLista.removeAllViews();
                            panelTitulo.setText("Ninguno cerca: amplío a "
                                    + (radioAmpliado / 1000) + " km…");
                            panel.setVisibility(View.VISIBLE);
                            consultando = false;
                            consultar(aqui, true);
                            return;
                        }
                        if ("radar".equals(tipo)) {
                            /* v111: a los radares de OSM se suman los que hayas
                               marcado tú con «Radar aquí». */
                            List<RutaEvApi.PuntoCercano> conMios =
                                    new ArrayList<RutaEvApi.PuntoCercano>(resultado);
                            conMios.addAll(radaresPropiosCerca(aqui));
                            java.util.Collections.sort(conMios, new java.util.Comparator<RutaEvApi.PuntoCercano>() {
                                @Override
                                public int compare(RutaEvApi.PuntoCercano a, RutaEvApi.PuntoCercano b) {
                                    return Float.compare(a.distanciaM, b.distanciaM);
                                }
                            });
                            definitiva = conMios;
                        }
                        Cache entrada = new Cache();
                        entrada.lista = definitiva;
                        entrada.lat = aqui.getLatitude();
                        entrada.lon = aqui.getLongitude();
                        entrada.cuando = System.currentTimeMillis();
                        cache.put(tipo, entrada);
                        ultimos = definitiva;
                        pintarEnMapa(tipo, definitiva);
                        pintarLista(tipo, definitiva);
                    }
                });
            }
        });
    }

    private int radioDe(String tipo) {
        for (String[] definicion : TIPOS) {
            if (definicion[0].equals(tipo)) {
                return Integer.parseInt(definicion[3]);
            }
        }
        return 2000;
    }

    private String nombreDe(String tipo) {
        for (String[] definicion : TIPOS) {
            if (definicion[0].equals(tipo)) {
                return definicion[1];
            }
        }
        return tipo;
    }

    private void pintarEnMapa(String tipo, List<RutaEvApi.PuntoCercano> lista) {
        if (mapa == null) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("{\"type\":\"FeatureCollection\",\"features\":[");
        boolean primero = true;
        for (RutaEvApi.PuntoCercano punto : lista) {
            if (!primero) {
                sb.append(',');
            }
            primero = false;
            String sub = punto.sub == null || punto.sub.length() == 0 ? "senal" : punto.sub;
            sb.append("{\"type\":\"Feature\",\"properties\":{\"sub\":\"").append(sub)
                    .append("\"},\"geometry\":{\"type\":\"Point\",\"coordinates\":[")
                    .append(punto.lon).append(',').append(punto.lat).append("]}}");
        }
        sb.append("]}");
        ponerPuntosEnMapa(tipo, primero ? "" : sb.toString());
    }

    private void pintarLista(final String tipo, List<RutaEvApi.PuntoCercano> lista) {
        panelLista.removeAllViews();
        if (lista.isEmpty()) {
            int usado = radioPintado > 0 ? radioPintado : radioDe(tipo);
            panelTitulo.setText(nombreDe(tipo) + ": ninguno a menos de "
                    + (usado >= 1000 ? (usado / 1000) + " km" : usado + " m")
                    + " en OpenStreetMap");
            panel.setVisibility(View.VISIBLE);
            return;
        }
        panelTitulo.setText(nombreDe(tipo) + " · " + lista.size() + " cerca · toca «Ir» para navegar");
        panel.setVisibility(View.VISIBLE);
        int tope = Math.min(15, lista.size());
        for (int i = 0; i < tope; i++) {
            final RutaEvApi.PuntoCercano punto = lista.get(i);
            LinearLayout fila = new LinearLayout(actividad);
            fila.setOrientation(LinearLayout.HORIZONTAL);
            fila.setGravity(Gravity.CENTER_VERTICAL);
            fila.setPadding(0, dp(4), 0, dp(4));

            LinearLayout textos = new LinearLayout(actividad);
            textos.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams lpTextos = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            textos.setLayoutParams(lpTextos);

            TextView nombre = new TextView(actividad);
            nombre.setText(punto.nombre);
            nombre.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            nombre.setTextColor(0xFFF2F5F8);
            nombre.setSingleLine(true);
            textos.addView(nombre);

            TextView detalle = new TextView(actividad);
            detalle.setText(distanciaTexto(punto.distanciaM)
                    + (punto.detalle == null || punto.detalle.length() == 0 ? "" : " · " + punto.detalle));
            detalle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
            detalle.setTextColor(0xFF9FB0C4);
            detalle.setSingleLine(true);
            textos.addView(detalle);
            fila.addView(textos);

            Button ir = new Button(actividad);
            ir.setText("Ir");
            ir.setAllCaps(false);
            ir.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            ir.setTextColor(0xFFFFFFFF);
            ir.setBackground(redondo(0xFF2F6FD0, 0xFF4FC3F7));
            LinearLayout.LayoutParams lpIr = new LinearLayout.LayoutParams(dp(52), dp(32));
            lpIr.leftMargin = dp(6);
            ir.setLayoutParams(lpIr);
            ir.setMinWidth(0);
            ir.setMinimumWidth(0);
            ir.setMinHeight(0);
            ir.setMinimumHeight(0);
            ir.setPadding(0, 0, 0, 0);
            ir.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ir(punto);
                }
            });
            fila.addView(ir);
            panelLista.addView(fila);
        }
    }

    private void ir(RutaEvApi.PuntoCercano punto) {
        if (escena == null) {
            return;
        }
        try {
            RutaEvApi.Lugar lugar = new RutaEvApi.Lugar();
            lugar.nombre = punto.nombre;
            lugar.detalle = punto.detalle;
            lugar.lat = punto.lat;
            lugar.lon = punto.lon;
            escena.elegirDestino(lugar);
            Toast.makeText(actividad, "Ruta hasta " + punto.nombre, Toast.LENGTH_SHORT).show();
        } catch (Throwable t) {
            Toast.makeText(actividad, "No se pudo poner la ruta", Toast.LENGTH_SHORT).show();
        }
    }

    /* ----------------------------------------------------- radares propios */

    private void guardarRadarAqui() {
        Location aqui = ubicacion();
        if (aqui == null) {
            Toast.makeText(actividad, "Sin GPS: no sé dónde estás", Toast.LENGTH_SHORT).show();
            return;
        }
        StringBuilder sb = new StringBuilder(radaresPropios());
        if (sb.length() > 0) {
            sb.append(';');
        }
        sb.append(redondear(aqui.getLatitude())).append(',').append(redondear(aqui.getLongitude()));
        actividad.getSharedPreferences("nav_radares", Context.MODE_PRIVATE)
                .edit().putString("lista", sb.toString()).apply();
        Toast.makeText(actividad, "Radar guardado en este punto", Toast.LENGTH_SHORT).show();
        if ("radar".equals(tipoActivo)) {
            consultar(aqui, true);
        }
    }

    private String radaresPropios() {
        return actividad.getSharedPreferences("nav_radares", Context.MODE_PRIVATE)
                .getString("lista", "");
    }

    private List<RutaEvApi.PuntoCercano> radaresPropiosCerca(Location aqui) {
        List<RutaEvApi.PuntoCercano> lista = new ArrayList<RutaEvApi.PuntoCercano>();
        String texto = radaresPropios();
        if (texto == null || texto.length() == 0) {
            return lista;
        }
        for (String trozo : texto.split(";")) {
            String[] partes = trozo.split(",");
            if (partes.length != 2) {
                continue;
            }
            try {
                RutaEvApi.PuntoCercano punto = new RutaEvApi.PuntoCercano();
                punto.tipo = "radar";
                punto.nombre = "Radar (marcado por ti)";
                punto.detalle = "Aviso propio";
                punto.lat = Double.parseDouble(partes[0]);
                punto.lon = Double.parseDouble(partes[1]);
                punto.distanciaM = (float) RutaEvApi.distanciaMetros(aqui.getLatitude(), aqui.getLongitude(),
                        punto.lat, punto.lon);
                lista.add(punto);
            } catch (NumberFormatException ignorado) {
                // entrada dañada
            }
        }
        return lista;
    }

    private static String redondear(double valor) {
        return String.format(java.util.Locale.US, "%.6f", valor);
    }

    /* --------------------------------------------------------------- varios */

    private String distanciaTexto(float metros) {
        if (metros < 0) {
            return "";
        }
        if (metros < 950) {
            return Math.round(metros / 10.0f) * 10 + " m";
        }
        return String.format(java.util.Locale.US, "%.1f km", metros / 1000.0f);
    }

    private GradientDrawable redondo(int color, int borde) {
        GradientDrawable fondo = new GradientDrawable();
        fondo.setColor(color);
        fondo.setCornerRadius(dp(12));
        fondo.setStroke(Math.max(1, dp(1)), borde);
        return fondo;
    }

    private int dp(int valor) {
        return Math.round(valor * actividad.getResources().getDisplayMetrics().density);
    }

    /** Cierra la lista y la ficha, para dejar el mapa limpio al iniciar la marcha. */
    void ocultarTodo() {
        apagar();
        dondeAbierto = false;
        panel.setVisibility(View.GONE);
        pintarBotones();
    }

    void cerrar() {
        try {
            hilo.shutdownNow();
        } catch (Throwable ignored) {
            // nada
        }
        manejador.removeCallbacksAndMessages(null);
    }
}
