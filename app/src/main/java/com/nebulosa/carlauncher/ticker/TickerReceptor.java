package com.nebulosa.carlauncher.ticker;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import com.nebulosa.carlauncher.ticker.core.ClienteTicker;
import com.nebulosa.carlauncher.ticker.core.Cripto;
import com.nebulosa.carlauncher.ticker.core.Horario;
import com.nebulosa.carlauncher.ticker.core.Mensaje;
import com.nebulosa.carlauncher.ticker.core.MiniJson;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Lado Nebulosa del ticker: se conecta por Wi-Fi al móvil, se autentica con el código de
 * 16 caracteres y reparte los avisos a quien los quiera pintar (la barra).
 *
 * Es un único objeto para toda la app: la conexión se mantiene aunque cambies de pantalla.
 */
public final class TickerReceptor implements ClienteTicker.Oyente, ClienteTicker.Anfitrion {

    public static final int PUERTO_POR_DEFECTO = 48765;
    private static final String PREFS = "ticker_nav";
    private static final int MAX_HISTORIAL = 40;

    /** Quien quiera enterarse de los avisos y del estado de la conexión. */
    public interface Observador {
        void aviso(Mensaje mensaje);

        void estado(ClienteTicker.Estado estado, String detalle);
    }

    /** Aviso de fin de búsqueda del móvil en la red. */
    public interface AlBuscar {
        void terminado(String host, String error);
    }

    private static TickerReceptor instancia;

    public static synchronized TickerReceptor get(Context contexto) {
        if (instancia == null) {
            instancia = new TickerReceptor(contexto.getApplicationContext());
        }
        return instancia;
    }

    private final SharedPreferences prefs;
    private final Handler principal = new Handler(Looper.getMainLooper());
    private final List<Observador> observadores = new CopyOnWriteArrayList<Observador>();

    private ClienteTicker cliente;
    private volatile ClienteTicker.Estado estado = ClienteTicker.Estado.PARADO;
    private volatile String detalle = "";
    private volatile String hostDescubierto = "";
    private volatile long momentoDescubrimiento;
    private volatile boolean buscandoRed;

    private TickerReceptor(Context contexto) {
        this.prefs = contexto.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // ---------------------------------------------------------------- ajustes

    public boolean activo() {
        return prefs.getBoolean("activo", true);
    }

    public void activo(boolean valor) {
        prefs.edit().putBoolean("activo", valor).apply();
        if (valor) {
            iniciar();
        } else {
            parar();
        }
    }

    public boolean pausa() {
        return prefs.getBoolean("pausa", false);
    }

    public void pausa(boolean valor) {
        prefs.edit().putBoolean("pausa", valor).apply();
        avisarEstado(estado, valor ? "En pausa" : detalle);
    }

    /** Silencio nocturno (por si se deja el coche encendido en el garaje). */
    public boolean silencioActivo() {
        return prefs.getBoolean("silencio", false);
    }

    public void silencioActivo(boolean valor) {
        prefs.edit().putBoolean("silencio", valor).apply();
    }

    public int silencioDesde() {
        return prefs.getInt("silencio_desde", 23 * 60);
    }

    public void silencioDesde(int minutos) {
        prefs.edit().putInt("silencio_desde", minutos).apply();
    }

    public int silencioHasta() {
        return prefs.getInt("silencio_hasta", 7 * 60);
    }

    public void silencioHasta(int minutos) {
        prefs.edit().putInt("silencio_hasta", minutos).apply();
    }

    public boolean enSilencioAhora() {
        if (!silencioActivo()) {
            return false;
        }
        java.util.Calendar c = java.util.Calendar.getInstance();
        int ahora = c.get(java.util.Calendar.HOUR_OF_DAY) * 60 + c.get(java.util.Calendar.MINUTE);
        return Horario.enSilencio(true, silencioDesde(), silencioHasta(), ahora);
    }

    /** Código de emparejamiento tal y como lo escribe el usuario (16 caracteres, sin guiones). */
    public String codigo() {
        return prefs.getString("codigo", "");
    }

    public String codigoFormateado() {
        String c = Cripto.normalizar(codigo());
        return c == null ? "" : Cripto.formatear(c);
    }

    /** Guarda el código. Devuelve false si no son 16 caracteres válidos. */
    public boolean codigo(String texto) {
        String normalizado = Cripto.normalizar(texto);
        if (normalizado == null) {
            return false;
        }
        prefs.edit().putString("codigo", normalizado).apply();
        reconectar();
        return true;
    }

    /** IP guardada a mano (vacía = se busca sola en la Wi-Fi). */
    public String hostConfigurado() {
        return prefs.getString("host", "");
    }

    public void host(String valor) {
        prefs.edit().putString("host", valor == null ? "" : valor.trim()).apply();
        reconectar();
    }

    public int puerto() {
        return prefs.getInt("puerto", PUERTO_POR_DEFECTO);
    }

    public void puerto(int valor) {
        prefs.edit().putInt("puerto", valor).apply();
        reconectar();
    }

    /** Velocidad de la barra, en dp por segundo (solo afecta al desplazamiento del texto). */
    public int velocidad() {
        return prefs.getInt("velocidad", 90);
    }

    public void velocidad(int valor) {
        prefs.edit().putInt("velocidad", Math.max(30, Math.min(240, valor))).apply();
    }

    public ClienteTicker.Estado estado() {
        return estado;
    }

    public String detalle() {
        return detalle;
    }

    public String estadoTexto() {
        if (pausa()) {
            return "En pausa";
        }
        switch (estado) {
            case CONECTADO:
                return "Conectado con " + (detalle.length() > 0 ? detalle : "el móvil");
            case CONECTANDO:
                return "Conectando con " + detalle + "…";
            case BUSCANDO:
                return "Buscando el móvil en la Wi-Fi…";
            case CODIGO_INCORRECTO:
                return "El código no coincide con el del móvil";
            case ERROR:
                return "Sin conexión: " + detalle;
            case PARADO:
            default:
                if (codigo().length() == 0) {
                    return "Falta el código del móvil";
                }
                return activo() ? "Parado" : "Desactivado";
        }
    }

    // ---------------------------------------------------------------- arranque

    public synchronized void iniciar() {
        if (!activo()) {
            avisarEstado(ClienteTicker.Estado.PARADO, "Desactivado");
            return;
        }
        if (Cripto.normalizar(codigo()) == null) {
            avisarEstado(ClienteTicker.Estado.PARADO, "Falta el código del móvil");
            return;
        }
        if (cliente != null) {
            return;
        }
        cliente = new ClienteTicker(this, puerto(), Cripto.normalizar(codigo()), "Nebulosa", this);
        cliente.iniciar();
    }

    public synchronized void parar() {
        if (cliente != null) {
            cliente.parar();
            cliente = null;
        }
        avisarEstado(ClienteTicker.Estado.PARADO, "");
    }

    /** Reinicia la conexión (al cambiar código, IP o puerto). */
    public synchronized void reconectar() {
        parar();
        if (activo() && Cripto.normalizar(codigo()) != null) {
            iniciar();
        }
    }

    // ---------------------------------------------------------------- avisos

    public void registrar(Observador observador) {
        if (observador != null && !observadores.contains(observador)) {
            observadores.add(observador);
        }
    }

    public void quitar(Observador observador) {
        observadores.remove(observador);
    }

    @Override
    public void estado(ClienteTicker.Estado nuevo, String textoDetalle) {
        avisarEstado(nuevo, textoDetalle);
    }

    @Override
    public void mensaje(final Mensaje mensaje) {
        if (mensaje == null) {
            return;
        }
        if (pausa() || enSilencioAhora()) {
            return;
        }
        guardarEnHistorial(mensaje);
        principal.post(new Runnable() {
            @Override
            public void run() {
                for (Observador o : observadores) {
                    try {
                        o.aviso(mensaje);
                    } catch (RuntimeException ignorado) {
                        // un observador roto no debe tumbar el resto
                    }
                }
            }
        });
    }

    private void avisarEstado(final ClienteTicker.Estado nuevo, final String textoDetalle) {
        estado = nuevo;
        detalle = textoDetalle == null ? "" : textoDetalle;
        principal.post(new Runnable() {
            @Override
            public void run() {
                for (Observador o : observadores) {
                    try {
                        o.estado(nuevo, detalle);
                    } catch (RuntimeException ignorado) {
                        // nada
                    }
                }
            }
        });
    }

    // ------------------------------------------------------- buscar el móvil

    /**
     * Recorre la Wi-Fi buscando el puerto del ticker y, si lo encuentra, guarda esa IP.
     * No hace falta saber la IP del móvil: basta con el código.
     */
    public void buscarMovil(final AlBuscar aviso) {
        if (buscandoRed) {
            if (aviso != null) {
                aviso.terminado("", "Ya se está buscando");
            }
            return;
        }
        buscandoRed = true;
        new Thread(new Runnable() {
            @Override
            public void run() {
                String encontrado;
                String error = null;
                try {
                    encontrado = escanearRed();
                } catch (RuntimeException e) {
                    encontrado = null;
                    error = e.getClass().getSimpleName();
                } finally {
                    buscandoRed = false;
                }
                final String host = encontrado;
                final String fallo = error != null ? error
                        : (encontrado == null ? "No he encontrado ningún móvil con la app Ticker abierta en esta Wi-Fi" : null);
                if (host != null) {
                    hostDescubierto = host;
                    momentoDescubrimiento = System.currentTimeMillis();
                    prefs.edit().putString("host", host).apply();
                    reconectar();
                }
                if (aviso != null) {
                    principal.post(new Runnable() {
                        @Override
                        public void run() {
                            aviso.terminado(host, fallo);
                        }
                    });
                }
            }
        }, "ticker-buscar").start();
    }

    @Override
    public String host() {
        String configurado = prefs.getString("host", "");
        if (configurado != null && configurado.length() > 0) {
            return configurado;
        }
        long ahora = System.currentTimeMillis();
        if (hostDescubierto.length() > 0 && ahora - momentoDescubrimiento < 120000L) {
            return hostDescubierto;
        }
        String encontrado = escanearRed();
        if (encontrado != null) {
            hostDescubierto = encontrado;
            momentoDescubrimiento = ahora;
            return encontrado;
        }
        return null;
    }

    /** IP local de la Wi-Fi (null si no hay red). */
    public static String ipPropia() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces != null && interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();
                if (!ni.isUp() || ni.isLoopback()) {
                    continue;
                }
                Enumeration<InetAddress> direcciones = ni.getInetAddresses();
                while (direcciones.hasMoreElements()) {
                    InetAddress dir = direcciones.nextElement();
                    if (dir instanceof Inet4Address && !dir.isLoopbackAddress() && !dir.isLinkLocalAddress()) {
                        return dir.getHostAddress();
                    }
                }
            }
        } catch (Exception ignorado) {
            // sin red
        }
        return null;
    }

    private String escanearRed() {
        String propia = ipPropia();
        if (propia == null) {
            return null;
        }
        int corte = propia.lastIndexOf('.');
        if (corte < 0) {
            return null;
        }
        final String base = propia.substring(0, corte + 1);
        final int puerto = puerto();
        final AtomicReference<String> encontrado = new AtomicReference<String>();
        ExecutorService pool = Executors.newFixedThreadPool(32);
        try {
            for (int i = 1; i <= 254; i++) {
                final String candidata = base + i;
                if (candidata.equals(propia)) {
                    continue;
                }
                pool.execute(new Runnable() {
                    @Override
                    public void run() {
                        if (encontrado.get() != null) {
                            return;
                        }
                        Socket s = new Socket();
                        try {
                            s.connect(new InetSocketAddress(candidata, puerto), 400);
                            encontrado.compareAndSet(null, candidata);
                        } catch (Exception ignorada) {
                            // ese equipo no tiene el ticker
                        } finally {
                            try {
                                s.close();
                            } catch (Exception ignorada) {
                                // nada
                            }
                        }
                    }
                });
            }
            pool.shutdown();
            try {
                pool.awaitTermination(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        } finally {
            pool.shutdownNow();
        }
        return encontrado.get();
    }

    // ------------------------------------------------------------- historial

    public void guardarEnHistorial(Mensaje m) {
        List<String> lineas = historialLineas();
        lineas.add(0, MiniJson.escribir(m.aMapa()));
        while (lineas.size() > MAX_HISTORIAL) {
            lineas.remove(lineas.size() - 1);
        }
        StringBuilder sb = new StringBuilder();
        for (String l : lineas) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(l);
        }
        prefs.edit().putString("historial", sb.toString()).apply();
    }

    public List<Mensaje> historial() {
        List<Mensaje> lista = new ArrayList<Mensaje>();
        for (String l : historialLineas()) {
            try {
                lista.add(Mensaje.deMapa(MiniJson.leer(l)));
            } catch (IllegalArgumentException ignorado) {
                // línea dañada
            }
        }
        return lista;
    }

    public void vaciarHistorial() {
        prefs.edit().remove("historial").apply();
    }

    private List<String> historialLineas() {
        List<String> lista = new ArrayList<String>();
        String todo = prefs.getString("historial", "");
        if (todo != null && todo.length() > 0) {
            Collections.addAll(lista, todo.split("\n"));
        }
        return lista;
    }
}
