package com.nebulosa.carlauncher;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/* v86: pantalla de navegación general dividida.
   Se abre desde el botón general "Mapas", NO desde el planificador EV.

   v87: se rehace con la MISMA técnica del planificador EV
   (activity_ruta_ev.xml): un panel nativo desplazable a la izquierda con la
   maniobra, la distancia, la instrucción y la siguiente calle, y a la derecha
   el mapa OSM real (MapaRutaView, el mismo del planificador). Antes todo se
   dibujaba con Canvas dentro de la escena y, si la escena no llegaba a pintar
   (excepción, GPS apagado, mapa en "Oculto"…), la ventana se quedaba en negro
   y parecía que el botón no hacía nada. La escena se sigue usando, pero solo
   para GPS, ruta, voz y búsqueda de destino: nada de ella se dibuja. */
public class NavegacionGeneralActivity extends Activity {
    private com.nebulosa.carlauncher.ticker.BarraTicker barraTicker;
    private NavegacionEscena3741 escena;
    private LocationManager locationManager;
    private boolean registrada;
    private MapaRutaView mapa;
    /* v91: mapa 3D real (MapLibre). Si arranca, tapa al mapa dibujado a mano. */
    private MapaNav3D mapa3d;
    private AyudasConduccion ayudas;

    /* v116: la maniobra grande solo se enseña cuando queda poco (por defecto
       300 m); el resto del tiempo se queda una línea con la calle y la distancia,
       y así el panel deja sitio. Se cambia con una pulsación larga en la distancia. */
    private View huecoManiobra;
    private boolean maniobraCerca = true;
    private int umbralManiobra = 300;
    private VistaManiobra maniobra;
    private TextView txtDestino;
    private TextView txtDist;
    private TextView txtInstruccion;
    private TextView txtSiguiente;
    private TextView txtResumen;
    private TextView txtEstado;
    private Button btnGps;
    private Button btnVamos;
    private View ancla;
    /* v90: modo «GPS real a la derecha»: este panel ocupa su mitad y la app de
       mapas de siempre (Waze/Maps/Magic Earth) va en la otra ventana. */
    private boolean soloPanel;
    /* v90: panel flotante de Nebulosa ENCIMA del GPS real (Waze/Maps/Magic
       Earth) a pantalla completa. Es lo que sí funciona en cualquier equipo:
       no hace falta que Android sepa partir la pantalla, solo permiso de
       «mostrar sobre otras apps» (una vez). */
    private boolean flotante;
    private boolean gpsFlotanteLanzado;
    private boolean flotanteVisible;
    private ScrollView panelFlotante;
    private int anchoFlotanteAplicado;
    private int anchoPantallaActual;
    /* v97: buscador que vive DENTRO del panel flotante. Un diálogo de la
       actividad se quedaría detrás del GPS y parecería que «Destino» no hace
       nada. */
    private Button btnVoz;
    /* v107: HUD sobre el mapa 3D (velocidad, límite y radar). */
    private TextView hudVelocidad;
    private TextView hudLimite;
    private TextView hudRadar;
    private android.graphics.drawable.GradientDrawable fondoLimite;
    private long ultimoPitidoMs;
    private int busquedaId;
    private TextView flotVelocidad;
    private Button flotVoz;
    private LinearLayout cajaBusqueda;
    private EditText campoBusqueda;
    private LinearLayout listaBusqueda;
    private TextView flotDestino;
    private TextView flotDist;
    private TextView flotInstr;
    private TextView flotSig;
    private TextView flotResumen;
    private VistaManiobra flotManiobra;
    private boolean gpsAlLadoLanzado;
    private boolean chequeoSplitHecho;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refresco = new Runnable() { // from class: com.nebulosa.carlauncher.NavegacionGeneralActivity.1
        @Override // java.lang.Runnable
        public void run() {
            actualizarPanel();
            volcarFlotante();
            try {
                if (ayudas != null) {
                    ayudas.tick();
                }
            } catch (Throwable ignored) {
            }
            handler.postDelayed(this, 700L);
        }
    };


    /* v90: arranca el modo «GPS real a pantalla completa + panel encima». */
    private void arrancarModoFlotante() {
        if (gpsFlotanteLanzado) {
            return;
        }
        gpsFlotanteLanzado = true;
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (isFinishing()) {
                    return;
                }
                if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(NavegacionGeneralActivity.this)) {
                    gpsFlotanteLanzado = false;
                    pedirPermisoFlotante();
                    return;
                }
                crearPanelFlotante();
                if (flotanteVisible) {
                    abrirMapasExterno();
                }
            }
        }, 600L);
    }

    private void pedirPermisoFlotante() {
        new AlertDialog.Builder(this)
                .setTitle("Permiso para el panel")
                .setMessage("Para poner las instrucciones de Nebulosa encima de "
                        + SplitGps.nombreGps(this) + " necesito el permiso de mostrar sobre otras apps. "
                        + "Se concede una sola vez.")
                .setPositiveButton("Conceder", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialogInterface, int i) {
                        try {
                            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:" + getPackageName())));
                        } catch (Throwable t) {
                            Toast.makeText(NavegacionGeneralActivity.this,
                                    "Abre Ajustes, Apps, Nebulosa y activa Mostrar sobre otras apps", 1).show();
                        }
                    }
                })
                .setNegativeButton("Ahora no", null)
                .show();
    }

    /* Construye el panel (una sola vez) y lo pone como ventana flotante. */
    private void crearPanelFlotante() {
        if (!flotante || flotanteVisible) {
            return;
        }
        try {
            if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
                return;
            }
            WindowManager gestor = (WindowManager) getSystemService(WINDOW_SERVICE);
            if (gestor == null) {
                return;
            }
            if (panelFlotante == null) {
                ScrollView marco = new ScrollView(this);
                marco.setFillViewport(true);
                /* v106: el panel deja ver el GPS por debajo. */
                marco.setBackgroundColor(0xB30E1620);
                marco.addView(construirPanelFlotante(),
                        new ScrollView.LayoutParams(ScrollView.LayoutParams.MATCH_PARENT,
                                ScrollView.LayoutParams.WRAP_CONTENT));
                panelFlotante = marco;
            }
            /* v95: el ancho se calcula con la pantalla actual (no con la de
               cuando se creó el panel) y se acota en dp, para que al girar el
               teléfono o al abrir el GPS en vertical la columna no quede
               descuadrada. */
            int ancho = anchoPanelObjetivo(gestor);
            int tipo = Build.VERSION.SDK_INT >= 26
                    ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    : WindowManager.LayoutParams.TYPE_PHONE;
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    ancho,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    tipo,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = (panelALaDerecha() ? Gravity.END : Gravity.START) | Gravity.TOP;
            lp.x = 0;
            lp.y = 0;
            gestor.addView(panelFlotante, lp);
            anchoFlotanteAplicado = ancho;
            flotanteVisible = true;
            aplicarModoCompacto(ancho, getResources().getDisplayMetrics().widthPixels);
            volcarFlotante();
        } catch (Throwable t) {
            flotanteVisible = false;
            Toast.makeText(this, "No se pudo mostrar el panel flotante", 1).show();
        }
    }

    /* v95: la ventana flotante conserva el tamaño con el que se creó. Como el
       GPS real puede ponerse en vertical (en el teléfono), se recalcula el ancho
       con la pantalla de ahora y se recoloca sin parpadeo. */
    /* v103: el ancho y el lado del panel los decide el usuario (botones −/＋ y
       ◧ del propio panel) y se recuerdan. Por defecto: 38 % en horizontal y
       42 % en vertical. Se recalcula con la pantalla de ahora, así que también
       vale al girar. */
    private int anchoPanelObjetivo(WindowManager gestor) {
        int anchoPantalla = 0;
        int altoPantalla;
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                android.view.WindowMetrics metricas = gestor.getCurrentWindowMetrics();
                anchoPantalla = metricas.getBounds().width();
                altoPantalla = metricas.getBounds().height();
            } else {
                android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
                gestor.getDefaultDisplay().getRealMetrics(dm);
                anchoPantalla = dm.widthPixels;
                altoPantalla = dm.heightPixels;
            }
        } catch (Throwable unused) {
            android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
            anchoPantalla = dm.widthPixels;
            altoPantalla = dm.heightPixels;
        }
        anchoPantallaActual = anchoPantalla;
        int guardado = Tema.prefs(this).getInt("nav_panel_ancho", 0);
        float fraccion;
        if (guardado >= 20 && guardado <= 62) {
            fraccion = guardado / 100.0f;
        } else {
            /* v104: en la pantalla ancha del coche, columna estrecha por
               defecto: así la interfaz del GPS (buscador, micrófono) queda
               entera a la vista. En vertical, la columna ancha normal. */
            fraccion = anchoPantalla < altoPantalla ? 0.40f : 0.26f;
        }
        return Math.min((int) (anchoPantalla * fraccion),
                Math.round(640.0f * getResources().getDisplayMetrics().density));
    }

    private boolean panelALaDerecha() {
        return Tema.prefs(this).getBoolean("nav_panel_derecha", false);
    }

    private void aplicarGeometriaPanel(boolean forzar) {
        if (!flotanteVisible || panelFlotante == null) {
            return;
        }
        try {
            WindowManager gestor = (WindowManager) getSystemService(WINDOW_SERVICE);
            if (gestor == null) {
                return;
            }
            int ancho = anchoPanelObjetivo(gestor);
            if (!forzar && Math.abs(ancho - anchoFlotanteAplicado) <= Math.max(4, anchoFlotanteAplicado / 50)) {
                return;
            }
            ViewGroup.LayoutParams actuales = panelFlotante.getLayoutParams();
            if (actuales instanceof WindowManager.LayoutParams) {
                WindowManager.LayoutParams lp = (WindowManager.LayoutParams) actuales;
                lp.width = ancho;
                lp.height = WindowManager.LayoutParams.MATCH_PARENT;
                lp.gravity = (panelALaDerecha() ? Gravity.END : Gravity.START) | Gravity.TOP;
                lp.x = 0;
                lp.y = 0;
                gestor.updateViewLayout(panelFlotante, lp);
                anchoFlotanteAplicado = ancho;
                aplicarModoCompacto(ancho, anchoPantallaActual);
            }
        } catch (Throwable unused) {
        }
    }

    /* v104: con columna estrecha no cabe el dibujo grande de la maniobra; se
       oculta y quedan la distancia, la instrucción y los botones. */
    /* v107: velocidad, límite de la vía y radar sobre el mapa 3D. */
    private void crearHudMapa() {
        try {
            ViewGroup contenedor = (ViewGroup) findViewById(R.id.contenedor_mapa_nav);
            if (contenedor == null || contenedor.findViewById(R.id.hud_mapa_nav) != null) {
                /* ya hay uno: no se duplica al volver a la pantalla */
                if (contenedor != null) {
                    hudVelocidad = (TextView) contenedor.findViewById(R.id.hud_velocidad);
                    hudLimite = (TextView) contenedor.findViewById(R.id.hud_limite);
                    hudRadar = (TextView) contenedor.findViewById(R.id.hud_radar);
                }
                return;
            }
            float densidad = getResources().getDisplayMetrics().density;
            int pad = Math.round(10.0f * densidad);

            LinearLayout hud = new LinearLayout(this);
            hud.setId(R.id.hud_mapa_nav);
            hud.setOrientation(LinearLayout.HORIZONTAL);
            hud.setGravity(Gravity.CENTER_VERTICAL);

            hudRadar = new TextView(this);
            hudRadar.setId(R.id.hud_radar);
            hudRadar.setTextSize(13.0f);
            hudRadar.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            hudRadar.setTextColor(0xFFFFFFFF);
            android.graphics.drawable.GradientDrawable fondoRadar = new android.graphics.drawable.GradientDrawable();
            fondoRadar.setColor(0xE6B3261E);
            fondoRadar.setCornerRadius(10.0f * densidad);
            hudRadar.setBackground(fondoRadar);
            hudRadar.setPadding(pad, Math.round(5.0f * densidad), pad, Math.round(5.0f * densidad));
            hudRadar.setVisibility(View.GONE);
            LinearLayout.LayoutParams lpRadar = new LinearLayout.LayoutParams(-2, -2);
            lpRadar.rightMargin = Math.round(8.0f * densidad);
            hud.addView(hudRadar, lpRadar);

            hudLimite = new TextView(this);
            hudLimite.setId(R.id.hud_limite);
            hudLimite.setTextSize(21.0f);
            hudLimite.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            hudLimite.setTextColor(0xFF10141A);
            hudLimite.setGravity(Gravity.CENTER);
            fondoLimite = new android.graphics.drawable.GradientDrawable();
            fondoLimite.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            fondoLimite.setColor(0xFFFFFFFF);
            fondoLimite.setStroke(Math.round(4.0f * densidad), 0xFFD32029);
            hudLimite.setBackground(fondoLimite);
            int lado = Math.round(54.0f * densidad);
            hudLimite.setVisibility(View.GONE);
            LinearLayout.LayoutParams lpLimite = new LinearLayout.LayoutParams(lado, lado);
            lpLimite.rightMargin = Math.round(8.0f * densidad);
            hud.addView(hudLimite, lpLimite);

            hudVelocidad = new TextView(this);
            hudVelocidad.setId(R.id.hud_velocidad);
            hudVelocidad.setTextSize(17.0f);
            hudVelocidad.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            hudVelocidad.setTextColor(0xFFFFFFFF);
            hudVelocidad.setShadowLayer(4.0f, 0.0f, 1.0f, 0xCC000000);
            android.graphics.drawable.GradientDrawable fondoVel = new android.graphics.drawable.GradientDrawable();
            fondoVel.setColor(0xB30E1620);
            fondoVel.setCornerRadius(12.0f * densidad);
            hudVelocidad.setBackground(fondoVel);
            int padVel = Math.round(12.0f * densidad);
            hudVelocidad.setPadding(padVel, Math.round(6.0f * densidad), padVel, Math.round(6.0f * densidad));
            hudVelocidad.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    alternarAvisoLimite();
                    return true;
                }
            });
            hud.addView(hudVelocidad, new LinearLayout.LayoutParams(-2, -2));

            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2);
            lp.gravity = Gravity.BOTTOM | Gravity.END;
            lp.rightMargin = Math.round(12.0f * densidad);
            lp.bottomMargin = Math.round(12.0f * densidad);
            contenedor.addView(hud, lp);
        } catch (Throwable unused) {
        }
    }

    private void actualizarHudMapa() {
        if (hudVelocidad == null) {
            return;
        }
        try {
            float velocidad = escena != null ? escena.velocidadKmh() : 0.0f;
            hudVelocidad.setText(Math.round(velocidad) + " km/h");
            int limite = Tema.prefs(this).getInt("nav_limite_kmh", -1);
            avisarExceso(velocidad, limite);
            if (limite > 0) {
                hudLimite.setText(String.valueOf(limite));
                hudLimite.setVisibility(View.VISIBLE);
                if (fondoLimite != null) {
                    boolean exceso = velocidad > limite + 5.0f;
                    fondoLimite.setStroke(Math.round(4.0f * getResources().getDisplayMetrics().density),
                            exceso ? 0xFFFF2D2D : 0xFFD32029);
                }
            } else {
                hudLimite.setVisibility(View.GONE);
            }
            float radar = Tema.prefs(this).getFloat("nav_radar_m", -1.0f);
            if (radar >= 0.0f) {
                hudRadar.setText("RADAR · " + distTxt(radar));
                hudRadar.setVisibility(View.VISIBLE);
            } else {
                hudRadar.setVisibility(View.GONE);
            }
        } catch (Throwable unused) {
        }
    }

    /* v108: un pitido si vas por encima del límite (como mucho cada 10 s). Se
       activa/desactiva manteniendo pulsada la pastilla de velocidad. */
    private void avisarExceso(float velocidad, int limite) {
        if (limite <= 0 || velocidad <= limite + 5.0f) {
            return;
        }
        if (!Tema.prefs(this).getBoolean("nav_aviso_limite", true)) {
            return;
        }
        long ahora = android.os.SystemClock.elapsedRealtime();
        if (ahora - ultimoPitidoMs <= 10000L) {
            return;
        }
        ultimoPitidoMs = ahora;
        try {
            final android.media.ToneGenerator tono = new android.media.ToneGenerator(3, 80);
            tono.startTone(android.media.ToneGenerator.TONE_PROP_BEEP2, 250);
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    try {
                        tono.release();
                    } catch (Throwable unused) {
                    }
                }
            }, 400L);
        } catch (Throwable unused) {
        }
    }

    private void alternarAvisoLimite() {
        boolean activo = !Tema.prefs(this).getBoolean("nav_aviso_limite", true);
        Tema.prefs(this).edit().putBoolean("nav_aviso_limite", activo).apply();
        Toast.makeText(this, activo ? "Aviso de velocidad activado" : "Aviso de velocidad silenciado", 0).show();
    }

    private void aplicarModoCompacto(int ancho, int anchoPantalla) {
        try {
            boolean compacto = anchoPantalla > 0 && ancho < anchoPantalla * 0.30f;
            if (flotManiobra != null) {
                flotManiobra.setVisibility(compacto ? View.GONE : View.VISIBLE);
            }
            if (flotInstr != null) {
                flotInstr.setTextSize(compacto ? 15.0f : 17.0f);
                flotInstr.setMaxLines(compacto ? 4 : 3);
            }
            if (flotDist != null) {
                flotDist.setTextSize(compacto ? 24.0f : 28.0f);
            }
        } catch (Throwable unused) {
        }
    }

    private void ajustarAnchoFlotante() {
        aplicarGeometriaPanel(false);
    }

    /* Botones −/＋ del panel: 4 % cada pulsación, entre 20 % y 62 %. */
    private void cambiarAnchoPanel(int delta) {
        int actual = Tema.prefs(this).getInt("nav_panel_ancho", 0);
        if (actual < 20 || actual > 62) {
            android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
            actual = dm.widthPixels < dm.heightPixels ? 40 : 26;
        }
        int nuevo = Math.max(20, Math.min(62, actual + delta));
        Tema.prefs(this).edit().putInt("nav_panel_ancho", nuevo).apply();
        aplicarGeometriaPanel(true);
    }

    private void cambiarLadoPanel() {
        Tema.prefs(this).edit().putBoolean("nav_panel_derecha", !panelALaDerecha()).apply();
        aplicarGeometriaPanel(true);
    }

    private void quitarPanelFlotante() {
        if (!flotanteVisible || panelFlotante == null) {
            return;
        }
        try {
            WindowManager gestor = (WindowManager) getSystemService(WINDOW_SERVICE);
            if (gestor != null) {
                gestor.removeView(panelFlotante);
            }
        } catch (Throwable unused) {
        }
        flotanteVisible = false;
    }

    private TextView textoFlotante(float sp, boolean negrita, int color) {
        TextView vista = new TextView(this);
        vista.setTextSize(sp);
        if (negrita) {
            vista.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        }
        vista.setTextColor(color);
        vista.setMaxLines(2);
        /* v106: sombra suave: el panel ahora es translúcido y debajo puede haber
           un mapa claro. */
        vista.setShadowLayer(4.0f, 0.0f, 1.0f, 0xCC000000);
        return vista;
    }

    private LinearLayout construirPanelFlotante() {
        float densidad = getResources().getDisplayMetrics().density;
        int acento = Tema.colorAcento(this);
        LinearLayout raiz = new LinearLayout(this);
        raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setBackgroundColor(0x00000000);
        int pad = Math.round(12.0f * densidad);
        raiz.setPadding(pad, pad, pad, pad);

        /* v98: cabecera con velocidad y silencio de la voz. */
        LinearLayout cabecera = new LinearLayout(this);
        cabecera.setOrientation(LinearLayout.HORIZONTAL);
        cabecera.setGravity(Gravity.CENTER_VERTICAL);
        flotVelocidad = textoFlotante(13.0f, true, acento);
        flotVelocidad.setText("— km/h");
        flotVelocidad.setMaxLines(1);
        cabecera.addView(flotVelocidad, new LinearLayout.LayoutParams(0, -2, 1.0f));
        flotVoz = new Button(this);
        flotVoz.setTextSize(12.0f);
        flotVoz.setMinHeight(0);
        flotVoz.setMinimumHeight(0);
        flotVoz.setPadding(0, 0, 0, 0);
        flotVoz.setBackgroundResource(R.drawable.boton_nebulosa);
        flotVoz.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                alternarVoz();
            }
        });
        cabecera.addView(flotVoz, new LinearLayout.LayoutParams(Math.round(78.0f * densidad), Math.round(38.0f * densidad)));
        raiz.addView(cabecera, new LinearLayout.LayoutParams(-1, -2));

        /* v103: el usuario decide el ancho de la columna y de qué lado va. */
        LinearLayout control = new LinearLayout(this);
        control.setOrientation(LinearLayout.HORIZONTAL);
        control.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lpControl = new LinearLayout.LayoutParams(-1, -2);
        lpControl.topMargin = Math.round(4.0f * densidad);
        control.addView(botonControl("Ancho −", -4, false), pesoControl(densidad));
        control.addView(botonControl("Ancho ＋", 4, false), pesoControl(densidad));
        control.addView(botonControl("◧ Lado", 0, true), pesoControl(densidad));
        raiz.addView(control, lpControl);

        /* v108: Casa, Trabajo y cancelar ruta, a un toque. */
        LinearLayout atajos = new LinearLayout(this);
        atajos.setOrientation(LinearLayout.HORIZONTAL);
        atajos.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lpAtajos = new LinearLayout.LayoutParams(-1, -2);
        lpAtajos.topMargin = Math.round(4.0f * densidad);
        atajos.addView(botonAtajo("Casa", "casa", false), pesoControl(densidad));
        atajos.addView(botonAtajo("Trabajo", "trabajo", false), pesoControl(densidad));
        atajos.addView(botonAtajo("Cancelar", null, true), pesoControl(densidad));
        raiz.addView(atajos, lpAtajos);

        flotDestino = textoFlotante(14.0f, true, 0xFFE8ECF2);
        raiz.addView(flotDestino, new LinearLayout.LayoutParams(-1, -2));

        /* v99: la maniobra va en una tarjeta redondeada para que se separe del
           mapa del GPS que hay detrás. */
        LinearLayout tarjeta = new LinearLayout(this);
        tarjeta.setOrientation(LinearLayout.VERTICAL);
        android.graphics.drawable.GradientDrawable fondo = new android.graphics.drawable.GradientDrawable();
        fondo.setColor(0xC40E1620);
        fondo.setCornerRadius(16.0f * densidad);
        fondo.setStroke(Math.max(1, Math.round(densidad)), 0x332E9BFF);
        tarjeta.setBackground(fondo);
        int padTarjeta = Math.round(8.0f * densidad);
        tarjeta.setPadding(padTarjeta, padTarjeta, padTarjeta, padTarjeta);
        LinearLayout.LayoutParams lpTarjeta = new LinearLayout.LayoutParams(-1, -2);
        lpTarjeta.topMargin = Math.round(6.0f * densidad);

        flotManiobra = new VistaManiobra(this);
        LinearLayout.LayoutParams lpManiobra = new LinearLayout.LayoutParams(-1, Math.round(120.0f * densidad));
        tarjeta.addView(flotManiobra, lpManiobra);

        flotDist = textoFlotante(28.0f, true, acento);
        tarjeta.addView(flotDist, new LinearLayout.LayoutParams(-1, -2));

        flotInstr = textoFlotante(17.0f, true, 0xFFE8ECF2);
        flotInstr.setMaxLines(3);
        tarjeta.addView(flotInstr, new LinearLayout.LayoutParams(-1, -2));

        flotSig = textoFlotante(12.5f, false, 0xFF93A0B4);
        flotSig.setMaxLines(2);
        tarjeta.addView(flotSig, new LinearLayout.LayoutParams(-1, -2));
        raiz.addView(tarjeta, lpTarjeta);

        flotResumen = textoFlotante(12.5f, true, acento);
        LinearLayout.LayoutParams lpResumen = new LinearLayout.LayoutParams(-1, -2);
        lpResumen.topMargin = Math.round(4.0f * densidad);
        raiz.addView(flotResumen, lpResumen);

        LinearLayout fila = new LinearLayout(this);
        fila.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lpFila = new LinearLayout.LayoutParams(-1, -2);
        lpFila.topMargin = Math.round(6.0f * densidad);

        Button destino = new Button(this);
        destino.setText("Destino");
        destino.setTextSize(13.0f);
        destino.setMinHeight(0);
        destino.setMinimumHeight(0);
        destino.setPadding(0, 0, 0, 0);
        destino.setBackgroundResource(R.drawable.boton_nebulosa);
        destino.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                abrirBusqueda();
            }
        });
        fila.addView(destino, new LinearLayout.LayoutParams(0, Math.round(44.0f * densidad), 1.0f));

        Button volver = new Button(this);
        volver.setText("Nebulosa");
        volver.setTextSize(12.0f);
        volver.setMinHeight(0);
        volver.setMinimumHeight(0);
        volver.setPadding(0, 0, 0, 0);
        volver.setBackgroundResource(R.drawable.boton_nebulosa);
        volver.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                irANebulosa();
            }
        });
        LinearLayout.LayoutParams lpVolver = new LinearLayout.LayoutParams(0, Math.round(44.0f * densidad), 1.0f);
        lpVolver.leftMargin = Math.round(6.0f * densidad);
        fila.addView(volver, lpVolver);

        /* v102: salida clara del GPS. Cierra el panel y deja el GPS abierto. */
        Button salir = new Button(this);
        salir.setText("Salir");
        salir.setTextSize(12.0f);
        salir.setMinHeight(0);
        salir.setMinimumHeight(0);
        salir.setPadding(0, 0, 0, 0);
        salir.setBackgroundResource(R.drawable.boton_nebulosa);
        salir.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cerrarPanelYSalir();
            }
        });
        LinearLayout.LayoutParams lpSalir = new LinearLayout.LayoutParams(0, Math.round(44.0f * densidad), 1.0f);
        lpSalir.leftMargin = Math.round(6.0f * densidad);
        fila.addView(salir, lpSalir);
        raiz.addView(fila, lpFila);

        /* v97: buscador dentro del panel */
        cajaBusqueda = new LinearLayout(this);
        cajaBusqueda.setOrientation(LinearLayout.VERTICAL);
        cajaBusqueda.setVisibility(View.GONE);
        LinearLayout.LayoutParams lpCaja = new LinearLayout.LayoutParams(-1, -2);
        lpCaja.topMargin = Math.round(10.0f * densidad);

        TextView titulo = new TextView(this);
        titulo.setText("¿A dónde vamos?");
        titulo.setTextSize(15.0f);
        titulo.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        titulo.setTextColor(0xFFFFFFFF);
        cajaBusqueda.addView(titulo, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout filaBuscar = new LinearLayout(this);
        filaBuscar.setOrientation(LinearLayout.HORIZONTAL);
        filaBuscar.setGravity(Gravity.CENTER_VERTICAL);

        campoBusqueda = new EditText(this);
        campoBusqueda.setHint("Dirección o lugar");
        campoBusqueda.setSingleLine(true);
        campoBusqueda.setTextSize(15.0f);
        campoBusqueda.setTextColor(0xFFE8ECF2);
        campoBusqueda.setHintTextColor(0xFF93A0B4);
        campoBusqueda.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        campoBusqueda.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView vista, int accion, android.view.KeyEvent evento) {
                if (accion == EditorInfo.IME_ACTION_SEARCH || accion == EditorInfo.IME_ACTION_DONE
                        || (evento != null && evento.getKeyCode() == android.view.KeyEvent.KEYCODE_ENTER)) {
                    buscarEnPanel();
                    return true;
                }
                return false;
            }
        });
        filaBuscar.addView(campoBusqueda, new LinearLayout.LayoutParams(0, -2, 1.0f));

        Button botonBuscar = new Button(this);
        botonBuscar.setText("Buscar");
        botonBuscar.setTextSize(13.0f);
        botonBuscar.setMinHeight(0);
        botonBuscar.setMinimumHeight(0);
        botonBuscar.setPadding(0, 0, 0, 0);
        botonBuscar.setBackgroundResource(R.drawable.boton_nebulosa);
        botonBuscar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                buscarEnPanel();
            }
        });
        LinearLayout.LayoutParams lpBuscar = new LinearLayout.LayoutParams(Math.round(84.0f * densidad), Math.round(44.0f * densidad));
        lpBuscar.leftMargin = Math.round(6.0f * densidad);
        filaBuscar.addView(botonBuscar, lpBuscar);

        Button cerrar = new Button(this);
        cerrar.setText("✕");
        cerrar.setTextSize(13.0f);
        cerrar.setMinHeight(0);
        cerrar.setMinimumHeight(0);
        cerrar.setPadding(0, 0, 0, 0);
        cerrar.setBackgroundResource(R.drawable.boton_nebulosa);
        cerrar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cerrarBuscadorEnPanel();
            }
        });
        LinearLayout.LayoutParams lpCerrar = new LinearLayout.LayoutParams(Math.round(44.0f * densidad), Math.round(44.0f * densidad));
        lpCerrar.leftMargin = Math.round(6.0f * densidad);
        filaBuscar.addView(cerrar, lpCerrar);

        LinearLayout.LayoutParams lpFilaBuscar = new LinearLayout.LayoutParams(-1, -2);
        lpFilaBuscar.topMargin = Math.round(6.0f * densidad);
        cajaBusqueda.addView(filaBuscar, lpFilaBuscar);

        listaBusqueda = new LinearLayout(this);
        listaBusqueda.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lpLista = new LinearLayout.LayoutParams(-1, -2);
        lpLista.topMargin = Math.round(6.0f * densidad);
        cajaBusqueda.addView(listaBusqueda, lpLista);

        raiz.addView(cajaBusqueda, lpCaja);
        return raiz;
    }

    /* v97: el panel flotante tiene que ser capaz de pedir el foco del teclado,
       si no el EditText de la búsqueda no abre el teclado nunca. */
    private void focoFlotante(boolean foco) {
        if (!flotanteVisible || panelFlotante == null) {
            return;
        }
        try {
            WindowManager gestor = (WindowManager) getSystemService(WINDOW_SERVICE);
            if (gestor == null) {
                return;
            }
            ViewGroup.LayoutParams actuales = panelFlotante.getLayoutParams();
            if (!(actuales instanceof WindowManager.LayoutParams)) {
                return;
            }
            WindowManager.LayoutParams lp = (WindowManager.LayoutParams) actuales;
            if (foco) {
                lp.flags = lp.flags & ~WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
                lp.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                        | WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE;
            } else {
                lp.flags = lp.flags | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
                lp.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN;
            }
            gestor.updateViewLayout(panelFlotante, lp);
        } catch (Throwable unused) {
        }
    }

    /* v102: «Nebulosa» quita el panel y vuelve a la pantalla de inicio. */
    private void irANebulosa() {
        try {
            quitarPanelFlotante();
            startActivity(new Intent(this, (Class<?>) MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
        } catch (Throwable unused) {
        }
        finish();
    }

    /* v102: «Salir» quita el panel, deja el GPS como estaba y cierra esta
       pantalla. */
    private void cerrarPanelYSalir() {
        try {
            quitarPanelFlotante();
        } catch (Throwable unused) {
        }
        finish();
    }

    private void abrirBuscadorEnPanel() {
        if (cajaBusqueda == null) {
            Toast.makeText(this, "El panel no está listo todavía", 0).show();
            return;
        }
        cajaBusqueda.setVisibility(View.VISIBLE);
        focoFlotante(true);
        /* v99: con el campo vacío se ofrecen los últimos destinos. */
        if (listaBusqueda != null && (campoBusqueda == null || campoBusqueda.getText().toString().trim().isEmpty())) {
            List<RutaEvApi.Lugar> recientes = null;
            try {
                recientes = escena != null ? escena.recientes() : null;
            } catch (Throwable unused) {
            }
            pintarRecientesPanel(recientes);
        }
        if (campoBusqueda == null) {
            return;
        }
        campoBusqueda.requestFocus();
        final EditText campo = campoBusqueda;
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                try {
                    InputMethodManager teclado = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                    if (teclado != null) {
                        teclado.showSoftInput(campo, InputMethodManager.SHOW_IMPLICIT);
                    }
                } catch (Throwable unused) {
                }
            }
        }, 250L);
    }

    private Button botonControl(String texto, final int delta, final boolean lado) {
        float densidad = getResources().getDisplayMetrics().density;
        Button boton = new Button(this);
        boton.setText(texto);
        boton.setTextSize(11.0f);
        boton.setAllCaps(false);
        boton.setMinHeight(0);
        boton.setMinimumHeight(0);
        boton.setPadding(0, 0, 0, 0);
        boton.setBackgroundResource(R.drawable.boton_nebulosa);
        boton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (lado) {
                    cambiarLadoPanel();
                } else {
                    cambiarAnchoPanel(delta);
                }
            }
        });
        return boton;
    }

    private Button botonAtajo(String texto, final String clave, final boolean cancelar) {
        Button boton = new Button(this);
        boton.setText(texto);
        boton.setTextSize(11.0f);
        boton.setAllCaps(false);
        boton.setMinHeight(0);
        boton.setMinimumHeight(0);
        boton.setPadding(0, 0, 0, 0);
        boton.setBackgroundResource(R.drawable.boton_nebulosa);
        boton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (cancelar) {
                    cancelarRuta();
                } else {
                    irAFavorito(clave);
                }
            }
        });
        if (!cancelar) {
            boton.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    guardarFavoritoAqui(clave);
                    return true;
                }
            });
        }
        return boton;
    }

    private void irAFavorito(String clave) {
        if (escena == null) {
            Toast.makeText(this, "La navegación no está disponible", 0).show();
            return;
        }
        RutaEvApi.Lugar lugar = null;
        try {
            lugar = escena.favorito(clave);
        } catch (Throwable unused) {
        }
        if (lugar == null) {
            Toast.makeText(this, "Aún no hay " + ("casa".equals(clave) ? "Casa" : "Trabajo")
                    + " guardado: mantén pulsado el botón cuando estés allí", 1).show();
            return;
        }
        elegirLugarPanel(lugar);
    }

    private void guardarFavoritoAqui(String clave) {
        if (escena == null) {
            return;
        }
        boolean ok = false;
        try {
            ok = escena.guardarFavoritoAqui(clave);
        } catch (Throwable unused) {
        }
        Toast.makeText(this, ok
                ? ("Guardado como " + ("casa".equals(clave) ? "Casa" : "Trabajo"))
                : "Sin posición del GPS todavía", 1).show();
    }

    private void cancelarRuta() {
        if (escena == null) {
            return;
        }
        try {
            escena.cancelarDestino();
        } catch (Throwable unused) {
        }
        cerrarBuscadorEnPanel();
        volcarFlotante();
        Toast.makeText(this, "Ruta cancelada", 0).show();
    }

    private LinearLayout.LayoutParams pesoControl(float densidad) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Math.round(34.0f * densidad), 1.0f);
        lp.rightMargin = Math.round(4.0f * densidad);
        return lp;
    }

    private void cerrarBuscadorEnPanel() {
        try {
            InputMethodManager teclado = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (teclado != null && campoBusqueda != null) {
                teclado.hideSoftInputFromWindow(campoBusqueda.getWindowToken(), 0);
            }
        } catch (Throwable unused) {
        }
        if (campoBusqueda != null) {
            campoBusqueda.clearFocus();
        }
        if (cajaBusqueda != null) {
            cajaBusqueda.setVisibility(View.GONE);
        }
        focoFlotante(false);
    }

    private void buscarEnPanel() {
        if (campoBusqueda == null || listaBusqueda == null) {
            return;
        }
        final int idBusqueda = ++busquedaId;
        final String texto = campoBusqueda.getText().toString().trim();
        if (texto.isEmpty()) {
            return;
        }
        try {
            InputMethodManager teclado = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (teclado != null) {
                teclado.hideSoftInputFromWindow(campoBusqueda.getWindowToken(), 0);
            }
        } catch (Throwable unused) {
        }
        listaBusqueda.removeAllViews();
        TextView aviso = new TextView(this);
        aviso.setText("Buscando…");
        aviso.setTextSize(13.0f);
        aviso.setTextColor(0xFF93A0B4);
        listaBusqueda.addView(aviso, new LinearLayout.LayoutParams(-1, -2));

        double lat = 40.4168d;
        double lon = -3.7038d;
        try {
            Location ultima = null;
            if (escena != null && escena.gps() != null) {
                ultima = escena.gps().ultima();
            }
            if (ultima == null && locationManager != null) {
                ultima = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            }
            if (ultima != null) {
                lat = ultima.getLatitude();
                lon = ultima.getLongitude();
            }
        } catch (Throwable unused) {
        }
        final double latitud = lat;
        final double longitud = lon;
        new Thread(new Runnable() {
            @Override
            public void run() {
                List<RutaEvApi.Lugar> encontrados = null;
                String fallo = null;
                try {
                    encontrados = RutaEvApi.buscarLugares(texto, latitud, longitud);
                } catch (Throwable t) {
                    fallo = "Sin conexión para buscar";
                }
                final List<RutaEvApi.Lugar> lista = encontrados;
                final String error = fallo;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (idBusqueda != busquedaId) {
                            return;
                        }
                        pintarResultadosPanel(lista, error);
                    }
                });
            }
        }).start();
    }

    /* v99: si no hay recientes, la lista se queda vacía (no «sin resultados»). */
    private void pintarRecientesPanel(List<RutaEvApi.Lugar> recientes) {
        if (listaBusqueda == null) {
            return;
        }
        listaBusqueda.removeAllViews();
        if (recientes == null || recientes.isEmpty()) {
            return;
        }
        pintarResultadosPanel(recientes, null);
    }

    private void pintarResultadosPanel(List<RutaEvApi.Lugar> lugares, String error) {
        if (listaBusqueda == null) {
            return;
        }
        listaBusqueda.removeAllViews();
        float densidad = getResources().getDisplayMetrics().density;
        if (error != null || lugares == null || lugares.isEmpty()) {
            TextView nada = new TextView(this);
            nada.setText(error != null ? error : "Sin resultados");
            nada.setTextSize(13.0f);
            nada.setTextColor(0xFF93A0B4);
            listaBusqueda.addView(nada, new LinearLayout.LayoutParams(-1, -2));
            return;
        }
        int maximo = Math.min(lugares.size(), 6);
        double aquiLat = Double.NaN;
        double aquiLon = Double.NaN;
        try {
            Location aqui = escena != null && escena.gps() != null ? escena.gps().ultima() : null;
            if (aqui == null && locationManager != null) {
                aqui = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            }
            if (aqui != null) {
                aquiLat = aqui.getLatitude();
                aquiLon = aqui.getLongitude();
            }
        } catch (Throwable unused) {
        }
        for (int i = 0; i < maximo; i++) {
            final RutaEvApi.Lugar lugar = lugares.get(i);
            Button boton = new Button(this);
            String etiqueta = lugar.etiqueta();
            if (!Double.isNaN(aquiLat)) {
                double metros = distanciaMetros(aquiLat, aquiLon, lugar.lat, lugar.lon);
                if (metros > 0.0d) {
                    etiqueta = etiqueta + "  ·  " + (metros >= 1000.0d
                            ? String.format(Locale.US, "%.1f km", Double.valueOf(metros / 1000.0d))
                            : String.format(Locale.US, "%.0f m", Double.valueOf(metros)));
                }
            }
            boton.setText(etiqueta);
            boton.setAllCaps(false);
            boton.setTextSize(13.0f);
            boton.setMinHeight(0);
            boton.setMinimumHeight(0);
            boton.setBackgroundResource(R.drawable.boton_nebulosa);
            boton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    elegirLugarPanel(lugar);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = Math.round(4.0f * densidad);
            listaBusqueda.addView(boton, lp);
        }
    }

    private void elegirLugarPanel(RutaEvApi.Lugar lugar) {
        if (lugar == null) {
            return;
        }
        if (escena == null) {
            Toast.makeText(this, "La navegación no está disponible", 1).show();
            return;
        }
        try {
            escena.elegirDestino(lugar);
        } catch (Throwable t) {
            Toast.makeText(this, "No se pudo poner el destino", 1).show();
            return;
        }
        if (campoBusqueda != null) {
            campoBusqueda.setText("");
        }
        cerrarBuscadorEnPanel();
        volcarFlotante();
        Toast.makeText(this, "Destino: " + lugar.nombre, 0).show();
    }

    private void mostrarHuecoManiobra(boolean visible) {
        if (huecoManiobra != null) {
            huecoManiobra.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
        if (txtSiguiente != null) {
            txtSiguiente.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
        if (txtResumen != null) {
            txtResumen.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
    }

    /* v116: 300 m → 200 m → 500 m → siempre → 300 m. */
    private void ciclarUmbralManiobra() {
        if (umbralManiobra == 300) {
            umbralManiobra = 200;
        } else if (umbralManiobra == 200) {
            umbralManiobra = 500;
        } else if (umbralManiobra == 500) {
            umbralManiobra = 0;
        } else {
            umbralManiobra = 300;
        }
        getSharedPreferences("nav_panel", MODE_PRIVATE).edit()
                .putInt("maniobra_umbral", umbralManiobra).apply();
        String texto = umbralManiobra == 0
                ? "Maniobra siempre visible"
                : "Maniobra solo a menos de " + umbralManiobra + " m";
        Toast.makeText(this, texto, Toast.LENGTH_SHORT).show();
        actualizarPanel();
    }

    /* Copia lo que ya se pinta en el panel de la actividad al panel flotante. */
    private void volcarFlotante() {
        if (!flotanteVisible) {
            return;
        }
        ajustarAnchoFlotante();
        try {
            if (flotDestino != null && txtDestino != null) {
                flotDestino.setText(txtDestino.getText());
            }
            if (flotDist != null && txtDist != null) {
                flotDist.setText(txtDist.getText());
            }
            if (flotInstr != null && txtInstruccion != null) {
                flotInstr.setText(txtInstruccion.getText());
            }
            if (flotSig != null && txtSiguiente != null) {
                flotSig.setText(txtSiguiente.getText());
            }
            if (flotResumen != null && txtResumen != null) {
                flotResumen.setText(txtResumen.getText());
            }
            if (flotVelocidad != null) {
                float velocidad = escena != null ? escena.velocidadKmh() : 0.0f;
                flotVelocidad.setText(Math.round(velocidad) + " km/h");
            }
            if (flotManiobra != null && maniobra != null) {
                flotManiobra.setManiobra(maniobra.codigo(), maniobra.exit(), maniobra.texto());
                flotManiobra.setVisibility(maniobraCerca ? View.VISIBLE : View.GONE);
            }
            if (flotSig != null) {
                flotSig.setVisibility(maniobraCerca ? View.VISIBLE : View.GONE);
            }
            if (flotResumen != null) {
                flotResumen.setVisibility(maniobraCerca ? View.VISIBLE : View.GONE);
            }
        } catch (Throwable unused) {
        }
    }

    private final LocationListener listener = new LocationListener() {
        @Override
        public void onLocationChanged(Location location) {
            if (escena == null || location == null) {
                return;
            }
            if (location.hasSpeed()) {
                escena.setVelocidad(location.getSpeed() * 3.6f);
            }
            escena.senalGps(0, location);
            escena.ubicacion(location);
            actualizarPanel();
        }

        @Override
        public void onStatusChanged(String provider, int status, Bundle extras) {
        }

        @Override
        public void onProviderEnabled(String provider) {
        }

        @Override
        public void onProviderDisabled(String provider) {
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 21) {
            getWindow().setStatusBarColor(0xFF0B1016);
            getWindow().setNavigationBarColor(0xFF0B1016);
        }
        setContentView(R.layout.activity_navegacion_general);
        try {
            barraTicker = com.nebulosa.carlauncher.ticker.BarraTicker.crear(this);
            com.nebulosa.carlauncher.ticker.TickerReceptor.get(this).iniciar();
        } catch (Throwable t) {
            barraTicker = null;
        }
        soloPanel = getIntent() != null && getIntent().getBooleanExtra(SplitGps.EXTRA_SOLO_PANEL, false);
        flotante = getIntent() != null && getIntent().getBooleanExtra("flotante", false);
        if (soloPanel) {
            /* v102: «solo panel» ya no significa media pantalla vacía: se
               convierte en el panel flotante sobre el GPS real. */
            flotante = true;
        }
        if (!soloPanel && !flotante) {
            /* Sin cortina izquierda: abre el GPS externo directamente y
               termina. Nunca se muestra el panel de destino/ancho/lado. */
            Intent gps = SplitGps.intentGps(this);
            if (gps != null) {
                startActivity(gps);
            }
            finish();
            return;
        }
        if (soloPanel) {
            /* Sin mapa propio: el mapa es la app de GPS real, en la otra mitad.
               El panel se estira a todo el ancho de su ventana. */
            View contenedorPanel = findViewById(R.id.panel_nav_contenedor);
            if (contenedorPanel != null) {
                ViewGroup.LayoutParams lp = contenedorPanel.getLayoutParams();
                lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
                contenedorPanel.setLayoutParams(lp);
            }
            View contenedorMapa = findViewById(R.id.contenedor_mapa_nav);
            if (contenedorMapa != null) {
                contenedorMapa.setVisibility(View.GONE);
            }
        }
        mapa = (MapaRutaView) findViewById(R.id.mapa_nav);
        if (!soloPanel) {
            try {
                FrameLayout caja = (FrameLayout) findViewById(R.id.contenedor_mapa_interno);
                if (caja != null) {
                    MapaNav3D candidato = new MapaNav3D(this, caja);
                    if (candidato.iniciar(savedInstanceState)) {
                        mapa3d = candidato;
                    } else {
                        candidato.destruir();
                    }
                }
            } catch (Throwable t) {
                mapa3d = null;
            }
        }
        /* v111: botones de ayudas a la conducción encima del mapa 3D. */
        try {
            FrameLayout cajaAyudas = (FrameLayout) findViewById(R.id.contenedor_mapa_nav);
            if (cajaAyudas != null && !soloPanel) {
                ayudas = new AyudasConduccion(this, mapa3d, cajaAyudas);
                ayudas.enganchar();
            }
        } catch (Throwable t) {
            ayudas = null;
        }
        txtDestino = (TextView) findViewById(R.id.nav_destino);
        txtDist = (TextView) findViewById(R.id.nav_dist);
        txtInstruccion = (TextView) findViewById(R.id.nav_instruccion);
        txtSiguiente = (TextView) findViewById(R.id.nav_siguiente);
        txtResumen = (TextView) findViewById(R.id.nav_resumen);
        txtEstado = (TextView) findViewById(R.id.nav_estado);
        btnGps = (Button) findViewById(R.id.btn_nav_gps);
        if (txtDist != null) {
            txtDist.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    ciclarUmbralManiobra();
                    return true;
                }
            });
        }
        btnVamos = (Button) findViewById(R.id.btn_nav_vamos);
        try {
            mapa.setAcento(Tema.colorAcento(this));
        } catch (Throwable unused) {
        }
        FrameLayout hueco = (FrameLayout) findViewById(R.id.hueco_maniobra);
        maniobra = new VistaManiobra(this);
        hueco.addView(maniobra, new FrameLayout.LayoutParams(-1, -1));
        huecoManiobra = hueco;
        umbralManiobra = getSharedPreferences("nav_panel", MODE_PRIVATE)
                .getInt("maniobra_umbral", 300);
        /* Ancla invisible: la escena solo se engancha aquí para que su bucle
           (GPS, ruta, voz) siga vivo. No se dibuja nada de ella. */
        ancla = new View(this);
        ancla.setAlpha(0.0f);
        ViewGroup contenedor = (ViewGroup) findViewById(
                soloPanel ? R.id.panel_nav_contenedor : R.id.contenedor_mapa_nav);
        if (contenedor == null) {
            contenedor = (ViewGroup) findViewById(R.id.contenedor_mapa_nav);
        }
        contenedor.addView(ancla, new FrameLayout.LayoutParams(1, 1));
        try {
            escena = new NavegacionEscena3741(this);
            if (ayudas != null) {
                ayudas.setEscena(escena);
            }
            escena.setAcento(Tema.colorAcento(this));
            escena.setModoManiobraGrande(true);
            escena.adjuntar(ancla);
        } catch (Throwable t) {
            escena = null;
        }
        crearHudMapa();
        btnVamos.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pulsarVamos();
            }
        });
        Button btnDestino = (Button) findViewById(R.id.btn_nav_destino);
        btnDestino.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                abrirBusqueda();
            }
        });
        btnVoz = (Button) findViewById(R.id.btn_nav_voz);
        if (btnVoz != null) {
            btnVoz.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    alternarVoz();
                }
            });
        }
        Button btnCentrar = (Button) findViewById(R.id.btn_nav_centrar);
        btnCentrar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    mapa.centrarEnCoche();
                } catch (Throwable unused) {
                }
                if (mapa3d != null) {
                    mapa3d.centrar();
                }
                Toast.makeText(NavegacionGeneralActivity.this, "Mapa centrado en el coche", 0).show();
            }
        });
        /* v89: zoom manual sobre el mapa (48dp, pensado para el coche). */
        Button btnMas = (Button) findViewById(R.id.btn_nav_mas);
        if (btnMas != null) {
            btnMas.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    try {
                        mapa.zoomMas();
                    } catch (Throwable unused) {
                    }
                    if (mapa3d != null) {
                        mapa3d.zoom(1);
                    }
                }
            });
        }
        Button btnMenos = (Button) findViewById(R.id.btn_nav_menos);
        if (btnMenos != null) {
            btnMenos.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    try {
                        mapa.zoomMenos();
                    } catch (Throwable unused) {
                    }
                    if (mapa3d != null) {
                        mapa3d.zoom(-1);
                    }
                }
            });
        }
        Button btn3d = (Button) findViewById(R.id.btn_nav_3d);
        if (btn3d != null) {
            btn3d.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (mapa3d != null) {
                        mapa3d.alternar2d3d();
                        ((Button) v).setText(mapa3d.en3d() ? "3D" : "2D");
                    }
                }
            });
        }
        btnGps.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (escena != null) {
                    try {
                        escena.encenderGps();
                    } catch (Throwable unused) {
                    }
                }
                actualizarPanel();
            }
        });
        Button btnCompleto = (Button) findViewById(R.id.btn_nav_completo);
        btnCompleto.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                abrirMapasExterno();
            }
        });
        Button btnSalir = (Button) findViewById(R.id.btn_nav_salir);
        btnSalir.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        actualizarPanel();
    }

    /* v87: vuelca el estado de la navegación en el panel nativo y en el mapa. */
    private void actualizarPanel() {
        if (txtEstado == null) {
            return;
        }
        if (escena == null) {
            txtDestino.setText("Navegación no disponible");
            txtDist.setText("—");
            txtInstruccion.setText("Usa «Abrir GPS completo» o vuelve a Nebulosa");
            txtSiguiente.setText("");
            txtResumen.setText("");
            txtEstado.setText("La escena de navegación no arrancó en este equipo");
            btnGps.setVisibility(View.GONE);
            return;
        }
        GpsConduccion3718 gps = escena.gps();
        if (gps == null) {
            return;
        }
        boolean apagado = escena.gpsApagado();
        btnGps.setVisibility(apagado ? View.VISIBLE : View.GONE);
        if (btnVamos != null) {
            if (!gps.tieneDestino()) {
                /* v119: si hay un último destino guardado se ofrece retomarlo,
                   pero no se arranca solo. */
                btnVamos.setText(escena.ultimoDestino() != null
                        ? "Iniciar la marcha" : "Elegir destino");
            } else if (gps.llegado()) {
                btnVamos.setText("Has llegado");
            } else if (siguiendo()) {
                btnVamos.setText("En ruta · centrar");
            } else {
                /* v118: botón de iniciar la marcha */
                btnVamos.setText("Iniciar la marcha");
            }
        }
        if (apagado) {
            txtDestino.setText("GPS apagado");
            txtDist.setText("—");
            txtInstruccion.setText("Enciende el GPS para ver el mapa y las instrucciones");
            txtSiguiente.setText("");
            txtResumen.setText("");
            txtEstado.setText("GPS apagado");
            if (btnVamos != null) {
                btnVamos.setText("Encender GPS");
            }
            maniobra.setManiobra(0, 0, "");
            if (huecoManiobra != null) {
                huecoManiobra.setVisibility(View.GONE);
            }
            try {
                if (mapa != null) {
                    mapa.setRutaNavegacion(null, null, Double.NaN, Double.NaN);
                    mapa.setVisibility(View.GONE);
                }
            } catch (Throwable ignorado) {
            }
            if (mapa3d != null) {
                mapa3d.setApagado(true);
            }
            /* Oculta todo el contenido del mapa (MapaRutaView + MapView de
               MapLibre + botones de zoom) de golpe. */
            View contenedorInterno = findViewById(R.id.contenedor_mapa_interno);
            if (contenedorInterno != null) {
                contenedorInterno.setVisibility(View.GONE);
            }
            return;
        }
        if (gps.llegado()) {
            txtDestino.setText(gps.destinoNombre());
            txtDist.setText("Has llegado");
            txtInstruccion.setText(gps.destinoNombre());
            txtSiguiente.setText("");
            txtResumen.setText("");
            maniobraCerca = true;
            mostrarHuecoManiobra(true);
            maniobra.setManiobra(GpsConduccion3718.LLEGADA, 0, "Has llegado");
        } else if (gps.tieneDestino()) {
            txtDestino.setText(gps.destinoNombre());
            txtDist.setText(distTxt(gps.maniobraDistM()));
            String texto = gps.maniobraTexto();
            txtInstruccion.setText(texto == null || texto.trim().isEmpty() ? "Sigue la ruta" : texto);
            String siguiente = gps.siguienteTexto();
            if (siguiente == null || siguiente.trim().isEmpty()) {
                siguiente = gps.calle();
            }
            /* v116: la maniobra grande solo con la maniobra cerca. */
            double distanciaManiobra = gps.maniobraDistM();
            maniobraCerca = umbralManiobra <= 0 || distanciaManiobra < 0.0d
                    || distanciaManiobra <= umbralManiobra;
            if (huecoManiobra != null) {
                huecoManiobra.setVisibility(maniobraCerca ? View.VISIBLE : View.GONE);
            }
            txtSiguiente.setVisibility(maniobraCerca ? View.VISIBLE : View.GONE);
            txtResumen.setVisibility(maniobraCerca ? View.VISIBLE : View.GONE);
            txtSiguiente.setText(siguiente == null || siguiente.trim().isEmpty() ? "" : "Después: " + siguiente);
            txtResumen.setText(resumen(gps));
            if (!maniobraCerca) {
                String calle = gps.calle();
                txtInstruccion.setText(calle == null || calle.trim().isEmpty()
                        ? "Sigue la ruta" : "Sigue por " + calle);
                maniobra.setManiobra(GpsConduccion3718.RECTO, 0, "");
            } else {
                maniobra.setManiobra(gps.maniobraCodigo(), gps.maniobraExit(), texto);
            }
        } else {
            txtDestino.setText("Sin destino");
            txtDist.setText("—");
            txtInstruccion.setText("¿A dónde vamos?");
            RutaEvApi.Lugar ultimo = escena.ultimoDestino();
            txtSiguiente.setText(ultimo == null
                    ? "Toca «Destino» para buscar un lugar"
                    : "Último: " + ultimo.nombre + " · toca «Iniciar la marcha» para volver");
            txtResumen.setText("");
            /* v117: sin ruta no hay maniobra que enseñar: fuera el cuadro grande
               (solo quedan «¿A dónde vamos?» y el botón de elegir destino). */
            maniobraCerca = false;
            if (huecoManiobra != null) {
                huecoManiobra.setVisibility(View.GONE);
            }
            maniobra.setManiobra(GpsConduccion3718.RECTO, 0, "");
            txtEstado.setText("GPS listo: sin ruta activa");
        }
        try {
            pintarEstadoVoz(escena.vozSilenciada());
        } catch (Throwable unused) {
        }
        actualizarHudMapa();
        if (gps.error()) {
            txtEstado.setText("Ruta no disponible");
        } else if (gps.recalculando()) {
            txtEstado.setText("Recalculando…");
        } else if (gps.tieneDestino() && gps.ruta().isEmpty()) {
            txtEstado.setText("Calculando ruta…");
        } else if (gps.tieneDestino()) {
            txtEstado.setText(gps.senalBuena() ? "GPS OK" : "GPS débil");
        }
        View contenedorInterno = findViewById(R.id.contenedor_mapa_interno);
        if (contenedorInterno != null) {
            contenedorInterno.setVisibility(View.VISIBLE);
        }
        mapa.setVisibility(View.VISIBLE);
        mapa.setRutaNavegacion(gps.ruta(), gps.ultima(),
                gps.tieneDestino() ? gps.destLat() : Double.NaN,
                gps.tieneDestino() ? gps.destLon() : Double.NaN);
        if (mapa3d != null) {
            mapa3d.setApagado(false);
            mapa3d.reanudar();
            mapa3d.actualizar(gps.ruta(), gps.ultima(),
                    gps.tieneDestino() ? gps.destLat() : Double.NaN,
                    gps.tieneDestino() ? gps.destLon() : Double.NaN,
                    siguiendo());
            if (mapa3d.listo() && mapa.getVisibility() != View.GONE) {
                /* El 3D ya pinta: el mapa a mano se oculta (queda de respaldo). */
                mapa.setVisibility(View.GONE);
            }
        }
    }

    /* v91: true si el mapa que se está viendo sigue al coche (3D o propio). */
    private boolean siguiendo() {
        if (mapa3d != null && mapa3d.listo()) {
            return mapa3d.siguiendo();
        }
        return mapa != null && mapa.siguiendo();
    }

    private String resumen(GpsConduccion3718 gps) {
        StringBuilder sb = new StringBuilder();
        sb.append(distTxt(gps.restanteM()));
        if (gps.etaS() > 0.0d) {
            long min = Math.max(0L, Math.round((gps.etaS() - (System.currentTimeMillis() / 1000.0d)) / 60.0d));
            sb.append(" · ").append(min).append(" min");
            sb.append(" · ").append(new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date((long) (gps.etaS() * 1000.0d))));
        }
        /* v98: velocidad actual en el mismo renglón. */
        float velocidad = escena != null ? escena.velocidadKmh() : 0.0f;
        if (velocidad >= 3.0f) {
            sb.append(" · ").append(Math.round(velocidad)).append(" km/h");
        }
        return sb.toString();
    }

    private static double distanciaMetros(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1) * Math.cos(Math.toRadians((lat1 + lat2) / 2.0d));
        return 6371000.0d * Math.sqrt((dLat * dLat) + (dLon * dLon));
    }

    private static String distTxt(double d) {
        if (d >= 1000.0d) {
            return String.format(Locale.US, "%.1f km", Double.valueOf(d / 1000.0d));
        }
        return String.format(Locale.US, "%.0f m", Double.valueOf(Math.max(0.0d, d)));
    }

    /* v88: «Vamos». Sin destino abre la búsqueda; con destino arranca (o
       reengancha) la navegación pegando el mapa al coche con su flecha. */
    private void pulsarVamos() {
        if (escena == null) {
            Toast.makeText(this, "La navegación no está disponible: usa «Abrir GPS completo»", 1).show();
            return;
        }
        if (escena.gpsApagado()) {
            try {
                escena.encenderGps();
            } catch (Throwable unused) {
            }
            actualizarPanel();
            return;
        }
        GpsConduccion3718 gps = escena.gps();
        if (gps == null || !gps.tieneDestino()) {
            /* v119: «Iniciar la marcha» retoma el último destino si lo hay; si no,
               abre el buscador. */
            if (!escena.retomarUltimoDestino()) {
                abrirBusqueda();
                return;
            }
        }
        try {
            mapa.iniciarNavegacion();
        } catch (Throwable unused) {
        }
        if (mapa3d != null) {
            mapa3d.iniciarNavegacion();
        }
        /* v118: al iniciar la marcha se enciende la voz y se quitan de en medio
           las listas de ayudas, para dejar la pantalla limpia. */
        try {
            if (escena.vozSilenciada()) {
                escena.alternarVoz();
                pintarEstadoVoz(false);
            }
        } catch (Throwable unused) {
        }
        if (ayudas != null) {
            ayudas.ocultarTodo();
        }
        Toast.makeText(this, "En marcha", 0).show();
        actualizarPanel();
    }

    /* v98: silencio de la voz, con el estado a la vista en los dos paneles. */
    private void alternarVoz() {
        if (escena == null) {
            Toast.makeText(this, "La navegación no está disponible", 0).show();
            return;
        }
        boolean silenciada = false;
        try {
            silenciada = escena.alternarVoz();
        } catch (Throwable unused) {
        }
        pintarEstadoVoz(silenciada);
        Toast.makeText(this, silenciada ? "Voz silenciada" : "Voz activada", 0).show();
    }

    private void pintarEstadoVoz(boolean silenciada) {
        if (btnVoz != null) {
            btnVoz.setText(silenciada ? "Voz no" : "Voz sí");
        }
        if (flotVoz != null) {
            flotVoz.setText(silenciada ? "🔇" : "🔊");
        }
    }

    private void abrirBusqueda() {
        if (flotante) {
            abrirBuscadorEnPanel();
            return;
        }
        if (escena == null) {
            Toast.makeText(this, "La navegación no está disponible: usa «Abrir GPS completo»", 1).show();
            return;
        }
        try {
            escena.buscarDestino();
        } catch (Throwable t) {
            Toast.makeText(this, "No se pudo abrir la búsqueda de destino", 1).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        registrarGps();
        if (escena != null) {
            try {
                escena.tick();
            } catch (Throwable unused) {
            }
        }
        handler.removeCallbacks(refresco);
        handler.post(refresco);
        actualizarPanel();
        if (mapa3d != null) {
            mapa3d.reanudar();
        }
        if (soloPanel) {
            comprobarPantallaDividida();
        }
        if (flotante) {
            quitarPanelFlotante();
            arrancarModoFlotante();
        }
    }

    /* v102: ya no se pide pantalla dividida a Android. El GPS real se queda a
       pantalla completa y el panel va flotante encima, así su interfaz nunca
       sale recortada. */
    private void comprobarPantallaDividida() {
        chequeoSplitHecho = true;
    }

    /* v94: panel flotante = la misma pantalla, pero solo el panel, encima del
       GPS real que se abre a pantalla completa. */
    private void abrirPanelFlotante() {
        try {
            Intent intent = new Intent(this, NavegacionGeneralActivity.class);
            intent.putExtra("flotante", true);
            startActivity(intent);
        } catch (Throwable t) {
            ofrecerAlternativas();
            return;
        }
        finish();
    }

    /* Solo si lo anterior falla: opciones sencillas, sin tecnicismos. */
    private void ofrecerAlternativas() {
        final String nombre = SplitGps.nombreGps(this);
        String[] opciones = new String[]{
                "Abrir " + nombre + " a pantalla completa",
                "Intentar el panel flotante otra vez",
                "Abrir GPS externo"
        };
        new AlertDialog.Builder(this)
                .setTitle("No se puede abrir el panel")
                .setMessage("No he podido poner el panel encima de " + nombre
                        + ". Comprueba en Ajustes, Apps, Nebulosa que esta activado"
                        + " «Mostrar sobre otras apps».")
                .setItems(opciones, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialogInterface, int i) {
                        if (i == 0) {
                            abrirMapasExterno();
                        } else if (i == 1) {
                            try {
                                startActivity(new Intent(NavegacionGeneralActivity.this, NavegacionGeneralActivity.class)
                                        .putExtra("flotante", true));
                                finish();
                            } catch (Throwable unused) {
                            }
                        } else if (i == 2) {
                            abrirMapaPropio();
                        }
                    }
                })
                .setNegativeButton("Cerrar", null)
                .show();
    }

    /* Abre el GPS externo (Magic Earth, Maps, Waze…), nunca el mapa propio. */
    private void abrirMapaPropio() {
        abrirMapasExterno();
        finish();
    }

    @Override
    public void onConfigurationChanged(Configuration nueva) {
        super.onConfigurationChanged(nueva);
        /* v95: al cambiar de orientación las ventanas flotantes conservan el
           tamaño anterior: se rehace el panel con las medidas nuevas. */
        if (flotante && flotanteVisible) {
            quitarPanelFlotante();
            crearPanelFlotante();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapa3d != null) {
            mapa3d.pausar();
        }
        if (flotante) {
            /* Detrás del GPS: el panel flotante tiene que seguir actualizándose,
               así que no se para el bucle ni se suelta el GPS. */
            crearPanelFlotante();
            return;
        }
        handler.removeCallbacks(refresco);
        desregistrarGps();
    }

    @Override
    protected void onDestroy() {
        if (ayudas != null) {
            ayudas.cerrar();
            ayudas = null;
        }
        if (barraTicker != null) {
            barraTicker.cerrar();
            barraTicker = null;
        }
        handler.removeCallbacks(refresco);
        desregistrarGps();
        if (mapa3d != null) {
            try {
                mapa3d.destruir();
            } catch (Throwable unused) {
            }
            mapa3d = null;
        }
        quitarPanelFlotante();
        if (escena != null) {
            try {
                escena.cerrar();
            } catch (Throwable unused) {
            }
            escena = null;
        }
        super.onDestroy();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (escena != null) {
            try {
                escena.alResultadoVoz(requestCode, data);
            } catch (Throwable unused) {
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 7417) {
            registrarGps();
        }
    }

    private void registrarGps() {
        if (registrada || locationManager == null) {
            return;
        }
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 7417);
            return;
        }
        try {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 500L, 0.0f, listener);
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 1000L, 0.0f, listener);
            }
            Location ultima = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (ultima == null) {
                ultima = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            }
            if (ultima != null) {
                listener.onLocationChanged(ultima);
            }
            registrada = true;
        } catch (SecurityException e) {
            Toast.makeText(this, "Sin permiso de ubicación", 0).show();
        } catch (Exception e) {
            Toast.makeText(this, "GPS no disponible", 0).show();
        }
    }

    private void desregistrarGps() {
        if (locationManager != null && registrada) {
            try {
                locationManager.removeUpdates(listener);
            } catch (Exception unused) {
            }
        }
        registrada = false;
    }

    /* v87: nunca se queda en silencio. Prueba la app elegida en Ajustes y las
       de navegación habituales; si ninguna responde, avisa con un diálogo. */
    private void abrirMapasExterno() {
        String pref = Tema.prefs(this).getString(Tema.K_APP_NAV, "");
        if (pref != null && !pref.trim().isEmpty() && lanzarPaquete(pref)) {
            return;
        }
        String[] candidatos = {"com.google.android.apps.maps", "com.Waze", "com.generalmagic.magicearth", "net.osmand.plus", "net.osmand", "com.sygic.aura"};
        for (String paquete : candidatos) {
            if (lanzarPaquete(paquete)) {
                return;
            }
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=")));
            return;
        } catch (Exception unused) {
        }
        try {
            startActivity(Intent.createChooser(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=")), "Abrir GPS"));
            return;
        } catch (Exception unused2) {
        }
        new android.app.AlertDialog.Builder(this)
                .setTitle("No hay app de mapas")
                .setMessage("Instala Google Maps, Waze o Magic Earth, o elige una app de navegación en Ajustes → App de navegación.")
                .setPositiveButton("Vale", null)
                .show();
    }

    private boolean lanzarPaquete(String paquete) {
        if (paquete == null || paquete.trim().isEmpty()) {
            return false;
        }
        try {
            Intent intent = getPackageManager().getLaunchIntentForPackage(paquete);
            if (intent == null) {
                return false;
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            return true;
        } catch (Exception unused) {
            return false;
        }
    }

    /* Dibuja el diagrama grande de maniobra (rotonda, giro, incorporación…) con
       el mismo componente que usa la pantalla de conducción. */
    private final class VistaManiobra extends View {
        private final Paint paint = new Paint(1);
        private int codigo;
        private int exit;
        private String texto = "";

        VistaManiobra(Context context) {
            super(context);
        }

        int codigo() {
            return this.codigo;
        }

        int exit() {
            return this.exit;
        }

        String texto() {
            return this.texto == null ? "" : this.texto;
        }

        void setManiobra(int codigo, int exit, String texto) {
            String str = texto == null ? "" : texto;
            if (this.codigo == codigo && this.exit == exit && this.texto.equals(str)) {
                return;
            }
            this.codigo = codigo;
            this.exit = exit;
            this.texto = str;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            try {
                ManiobraGrande3746.dibujar(canvas, new RectF(0.0f, 0.0f, getWidth(), getHeight()), codigo, exit, texto,
                        Tema.colorAcento(NavegacionGeneralActivity.this),
                        Tema.esClaro(NavegacionGeneralActivity.this),
                        getResources().getDisplayMetrics().density);
            } catch (Throwable unused) {
                /* Un fallo del dibujo no puede tumbar la pantalla. */
            }
        }
    }
}
