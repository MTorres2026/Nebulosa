package com.nebulosa.carlauncher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import java.util.Calendar;

/* JADX INFO: loaded from: classes.dex */
public class FondoNebulosaView extends View {
    private boolean carreteraCargada;
    private final RectF destinoFoto;
    private Bitmap foto;
    private Bitmap fotoCarretera;
    private LinearGradient gradRespaldo;
    private boolean modoCarretera;
    private final Paint paint;
    private int periodoCarreteraCargado;
    private int preset;
    private int presetCargado;
    private final Rect rectFoto;
    private final Paint sombra;
    private LinearGradient velo;
    private LinearGradient veloCarretera;

    private static int conAlpha(int i, int i2) {
        return (i & 16777215) | (i2 << 24);
    }

    public void setPreset(int i) {
        int width;
        try {
            i = FondosUsuario.normalizar(getContext(), i);
        } catch (Throwable th) {
        }
        this.preset = i;
        this.gradRespaldo = null;
        this.velo = null;
        if (this.presetCargado != i && (width = getWidth()) > 0) {
            cargarFoto(width);
        }
        invalidate();
    }

    public FondoNebulosaView(Context context) {
        super(context);
        this.preset = 0;
        this.presetCargado = -1;
        this.periodoCarreteraCargado = -1;
        this.paint = new Paint(2);
        this.sombra = new Paint();
        this.rectFoto = new Rect();
        this.destinoFoto = new RectF();
    }

    public FondoNebulosaView(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
        this.preset = 0;
        this.presetCargado = -1;
        this.periodoCarreteraCargado = -1;
        this.paint = new Paint(2);
        this.sombra = new Paint();
        this.rectFoto = new Rect();
        this.destinoFoto = new RectF();
    }

    public void setModoCarretera(boolean z) {
        if (this.modoCarretera == z) {
            if (z) {
                actualizarCarreteraPorHora();
            }
            invalidate();
        } else {
            this.modoCarretera = z;
            this.veloCarretera = null;
            if (z) {
                actualizarCarreteraPorHora();
            }
            invalidate();
        }
    }

    public void actualizarCarreteraPorHora() {
        if (!this.modoCarretera || getWidth() <= 0) {
            return;
        }
        int iPeriodoSegunHora = periodoSegunHora();
        if (this.carreteraCargada && this.fotoCarretera != null && iPeriodoSegunHora == this.periodoCarreteraCargado) {
            return;
        }
        cargarFotoCarretera(getWidth());
    }

    private static int periodoSegunHora() {
        int i = Calendar.getInstance().get(11);
        if (i >= 6 && i < 11) {
            return 0;
        }
        if (i < 11 || i >= 18) {
            return (i < 18 || i >= 21) ? 3 : 2;
        }
        return 1;
    }

    private static int recursoCarretera(int i) {
        if (i == 0) {
            return R.drawable.fondo_carretera_manana;
        }
        if (i == 1) {
            return R.drawable.fondo_carretera_dia;
        }
        if (i == 2) {
            return R.drawable.fondo_carretera_tarde;
        }
        return R.drawable.fondo_carretera_animacion;
    }

    private void cargarFotoCarretera(int i) {
        int iPeriodoSegunHora = periodoSegunHora();
        int iRecursoCarretera = recursoCarretera(iPeriodoSegunHora);
        try {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeResource(getResources(), iRecursoCarretera, options);
            int i2 = 1;
            while (true) {
                int i3 = i2 * 2;
                if (options.outWidth / i3 < Math.max(480, i)) {
                    break;
                } else {
                    i2 = i3;
                }
            }
            options.inJustDecodeBounds = false;
            options.inSampleSize = i2;
            Bitmap bitmapDecodeResource = BitmapFactory.decodeResource(getResources(), iRecursoCarretera, options);
            this.fotoCarretera = bitmapDecodeResource;
            boolean z = bitmapDecodeResource != null;
            this.carreteraCargada = z;
            if (!z) {
                iPeriodoSegunHora = -1;
            }
            this.periodoCarreteraCargado = iPeriodoSegunHora;
        } catch (Exception unused) {
            this.fotoCarretera = null;
            this.carreteraCargada = false;
            this.periodoCarreteraCargado = -1;
        }
    }

    private void cargarFoto(int i) {
        int i2 = this.preset;
        if (i2 >= 1000) {
            this.foto = FondosUsuario.cargarVista(getContext(), i2, i);
            this.presetCargado = this.preset;
            return;
        }
        try {
            int iRecursoFondo = Tema.recursoFondo(this.preset);
            BitmapFactory.Options options = new BitmapFactory.Options();
            int i3 = 1;
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeResource(getResources(), iRecursoFondo, options);
            while (true) {
                int i4 = i3 * 2;
                if (options.outWidth / i4 < Math.max(480, i)) {
                    options.inJustDecodeBounds = false;
                    options.inSampleSize = i3;
                    this.foto = BitmapFactory.decodeResource(getResources(), iRecursoFondo, options);
                    this.presetCargado = this.preset;
                    return;
                }
                i3 = i4;
            }
        } catch (Exception unused) {
            this.foto = null;
            this.presetCargado = -1;
        }
    }

    @Override // android.view.View
    protected void onSizeChanged(int i, int i2, int i3, int i4) {
        super.onSizeChanged(i, i2, i3, i4);
        this.velo = null;
        this.veloCarretera = null;
        this.gradRespaldo = null;
        if (this.presetCargado != this.preset) {
            cargarFoto(i);
        }
        if (this.modoCarretera) {
            actualizarCarreteraPorHora();
        }
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int width = getWidth();
        int height = getHeight();
        if (width == 0 || height == 0) {
            return;
        }
        if (this.modoCarretera) {
            Bitmap bitmap = this.fotoCarretera;
            if (bitmap != null) {
                float f = width;
                float f2 = height;
                float fMax = Math.max(f / bitmap.getWidth(), f2 / this.fotoCarretera.getHeight());
                float width2 = this.fotoCarretera.getWidth() * fMax;
                float height2 = this.fotoCarretera.getHeight() * fMax;
                float f3 = (f - width2) / 2.0f;
                float f4 = f2 - height2;
                this.destinoFoto.set(f3, f4, width2 + f3, height2 + f4);
                this.rectFoto.set(0, 0, this.fotoCarretera.getWidth(), this.fotoCarretera.getHeight());
                this.paint.setShader(null);
                this.paint.setAlpha(255);
                canvas.drawBitmap(this.fotoCarretera, this.rectFoto, this.destinoFoto, this.paint);
                if (this.veloCarretera == null) {
                    this.veloCarretera = new LinearGradient(0.0f, 0.0f, f * 0.78f, 0.0f, -1509949440, 134217728, Shader.TileMode.CLAMP);
                }
                this.sombra.setShader(this.veloCarretera);
                canvas.drawRect(0.0f, 0.0f, f, f2, this.sombra);
                this.sombra.setShader(null);
                return;
            }
            this.paint.setShader(null);
            this.paint.setColor(-16313308);
            this.paint.setAlpha(255);
            canvas.drawRect(0.0f, 0.0f, width, height, this.paint);
            return;
        }
        Bitmap bitmap2 = this.foto;
        if (bitmap2 != null && this.presetCargado == this.preset) {
            float f5 = width;
            float f6 = height;
            float fMax2 = Math.max(f5 / bitmap2.getWidth(), f6 / this.foto.getHeight());
            float width3 = this.foto.getWidth() * fMax2;
            float height3 = this.foto.getHeight() * fMax2;
            float f7 = (f5 - width3) * 0.72f;
            float f8 = (f6 - height3) / 2.0f;
            this.destinoFoto.set(f7, f8, width3 + f7, height3 + f8);
            this.rectFoto.set(0, 0, this.foto.getWidth(), this.foto.getHeight());
            canvas.drawBitmap(this.foto, this.rectFoto, this.destinoFoto, this.paint);
            if (Tema.esClaroFondo(this.preset)) {
                return;
            }
            if (this.velo == null) {
                this.velo = new LinearGradient(0.0f, 0.0f, f5 * 0.82f, 0.0f, -1275068416, 301989888, Shader.TileMode.CLAMP);
            }
            this.sombra.setShader(this.velo);
            canvas.drawRect(0.0f, 0.0f, f5, f6, this.sombra);
            this.sombra.setShader(null);
            return;
        }
        int[] iArr = Tema.paleta(this.preset);
        if (this.gradRespaldo == null) {
            this.gradRespaldo = new LinearGradient(0.0f, 0.0f, width, height, new int[]{iArr[0], iArr[1], iArr[2]}, new float[]{0.0f, 0.55f, 1.0f}, Shader.TileMode.CLAMP);
        }
        this.paint.setShader(this.gradRespaldo);
        float f9 = width;
        float f10 = height;
        canvas.drawRect(0.0f, 0.0f, f9, f10, this.paint);
        this.paint.setShader(null);
        this.paint.setShader(new RadialGradient(f9 * 0.78f, f10 * 0.18f, Math.max(width, height) * 0.55f, conAlpha(iArr[3], 120), conAlpha(iArr[3], 0), Shader.TileMode.CLAMP));
        canvas.drawRect(0.0f, 0.0f, f9, f10, this.paint);
        this.paint.setShader(null);
    }
}
