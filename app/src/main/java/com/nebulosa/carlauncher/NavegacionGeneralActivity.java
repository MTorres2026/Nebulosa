package com.nebulosa.carlauncher;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/* v86: pantalla de navegación general dividida (mapa derecha + panel izquierdo).
   Se abre desde el botón general "Mapas", NO desde el planificador EV.

   v87: la ventana ya no puede quedarse en negro.
   - Si la escena lanza una excepción al dibujar, se captura y se muestra un
     panel nativo con salidas («Abrir GPS completo», «Salir»).
   - Si la escena no llega a pintar (vista sin tamaño, GPS apagado…), a los
     900 ms aparece un aviso nativo en lugar de una pantalla vacía.
   - Con el GPS apagado se ofrece un botón grande «Encender GPS».
   - Se añaden botones nativos «Destino» y «Abrir GPS completo», y la apertura
     del GPS externo prueba la app elegida en Ajustes, Google Maps, Waze,
     Magic Earth, OsmAnd y Sygic antes de rendirse, siempre con aviso si falla. */
public class NavegacionGeneralActivity extends Activity {
    private NavegacionEscena3741 escena;
    private LocationManager locationManager;
    private VistaEscena vista;
    private boolean registrada;
    /* v87: control de pintado para no dejar nunca la ventana en negro. */
    private boolean pintado;
    private boolean fallo;
    private boolean avisoProgramado;
    private LinearLayout panelAviso;
    private TextView tituloAviso;
    private TextView detalleAviso;
    private Button botonEncender;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable comprobar = new Runnable() { // from class: com.nebulosa.carlauncher.NavegacionGeneralActivity.1
        @Override // java.lang.Runnable
        public void run() {
            avisoProgramado = false;
            actualizarAviso();
        }
    };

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
            if (vista != null) {
                vista.invalidate();
            }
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
        FrameLayout raiz = new FrameLayout(this);
        raiz.setBackgroundColor(0xFF0B1016);
        try {
            escena = new NavegacionEscena3741(this);
            escena.setAcento(Tema.colorAcento(this));
            escena.setModoManiobraGrande(true);
            escena.asegurarMapaVisible();
            vista = new VistaEscena(this);
            raiz.addView(vista, new FrameLayout.LayoutParams(-1, -1));
            escena.adjuntar(vista);
        } catch (Throwable t) {
            /* v87: sin escena no hay lienzo; el panel nativo toma el relevo. */
            escena = null;
            vista = null;
            fallo = true;
        }
        panelAviso = crearPanelAviso();
        FrameLayout.LayoutParams avisoLp = new FrameLayout.LayoutParams(-2, -2);
        avisoLp.gravity = Gravity.CENTER;
        int margen = dp(24);
        avisoLp.setMargins(margen, margen, margen, margen);
        raiz.addView(panelAviso, avisoLp);

        LinearLayout barra = new LinearLayout(this);
        barra.setOrientation(LinearLayout.HORIZONTAL);
        int pad = dp(10);
        barra.setPadding(pad, pad, pad, pad);
        Button destino = new Button(this);
        destino.setText("Destino");
        destino.setTextSize(15.0f);
        destino.setBackgroundResource(R.drawable.boton_nebulosa);
        destino.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                abrirBusqueda();
            }
        });
        Button completo = new Button(this);
        completo.setText("Abrir GPS completo");
        completo.setTextSize(15.0f);
        completo.setBackgroundResource(R.drawable.boton_nebulosa_primario);
        completo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                abrirMapasExterno();
            }
        });
        Button salir = new Button(this);
        salir.setText("Salir");
        salir.setTextSize(15.0f);
        salir.setBackgroundResource(R.drawable.boton_nebulosa);
        salir.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        barra.addView(destino, new LinearLayout.LayoutParams(-2, -2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = dp(10);
        barra.addView(completo, lp);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(-2, -2);
        lp2.leftMargin = dp(10);
        barra.addView(salir, lp2);
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(-2, -2);
        blp.gravity = Gravity.BOTTOM | Gravity.START;
        raiz.addView(barra, blp);
        setContentView(raiz);
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        actualizarAviso();
        programarComprobacion(900L);
    }

    private LinearLayout crearPanelAviso() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER_HORIZONTAL);
        panel.setBackgroundResource(R.drawable.card);
        int pad = dp(18);
        panel.setPadding(pad, pad, pad, pad);
        tituloAviso = new TextView(this);
        tituloAviso.setTextSize(18.0f);
        tituloAviso.setTextColor(0xFFFFFFFF);
        tituloAviso.setGravity(Gravity.CENTER);
        panel.addView(tituloAviso, new LinearLayout.LayoutParams(-1, -2));
        detalleAviso = new TextView(this);
        detalleAviso.setTextSize(13.0f);
        detalleAviso.setTextColor(0xFFB6C3D1);
        detalleAviso.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, -2);
        dlp.topMargin = dp(6);
        panel.addView(detalleAviso, dlp);
        botonEncender = new Button(this);
        botonEncender.setText("Encender GPS");
        botonEncender.setTextSize(15.0f);
        botonEncender.setBackgroundResource(R.drawable.boton_nebulosa_primario);
        botonEncender.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (escena != null) {
                    try {
                        escena.encenderGps();
                    } catch (Throwable unused) {
                    }
                }
                if (vista != null) {
                    vista.invalidate();
                }
                actualizarAviso();
            }
        });
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, -2);
        blp.topMargin = dp(12);
        panel.addView(botonEncender, blp);
        panel.setVisibility(View.GONE);
        return panel;
    }

    /* v87: decide qué aviso nativo se ve encima de la escena. */
    private void actualizarAviso() {
        if (panelAviso == null) {
            return;
        }
        boolean apagado = false;
        if (escena != null) {
            try {
                apagado = escena.gpsApagado();
            } catch (Throwable unused) {
                apagado = false;
            }
        }
        if (fallo) {
            tituloAviso.setText("Vista dividida no disponible");
            detalleAviso.setText("Este equipo no pudo dibujar la vista dividida. Usa «Abrir GPS completo» o «Salir».");
            botonEncender.setVisibility(View.GONE);
            panelAviso.setVisibility(View.VISIBLE);
            return;
        }
        if (apagado) {
            tituloAviso.setText("GPS apagado");
            detalleAviso.setText("La navegación está apagada: no hay mapa, ni voz, ni rutas. Enciéndela para ver la pantalla dividida.");
            botonEncender.setVisibility(View.VISIBLE);
            panelAviso.setVisibility(View.VISIBLE);
            return;
        }
        botonEncender.setVisibility(View.GONE);
        if (pintado) {
            panelAviso.setVisibility(View.GONE);
            return;
        }
        tituloAviso.setText("Preparando la vista dividida…");
        detalleAviso.setText("Si el mapa y las instrucciones no aparecen, usa «Abrir GPS completo».");
        panelAviso.setVisibility(View.VISIBLE);
    }

    private void programarComprobacion(long ms) {
        if (avisoProgramado) {
            return;
        }
        avisoProgramado = true;
        handler.postDelayed(comprobar, ms);
    }

    private void abrirBusqueda() {
        if (escena == null) {
            Toast.makeText(this, "La vista dividida no está disponible: usa «Abrir GPS completo»", 1).show();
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
        if (vista != null) {
            vista.invalidate();
        }
        programarComprobacion(900L);
    }

    @Override
    protected void onPause() {
        super.onPause();
        desregistrarGps();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(comprobar);
        desregistrarGps();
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
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 250L, 0.0f, listener);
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

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private final class VistaEscena extends View {
        private final Paint paint = new Paint(1);

        VistaEscena(android.content.Context context) {
            super(context);
            setFocusable(true);
            setClickable(true);
            setBackgroundColor(0xFF0B1016);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (escena == null) {
                return;
            }
            try {
                escena.dibujar(canvas, getWidth(), getHeight(), paint, Tema.colorAcento(NavegacionGeneralActivity.this));
                if (!pintado && getWidth() > 0 && getHeight() > 0) {
                    pintado = true;
                    handler.post(new Runnable() {
                        @Override
                        public void run() {
                            actualizarAviso();
                        }
                    });
                }
            } catch (Throwable t) {
                /* v87: una excepción de dibujo deja la ventana en negro; se
                   captura y se explica al usuario en su lugar. */
                if (!fallo) {
                    fallo = true;
                    handler.post(new Runnable() {
                        @Override
                        public void run() {
                            actualizarAviso();
                        }
                    });
                }
            }
        }

        @Override
        public boolean performClick() {
            return super.performClick();
        }
    }
}
