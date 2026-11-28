package com.nebulosa.carlauncher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import java.util.Locale;

/* JADX INFO: loaded from: classes.dex */
public class CarreteraAnimadaView extends View {
    private static final long INTERVALO_MS = 33;
    private static final double RECORRIDO_POR_SEGUNDO = 12.0d;
    private int acento;
    private final Runnable bucle;
    private boolean bucleActivo;
    private final RectF destinoSprite;
    private float distanciaRadarM;
    private double distanciaVisual;
    /** Fondo activo (índice de Tema.FONDOS), para colocar la carroza en cada pared. */
    private int fondo;
    /* v123: curvatura de la ruta suavizada (-1 izquierda … +1 derecha). */
    private float curvaSuave;
    private float curvaObjetivo;
    private final Handler handler;
    private boolean integradaDracula;
    private boolean modoTrasero;
    private int limiteViaKmh;
    private NavegacionEscena3741 navegacion;
    private final Paint pintor;
    private final RectF rectAviso;
    private final Rect rectSprite;
    private final Path rutaMurcielago;
    private final RectF sombra;
    private Bitmap spriteByd;
    private final Bitmap[] spriteCarrozaGalopeFrames;
    private Bitmap spriteCarrozaParada;
    private Bitmap spriteCarrozaTrasera;
    private Bitmap spriteCoche;
    /* v174: coche blanco del cluster nocturno (coche «idéntico» a la foto). */
    private Bitmap spriteBlanco;
    private boolean temaClaro;
    private final Paint texto;
    private long ultimoInstante;
    private boolean usarMph;
    private int vehiculoAnimado;
    private float velocidadKmh;

    private Bitmap spriteActual() {
        Bitmap bitmapFrameGalopeActual;
        if (esNocheCarretera()) {
            if (this.spriteBlanco == null) {
                this.spriteBlanco = cargarRecurso(R.drawable.coche_blanco_noche);
            }
            if (this.spriteBlanco != null) {
                return this.spriteBlanco;
            }
        }
        if (!this.integradaDracula) {
            return this.vehiculoAnimado != 1 ? this.spriteByd : this.spriteCarrozaTrasera;
        }
        this.vehiculoAnimado = 1;
        if (this.modoTrasero) {
            if (this.spriteCarrozaTrasera == null) {
                this.spriteCarrozaTrasera = cargarRecurso(R.drawable.carroza_trasera_transparente);
            }
            return this.spriteCarrozaTrasera;
        }
        if (this.velocidadKmh > 0.7f && (bitmapFrameGalopeActual = frameGalopeActual()) != null) {
            return bitmapFrameGalopeActual;
        }
        Bitmap bitmap = this.spriteCarrozaParada;
        return bitmap == null ? this.spriteCarrozaTrasera : bitmap;
    }

    @Override // android.view.View
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        NavegacionEscena3741 navegacionEscena3741 = this.navegacion;
        if (navegacionEscena3741 != null) {
            navegacionEscena3741.adjuntar(this);
        }
        iniciarBucle();
    }

    @Override // android.view.View
    protected void onDetachedFromWindow() {
        NavegacionEscena3741 navegacionEscena3741 = this.navegacion;
        if (navegacionEscena3741 != null) {
            navegacionEscena3741.desadjuntar(this);
        }
        detenerBucle();
        super.onDetachedFromWindow();
    }

    @Override // android.view.View
    public boolean onTouchEvent(MotionEvent motionEvent) {
        NavegacionEscena3741 navegacionEscena3741 = this.navegacion;
        if (navegacionEscena3741 == null) {
            return false;
        }
        int actionMasked = motionEvent.getActionMasked();
        float x = motionEvent.getX();
        float y = motionEvent.getY();
        if (actionMasked == 0) {
            return navegacionEscena3741.zonaTactilCompacto(x, y);
        }
        if (actionMasked == 1) {
            return navegacionEscena3741.manejarToqueCompacto(x, y);
        }
        return false;
    }

    @Override // android.view.View
    protected void onVisibilityChanged(View view, int i) {
        super.onVisibilityChanged(view, i);
        if (i == 0) {
            iniciarBucle();
        } else {
            detenerBucle();
        }
    }

    @Override // android.view.View
    protected void onWindowVisibilityChanged(int i) {
        super.onWindowVisibilityChanged(i);
        if (i == 0) {
            iniciarBucle();
        } else {
            detenerBucle();
        }
    }

    public void setNavegacion(NavegacionEscena3741 navegacionEscena3741) {
        this.navegacion = navegacionEscena3741;
        if (navegacionEscena3741 != null) {
            navegacionEscena3741.adjuntar(this);
            setClickable(true);
            setFocusable(true);
        } else {
            setClickable(false);
        }
        invalidate();
    }

    static /* synthetic */ boolean access$002(CarreteraAnimadaView carreteraAnimadaView, boolean z) {
        carreteraAnimadaView.bucleActivo = z;
        return z;
    }

    static double access$318(CarreteraAnimadaView carreteraAnimadaView, double d) {
        double d2 = carreteraAnimadaView.distanciaVisual + d;
        carreteraAnimadaView.distanciaVisual = d2;
        return d2;
    }

    public CarreteraAnimadaView(Context context) {
        super(context);
        this.spriteCarrozaGalopeFrames = new Bitmap[6];
        this.vehiculoAnimado = 0;
        this.rutaMurcielago = new Path();
        this.pintor = new Paint(1);
        this.texto = new Paint(1);
        this.rectSprite = new Rect();
        this.destinoSprite = new RectF();
        this.sombra = new RectF();
        this.rectAviso = new RectF();
        this.handler = new Handler(Looper.getMainLooper());
        this.acento = -13722650;
        this.temaClaro = true;
        this.limiteViaKmh = -1;
        this.distanciaRadarM = -1.0f;
        this.bucle = new Runnable() { // from class: com.nebulosa.carlauncher.CarreteraAnimadaView.1
            /* JADX WARN: Unreachable blocks removed: 1, instructions: 5 */
            @Override // java.lang.Runnable
            public void run() {
                if (CarreteraAnimadaView.this.bucleActivo) {
                    long jUptimeMillis = SystemClock.uptimeMillis();
                    if (CarreteraAnimadaView.this.ultimoInstante > 0) {
                        CarreteraAnimadaView carreteraAnimadaView = CarreteraAnimadaView.this;
                        double dMax = Math.max(0.0d, ((double) carreteraAnimadaView.velocidadKmh) / 90.0d);
                        if (CarreteraAnimadaView.this.integradaDracula) {
                            dMax = Math.max(0.38d, dMax);
                        }
                        CarreteraAnimadaView.access$318(carreteraAnimadaView, Math.min(2.2d, dMax) * CarreteraAnimadaView.RECORRIDO_POR_SEGUNDO * Math.min(0.1d, (jUptimeMillis - CarreteraAnimadaView.this.ultimoInstante) / 1000.0d));
                    }
                    CarreteraAnimadaView.this.ultimoInstante = jUptimeMillis;
                    CarreteraAnimadaView.this.invalidate();
                    CarreteraAnimadaView.this.handler.postDelayed(this, CarreteraAnimadaView.INTERVALO_MS);
                }
            }
        };
        preparar();
    }

    public CarreteraAnimadaView(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
        this.spriteCarrozaGalopeFrames = new Bitmap[6];
        this.vehiculoAnimado = 0;
        this.rutaMurcielago = new Path();
        this.pintor = new Paint(1);
        this.texto = new Paint(1);
        this.rectSprite = new Rect();
        this.destinoSprite = new RectF();
        this.sombra = new RectF();
        this.rectAviso = new RectF();
        this.handler = new Handler(Looper.getMainLooper());
        this.acento = -13722650;
        this.temaClaro = true;
        this.limiteViaKmh = -1;
        this.distanciaRadarM = -1.0f;
        this.bucle = new Runnable() { // from class: com.nebulosa.carlauncher.CarreteraAnimadaView.2
            /* JADX WARN: Unreachable blocks removed: 1, instructions: 5 */
            @Override // java.lang.Runnable
            public void run() {
                if (CarreteraAnimadaView.this.bucleActivo) {
                    long jUptimeMillis = SystemClock.uptimeMillis();
                    if (CarreteraAnimadaView.this.ultimoInstante > 0) {
                        CarreteraAnimadaView carreteraAnimadaView = CarreteraAnimadaView.this;
                        double dMax = Math.max(0.0d, ((double) carreteraAnimadaView.velocidadKmh) / 90.0d);
                        if (CarreteraAnimadaView.this.integradaDracula) {
                            dMax = Math.max(0.38d, dMax);
                        }
                        CarreteraAnimadaView.access$318(carreteraAnimadaView, Math.min(2.2d, dMax) * CarreteraAnimadaView.RECORRIDO_POR_SEGUNDO * Math.min(0.1d, (jUptimeMillis - CarreteraAnimadaView.this.ultimoInstante) / 1000.0d));
                    }
                    CarreteraAnimadaView.this.ultimoInstante = jUptimeMillis;
                    CarreteraAnimadaView.this.invalidate();
                    CarreteraAnimadaView.this.handler.postDelayed(this, CarreteraAnimadaView.INTERVALO_MS);
                }
            }
        };
        preparar();
    }

    public CarreteraAnimadaView(Context context, AttributeSet attributeSet, int i) {
        super(context, attributeSet, i);
        this.spriteCarrozaGalopeFrames = new Bitmap[6];
        this.vehiculoAnimado = 0;
        this.rutaMurcielago = new Path();
        this.pintor = new Paint(1);
        this.texto = new Paint(1);
        this.rectSprite = new Rect();
        this.destinoSprite = new RectF();
        this.sombra = new RectF();
        this.rectAviso = new RectF();
        this.handler = new Handler(Looper.getMainLooper());
        this.acento = -13722650;
        this.temaClaro = true;
        this.limiteViaKmh = -1;
        this.distanciaRadarM = -1.0f;
        this.bucle = new Runnable() { // from class: com.nebulosa.carlauncher.CarreteraAnimadaView.3
            /* JADX WARN: Unreachable blocks removed: 1, instructions: 5 */
            @Override // java.lang.Runnable
            public void run() {
                if (CarreteraAnimadaView.this.bucleActivo) {
                    long jUptimeMillis = SystemClock.uptimeMillis();
                    if (CarreteraAnimadaView.this.ultimoInstante > 0) {
                        CarreteraAnimadaView carreteraAnimadaView = CarreteraAnimadaView.this;
                        double dMax = Math.max(0.0d, ((double) carreteraAnimadaView.velocidadKmh) / 90.0d);
                        if (CarreteraAnimadaView.this.integradaDracula) {
                            dMax = Math.max(0.38d, dMax);
                        }
                        CarreteraAnimadaView.access$318(carreteraAnimadaView, Math.min(2.2d, dMax) * CarreteraAnimadaView.RECORRIDO_POR_SEGUNDO * Math.min(0.1d, (jUptimeMillis - CarreteraAnimadaView.this.ultimoInstante) / 1000.0d));
                    }
                    CarreteraAnimadaView.this.ultimoInstante = jUptimeMillis;
                    CarreteraAnimadaView.this.invalidate();
                    CarreteraAnimadaView.this.handler.postDelayed(this, CarreteraAnimadaView.INTERVALO_MS);
                }
            }
        };
        preparar();
    }

    private void preparar() {
        setBackgroundColor(0);
        setClickable(false);
        setFocusable(false);
        cargarSprite();
        this.texto.setTypeface(Typeface.DEFAULT_BOLD);
        this.texto.setShadowLayer(dp(3.0f), 0.0f, dp(1.5f), -1342177280);
        setContentDescription("Coche animado sobre el fondo, velocidad 0");
    }

    private void cargarSprite() {
        Bitmap bitmapCargarRecurso = cargarRecurso(R.drawable.coche_trasero_transparente);
        this.spriteByd = bitmapCargarRecurso;
        this.spriteCoche = bitmapCargarRecurso;
        this.spriteBlanco = cargarRecurso(R.drawable.coche_blanco_noche);
    }

    /* v174: en la pantalla nueva el coche es el blanco del cluster. */
    private boolean esNocheCarretera() {
        return this.fondo == Tema.FONDO_NOCHE_CARRETERA;
    }

    private Bitmap cargarRecurso(int i) {
        try {
            BitmapFactory.Options options = new BitmapFactory.Options();
            int i2 = 1;
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeResource(getResources(), i, options);
            while (true) {
                int i3 = i2 * 2;
                if (options.outWidth / i3 < 720) {
                    options.inJustDecodeBounds = false;
                    options.inSampleSize = i2;
                    return BitmapFactory.decodeResource(getResources(), i, options);
                }
                i2 = i3;
            }
        } catch (Exception unused) {
            return null;
        }
    }

    public void setVehiculoAnimado(int i, boolean z) {
        int i2 = i == 1 ? 1 : 0;
        if (z) {
            i2 = 1;
        }
        this.vehiculoAnimado = i2;
        boolean z2 = z && i2 == 1;
        this.integradaDracula = z2;
        if (!z2) {
            this.modoTrasero = false;
        }
        if (i2 == 1) {
            if (z2 && this.modoTrasero) {
                if (this.spriteCarrozaTrasera == null) {
                    this.spriteCarrozaTrasera = cargarRecurso(R.drawable.carroza_trasera_transparente);
                }
            } else if (z2) {
                if (this.spriteCarrozaParada == null) {
                    this.spriteCarrozaParada = cargarRecurso(R.drawable.carroza_oblicua_parada);
                }
                int[] iArr = {R.drawable.carroza_oblicua_galope_0, R.drawable.carroza_oblicua_galope_1, R.drawable.carroza_oblicua_galope_2, R.drawable.carroza_oblicua_galope_3, R.drawable.carroza_oblicua_galope_4, R.drawable.carroza_oblicua_galope_5};
                for (int i3 = 0; i3 < 6; i3++) {
                    Bitmap[] bitmapArr = this.spriteCarrozaGalopeFrames;
                    if (bitmapArr[i3] == null) {
                        bitmapArr[i3] = cargarRecurso(iArr[i3]);
                    }
                }
            } else if (this.spriteCarrozaTrasera == null) {
                this.spriteCarrozaTrasera = cargarRecurso(R.drawable.carroza_trasera_transparente);
            }
        }
        this.spriteCoche = spriteActual();
        iniciarBucle();
    }

    /* Vista trasera de la carroza (Drácula II): sprite de espaldas centrado
       en el camino, sin galope lateral ni rayas de suelo. */
    public void setFondo(int i) {
        if (this.fondo != i) {
            this.fondo = i;
            invalidate();
        }
    }

    public void setModoTrasero(boolean z) {
        if (this.modoTrasero == z) {
            return;
        }
        this.modoTrasero = z;
        if (z && this.spriteCarrozaTrasera == null) {
            this.spriteCarrozaTrasera = cargarRecurso(R.drawable.carroza_trasera_transparente);
        }
        this.spriteCoche = spriteActual();
        iniciarBucle();
        invalidate();
    }

    private Bitmap frameGalopeActual() {
        int length = this.spriteCarrozaGalopeFrames.length;
        if (length == 0) {
            return null;
        }
        int iFloor = (int) (((long) Math.floor(Math.abs(this.distanciaVisual) * 1.45d)) % ((long) length));
        for (int i = 0; i < length; i++) {
            Bitmap bitmap = this.spriteCarrozaGalopeFrames[(iFloor + i) % length];
            if (bitmap != null) {
                return bitmap;
            }
        }
        return null;
    }

    public void setColores(int i, boolean z) {
        this.acento = i;
        this.temaClaro = z;
        invalidate();
    }

    public void setAvisosCarretera(int i, float f) {
        if (i < 5 || i > 180) {
            i = -1;
        }
        if (Float.isNaN(f) || Float.isInfinite(f) || f < 0.0f || f > 1500.0f) {
            f = -1.0f;
        }
        boolean z = i != this.limiteViaKmh || Math.abs(f - this.distanciaRadarM) >= 1.0f;
        this.limiteViaKmh = i;
        this.distanciaRadarM = f;
        if (z) {
            if (this.velocidadKmh > 0.7f) {
                iniciarBucle();
            } else {
                invalidate();
            }
        }
    }

    public void setVelocidadKmh(float f, boolean z) {
        float fMax = 0.0f;
        if (!Float.isNaN(f) && !Float.isInfinite(f)) {
            fMax = Math.max(0.0f, Math.min(260.0f, f));
        }
        boolean z2 = Math.abs(fMax - this.velocidadKmh) >= 0.5f || this.usarMph != z;
        this.velocidadKmh = fMax;
        this.usarMph = z;
        this.spriteCoche = spriteActual();
        if (z2) {
            if (z) {
                fMax *= 0.621371f;
            }
            setContentDescription("Coche animado sobre el fondo, velocidad " + Math.round(fMax) + (this.usarMph ? " millas por hora" : " kilómetros por hora"));
        }
        iniciarBucle();
    }

    private void iniciarBucle() {
        if (this.integradaDracula && this.velocidadKmh <= 0.7f) {
            detenerBucle();
            invalidate();
        } else if (isAttachedToWindow() && getVisibility() == 0 && getWindowVisibility() == 0 && !this.bucleActivo) {
            this.bucleActivo = true;
            this.ultimoInstante = 0L;
            this.handler.removeCallbacks(this.bucle);
            this.handler.post(this.bucle);
        }
    }

    private void detenerBucle() {
        this.bucleActivo = false;
        this.ultimoInstante = 0L;
        this.handler.removeCallbacks(this.bucle);
    }

    @Override // android.view.View
    protected void onMeasure(int i, int i2) {
        setMeasuredDimension(resolverMedida(i, Math.round(dp(330.0f))), resolverMedida(i2, Math.round(dp(260.0f))));
    }

    private int resolverMedida(int i, int i2) {
        int mode = View.MeasureSpec.getMode(i);
        int size = View.MeasureSpec.getSize(i);
        if (mode == 1073741824) {
            return size;
        }
        return mode == Integer.MIN_VALUE ? Math.min(i2, size) : i2;
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        float fMin;
        float f;
        float f2;
        float f3;
        float fMin2;
        float fSin;
        super.onDraw(canvas);
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        actualizarCurva();
        this.pintor.setAlpha(255);
        this.texto.setAlpha(255);
        Bitmap bitmapSpriteActual = spriteActual();
        this.spriteCoche = bitmapSpriteActual;
        float width2 = bitmapSpriteActual != null ? ((float) bitmapSpriteActual.getWidth()) / ((float) bitmapSpriteActual.getHeight()) : 1.16f;
        if (esNocheCarretera()) {
            /* v174: coche blanco centrado y bajo, sobre el asfalto del fondo;
               un poco más grande que el BYD porque es el protagonista. */
            float fN = width;
            f3 = fN * 0.5f;
            fMin2 = Math.min(0.72f * fN, height * 0.66f * width2);
            f2 = 0.93f;
        } else if (this.integradaDracula && this.modoTrasero) {
            float f4t = width;
            /* v171: Drácula II (vista trasera, «carrito de culo»): la carroza
               va más a la izquierda para quedar centrada sobre el camino. */
            f3 = xSegunPantalla(0.38f, f4t);
            fMin2 = Math.min(0.62f * f4t, height * 0.66f * width2);
            f2 = 0.94f;
        } else if (this.integradaDracula && this.fondo == 12) {
            /* v124: pared nueva «Drácula III» (carretera al pie del castillo). La
               carroza va en el centro, sobre el asfalto del primer plano. */
            float f4 = width;
            f3 = xSegunPantalla(0.44f, f4);
            fMin2 = Math.min(0.86f * f4, height * 0.60f * width2);
            f2 = 0.962f;
        } else if (this.integradaDracula) {
            float f4 = width;
            /* v105: la carroza va SOBRE el camino de piedras del fondo (que está
               hacia la mitad izquierda-centro), no en el centro del lienzo ni
               desplazada a la derecha. La posición se toma de la pantalla, no
               del tamaño de esta vista, que va con márgenes. */
            f3 = xSegunPantalla(0.46f, f4);
            fMin2 = Math.min(0.93f * f4, height * 0.82f * width2);
            f2 = 0.995f;
        } else {
            if (this.vehiculoAnimado == 1) {
                float f5 = width;
                fMin = Math.min(0.64f * f5, height * 0.72f * width2);
                f = f5 * 0.5f;
                f2 = 0.865f;
            } else {
                float f6 = width;
                fMin = Math.min(0.64f * f6, height * 0.63f * width2);
                f = f6 * 0.5f;
                f2 = 0.815f;
            }
            f3 = f;
            fMin2 = fMin;
        }
        float f7 = fMin2 / width2;
        if (!this.integradaDracula || this.velocidadKmh > 0.7f) {
            fSin = ((float) Math.sin(((this.distanciaVisual % 4.0d) / 4.0d) * 3.141592653589793d * 2.0d)) * dp(this.integradaDracula ? 3.2f : 1.15f);
        } else {
            fSin = 0.0f;
        }
        float f8 = fSin;
        float f9 = height;
        float f10 = (f2 * f9) - f8;
        float f11 = f10 - f7;
        if (esNocheCarretera()) {
            dibujarRayasNocheSuaves(canvas, width, height, f3, f10 - (0.30f * f7), f9 * 1.02f);
        } else if (!this.integradaDracula) {
            dibujarRayasSuelo(canvas, width, height, f3, f10 - (0.38f * f7), f9 * 1.035f);
        }
        if (esNocheCarretera()) {
            dibujarSombraNoche(canvas, f3, f10, fMin2, f7);
        } else if (this.integradaDracula) {
            dibujarSombraIntegrada(canvas, f3 - (fMin2 / 2.0f), f11, fMin2, f7, f10);
        } else {
            dibujarSombraCoche(canvas, f3, fMin2, f10 + dp(2.0f), f8);
        }
        /* v126: el polvo va ANTES del sprite; si no, cae encima de las patas.
           Se deja ya calculado el hueco del sprite para que el polvo sepa dónde va. */
        this.destinoSprite.set(f3 - (fMin2 / 2.0f), f11, f3 + (fMin2 / 2.0f), f11 + f7);
        if (!this.modoTrasero) {
            dibujarPolvoCarroza(canvas);
        }
        dibujarCoche(canvas, f3, f11, fMin2, f7);
        if (this.vehiculoAnimado == 1 && bitmapSpriteActual != null) {
            float f12 = this.modoTrasero ? f3 : (this.integradaDracula ? this.destinoSprite.left + (0.16f * fMin2) : f3 - (0.34f * fMin2));
            boolean z = this.integradaDracula && !this.modoTrasero;
            AnimacionDracula3718.murcielago(canvas, f12, f11 + (f7 * (z ? 0.1f : 0.05f)), dp(z ? 31.0f : 27.0f));
        }
        dibujarAvisos(canvas, width, height, f3, f11, fMin2);
        NavegacionEscena3741 navegacionEscena3741 = this.navegacion;
        if (navegacionEscena3741 != null) {
            navegacionEscena3741.dibujarCompacto(canvas, getWidth(), getHeight(), this.pintor, 0);
        }
    }

    /* v105: x de la vista que corresponde a una fracción del ANCHO DE PANTALLA. */
    private float xSegunPantalla(float fraccion, float anchoVista) {
        try {
            if (getParent() instanceof View) {
                View padre = (View) getParent();
                int anchoPadre = padre.getWidth();
                if (anchoPadre > 0) {
                    float x = (fraccion * anchoPadre) - getLeft();
                    float minimo = anchoVista * 0.18f;
                    float maximo = anchoVista * 0.82f;
                    return Math.max(minimo, Math.min(maximo, x));
                }
            }
        } catch (Throwable unused) {
        }
        return anchoVista * fraccion;
    }

    private void dibujarRayasSuelo(Canvas canvas, int i, int i2, float f, float f2, float f3) {
        float f4 = i;
        float fMax = Math.max(dp(4.0f), 0.018f * f4);
        float f5 = f4 * 0.6f;
        dibujarSerie(canvas, f, f2, f3, fMax, f5, -0.72f, -1, true);
        dibujarSerie(canvas, f, f2, f3, fMax, f5, 0.72f, -1, true);
        dibujarSerie(canvas, f, f2, f3, fMax, f5, -1.08f, this.acento, false);
        dibujarSerie(canvas, f, f2, f3, fMax, f5, 1.08f, this.acento, false);
        this.pintor.setStyle(Paint.Style.STROKE);
        this.pintor.setStrokeCap(Paint.Cap.ROUND);
        double d = this.distanciaVisual;
        double dFloor = d - Math.floor(d);
        for (int i3 = 0; i3 < 5; i3++) {
            double d2 = (((double) i3) + dFloor) / 5.0d;
            if (d2 >= 0.42d && d2 < 1.0d) {
                float fYSuelo = ySuelo(d2, f2, f3);
                float fMitadSuelo = mitadSuelo(d2, fMax, f5);
                this.pintor.setColor(Color.argb((int) ((((double) (Math.min(1.0f, this.velocidadKmh / 100.0f) * 125.0f)) * d2) + 95.0d), Color.red(this.acento), Color.green(this.acento), Color.blue(this.acento)));
                this.pintor.setStrokeWidth(dp((float) ((d2 * 1.4d) + 0.7d)));
                float f6 = fMitadSuelo * 0.25f;
                float dv = desvioCurva(d2);
                canvas.drawLine(f - f6 + dv, fYSuelo, f + f6 + dv, fYSuelo, this.pintor);
            }
        }
        this.pintor.setAlpha(255);
    }

    private void dibujarSerie(Canvas canvas, float f, float f2, float f3, float f4, float f5, float f6, int i, boolean z) {
        int i2 = z ? 9 : 8;
        double d = z ? 0.085d : 0.058d;
        double d2 = this.distanciaVisual;
        double dFloor = d2 - Math.floor(d2);
        float fMin = Math.min(1.0f, Math.max(0.0f, this.velocidadKmh / 110.0f));
        this.pintor.setStyle(Paint.Style.STROKE);
        this.pintor.setStrokeCap(Paint.Cap.ROUND);
        int i3 = 0;
        while (i3 < i2) {
            double d3 = (((double) i3) + dFloor) / ((double) i2);
            int i4 = i2;
            double d4 = d;
            double dMin = Math.min(1.0d, d3 + d);
            if (d3 >= 0.03d && d3 < 1.0d) {
                float fYSuelo = ySuelo(d3, f2, f3);
                float fYSuelo2 = ySuelo(dMin, f2, f3);
                float fMitadSuelo = f + (mitadSuelo(d3, f4, f5) * f6) + desvioCurva(d3);
                float fMitadSuelo2 = f + (mitadSuelo(dMin, f4, f5) * f6) + desvioCurva(dMin);
                float fDp = dp((float) ((z ? 1.0d : 0.8d) + ((z ? 6.8d : 4.8d) * d3)));
                int i5 = (int) ((30.0d * d3) + 225.0d);
                int i6 = (int) (((d3 * 65.0d) + 190.0d) * ((double) ((0.18f * fMin) + 0.82f)));
                if (!z) {
                    i5 = i6;
                }
                this.pintor.setColor(Color.argb(Math.min(165, i5), 0, 18, 34));
                this.pintor.setStrokeWidth(dp(1.2f) + fDp);
                canvas.drawLine(fMitadSuelo, fYSuelo + dp(1.0f), fMitadSuelo2, fYSuelo2 + dp(1.0f), this.pintor);
                this.pintor.setColor(Color.argb(i5, Color.red(i), Color.green(i), Color.blue(i)));
                this.pintor.setStrokeWidth(fDp);
                canvas.drawLine(fMitadSuelo, fYSuelo, fMitadSuelo2, fYSuelo2, this.pintor);
            }
            i3++;
            i2 = i4;
            d = d4;
        }
        this.pintor.setAlpha(255);
    }

    /* v123: la calzada se tuerce siguiendo la ruta. La curvatura viene de los
       próximos 300 m (NavegacionEscena3741.curvatura()) y se suaviza aquí para
       que no tiemble al pasar de una recta a una curva. */
    private void actualizarCurva() {
        float objetivo = 0.0f;
        try {
            if (this.navegacion != null) {
                objetivo = this.navegacion.curvatura();
            }
        } catch (Throwable ignorado) {
            objetivo = 0.0f;
        }
        this.curvaObjetivo = objetivo;
        this.curvaSuave += (objetivo - this.curvaSuave) * 0.07f;
        if (Math.abs(this.curvaSuave) < 0.004f) {
            this.curvaSuave = 0.0f;
        }
    }

    /** Cuánto se desplaza la calzada en horizontal a una profundidad 0..1. */
    private float desvioCurva(double d) {
        if (this.curvaSuave == 0.0f) {
            return 0.0f;
        }
        double profundidad = Math.min(1.0d, Math.max(0.0d, d));
        return (float) (((double) (this.curvaSuave * getWidth() * 0.34f))
                * Math.pow(profundidad, 1.5d));
    }

    private float ySuelo(double d, float f, float f2) {
        return (float) (((double) f) + (((double) (f2 - f)) * Math.pow(d, 1.85d)));
    }

    private float mitadSuelo(double d, float f, float f2) {
        return (float) (((double) f) + (((double) (f2 - f)) * Math.pow(d, 1.22d)));
    }

    private void dibujarSombraIntegrada(Canvas canvas, float f, float f2, float f3, float f4, float f5) {
        this.pintor.setStyle(Paint.Style.FILL);
        this.pintor.setShader(null);
        dibujarContacto(canvas, f + (0.19f * f3), f5 - (0.082f * f4), f3 * 0.36f, f4 * 0.055f, 92);
        float f6 = f3 * 0.22f;
        dibujarContacto(canvas, f + (0.38f * f3), f5 - (0.095f * f4), f6, f4 * 0.047f, 104);
        float f7 = f + (0.73f * f3);
        dibujarContacto(canvas, f7, f5 - (0.006f * f4), f3 * 0.52f, f4 * 0.068f, 118);
        dibujarContacto(canvas, f + f6, f5 - (0.08f * f4), f3 * 0.2f, f4 * 0.028f, 72);
        dibujarContacto(canvas, f7, f5 - (0.004f * f4), f3 * 0.32f, f4 * 0.034f, 82);
        this.pintor.setAlpha(255);
    }

    private void dibujarContacto(Canvas canvas, float f, float f2, float f3, float f4, int i) {
        this.pintor.setColor(Color.argb(i, 0, 0, 0));
        float f5 = f3 / 2.0f;
        float f6 = f4 / 2.0f;
        this.sombra.set(f - f5, f2 - f6, f + f5, f2 + f6);
        canvas.drawOval(this.sombra, this.pintor);
    }

    private void dibujarSombraCoche(Canvas canvas, float f, float f2, float f3, float f4) {
        float fAbs = ((Math.abs(f4) / dp(90.0f)) + 0.9f) * f2;
        float fMax = Math.max(dp(10.0f), f2 * 0.075f);
        this.pintor.setStyle(Paint.Style.FILL);
        this.pintor.setShader(null);
        this.pintor.setColor(1711277328);
        float f5 = fAbs / 2.0f;
        float f6 = fMax / 2.0f;
        this.sombra.set(f - f5, f3 - f6, f + f5, f3 + f6);
        canvas.drawOval(this.sombra, this.pintor);
        this.pintor.setColor(855638016);
        this.sombra.inset(-dp(5.0f), -dp(3.0f));
        canvas.drawOval(this.sombra, this.pintor);
    }

    private void dibujarCoche(Canvas canvas, float f, float f2, float f3, float f4) {
        if (this.spriteCoche == null) {
            return;
        }
        float f5 = f3 / 2.0f;
        this.destinoSprite.set(f - f5, f2, f + f5, f2 + f4);
        this.rectSprite.set(0, 0, this.spriteCoche.getWidth(), this.spriteCoche.getHeight());
        this.pintor.setStyle(Paint.Style.FILL);
        this.pintor.setShader(null);
        this.pintor.setColor(-1);
        this.pintor.setAlpha(255);
        this.pintor.setFilterBitmap(true);
        /* v127: en Drácula III las ruedas del carro giran. Como van pintadas
           dentro del sprite estático de la carroza, no se pueden hacer girar
           por separado; se aplica una rotación suave al sprite basada en el
           movimiento para dar la sensación de que el carro va rodando. */
        boolean espejo = this.fondo == 12 && this.integradaDracula;
        float rotacionRuedas = this.integradaDracula && this.fondo == 12
                ? ((float) Math.sin(this.distanciaVisual * 0.9d) * 5.0f)
                : 0.0f;
        if (espejo) {
            canvas.save();
            canvas.scale(-1.0f, 1.0f, f, f2 + (f4 * 0.5f));
            canvas.rotate(rotacionRuedas, f, f2 + f4 * 0.5f);
        } else if (rotacionRuedas != 0.0f) {
            canvas.save();
            canvas.rotate(rotacionRuedas, f, f2 + f4 * 0.5f);
        }
        canvas.drawBitmap(this.spriteCoche, this.rectSprite, this.destinoSprite, this.pintor);
        if (espejo || rotacionRuedas != 0.0f) {
            canvas.restore();
        }
        if (this.vehiculoAnimado == 0) {
            float f6 = f2 + (f4 * 0.402f);
            float f7 = f3 * 0.055f;
            float f8 = this.destinoSprite.left + f7;
            float f9 = this.destinoSprite.right - f7;
            float fSin = this.velocidadKmh > 0.7f ? (((float) Math.sin(this.distanciaVisual * 3.141592653589793d)) * 0.18f) + 0.82f : 0.9f;
            this.pintor.setStyle(Paint.Style.STROKE);
            this.pintor.setStrokeCap(Paint.Cap.ROUND);
            this.pintor.setColor(Color.argb(Math.round(34.0f * fSin), 255, 28, 42));
            this.pintor.setStrokeWidth(dp(5.2f));
            canvas.drawLine(f8, f6, f9, f6, this.pintor);
            this.pintor.setColor(Color.argb(Math.round(fSin * 58.0f), 255, 75, 82));
            this.pintor.setStrokeWidth(dp(2.1f));
            canvas.drawLine(f8, f6, f9, f6, this.pintor);
        }
        this.pintor.setAlpha(255);
    }

    private void dibujarAvisos(Canvas canvas, int i, int i2, float f, float f2, float f3) {
        String strReplace;
        int iRound;
        boolean z = this.limiteViaKmh > 0;
        float f4 = this.distanciaRadarM;
        boolean z2 = f4 >= 0.0f && f4 <= 1000.0f;
        if (z || z2) {
            this.texto.setShadowLayer(0.0f, 0.0f, 0.0f, 0);
            this.pintor.setShader(null);
            this.pintor.setStrokeCap(Paint.Cap.ROUND);
            float fMax = z ? Math.max(dp(13.0f), Math.min(dp(20.0f), i * 0.058f)) : 0.0f;
            float fMin = z2 ? Math.min(dp(78.0f), Math.max(dp(56.0f), i * 0.21f)) : 0.0f;
            float fDp = dp(27.0f);
            float fDp2 = dp(6.0f);
            float f5 = fMax * 2.0f;
            float f6 = f5 + fMin + ((z && z2) ? fDp2 : 0.0f);
            float fMax2 = Math.max(dp(4.0f), Math.min(f - (f6 / 2.0f), Math.max(dp(4.0f), (i - f6) - dp(4.0f))));
            float fMax3 = Math.max(dp(17.0f), Math.min(f2 - dp(11.0f), i2 * 0.19f));
            if (z) {
                float f7 = fMax2 + fMax;
                if (this.velocidadKmh > this.limiteViaKmh + 1.0f) {
                    float fSin = (((float) Math.sin(((this.distanciaVisual % 2.0d) / 2.0d) * 3.141592653589793d * 2.0d)) * 0.5f) + 0.5f;
                    this.pintor.setStyle(Paint.Style.STROKE);
                    this.pintor.setColor(Color.argb(Math.round(fSin * 80.0f) + 80, 255, 32, 48));
                    this.pintor.setStrokeWidth(dp(2.6f));
                    canvas.drawCircle(f7, fMax3, dp(2.6f) + fMax, this.pintor);
                }
                this.pintor.setStyle(Paint.Style.FILL);
                this.pintor.setColor(-1);
                canvas.drawCircle(f7, fMax3, fMax, this.pintor);
                this.pintor.setStyle(Paint.Style.STROKE);
                this.pintor.setColor(-1826029);
                this.pintor.setStrokeWidth(Math.max(dp(3.2f), 0.26f * fMax));
                canvas.drawCircle(f7, fMax3, fMax - (this.pintor.getStrokeWidth() / 2.0f), this.pintor);
                if (this.usarMph) {
                    iRound = Math.round(this.limiteViaKmh * 0.621371f);
                } else {
                    iRound = this.limiteViaKmh;
                }
                String strValueOf = String.valueOf(iRound);
                this.texto.setTextAlign(Paint.Align.CENTER);
                this.texto.setColor(-15656921);
                this.texto.setTextSize((strValueOf.length() >= 3 ? 0.78f : 0.94f) * fMax);
                canvas.drawText(strValueOf, f7, (this.texto.getTextSize() * 0.35f) + fMax3, this.texto);
                if (!z2) {
                    fDp2 = 0.0f;
                }
                fMax2 += f5 + fDp2;
            }
            if (z2) {
                boolean z3 = this.distanciaRadarM <= 250.0f;
                float f8 = fDp / 2.0f;
                this.rectAviso.set(fMax2, fMax3 - f8, fMin + fMax2, f8 + fMax3);
                this.pintor.setStyle(Paint.Style.FILL);
                this.pintor.setColor(z3 ? -1750963 : -11930);
                canvas.drawRoundRect(this.rectAviso, dp(8.0f), dp(8.0f), this.pintor);
                this.pintor.setStyle(Paint.Style.STROKE);
                this.pintor.setColor(-15458261);
                this.pintor.setStrokeWidth(dp(1.2f));
                canvas.drawRoundRect(this.rectAviso, dp(8.0f), dp(8.0f), this.pintor);
                int i3 = z3 ? -1 : -15458261;
                float fDp3 = this.rectAviso.left + dp(5.0f);
                float fDp4 = fMax3 - dp(5.5f);
                this.pintor.setStyle(Paint.Style.FILL);
                this.pintor.setColor(i3);
                canvas.drawRoundRect(new RectF(fDp3, fDp4, dp(16.0f) + fDp3, dp(11.0f) + fDp4), dp(2.6f), dp(2.6f), this.pintor);
                this.pintor.setColor(z3 ? -1750963 : -11930);
                canvas.drawCircle(dp(8.0f) + fDp3, dp(5.5f) + fDp4, dp(3.2f), this.pintor);
                this.pintor.setColor(i3);
                canvas.drawCircle(dp(8.0f) + fDp3, fDp4 + dp(5.5f), dp(1.5f), this.pintor);
                if (this.distanciaRadarM >= 950.0f) {
                    strReplace = String.format(Locale.US, "%.1f km", Float.valueOf(this.distanciaRadarM / 1000.0f)).replace('.', ',');
                } else {
                    strReplace = Math.round(this.distanciaRadarM) + " m";
                }
                this.texto.setTextAlign(Paint.Align.LEFT);
                this.texto.setColor(i3);
                this.texto.setTextSize(dp(9.0f));
                canvas.drawText("RADAR", dp(20.0f) + fDp3, fMax3 - dp(1.0f), this.texto);
                this.texto.setTextSize(dp(9.5f));
                canvas.drawText(strReplace, fDp3 + dp(20.0f), fMax3 + dp(9.5f), this.texto);
            }
            this.texto.setShadowLayer(dp(3.0f), 0.0f, dp(1.5f), -1342177280);
            this.pintor.setAlpha(255);
            this.texto.setAlpha(255);
        }
    }

    private void dibujarMurcielago(Canvas canvas, float f, float f2, float f3) {
        float fSin = (this.velocidadKmh > 0.7f ? (float) Math.sin(this.distanciaVisual * 10.0d) : 0.18f) * f3 * 0.13f;
        float fSin2 = f + (this.velocidadKmh > 0.7f ? ((float) Math.sin(this.distanciaVisual * 3.2d)) * f3 * 0.1f : 0.0f);
        float f4 = f2 - (0.35f * fSin);
        this.rutaMurcielago.reset();
        this.rutaMurcielago.moveTo(fSin2, f4);
        float f5 = 0.18f * f3;
        float f6 = (f4 - (0.26f * f3)) - fSin;
        float f7 = 0.38f * f3;
        float f8 = (f4 - (0.3f * f3)) - fSin;
        float f9 = 0.52f * f3;
        float f10 = (f4 - f5) - fSin;
        this.rutaMurcielago.cubicTo(fSin2 - f5, f6, fSin2 - f7, f8, fSin2 - f9, f10);
        float f11 = 0.37f * f3;
        float f12 = (0.03f * f3) + f4;
        this.rutaMurcielago.lineTo(fSin2 - f11, f12);
        float f13 = 0.24f * f3;
        float f14 = f4 - (0.06f * f3);
        this.rutaMurcielago.lineTo(fSin2 - f13, f14);
        float f15 = 0.13f * f3;
        float f16 = f4 + (0.08f * f3);
        this.rutaMurcielago.lineTo(fSin2 - f15, f16);
        float f17 = 0.045f * f3;
        float f18 = f4 + (0.01f * f3);
        this.rutaMurcielago.lineTo(fSin2 - f17, f18);
        float f19 = f3 * 0.035f;
        float f20 = f4 - (0.16f * f3);
        this.rutaMurcielago.lineTo(fSin2 - f19, f20);
        this.rutaMurcielago.lineTo(fSin2, f4 - (0.095f * f3));
        this.rutaMurcielago.lineTo(fSin2 + f19, f20);
        this.rutaMurcielago.lineTo(f17 + fSin2, f18);
        this.rutaMurcielago.lineTo(f15 + fSin2, f16);
        this.rutaMurcielago.lineTo(f13 + fSin2, f14);
        this.rutaMurcielago.lineTo(f11 + fSin2, f12);
        this.rutaMurcielago.lineTo(f9 + fSin2, f10);
        this.rutaMurcielago.cubicTo(fSin2 + f7, f8, fSin2 + f5, f6, fSin2, f4);
        this.rutaMurcielago.close();
        this.pintor.setStyle(Paint.Style.FILL);
        this.pintor.setShader(null);
        this.pintor.setColor(Color.argb(238, 7, 9, 14));
        canvas.drawPath(this.rutaMurcielago, this.pintor);
        canvas.drawCircle(fSin2, f4 - f19, 0.075f * f3, this.pintor);
        this.pintor.setAlpha(255);
    }

    private void dibujarPolvoCarroza(Canvas canvas) {
        char c = 1;
        if (this.vehiculoAnimado == 1) {
            float f = this.velocidadKmh;
            if (f <= 0.7f || this.spriteCoche == null) {
                return;
            }
            float f2 = 1.0f;
            float fMin = Math.min(1.0f, f / 80.0f);
            this.pintor.setStyle(Paint.Style.FILL);
            this.pintor.setShader(null);
            float fDp = this.destinoSprite.bottom - dp(2.0f);
            if (this.integradaDracula) {
                /* v126: solo detrás del carro; las patas de los caballos no llevan polvo. */
                float[][] fArr = {new float[]{0.355f, 0.91f, 4.4f}, new float[]{0.465f, 0.885f, 1.3f}, new float[]{0.605f, 0.9f, 5.2f}, new float[]{0.745f, 0.92f, 3.3f}};
                int i = 0;
                while (i < 4) {
                    /* Con la pared en espejo (fondo 12) la carroza va volteada: el
                       polvo tiene que voltearse igual que ella. */
                    float fraccion = this.fondo == 12 ? 1.0f - fArr[i][0] : fArr[i][0];
                    float fWidth = this.destinoSprite.left + (this.destinoSprite.width() * fraccion);
                    float fHeight = this.destinoSprite.top + (this.destinoSprite.height() * fArr[i][c]);
                    int i2 = 0;
                    while (i2 < 4) {
                        double d = (((this.distanciaVisual * ((((double) fMin) * 1.7d) + 1.4d)) + ((double) fArr[i][2])) + (((double) i2) * 1.71d)) % 6.283185307179586d;
                        float f3 = (float) (d / 6.283185307179586d);
                        float fDp2 = (dp((28.0f * f3) + 10.0f) * (fMin + 0.6f)) + fWidth;
                        int i3 = i;
                        float fSin = (fHeight - ((float) (Math.sin(d) * ((double) dp(6.0f))))) + (dp(7.0f) * f3);
                        int iRound = Math.round((f2 - f3) * ((82.0f * fMin) + 54.0f));
                        this.pintor.setColor(Color.argb(Math.min(70, iRound / 2), 96, 88, 78));
                        canvas.drawCircle(fDp2, fSin, dp((f3 * 4.6f) + 2.0f), this.pintor);
                        if (i2 == 1) {
                            this.pintor.setColor(Color.argb(Math.min(90, (iRound / 2) + 24), 118, 108, 94));
                            canvas.drawCircle(fDp2 + dp(3.0f), fSin - dp(4.0f), dp(1.1f), this.pintor);
                        }
                        i2++;
                        i = i3;
                        f2 = 1.0f;
                    }
                    i++;
                    c = 1;
                    f2 = 1.0f;
                }
            } else {
                float f4 = (this.destinoSprite.left + this.destinoSprite.right) / 2.0f;
                for (int i4 = 0; i4 < 18; i4++) {
                    double d2 = ((this.distanciaVisual * ((((double) fMin) * 1.8d) + 1.5d)) + (((double) i4) * 0.91d)) % 6.283185307179586d;
                    float f5 = (float) (d2 / 6.283185307179586d);
                    float fWidth2 = (((i4 % 3) - 1) * this.destinoSprite.width() * ((0.2f * f5) + 0.13f)) + f4 + (((i4 % 5) - 2) * dp(4.0f));
                    float fSin2 = (fDp - ((float) (Math.sin(d2) * ((double) dp(5.0f))))) + (dp(12.0f) * f5);
                    int iRound2 = Math.round((1.0f - f5) * ((88.0f * fMin) + 58.0f));
                    this.pintor.setColor(Color.argb(iRound2, 154, 137, 112));
                    canvas.drawCircle(fWidth2, fSin2, dp((f5 * 5.0f) + 2.2f), this.pintor);
                    if (i4 % 4 == 0) {
                        this.pintor.setColor(Color.argb(Math.min(220, iRound2 + 52), 105, 96, 84));
                        canvas.drawCircle(fWidth2 + dp(3.0f), fSin2 - dp(5.0f), dp(1.2f), this.pintor);
                    }
                }
            }
            this.pintor.setAlpha(255);
        }
    }

    private float dp(float f) {
        return f * getResources().getDisplayMetrics().density;
    }

    /* v174: la foto del cluster ya trae la calzada dibujada, así que solo se
       insinúan las líneas (sin el «carril de neón» del BYD) para dar velocidad. */
    private void dibujarRayasNocheSuaves(Canvas canvas, int i, int i2, float f, float f2, float f3) {
        float ancho = i;
        float grosor = Math.max(dp(2.0f), 0.010f * ancho);
        float separacion = ancho * 0.55f;
        float intensidad = Math.min(1.0f, Math.max(0.0f, this.velocidadKmh / 110.0f));
        dibujarSerieNoche(canvas, f, f2, f3, grosor, separacion, -0.62f, intensidad);
        dibujarSerieNoche(canvas, f, f2, f3, grosor, separacion, 0.62f, intensidad);
    }

    private void dibujarSerieNoche(Canvas canvas, float f, float f2, float f3, float f4, float f5, float f6, float intensidad) {
        int pasos = 10;
        double d = this.distanciaVisual;
        double resto = d - Math.floor(d);
        this.pintor.setStyle(Paint.Style.STROKE);
        this.pintor.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i < pasos; i++) {
            double t = (((double) i) + resto) / ((double) pasos);
            double fin = Math.min(1.0d, t + 0.055d);
            if (t < 0.04d || t >= 1.0d) {
                continue;
            }
            float y1 = ySuelo(t, f2, f3);
            float y2 = ySuelo(fin, f2, f3);
            float x1 = f + (mitadSuelo(t, f4, f5) * f6);
            float x2 = f + (mitadSuelo(fin, f4, f5) * f6);
            int alfa = (int) Math.min(120.0d, (25.0d + (95.0d * t)) * (0.35f + (0.65f * intensidad)));
            this.pintor.setColor(Color.argb(alfa, 232, 238, 245));
            this.pintor.setStrokeWidth(Math.max(dp(1.0f), f4 * (0.35f + (0.9f * (float) t))));
            canvas.drawLine(x1, y1, x2, y2, this.pintor);
        }
        this.pintor.setAlpha(255);
    }

    /* Sombra de contacto del coche blanco: una elipse suave bajo los neumáticos. */
    private void dibujarSombraNoche(Canvas canvas, float centro, float base, float ancho, float alto) {
        this.pintor.setStyle(Paint.Style.FILL);
        this.pintor.setShader(null);
        dibujarContacto(canvas, centro, base - (0.012f * alto), ancho * 0.82f, alto * 0.055f, 150);
        dibujarContacto(canvas, centro, base - (0.004f * alto), ancho * 0.52f, alto * 0.03f, 190);
        this.pintor.setAlpha(255);
    }
}
