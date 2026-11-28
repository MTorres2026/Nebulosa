package com.nebulosa.carlauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/* JADX INFO: loaded from: classes.dex */
public final class FondosUsuario {
    public static final int BASE = 1000;
    private static final String K_OCULTOS = "fondos_ocultos";
    public static final int REQ = 3718;
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private FondosUsuario() {
    }

    private static int dp(Context context, float f) {
        return Math.round(f * context.getResources().getDisplayMetrics().density);
    }

    public static boolean esUsuario(int i) {
        return i >= 1000;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static File dir(Context context) {
        File file = new File(context.getFilesDir(), "fondos_usuario");
        if (!file.exists()) {
            file.mkdirs();
        }
        return file;
    }

    public static File archivo(Context context, int i) {
        return new File(dir(context), "fondo_" + i + ".jpg");
    }

    public static boolean existe(Context context, int i) {
        return esUsuario(i) && archivo(context, i).isFile();
    }

    public static int normalizar(Context context, int i) {
        return existe(context, i) ? i : Math.max(0, Math.min(Tema.FONDOS.length - 1, i));
    }

    public static int fondoActual(Context context) {
        int i = Tema.prefs(context).getInt(Tema.K_FONDO, Tema.fondoPorDefecto());
        return existe(context, i) ? i : Math.max(0, Math.min(Tema.FONDOS.length - 1, i));
    }

    private static Set<String> ocultos(Context context) {
        return new HashSet(Tema.prefs(context).getStringSet(K_OCULTOS, new HashSet()));
    }

    private static void guardarOcultos(Context context, Set<String> set) {
        Tema.prefs(context).edit().putStringSet(K_OCULTOS, set).apply();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static ArrayList<Integer> ids(Context context) {
        ArrayList<Integer> arrayList = new ArrayList<>();
        Set<String> setOcultos = ocultos(context);
        /* v188: solo los fondos que tienen paleta y nombre. Antes se recorrían
           todos los huecos de la paleta: los índices huérfanos salían en la
           lista, se podían tocar y dejaban la pantalla en negruzco. */
        int definidos = Math.min(Tema.FONDOS.length,
                Math.min(Tema.NOMBRES_FONDO.length, Tema.VALIDOS.length));
        for (int i = 0; i < definidos; i++) {
            if (!Tema.VALIDOS[i]) {
                continue;
            }
            if (!setOcultos.contains(String.valueOf(i))) {
                arrayList.add(Integer.valueOf(i));
            }
        }
        File[] fileArrListFiles = dir(context).listFiles();
        if (fileArrListFiles != null) {
            Arrays.sort(fileArrListFiles);
            for (File file : fileArrListFiles) {
                String name = file.getName();
                if (name.startsWith("fondo_") && name.endsWith(".jpg")) {
                    try {
                        int i2 = Integer.parseInt(name.substring(6, name.length() - 4));
                        if (i2 >= 1000) {
                            arrayList.add(Integer.valueOf(i2));
                        }
                    } catch (Exception e) {
                    }
                }
            }
        }
        return arrayList;
    }

    private static String nombre(Context context, int i) {
        if (esUsuario(i)) {
            return "Mi fondo " + ((i - 1000) + 1);
        }
        return i < Tema.NOMBRES_FONDO.length ? Tema.NOMBRES_FONDO[i] : "Fondo";
    }

    public static Bitmap cargarVista(Context context, int i, int i2) {
        int i3 = 1;
        if (i2 < 1) {
            i2 = 1;
        }
        try {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            if (existe(context, i)) {
                BitmapFactory.decodeFile(archivo(context, i).getAbsolutePath(), options);
            } else {
                BitmapFactory.decodeResource(context.getResources(), Tema.recursoFondo(normalizar(context, i)), options);
            }
            while (true) {
                if (options.outWidth / i3 <= i2 && options.outHeight / i3 <= i2) {
                    break;
                }
                i3 *= 2;
            }
            options.inSampleSize = i3;
            options.inJustDecodeBounds = false;
            Bitmap bitmapDecodeFile = existe(context, i) ? BitmapFactory.decodeFile(archivo(context, i).getAbsolutePath(), options) : BitmapFactory.decodeResource(context.getResources(), Tema.recursoFondo(normalizar(context, i)), options);
            if (bitmapDecodeFile != null) {
                return bitmapDecodeFile;
            }
        } catch (Exception e) {
        }
        return BitmapFactory.decodeResource(context.getResources(), Tema.recursoFondo(0));
    }

    public static void pintar(final Activity activity) {
        LinearLayout linearLayout = (LinearLayout) activity.findViewById(R.id.fondos_row);
        if (linearLayout == null) {
            return;
        }
        linearLayout.removeAllViews();
        linearLayout.setOrientation(1);
        ArrayList<Integer> arrayListIds = ids(activity);
        int iFondo = Tema.fondo(activity);
        Iterator<Integer> it = arrayListIds.iterator();
        LinearLayout linearLayout2 = null;
        int i = 0;
        while (it.hasNext()) {
            int iIntValue = it.next().intValue();
            if (i == 0) {
                linearLayout2 = new LinearLayout(activity);
                linearLayout2.setOrientation(0);
                linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
            }
            linearLayout2.addView(tile(activity, iIntValue, iFondo), new LinearLayout.LayoutParams(0, dp(activity, 104.0f), 1.0f));
            i = (i + 1) % 3;
        }
        if (i != 0) {
            while (i < 3) {
                linearLayout2.addView(new View(activity), new LinearLayout.LayoutParams(0, dp(activity, 104.0f), 1.0f));
                i++;
            }
        }
        Button button = new Button(activity);
        button.setText("+  Añadir fondo");
        button.setAllCaps(false);
        button.setTextSize(15.0f);
        button.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.FondosUsuario.1
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                FondosUsuario.abrirSelector(activity);
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, dp(activity, 52.0f));
        layoutParams.topMargin = dp(activity, 8.0f);
        linearLayout.addView(button, layoutParams);
        TextView textView = new TextView(activity);
        textView.setText("Toca para usar. × quita el fondo de esta lista; los fondos propios se eliminan del dispositivo.");
        textView.setTextSize(12.0f);
        textView.setTextColor(-7824982);
        linearLayout.addView(textView);

        /* v188: si algún fondo se ocultó con la ×, aquí vuelve con un toque. */
        final int ocultosN = ocultos(activity).size();
        if (ocultosN > 0) {
            Button mostrar = new Button(activity);
            mostrar.setText("Mostrar los " + ocultosN + " fondos ocultos");
            mostrar.setAllCaps(false);
            mostrar.setTextSize(14.0f);
            mostrar.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    guardarOcultos(activity, new HashSet<String>());
                    pintar(activity);
                    Toast.makeText(activity, "Fondos recuperados", Toast.LENGTH_SHORT).show();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(activity, 46.0f));
            lp.topMargin = dp(activity, 6.0f);
            linearLayout.addView(mostrar, lp);
        }
    }

    private static View tile(final Activity activity, final int i, int i2) {
        FrameLayout frameLayout = new FrameLayout(activity);
        frameLayout.setPadding(dp(activity, 3.0f), dp(activity, 3.0f), dp(activity, 3.0f), dp(activity, 3.0f));
        ImageView imageView = new ImageView(activity);
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        imageView.setImageBitmap(cargarVista(activity, i, 512));
        frameLayout.addView(imageView, new FrameLayout.LayoutParams(-1, -1));
        TextView textView = new TextView(activity);
        textView.setText((i == i2 ? "✓ " : "") + nombre(activity, i));
        textView.setTextColor(-1);
        textView.setTextSize(12.0f);
        textView.setSingleLine(true);
        textView.setEllipsize(TextUtils.TruncateAt.END);
        textView.setGravity(17);
        textView.setBackgroundColor(-1728053248);
        textView.setPadding(dp(activity, 4.0f), dp(activity, 4.0f), dp(activity, 4.0f), dp(activity, 4.0f));
        frameLayout.addView(textView, new FrameLayout.LayoutParams(-1, -2, 80));
        Button button = new Button(activity);
        button.setText("×");
        button.setTextSize(16.0f);
        button.setTextColor(-1);
        button.setBackgroundColor(-1440468924);
        button.setPadding(0, 0, 0, 0);
        button.setContentDescription(esUsuario(i) ? "Eliminar fondo" : "Ocultar fondo");
        button.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.FondosUsuario.2
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                FondosUsuario.confirmar(activity, i);
            }
        });
        frameLayout.addView(button, new FrameLayout.LayoutParams(dp(activity, 34.0f), dp(activity, 34.0f), 53));
        frameLayout.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.FondosUsuario.3
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                Tema.prefs(activity).edit().putInt(Tema.K_FONDO, i).apply();
                activity.setResult(-1);
                FondosUsuario.pintar(activity);
                /* v188: confirmación visible: antes no había ninguna señal de
                   que el fondo había cambiado. */
                Toast.makeText(activity, "Fondo: " + nombre(activity, i), Toast.LENGTH_SHORT).show();
            }
        });
        return frameLayout;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void confirmar(final Activity activity, final int i) {
        new AlertDialog.Builder(activity).setTitle(esUsuario(i) ? "Eliminar fondo" : "Ocultar fondo").setMessage(esUsuario(i) ? "Se eliminará este fondo propio." : "Se ocultará de la lista; podrás recuperarlo reinstalando o borrando datos de la app.").setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).setPositiveButton(esUsuario(i) ? "Eliminar" : "Ocultar", new DialogInterface.OnClickListener() { // from class: com.nebulosa.carlauncher.FondosUsuario$$ExternalSyntheticLambda0
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                FondosUsuario.quitar(activity, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void quitar(Activity activity, int i) {
        int iFondo = Tema.fondo(activity);
        if (esUsuario(i)) {
            archivo(activity, i).delete();
        } else {
            Set<String> setOcultos = ocultos(activity);
            setOcultos.add(String.valueOf(i));
            guardarOcultos(activity, setOcultos);
        }
        if (iFondo == i) {
            ArrayList<Integer> arrayListIds = ids(activity);
            Tema.prefs(activity).edit().putInt(Tema.K_FONDO, arrayListIds.isEmpty() ? 0 : arrayListIds.get(0).intValue()).apply();
            activity.setResult(-1);
        }
        pintar(activity);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void abrirSelector(Activity activity) {
        Intent intent = new Intent("android.intent.action.OPEN_DOCUMENT");
        intent.addCategory("android.intent.category.OPENABLE");
        intent.setType("image/*");
        intent.addFlags(65);
        try {
            activity.startActivityForResult(intent, REQ);
        } catch (Exception e) {
            Intent intent2 = new Intent("android.intent.action.GET_CONTENT");
            intent2.setType("image/*");
            try {
                activity.startActivityForResult(intent2, REQ);
            } catch (Exception e2) {
                Toast.makeText(activity, "No hay selector de archivos", 0).show();
            }
        }
    }

    public static void resultado(final Activity activity, int i, int i2, Intent intent) {
        if (i != 3718 || i2 != -1 || intent == null || intent.getData() == null) {
            return;
        }
        final Uri data = intent.getData();
        try {
            activity.getContentResolver().takePersistableUriPermission(data, 1);
        } catch (Exception e) {
        }
        Toast.makeText(activity, "Añadiendo fondo…", 0).show();
        IO.execute(new Runnable() { // from class: com.nebulosa.carlauncher.FondosUsuario.4
            @Override // java.lang.Runnable
            public void run() {
                int idBuscado = -1;
                try {
                    ArrayList arrayListIds = FondosUsuario.ids(activity);
                    for (int i4 = FondosUsuario.BASE; i4 < 1500; i4++) {
                        if (!arrayListIds.contains(Integer.valueOf(i4))) {
                            idBuscado = i4;
                            break;
                        }
                    }
                    if (idBuscado < 0) {
                        throw new IOException();
                    }
                    final int i3 = idBuscado;
                    InputStream inputStreamOpenInputStream = activity.getContentResolver().openInputStream(data);
                    BitmapFactory.Options options = new BitmapFactory.Options();
                    int i5 = 1;
                    options.inJustDecodeBounds = true;
                    BitmapFactory.decodeStream(inputStreamOpenInputStream, null, options);
                    if (inputStreamOpenInputStream != null) {
                        inputStreamOpenInputStream.close();
                    }
                    while (true) {
                        if (options.outWidth / i5 <= 2560 && options.outHeight / i5 <= 1600) {
                            break;
                        }
                        i5 *= 2;
                    }
                    options.inSampleSize = i5;
                    options.inJustDecodeBounds = false;
                    InputStream inputStreamOpenInputStream2 = activity.getContentResolver().openInputStream(data);
                    Bitmap bitmapDecodeStream = BitmapFactory.decodeStream(inputStreamOpenInputStream2, null, options);
                    if (inputStreamOpenInputStream2 != null) {
                        inputStreamOpenInputStream2.close();
                    }
                    if (bitmapDecodeStream == null) {
                        throw new IOException();
                    }
                    File file = new File(FondosUsuario.dir(activity), "tmp_" + i3 + ".jpg");
                    FileOutputStream fileOutputStream = new FileOutputStream(file);
                    bitmapDecodeStream.compress(Bitmap.CompressFormat.JPEG, 90, fileOutputStream);
                    fileOutputStream.close();
                    bitmapDecodeStream.recycle();
                    if (!file.renameTo(FondosUsuario.archivo(activity, i3))) {
                        throw new IOException();
                    }
                    FondosUsuario.MAIN.post(new Runnable() { // from class: com.nebulosa.carlauncher.FondosUsuario.4.1
                        @Override // java.lang.Runnable
                        public void run() {
                            Tema.prefs(activity).edit().putInt(Tema.K_FONDO, i3).apply();
                            activity.setResult(-1);
                            FondosUsuario.pintar(activity);
                            Toast.makeText(activity, "Fondo añadido", 0).show();
                        }
                    });
                } catch (Exception e2) {
                    if (idBuscado >= 0) {
                        FondosUsuario.archivo(activity, idBuscado).delete();
                    }
                    FondosUsuario.MAIN.post(new Runnable() { // from class: com.nebulosa.carlauncher.FondosUsuario.4.2
                        @Override // java.lang.Runnable
                        public void run() {
                            Toast.makeText(activity, "No se pudo añadir la imagen", 0).show();
                        }
                    });
                }
            }
        });
    }
}
