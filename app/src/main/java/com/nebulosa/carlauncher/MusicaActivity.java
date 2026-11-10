package com.nebulosa.carlauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * v148: pantalla de Música de Nebulosa.
 *
 * Izquierda: reproductor con lo que está sonando de verdad (título, artista,
 * carátula, tiempos y controles) tomado de la sesión de música del móvil.
 * Derecha: buscador, reproductores activos y el historial real de lo escuchado.
 */
public class MusicaActivity extends Activity {

    private static final int ACENTO = 0xFF4FC3F7;
    private static final int TEXTO = 0xFFEAF6FF;
    private static final int SUAVE = 0xFF8FB3CC;
    private static final int TENUE = 0xFFFFD24A;
    private static final int BORDE = 0x44FFFFFF;
    private static final int CRISTAL = 0x26FFFFFF;

    private TextView tituloVista;
    private TextView artistaVista;
    private TextView fuenteVista;
    private TextView actualVista;
    private TextView totalVista;
    private TextView horaVista;
    private TextView bateriaVista;
    private ImageView caratulaVista;
    private BarraProgreso barraVista;
    private LinearLayout filaReproductores;
    private GridLayout rejilla;
    private TextView avisoVista;
    private BotonTransporte botonTransporte;

    private final Handler manejador = new Handler(Looper.getMainLooper());
    private String firmaHistorial = "";
    private String firmaSesiones = "";
    private String tituloAnterior = "";
    private final SimpleDateFormat formatoHora = new SimpleDateFormat("HH:mm", Locale.getDefault());

    private final Runnable latido = new Runnable() {
        @Override // java.lang.Runnable
        public void run() {
            refrescar();
            manejador.postDelayed(this, 700L);
        }
    };

    @Override // android.app.Activity
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        try {
            setContentView(construir());
        } catch (Throwable t) {
            TextView error = new TextView(this);
            error.setText("No se ha podido abrir Música");
            error.setTextColor(TEXTO);
            setContentView(error);
        }
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        manejador.removeCallbacks(latido);
        manejador.post(latido);
    }

    @Override // android.app.Activity
    protected void onPause() {
        manejador.removeCallbacks(latido);
        super.onPause();
    }

    /* ---------------------------------------------------------------- vistas */

    private View construir() {
        FrameLayout raiz = new FrameLayout(this);
        GradientDrawable fondo = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF1C2E4C, 0xFF0E1727, 0xFF070B12});
        raiz.setBackground(fondo);

        /* --- barra de arriba --- */
        LinearLayout arriba = new LinearLayout(this);
        arriba.setOrientation(LinearLayout.HORIZONTAL);
        arriba.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout.LayoutParams parametrosArriba = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(62));
        parametrosArriba.leftMargin = dp(20);
        parametrosArriba.rightMargin = dp(20);
        parametrosArriba.topMargin = dp(12);
        raiz.addView(arriba, parametrosArriba);

        TextView volver = cajaTexto("\u2190", 26.0f, TEXTO, false);
        volver.setGravity(Gravity.CENTER);
        volver.setBackground(cristal(16.0f, 0x2EFFFFFF, BORDE));
        volver.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public void onClick(View v) {
                finish();
            }
        });
        arriba.addView(volver, new LinearLayout.LayoutParams(dp(52), dp(52)));

        LinearLayout titulos = new LinearLayout(this);
        titulos.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams parametrosTitulos = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        parametrosTitulos.leftMargin = dp(16);
        arriba.addView(titulos, parametrosTitulos);
        TextView nombre = cajaTexto("Música", 25.0f, TEXTO, true);
        titulos.addView(nombre);
        TextView lema = cajaTexto("Controla lo que suena y elige qué poner", 12.5f, SUAVE, false);
        titulos.addView(lema);

        View hueco = new View(this);
        arriba.addView(hueco, new LinearLayout.LayoutParams(0, 1, 1.0f));

        this.bateriaVista = cajaTexto("", 13.0f, SUAVE, false);
        LinearLayout.LayoutParams parametrosBateria = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        parametrosBateria.rightMargin = dp(16);
        arriba.addView(this.bateriaVista, parametrosBateria);

        this.horaVista = cajaTexto("", 26.0f, TEXTO, true);
        arriba.addView(this.horaVista);

        /* --- cuerpo: reproductor + biblioteca --- */
        LinearLayout cuerpo = new LinearLayout(this);
        cuerpo.setOrientation(LinearLayout.HORIZONTAL);
        FrameLayout.LayoutParams parametrosCuerpo = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        parametrosCuerpo.leftMargin = dp(20);
        parametrosCuerpo.rightMargin = dp(20);
        parametrosCuerpo.topMargin = dp(84);
        parametrosCuerpo.bottomMargin = dp(18);
        raiz.addView(cuerpo, parametrosCuerpo);

        cuerpo.addView(reproductor(), new LinearLayout.LayoutParams(dp(300),
                ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout.LayoutParams parametrosBiblioteca = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1.0f);
        parametrosBiblioteca.leftMargin = dp(16);
        cuerpo.addView(biblioteca(), parametrosBiblioteca);
        return raiz;
    }

    private View reproductor() {
        LinearLayout tarjeta = tarjeta(ACENTO);
        tarjeta.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView etiqueta = cajaTexto("\u25CF  REPRODUCIENDO AHORA", 10.0f, ACENTO, true);
        etiqueta.setLetterSpacing(0.12f);
        LinearLayout.LayoutParams parametrosEtiqueta = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tarjeta.addView(etiqueta, parametrosEtiqueta);

        /* v151: la carátula ocupa el hueco que sobra, así la tarjeta nunca se
           sale por abajo sea cual sea la pantalla del coche. */
        FrameLayout huecoCaratula = new FrameLayout(this);
        LinearLayout.LayoutParams parametrosHueco = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1.0f);
        parametrosHueco.topMargin = dp(8);
        parametrosHueco.bottomMargin = dp(6);
        tarjeta.addView(huecoCaratula, parametrosHueco);
        this.caratulaVista = new ImageView(this);
        this.caratulaVista.setScaleType(ImageView.ScaleType.CENTER_CROP);
        this.caratulaVista.setBackground(cristal(16.0f, 0x330E1727, 0x33FFFFFF));
        this.caratulaVista.setClipToOutline(true);
        huecoCaratula.addView(this.caratulaVista, new FrameLayout.LayoutParams(dp(120), dp(120),
                Gravity.CENTER));

        this.tituloVista = cajaTexto("Sin reproducción", 18.0f, TEXTO, true);
        this.tituloVista.setSingleLine(true);
        this.tituloVista.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams parametrosTitulo = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        parametrosTitulo.topMargin = dp(8);
        tarjeta.addView(this.tituloVista, parametrosTitulo);

        this.artistaVista = cajaTexto("Abre un reproductor en el móvil", 12.5f, SUAVE, false);
        this.artistaVista.setSingleLine(true);
        this.artistaVista.setEllipsize(TextUtils.TruncateAt.END);
        tarjeta.addView(this.artistaVista);

        this.barraVista = new BarraProgreso(this);
        this.barraVista.colores(0x33FFFFFF, ACENTO);
        LinearLayout.LayoutParams parametrosBarra = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(8));
        parametrosBarra.topMargin = dp(8);
        tarjeta.addView(this.barraVista, parametrosBarra);

        LinearLayout tiempos = new LinearLayout(this);
        tiempos.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams parametrosTiempos = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        parametrosTiempos.topMargin = dp(2);
        tarjeta.addView(tiempos, parametrosTiempos);
        this.actualVista = cajaTexto("0:00", 10.5f, SUAVE, false);
        tiempos.addView(this.actualVista, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f));
        this.totalVista = cajaTexto("0:00", 10.5f, SUAVE, false);
        this.totalVista.setGravity(Gravity.RIGHT);
        tiempos.addView(this.totalVista, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f));

        LinearLayout controles = new LinearLayout(this);
        controles.setOrientation(LinearLayout.HORIZONTAL);
        controles.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams parametrosControles = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        parametrosControles.topMargin = dp(8);
        tarjeta.addView(controles, parametrosControles);

        BotonTransporte atras = new BotonTransporte(this);
        atras.setBackground(cristal(30.0f, 0x26FFFFFF, BORDE));
        atras.tipo(BotonTransporte.ATRAS);
        atras.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public void onClick(View v) {
                ControlMusica.enviar(MusicaActivity.this, 88);
                manejador.postDelayed(new Runnable() {
                    @Override // java.lang.Runnable
                    public void run() {
                        refrescar();
                    }
                }, 400L);
            }
        });
        controles.addView(atras, new LinearLayout.LayoutParams(dp(48), dp(48)));

        this.botonTransporte = new BotonTransporte(this);
        this.botonTransporte.setBackground(cristal(40.0f, 0xFF4FC3F7, 0x00000000));
        this.botonTransporte.color(0xFF06121C);
        this.botonTransporte.tipo(BotonTransporte.PLAY);
        this.botonTransporte.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public void onClick(View v) {
                ControlMusica.enviar(MusicaActivity.this, 85);
                manejador.postDelayed(new Runnable() {
                    @Override // java.lang.Runnable
                    public void run() {
                        refrescar();
                    }
                }, 400L);
            }
        });
        LinearLayout.LayoutParams parametrosPlay = new LinearLayout.LayoutParams(dp(64), dp(64));
        parametrosPlay.leftMargin = dp(18);
        parametrosPlay.rightMargin = dp(18);
        controles.addView(this.botonTransporte, parametrosPlay);

        BotonTransporte siguiente = new BotonTransporte(this);
        siguiente.setBackground(cristal(30.0f, 0x26FFFFFF, BORDE));
        siguiente.tipo(BotonTransporte.SIGUIENTE);
        siguiente.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public void onClick(View v) {
                ControlMusica.enviar(MusicaActivity.this, 87);
                manejador.postDelayed(new Runnable() {
                    @Override // java.lang.Runnable
                    public void run() {
                        refrescar();
                    }
                }, 400L);
            }
        });
        controles.addView(siguiente, new LinearLayout.LayoutParams(dp(48), dp(48)));

        this.fuenteVista = cajaTexto("", 11.5f, SUAVE, false);
        this.fuenteVista.setGravity(Gravity.CENTER);
        this.fuenteVista.setSingleLine(true);
        this.fuenteVista.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams parametrosFuente = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        parametrosFuente.topMargin = dp(8);
        tarjeta.addView(this.fuenteVista, parametrosFuente);

        return tarjeta;
    }

    private View biblioteca() {
        LinearLayout tarjeta = tarjeta(0x66FFFFFF);

        LinearLayout buscador = new LinearLayout(this);
        buscador.setOrientation(LinearLayout.HORIZONTAL);
        buscador.setGravity(Gravity.CENTER_VERTICAL);
        buscador.setBackground(cristal(15.0f, 0x1FFFFFFF, BORDE));
        buscador.setPadding(dp(16), 0, dp(12), 0);
        buscador.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public void onClick(View v) {
                pedirCancion();
            }
        });
        LinearLayout.LayoutParams parametrosBuscador = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50));
        tarjeta.addView(buscador, parametrosBuscador);

        TextView lupa = cajaTexto("\u2315", 19.0f, SUAVE, false);
        lupa.setPadding(0, 0, dp(10), 0);
        buscador.addView(lupa);
        TextView textoBuscar = cajaTexto("Busca una canción para reproducirla en el móvil",
                15.0f, SUAVE, false);
        textoBuscar.setSingleLine(true);
        textoBuscar.setEllipsize(TextUtils.TruncateAt.END);
        buscador.addView(textoBuscar, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f));
        TextView botonVoz = cajaTexto("PEDIR", 12.0f, ACENTO, true);
        botonVoz.setPadding(dp(12), dp(6), dp(12), dp(6));
        botonVoz.setBackground(cristal(10.0f, 0x334FC3F7, 0x664FC3F7));
        botonVoz.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public void onClick(View v) {
                pedirCancion();
            }
        });
        buscador.addView(botonVoz);

        tarjeta.addView(etiqueta("Reproductores", "elige de dónde suena"));

        this.filaReproductores = new LinearLayout(this);
        this.filaReproductores.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams parametrosFila = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        parametrosFila.topMargin = dp(6);
        tarjeta.addView(this.filaReproductores, parametrosFila);

        tarjeta.addView(etiqueta("Lo último que has escuchado", "de tu historial real"));

        this.rejilla = new GridLayout(this);
        this.rejilla.setColumnCount(6);
        LinearLayout.LayoutParams parametrosRejilla = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1.0f);
        parametrosRejilla.topMargin = dp(6);
        tarjeta.addView(this.rejilla, parametrosRejilla);

        this.avisoVista = cajaTexto("", 12.5f, TENUE, false);
        this.avisoVista.setVisibility(View.GONE);
        tarjeta.addView(this.avisoVista);
        return tarjeta;
    }

    private View etiqueta(String titulo, String coletilla) {
        LinearLayout fila = new LinearLayout(this);
        fila.setOrientation(LinearLayout.HORIZONTAL);
        fila.setGravity(Gravity.BOTTOM);
        LinearLayout.LayoutParams parametros = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        parametros.topMargin = dp(16);
        fila.setLayoutParams(parametros);
        fila.addView(cajaTexto(titulo, 15.0f, TEXTO, true));
        TextView resto = cajaTexto("  " + coletilla, 11.5f, 0xFF7A9AB4, false);
        resto.setPadding(0, 0, 0, dp(1));
        fila.addView(resto);
        return fila;
    }

    /* ------------------------------------------------------------- refrescar */

    private void refrescar() {
        try {
            pintarHora();
            pintarReproductor();
            pintarSesiones();
            pintarHistorial();
        } catch (Throwable ignorado) {
            // la pantalla no se rompe por un dato raro
        }
    }

    private void pintarHora() {
        this.horaVista.setText(this.formatoHora.format(new Date()));
        int nivel = nivelBateria();
        this.bateriaVista.setText(nivel >= 0 ? ("Bat. " + nivel + " %") : "");
    }

    private void pintarReproductor() {
        boolean hay = ServicioMusica.haySesion;
        String titulo = hay ? ServicioMusica.titulo : "";
        String artista = hay ? ServicioMusica.artista : "";
        this.tituloVista.setText(titulo.length() > 0 ? titulo : "Sin reproducción");
        this.artistaVista.setText(artista.length() > 0 ? artista
                : (hay ? "Sin datos del reproductor" : "Abre un reproductor en el móvil"));
        this.botonTransporte.tipo(ServicioMusica.sonando
                ? BotonTransporte.PAUSA : BotonTransporte.PLAY);
        this.caratulaVista.setImageBitmap(ServicioMusica.caratula);
        long duracion = ServicioMusica.duracionMs;
        long posicion = ServicioMusica.posicionActualMs();
        if (duracion > 0) {
            this.barraVista.fraccion((float) posicion / (float) duracion);
            this.totalVista.setText(duracionTexto(duracion));
        } else {
            this.barraVista.fraccion(0.0f);
            this.totalVista.setText("0:00");
        }
        this.actualVista.setText(duracionTexto(posicion));
        String paquete = ServicioMusica.paquete;
        String nombre = nombreDe(paquete);
        this.fuenteVista.setText(nombre.length() > 0 ? ("Desde " + nombre) : "");
        if (hay && titulo.length() > 0) {
            HistorialMusica.anotar(this, titulo, artista, paquete);
            if (!titulo.equals(this.tituloAnterior)) {
                this.tituloAnterior = titulo;
                this.firmaHistorial = "";
            }
        }
    }

    private void pintarSesiones() {
        List<String[]> lista = ServicioMusica.appsMusica;
        String habitual = "";
        try {
            habitual = Tema.prefs(this).getString(Tema.K_APP_MUSICA, "");
        } catch (Throwable ignorado) {
        }
        StringBuilder firma = new StringBuilder(habitual);
        if (lista != null) {
            for (int i = 0; i < lista.size(); i++) {
                firma.append(lista.get(i)[0]).append(',');
            }
        }
        if (firma.toString().equals(this.firmaSesiones) && this.filaReproductores.getChildCount() > 0) {
            return;
        }
        this.firmaSesiones = firma.toString();
        this.filaReproductores.removeAllViews();
        if (lista == null || lista.isEmpty()) {
            /* v151: antes se salía aquí y el botón "+ Elegir" no llegaba a
               pintarse nunca cuando no había sesiones. */
            TextView ninguno = cajaTexto("Ninguna app está sonando", 12.0f, SUAVE, false);
            ninguno.setSingleLine(true);
            LinearLayout.LayoutParams parametrosNinguno = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);
            parametrosNinguno.rightMargin = dp(10);
            this.filaReproductores.addView(ninguno, parametrosNinguno);
        }
        for (int i = 0; i < lista.size() && i < 4; i++) {
            final String paquete = lista.get(i)[0];
            String nombre = lista.get(i)[1];
            boolean activo = paquete != null && paquete.equals(ServicioMusica.paquete);
            TextView chip = cajaTexto(nombre, 13.5f, activo ? 0xFFECFAFF : 0xFFD6E8F4, activo);
            chip.setSingleLine(true);
            chip.setEllipsize(TextUtils.TruncateAt.END);
            chip.setGravity(Gravity.CENTER_VERTICAL);
            chip.setPadding(dp(14), dp(12), dp(14), dp(12));
            chip.setBackground(cristal(14.0f, activo ? 0x504FC3F7 : 0x1FFFFFFF,
                    activo ? 0xAA4FC3F7 : BORDE));
            chip.setOnClickListener(new View.OnClickListener() {
                @Override // android.view.View.OnClickListener
                public void onClick(View v) {
                    ServicioMusica.controlar(paquete);
                    refrescar();
                }
            });
            LinearLayout.LayoutParams parametros = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);
            parametros.rightMargin = dp(10);
            this.filaReproductores.addView(chip, parametros);
        }
        /* v150: el reproductor habitual, aunque ahora mismo no tenga sesión. */
        boolean habitualActivo = false;
        if (lista != null) {
            for (int i = 0; i < lista.size(); i++) {
                if (habitual.equals(lista.get(i)[0])) {
                    habitualActivo = true;
                }
            }
        }
        if (habitual.length() > 0 && !habitualActivo) {
            TextView chipHabitual = cajaTexto(nombreDe(habitual) + "  (abrir)", 13.0f, 0xFF9FBED4, false);
            chipHabitual.setSingleLine(true);
            chipHabitual.setEllipsize(TextUtils.TruncateAt.END);
            chipHabitual.setGravity(Gravity.CENTER_VERTICAL);
            chipHabitual.setPadding(dp(14), dp(12), dp(14), dp(12));
            chipHabitual.setBackground(cristal(14.0f, 0x14FFFFFF, BORDE));
            chipHabitual.setOnClickListener(new View.OnClickListener() {
                @Override // android.view.View.OnClickListener
                public void onClick(View v) {
                    try {
                        abrirApp(Tema.prefs(MusicaActivity.this).getString(Tema.K_APP_MUSICA, ""));
                    } catch (Throwable ignorado) {
                    }
                }
            });
            LinearLayout.LayoutParams parametrosHabitual = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);
            parametrosHabitual.rightMargin = dp(10);
            this.filaReproductores.addView(chipHabitual, parametrosHabitual);
        }
        TextView chipElegir = cajaTexto("+ Elegir", 13.0f, ACENTO, true);
        chipElegir.setGravity(Gravity.CENTER);
        chipElegir.setPadding(dp(12), dp(12), dp(12), dp(12));
        chipElegir.setBackground(cristal(14.0f, 0x334FC3F7, 0x664FC3F7));
        chipElegir.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public void onClick(View v) {
                elegirReproductor();
            }
        });
        this.filaReproductores.addView(chipElegir,
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    /* v150: elegir el reproductor habitual entre todas las apps instaladas. */
    private void elegirReproductor() {
        try {
            java.util.LinkedHashMap<String, String> mapa = new java.util.LinkedHashMap<>();
            android.content.pm.PackageManager gestor = getPackageManager();
            List<String[]> activas = ServicioMusica.appsMusica;
            if (activas != null) {
                for (int i = 0; i < activas.size(); i++) {
                    mapa.put(activas.get(i)[0], activas.get(i)[1]);
                }
            }
            try {
                Intent intento = new Intent(Intent.ACTION_MAIN);
                intento.addCategory(Intent.CATEGORY_APP_MUSIC);
                List<android.content.pm.ResolveInfo> encontradas = gestor.queryIntentActivities(intento, 0);
                for (int i = 0; i < encontradas.size(); i++) {
                    android.content.pm.ResolveInfo info = encontradas.get(i);
                    if (info.activityInfo == null) {
                        continue;
                    }
                    String paquete = info.activityInfo.packageName;
                    if (!mapa.containsKey(paquete)) {
                        mapa.put(paquete, String.valueOf(info.loadLabel(gestor)));
                    }
                }
            } catch (Throwable ignorado) {
            }
            /* v153: algunas apps de música (Meld, Metrolist, Musicolet…) no se
               declaran con CATEGORY_APP_MUSIC ni tienen MediaBrowserService, así
               que nunca aparecían. Barrido adicional por ACTION_MAIN con los
               paquetes conocidos. */
            String[] conocidos = { "meld", "com.musicolet", "com.maxmpz.audioplayer",
                    "com.spotify.music", "com.google.android.apps.youtube.music" };
            for (int i = 0; i < conocidos.length; i++) {
                String paquete = conocidos[i];
                if (!paquete.contains("*") && !mapa.containsKey(paquete)) {
                    try {
                        android.content.pm.ApplicationInfo info =
                                gestor.getApplicationInfo(paquete, 0);
                        mapa.put(paquete, String.valueOf(gestor.getApplicationLabel(info)));
                    } catch (Throwable ignorado) {
                    }
                } else if (paquete.contains("*")) {
                    String prefijo = paquete.substring(0, paquete.indexOf('*'));
                    try {
                        List<android.content.pm.ApplicationInfo> instalados =
                                gestor.getInstalledApplications(0);
                        for (int k = 0; k < instalados.size(); k++) {
                            android.content.pm.ApplicationInfo info = instalados.get(k);
                            if (info.packageName != null &&
                                    info.packageName.startsWith(prefijo) &&
                                    !mapa.containsKey(info.packageName)) {
                                mapa.put(info.packageName,
                                        String.valueOf(gestor.getApplicationLabel(info)));
                            }
                        }
                    } catch (Throwable ignorado) {
                    }
                }
            }
            try {
                Intent intento = new Intent("android.media.browse.MediaBrowserService");
                List<android.content.pm.ResolveInfo> encontradas = gestor.queryIntentServices(intento, 0);
                for (int i = 0; i < encontradas.size(); i++) {
                    android.content.pm.ResolveInfo info = encontradas.get(i);
                    if (info.serviceInfo == null) {
                        continue;
                    }
                    String paquete = info.serviceInfo.packageName;
                    if (!mapa.containsKey(paquete)) {
                        mapa.put(paquete, String.valueOf(info.loadLabel(gestor)));
                    }
                }
            } catch (Throwable ignorado) {
            }
            if (mapa.isEmpty()) {
                aviso("No encuentro ningún reproductor instalado");
                return;
            }
            String actual = Tema.prefs(this).getString(Tema.K_APP_MUSICA, "");
            final String[] paquetes = new String[mapa.size()];
            final String[] nombres = new String[mapa.size()];
            int posicion = 0;
            for (java.util.Map.Entry<String, String> entrada : mapa.entrySet()) {
                paquetes[posicion] = entrada.getKey();
                nombres[posicion] = entrada.getValue()
                        + (entrada.getKey().equals(actual) ? "   \u2713 habitual" : "");
                posicion++;
            }
            new AlertDialog.Builder(this)
                    .setTitle("Reproductor habitual")
                    .setItems(nombres, new DialogInterface.OnClickListener() {
                        @Override // android.content.DialogInterface.OnClickListener
                        public void onClick(DialogInterface dialogo, int cual) {
                            elegido(paquetes[cual], nombres[cual]);
                        }
                    })
                    .setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null)
                    .show();
        } catch (Throwable t) {
            aviso("No se ha podido abrir la lista de reproductores");
        }
    }

    private void elegido(String paquete, String nombre) {
        try {
            Tema.prefs(this).edit().putString(Tema.K_APP_MUSICA, paquete).apply();
        } catch (Throwable ignorado) {
        }
        this.firmaSesiones = "";
        boolean controlado = ServicioMusica.controlar(paquete);
        if (controlado) {
            aviso("Ahora manda " + nombre);
        } else {
            aviso("Se abre " + nombre + ": dale al play y ya se controla desde aquí");
            abrirApp(paquete);
        }
        refrescar();
    }

    private void abrirApp(String paquete) {
        try {
            if (paquete == null || paquete.length() == 0) {
                return;
            }
            Intent intento = getPackageManager().getLaunchIntentForPackage(paquete);
            if (intento != null) {
                intento.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intento);
            } else {
                aviso("No se puede abrir " + nombreDe(paquete) +
                        " desde el coche: ábrela en el móvil y dale al play");
            }
        } catch (Throwable ignorado) {
            aviso("No se ha podido abrir " + nombreDe(paquete));
        }
    }

    private void pintarHistorial() {
        String firma = HistorialMusica.firma(this);
        if (firma.equals(this.firmaHistorial) && this.rejilla.getChildCount() > 0) {
            return;
        }
        this.firmaHistorial = firma;
        this.rejilla.removeAllViews();
        List<String[]> historial = HistorialMusica.leer(this);
        if (historial.isEmpty()) {
            TextView vacio = cajaTexto(
                    "Aquí saldrá lo que vayas escuchando. Pon algo en el móvil y aparecerá solo.",
                    13.0f, SUAVE, false);
            this.rejilla.addView(vacio);
            return;
        }
        int lado = ladoTarjeta();
        int columnas = 6;
        for (int i = 0; i < historial.size() && i < 12; i++) {
            final String titulo = historial.get(i)[0];
            final String artista = historial.get(i)[1];
            final String paquete = historial.get(i)[2];

            LinearLayout celda = new LinearLayout(this);
            celda.setOrientation(LinearLayout.VERTICAL);
            celda.setOnClickListener(new View.OnClickListener() {
                @Override // android.view.View.OnClickListener
                public void onClick(View v) {
                    reproducir(titulo, artista, paquete);
                }
            });

            TextView cuadro = cajaTexto("\u266B", 22.0f, 0x8CFFFFFF, false);
            cuadro.setGravity(Gravity.CENTER);
            cuadro.setBackground(cristal(14.0f, colorDe(titulo), 0x22FFFFFF));
            celda.addView(cuadro, new LinearLayout.LayoutParams(lado, lado));

            TextView nombre = cajaTexto(titulo, 11.0f, 0xFFC4DEF0, false);
            nombre.setSingleLine(true);
            nombre.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams parametrosNombre = new LinearLayout.LayoutParams(lado,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            parametrosNombre.topMargin = dp(5);
            celda.addView(nombre, parametrosNombre);

            TextView abajo = cajaTexto(artista.length() > 0 ? artista : nombreDe(paquete),
                    9.0f, 0xFF7290A8, false);
            abajo.setSingleLine(true);
            abajo.setEllipsize(TextUtils.TruncateAt.END);
            celda.addView(abajo, new LinearLayout.LayoutParams(lado,
                    ViewGroup.LayoutParams.WRAP_CONTENT));

            GridLayout.LayoutParams parametrosCelda = new GridLayout.LayoutParams();
            parametrosCelda.width = lado;
            parametrosCelda.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            parametrosCelda.setMargins(dp(4), dp(4), dp(4), dp(4));
            parametrosCelda.columnSpec = GridLayout.spec(i % columnas, 1);
            parametrosCelda.rowSpec = GridLayout.spec(i / columnas, 1);
            this.rejilla.addView(celda, parametrosCelda);
        }
    }

    /* ---------------------------------------------------------------- acciones */

    private void pedirCancion() {
        try {
            final EditText campo = new EditText(this);
            campo.setHint("Canción, artista o lista");
            campo.setInputType(InputType.TYPE_CLASS_TEXT);
            campo.setTextColor(Color.BLACK);
            new AlertDialog.Builder(this)
                    .setTitle("¿Qué quieres escuchar?")
                    .setView(campo)
                    .setPositiveButton("Reproducir", new DialogInterface.OnClickListener() {
                        @Override // android.content.DialogInterface.OnClickListener
                        public void onClick(DialogInterface dialogo, int boton) {
                            String consulta = campo.getText().toString().trim();
                            if (consulta.length() > 0) {
                                /* v153: si no suena nada, pide al reproductor
                                   habitual que el usuario fijó (+ Elegir), no
                                   al primer intent que pille el sistema. */
                                String paquete = ServicioMusica.paquete;
                                if (paquete == null || paquete.length() == 0) {
                                    paquete = Tema.prefs(MusicaActivity.this).getString(Tema.K_APP_MUSICA, "");
                                }
                                if (paquete == null || paquete.length() == 0) {
                                    aviso("Elige primero un reproductor habitual (+ Elegir)");
                                    return;
                                }
                                reproducir(consulta, "", paquete);
                            }
                        }
                    })
                    .setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null)
                    .show();
        } catch (Throwable t) {
            aviso("No se ha podido abrir la búsqueda");
        }
    }

    /** Pide al reproductor que ponga algo. No todos los reproductores lo aceptan. */
    private void reproducir(String consulta, String artista, String paquete) {
        String texto = (consulta + (artista.length() > 0 ? " " + artista : "")).trim();
        try {
            Intent intento = new Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH);
            intento.putExtra(android.app.SearchManager.QUERY, texto);
            if (paquete != null && paquete.length() > 0) {
                intento.setPackage(paquete);
            } else {
                aviso("Elige primero un reproductor habitual (+ Elegir)");
                return;
            }
            intento.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intento);
        } catch (Throwable ignorado) {
            aviso("Este reproductor no acepta búsquedas desde el coche");
        }
    }

    private void aviso(String texto) {
        try {
            if (this.avisoVista != null) {
                this.avisoVista.setText(texto);
                this.avisoVista.setVisibility(View.VISIBLE);
                this.avisoVista.postDelayed(new Runnable() {
                    @Override // java.lang.Runnable
                    public void run() {
                        if (avisoVista != null) {
                            avisoVista.setVisibility(View.GONE);
                        }
                    }
                }, 4000L);
            }
        } catch (Throwable ignorado) {
        }
    }

    /* ------------------------------------------------------------------ ayudas */

    private String nombreDe(String paquete) {
        try {
            if (paquete == null || paquete.length() == 0) {
                return "";
            }
            List<String[]> lista = ServicioMusica.appsMusica;
            if (lista != null) {
                for (int i = 0; i < lista.size(); i++) {
                    if (paquete.equals(lista.get(i)[0])) {
                        return lista.get(i)[1];
                    }
                }
            }
            if (paquete.contains("spotify")) {
                return "Spotify";
            }
            if (paquete.contains("youtube")) {
                return "YouTube Music";
            }
            try {
                android.content.pm.PackageManager gestor = getPackageManager();
                android.content.pm.ApplicationInfo info = gestor.getApplicationInfo(paquete, 0);
                return String.valueOf(gestor.getApplicationLabel(info));
            } catch (Throwable ignorado) {
                return paquete;
            }
        } catch (Throwable ignorado) {
            return "";
        }
    }

    private int nivelBateria() {
        try {
            Intent estado = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (estado == null) {
                return -1;
            }
            int nivel = estado.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int escala = estado.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            if (nivel < 0 || escala <= 0) {
                return -1;
            }
            return Math.round((nivel * 100.0f) / escala);
        } catch (Throwable ignorado) {
            return -1;
        }
    }

    private int ladoTarjeta() {
        int ancho = getResources().getDisplayMetrics().widthPixels;
        int disponible = ancho - dp(20) - dp(20) - dp(300) - dp(16) - dp(36);
        int lado = (disponible - (dp(8) * 5)) / 6;
        return Math.max(dp(84), lado);
    }

    private static String duracionTexto(long milisegundos) {
        if (milisegundos < 0) {
            milisegundos = 0;
        }
        long total = milisegundos / 1000L;
        long minutos = total / 60L;
        long segundos = total % 60L;
        return minutos + ":" + (segundos < 10 ? "0" : "") + segundos;
    }

    /** Color estable a partir del título, para que cada disco tenga el suyo. */
    private static int colorDe(String texto) {
        int codigo = texto == null ? 0 : texto.hashCode();
        int r = 28 + (Math.abs(codigo) % 44);
        int g = 36 + (Math.abs(codigo / 7) % 44);
        int b = 52 + (Math.abs(codigo / 13) % 48);
        return Color.rgb(r, g, b);
    }

    private TextView cajaTexto(String texto, float tamano, int color, boolean negrita) {
        TextView vista = new TextView(this);
        vista.setText(texto);
        vista.setTextSize(TypedValue.COMPLEX_UNIT_SP, tamano);
        vista.setTextColor(color);
        if (negrita) {
            vista.setTypeface(vista.getTypeface(), android.graphics.Typeface.BOLD);
        }
        return vista;
    }

    private LinearLayout tarjeta(int colorBorde) {
        LinearLayout tarjeta = new LinearLayout(this);
        tarjeta.setOrientation(LinearLayout.VERTICAL);
        tarjeta.setPadding(dp(18), dp(16), dp(18), dp(16));
        tarjeta.setBackground(cristal(24.0f, CRISTAL, colorBorde));
        return tarjeta;
    }

    private GradientDrawable cristal(float radio, int relleno, int borde) {
        GradientDrawable forma = new GradientDrawable();
        forma.setCornerRadius(dp(radio));
        forma.setColor(relleno);
        if (borde != 0) {
            forma.setStroke(Math.max(1, dp(1.0f)), borde);
        }
        return forma;
    }

    private int dp(float valor) {
        return Math.round(valor * getResources().getDisplayMetrics().density);
    }

    /** Para abrir la pantalla desde cualquier sitio. */
    static void abrir(Context contexto) {
        try {
            Intent intento = new Intent(contexto, MusicaActivity.class);
            intento.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            contexto.startActivity(intento);
        } catch (Throwable ignorado) {
        }
    }
}
