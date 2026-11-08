package com.nebulosa.ticker;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.app.TimePickerDialog;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import com.nebulosa.ticker.core.Cripto;
import com.nebulosa.ticker.core.Horario;
import com.nebulosa.ticker.core.Mensaje;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Pantalla única de ajustes. La interfaz se construye por código para no depender de recursos XML. */
public class MainActivity extends Activity {
    private interface EnteroFijado {
        void fijar(int valor);
    }

    private Ajustes aj;
    private LinearLayout col;
    private final Handler hilo = new Handler(Looper.getMainLooper());
    private TextView tvNotif;
    private TextView tvOverlay;
    private TextView tvBateria;
    private TextView tvServidor;
    private TextView tvCodigo;
    private TextView tvIps;
    private Button btApps;
    private Button btDesde;
    private Button btHasta;
    private TickerOverlay overlayPrueba;

    private final Runnable refresco = new Runnable() {
        @Override
        public void run() {
            actualizarEstado();
            hilo.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        aj = new Ajustes(this);
        ScrollView sv = new ScrollView(this);
        col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        int p = dp(16);
        col.setPadding(p, p, p, p);
        sv.addView(col);
        setContentView(sv);
        construir();
    }

    @Override
    protected void onResume() {
        super.onResume();
        hilo.removeCallbacks(refresco);
        hilo.post(refresco);
    }

    @Override
    protected void onPause() {
        hilo.removeCallbacks(refresco);
        super.onPause();
    }

    // ---------------------------------------------------------- construcción

    private void construir() {
        titulo("Permisos");
        tvNotif = fila("Acceso a notificaciones", "Abrir", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
            }
        });
        tvOverlay = fila("Mostrar sobre otras apps", "Abrir", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
            }
        });
        tvBateria = fila("Sin límites de batería", "Abrir", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            }
        });
        texto("En móviles Xiaomi/MIUI activa además «Inicio automático» y pon el ahorro de batería de esta app "
                + "en «Sin restricciones»; si no, el sistema puede cerrar el servicio.");

        titulo("General");
        interruptor("Ticker activo", aj.activo(), new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton c, boolean v) {
                aj.activo(v);
            }
        });
        interruptor("Pausar (también desde los ajustes rápidos)", aj.pausa(), new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton c, boolean v) {
                aj.pausa(v);
            }
        });
        btApps = boton("", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                elegirApps();
            }
        });

        titulo("Apariencia");
        final RadioGroup estilos = new RadioGroup(this);
        estilos.setOrientation(RadioGroup.VERTICAL);
        EstiloTicker[] todos = EstiloTicker.values();
        for (int i = 0; i < todos.length; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setText(todos[i].nombre);
            rb.setId(1000 + i);
            estilos.addView(rb);
        }
        estilos.check(1000 + aj.estilo());
        estilos.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup g, int id) {
                aj.estilo(id - 1000);
            }
        });
        col.addView(estilos);

        final RadioGroup pos = new RadioGroup(this);
        pos.setOrientation(RadioGroup.HORIZONTAL);
        RadioButton arriba = new RadioButton(this);
        arriba.setText("Arriba");
        arriba.setId(2000);
        RadioButton abajo = new RadioButton(this);
        abajo.setText("Abajo");
        abajo.setId(2001);
        pos.addView(arriba);
        pos.addView(abajo);
        pos.check(2000 + aj.posicion());
        pos.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup g, int id) {
                aj.posicion(id - 2000);
            }
        });
        col.addView(pos);

        deslizador("Velocidad", 40, 400, aj.velocidad(), " dp/s", new EnteroFijado() {
            @Override
            public void fijar(int v) {
                aj.velocidad(v);
            }
        });
        deslizador("Distancia al borde", 0, 200, aj.margen(), " dp", new EnteroFijado() {
            @Override
            public void fijar(int v) {
                aj.margen(v);
            }
        });
        deslizador("Alto de la barra", 36, 96, aj.alto(), " dp", new EnteroFijado() {
            @Override
            public void fijar(int v) {
                aj.alto(v);
            }
        });
        deslizador("Tamaño de letra", 12, 28, aj.tamTexto(), " sp", new EnteroFijado() {
            @Override
            public void fijar(int v) {
                aj.tamTexto(v);
            }
        });
        deslizador("Opacidad del fondo", 30, 100, aj.opacidad(), " %", new EnteroFijado() {
            @Override
            public void fijar(int v) {
                aj.opacidad(v);
            }
        });
        boton("Probar", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                probar();
            }
        });

        titulo("Comportamiento");
        interruptor("Tocar el aviso abre la notificación", aj.tocable(), new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton c, boolean v) {
                aj.tocable(v);
            }
        });
        interruptor("Respetar «No molestar»", aj.respetarNoMolestar(), new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton c, boolean v) {
                aj.respetarNoMolestar(v);
            }
        });
        interruptor("Silenciar en una franja horaria", aj.silencioActivo(), new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton c, boolean v) {
                aj.silencioActivo(v);
            }
        });
        LinearLayout franja = new LinearLayout(this);
        franja.setOrientation(LinearLayout.HORIZONTAL);
        btDesde = new Button(this);
        btHasta = new Button(this);
        btDesde.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                elegirHora(true);
            }
        });
        btHasta.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                elegirHora(false);
            }
        });
        franja.addView(btDesde, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        franja.addView(btHasta, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(franja);

        titulo("Privacidad");
        interruptor("Ocultar códigos de verificación", aj.ocultarCodigos(), new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton c, boolean v) {
                aj.ocultarCodigos(v);
            }
        });
        interruptor("Modo privado: solo «Mensaje nuevo»", aj.modoPrivado(), new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton c, boolean v) {
                aj.modoPrivado(v);
            }
        });
        boton("Ver historial", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                verHistorial();
            }
        });
        boton("Borrar historial", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new HistorialStore(MainActivity.this).vaciar();
                Toast.makeText(MainActivity.this, "Historial borrado", Toast.LENGTH_SHORT).show();
            }
        });

        titulo("Nebulosa (el coche)");
        interruptor("Reenviar los avisos a Nebulosa", aj.reenviar(), new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton c, boolean v) {
                aj.reenviar(v);
                TickerListener.reiniciarServidor();
            }
        });
        tvServidor = texto("");
        texto("Código de emparejamiento. Escríbelo en Nebulosa (Ajustes → Notificaciones):");
        tvCodigo = texto("");
        tvCodigo.setTextSize(22f);
        tvCodigo.setTextIsSelectable(true);
        boton("Copiar código", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText("Código", Cripto.formatear(aj.codigo())));
                    Toast.makeText(MainActivity.this, "Código copiado", Toast.LENGTH_SHORT).show();
                }
            }
        });
        boton("Generar código nuevo", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("¿Generar un código nuevo?")
                        .setMessage("Nebulosa dejará de conectarse hasta que escribas el código nuevo.")
                        .setPositiveButton("Generar", new android.content.DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(android.content.DialogInterface d, int w) {
                                aj.regenerarCodigo();
                                TickerListener.reiniciarServidor();
                                actualizarEstado();
                            }
                        })
                        .setNegativeButton("Cancelar", null)
                        .show();
            }
        });
        texto("Direcciones de este móvil (si compartes internet por Wi-Fi, usa la de la red del punto de acceso):");
        tvIps = texto("");
        texto("Nebulosa se conecta sola a la puerta de enlace del Wi-Fi, que es este móvil cuando le compartes "
                + "internet. El enlace no usa Bluetooth ni servidores externos.");
    }

    // ---------------------------------------------------------------- estado

    private void actualizarEstado() {
        boolean notif = notificacionesActivas();
        boolean dibujar = Settings.canDrawOverlays(this);
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        boolean bateria = pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());
        tvNotif.setText(marca(notif) + " Acceso a notificaciones");
        tvOverlay.setText(marca(dibujar) + " Mostrar sobre otras apps");
        tvBateria.setText(marca(bateria) + " Sin límites de batería");
        btApps.setText("Elegir apps (" + aj.apps().size() + ")");
        btDesde.setText("Desde " + Horario.formato(aj.silencioDesde()));
        btHasta.setText("Hasta " + Horario.formato(aj.silencioHasta()));
        tvCodigo.setText(Cripto.formatear(aj.codigo()));
        tvIps.setText(direcciones());
        if (!notif) {
            tvServidor.setText("Servicio inactivo: concede el acceso a notificaciones.");
        } else {
            tvServidor.setText(TickerListener.estadoServidor + (TickerListener.clienteConectado
                    ? " · " + TickerListener.clienteNombre + " conectada"
                    : " · esperando a Nebulosa"));
        }
    }

    private boolean notificacionesActivas() {
        String plano = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        return plano != null && plano.contains(getPackageName());
    }

    private static String marca(boolean ok) {
        return ok ? "✓" : "✗";
    }

    private String direcciones() {
        StringBuilder sb = new StringBuilder();
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback()) {
                    continue;
                }
                for (InetAddress a : Collections.list(ni.getInetAddresses())) {
                    if (a instanceof Inet4Address && !a.isLoopbackAddress()) {
                        if (sb.length() > 0) {
                            sb.append('\n');
                        }
                        sb.append(a.getHostAddress()).append("  (").append(ni.getName()).append(")");
                    }
                }
            }
        } catch (SocketException e) {
            // se muestra el texto por defecto
        }
        return sb.length() == 0 ? "Sin red" : sb.toString();
    }

    // --------------------------------------------------------------- acciones

    private void probar() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Primero da permiso para mostrar sobre otras apps", Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
            return;
        }
        if (overlayPrueba == null) {
            overlayPrueba = new TickerOverlay(this, aj);
        }
        Mensaje m = new Mensaje();
        long ahora = System.currentTimeMillis();
        m.id = "prueba" + ahora;
        m.ts = ahora;
        m.app = "WhatsApp";
        m.pkg = "com.whatsapp";
        m.titulo = "Ana García";
        m.texto = "¿A qué hora llegas? Te he guardado sitio en la mesa de la ventana, no tardes.";
        overlayPrueba.encolar(m, null);
        if (TickerListener.enviarPrueba(m)) {
            Toast.makeText(this, "Enviado también a Nebulosa", Toast.LENGTH_SHORT).show();
        }
    }

    private void elegirHora(final boolean desde) {
        int actual = desde ? aj.silencioDesde() : aj.silencioHasta();
        new TimePickerDialog(this, new TimePickerDialog.OnTimeSetListener() {
            @Override
            public void onTimeSet(android.widget.TimePicker vista, int hora, int minuto) {
                int min = hora * 60 + minuto;
                if (desde) {
                    aj.silencioDesde(min);
                } else {
                    aj.silencioHasta(min);
                }
                actualizarEstado();
            }
        }, actual / 60, actual % 60, true).show();
    }

    private static final class AppItem {
        final String paquete;
        final String nombre;

        AppItem(String paquete, String nombre) {
            this.paquete = paquete;
            this.nombre = nombre;
        }
    }

    private void elegirApps() {
        PackageManager pm = getPackageManager();
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> lista = pm.queryIntentActivities(i, 0);
        Set<String> vistos = new HashSet<String>();
        final List<AppItem> apps = new ArrayList<AppItem>();
        for (ResolveInfo ri : lista) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName()) || !vistos.add(pkg)) {
                continue;
            }
            apps.add(new AppItem(pkg, String.valueOf(ri.loadLabel(pm))));
        }
        Collections.sort(apps, new Comparator<AppItem>() {
            @Override
            public int compare(AppItem a, AppItem b) {
                return a.nombre.compareToIgnoreCase(b.nombre);
            }
        });
        final Set<String> seleccion = aj.apps();
        String[] nombres = new String[apps.size()];
        boolean[] marcadas = new boolean[apps.size()];
        for (int k = 0; k < apps.size(); k++) {
            nombres[k] = apps.get(k).nombre;
            marcadas[k] = seleccion.contains(apps.get(k).paquete);
        }
        new AlertDialog.Builder(this)
                .setTitle("Apps que se muestran")
                .setMultiChoiceItems(nombres, marcadas, new android.content.DialogInterface.OnMultiChoiceClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int which, boolean marcada) {
                        String pkg = apps.get(which).paquete;
                        if (marcada) {
                            seleccion.add(pkg);
                        } else {
                            seleccion.remove(pkg);
                        }
                    }
                })
                .setPositiveButton("Guardar", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        aj.apps(seleccion);
                        actualizarEstado();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void verHistorial() {
        List<Mensaje> lista = new HistorialStore(this).listar();
        StringBuilder sb = new StringBuilder();
        SimpleDateFormat f = new SimpleDateFormat("dd/MM HH:mm", Locale.getDefault());
        for (Mensaje m : lista) {
            sb.append(f.format(new Date(m.ts))).append("  ").append(m.app).append(" · ").append(m.titulo);
            if (m.texto.length() > 0) {
                sb.append(": ").append(m.texto);
            }
            sb.append("\n\n");
        }
        new AlertDialog.Builder(this)
                .setTitle("Historial")
                .setMessage(lista.isEmpty() ? "Todavía no ha pasado ningún aviso." : sb.toString())
                .setPositiveButton("Cerrar", null)
                .show();
    }

    // ---------------------------------------------------------------- ayudas

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void titulo(String t) {
        TextView tv = new TextView(this);
        tv.setText(t);
        tv.setTextSize(18f);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setPadding(0, dp(20), 0, dp(6));
        col.addView(tv);
    }

    private TextView texto(String t) {
        TextView tv = new TextView(this);
        tv.setText(t);
        tv.setTextSize(14f);
        tv.setPadding(0, dp(4), 0, dp(4));
        col.addView(tv);
        return tv;
    }

    private Button boton(String t, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(t);
        b.setOnClickListener(l);
        col.addView(b);
        return b;
    }

    private TextView fila(String t, String textoBoton, View.OnClickListener l) {
        LinearLayout fila = new LinearLayout(this);
        fila.setOrientation(LinearLayout.HORIZONTAL);
        TextView tv = new TextView(this);
        tv.setText(t);
        tv.setTextSize(15f);
        fila.addView(tv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Button b = new Button(this);
        b.setText(textoBoton);
        b.setOnClickListener(l);
        fila.addView(b);
        col.addView(fila);
        return tv;
    }

    private void interruptor(String t, boolean valor, CompoundButton.OnCheckedChangeListener l) {
        Switch s = new Switch(this);
        s.setText(t);
        s.setChecked(valor);
        s.setPadding(0, dp(8), 0, dp(8));
        s.setOnCheckedChangeListener(l);
        col.addView(s);
    }

    private void deslizador(final String titulo, final int min, int max, int valor, final String unidad,
                            final EnteroFijado fijar) {
        final TextView etiqueta = texto(titulo + ": " + valor + unidad);
        SeekBar sb = new SeekBar(this);
        sb.setMax(max - min);
        sb.setProgress(Math.max(0, Math.min(max - min, valor - min)));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int progreso, boolean usuario) {
                etiqueta.setText(titulo + ": " + (progreso + min) + unidad);
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
                fijar.fijar(s.getProgress() + min);
            }
        });
        col.addView(sb);
    }
}
