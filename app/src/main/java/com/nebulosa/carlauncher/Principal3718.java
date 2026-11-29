package com.nebulosa.carlauncher;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.Button;

/* JADX INFO: loaded from: classes.dex */
public final class Principal3718 {
    private static final String K3D = "escena_3d_activa";

    public static boolean debeOcultarCoche(Context context) {
        /* v212: el coche blanco es protagonista de la pantalla nueva y no debe
           desaparecer al cambiar de fondo (antes solo sobrevivía con Drácula). */
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void prepararSplit(MainActivity mainActivity) {
    }

    public static int vehiculoAnimado(Context context) {
        return Tema.esDracula(Tema.fondo(context)) ? 0 : 1;
    }

    private Principal3718() {
    }

    public static boolean escena3DActiva(Context context) {
        /* v212: la escena del coche blanco en movimiento es la pantalla de serie;
           el botón 3D sigue sirviendo para apagarla. */
        return Tema.prefs(context).getBoolean(K3D, true);
    }

    private static int dp(Context context, float f) {
        return Math.round(f * context.getResources().getDisplayMetrics().density);
    }

    public static void preparar(final MainActivity mainActivity) {
        Button button = (Button) mainActivity.findViewById(R.id.chip_3d);
        if (button != null) {
            pintarBoton(mainActivity, button);
            button.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.Principal3718.1
                @Override // android.view.View.OnClickListener
                public void onClick(View view) {
                    Tema.prefs(mainActivity).edit().putBoolean(Principal3718.K3D, !Principal3718.escena3DActiva(mainActivity)).apply();
                    Principal3718.pintarBoton(mainActivity, (Button) view);
                    mainActivity.aplicar3DConduccion3718();
                }
            });
        }
        prepararSplit(mainActivity);
        actualizarSplit(mainActivity, 0);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void pintarBoton(Context context, Button button) {
        boolean zEscena3DActiva = escena3DActiva(context);
        button.setText(zEscena3DActiva ? "3D ON" : "3D OFF");
        button.setTextSize(13.0f);
        button.setAllCaps(false);
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setCornerRadius(dp(context, 12.0f));
        gradientDrawable.setColor(zEscena3DActiva ? -13668371 : 858009668);
        gradientDrawable.setStroke(dp(context, 1.0f), zEscena3DActiva ? -8410881 : 1720228266);
        button.setBackground(gradientDrawable);
        button.setTextColor(-1);
        button.setContentDescription(zEscena3DActiva ? "3D ON: escena de conducción al moverse; Drácula solo carroza" : "3D OFF: fondo estático; toca para activar la escena de conducción");
    }

    public static void actualizarSplit(MainActivity mainActivity, int i) {
        View viewFindViewById = mainActivity.findViewById(R.id.tarjeta_split_principal);
        if (viewFindViewById != null) {
            viewFindViewById.setVisibility(i == 0 ? 0 : 8);
        }
    }

    /* JADX INFO: renamed from: com.nebulosa.carlauncher.Principal3718$2, reason: invalid class name */
    class AnonymousClass2 implements View.OnClickListener {
        final /* synthetic */ MainActivity val$a;
        final /* synthetic */ AccesosSplit.Entrada val$en;

        AnonymousClass2(MainActivity mainActivity, AccesosSplit.Entrada entrada) {
            this.val$a = mainActivity;
            this.val$en = entrada;
        }

        @Override // android.view.View.OnClickListener
        public void onClick(View view) {
            AccesosSplit.lanzar(this.val$a, this.val$en);
        }
    }

    /* JADX INFO: renamed from: com.nebulosa.carlauncher.Principal3718$3, reason: invalid class name */
    class AnonymousClass3 implements View.OnClickListener {
        final /* synthetic */ MainActivity val$a;

        AnonymousClass3(MainActivity mainActivity) {
            this.val$a = mainActivity;
        }

        @Override // android.view.View.OnClickListener
        public void onClick(View view) {
            AccesosSplit.abrirCreador(this.val$a, new Runnable() { // from class: com.nebulosa.carlauncher.Principal3718.3.1
                @Override // java.lang.Runnable
                public void run() {
                    Principal3718.prepararSplit(AnonymousClass3.this.val$a);
                }
            });
        }
    }

    /* JADX INFO: renamed from: com.nebulosa.carlauncher.Principal3718$4, reason: invalid class name */
    class AnonymousClass4 implements View.OnClickListener {
        final /* synthetic */ MainActivity val$a;

        AnonymousClass4(MainActivity mainActivity) {
            this.val$a = mainActivity;
        }

        @Override // android.view.View.OnClickListener
        public void onClick(View view) {
            this.val$a.cambiarPagina(1);
        }
    }

    public static void refrescarSplit(MainActivity mainActivity) {
        prepararSplit(mainActivity);
    }
}
