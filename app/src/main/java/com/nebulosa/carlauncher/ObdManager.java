package com.nebulosa.carlauncher;

import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/* JADX INFO: loaded from: classes.dex */
public final class ObdManager {
    private InputStream entrada;
    private Thread hilo;
    private OutputStream salida;
    private BluetoothSocket socket;
    private static final UUID SPP = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    private static final ObdManager INSTANCIA = new ObdManager();
    private static final String[] ROTACION = {"0105", "0104", "0111", "010F", "010B", "0110", "012F", "015B", "ATRV"};
    public volatile boolean conectado = false;
    public volatile boolean demo = false;
    public volatile String estado = "Desconectado";
    public volatile float rpm = Float.NaN;
    public volatile float velocidadKmh = Float.NaN;
    public volatile float refrigeranteC = Float.NaN;
    public volatile float admisionC = Float.NaN;
    public volatile float cargaPct = Float.NaN;
    public volatile float mariposaPct = Float.NaN;
    public volatile float mapKpa = Float.NaN;
    public volatile float mafGs = Float.NaN;
    public volatile float combustiblePct = Float.NaN;
    public volatile float voltaje = Float.NaN;
    public volatile float bateriaEvPct = Float.NaN;
    public final float[] presionBar = {Float.NaN, Float.NaN, Float.NaN, Float.NaN};
    public final float[] tempRuedaC = {Float.NaN, Float.NaN, Float.NaN, Float.NaN};
    private final Set<Oyente> oyentes = new CopyOnWriteArraySet();
    private final Object cerrojoIo = new Object();
    private volatile boolean activo = false;
    /* P1 (A3): diagnóstico de PIDs soportados (máscaras 0100/0120/0140/0160),
       lista de extensión configurable y respuestas crudas de los PIDs extra.
       No se inventa ningún PID propietario (p. ej. BYD). */
    private android.content.Context appContext;
    private final java.util.Set<String> pidsSoportados = new java.util.HashSet();
    private volatile boolean escaneoPidsValido = false;
    private String[] pidsExtra = new String[0];
    private String[] rotacionEfectiva = ROTACION;
    public final java.util.Map<String, String> respuestasExtra = new java.util.concurrent.ConcurrentHashMap();

    public interface Oyente {
        void alActualizar(ObdManager obdManager);

        void alCambiarEstado(String str);
    }

    public static ObdManager get() {
        return INSTANCIA;
    }

    /* P1 (A3): contexto de aplicación para leer/guardar preferencias (claves
       nuevas). Lo llama MainActivity.onCreate; no cambia ninguna firma existente. */
    public void iniciarContexto(android.content.Context context) {
        if (this.appContext == null && context != null) {
            this.appContext = context.getApplicationContext();
        }
    }

    private ObdManager() {
    }

    public void registrar(Oyente oyente) {
        this.oyentes.add(oyente);
    }

    public void desregistrar(Oyente oyente) {
        this.oyentes.remove(oyente);
    }

    private void notificarDatos() {
        Iterator<Oyente> it = this.oyentes.iterator();
        while (it.hasNext()) {
            it.next().alActualizar(this);
        }
    }

    private void setEstado(String str) {
        this.estado = str;
        Iterator<Oyente> it = this.oyentes.iterator();
        while (it.hasNext()) {
            it.next().alCambiarEstado(str);
        }
    }

    public void conectar(final BluetoothDevice bluetoothDevice) {
        desconectarInterno();
        this.activo = true;
        this.demo = false;
        Thread thread = new Thread(new Runnable() { // from class: com.nebulosa.carlauncher.ObdManager.1
            @Override // java.lang.Runnable
            public final void run() {
                ObdManager.this.m40lambda$conectar$0$comnebulosacarlauncherObdManager(bluetoothDevice);
            }
        }, "nebulosa-obd");
        this.hilo = thread;
        thread.start();
    }

    void m40lambda$conectar$0$comnebulosacarlauncherObdManager(BluetoothDevice bluetoothDevice) {
        try {
            setEstado("Conectando…");
            BluetoothSocket bluetoothSocketCreateRfcommSocketToServiceRecord = bluetoothDevice.createRfcommSocketToServiceRecord(SPP);
            bluetoothSocketCreateRfcommSocketToServiceRecord.connect();
            this.socket = bluetoothSocketCreateRfcommSocketToServiceRecord;
            this.entrada = bluetoothSocketCreateRfcommSocketToServiceRecord.getInputStream();
            this.salida = bluetoothSocketCreateRfcommSocketToServiceRecord.getOutputStream();
            inicializarElm();
            /* P1 (A3): escanear PIDs soportados y preparar la rotación efectiva. */
            escanearPidsSoportados();
            cargarPidsExtra();
            reconstruirRotacion();
            this.conectado = true;
            setEstado("Conectado (OBD)");
            bucleLectura();
        } catch (Exception e) {
            this.conectado = false;
            setEstado("Error: " + mensajeCorto(e));
        } finally {
            this.conectado = false;
            cerrarSocket();
            if (this.activo) {
                setEstado("Desconectado");
            }
        }
    }

    private void inicializarElm() throws IOException {
        enviarComando("ATZ");
        pausa(600L);
        enviarComando("ATE0");
        enviarComando("ATL0");
        enviarComando("ATS0");
        enviarComando("ATSP0");
        enviarComando("0100");
    }

    private void bucleLectura() {
        int i = 0;
        boolean ev = this.appContext != null && Tema.esEv(this.appContext);
        while (this.activo) {
            try {
                leerPidSiSoportado("010D");
                /* P1 (A2/A3): en eléctrico no se pide RPM. */
                if (!ev) {
                    leerPidSiSoportado("010C");
                }
                String[] strArr = this.rotacionEfectiva;
                if (strArr.length > 0) {
                    leerPid(strArr[i % strArr.length]);
                }
                i++;
                notificarDatos();
                pausa(90L);
            } catch (IOException unused) {
                if (this.activo) {
                    setEstado("Conexion perdida");
                    return;
                }
                return;
            }
        }
    }

    /* P1 (A3): si el escaneo es válido, solo se piden PIDs soportados; si no hay
       escaneo (adaptador que no responde a 0100), comportamiento anterior. */
    private void leerPidSiSoportado(String pid) throws IOException {
        if (!this.escaneoPidsValido || this.pidsSoportados.contains(pid)) {
            leerPid(pid);
        }
    }

    private void escanearPidsSoportados() {
        this.pidsSoportados.clear();
        this.escaneoPidsValido = false;
        String[] bases = {"0100", "0120", "0140", "0160"};
        for (String base : bases) {
            int[] datos;
            try {
                datos = extraerDatos(enviarComando(base), base.substring(2));
            } catch (IOException e) {
                break;
            }
            if (datos == null || datos.length < 4) {
                break;
            }
            long mask = ((long) datos[0] << 24) | ((long) datos[1] << 16) | ((long) datos[2] << 8) | ((long) datos[3]);
            int baseNum = Integer.parseInt(base.substring(2), 16);
            for (int b = 0; b < 32; b++) {
                if ((mask & (0x80000000L >>> b)) != 0) {
                    this.pidsSoportados.add(String.format(Locale.ROOT, "01%02X", Integer.valueOf(baseNum + b + 1)));
                }
            }
            if ((mask & 1L) == 0) {
                break;
            }
        }
        this.escaneoPidsValido = !this.pidsSoportados.isEmpty();
        if (this.escaneoPidsValido && this.appContext != null) {
            StringBuilder sb = new StringBuilder();
            for (String pid : this.pidsSoportados) {
                if (sb.length() > 0) {
                    sb.append(",");
                }
                sb.append(pid);
            }
            Tema.prefs(this.appContext).edit().putString(Tema.K_OBD_PIDS_SOPORTADOS, sb.toString()).apply();
        }
    }

    /* Lista de extensión configurable (preferencia obd_pids_extra_v1, CSV de
       códigos "01XX"). Se piden en rotación y se muestra su respuesta cruda en
       el diagnóstico; sin decodificar hasta conocer la fórmula real. */
    private void cargarPidsExtra() {
        this.respuestasExtra.clear();
        if (this.appContext == null) {
            this.pidsExtra = new String[0];
            return;
        }
        String csv = Tema.prefs(this.appContext).getString(Tema.K_OBD_PIDS_EXTRA, "");
        ArrayList<String> lista = new ArrayList();
        if (csv != null) {
            for (String s : csv.split("[,;\\s]+")) {
                String t = s.trim().toUpperCase(Locale.ROOT);
                if (t.matches("01[0-9A-F]{2}") && !lista.contains(t)) {
                    lista.add(t);
                    this.respuestasExtra.put(t, "sin respuesta");
                }
            }
        }
        this.pidsExtra = lista.toArray(new String[0]);
    }

    private void reconstruirRotacion() {
        boolean ev = this.appContext != null && Tema.esEv(this.appContext);
        ArrayList<String> lista = new ArrayList();
        for (String pid : ROTACION) {
            if ("ATRV".equals(pid)) {
                lista.add(pid);
            } else if (ev && !"015B".equals(pid)) {
                /* P1 (A2/A3): en EV fuera PIDs térmicos y de combustible. */
                continue;
            } else if (!this.escaneoPidsValido || this.pidsSoportados.contains(pid)) {
                lista.add(pid);
            }
        }
        for (String pid : this.pidsExtra) {
            if (!lista.contains(pid)) {
                lista.add(pid);
            }
        }
        this.rotacionEfectiva = lista.toArray(new String[0]);
    }

    /* Texto para el diálogo de diagnóstico de ObdActivity. */
    public String diagnosticoPids() {
        StringBuilder sb = new StringBuilder();
        if (!this.escaneoPidsValido) {
            sb.append("Sin escaneo válido: conecta un OBD real (no demo) para consultar qué PIDs soporta el coche.\n\n");
        }
        String[] pids = {"010D", "010C", "0105", "0104", "0111", "010F", "010B", "0110", "012F", "015B"};
        String[] nombres = {"Velocidad", "RPM", "Refrigerante", "Carga motor", "Mariposa", "T. admisión", "MAP", "MAF", "Nivel combustible", "Batería EV (SOC)"};
        for (int i = 0; i < pids.length; i++) {
            String marca = !this.escaneoPidsValido ? "?" : (this.pidsSoportados.contains(pids[i]) ? "✓" : "✗");
            sb.append(marca).append("  ").append(pids[i]).append("  ").append(nombres[i]).append("\n");
        }
        sb.append("\nATRV  Voltaje (comando AT, siempre disponible)");
        if (this.pidsExtra.length > 0) {
            sb.append("\n\nPIDs extra configurados (respuesta cruda):\n");
            for (String pid : this.pidsExtra) {
                sb.append(pid).append(": ").append(this.respuestasExtra.get(pid)).append("\n");
            }
        }
        return sb.toString();
    }

    private void leerPid(String str) throws IOException {
        String strEnviarComando = enviarComando(str);
        /* P1 (A3): guardar respuesta cruda de los PIDs de extensión. */
        if (this.respuestasExtra.containsKey(str)) {
            this.respuestasExtra.put(str, strEnviarComando == null ? "sin respuesta" : strEnviarComando);
        }
        if ("ATRV".equals(str)) {
            Matcher matcher = Pattern.compile("([0-9]+(?:\\.[0-9]+)?)").matcher(strEnviarComando);
            if (matcher.find()) {
                try {
                    this.voltaje = Float.parseFloat(matcher.group(1));
                } catch (NumberFormatException unused) {
                    return;
                }
            }
            return;
        }
        int[] iArrExtraerDatos = extraerDatos(strEnviarComando, str.substring(2));
        if (iArrExtraerDatos == null) {
            return;
        }
        str.hashCode();
        str.hashCode();
        str.hashCode();
        str.hashCode();
        switch (str) {
            case "0104":
                this.cargaPct = (iArrExtraerDatos[0] * 100.0f) / 255.0f;
                break;
            case "0105":
                this.refrigeranteC = iArrExtraerDatos[0] - 40;
                break;
            case "010B":
                this.mapKpa = iArrExtraerDatos[0];
                break;
            case "010C":
                if (iArrExtraerDatos.length >= 2) {
                    this.rpm = ((iArrExtraerDatos[0] * 256) + iArrExtraerDatos[1]) / 4.0f;
                    break;
                }
                break;
            case "010D":
                this.velocidadKmh = iArrExtraerDatos[0];
                break;
            case "010F":
                this.admisionC = iArrExtraerDatos[0] - 40;
                break;
            case "0110":
                if (iArrExtraerDatos.length >= 2) {
                    this.mafGs = ((iArrExtraerDatos[0] * 256) + iArrExtraerDatos[1]) / 100.0f;
                    break;
                }
                break;
            case "0111":
                this.mariposaPct = (iArrExtraerDatos[0] * 100.0f) / 255.0f;
                break;
            case "012F":
                this.combustiblePct = (iArrExtraerDatos[0] * 100.0f) / 255.0f;
                break;
            case "015B":
                this.bateriaEvPct = (iArrExtraerDatos[0] * 100.0f) / 255.0f;
                break;
        }
    }

    static int[] extraerDatos(String str, String str2) {
        String upperCase = str.replaceAll("[^0-9A-Fa-f]", "").toUpperCase(Locale.ROOT);
        String str3 = "41" + str2.toUpperCase(Locale.ROOT);
        int iIndexOf = upperCase.indexOf(str3);
        if (iIndexOf < 0) {
            return null;
        }
        String strSubstring = upperCase.substring(iIndexOf + str3.length());
        int length = strSubstring.length() / 2;
        if (length == 0) {
            return null;
        }
        int[] iArr = new int[length];
        for (int i = 0; i < length; i++) {
            int i2 = i * 2;
            try {
                iArr[i] = Integer.parseInt(strSubstring.substring(i2, i2 + 2), 16);
            } catch (NumberFormatException unused) {
                return null;
            }
        }
        return iArr;
    }

    private String enviarComando(String str) throws IOException {
        char c;
        synchronized (this.cerrojoIo) {
            if (this.salida == null || this.entrada == null) {
                return null;
            }
            while (this.entrada.available() > 0 && this.entrada.read() >= 0) {
            }
            this.salida.write((str + "\r").getBytes());
            this.salida.flush();
            StringBuilder sb = new StringBuilder();
            long jCurrentTimeMillis = System.currentTimeMillis() + 2500;
            while (System.currentTimeMillis() < jCurrentTimeMillis) {
                if (this.entrada.available() > 0) {
                    int i = this.entrada.read();
                    if (i < 0 || (c = (char) i) == '>') {
                        break;
                    }
                    sb.append(c);
                } else {
                    pausa(15L);
                }
            }
            String strTrim = sb.toString().trim();
            if (strTrim.contains("ERROR") || strTrim.contains("NO DATA") || strTrim.contains("UNABLE")) {
                return null;
            }
            return strTrim;
        }
    }

    public List<String> leerDtc() throws IOException {
        String upperCase;
        int iIndexOf;
        String strEnviarComando = enviarComando("03");
        ArrayList arrayList = new ArrayList();
        if (strEnviarComando == null || (iIndexOf = (upperCase = strEnviarComando.replaceAll("[^0-9A-Fa-f]", "").toUpperCase(Locale.ROOT)).indexOf("43")) < 0) {
            return arrayList;
        }
        String strSubstring = upperCase.substring(iIndexOf + 2);
        int i = 0;
        while (true) {
            int i2 = i + 4;
            if (i2 > strSubstring.length()) {
                return arrayList;
            }
            String strSubstring2 = strSubstring.substring(i, i2);
            if (!"0000".equals(strSubstring2)) {
                arrayList.add(decodificarDtc(strSubstring2));
            }
            i = i2;
        }
    }

    static String decodificarDtc(String str) {
        char c;
        try {
            int i = Integer.parseInt(str.substring(0, 1), 16);
            if (i < 4) {
                c = 'P';
            } else if (i < 8) {
                c = 'C';
            } else {
                c = i < 12 ? 'B' : 'U';
            }
            return c + String.valueOf(i & 3) + str.substring(1);
        } catch (NumberFormatException unused) {
            return str;
        }
    }

    public boolean borrarDtc() throws IOException {
        return enviarComando("04") != null;
    }

    public void iniciarDemo() {
        desconectarInterno();
        /* P1 (A8): la demo no tiene escaneo de PIDs real. */
        this.escaneoPidsValido = false;
        this.activo = true;
        this.demo = true;
        this.conectado = true;
        setEstado("Modo demo");
        Thread thread = new Thread(new Runnable() { // from class: com.nebulosa.carlauncher.ObdManager.2
            @Override // java.lang.Runnable
            public final void run() {
                ObdManager.this.m41lambda$iniciarDemo$1$comnebulosacarlauncherObdManager();
            }
        }, "nebulosa-demo");
        this.hilo = thread;
        thread.start();
    }

    void m41lambda$iniciarDemo$1$comnebulosacarlauncherObdManager() {
        long jCurrentTimeMillis = System.currentTimeMillis();
        while (this.activo) {
            double dCurrentTimeMillis = (System.currentTimeMillis() - jCurrentTimeMillis) / 1000.0d;
            double dSin = (Math.sin(dCurrentTimeMillis / 4.0d) + 1.0d) / 2.0d;
            this.velocidadKmh = (float) (118.0d * dSin);
            this.rpm = (this.velocidadKmh * 34.0f) + 900.0f;
            this.refrigeranteC = (float) ((Math.sin(dCurrentTimeMillis / 25.0d) * 4.0d) + 88.0d);
            double d = dCurrentTimeMillis / 30.0d;
            this.admisionC = (float) ((Math.sin(d) * 3.0d) + 24.0d);
            this.cargaPct = (float) ((55.0d * dSin) + 22.0d);
            this.mariposaPct = (float) ((70.0d * dSin) + 12.0d);
            this.mapKpa = (float) ((62.0d * dSin) + 38.0d);
            this.mafGs = (float) ((dSin * 42.0d) + 3.0d);
            this.combustiblePct = 64.0f;
            this.voltaje = (float) ((Math.sin(dCurrentTimeMillis / 8.0d) * 0.2d) + 14.1d);
            for (int i = 0; i < 4; i++) {
                double d2 = i;
                this.presionBar[i] = (float) ((Math.sin((dCurrentTimeMillis / 20.0d) + d2) * 0.05d) + 2.35d);
                this.tempRuedaC[i] = (float) ((Math.sin(d2 + d) * 2.0d) + 23.0d);
            }
            notificarDatos();
            pausa(220L);
        }
    }

    public void desconectar() {
        desconectarInterno();
        setEstado("Desconectado");
    }

    private void desconectarInterno() {
        this.activo = false;
        this.conectado = false;
        this.demo = false;
        cerrarSocket();
        Thread thread = this.hilo;
        if (thread != null) {
            thread.interrupt();
            this.hilo = null;
        }
    }

    private void cerrarSocket() {
        try {
            InputStream inputStream = this.entrada;
            if (inputStream != null) {
                inputStream.close();
            }
        } catch (IOException unused) {
        }
        try {
            OutputStream outputStream = this.salida;
            if (outputStream != null) {
                outputStream.close();
            }
        } catch (IOException unused2) {
        }
        try {
            BluetoothSocket bluetoothSocket = this.socket;
            if (bluetoothSocket != null) {
                bluetoothSocket.close();
            }
        } catch (IOException unused3) {
        }
        this.entrada = null;
        this.salida = null;
        this.socket = null;
    }

    private static void pausa(long j) {
        try {
            Thread.sleep(j);
        } catch (InterruptedException unused) {
            Thread.currentThread().interrupt();
        }
    }

    private static String mensajeCorto(Exception exc) {
        String message = exc.getMessage();
        return message == null ? exc.getClass().getSimpleName() : message;
    }
}
