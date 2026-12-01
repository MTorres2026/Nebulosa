package com.nebulosa.carlauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/* P1 (A6): en modo eléctrico esta pantalla es «Cargas» (kWh, €/kWh, tipo de
   carga casa/AC/DC y odómetro; resumen con coste del mes y kWh/100 km).
   En modo combustión sigue siendo «Repostajes» exactamente como antes.
   Los registros antiguos de litros (millis;litros;€/L;odometro) se conservan
   intactos y se muestran como histórico; las cargas EV usan un formato nuevo
   con prefijo "E;" (E;millis;kWh;€/kWh;odometro;tipo) para no mezclarse nunca. */
public class RepostajesActivity extends Activity {
    private static final String[] TIPOS_CARGA = {"Casa (AC)", "Público AC", "Rápida DC"};
    private EditText campoLitros;
    private EditText campoOdometro;
    private EditText campoPrecio;
    private ListView lista;
    private TextView resumen;
    private Spinner spTipoCarga;
    private boolean esEv;
    private final Locale es = new Locale("es", "ES");
    private final List<String> registros = new ArrayList();

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        getWindow().addFlags(128);
        setContentView(R.layout.activity_repostajes);
        this.esEv = Tema.esEv(this);
        this.campoLitros = (EditText) findViewById(R.id.campo_litros);
        this.campoPrecio = (EditText) findViewById(R.id.campo_precio);
        this.campoOdometro = (EditText) findViewById(R.id.campo_odometro);
        this.lista = (ListView) findViewById(R.id.lista_rep);
        this.resumen = (TextView) findViewById(R.id.resumen_rep);
        this.spTipoCarga = (Spinner) findViewById(R.id.sp_tipo_carga);
        if (this.esEv) {
            ((TextView) findViewById(R.id.titulo_rep)).setText("Cargas");
            ((TextView) findViewById(R.id.lbl_cantidad)).setText("Energía (kWh)");
            this.campoLitros.setHint("p. ej. 45,5");
            ((TextView) findViewById(R.id.lbl_precio)).setText("Precio por kWh (€)");
            this.campoPrecio.setHint("p. ej. 0,15");
            ((Button) findViewById(R.id.btn_guardar_rep)).setText("Guardar carga");
            this.spTipoCarga.setVisibility(View.VISIBLE);
            this.spTipoCarga.setAdapter(new ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, TIPOS_CARGA));
            /* v220: la clave es apuntar el % cada vez que se carga, sin formulario. */
            findViewById(R.id.lbl_carga_rapida).setVisibility(View.VISIBLE);
            findViewById(R.id.fila_carga_rapida).setVisibility(View.VISIBLE);
            final EditText campoPct = (EditText) findViewById(R.id.campo_carga_pct);
            final float actual = EstadoBateriaEv.obtener(this).pct;
            if (!Float.isNaN(actual)) {
                campoPct.setText(String.valueOf(Math.round(actual)));
                campoPct.setSelection(campoPct.getText().length());
            }
            findViewById(R.id.btn_carga_rapida).setOnClickListener(new View.OnClickListener() {
                @Override // android.view.View.OnClickListener
                public void onClick(View view) {
                    float pct = leerNumero(campoPct);
                    if (pct < 0.0f || pct > 100.0f) {
                        Toast.makeText(RepostajesActivity.this, "Escribe el % que marca el coche (0-100)", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    apuntarCargaRapida(pct);
                    campoPct.setText("");
                }
            });
        }
        findViewById(R.id.btn_volver_r).setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                finish();
            }
        });
        findViewById(R.id.btn_guardar_rep).setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                guardar();
            }
        });
        this.lista.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override // android.widget.AdapterView.OnItemLongClickListener
            public final boolean onItemLongClick(AdapterView adapterView, View view, int i, long j) {
                final int idx = (registros.size() - 1) - i;
                if (idx >= 0 && idx < registros.size()) {
                    new AlertDialog.Builder(RepostajesActivity.this).setTitle("Borrar registro").setMessage("¿Seguro que quieres eliminar este registro?").setPositiveButton("Borrar", new DialogInterface.OnClickListener() {
                        @Override // android.content.DialogInterface.OnClickListener
                        public final void onClick(DialogInterface dialogInterface, int i2) {
                            registros.remove(idx);
                            persistir();
                            pintar();
                        }
                    }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
                }
                return true;
            }
        });
        cargar();
        pintar();
    }

    private void cargar() {
        this.registros.clear();
        String string = Tema.prefs(this).getString(Tema.K_REPOSTAJES, "");
        if (string == null || string.isEmpty()) {
            return;
        }
        Collections.addAll(this.registros, string.split("\n"));
    }

    private void persistir() {
        Tema.prefs(this).edit().putString(Tema.K_REPOSTAJES, TextUtils.join("\n", this.registros)).apply();
    }

    private float leerNumero(EditText editText) {
        String strReplace = editText.getText().toString().trim().replace(',', '.');
        if (strReplace.isEmpty()) {
            return -1.0f;
        }
        try {
            return Float.parseFloat(strReplace);
        } catch (NumberFormatException unused) {
            return -1.0f;
        }
    }

    private void guardar() {
        float cantidad = leerNumero(this.campoLitros);
        float precio = leerNumero(this.campoPrecio);
        float odometro = leerNumero(this.campoOdometro);
        if (cantidad <= 0.0f || precio < 0.0f || odometro < 0.0f) {
            Toast.makeText(this, this.esEv ? "Revisa los datos: kWh, precio y odómetro" : "Revisa los datos: litros, precio y odómetro", 0).show();
            return;
        }
        String registro;
        if (this.esEv) {
            registro = "E;" + System.currentTimeMillis() + ";" + cantidad + ";" + precio + ";" + odometro + ";" + this.spTipoCarga.getSelectedItemPosition();
        } else {
            registro = System.currentTimeMillis() + ";" + cantidad + ";" + precio + ";" + odometro;
        }
        this.registros.add(registro);
        Collections.sort(this.registros);
        persistir();
        this.campoLitros.setText("");
        this.campoPrecio.setText("");
        this.campoOdometro.setText("");
        pintar();
        Toast.makeText(this, this.esEv ? "Carga guardada" : "Repostaje guardado", 0).show();
    }

    /**
     * v220: «he cargado, el coche marca N %». Reancla la batería (lo mismo que el
     * diálogo de energía, pero sin preguntar nada más) y deja la carga en el
     * histórico con los kWh y el coste estimados: los km que faltaban desde la
     * carga anterior, por el consumo de referencia.
     */
    private void apuntarCargaRapida(float pct) {
        float metros = Tema.prefs(this).getFloat(Tema.K_DIST_TOTAL, 0.0f);
        RegistroBateria.Apunte anterior = RegistroBateria.ultimo(this);
        float kwhEstimados = 0.0f;
        if (anterior != null && !Float.isNaN(anterior.metrosTotales) && metros > anterior.metrosTotales) {
            kwhEstimados = ((metros - anterior.metrosTotales) / 1000.0f)
                    * (Tema.consumoEvWhKm(this) / 1000.0f);
        }
        /* Precio: el de la última carga apuntada; si no hay, 0 (sin inventar). */
        float precioKwh = ultimoPrecioKwh();
        if (kwhEstimados > 0.05f) {
            /* Mismo formato que una carga manual: E;millis;kWh;€/kWh;odómetro;tipo(0=casa). */
            this.registros.add("E;" + System.currentTimeMillis() + ";" + kwhEstimados + ";"
                    + precioKwh + ";0;0");
            Collections.sort(this.registros);
            persistir();
        }
        EstadoBateriaEv.fijarAncla(this, pct);
        pintarEnergiaTrasCarga();
        Toast.makeText(this, "Carga apuntada: " + Math.round(pct) + " %"
                + (kwhEstimados > 0.05f ? " · ~" + String.format(this.es, "%.1f", kwhEstimados) + " kWh" : ""),
                Toast.LENGTH_LONG).show();
    }

    /* v220: €/kWh de la última carga del histórico; 0 si no hay ninguna. */
    private float ultimoPrecioKwh() {
        for (int i = this.registros.size() - 1; i >= 0; i--) {
            String reg = this.registros.get(i);
            if (reg != null && reg.startsWith("E;")) {
                String[] partes = reg.split(";");
                if (partes.length >= 4) {
                    try {
                        return Float.parseFloat(partes[3]);
                    } catch (NumberFormatException ignorado) {
                        return 0.0f;
                    }
                }
            }
        }
        return 0.0f;
    }

    /* v220: el resumen y el log de batería se refrescan al apuntar la carga. */
    private void pintarEnergiaTrasCarga() {
        cargar();
        pintar();
    }

    private void pintar() {
        Calendar calendar = Calendar.getInstance();
        int mesActual = calendar.get(Calendar.MONTH);
        int anyoActual = calendar.get(Calendar.YEAR);
        SimpleDateFormat fmt = new SimpleDateFormat("d MMM yyyy", this.es);
        ArrayList<String> lineas = new ArrayList();
        double costeMesEv = 0.0d;
        double costeTotalEv = 0.0d;
        double costeMesComb = 0.0d;
        double costeTotalComb = 0.0d;
        int numEv = 0;
        int numComb = 0;
        for (int idx = this.registros.size() - 1; idx >= 0; idx--) {
            String reg = this.registros.get(idx);
            String[] partes = reg.split(";");
            try {
                if (reg.startsWith("E;")) {
                    if (partes.length < 6) {
                        continue;
                    }
                    long millis = Long.parseLong(partes[1]);
                    float kwh = Float.parseFloat(partes[2]);
                    float precioKwh = Float.parseFloat(partes[3]);
                    float odo = Float.parseFloat(partes[4]);
                    int tipo = Integer.parseInt(partes[5]);
                    double coste = kwh * precioKwh;
                    costeTotalEv += coste;
                    numEv++;
                    calendar.setTimeInMillis(millis);
                    if (calendar.get(Calendar.MONTH) == mesActual && calendar.get(Calendar.YEAR) == anyoActual) {
                        costeMesEv += coste;
                    }
                    String tipoTxt = tipo >= 0 && tipo < TIPOS_CARGA.length ? TIPOS_CARGA[tipo] : "Carga";
                    lineas.add(String.format(this.es, "%s  ·  %.1f kWh  ·  %.3f €/kWh  ·  %.2f €\nOdómetro: %.0f km  ·  %s", fmt.format(new Date(millis)), Float.valueOf(kwh), Float.valueOf(precioKwh), Double.valueOf(coste), Float.valueOf(odo), tipoTxt));
                } else {
                    if (partes.length < 4) {
                        continue;
                    }
                    long millis = Long.parseLong(partes[0]);
                    float litros = Float.parseFloat(partes[1]);
                    float precioL = Float.parseFloat(partes[2]);
                    float odo = Float.parseFloat(partes[3]);
                    double coste = litros * precioL;
                    costeTotalComb += coste;
                    numComb++;
                    calendar.setTimeInMillis(millis);
                    if (calendar.get(Calendar.MONTH) == mesActual && calendar.get(Calendar.YEAR) == anyoActual) {
                        costeMesComb += coste;
                    }
                    lineas.add(String.format(this.es, "%s  ·  %.1f L  ·  %.3f €/L  ·  %.2f €\nOdómetro: %.0f km", fmt.format(new Date(millis)), Float.valueOf(litros), Float.valueOf(precioL), Double.valueOf(coste), Float.valueOf(odo)));
                }
            } catch (NumberFormatException unused) {
            }
        }
        /* kWh/100 km entre cargas consecutivas con odómetro (orden cronológico). */
        float ultimoOdoEv = -1.0f;
        float kwhAcumulados = 0.0f;
        float kmAcumulados = 0.0f;
        for (String reg : this.registros) {
            if (!reg.startsWith("E;")) {
                continue;
            }
            String[] partes = reg.split(";");
            if (partes.length < 6) {
                continue;
            }
            try {
                float kwh = Float.parseFloat(partes[2]);
                float odo = Float.parseFloat(partes[4]);
                if (ultimoOdoEv >= 0.0f && odo > ultimoOdoEv) {
                    kwhAcumulados += kwh;
                    kmAcumulados += odo - ultimoOdoEv;
                }
                ultimoOdoEv = odo;
            } catch (NumberFormatException unused2) {
            }
        }
        String resumenTxt;
        if (this.esEv) {
            String consumo = kmAcumulados > 0.0f && kwhAcumulados > 0.0f ? String.format(this.es, "%.1f kWh/100 km", Float.valueOf((kwhAcumulados / kmAcumulados) * 100.0f)) : "añade al menos 2 cargas con odómetro";
            resumenTxt = String.format(this.es, "Este mes: %.2f €   ·   Total registrado: %.2f €\nConsumo medio: %s", Double.valueOf(costeMesEv), Double.valueOf(costeTotalEv), consumo);
            if (numComb > 0) {
                resumenTxt = resumenTxt + String.format(this.es, "\nHistórico de combustible: %d repostajes · %.2f €", Integer.valueOf(numComb), Double.valueOf(costeTotalComb));
            }
        } else {
            float consumoL = Tema.consumoMedioLitros100(this);
            String consumo = consumoL > 0.0f ? String.format(this.es, "%.1f L/100 km", Float.valueOf(consumoL)) : "añade al menos 2 repostajes con odómetro";
            resumenTxt = String.format(this.es, "Este mes: %.2f €   ·   Total registrado: %.2f €\nConsumo medio: %s", Double.valueOf(costeMesComb), Double.valueOf(costeTotalComb), consumo);
            if (numEv > 0) {
                resumenTxt = resumenTxt + String.format(this.es, "\nHistórico de cargas EV: %d", Integer.valueOf(numEv));
            }
        }
        this.resumen.setText(resumenTxt);
        this.lista.setAdapter((ListAdapter) new ArrayAdapter(this, android.R.layout.simple_list_item_1, lineas));
    }
}
