package com.nebulosa.ticker.core;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Servidor TCP del móvil. Admite un único cliente (Nebulosa) a la vez.
 * Protocolo: hello → auth → ready → (n | p)*. Todo cifrado, ver {@link Cripto}.
 */
public final class ServidorTicker {
    public static final int PUERTO_POR_DEFECTO = 48765;
    private static final int MAX_PENDIENTES = 20;
    private static final long CADUCIDAD_PENDIENTES_MS = 5 * 60 * 1000L;
    private static final long LATIDO_MS = 10_000L;
    private static final long SILENCIO_MAX_MS = 30_000L;
    private static final int FALLOS_MAX = 5;
    private static final long VENTANA_FALLOS_MS = 60_000L;
    private static final long BLOQUEO_MS = 30_000L;

    public interface Oyente {
        void estado(String texto);

        void cliente(boolean conectado, String detalle);
    }

    private final int puerto;
    private final Oyente oyente;
    private final String nombreDispositivo;
    private final Object cerrojo = new Object();
    private final ArrayDeque<Mensaje> pendientes = new ArrayDeque<Mensaje>();
    private final List<Long> fallos = new ArrayList<Long>();
    private final SecureRandom azar = new SecureRandom();

    private volatile String codigo;
    private volatile boolean activo;
    private volatile long bloqueadoHasta;
    private ServerSocket servidor;
    private Sesion actual;
    private long seq;

    public ServidorTicker(int puerto, String codigoNormalizado, String nombreDispositivo, Oyente oyente) {
        this.puerto = puerto;
        this.codigo = codigoNormalizado;
        this.nombreDispositivo = nombreDispositivo == null ? "movil" : nombreDispositivo;
        this.oyente = oyente;
    }

    public void iniciar() throws IOException {
        synchronized (cerrojo) {
            if (activo) {
                return;
            }
            ServerSocket s = new ServerSocket();
            s.setReuseAddress(true);
            s.bind(new InetSocketAddress(puerto), 4);
            servidor = s;
            activo = true;
        }
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                aceptar();
            }
        }, "ticker-servidor");
        t.setDaemon(true);
        t.start();
        avisar("Escuchando en el puerto " + puerto);
    }

    public void parar() {
        Sesion s;
        ServerSocket srv;
        synchronized (cerrojo) {
            activo = false;
            s = actual;
            actual = null;
            srv = servidor;
            servidor = null;
        }
        if (srv != null) {
            try {
                srv.close();
            } catch (IOException ignorado) {
                // nada
            }
        }
        if (s != null) {
            s.cerrar();
        }
        avisar("Detenido");
    }

    public void cambiarCodigo(String codigoNormalizado) {
        this.codigo = codigoNormalizado;
        Sesion s;
        synchronized (cerrojo) {
            s = actual;
        }
        if (s != null) {
            s.cerrar();
        }
    }

    public boolean hayCliente() {
        synchronized (cerrojo) {
            return actual != null && actual.vivo;
        }
    }

    /** Envía el mensaje a Nebulosa. Si no hay conexión lo guarda un rato y lo entrega al reconectar. */
    public void publicar(Mensaje original) {
        Mensaje m = original.copia();
        Sesion s;
        synchronized (cerrojo) {
            m.seq = ++seq;
            s = actual;
        }
        if (s != null && s.vivo) {
            try {
                s.enviar(m.aMapa());
                return;
            } catch (IOException e) {
                s.cerrar();
            } catch (GeneralSecurityException e) {
                s.cerrar();
            }
        }
        guardar(m);
    }

    private void guardar(Mensaje m) {
        synchronized (cerrojo) {
            while (pendientes.size() >= MAX_PENDIENTES) {
                pendientes.pollFirst();
            }
            pendientes.addLast(m);
        }
    }

    private void aceptar() {
        while (activo) {
            ServerSocket srv;
            synchronized (cerrojo) {
                srv = servidor;
            }
            if (srv == null) {
                return;
            }
            try {
                final Socket s = srv.accept();
                Thread t = new Thread(new Runnable() {
                    @Override
                    public void run() {
                        atender(s);
                    }
                }, "ticker-sesion");
                t.setDaemon(true);
                t.start();
            } catch (IOException e) {
                if (activo) {
                    avisar("Error aceptando conexiones: " + e.getMessage());
                    try {
                        Thread.sleep(500);
                    } catch (InterruptedException ie) {
                        return;
                    }
                }
            }
        }
    }

    private void atender(Socket s) {
        Sesion sesion = null;
        try {
            if (System.currentTimeMillis() < bloqueadoHasta) {
                s.close();
                return;
            }
            s.setTcpNoDelay(true);
            s.setSoTimeout(5000);
            Cripto cripto = new Cripto(codigo);
            Canal canal = new Canal(s, cripto);
            String sid = aleatorioHex(16);
            Map<String, Object> hello = new LinkedHashMap<String, Object>();
            hello.put("t", "hello");
            hello.put("v", 1L);
            hello.put("sid", sid);
            hello.put("dev", nombreDispositivo);
            canal.enviar(hello);

            Map<String, Object> auth;
            try {
                auth = canal.leer();
            } catch (GeneralSecurityException e) {
                registrarFallo();
                canal.cerrar();
                return;
            }
            if (!"auth".equals(MiniJson.texto(auth, "t", "")) || !sid.equals(MiniJson.texto(auth, "sid", ""))) {
                registrarFallo();
                canal.cerrar();
                return;
            }
            String quien = MiniJson.texto(auth, "app", "cliente");

            sesion = new Sesion(canal);
            Sesion anterior;
            synchronized (cerrojo) {
                anterior = actual;
                actual = sesion;
            }
            if (anterior != null) {
                anterior.cerrar();
            }
            Map<String, Object> ready = new LinkedHashMap<String, Object>();
            ready.put("t", "ready");
            ready.put("v", 1L);
            sesion.enviar(ready);
            vaciarPendientes(sesion);
            avisarCliente(true, quien);

            s.setSoTimeout(2000);
            while (sesion.vivo && activo) {
                try {
                    Map<String, Object> r = canal.leer();
                    sesion.ultimoRx = System.currentTimeMillis();
                    if ("bye".equals(MiniJson.texto(r, "t", ""))) {
                        break;
                    }
                } catch (SocketTimeoutException esperado) {
                    // sin datos: toca latido o comprobar silencio
                }
                long ahora = System.currentTimeMillis();
                if (ahora - sesion.ultimoTx >= LATIDO_MS) {
                    Map<String, Object> p = new LinkedHashMap<String, Object>();
                    p.put("t", "p");
                    sesion.enviar(p);
                }
                if (ahora - sesion.ultimoRx > SILENCIO_MAX_MS) {
                    break;
                }
            }
        } catch (IOException e) {
            // cierre normal o caída: se limpia abajo
        } catch (GeneralSecurityException e) {
            // trama corrupta tras autenticar: se cierra
        } finally {
            boolean eraLaActual = false;
            if (sesion != null) {
                sesion.cerrar();
                synchronized (cerrojo) {
                    if (actual == sesion) {
                        actual = null;
                        eraLaActual = true;
                    }
                }
            } else {
                try {
                    s.close();
                } catch (IOException ignorado) {
                    // nada
                }
            }
            if (eraLaActual) {
                avisarCliente(false, "desconectado");
            }
        }
    }

    private void vaciarPendientes(Sesion sesion) throws IOException, GeneralSecurityException {
        List<Mensaje> lote = new ArrayList<Mensaje>();
        long ahora = System.currentTimeMillis();
        synchronized (cerrojo) {
            while (!pendientes.isEmpty()) {
                Mensaje m = pendientes.pollFirst();
                if (ahora - m.ts <= CADUCIDAD_PENDIENTES_MS) {
                    lote.add(m);
                }
            }
        }
        for (Mensaje m : lote) {
            m.tarde = true;
            sesion.enviar(m.aMapa());
        }
    }

    private void registrarFallo() {
        long ahora = System.currentTimeMillis();
        synchronized (fallos) {
            fallos.add(ahora);
            while (!fallos.isEmpty() && ahora - fallos.get(0) > VENTANA_FALLOS_MS) {
                fallos.remove(0);
            }
            if (fallos.size() >= FALLOS_MAX) {
                bloqueadoHasta = ahora + BLOQUEO_MS;
                fallos.clear();
                avisar("Demasiados intentos con código incorrecto: pausa de 30 s");
            }
        }
    }

    private String aleatorioHex(int bytes) {
        byte[] b = new byte[bytes];
        azar.nextBytes(b);
        StringBuilder sb = new StringBuilder();
        for (byte x : b) {
            sb.append(String.format("%02x", x & 0xff));
        }
        return sb.toString();
    }

    private void avisar(String texto) {
        if (oyente != null) {
            oyente.estado(texto);
        }
    }

    private void avisarCliente(boolean conectado, String detalle) {
        if (oyente != null) {
            oyente.cliente(conectado, detalle);
        }
    }

    private static final class Sesion {
        final Canal canal;
        volatile boolean vivo = true;
        volatile long ultimoRx = System.currentTimeMillis();
        volatile long ultimoTx = System.currentTimeMillis();

        Sesion(Canal canal) {
            this.canal = canal;
        }

        synchronized void enviar(Map<String, Object> m) throws IOException, GeneralSecurityException {
            canal.enviar(m);
            ultimoTx = System.currentTimeMillis();
        }

        void cerrar() {
            vivo = false;
            canal.cerrar();
        }
    }
}
