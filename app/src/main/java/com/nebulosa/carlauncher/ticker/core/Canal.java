package com.nebulosa.carlauncher.ticker.core;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.Charset;
import java.security.GeneralSecurityException;
import java.util.Map;

/**
 * Canal de líneas cifradas sobre un socket TCP. Cada línea = Base64(nonce || AES-GCM(JSON)).
 * Si salta un timeout de lectura a mitad de línea, lo leído se conserva para la siguiente llamada.
 */
final class Canal {
    private static final int MAX_LINEA = 65536;
    private static final Charset ASCII = Charset.forName("US-ASCII");

    private final Socket socket;
    private final InputStream entrada;
    private final OutputStream salida;
    private final Cripto cripto;
    private final ByteArrayOutputStream parcial = new ByteArrayOutputStream();

    Canal(Socket socket, Cripto cripto) throws IOException {
        this.socket = socket;
        this.entrada = new BufferedInputStream(socket.getInputStream(), 8192);
        this.salida = socket.getOutputStream();
        this.cripto = cripto;
    }

    void enviar(Map<String, Object> mapa) throws IOException, GeneralSecurityException {
        String linea = cripto.cifrar(MiniJson.escribir(mapa)) + "\n";
        byte[] datos = linea.getBytes(ASCII);
        synchronized (salida) {
            salida.write(datos);
            salida.flush();
        }
    }

    /**
     * Lee una trama. Lanza SocketTimeoutException si no llega una línea completa a tiempo,
     * EOFException si el otro lado cerró, GeneralSecurityException si no se puede descifrar.
     */
    Map<String, Object> leer() throws IOException, GeneralSecurityException {
        while (true) {
            int b = entrada.read();
            if (b < 0) {
                throw new EOFException("Conexión cerrada");
            }
            if (b == '\n') {
                String linea = new String(parcial.toByteArray(), ASCII);
                parcial.reset();
                if (linea.trim().isEmpty()) {
                    continue;
                }
                String json = cripto.descifrar(linea);
                try {
                    return MiniJson.leer(json);
                } catch (IllegalArgumentException e) {
                    throw new GeneralSecurityException("JSON inválido");
                }
            }
            if (parcial.size() >= MAX_LINEA) {
                throw new IOException("Trama demasiado larga");
            }
            parcial.write(b);
        }
    }

    void cerrar() {
        try {
            socket.close();
        } catch (IOException ignorado) {
            // nada que hacer
        }
    }
}
