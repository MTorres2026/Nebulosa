package com.nebulosa.carlauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;
import java.util.Locale;

/**
 * v155: pantalla de Música reducida a lo esencial.
 *
 * Solo un botón Abrir para lanzar el reproductor predeterminado elegido
 * con + Elegir. Nada de reproductor integrado ni caratula: la musica suena
 * dentro de la aplicacion que el usuario haya puesto.
 */
public class MusicaActivity extends Activity {

    private static final int ACENTO = 0xFF4FC3F7;
    private static final int TEXTO = 0xFFEAF6FF;
    private static final int SUAVE = 0xFF8FB3CC;
    private static final int BORDE = 0x44FFFFFF;
    private static final int CRISTAL = 0x26FFFFFF;

    private final Handler manejador = new Handler(Looper.getMainLooper());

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
            error.setText("No se ha podido abrir Musica");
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
        TextView nombre = cajaTexto("Musica", 25.0f, TEXTO, true);
        titulos.addView(nombre);
        TextView lema = cajaTexto("Abre tu reproductor de musica", 12.5f, SUAVE, false);
        titulos.addView(lema);

        View hueco = new View(this);
        arriba.addView(hueco, new LinearLayout.LayoutParams(0, 1, 1.0f));

        /* --- centro: solo el boton Abrir --- */
        LinearLayout centro = new LinearLayout(this);
        centro.setOrientation(LinearLayout.VERTICAL);
        centro.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams parametrosCentro = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        raiz.addView(centro, parametrosCentro);

        TextView etiqueta = cajaTexto("Reproductor predeterminado", 15.0f, TEXTO, true);
        centro.addView(etiqueta);

        this.botonAbrir = cajaTexto("Ninguno elegido", 13.0f, SUAVE, false);
        centro.addView(this.botonAbrir);

        Button botonAbrir = new Button(this);
        botonAbrir.setText("Abrir");
        botonAbrir.setTextColor(Color.WHITE);
        botonAbrir.setBackgroundColor(ACENTO);
        botonAbrir.setPadding(dp(24), dp(14), dp(24), dp(14));
        botonAbrir.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public void onClick(View v) {
                String paquete = Tema.prefs(MusicaActivity.this).getString(Tema.K_APP_MUSICA, "");
                if (paquete.length() == 0) {
                    elegirReproductor();
                } else {
                    abrirApp(paquete);
                }
            }
        });
        centro.addView(botonAbrir, new LinearLayout.LayoutParams(dp(150), dp(52)));

        Button botonCambiar = new Button(this);
        botonCambiar.setText("Cambiar reproductor");
        botonCambiar.setTextColor(ACENTO);
        botonCambiar.setBackground(cristal(10.0f, 0x334FC3F7, 0x664FC3F7));
        botonCambiar.setPadding(dp(18), dp(10), dp(18), dp(10));
        botonCambiar.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public void onClick(View v) {
                elegirReproductor();
            }
        });
        centro.addView(botonCambiar);

        return raiz;
    }

    /* ------------------------------------------------------------- refrescar */

    private void refrescar() {
        try {
            String paquete = Tema.prefs(this).getString(Tema.K_APP_MUSICA, "");
            if (paquete.length() == 0) {
                this.botonAbrir.setText("Ninguno elegido");
                this.botonAbrir.setTextColor(SUAVE);
            } else {
                this.botonAbrir.setText(nombreDe(paquete));
                this.botonAbrir.setTextColor(TEXTO);
            }
        } catch (Throwable ignorado) {
        }
    }

    /* ------------------------------------------------------------- acciones */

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
                        " desde el coche: ábrela en el movil y dale al play");
            }
        } catch (Throwable ignorado) {
            aviso("No se ha podido abrir " + nombreDe(paquete));
        }
    }

    /* v150: elegir el reproductor habitual entre todas las apps instaladas. */
    private void elegirReproductor() {
        try {
            java.util.LinkedHashMap<String, String> mapa = new java.util.LinkedHashMap<>();
            PackageManager gestor = getPackageManager();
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
        aviso("Predeterminado: " + nombre);
        refrescar();
    }

    private void aviso(String texto) {
        try {
            if (this.botonAbrir != null) {
                this.botonAbrir.setText(texto);
                this.botonAbrir.setTextColor(0xFFFFD24A);
                this.botonAbrir.postDelayed(new Runnable() {
                    @Override // java.lang.Runnable
                    public void run() {
                        refrescar();
                    }
                }, 3000L);
            }
        } catch (Throwable ignorado) {
        }
    }

    /* ------------------------------------------------------------- ayudas */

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
                PackageManager gestor = getPackageManager();
                android.content.pm.ApplicationInfo info = gestor.getApplicationInfo(paquete, 0);
                return String.valueOf(gestor.getApplicationLabel(info));
            } catch (Throwable ignorado) {
                return paquete;
            }
        } catch (Throwable ignorado) {
            return "";
        }
    }

    private TextView cajaTexto(String texto, float tamano, int color, boolean negrita) {
        TextView vista = new TextView(this);
        vista.setText(texto);
        vista.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, tamano);
        vista.setTextColor(color);
        if (negrita) {
            vista.setTypeface(vista.getTypeface(), android.graphics.Typeface.BOLD);
        }
        return vista;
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

    private TextView botonAbrir;
}
