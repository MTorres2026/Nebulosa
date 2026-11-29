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
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;

/* v86: pantalla de navegación general dividida (mapa derecha + panel izquierdo).
   Se abre desde el botón general "Mapas", NO desde el planificador EV. */
public class NavegacionGeneralActivity extends Activity {
    private NavegacionEscena3741 escena;
    private LocationManager locationManager;
    private VistaEscena vista;
    private boolean registrada;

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
        escena = new NavegacionEscena3741(this);
        escena.setAcento(Tema.colorAcento(this));
        escena.setModoManiobraGrande(true);
        vista = new VistaEscena(this);
        raiz.addView(vista, new FrameLayout.LayoutParams(-1, -1));
        escena.adjuntar(vista);

        LinearLayout barra = new LinearLayout(this);
        barra.setOrientation(LinearLayout.HORIZONTAL);
        int pad = dp(10);
        barra.setPadding(pad, pad, pad, pad);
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
        barra.addView(completo, new LinearLayout.LayoutParams(-2, -2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = dp(10);
        barra.addView(salir, lp);
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(-2, -2);
        blp.gravity = android.view.Gravity.BOTTOM | android.view.Gravity.START;
        raiz.addView(barra, blp);
        setContentView(raiz);
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        registrarGps();
        if (vista != null) {
            vista.invalidate();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        desregistrarGps();
    }

    @Override
    protected void onDestroy() {
        desregistrarGps();
        if (escena != null) {
            escena.cerrar();
            escena = null;
        }
        super.onDestroy();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (escena != null) {
            escena.alResultadoVoz(requestCode, data);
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

    private void abrirMapasExterno() {
        String pref = Tema.prefs(this).getString(Tema.K_APP_NAV, "");
        if (pref != null && !pref.isEmpty() && lanzarPaquete(pref)) {
            return;
        }
        if (lanzarPaquete("com.google.android.apps.maps") || lanzarPaquete("com.Waze")) {
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=")));
        } catch (Exception e) {
            Toast.makeText(this, "No hay ninguna app de mapas instalada", 0).show();
        }
    }

    private boolean lanzarPaquete(String paquete) {
        try {
            Intent intent = getPackageManager().getLaunchIntentForPackage(paquete);
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                return true;
            }
        } catch (Exception unused) {
        }
        return false;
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
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (escena != null) {
                escena.dibujar(canvas, getWidth(), getHeight(), paint, Tema.colorAcento(NavegacionGeneralActivity.this));
            }
        }

        @Override
        public boolean performClick() {
            return super.performClick();
        }
    }
}
