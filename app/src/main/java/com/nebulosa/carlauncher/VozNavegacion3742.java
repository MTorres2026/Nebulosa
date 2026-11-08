package com.nebulosa.carlauncher;

import android.content.Context;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.media.AudioAttributes;
import android.os.Build;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import java.util.HashMap;
import java.util.Locale;

/* JADX INFO: loaded from: classes4.dex */
public final class VozNavegacion3742 implements TextToSpeech.OnInitListener {
    private final Context ctx;
    private boolean excesoActivo;
    private long excesoDesde;
    private boolean listo;
    private boolean muted;
    private boolean radarActivo;
    private ToneGenerator tones;
    private TextToSpeech tts;
    private long ultimoBeep;
    private long ultimoExceso;
    private long ultimoRadar;
    private String ultimoTexto;
    private int ultimoPaso = -1;
    private int ultimoVersion = -1;
    private int ultimoBucket = -1;
    private int ultimoRadarBucket = -1;
    private int excesoMargen = 5;
    private int excesoHoldMs = 3000;
    private final HashMap<String, Long> hablado = new HashMap<>();
    private boolean probadoGoogle;

    public VozNavegacion3742(Context context) {
        Context applicationContext = context.getApplicationContext();
        this.ctx = applicationContext;
        try {
            this.tts = new TextToSpeech(applicationContext, this);
        } catch (Throwable th) {
            this.listo = false;
        }
    }

    @Override // android.speech.tts.TextToSpeech.OnInitListener
    public void onInit(int i) {
        TextToSpeech textToSpeech;
        if (i != 0 || (textToSpeech = this.tts) == null) {
            this.listo = false;
            return;
        }
        try {
            textToSpeech.setSpeechRate(1.0f);
            int language = this.tts.setLanguage(new Locale("es", "ES"));
            if (language == -1 || language == -2) {
                language = this.tts.setLanguage(new Locale("es"));
            }
            this.listo = (language == -1 || language == -2) ? false : true;
            if (this.listo) {
                configurarVoz();
            } else {
                probarMotorGoogle();
            }
        } catch (Throwable th) {
            this.listo = false;
        }
    }

    /* v118: la voz sonaba a robot. Se elige la mejor voz española instalada
       (calidad alta y sin depender de la red), se baja un poco el ritmo y se
       declara como audio de navegación para que el equipo la trate como tal. */
    @SuppressWarnings("deprecation")
    private void configurarVoz() {
        TextToSpeech motor = this.tts;
        if (motor == null) {
            return;
        }
        try {
            motor.setPitch(1.0f);
            motor.setSpeechRate(0.94f);
        } catch (Throwable ignorado) {
            // nada
        }
        try {
            if (Build.VERSION.SDK_INT >= 21) {
                motor.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build());
            }
        } catch (Throwable ignorado) {
            // nada
        }
        try {
            java.util.Set<Voice> voces = motor.getVoices();
            if (voces == null || voces.isEmpty()) {
                return;
            }
            Voice mejor = null;
            int nota = -1;
            for (Voice voz : voces) {
                if (voz == null || voz.getLocale() == null) {
                    continue;
                }
                if (!"es".equals(voz.getLocale().getLanguage())) {
                    continue;
                }
                int puntos = 0;
                if ("ES".equals(voz.getLocale().getCountry())) {
                    puntos += 4;
                }
                int calidad = voz.getQuality();
                if (calidad >= Voice.QUALITY_HIGH) {
                    puntos += 3;
                } else if (calidad >= Voice.QUALITY_NORMAL) {
                    puntos += 1;
                }
                if (!voz.isNetworkConnectionRequired()) {
                    puntos += 2;
                }
                if (voz.getFeatures() != null && voz.getFeatures().contains("notInstalled")) {
                    puntos -= 6;
                }
                if (puntos > nota) {
                    nota = puntos;
                    mejor = voz;
                }
            }
            if (mejor != null) {
                motor.setVoice(mejor);
            }
        } catch (Throwable ignorado) {
            // nada
        }
    }

    /* Si el motor del sistema no tiene español, se prueba el de Google una vez. */
    private void probarMotorGoogle() {
        if (this.probadoGoogle) {
            return;
        }
        this.probadoGoogle = true;
        try {
            TextToSpeech anterior = this.tts;
            if (anterior != null) {
                anterior.shutdown();
            }
            this.tts = new TextToSpeech(this.ctx, this, "com.google.android.tts");
        } catch (Throwable ignorado) {
            this.listo = false;
        }
    }

    public boolean motorListo() {
        return this.listo;
    }

    public boolean silenciado() {
        return this.muted;
    }

    public void setSilenciado(boolean z) {
        TextToSpeech textToSpeech;
        this.muted = z;
        if (!z || (textToSpeech = this.tts) == null) {
            return;
        }
        try {
            textToSpeech.stop();
        } catch (Throwable th) {
        }
    }

    public boolean toggleSilencio() {
        setSilenciado(!this.muted);
        return this.muted;
    }

    public void setExcesoConfig(int i, int i2) {
        this.excesoMargen = Math.max(0, Math.min(30, i));
        this.excesoHoldMs = Math.max(0, Math.min(15000, i2 * FondosUsuario.BASE));
    }

    public boolean repetirUltimo() {
        String str = this.ultimoTexto;
        if (str == null || str.isEmpty()) {
            return false;
        }
        if (this.listo && this.tts != null) {
            try {
                Bundle bundle = new Bundle();
                bundle.putString("utteranceId", "repeat");
                this.tts.speak(this.ultimoTexto, 0, bundle, "repeat" + System.currentTimeMillis());
                return true;
            } catch (Throwable th) {
            }
        }
        beep(2);
        return true;
    }

    public void reset() {
        this.ultimoPaso = -1;
        this.ultimoVersion = -1;
        this.ultimoBucket = -1;
        this.ultimoRadarBucket = -1;
        this.excesoActivo = false;
        this.radarActivo = false;
        this.excesoDesde = 0L;
        this.ultimoTexto = null;
        this.hablado.clear();
        TextToSpeech textToSpeech = this.tts;
        if (textToSpeech != null) {
            try {
                textToSpeech.stop();
            } catch (Throwable th) {
            }
        }
    }

    public void cerrar() {
        reset();
        TextToSpeech textToSpeech = this.tts;
        if (textToSpeech != null) {
            try {
                textToSpeech.shutdown();
            } catch (Throwable th) {
            }
        }
        this.tts = null;
        this.listo = false;
        ToneGenerator toneGenerator = this.tones;
        if (toneGenerator != null) {
            try {
                toneGenerator.release();
            } catch (Throwable th2) {
            }
        }
        this.tones = null;
    }

    public void procesar(GpsConduccion3718 gpsConduccion3718, float f, int i, float f2) {
        if (gpsConduccion3718 == null || this.muted) {
            return;
        }
        boolean zTieneDestino = gpsConduccion3718.tieneDestino();
        boolean zSenalBuena = gpsConduccion3718.senalBuena();
        if (zSenalBuena && gpsConduccion3718.tieneDestino() && !gpsConduccion3718.ruta().isEmpty() && !gpsConduccion3718.llegado()) {
            maniobras(gpsConduccion3718, f);
        }
        if (zSenalBuena && gpsConduccion3718.llegado()) {
            evento("llegada", "Has llegado", 10000L);
        }
        if (zSenalBuena && zTieneDestino) {
            exceso(f, i);
        }
        if (!zSenalBuena || !zTieneDestino) {
            return;
        }
        radar(f2);
    }

    private void maniobras(GpsConduccion3718 gpsConduccion3718, float f) {
        String str;
        int iRutaVersion = gpsConduccion3718.rutaVersion();
        int iPasoIndex = gpsConduccion3718.pasoIndex();
        if (iPasoIndex < 0) {
            return;
        }
        if (iRutaVersion != this.ultimoVersion || iPasoIndex != this.ultimoPaso) {
            this.ultimoVersion = iRutaVersion;
            this.ultimoPaso = iPasoIndex;
            this.ultimoBucket = -1;
        }
        double dManiobraDistM = gpsConduccion3718.maniobraDistM();
        int iBucket = bucket(dManiobraDistM, f);
        if (iBucket == this.ultimoBucket) {
            return;
        }
        this.ultimoBucket = iBucket;
        String strManiobraTexto = gpsConduccion3718.maniobraTexto();
        if (strManiobraTexto == null || strManiobraTexto.isEmpty()) {
            return;
        }
        if (gpsConduccion3718.maniobraCodigo() == 9 || dManiobraDistM <= 70.0d) {
            if (gpsConduccion3718.maniobraCodigo() == 9) {
                strManiobraTexto = "Estás llegando";
            }
            str = strManiobraTexto;
        } else {
            str = distVoz(dManiobraDistM) + ", " + strManiobraTexto;
        }
        this.ultimoTexto = str;
        evento("m" + iRutaVersion + ":" + iPasoIndex + ":" + iBucket, str, 1000L);
    }

    private static int bucket(double d, float f) {
        float fMax = Math.max(1.0f, f / 55.0f);
        if (d <= 60.0f * fMax) {
            return 0;
        }
        if (d <= 150.0f * fMax) {
            return 1;
        }
        if (d <= 350.0f * fMax) {
            return 2;
        }
        if (d <= 800.0f * fMax) {
            return 3;
        }
        return d <= ((double) (fMax * 1600.0f)) ? 4 : 5;
    }

    private void exceso(float f, int i) {
        if (i <= 0 || f <= 0.0f) {
            this.excesoActivo = false;
            this.excesoDesde = 0L;
            return;
        }
        int i2 = this.excesoMargen;
        if (f <= i + i2) {
            if (f <= i + Math.max(0, i2 - 2)) {
                this.excesoActivo = false;
                this.excesoDesde = 0L;
                return;
            }
            return;
        }
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (this.excesoDesde == 0) {
            this.excesoDesde = jCurrentTimeMillis;
        }
        if (jCurrentTimeMillis - this.excesoDesde >= this.excesoHoldMs) {
            if (!this.excesoActivo || jCurrentTimeMillis - this.ultimoExceso > 45000) {
                this.excesoActivo = true;
                this.ultimoExceso = jCurrentTimeMillis;
                evento("exceso", "Límite " + i + ". Estás a " + Math.round(f), 2000L);
            }
        }
    }

    private void radar(float f) {
        int i = 0;
        if (f < 0.0f || f > 900.0f) {
            this.radarActivo = false;
            this.ultimoRadarBucket = -1;
            return;
        }
        if (f > 100.0f) {
            i = f <= 300.0f ? 1 : 2;
        }
        if (i == this.ultimoRadarBucket) {
            return;
        }
        this.ultimoRadarBucket = i;
        this.radarActivo = true;
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (jCurrentTimeMillis - this.ultimoRadar < 4000) {
            return;
        }
        this.ultimoRadar = jCurrentTimeMillis;
        evento("radar" + i, "Radar a " + (Math.round(f / 10.0f) * 10) + " metros", 2000L);
    }

    private void evento(String str, String str2, long j) {
        if (this.muted || str2 == null || str2.isEmpty()) {
            return;
        }
        long jCurrentTimeMillis = System.currentTimeMillis();
        Long l = this.hablado.get(str);
        if (l == null || jCurrentTimeMillis - l.longValue() >= j) {
            this.hablado.put(str, Long.valueOf(jCurrentTimeMillis));
            if (this.listo && this.tts != null) {
                try {
                    Bundle bundle = new Bundle();
                    bundle.putString("utteranceId", str);
                    this.tts.speak(str2, 1, bundle, str + jCurrentTimeMillis);
                    return;
                } catch (Throwable th) {
                }
            }
            beep((str.startsWith("m") || str.equals("llegada")) ? 2 : 1);
        }
    }

    private void beep(int i) {
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (jCurrentTimeMillis - this.ultimoBeep < 1200) {
            return;
        }
        this.ultimoBeep = jCurrentTimeMillis;
        try {
            if (this.tones == null) {
                this.tones = new ToneGenerator(3, 55);
            }
            this.tones.startTone(24, 140);
            if (i > 1) {
                this.tones.startTone(28, 140);
            }
        } catch (Throwable th) {
        }
    }

    private static String distVoz(double d) {
        if (d >= 1000.0d) {
            double dRound = Math.round(d / 100.0d) / 10.0d;
            return Math.abs(dRound - 1.0d) < 0.05d ? "En un kilómetro" : "En " + trim(dRound) + " kilómetros";
        }
        return "En " + Math.max(50, d < 200.0d ? (int) (Math.round(d / 50.0d) * 50) : (int) (Math.round(d / 100.0d) * 100)) + " metros";
    }

    private static String trim(double d) {
        return Math.abs(d - Math.rint(d)) < 0.05d ? String.valueOf((int) Math.rint(d)) : String.valueOf(d).replace('.', ',');
    }
}
