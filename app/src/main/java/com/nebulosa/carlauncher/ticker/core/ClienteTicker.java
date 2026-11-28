package com.nebulosa.carlauncher.ticker.core;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.security.GeneralSecurityException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Cliente TCP (lado Nebulosa). Se conecta al móvil, se autentica y entrega los mensajes.
 * Reintenta solo con espera creciente (1, 2, 4, 8, 15, 30 s).
 */
public final class ClienteTicker {
    public enum Estado { PARADO, BUSCANDO, CONECTANDO, CONECTADO, CODIGO_INCORRECTO, ERROR }

    public interface Anfitrion {
        /** Dirección IP o nombre del móvil, o null si aún no se conoce. */
        String host();
    }

    public interface Oyente {
        void estado(Estado estado, String detalle);

        void mensaje(Mensaje mensaje);
    }

    private static final long LATIDO_MS = 10_000L;
    private static final long SILENCIO_MAX_MS = 25_000L;
    private static final long[] ESPERAS = {1000, 2000, 4000, 8000, 15000, 30000};

    private final Anfitrion anfitrion;
    private final int puerto;
    private final String codigo;
    private final String nombreApp;
    private final Oyente oyente;
    private volatile boolean activo;
    private volatile Socket socketActual;
    private Thread hilo;
    private long ultimaSeq = -1;

    public ClienteTicker(Anfitrion anfitrion, int puerto, String codigoNormalizado, String nombreApp, Oyente oyente) {
        this.anfitrion = anfitrion;
        this.puerto = puerto;
        this.codigo = codigoNormalizado;
        this.nombreApp = nombreApp;
        this.oyente = oyente;
    }

    public synchronized void iniciar() {
        if (activo) {
            return;
        }
        activo = true;
        hilo = new Thread(new Runnable() {
            @Override
            public void run() {
                bucle();
            }
        }, "ticker-cliente");
        hilo.setDaemon(true);
        hilo.start();
    }

    public synchronized void parar() {
        activo = false;
        Socket s = socketActual;
        if (s != null) {
            try {
                s.close();
            } catch (IOException ignorado) {
                // nada
            }
        }
        if (hilo != null) {
            hilo.interrupt();
        }
        avisar(Estado.PARADO, "");
    }

    private void bucle() {
        int paso = 0;
        while (activo) {
            boolean conectoAlgunaVez = false;
            String host = null;
            try {
                host = anfitrion.host();
            } catch (RuntimeException e) {
                host = null;
            }
            long esperaExtra = 0;
            if (host == null || host.length() == 0) {
                avisar(Estado.BUSCANDO, "Sin Wi-Fi o sin dirección del móvil");
            } else {
                Socket s = new Socket();
                socketActual = s;
                try {
                    avisar(Estado.CONECTANDO, host);
                    s.connect(new InetSocketAddress(host, puerto), 4000);
                    s.setTcpNoDelay(true);
                    s.setSoTimeout(5000);
                    Canal canal = new Canal(s, new Cripto(codigo));
                    Map<String, Object> hello;
                    try {
                        hello = canal.leer();
                    } catch (GeneralSecurityException e) {
                        avisar(Estado.CODIGO_INCORRECTO, "El código no coincide con el del móvil");
                        esperaExtra = 20000;
                        hello = null;
                    }
                    if (hello != null) {
                        if (!"hello".equals(MiniJson.texto(hello, "t", ""))) {
                            throw new IOException("Respuesta inesperada");
                        }
                        Map<String, Object> auth = new LinkedHashMap<String, Object>();
                        auth.put("t", "auth");
                        auth.put("sid", MiniJson.texto(hello, "sid", ""));
                        auth.put("app", nombreApp);
                        canal.enviar(auth);
                        conectoAlgunaVez = conversar(canal, s, host);
                    }
                } catch (IOException e) {
                    if (activo) {
                        avisar(Estado.ERROR, mensajeError(e));
                    }
                } catch (GeneralSecurityException e) {
                    if (activo) {
                        avisar(Estado.ERROR, "Error de cifrado");
                    }
                } finally {
                    try {
                        s.close();
                    } catch (IOException ignorado) {
                        // nada
                    }
                    socketActual = null;
                }
            }
            if (!activo) {
                return;
            }
            paso = conectoAlgunaVez ? 0 : Math.min(paso + 1, ESPERAS.length - 1);
            try {
                Thread.sleep(Math.max(ESPERAS[paso], esperaExtra));
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    /** Devuelve true si llegó a quedar conectado (para reiniciar la espera de reintento). */
    private boolean conversar(Canal canal, Socket s, String host) throws IOException, GeneralSecurityException {
        s.setSoTimeout(2000);
        long rx = System.currentTimeMillis();
        long tx = rx;
        boolean listo = false;
        ultimaSeq = -1;
        while (activo) {
            try {
                Map<String, Object> r = canal.leer();
                rx = System.currentTimeMillis();
                String t = MiniJson.texto(r, "t", "");
                if ("ready".equals(t)) {
                    listo = true;
                    avisar(Estado.CONECTADO, host);
                } else if ("n".equals(t) && listo) {
                    Mensaje m = Mensaje.deMapa(r);
                    if (m.seq > ultimaSeq) {
                        ultimaSeq = m.seq;
                        oyente.mensaje(m);
                    }
                }
            } catch (SocketTimeoutException esperado) {
                // sin datos
            }
            long ahora = System.currentTimeMillis();
            if (ahora - tx >= LATIDO_MS) {
                Map<String, Object> p = new LinkedHashMap<String, Object>();
                p.put("t", "p");
                canal.enviar(p);
                tx = ahora;
            }
            if (ahora - rx > SILENCIO_MAX_MS) {
                throw new IOException("Sin respuesta del móvil");
            }
        }
        return listo;
    }

    private static String mensajeError(IOException e) {
        String m = e.getMessage();
        return m == null ? e.getClass().getSimpleName() : m;
    }

    private void avisar(Estado estado, String detalle) {
        if (oyente != null) {
            oyente.estado(estado, detalle);
        }
    }
}
