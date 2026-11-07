package com.nebulosa.carlauncher;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.location.Location;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/* JADX INFO: loaded from: classes.dex */
final class AccionesConduccion3718 implements PantallaConduccionView.Acciones {
    private final MainActivity a;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    @Override // com.nebulosa.carlauncher.PantallaConduccionView.Acciones
    public void split() {
        new SplitDock3726(this.a).onClick(null);
    }

    AccionesConduccion3718(MainActivity mainActivity) {
        this.a = mainActivity;
    }

    @Override // com.nebulosa.carlauncher.PantallaConduccionView.Acciones
    public void buscar() {
        this.a.abrirMapasConduccion3718();
    }

    void buscarDestino(GpsConduccion3718 gpsConduccion3718) {
        LinearLayout linearLayout = new LinearLayout(this.a);
        linearLayout.setOrientation(1);
        int i = (int) (this.a.getResources().getDisplayMetrics().density * 16.0f);
        linearLayout.setPadding(i, i, i, i);
        EditText editText = new EditText(this.a);
        editText.setHint("Dirección o lugar");
        editText.setSingleLine(true);
        linearLayout.addView(editText);
        ProgressBar progressBar = new ProgressBar(this.a);
        progressBar.setVisibility(8);
        linearLayout.addView(progressBar);
        LinearLayout linearLayout2 = new LinearLayout(this.a);
        linearLayout2.setOrientation(1);
        ScrollView scrollView = new ScrollView(this.a);
        scrollView.addView(linearLayout2);
        linearLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, (int) (this.a.getResources().getDisplayMetrics().density * 220.0f)));
        AlertDialog alertDialogCreate = new AlertDialog.Builder(this.a).setTitle("Buscar destino").setView(linearLayout).setNegativeButton("Cerrar", (DialogInterface.OnClickListener) null).create();
        Button button = new Button(this.a);
        button.setText("Buscar");
        linearLayout.addView(button, 1);
        button.setOnClickListener(new AnonymousClass1(editText, progressBar, linearLayout2, gpsConduccion3718, alertDialogCreate));
        alertDialogCreate.show();
    }

    /* JADX INFO: renamed from: com.nebulosa.carlauncher.AccionesConduccion3718$1, reason: invalid class name */
    class AnonymousClass1 implements View.OnClickListener {
        final /* synthetic */ ProgressBar val$bar;
        final /* synthetic */ AlertDialog val$d;
        final /* synthetic */ GpsConduccion3718 val$gps;
        final /* synthetic */ EditText val$q;
        final /* synthetic */ LinearLayout val$results;

        /* JADX INFO: renamed from: com.nebulosa.carlauncher.AccionesConduccion3718$1$1, reason: invalid class name and collision with other inner class name */
        class RunnableC00001 implements Runnable {
            final /* synthetic */ String val$query;

            RunnableC00001(String str) {
                this.val$query = str;
            }

            @Override // java.lang.Runnable
            public void run() {
                try {
                    Location locationUltimaUbicacionConduccion3718 = AccionesConduccion3718.this.a.ultimaUbicacionConduccion3718();
                    final List<RutaEvApi.Lugar> listBuscarLugares = RutaEvApi.buscarLugares(this.val$query, locationUltimaUbicacionConduccion3718 != null ? locationUltimaUbicacionConduccion3718.getLatitude() : 40.4168d, locationUltimaUbicacionConduccion3718 != null ? locationUltimaUbicacionConduccion3718.getLongitude() : -3.7038d);
                    AccionesConduccion3718.this.main.post(new Runnable() { // from class: com.nebulosa.carlauncher.AccionesConduccion3718.1.1.1
                        @Override // java.lang.Runnable
                        public void run() {
                            AnonymousClass1.this.val$bar.setVisibility(8);
                            if (listBuscarLugares.isEmpty()) {
                                AccionesConduccion3718.this.toast("Sin resultados");
                                return;
                            }
                            for (final RutaEvApi.Lugar lugar : listBuscarLugares) {
                                TextView textView = new TextView(AccionesConduccion3718.this.a);
                                textView.setText(lugar.nombre + ((lugar.detalle == null || lugar.detalle.isEmpty()) ? "" : "\n" + lugar.detalle));
                                textView.setTextSize(15.0f);
                                textView.setPadding(8, 14, 8, 14);
                                textView.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.AccionesConduccion3718.1.1.1.1
                                    @Override // android.view.View.OnClickListener
                                    public void onClick(View view) {
                                        AnonymousClass1.this.val$gps.setDestino(lugar.lat, lugar.lon, lugar.nombre);
                                        AnonymousClass1.this.val$d.dismiss();
                                    }
                                });
                                AnonymousClass1.this.val$results.addView(textView);
                            }
                        }
                    });
                } catch (Exception e) {
                    AccionesConduccion3718.this.main.post(new Runnable() { // from class: com.nebulosa.carlauncher.AccionesConduccion3718.1.1.2
                        @Override // java.lang.Runnable
                        public void run() {
                            AnonymousClass1.this.val$bar.setVisibility(8);
                            AccionesConduccion3718.this.toast("No se pudo buscar");
                        }
                    });
                }
            }
        }

        AnonymousClass1(EditText editText, ProgressBar progressBar, LinearLayout linearLayout, GpsConduccion3718 gpsConduccion3718, AlertDialog alertDialog) {
            this.val$q = editText;
            this.val$bar = progressBar;
            this.val$results = linearLayout;
            this.val$gps = gpsConduccion3718;
            this.val$d = alertDialog;
        }

        @Override // android.view.View.OnClickListener
        public void onClick(View view) {
            String strTrim = this.val$q.getText().toString().trim();
            if (strTrim.isEmpty()) {
                return;
            }
            this.val$bar.setVisibility(0);
            this.val$results.removeAllViews();
            AccionesConduccion3718.this.io.execute(new RunnableC00001(strTrim));
        }
    }

    @Override // com.nebulosa.carlauncher.PantallaConduccionView.Acciones
    public void musica() {
        this.a.mediaConduccion3718(85);
    }

    @Override // com.nebulosa.carlauncher.PantallaConduccionView.Acciones
    public void siguiente() {
        this.a.mediaConduccion3718(87);
    }

    @Override // com.nebulosa.carlauncher.PantallaConduccionView.Acciones
    public void consumo() {
        this.a.salirConduccion3718();
        this.a.cambiarPagina(2);
    }

    @Override // com.nebulosa.carlauncher.PantallaConduccionView.Acciones
    public void neumaticos() {
        this.a.abrirObdConduccion3718();
    }

    @Override // com.nebulosa.carlauncher.PantallaConduccionView.Acciones
    public void telefono() {
        Telefono.alPulsar(this.a, new Runnable() { // from class: com.nebulosa.carlauncher.AccionesConduccion3718.2
            @Override // java.lang.Runnable
            public void run() {
            }
        }, new Runnable() { // from class: com.nebulosa.carlauncher.AccionesConduccion3718.3
            @Override // java.lang.Runnable
            public void run() {
            }
        });
    }

    @Override // com.nebulosa.carlauncher.PantallaConduccionView.Acciones
    public void ajustes() {
        this.a.abrirAjustesConduccion3718();
    }

    @Override // com.nebulosa.carlauncher.PantallaConduccionView.Acciones
    public void apps() {
        this.a.abrirAppsConduccion3718();
    }

    @Override // com.nebulosa.carlauncher.PantallaConduccionView.Acciones
    public void inicio() {
        this.a.salirConduccion3718();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void toast(String str) {
        Toast.makeText(this.a, str, 0).show();
    }
}
