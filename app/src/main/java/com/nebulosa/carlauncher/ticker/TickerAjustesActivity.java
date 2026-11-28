package com.nebulosa.carlauncher.ticker;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import com.nebulosa.carlauncher.ticker.core.Mensaje;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Ajustes del ticker dentro de Nebulosa: código de emparejamiento, búsqueda del móvil en la
 * Wi-Fi, pausa y los últimos avisos recibidos.
 */
public class TickerAjustesActivity extends Activity {

    private static final int FONDO = 0xFF0E1620;
    private static final int TARJETA = 0xFF141C28;
    private static final int TEXTO = 0xFFF2F5F8;
    private static final int SUAVE = 0xFF9FB0C4;
    private static final int ACENTO = 0xFF4FC3F7;

    private TickerReceptor receptor;

    private TextView estado;
    private EditText codigo;
    private EditText ip;
    private Switch activo;
    private Switch pausa;
    private TextView historial;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        receptor = TickerReceptor.get(this);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(FONDO);
        scroll.setFillViewport(true);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        col.setPadding(pad, pad, pad, dp(26));
        scroll.addView(col, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView titulo = new TextView(this);
        titulo.setText("Avisos del móvil");
        titulo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f);
        titulo.setTextColor(TEXTO);
        titulo.setTypeface(null, 1);
        col.addView(titulo);

        TextView intro = new TextView(this);
        intro.setText("Las notificaciones del móvil aparecen en una barra arriba de Nebulosa. "
                + "El móvil hace de emisor por Wi-Fi: pon en los dos sitios el mismo código de 16 caracteres.");
        intro.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        intro.setTextColor(SUAVE);
        intro.setPadding(0, dp(4), 0, dp(12));
        col.addView(intro);

        estado = new TextView(this);
        estado.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        estado.setTextColor(ACENTO);
        estado.setPadding(dp(12), dp(10), dp(12), dp(10));
        estado.setBackground(tarjeta(0xFF0B1220, 0x334FC3F7));
        col.addView(estado);

        // ---- activar / pausar
        activo = new Switch(this);
        activo.setText("Recibir avisos en Nebulosa");
        activo.setTextColor(TEXTO);
        activo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        activo.setPadding(0, dp(14), 0, dp(2));
        activo.setChecked(receptor.activo());
        activo.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                receptor.activo(isChecked);
                pintarEstado();
            }
        });
        col.addView(activo);

        pausa = new Switch(this);
        pausa.setText("Pausa (sigue conectado pero no muestra nada)");
        pausa.setTextColor(TEXTO);
        pausa.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        pausa.setPadding(0, dp(8), 0, dp(10));
        pausa.setChecked(receptor.pausa());
        pausa.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                receptor.pausa(isChecked);
                pintarEstado();
            }
        });
        col.addView(pausa);

        // ---- código
        col.addView(etiqueta("Código de emparejamiento (el mismo que enseña el móvil)"));
        codigo = new EditText(this);
        codigo.setText(receptor.codigoFormateado());
        codigo.setHint("XXXX-XXXX-XXXX-XXXX");
        codigo.setTextColor(TEXTO);
        codigo.setHintTextColor(0xFF5C6B7E);
        codigo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        codigo.setTypeface(android.graphics.Typeface.MONOSPACE);
        codigo.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        codigo.setBackground(tarjeta(TARJETA, 0x223FC3F7));
        codigo.setPadding(dp(12), dp(10), dp(12), dp(10));
        col.addView(codigo);

        Button guardar = boton("Guardar código");
        guardar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (receptor.codigo(codigo.getText().toString())) {
                    codigo.setText(receptor.codigoFormateado());
                    Toast.makeText(TickerAjustesActivity.this, "Código guardado", Toast.LENGTH_SHORT).show();
                    receptor.buscarMovil(alBuscar);
                } else {
                    codigo.setError("Han de ser 16 caracteres (letras y números, sin O ni I)");
                }
                pintarEstado();
            }
        });
        col.addView(guardar);

        // ---- IP opcional + buscar
        col.addView(etiqueta("IP del móvil (opcional: si la dejas vacía, la busca sola)"));
        ip = new EditText(this);
        ip.setText(receptor.hostConfigurado());
        ip.setHint("192.168.1.50");
        ip.setTextColor(TEXTO);
        ip.setHintTextColor(0xFF5C6B7E);
        ip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        ip.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        ip.setBackground(tarjeta(TARJETA, 0x223FC3F7));
        ip.setPadding(dp(12), dp(10), dp(12), dp(10));
        col.addView(ip);

        Button buscar = boton("Buscar el móvil en esta Wi-Fi");
        buscar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String manual = ip.getText().toString().trim();
                receptor.host(manual);
                estado.setText("Buscando el móvil en la Wi-Fi…");
                receptor.buscarMovil(alBuscar);
            }
        });
        col.addView(buscar);

        TextView ayuda = new TextView(this);
        String miIp = TickerReceptor.ipPropia();
        ayuda.setText("Wi-Fi de Nebulosa: " + (miIp == null ? "sin conexión" : miIp)
                + " · puerto " + receptor.puerto()
                + "\nEl móvil tiene que estar en la misma Wi-Fi y con la app Ticker abierta.");
        ayuda.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        ayuda.setTextColor(SUAVE);
        ayuda.setPadding(0, dp(6), 0, dp(16));
        col.addView(ayuda);

        // ---- velocidad
        col.addView(etiqueta("Tiempo que se queda cada aviso en pantalla"));
        final TextView valorVelocidad = new TextView(this);
        valorVelocidad.setTextColor(ACENTO);
        valorVelocidad.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        valorVelocidad.setText(descripcionVelocidad(receptor.velocidad()));
        col.addView(valorVelocidad);

        SeekBar barra = new SeekBar(this);
        barra.setMax(4);
        barra.setProgress(Math.round((receptor.velocidad() - 30) / 40f));
        barra.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                receptor.velocidad(30 + progress * 40);
                valorVelocidad.setText(descripcionVelocidad(receptor.velocidad()));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        col.addView(barra);

        // ---- historial
        col.addView(etiqueta("Últimos avisos recibidos"));
        historial = new TextView(this);
        historial.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        historial.setTextColor(SUAVE);
        historial.setPadding(dp(12), dp(10), dp(12), dp(10));
        historial.setBackground(tarjeta(TARJETA, 0x1AFFFFFF));
        col.addView(historial);

        Button borrar = boton("Borrar historial");
        borrar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                receptor.vaciarHistorial();
                pintarHistorial();
            }
        });
        col.addView(borrar);

        Button volver = boton("Volver");
        volver.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        LinearLayout.LayoutParams lpVolver = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpVolver.topMargin = dp(14);
        volver.setLayoutParams(lpVolver);
        col.addView(volver);

        setContentView(scroll);
        pintarEstado();
        pintarHistorial();

        if (receptor.activo()) {
            receptor.iniciar();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        pintarEstado();
        pintarHistorial();
    }

    private final TickerReceptor.AlBuscar alBuscar = new TickerReceptor.AlBuscar() {
        @Override
        public void terminado(String host, String error) {
            if (host != null) {
                ip.setText(host);
                Toast.makeText(TickerAjustesActivity.this,
                        "Móvil encontrado en " + host, Toast.LENGTH_LONG).show();
            } else if (error != null) {
                Toast.makeText(TickerAjustesActivity.this, error, Toast.LENGTH_LONG).show();
            }
            pintarEstado();
        }
    };

    private void pintarEstado() {
        if (estado == null) {
            return;
        }
        estado.setText(receptor.estadoTexto());
        if (activo != null) {
            activo.setChecked(receptor.activo());
        }
        if (pausa != null) {
            pausa.setChecked(receptor.pausa());
        }
    }

    private void pintarHistorial() {
        if (historial == null) {
            return;
        }
        List<Mensaje> lista = receptor.historial();
        if (lista.isEmpty()) {
            historial.setText("Todavía no ha llegado ningún aviso.");
            return;
        }
        SimpleDateFormat formato = new SimpleDateFormat("dd/MM HH:mm", Locale.getDefault());
        StringBuilder sb = new StringBuilder();
        int tope = Math.min(12, lista.size());
        for (int i = 0; i < tope; i++) {
            Mensaje m = lista.get(i);
            if (sb.length() > 0) {
                sb.append("\n\n");
            }
            sb.append(formato.format(new Date(m.ts > 0 ? m.ts : System.currentTimeMillis())));
            sb.append("  ");
            sb.append(m.app == null || m.app.length() == 0 ? m.pkg : m.app);
            if (m.titulo != null && m.titulo.length() > 0) {
                sb.append("\n");
                sb.append(m.titulo);
            }
            if (m.texto != null && m.texto.length() > 0) {
                sb.append("\n");
                sb.append(m.texto);
            }
        }
        historial.setText(sb.toString());
    }

    private String descripcionVelocidad(int v) {
        if (v <= 50) {
            return "Rápido (cada aviso, poco rato)";
        }
        if (v <= 90) {
            return "Normal";
        }
        return "Despacio (se quedan más tiempo)";
    }

    private TextView etiqueta(String texto) {
        TextView t = new TextView(this);
        t.setText(texto);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        t.setTextColor(SUAVE);
        t.setPadding(0, dp(14), 0, dp(6));
        return t;
    }

    private Button boton(String texto) {
        Button b = new Button(this);
        b.setText(texto);
        b.setAllCaps(false);
        b.setTextColor(TEXTO);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        GradientDrawable fondo = tarjeta(TARJETA, 0x334FC3F7);
        b.setBackground(fondo);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        b.setLayoutParams(lp);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(10), dp(10), dp(10), dp(10));
        return b;
    }

    private GradientDrawable tarjeta(int color, int borde) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(14));
        d.setStroke(Math.max(1, dp(1)), borde);
        return d;
    }

    private int dp(int valor) {
        return Math.round(valor * getResources().getDisplayMetrics().density);
    }
}
