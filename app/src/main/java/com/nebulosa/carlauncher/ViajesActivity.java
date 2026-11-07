package com.nebulosa.carlauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/* JADX INFO: loaded from: classes.dex */
public class ViajesActivity extends Activity {
    private ListView lista;
    private TextView resumen;
    private final Locale es = new Locale("es", "ES");
    private final List<String> viajes = new ArrayList();

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        getWindow().addFlags(128);
        setContentView(R.layout.activity_viajes);
        this.lista = (ListView) findViewById(R.id.lista_viajes);
        this.resumen = (TextView) findViewById(R.id.resumen_viajes);
        findViewById(R.id.btn_volver_v).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.ViajesActivity.1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ViajesActivity.this.m47lambda$onCreate$0$comnebulosacarlauncherViajesActivity(view);
            }
        });
        this.lista.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() { // from class: com.nebulosa.carlauncher.ViajesActivity.2
            @Override // android.widget.AdapterView.OnItemLongClickListener
            public final boolean onItemLongClick(AdapterView adapterView, View view, int i, long j) {
                return ViajesActivity.this.m49lambda$onCreate$2$comnebulosacarlauncherViajesActivity(adapterView, view, i, j);
            }
        });
        String string = Tema.prefs(this).getString(Tema.K_VIAJES, "");
        this.viajes.clear();
        if (string != null && !string.isEmpty()) {
            Collections.addAll(this.viajes, string.split("\n"));
        }
        pintar();
    }

    void m47lambda$onCreate$0$comnebulosacarlauncherViajesActivity(View view) {
        finish();
    }

    boolean m49lambda$onCreate$2$comnebulosacarlauncherViajesActivity(AdapterView adapterView, View view, int i, long j) {
        final int size = (this.viajes.size() - 1) - i;
        if (size >= 0 && size < this.viajes.size()) {
            new AlertDialog.Builder(this).setTitle("Borrar viaje").setMessage("¿Seguro que quieres eliminar Este viaje?").setPositiveButton("Borrar", new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.ViajesActivity.3
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i2) {
                    ViajesActivity.this.m48lambda$onCreate$1$comnebulosacarlauncherViajesActivity(size, dialogInterface, i2);
                }
            }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
        }
        return true;
    }

    void m48lambda$onCreate$1$comnebulosacarlauncherViajesActivity(int i, DialogInterface dialogInterface, int i2) {
        this.viajes.remove(i);
        Tema.prefs(this).edit().putString(Tema.K_VIAJES, ObdActivity$$ExternalSyntheticBackport0.m("\n", this.viajes)).apply();
        pintar();
    }

    private void pintar() {
        float f = 0.0f;
        String str = "";
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("d MMM, HH:mm", this.es);
        ArrayList arrayList = new ArrayList();
        char c = 1;
        int size = this.viajes.size() - 1;
        float f2 = 0.0f;
        float fMax = 0.0f;
        while (true) {
            String str2 = "";
            if (size < 0) {
                break;
            }
            String[] strArrSplit = this.viajes.get(size).split(";");
            String sufijoEv = sufijoConsumoEv(strArrSplit);
            if (strArrSplit.length >= 5) {
                try {
                    long j = Long.parseLong(strArrSplit[0]);
                    float f3 = Float.parseFloat(strArrSplit[c]);
                    long j2 = Long.parseLong(strArrSplit[2]);
                    float f4 = Float.parseFloat(strArrSplit[3]);
                    float f5 = Float.parseFloat(strArrSplit[4]);
                    float f6 = f2 + f3;
                    try {
                        fMax = Math.max(fMax, f4);
                        try {
                            try {
                                if (strArrSplit.length >= 6) {
                                    try {
                                        String str3 = strArrSplit[5];
                                        f = fMax;
                                        try {
                                            long j3 = Long.parseLong(str3);
                                            if (j3 > 0) {
                                                try {
                                                    str2 = String.format(this.es, "  ·  0–100: %.1f s", Float.valueOf(j3 / 1000.0f));
                                                } catch (NumberFormatException unused) {
                                                    str = "";
                                                }
                                            }
                                            str = str2;
                                        } catch (NumberFormatException unused2) {
                                        }
                                    } catch (NumberFormatException unused3) {
                                        f = fMax;
                                    }
                                    arrayList.add(String.format(this.es, "%s  ·  %.1f km  ·  %s\nMáxima %s  ·  Media %s%s%s", simpleDateFormat.format(new Date(j)), Float.valueOf(f3), duracion(j2), Tema.fmtVelocidad(this, f4), Tema.fmtVelocidad(this, f5), str, sufijoEv));
                                    fMax = f;
                                    f2 = f6;
                                } else {
                                    f = fMax;
                                }
                                arrayList.add(String.format(this.es, "%s  ·  %.1f km  ·  %s\nMáxima %s  ·  Media %s%s%s", simpleDateFormat.format(new Date(j)), Float.valueOf(f3), duracion(j2), Tema.fmtVelocidad(this, f4), Tema.fmtVelocidad(this, f5), str, sufijoEv));
                            } catch (NumberFormatException unused4) {
                            }
                            str = "";
                            fMax = f;
                        } catch (NumberFormatException unused5) {
                        }
                    } catch (NumberFormatException unused6) {
                    }
                    f2 = f6;
                } catch (NumberFormatException unused7) {
                }
            }
            size--;
            c = 1;
        }
        float f7 = Tema.prefs(this).getFloat(Tema.K_DIST_TOTAL, 0.0f);
        long j4 = Tema.prefs(this).getLong(Tema.K_RECORD_0100, -1L);
        this.resumen.setText(String.format(this.es, "Viajes guardados: %d  ·  Suman %.1f km  ·  Total con Nebulosa: %s\nVelocidad punta en viajes guardados: %s%s", Integer.valueOf(arrayList.size()), Float.valueOf(f2), Tema.fmtDistancia(this, f7), fMax > 0.0f ? Tema.fmtVelocidad(this, fMax) : "—", j4 > 0 ? String.format(this.es, "  ·  Récord 0–100: %.1f s", Float.valueOf(j4 / 1000.0f)) : ""));
        if (arrayList.isEmpty()) {
            arrayList.add("Aún no has guardado viajes. En la pantalla principal, desliza a la página «Viaje» y pulsa «Guardar viaje».");
        }
        this.lista.setAdapter((ListAdapter) new ArrayAdapter(this, android.R.layout.simple_list_item_1, arrayList));
    }

    /* P1 (A7): sufijo de consumo eléctrico para viajes guardados con SOC
       inicio/fin (campos 7 y 8, aditivos). Registros antiguos: sin sufijo. */
    private String sufijoConsumoEv(String[] campos) {
        if (campos.length < 8) {
            return "";
        }
        try {
            float s0 = Float.parseFloat(campos[6]);
            float s1 = Float.parseFloat(campos[7]);
            float km = Float.parseFloat(campos[1]);
            if (s0 >= 0.0f && s1 >= 0.0f && s0 >= s1 && km > 0.2f) {
                float whkm = (((s0 - s1) / 100.0f) * Tema.capacidadEvKwh(this) * 1000.0f) / km;
                return String.format(this.es, "  ·  %.0f Wh/km", Float.valueOf(whkm));
            }
        } catch (NumberFormatException unused) {
        }
        return "";
    }

    private String duracion(long j) {
        long j2 = j / 1000;
        long j3 = j2 / 3600;
        return (j3 > 0 ? new StringBuilder().append(j3).append(" h ") : new StringBuilder()).append((j2 % 3600) / 60).append(" min").toString();
    }
}
