package com.nebulosa.carlauncher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.location.Location;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/* JADX INFO: loaded from: classes4.dex */
final class MiniMapaRuta3741 {
    private final Map<String, Bitmap> cache;
    private final Context ctx;
    private final Path flecha;
    private final ExecutorService io;
    private final Paint p = new Paint(1);
    private final Set<String> pendientes;
    private final Runnable repintar;
    private final Path rutaPath;
    private final Paint txt;
    private boolean vistaCompleta;

    MiniMapaRuta3741(Context context, Runnable runnable) {
        Paint paint = new Paint(1);
        this.txt = paint;
        this.rutaPath = new Path();
        this.flecha = new Path();
        this.pendientes = Collections.synchronizedSet(new HashSet());
        this.io = Executors.newFixedThreadPool(2);
        this.ctx = context.getApplicationContext();
        this.repintar = runnable;
        this.cache = Collections.synchronizedMap(new LinkedHashMap<String, Bitmap>(64, 0.75f, true) { // from class: com.nebulosa.carlauncher.MiniMapaRuta3741.1
            @Override // java.util.LinkedHashMap
            protected boolean removeEldestEntry(Map.Entry<String, Bitmap> entry) {
                return size() > 80;
            }
        });
        paint.setTypeface(Typeface.DEFAULT_BOLD);
    }

    boolean vistaCompleta() {
        return this.vistaCompleta;
    }

    boolean alternarVista() {
        boolean z = !this.vistaCompleta;
        this.vistaCompleta = z;
        return z;
    }

    void cerrar() {
        this.io.shutdownNow();
        this.cache.clear();
    }

    void dibujar(Canvas canvas, RectF rectF, GpsConduccion3718 gpsConduccion3718, int i) {
        dibujar(canvas, rectF, gpsConduccion3718, i, true);
    }

    /* JADX WARN: Code duplicated, block: B:116:0x0452  */
    /* JADX WARN: Code duplicated, block: B:80:0x0258  */
    void dibujar(Canvas canvas, RectF rectF, GpsConduccion3718 gpsConduccion3718, int i, boolean z) {
        double dDestLon;
        double d;
        ArrayList<double[]> arrayList;
        double d2;
        double d3;
        int i2;
        boolean z2;
        int i3;
        float f;
        double dDistancia;
        float fRumboRuta;
        boolean z3;
        double dMundoY;
        int i4;
        float f2;
        boolean z4;
        double d4;
        float f3;
        float f4;
        float f5;
        Canvas canvas2;
        int i5;
        Canvas canvas3;
        boolean z5;
        float f6;
        int i6;
        float f7;
        int i7;
        double dMax;
        double dMin;
        double dMax2;
        double d5;
        double d6;
        double d7;
        int iSave = canvas.save();
        canvas.clipRect(rectF);
        this.p.setStyle(Paint.Style.FILL);
        this.p.setColor(-16051680);
        canvas.drawRect(rectF, this.p);
        Location locationUltima = gpsConduccion3718.ultima();
        char c = 0;
        boolean z6 = locationUltima != null;
        if (z6) {
            double latitude = locationUltima.getLatitude();
            dDestLon = locationUltima.getLongitude();
            d = latitude;
        } else if (gpsConduccion3718.tieneDestino()) {
            double dDestLat = gpsConduccion3718.destLat();
            dDestLon = gpsConduccion3718.destLon();
            d = dDestLat;
        } else {
            textoCentrado(canvas, rectF, "Esperando GPS…", 12.0f, -4799791);
            canvas.restoreToCount(iSave);
            return;
        }
        ArrayList<double[]> arrayListRuta = gpsConduccion3718.ruta();
        boolean z7 = this.vistaCompleta && arrayListRuta != null && arrayListRuta.size() > 1;
        if (z7) {
            int iMax = Math.max(1, arrayListRuta.size() / 400);
            double dMin2 = dDestLon;
            double dMax3 = dMin2;
            double dMax4 = d;
            int i8 = 0;
            z2 = z6;
            double d8 = dMax4;
            while (i8 < arrayListRuta.size()) {
                double[] dArr = arrayListRuta.get(i8);
                double dMin3 = Math.min(d8, dArr[c]);
                dMax4 = Math.max(dMax4, dArr[c]);
                dMin2 = Math.min(dMin2, dArr[1]);
                dMax3 = Math.max(dMax3, dArr[1]);
                i8 += iMax;
                d8 = dMin3;
                iSave = iSave;
                c = 0;
            }
            i2 = iSave;
            double d9 = d8;
            double d10 = dMax4;
            double d11 = dMin2;
            double d12 = dMax3;
            if (gpsConduccion3718.tieneDestino()) {
                double dMin4 = Math.min(d9, gpsConduccion3718.destLat());
                dMax2 = Math.max(d10, gpsConduccion3718.destLat());
                dMin = Math.min(d11, gpsConduccion3718.destLon());
                dMax = Math.max(d12, gpsConduccion3718.destLon());
                d5 = dMin4;
            } else {
                dMax = d12;
                dMin = d11;
                dMax2 = d10;
                d5 = d9;
            }
            double dNx = nx(dMin);
            double dNx2 = nx(dMax);
            double dNy = ny(dMax2);
            double dNy2 = ny(d5);
            int i9 = 16;
            while (true) {
                if (i9 < 3) {
                    d6 = dDestLon;
                    d7 = d;
                    i9 = 3;
                    break;
                }
                d6 = dDestLon;
                double d13 = 1 << i9;
                d7 = d;
                if ((dNx2 - dNx) * 256.0d * d13 <= ((double) rectF.width()) * 0.82d && (dNy2 - dNy) * 256.0d * d13 <= ((double) rectF.height()) * 0.82d) {
                    break;
                }
                i9--;
                dDestLon = d6;
                d = d7;
            }
            double d14 = 1 << i9;
            dMundoY = ((dNy + dNy2) / 2.0d) * 256.0d * d14;
            i4 = i9;
            arrayList = arrayListRuta;
            d2 = d6;
            d3 = d7;
            f2 = 0.0f;
            z4 = false;
            d4 = ((dNx + dNx2) / 2.0d) * 256.0d * d14;
        } else {
            arrayList = arrayListRuta;
            d2 = dDestLon;
            d3 = d;
            i2 = iSave;
            z2 = z6;
            if (!gpsConduccion3718.tieneDestino()) {
                i3 = 16;
                f = 0.0f;
                dDistancia = 1000.0d;
            } else if (gpsConduccion3718.restanteM() > 0.0d) {
                dDistancia = gpsConduccion3718.restanteM();
                i3 = 16;
                f = 0.0f;
            } else {
                i3 = 16;
                f = 0.0f;
                dDistancia = distancia(d3, d2, gpsConduccion3718.destLat(), gpsConduccion3718.destLon());
            }
            int iMax2 = Math.max(9, Math.min(i3, (int) Math.round(15.0d - (Math.log(Math.max(1.0d, dDistancia / 1000.0d)) / Math.log(2.0d)))));
            if (dDistancia < 600.0d) {
                iMax2 = i3;
            }
            if (gpsConduccion3718.tieneDestino() && arrayList != null && !arrayList.isEmpty()) {
                double dManiobraDistM = gpsConduccion3718.maniobraDistM();
                int iManiobraCodigo = gpsConduccion3718.maniobraCodigo();
                if (iManiobraCodigo != 0 && iManiobraCodigo != 10) {
                    if (dManiobraDistM < 160.0d) {
                        iMax2 = 17;
                    } else if (dManiobraDistM < 420.0d) {
                        iMax2 = Math.max(iMax2, i3);
                    }
                }
            }
            if (z2) {
                if (locationUltima.hasBearing() && locationUltima.getSpeed() > 0.7f) {
                    fRumboRuta = locationUltima.getBearing();
                    arrayList = arrayList;
                    d2 = d2;
                    d3 = d3;
                } else if (arrayList != null && arrayList.size() > 1) {
                    arrayList = arrayList;
                    d2 = d2;
                    d3 = d3;
                    fRumboRuta = rumboRuta(arrayList, d3, d2);
                } else {
                    fRumboRuta = f;
                }
                if (z || !z2) {
                    z3 = false;
                } else {
                    z3 = true;
                }
                double dMundoX = mundoX(d2, iMax2);
                dMundoY = mundoY(d3, iMax2);
                i4 = iMax2;
                f2 = fRumboRuta;
                z4 = z3;
                d4 = dMundoX;
            }
            fRumboRuta = f;
            if (z) {
                z3 = false;
            } else {
                z3 = false;
            }
            double dMundoX2 = mundoX(d2, iMax2);
            dMundoY = mundoY(d3, iMax2);
            i4 = iMax2;
            f2 = fRumboRuta;
            z4 = z3;
            d4 = dMundoX2;
        }
        float fWidth = (float) (d4 - (((double) rectF.width()) / 2.0d));
        float fHeight = (float) (dMundoY - (((double) rectF.height()) / 2.0d));
        float fWidth2 = rectF.width();
        float fHeight2 = rectF.height();
        if (z4) {
            float fHypot = (((float) Math.hypot(rectF.width(), rectF.height())) / 2.0f) + (dp() * 24.0f);
            double d15 = fHypot;
            f5 = (float) (d4 - d15);
            fWidth2 = fHypot * 2.0f;
            f3 = (float) (dMundoY - d15);
            f4 = fWidth2;
        } else {
            f3 = fHeight;
            f4 = fHeight2;
            f5 = fWidth;
        }
        double d16 = d2;
        int i10 = 1 << i4;
        double d17 = d4;
        int iFloor = (int) Math.floor(((double) (f5 + fWidth2)) / 256.0d);
        int iFloor2 = (int) Math.floor(((double) f3) / 256.0d);
        int iFloor3 = (int) Math.floor(((double) (f3 + f4)) / 256.0d);
        int iSave2 = canvas.save();
        canvas.clipRect(rectF);
        if (!z4) {
            canvas2 = canvas;
        } else {
            canvas2 = canvas;
            canvas2.translate(rectF.centerX(), rectF.centerY());
            canvas2.rotate(-f2);
            canvas2.translate(-rectF.centerX(), -rectF.centerY());
        }
        this.p.setFilterBitmap(true);
        this.p.setStyle(Paint.Style.FILL);
        boolean z8 = false;
        for (int iFloor4 = (int) Math.floor(((double) f5) / 256.0d); iFloor4 <= iFloor; iFloor4++) {
            int i11 = iFloor2;
            while (i11 <= iFloor3) {
                if (i11 < 0) {
                    i7 = iFloor;
                } else if (i11 >= i10) {
                    i7 = iFloor;
                } else {
                    i7 = iFloor;
                    Bitmap bitmapTesela = tesela(i4, ((iFloor4 % i10) + i10) % i10, i11);
                    if (bitmapTesela != null) {
                        canvas2.drawBitmap(bitmapTesela, (rectF.left + (iFloor4 * 256.0f)) - fWidth, (rectF.top + (i11 * 256.0f)) - fHeight, this.p);
                        z8 = true;
                    }
                }
                i11++;
                iFloor3 = iFloor3;
                iFloor = i7;
                fWidth = fWidth;
            }
        }
        if (arrayList != null) {
            char c2 = 1;
            if (arrayList.size() <= 1) {
                i5 = i;
                canvas3 = canvas2;
                z5 = z4;
            } else {
                this.rutaPath.reset();
                int iMax3 = Math.max(1, arrayList.size() / 1400);
                boolean z9 = true;
                int i12 = 0;
                while (i12 < arrayList.size()) {
                    double[] dArr2 = arrayList.get(i12);
                    boolean z10 = z4;
                    float fMundoX = (float) ((mundoX(dArr2[c2], i4) - d17) + ((double) rectF.centerX()));
                    float fMundoY = (float) ((mundoY(dArr2[0], i4) - dMundoY) + ((double) rectF.centerY()));
                    if (z9) {
                        this.rutaPath.moveTo(fMundoX, fMundoY);
                        z9 = false;
                    } else {
                        this.rutaPath.lineTo(fMundoX, fMundoY);
                    }
                    i12 += iMax3;
                    z4 = z10;
                    c2 = 1;
                }
                z5 = z4;
                double[] dArr3 = arrayList.get(arrayList.size() - 1);
                this.rutaPath.lineTo((float) ((mundoX(dArr3[1], i4) - d17) + ((double) rectF.centerX())), (float) ((mundoY(dArr3[0], i4) - dMundoY) + ((double) rectF.centerY())));
                this.p.setStyle(Paint.Style.STROKE);
                this.p.setStrokeCap(Paint.Cap.ROUND);
                this.p.setStrokeJoin(Paint.Join.ROUND);
                this.p.setColor(-1442115040);
                this.p.setStrokeWidth(dp() * 8.0f);
                canvas3 = canvas;
                canvas3.drawPath(this.rutaPath, this.p);
                i5 = i;
                this.p.setColor(i5);
                this.p.setStrokeWidth(dp() * 4.5f);
                canvas3.drawPath(this.rutaPath, this.p);
            }
        } else {
            i5 = i;
            canvas3 = canvas2;
            z5 = z4;
        }
        if (gpsConduccion3718.tieneDestino()) {
            float fMundoX2 = (float) ((mundoX(gpsConduccion3718.destLon(), i4) - d17) + ((double) rectF.centerX()));
            float fMundoY2 = (float) ((mundoY(gpsConduccion3718.destLat(), i4) - dMundoY) + ((double) rectF.centerY()));
            this.p.setStyle(Paint.Style.FILL);
            this.p.setColor(-1);
            canvas3.drawCircle(fMundoX2, fMundoY2, dp() * 7.5f, this.p);
            this.p.setColor(-680437);
            canvas3.drawCircle(fMundoX2, fMundoY2, dp() * 5.5f, this.p);
        }
        canvas3.restoreToCount(iSave2);
        if (z8) {
            f6 = f2;
            i6 = i4;
        } else {
            this.p.setStyle(Paint.Style.STROKE);
            this.p.setStrokeWidth(1.0f);
            this.p.setColor(574143992);
            float fDp = dp() * 24.0f;
            float f8 = rectF.left;
            while (f8 < rectF.right) {
                canvas.drawLine(f8, rectF.top, f8, rectF.bottom, this.p);
                f8 += fDp;
                i4 = i4;
                f2 = f2;
            }
            f6 = f2;
            i6 = i4;
            for (float f9 = rectF.top; f9 < rectF.bottom; f9 += fDp) {
                canvas.drawLine(rectF.left, f9, rectF.right, f9, this.p);
            }
            textoCentrado(canvas, rectF, this.pendientes.isEmpty() ? "Mapa no disponible" : "Cargando mapa…", 11.0f, -8615007);
        }
        if (!z2) {
            f7 = 0.0f;
        } else {
            float fCenterX = rectF.centerX();
            float fCenterY = rectF.centerY();
            if (z7) {
                fCenterX = (float) ((mundoX(d16, i6) - d17) + ((double) rectF.centerX()));
                fCenterY = (float) ((mundoY(d3, i6) - dMundoY) + ((double) rectF.centerY()));
            }
            canvas.save();
            canvas3.translate(fCenterX, fCenterY);
            if (!z5) {
                canvas3.rotate(f6);
            }
            this.flecha.reset();
            float fDp2 = dp();
            f7 = 0.0f;
            this.flecha.moveTo(0.0f, (-11.0f) * fDp2);
            float f10 = fDp2 * 9.0f;
            this.flecha.lineTo(fDp2 * 8.0f, f10);
            this.flecha.lineTo(0.0f, 4.5f * fDp2);
            this.flecha.lineTo((-8.0f) * fDp2, f10);
            this.flecha.close();
            this.p.setStyle(Paint.Style.FILL);
            this.p.setColor(-1);
            canvas3.drawPath(this.flecha, this.p);
            this.p.setStyle(Paint.Style.STROKE);
            this.p.setStrokeWidth(fDp2 * 1.6f);
            this.p.setColor(i5);
            canvas3.drawPath(this.flecha, this.p);
            canvas.restore();
        }
        dibujarBrujula(canvas3, rectF, z5 ? -f6 : f7, i5);
        this.txt.setTextAlign(Paint.Align.RIGHT);
        this.txt.setTextSize(dp() * 9.0f);
        this.txt.setColor(-1906448);
        float fMeasureText = this.txt.measureText("© OpenStreetMap") + (dp() * 8.0f);
        this.p.setStyle(Paint.Style.FILL);
        this.p.setColor(-1728053248);
        canvas.drawRect(rectF.right - fMeasureText, rectF.bottom - (dp() * 14.0f), rectF.right, rectF.bottom, this.p);
        canvas3.drawText("© OpenStreetMap", rectF.right - (dp() * 4.0f), rectF.bottom - (dp() * 4.0f), this.txt);
        canvas3.restoreToCount(i2);
    }

    private void dibujarBrujula(Canvas canvas, RectF rectF, float f, int i) {
        float fDp = dp();
        float f2 = 15.0f * fDp;
        float f3 = rectF.left + f2;
        float f4 = rectF.top + f2;
        float f5 = 10.0f * fDp;
        this.p.setStyle(Paint.Style.FILL);
        this.p.setColor(-871689696);
        canvas.drawCircle(f3, f4, f5, this.p);
        this.p.setStyle(Paint.Style.STROKE);
        this.p.setStrokeWidth(1.0f * fDp);
        this.p.setColor(1714994680);
        canvas.drawCircle(f3, f4, f5, this.p);
        canvas.save();
        canvas.translate(f3, f4);
        canvas.rotate(f);
        this.flecha.reset();
        this.flecha.moveTo(0.0f, (-7.0f) * fDp);
        float f6 = 2.0f * fDp;
        this.flecha.lineTo(3.5f * fDp, f6);
        this.flecha.lineTo(0.0f, 0.0f);
        this.flecha.lineTo((-3.5f) * fDp, f6);
        this.flecha.close();
        this.p.setStyle(Paint.Style.FILL);
        this.p.setColor(-495247);
        canvas.drawPath(this.flecha, this.p);
        this.txt.setTextAlign(Paint.Align.CENTER);
        this.txt.setTextSize(7.0f * fDp);
        this.txt.setColor(-1906448);
        canvas.drawText("N", 0.0f, fDp * (-8.0f), this.txt);
        canvas.restore();
        this.p.setStyle(Paint.Style.FILL);
    }

    private float rumboRuta(ArrayList<double[]> arrayList, double d, double d2) {
        double d3 = Double.MAX_VALUE;
        int i = 0;
        for (int i2 = 0; i2 < arrayList.size(); i2++) {
            double dDistancia = distancia(d, d2, arrayList.get(i2)[0], arrayList.get(i2)[1]);
            if (dDistancia < d3) {
                i = i2;
                d3 = dDistancia;
            }
        }
        int iMin = Math.min(arrayList.size() - 1, i + 3);
        if (iMin == i) {
            return 0.0f;
        }
        return (float) bearing(arrayList.get(i)[0], arrayList.get(i)[1], arrayList.get(iMin)[0], arrayList.get(iMin)[1]);
    }

    private void textoCentrado(Canvas canvas, RectF rectF, String str, float f, int i) {
        this.txt.setTextAlign(Paint.Align.CENTER);
        this.txt.setTextSize(f * dp());
        this.txt.setColor(i);
        canvas.drawText(str, rectF.centerX(), rectF.centerY() + (this.txt.getTextSize() * 0.35f), this.txt);
    }

    private Bitmap tesela(final int i, final int i2, final int i3) {
        if (i < 3 || i > 18 || this.io.isShutdown()) {
            return null;
        }
        final String str = i + "_" + i2 + "_" + i3;
        Bitmap bitmap = this.cache.get(str);
        if (bitmap != null) {
            return bitmap;
        }
        if (this.pendientes.size() > 32 || !this.pendientes.add(str)) {
            return null;
        }
        try {
            this.io.execute(new Runnable() { // from class: com.nebulosa.carlauncher.MiniMapaRuta3741.2
                /* JADX WARN: Code duplicated, block: B:49:0x0117  */
                /* JADX WARN: Code duplicated, block: B:52:0x012d  */
                /* JADX WARN: Code duplicated, block: B:56:0x013a  */
                /* JADX WARN: Code duplicated, block: B:69:? A[RETURN, SYNTHETIC] */
                @Override // java.lang.Runnable
                public void run() {
                    Bitmap bitmapDecodeByteArray;
                    HttpURLConnection httpURLConnection = null;
                    try {
                        File file = new File(MiniMapaRuta3741.this.ctx.getCacheDir(), "osm_tiles");
                        if (!file.exists()) {
                            file.mkdirs();
                        }
                        File file2 = new File(file, str + ".png");
                        if (!file2.exists() || file2.length() <= 0) {
                            bitmapDecodeByteArray = null;
                        } else {
                            FileInputStream fileInputStream = new FileInputStream(file2);
                            try {
                                bitmapDecodeByteArray = BitmapFactory.decodeStream(fileInputStream);
                                fileInputStream.close();
                            } catch (Throwable th) {
                                fileInputStream.close();
                                throw th;
                            }
                        }
                        if (bitmapDecodeByteArray == null) {
                            HttpURLConnection httpURLConnection2 = (HttpURLConnection) new URL("https://tile.openstreetmap.org/" + i + "/" + i2 + "/" + i3 + ".png").openConnection();
                            try {
                                httpURLConnection2.setConnectTimeout(8000);
                                httpURLConnection2.setReadTimeout(8000);
                                httpURLConnection2.setRequestProperty("User-Agent", Tema.USER_AGENT);
                                if (httpURLConnection2.getResponseCode() == 200) {
                                    InputStream inputStream = httpURLConnection2.getInputStream();
                                    ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                                    byte[] bArr = new byte[8192];
                                    while (true) {
                                        int i4 = inputStream.read(bArr);
                                        if (i4 < 0) {
                                            break;
                                        } else {
                                            byteArrayOutputStream.write(bArr, 0, i4);
                                        }
                                    }
                                    inputStream.close();
                                    byte[] byteArray = byteArrayOutputStream.toByteArray();
                                    bitmapDecodeByteArray = BitmapFactory.decodeByteArray(byteArray, 0, byteArray.length);
                                    if (bitmapDecodeByteArray != null) {
                                        FileOutputStream fileOutputStream = new FileOutputStream(file2);
                                        try {
                                            fileOutputStream.write(byteArray);
                                            fileOutputStream.close();
                                        } catch (Throwable th2) {
                                            fileOutputStream.close();
                                            throw th2;
                                        }
                                    }
                                    httpURLConnection = httpURLConnection2;
                                } else {
                                    httpURLConnection = httpURLConnection2;
                                }
                            } catch (Exception e) {
                                httpURLConnection = httpURLConnection2;
                                if (httpURLConnection != null) {
                                    httpURLConnection.disconnect();
                                }
                                MiniMapaRuta3741.this.pendientes.remove(str);
                                if (MiniMapaRuta3741.this.repintar == null) {
                                    return;
                                }
                            } catch (Throwable th3) {
                                httpURLConnection = httpURLConnection2;
                                Throwable th = th3;
                                if (httpURLConnection != null) {
                                    httpURLConnection.disconnect();
                                }
                                MiniMapaRuta3741.this.pendientes.remove(str);
                                if (MiniMapaRuta3741.this.repintar != null) {
                                    MiniMapaRuta3741.this.repintar.run();
                                }
                                throw MiniMapaRuta3741.sneaky(th);
                            }
                        }
                        if (bitmapDecodeByteArray != null) {
                            MiniMapaRuta3741.this.cache.put(str, bitmapDecodeByteArray);
                        }
                        if (httpURLConnection != null) {
                            httpURLConnection.disconnect();
                        }
                        MiniMapaRuta3741.this.pendientes.remove(str);
                        if (MiniMapaRuta3741.this.repintar == null) {
                            return;
                        }
                    } catch (Exception e2) {
                        if (httpURLConnection != null) {
                            httpURLConnection.disconnect();
                        }
                        MiniMapaRuta3741.this.pendientes.remove(str);
                        if (MiniMapaRuta3741.this.repintar == null) {
                            return;
                        }
                        MiniMapaRuta3741.this.repintar.run();
                    } catch (Throwable th4) {
                        Throwable th = th4;
                        if (httpURLConnection != null) {
                            httpURLConnection.disconnect();
                        }
                        MiniMapaRuta3741.this.pendientes.remove(str);
                        if (MiniMapaRuta3741.this.repintar != null) {
                            MiniMapaRuta3741.this.repintar.run();
                        }
                        throw MiniMapaRuta3741.sneaky(th);
                    }
                    MiniMapaRuta3741.this.repintar.run();
                }
            });
        } catch (Exception e) {
            this.pendientes.remove(str);
        }
        return null;
    }

    /* Relanza la excepción original sin envolverla (como hacía el bytecode). */
    @SuppressWarnings("unchecked")
    private static <T extends Throwable> RuntimeException sneaky(Throwable t) throws T {
        throw (T) t;
    }

    private float dp() {
        return this.ctx.getResources().getDisplayMetrics().density;
    }

    private static double nx(double d) {
        return (d + 180.0d) / 360.0d;
    }

    private static double ny(double d) {
        double dSin = Math.sin(Math.toRadians(Math.max(-85.05112878d, Math.min(85.05112878d, d))));
        return 0.5d - (Math.log((dSin + 1.0d) / (1.0d - dSin)) / 12.566370614359172d);
    }

    private static double mundoX(double d, int i) {
        return nx(d) * 256.0d * ((double) (1 << i));
    }

    private static double mundoY(double d, int i) {
        return ny(d) * 256.0d * ((double) (1 << i));
    }

    private static double distancia(double d, double d2, double d3, double d4) {
        double radians = Math.toRadians(d3 - d);
        double d5 = radians / 2.0d;
        double radians2 = Math.toRadians(d4 - d2) / 2.0d;
        double dSin = (Math.sin(d5) * Math.sin(d5)) + (Math.cos(Math.toRadians(d)) * Math.cos(Math.toRadians(d3)) * Math.sin(radians2) * Math.sin(radians2));
        return Math.atan2(Math.sqrt(dSin), Math.sqrt(1.0d - dSin)) * 1.2742E7d;
    }

    private static double bearing(double d, double d2, double d3, double d4) {
        double radians = Math.toRadians(d4 - d2);
        return (Math.toDegrees(Math.atan2(Math.sin(radians) * Math.cos(Math.toRadians(d3)), (Math.cos(Math.toRadians(d)) * Math.sin(Math.toRadians(d3))) - ((Math.sin(Math.toRadians(d)) * Math.cos(Math.toRadians(d3))) * Math.cos(radians)))) + 360.0d) % 360.0d;
    }
}
