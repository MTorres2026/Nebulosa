package com.nebulosa.carlauncher;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.location.Location;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Choreographer;
import android.view.MotionEvent;
import android.view.ViewGroup;
import android.view.View;
import java.util.Locale;

/* JADX INFO: loaded from: classes.dex */
public class PantallaConduccionView extends View {
    private Acciones acciones;
    private boolean adjunto;
    private final RectF[] botones;
    private Canvas canvas;
    private float curva;
    private float distancia;
    private final String[] etiquetas;
    private final Choreographer.FrameCallback frame;
    private GpsConduccion3718 gps;
    private long inicioAnim;
    private float limite;
    private NavegacionEscena3741 navegacion;
    private final Paint p;
    private final Path path;
    private final RectF r;
    private boolean salida;
    private long ultimoFrame;
    /* P3 (C1): instante del último repintado efectivo, para limitar el ritmo. */
    private long ultimoDibujo3743;
    /* P3 (C2): textos del HUD cacheados (solo se reformatean al cambiar). */
    private String txtVelocidadHud = "0";
    private int velHudCache = -1;
    private String txtLimiteHud = "--";
    private int limiteHudCache = Integer.MIN_VALUE;
    private long ultimoToqueConduccion3742;
    private float velocidad;
    private boolean visibleFrame;
    /* v140: mapa 3D de verdad encima del panel (MapLibre). */
    private MiniMapa3D mapa3d;
    private long ultimoMapa3d;
    /* Handler para destruir el mapa 3D fuera del ciclo de dibujo (evita NPE
       al destruir el MapView mientras Android está renderizando). */
    private final Handler mapaDestruirHandler = new Handler(Looper.getMainLooper());
    private final Runnable destruirMapa3dRunnable = new Runnable() {
        @Override
        public void run() {
            cerrarMapa3d();
        }
    };

    public interface Acciones {
        void ajustes();

        void apps();

        void buscar();

        void consumo();

        void inicio();

        void musica();

        void neumaticos();

        void siguiente();

        void split();

        void telefono();
    }

    private void arboles(Canvas canvas, float f, float f2, float f3, float f4) {
        EscenaAzul3726.arboles(canvas, this.p, f, f2, f3, this.distancia, this.curva);
    }

    private void byd(Canvas canvas, float f, float f2, float f3, float f4) {
        SealUDetallado3733.sealU(canvas, f, f2, f3);
    }

    private boolean debeOcultarSecundarios3742() {
        return this.velocidad < 15.0f && SystemClock.uptimeMillis() - this.ultimoToqueConduccion3742 > 5000;
    }

    private void edificios(Canvas canvas, float f, float f2, float f3, float f4) {
        EscenaAzul3726.edificios(canvas, this.p, this.path, f, f2, f3, this.distancia, this.curva);
    }

    private void moto(Canvas canvas, float f, float f2, float f3, float f4) {
        VehiculosDetallados3732.moto(canvas, f, f2, f3);
    }

    private void rival(Canvas canvas, float f, float f2, float f3, int i, float f4) {
        VehiculosDetallados3732.coche(canvas, f, f2, f3, i);
    }

    private void trafico(Canvas canvas, float f, float f2, float f3, float f4) {
        float fMin = Math.min(f, f2 * 1.7777778f);
        float f5 = (this.distancia * 0.01f) % 1.0f;
        /* v127: la escena iba demasiado cargada (tres coches y una moto además
           del propio). Se deja UN solo coche que viene de frente y pasa, y fuera
           la moto y los otros dos coches. */
        /* v128: dos rivales con color propio — uno ROJO que viene de frente y pasa,
           y otro NEGRO que va delante en el otro carril. El coche del usuario es
           gris (sprite) y así no se confunden. */
        float f6 = 0.95f - (0.85f * f5);
        rival(canvas, roadX(0.25f, f6, f), roadY(f6, f2, f3), fMin * ((0.075f * f6) + 0.018f), 0xFFC0392B, f4);
        float f7 = 0.1f + (0.06f * f5);
        rival(canvas, roadX(0.75f, f7, f), roadY(f7, f2, f3), fMin * ((0.075f * f7) + 0.018f), 0xFF26262B, f4);
    }

    public void buscarDestino() {
        NavegacionEscena3741 navegacionEscena3741 = this.navegacion;
        if (navegacionEscena3741 != null) {
            navegacionEscena3741.buscarDestino();
            return;
        }
        GpsConduccion3718 gpsConduccion3718 = this.gps;
        if (gpsConduccion3718 != null) {
            Acciones acciones = this.acciones;
            if (acciones instanceof AccionesConduccion3718) {
                ((AccionesConduccion3718) acciones).buscarDestino(gpsConduccion3718);
            }
        }
    }

    @Override // android.view.View
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        this.adjunto = true;
        NavegacionEscena3741 navegacionEscena3741 = this.navegacion;
        if (navegacionEscena3741 != null) {
            navegacionEscena3741.adjuntar(this);
        }
        /* v144: el mapa 3D del panel NO se crea aquí. Antes nacía al pegarse a
           la ventana aunque esta pantalla estuviera oculta, y la caja aparecía
           en la esquina de la pantalla de inicio (el globo terráqueo).
           Ahora se crea la primera vez que esta pantalla se dibuja de verdad. */
        arrancar();
    }

    @Override // android.view.View
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        /* v144: si esta pantalla deja de verse, la caja del mapa 3D se va con
           ella: si no, se queda flotando encima de la pantalla de inicio. */
        if (visibility != 0 && this.mapa3d != null) {
            cerrarMapa3d();
        }
    }

    private void cerrarMapa3d() {
        try {
            if (this.mapa3d != null) {
                this.mapa3d.destruir();
            }
        } catch (Throwable ignorado) {
        }
        this.mapa3d = null;
        this.ultimoMapa3d = 0L;
        try {
            if (this.navegacion != null) {
                this.navegacion.mapaExternoActivo = false;
            }
        } catch (Throwable ignorado) {
        }
    }

    public void setNavegacion(NavegacionEscena3741 navegacionEscena3741) {
        this.navegacion = navegacionEscena3741;
        if (navegacionEscena3741 != null) {
            GpsConduccion3718 gpsConduccion3718Gps = navegacionEscena3741.gps();
            GpsConduccion3718 gpsConduccion3718 = this.gps;
            if (gpsConduccion3718 != gpsConduccion3718Gps) {
                if (gpsConduccion3718 != null) {
                    gpsConduccion3718.cerrar();
                }
                this.gps = gpsConduccion3718Gps;
            }
            navegacionEscena3741.adjuntar(this);
        }
        invalidate();
    }

    static /* synthetic */ float access$416(PantallaConduccionView pantallaConduccionView, float f) {
        float f2 = pantallaConduccionView.distancia + f;
        pantallaConduccionView.distancia = f2;
        return f2;
    }

    /* P1 (A4): el botón Neumáticos solo se dibuja/toca con presión real. */
    public volatile boolean neumaticosDisponibles = false;

    public PantallaConduccionView(Context context) {
        super(context);
        this.p = new Paint(1);
        this.path = new Path();
        this.r = new RectF();
        this.botones = new RectF[11];
        /* v126: fuera «Neumáticos» (no servía) y fuera «♪» (queda solo «⏭»).
           Los índices 3 y 9 se conservan en el array pero no se dibujan ni se
           tocan, para no remapear el resto. */
        this.etiquetas = new String[]{"Buscar", "Música", "Consumo", "", "Teléfono", "SALIR", "Split", "Apps", "Ajustes", "", "⏭"};
        this.limite = -1.0f;
        this.frame = new Choreographer.FrameCallback() { // from class: com.nebulosa.carlauncher.PantallaConduccionView.1
            @Override // android.view.Choreographer.FrameCallback
            public void doFrame(long j) {
                if (!PantallaConduccionView.this.adjunto || PantallaConduccionView.this.getVisibility() != 0) {
                    PantallaConduccionView.this.visibleFrame = false;
                    return;
                }
                if (PantallaConduccionView.this.ultimoFrame == 0) {
                    PantallaConduccionView.this.ultimoFrame = j;
                    PantallaConduccionView.this.inicioAnim = j;
                }
                /* P3 (C1): se limita el ritmo de repintado para ahorrar CPU.
                   En marcha ~30 fps; parado ~2 fps (o ~10 fps si hubo un toque
                   reciente, para que la transición de botones se vea fluida).
                   Los eventos (setDatos, toques, temporizadores) siguen
                   repintando al instante vía invalidate(), sin esperar al bucle. */
                boolean enMovimiento = PantallaConduccionView.this.velocidad > 0.5f;
                boolean toqueReciente = SystemClock.uptimeMillis() - PantallaConduccionView.this.ultimoToqueConduccion3742 < 6000L;
                long intervaloNs = enMovimiento ? 33000000L : (toqueReciente ? 100000000L : 500000000L);
                if (PantallaConduccionView.this.ultimoDibujo3743 != 0 && j - PantallaConduccionView.this.ultimoDibujo3743 < intervaloNs) {
                    Choreographer.getInstance().postFrameCallback(this);
                    return;
                }
                float fMin = Math.min(0.05f, (j - PantallaConduccionView.this.ultimoFrame) / 1.0E9f);
                PantallaConduccionView.this.ultimoFrame = j;
                PantallaConduccionView.this.ultimoDibujo3743 = j;
                PantallaConduccionView pantallaConduccionView = PantallaConduccionView.this;
                PantallaConduccionView.access$416(pantallaConduccionView, (pantallaConduccionView.velocidad * fMin) / 3.6f);
                if (PantallaConduccionView.this.gps != null) {
                    PantallaConduccionView.this.gps.tick();
                    PantallaConduccionView pantallaConduccionView2 = PantallaConduccionView.this;
                    pantallaConduccionView2.curva = pantallaConduccionView2.gps.curva();
                }
                PantallaConduccionView.this.invalidate();
                Choreographer.getInstance().postFrameCallback(this);
            }
        };
        setLayerType(2, null);
        int i = 0;
        while (true) {
            RectF[] rectFArr = this.botones;
            if (i >= rectFArr.length) {
                this.gps = new GpsConduccion3718(context, new Runnable() { // from class: com.nebulosa.carlauncher.PantallaConduccionView.2
                    @Override // java.lang.Runnable
                    public void run() {
                        PantallaConduccionView.this.invalidate();
                    }
                });
                setFocusable(true);
                return;
            } else {
                rectFArr[i] = new RectF();
                i++;
            }
        }
    }

    public void setAcciones(Acciones acciones) {
        this.acciones = acciones;
    }

    public void setDatos(float f, float f2, int i) {
        float fMax = Math.max(0.0f, f);
        this.velocidad = fMax;
        /* P3 (C2): los textos del HUD solo se reformatean cuando cambia el valor,
           no en cada fotograma. */
        int velRedondeada = Math.round(fMax);
        if (velRedondeada != this.velHudCache) {
            this.velHudCache = velRedondeada;
            this.txtVelocidadHud = String.format(Locale.US, "%.0f", Float.valueOf(fMax));
        }
        if (i != this.limiteHudCache) {
            this.limiteHudCache = i;
            this.txtLimiteHud = i > 0 ? String.valueOf(i) : "--";
        }
        NavegacionEscena3741 navegacionEscena3741 = this.navegacion;
        if (navegacionEscena3741 != null) {
            navegacionEscena3741.setVelocidad(fMax);
        }
        this.limite = i;
        GpsConduccion3718 gpsConduccion3718 = this.gps;
        if (gpsConduccion3718 != null) {
            gpsConduccion3718.setLimite(i);
        }
        invalidate();
    }

    public void setUbicacion(Location location) {
        GpsConduccion3718 gpsConduccion3718 = this.gps;
        if (gpsConduccion3718 != null) {
            gpsConduccion3718.ubicacion(location);
        }
    }

    public boolean consumeSalida() {
        boolean z = this.salida;
        this.salida = false;
        return z;
    }

    public void pedirSalida() {
        this.salida = true;
    }

    @Override // android.view.View
    protected void onDetachedFromWindow() {
        this.adjunto = false;
        parar();
        NavegacionEscena3741 navegacionEscena3741 = this.navegacion;
        if (navegacionEscena3741 != null) {
            navegacionEscena3741.desadjuntar(this);
        } else {
            GpsConduccion3718 gpsConduccion3718 = this.gps;
            if (gpsConduccion3718 != null) {
                gpsConduccion3718.cerrar();
            }
        }
        /* v140: al desengancharse, el mapa 3D se destruye. */
        cerrarMapa3d();
        super.onDetachedFromWindow();
    }

    @Override // android.view.View
    protected void onWindowVisibilityChanged(int i) {
        super.onWindowVisibilityChanged(i);
        if (i == 0) {
            arrancar();
        } else {
            parar();
        }
    }

    @Override // android.view.View
    public void setVisibility(int i) {
        super.setVisibility(i);
        if (i == 0) {
            arrancar();
        } else {
            parar();
        }
    }

    private void arrancar() {
        if (this.adjunto && getVisibility() == 0 && getWindowVisibility() == 0 && !this.visibleFrame) {
            this.visibleFrame = true;
            this.ultimoFrame = 0L;
            this.ultimoDibujo3743 = 0L;
            Choreographer.getInstance().postFrameCallback(this.frame);
        }
    }

    private void parar() {
        if (this.visibleFrame) {
            Choreographer.getInstance().removeFrameCallback(this.frame);
            this.visibleFrame = false;
        }
    }

    private float dp(float f) {
        return f * getResources().getDisplayMetrics().density;
    }

    private void fill(int i) {
        this.p.setStyle(Paint.Style.FILL);
        this.p.setColor(i);
    }

    private void stroke(int i, float f) {
        this.p.setStyle(Paint.Style.STROKE);
        this.p.setStrokeWidth(f);
        this.p.setColor(i);
        this.p.setStrokeCap(Paint.Cap.ROUND);
    }

    private void texto(String str, float f, float f2, float f3, int i, Paint.Align align) {
        fill(i);
        this.p.setTextSize(f3);
        this.p.setTypeface(Typeface.DEFAULT_BOLD);
        this.p.setTextAlign(align);
        this.p.setShader(null);
        canvasText(str, f, f2);
    }

    private void canvasText(String str, float f, float f2) {
        Canvas canvas = this.canvas;
        if (canvas != null) {
            canvas.drawText(str, f, f2, this.p);
        }
    }

    private void round(float f, float f2, float f3, float f4, float f5, int i) {
        fill(i);
        this.r.set(f, f2, f3, f4);
        Canvas canvas = this.canvas;
        if (canvas != null) {
            canvas.drawRoundRect(this.r, f5, f5, this.p);
        }
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        this.canvas = canvas;
        float width = getWidth();
        float height = getHeight();
        if (width <= 0.0f || height <= 0.0f) {
            return;
        }
        float fMin = Math.min(width / 1280.0f, height / 720.0f);
        float f = height * 0.42f;
        EscenaAzul3726.fondo(canvas, this.p, width, height, f);
        edificios(canvas, width, height, f, fMin);
        arboles(canvas, width, height, f, fMin);
        carretera(canvas, width, height, f, fMin);
        /* P2 (B4): el tráfico decorativo solo se dibuja si el ajuste está activo. */
        if (Tema.traficoDecorativo(getContext())) {
            trafico(canvas, width, height, f, fMin);
        }
        /* El coche va centrado en su carril (el derecho): se usa el punto 0.75 del
           ancho de la calzada a la altura del coche, en lugar de un 0.60 fijo que
           lo pegaba al borde derecho. Así sigue centrado también en las curvas. */
        float fCocheY = height * 0.8f;
        float fCoche = Math.max(0.0f, Math.min(1.0f, (fCocheY - f) / ((height * 0.985f) - f)));
        byd(canvas, roadX(0.75f, fCoche, width), fCocheY, width * 0.045f, fMin);
        hud(canvas, width, height, fMin);
        NavegacionEscena3741 navegacionEscena3741 = this.navegacion;
        if (navegacionEscena3741 != null) {
            navegacionEscena3741.dibujar(canvas, width, height, this.p, -13058568);
        }
        actualizarMapa3d(canvas);
        this.canvas = null;
    }

    /* v140: coloca y alimenta el mapa 3D del panel. Si MapLibre no arranca,
       `mapa3d` es null y todo sigue como antes (mapa dibujado a mano). */
    private void actualizarMapa3d(Canvas canvas) {
        try {
            /* GPS apagado: el mapa 3D se oculta y se destruye (su caja se va con
               él). Al encender, `mapa3d` es null y la rama de abajo lo recrea en
               cuanto la escena vuelva a dar el rectángulo del mapa. */
            if (this.navegacion != null && this.navegacion.gpsApagado()) {
                if (this.mapa3d != null) {
                    try {
                        this.mapa3d.visible(false);
                    } catch (Throwable ignorado) {
                    }
                    /* Destruir fuera del ciclo de dibujo: hacerlo aquí mismo
                       causa NullPointerException en el árbol de vistas de
                       Android. Lo diferimos al siguiente frame. */
                    mapaDestruirHandler.removeCallbacks(destruirMapa3dRunnable);
                    mapaDestruirHandler.post(destruirMapa3dRunnable);
                }
                return;
            }
            /* GPS encendido: cancelar destrucción pendiente si la hubiera. */
            mapaDestruirHandler.removeCallbacks(destruirMapa3dRunnable);
            if (this.mapa3d == null) {
                if (this.navegacion == null || !(getContext() instanceof Activity)) {
                    return;
                }
                RectF donde = this.navegacion.rectMapaVisible;
                if (donde.width() < dp(60.0f) || donde.height() < dp(40.0f)) {
                    return;
                }
                /* v146: la caja NO puede colgar de `raiz`, porque esta pantalla
                   se sube al frente en cada fotograma (`bringToFront`) y la
                   dejaría debajo. Va en el contenedor de la ventana, hermana de
                   `raiz`, donde nada la tapa. Mismo origen de coordenadas. */
                ViewGroup anfitrion = null;
                try {
                    View contenido = getRootView().findViewById(android.R.id.content);
                    if (contenido instanceof ViewGroup) {
                        anfitrion = (ViewGroup) contenido;
                    }
                } catch (Throwable ignorado) {
                }
                if (anfitrion == null && (getParent() instanceof ViewGroup)) {
                    anfitrion = (ViewGroup) getParent();
                }
                if (anfitrion == null) {
                    return;
                }
                this.mapa3d = new MiniMapa3D((Activity) getContext());
                this.mapa3d.iniciar(anfitrion, donde);
                this.ultimoMapa3d = 0L;
            }
            /* v141: primero se le da la posición; solo se enseña cuando el mapa
               tiene estilo y destino. Si no, el panel sigue con el mapa de
               siempre en vez de quedarse en negro. */
            long ahora = SystemClock.uptimeMillis();
            if (ahora - this.ultimoMapa3d >= 700) {
                this.ultimoMapa3d = ahora;
                this.mapa3d.actualizar(this.gps);
            }
            if (this.navegacion != null) {
                this.mapa3d.colocar(this.navegacion.rectMapaVisible);
            }
            boolean ver = isShown() && getVisibility() == 0 && this.navegacion != null
                    && this.mapa3d.listo();
            this.mapa3d.visible(ver);
            if (this.navegacion != null) {
                this.navegacion.mapaExternoActivo = ver;
            }
        } catch (Throwable ignorado) {
            // sin mapa 3D, el panel se queda como estaba
        }
    }

    private float roadL(float f, float f2) {
        float f3 = (this.curva * 0.1f) + 0.455f;
        return f2 * (f3 + ((0.28f - f3) * f));
    }

    private float roadR(float f, float f2) {
        float f3 = (this.curva * 0.1f) + 0.485f;
        return f2 * (f3 + ((0.72f - f3) * f));
    }

    private float roadX(float f, float f2, float f3) {
        return roadL(f2, f3) + ((roadR(f2, f3) - roadL(f2, f3)) * f);
    }

    private float roadY(float f, float f2, float f3) {
        return f3 + (((f2 * 0.985f) - f3) * f);
    }

    private void carretera(Canvas canvas, float f, float f2, float f3, float f4) {
        this.path.reset();
        this.path.moveTo(roadL(0.0f, f), f3);
        this.path.lineTo(roadR(0.0f, f), f3);
        this.path.lineTo(roadR(1.0f, f), f2);
        this.path.lineTo(roadL(1.0f, f), f2);
        this.path.close();
        fill(-11116858);
        canvas.drawPath(this.path, this.p);
        stroke(-723208, Math.max(2.0f, 4.0f * f4));
        canvas.drawLine(roadL(0.0f, f), f3, roadL(1.0f, f), f2, this.p);
        canvas.drawLine(roadR(0.0f, f), f3, roadR(1.0f, f), f2, this.p);
        fill(-1117708);
        for (int i = 0; i < 9; i++) {
            float f5 = ((this.distancia * 0.018f) + (i / 9.0f)) % 1.0f;
            float f6 = f5 * f5;
            float fMin = Math.min(1.0f, 0.035f + f6 + (0.025f * f6));
            float fRoadX = roadX(0.5f, f6, f);
            float fRoadX2 = roadX(0.5f, fMin, f);
            float fRoadY = roadY(f6, f2, f3);
            float fRoadY2 = roadY(fMin, f2, f3);
            float f7 = ((f6 * 5.0f) + 1.2f) * f4;
            this.path.reset();
            this.path.moveTo(fRoadX - f7, fRoadY);
            this.path.lineTo(fRoadX + f7, fRoadY);
            this.path.lineTo(fRoadX2 + f7, fRoadY2);
            this.path.lineTo(fRoadX2 - f7, fRoadY2);
            this.path.close();
            canvas.drawPath(this.path, this.p);
        }
    }

    private void hud(Canvas canvas, float f, float f2, float f3) {
        GpsConduccion3718 gpsConduccion3718;
        int i = 0;
        /* P3 (C2): textos ya formateados en setDatos; aquí solo se dibujan. */
        round(f - dp(170.0f), dp(12.0f), f - dp(12.0f), dp(96.0f), dp(14.0f), -869778822);
        texto(this.txtVelocidadHud, f - dp(120.0f), dp(58.0f), dp(34.0f), -1, Paint.Align.CENTER);
        texto("km/h", f - dp(120.0f), dp(82.0f), dp(13.0f), -2300166, Paint.Align.CENTER);
        float fDp = f - dp(54.0f);
        float fDp2 = dp(54.0f);
        float fDp3 = dp(32.0f);
        fill(this.limite > 0.0f ? -1 : -2630170);
        canvas.drawCircle(fDp, fDp2, fDp3, this.p);
        stroke(this.limite > 0.0f ? -2544326 : -6642252, dp(6.0f));
        canvas.drawCircle(fDp, fDp2, fDp3 - dp(3.0f), this.p);
        texto(this.txtLimiteHud, fDp, dp(10.0f) + fDp2, dp(26.0f), -15656921, Paint.Align.CENTER);
        if (this.navegacion == null && (gpsConduccion3718 = this.gps) != null) {
            gpsConduccion3718.dibujar(canvas, f, f2, f3, this.p);
        }
        botonesLayout(f, f2, f3);
        while (true) {
            RectF[] rectFArr = this.botones;
            if (i >= rectFArr.length) {
                return;
            }
            if (botonVisible(i)) {
                RectF rectF = rectFArr[i];
                float f6 = rectF.left;
                float f7 = rectF.top;
                float f8 = rectF.right;
                float f9 = rectF.bottom;
                float fDp4 = dp(12.0f);
                round(f6, f7, f8, f9, fDp4, 0);
                UiBotones3743.pegatina(canvas, rectF, fDp4);
                texto(this.etiquetas[i], rectF.centerX(), dp(6.0f) + rectF.centerY(), i < 5 ? dp(14.0f) : dp(16.0f), -1, Paint.Align.CENTER);
                i++;
            } else {
                i++;
            }
        }
    }

    /* v126: qué botones existen en pantalla. */
    private boolean botonVisible(int i) {
        if (i == 3 || i == 9) {
            return false;
        }
        return i >= 5 || !debeOcultarSecundarios3742();
    }

    private void botonesLayout(float f, float f2, float f3) {
        float fDp = dp(104.0f);
        float fDp2 = dp(44.0f);
        float fDp3 = dp(12.0f);
        float f4 = 0.3f * f2;
        /* P1 (A4): sin datos reales de neumáticos se salta el botón 3 y los
           demás ocupan su hueco; el resto de la escena no cambia. */
        int slot = 0;
        for (int i = 0; i < 5; i++) {
            if (!botonVisible(i)) {
                this.botones[i].setEmpty();
                continue;
            }
            float f5 = slot;
            this.botones[i].set(fDp3, ((dp(8.0f) + fDp2) * f5) + f4, fDp3 + fDp, (f5 * (dp(8.0f) + fDp2)) + f4 + fDp2);
            slot++;
        }
        float fDp4 = dp(60.0f);
        float fDp5 = dp(this.velocidad < 15.0f ? 52.0f : 44.0f);
        float fDp6 = dp(8.0f);
        int abajo = 0;
        for (int i2 = 5; i2 < 11; i2++) {
            if (botonVisible(i2)) {
                abajo++;
            }
        }
        float f6 = (f - ((abajo * fDp4) + ((abajo - 1) * fDp6))) / 2.0f;
        float fDp7 = (f2 - fDp5) - dp(8.0f);
        int hueco = 0;
        for (int i3 = 5; i3 < 11; i3++) {
            if (!botonVisible(i3)) {
                this.botones[i3].setEmpty();
                continue;
            }
            float f7 = (hueco * (fDp4 + fDp6)) + f6;
            this.botones[i3].set(f7, fDp7, f7 + fDp4, fDp7 + fDp5);
            hueco++;
        }
    }

    @Override // android.view.View
    public boolean onTouchEvent(MotionEvent motionEvent) {
        NavegacionEscena3741 navegacionEscena3741;
        int action = motionEvent.getAction();
        if (action == 0) {
            this.ultimoToqueConduccion3742 = SystemClock.uptimeMillis();
        }
        float x = motionEvent.getX();
        float y = motionEvent.getY();
        if (action == 1 && this.acciones != null) {
            float x2 = motionEvent.getX();
            float y2 = motionEvent.getY();
            int i = 0;
            while (i < this.botones.length) {
                if (!botonVisible(i)) {
                    i++;
                } else {
                    if (this.botones[i].contains(x2, y2)) {
                        switch (i) {
                            case 0:
                                buscarDestino();
                                break;
                            case 1:
                                Context context = getContext();
                                if (context instanceof MainActivity) {
                                    ((MainActivity) context).abrirMusicaConduccion3732();
                                }
                                break;
                            case 2:
                                this.acciones.consumo();
                                break;
                            case 3:
                                this.acciones.neumaticos();
                                break;
                            case 4:
                                this.acciones.telefono();
                                break;
                            case 5:
                                Context context2 = getContext();
                                if (context2 instanceof MainActivity) {
                                    ((MainActivity) context2).salirConduccion3718();
                                }
                                break;
                            case 6:
                                this.acciones.split();
                                break;
                            case 7:
                                this.acciones.apps();
                                break;
                            case 8:
                                this.acciones.ajustes();
                                break;
                            case 9:
                                this.acciones.musica();
                                break;
                            case 10:
                                this.acciones.siguiente();
                                break;
                        }
                        performClick();
                        return true;
                    }
                    i++;
                }
            }
        }
        if (action != 1 || (navegacionEscena3741 = this.navegacion) == null || !navegacionEscena3741.manejarToque(x, y)) {
            return true;
        }
        performClick();
        return true;
    }

    @Override // android.view.View
    public boolean performClick() {
        super.performClick();
        return true;
    }
}
