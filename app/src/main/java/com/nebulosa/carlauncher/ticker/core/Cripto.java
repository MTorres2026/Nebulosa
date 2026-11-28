package com.nebulosa.carlauncher.ticker.core;

import java.nio.charset.Charset;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Cifrado de cada línea del canal móvil → Nebulosa.
 * Clave: HKDF-SHA256 del código de emparejamiento. Mensaje: AES-256-GCM con nonce aleatorio de 12 bytes.
 * Base64 propio para no depender de java.util.Base64 (API 26) ni de android.util.Base64.
 */
public final class Cripto {
    public static final String ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    public static final int LONGITUD_CODIGO = 16;
    private static final Charset UTF8 = Charset.forName("UTF-8");
    private static final byte[] AAD = "NTK1".getBytes(UTF8);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final SecretKeySpec clave;

    public Cripto(String codigoNormalizado) throws GeneralSecurityException {
        if (codigoNormalizado == null || codigoNormalizado.length() != LONGITUD_CODIGO) {
            throw new GeneralSecurityException("Código de emparejamiento inválido");
        }
        this.clave = new SecretKeySpec(derivarClave(codigoNormalizado), "AES");
    }

    /** 16 caracteres de un alfabeto de 32 símbolos = 80 bits, formateado XXXX-XXXX-XXXX-XXXX. */
    public static String generarCodigo() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < LONGITUD_CODIGO; i++) {
            if (i > 0 && i % 4 == 0) {
                sb.append('-');
            }
            sb.append(ALFABETO.charAt(RANDOM.nextInt(ALFABETO.length())));
        }
        return sb.toString();
    }

    /** Pasa a mayúsculas y quita todo lo que no sea del alfabeto. Devuelve null si no quedan 16 caracteres. */
    public static String normalizar(String texto) {
        if (texto == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        String mayus = texto.toUpperCase(java.util.Locale.ROOT);
        for (int i = 0; i < mayus.length(); i++) {
            char c = mayus.charAt(i);
            if (ALFABETO.indexOf(c) >= 0) {
                sb.append(c);
            }
        }
        return sb.length() == LONGITUD_CODIGO ? sb.toString() : null;
    }

    public static String formatear(String normalizado) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < normalizado.length(); i++) {
            if (i > 0 && i % 4 == 0) {
                sb.append('-');
            }
            sb.append(normalizado.charAt(i));
        }
        return sb.toString();
    }

    static byte[] derivarClave(String codigo) throws GeneralSecurityException {
        byte[] salt = "nebulosa-ticker-v1".getBytes(UTF8);
        byte[] prk = hmac(salt, codigo.getBytes(UTF8));
        byte[] info = "key".getBytes(UTF8);
        byte[] entrada = new byte[info.length + 1];
        System.arraycopy(info, 0, entrada, 0, info.length);
        entrada[info.length] = 1;
        return hmac(prk, entrada);
    }

    private static byte[] hmac(byte[] clave, byte[] datos) throws GeneralSecurityException {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(clave, "HmacSHA256"));
        return mac.doFinal(datos);
    }

    public String cifrar(String texto) throws GeneralSecurityException {
        byte[] nonce = new byte[12];
        RANDOM.nextBytes(nonce);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, clave, new GCMParameterSpec(128, nonce));
        c.updateAAD(AAD);
        byte[] ct = c.doFinal(texto.getBytes(UTF8));
        byte[] todo = new byte[nonce.length + ct.length];
        System.arraycopy(nonce, 0, todo, 0, nonce.length);
        System.arraycopy(ct, 0, todo, nonce.length, ct.length);
        return b64Codificar(todo);
    }

    public String descifrar(String linea) throws GeneralSecurityException {
        byte[] todo;
        try {
            todo = b64Decodificar(linea.trim());
        } catch (IllegalArgumentException e) {
            throw new GeneralSecurityException("Base64 inválido");
        }
        if (todo.length < 12 + 16) {
            throw new GeneralSecurityException("Trama demasiado corta");
        }
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        byte[] nonce = new byte[12];
        System.arraycopy(todo, 0, nonce, 0, 12);
        c.init(Cipher.DECRYPT_MODE, clave, new GCMParameterSpec(128, nonce));
        c.updateAAD(AAD);
        byte[] pt = c.doFinal(todo, 12, todo.length - 12);
        return new String(pt, UTF8);
    }

    // ---- Base64 estándar con relleno, sin saltos de línea ----
    private static final char[] B64 =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/".toCharArray();

    static String b64Codificar(byte[] d) {
        StringBuilder sb = new StringBuilder((d.length + 2) / 3 * 4);
        for (int i = 0; i < d.length; i += 3) {
            int b0 = d[i] & 0xff;
            int b1 = i + 1 < d.length ? d[i + 1] & 0xff : 0;
            int b2 = i + 2 < d.length ? d[i + 2] & 0xff : 0;
            sb.append(B64[b0 >> 2]);
            sb.append(B64[((b0 & 3) << 4) | (b1 >> 4)]);
            sb.append(i + 1 < d.length ? B64[((b1 & 15) << 2) | (b2 >> 6)] : '=');
            sb.append(i + 2 < d.length ? B64[b2 & 63] : '=');
        }
        return sb.toString();
    }

    static byte[] b64Decodificar(String s) {
        if (s.length() % 4 != 0) {
            throw new IllegalArgumentException("Longitud base64 inválida");
        }
        int relleno = 0;
        if (s.endsWith("==")) {
            relleno = 2;
        } else if (s.endsWith("=")) {
            relleno = 1;
        }
        byte[] r = new byte[s.length() / 4 * 3 - relleno];
        int o = 0;
        for (int i = 0; i < s.length(); i += 4) {
            int v = 0;
            int validos = 0;
            for (int j = 0; j < 4; j++) {
                char c = s.charAt(i + j);
                int x;
                if (c == '=') {
                    x = 0;
                } else {
                    x = indice(c);
                    validos++;
                }
                v = (v << 6) | x;
            }
            if (o < r.length) {
                r[o++] = (byte) (v >> 16);
            }
            if (validos > 2 && o < r.length) {
                r[o++] = (byte) (v >> 8);
            }
            if (validos > 3 && o < r.length) {
                r[o++] = (byte) v;
            }
        }
        return r;
    }

    private static int indice(char c) {
        if (c >= 'A' && c <= 'Z') {
            return c - 'A';
        }
        if (c >= 'a' && c <= 'z') {
            return c - 'a' + 26;
        }
        if (c >= '0' && c <= '9') {
            return c - '0' + 52;
        }
        if (c == '+') {
            return 62;
        }
        if (c == '/') {
            return 63;
        }
        throw new IllegalArgumentException("Carácter base64 inválido");
    }
}
