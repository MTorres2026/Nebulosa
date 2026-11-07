package com.nebulosa.carlauncher;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.LauncherApps;
import android.content.pm.ShortcutInfo;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/* JADX INFO: loaded from: classes.dex */
public class ConfirmarAccesoActivity extends Activity {
    private Object acceso;
    private boolean resuelta;
    private Object solicitud;
    private boolean solicitudLeida;
    private TextView vistaDetalle;
    private ImageView vistaIcono;
    private TextView vistaMensaje;
    private TextView vistaTitulo;

    static void lambda$crearVista$1(View view) {
    }

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        if (Build.VERSION.SDK_INT < 26) {
            Toast.makeText(this, "Fijar accesos necesita Android 8 o superior", 1).show();
            terminar();
        } else {
            crearVista();
            procesarIntent(getIntent());
        }
    }

    @Override // android.app.Activity
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent == null) {
            return;
        }
        setIntent(intent);
        if (isFinishing()) {
            return;
        }
        this.resuelta = false;
        this.solicitudLeida = false;
        this.solicitud = null;
        this.acceso = null;
        if (this.vistaTitulo == null) {
            crearVista();
        }
        procesarIntent(intent);
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        if (Build.VERSION.SDK_INT < 26 || this.solicitud != null || this.resuelta || this.solicitudLeida || this.vistaTitulo == null) {
            return;
        }
        procesarIntent(getIntent());
    }

    @Override // android.app.Activity
    public void onBackPressed() {
        cancelar();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        this.solicitud = null;
        this.acceso = null;
        super.onDestroy();
    }

    private void crearVista() {
        try {
            getWindow().getDecorView().setFilterTouchesWhenObscured(true);
        } catch (Exception unused) {
        }
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setGravity(17);
        linearLayout.setBackgroundColor(Color.argb(175, 0, 0, 0));
        linearLayout.setPadding(dp(22), dp(22), dp(22), dp(22));
        linearLayout.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.ConfirmarAccesoActivity.1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConfirmarAccesoActivity.this.m0x894ed1b6(view);
            }
        });
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.setGravity(1);
        linearLayout2.setPadding(dp(24), dp(22), dp(24), dp(20));
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(-1);
        gradientDrawable.setCornerRadius(dp(24));
        linearLayout2.setBackground(gradientDrawable);
        linearLayout2.setLayoutParams(new LinearLayout.LayoutParams(Math.min(dp(520), getResources().getDisplayMetrics().widthPixels - dp(32)), -2));
        linearLayout2.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.ConfirmarAccesoActivity.2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConfirmarAccesoActivity.lambda$crearVista$1(view);
            }
        });
        linearLayout.addView(linearLayout2);
        ImageView imageView = new ImageView(this);
        this.vistaIcono = imageView;
        imageView.setLayoutParams(new LinearLayout.LayoutParams(dp(62), dp(62)));
        linearLayout2.addView(this.vistaIcono);
        TextView textView = new TextView(this);
        this.vistaTitulo = textView;
        textView.setText("Añadir a Nebulosa");
        this.vistaTitulo.setTextColor(Color.rgb(20, 24, 32));
        this.vistaTitulo.setTextSize(22.0f);
        this.vistaTitulo.setTypeface(null, 1);
        this.vistaTitulo.setGravity(17);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(12);
        this.vistaTitulo.setLayoutParams(layoutParams);
        linearLayout2.addView(this.vistaTitulo);
        TextView textView2 = new TextView(this);
        this.vistaMensaje = textView2;
        textView2.setTextColor(Color.rgb(35, 42, 54));
        this.vistaMensaje.setTextSize(16.0f);
        this.vistaMensaje.setGravity(17);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = dp(10);
        this.vistaMensaje.setLayoutParams(layoutParams2);
        linearLayout2.addView(this.vistaMensaje);
        TextView textView3 = new TextView(this);
        this.vistaDetalle = textView3;
        textView3.setTextColor(Color.rgb(100, 110, 124));
        this.vistaDetalle.setTextSize(12.0f);
        this.vistaDetalle.setGravity(17);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams3.topMargin = dp(8);
        this.vistaDetalle.setLayoutParams(layoutParams3);
        linearLayout2.addView(this.vistaDetalle);
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(0);
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams4.topMargin = dp(20);
        linearLayout3.setLayoutParams(layoutParams4);
        linearLayout2.addView(linearLayout3);
        Button button = new Button(this);
        button.setText("Cancelar");
        button.setAllCaps(false);
        button.setTextColor(-16777216);
        button.setTextSize(16.0f);
        button.setBackground(fondoBoton(-1, Color.rgb(165, 174, 188)));
        LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(0, dp(50), 1.0f);
        layoutParams5.setMargins(0, 0, dp(6), 0);
        button.setLayoutParams(layoutParams5);
        button.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.ConfirmarAccesoActivity.3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConfirmarAccesoActivity.this.m1x6ca21df4(view);
            }
        });
        linearLayout3.addView(button);
        Button button2 = new Button(this);
        button2.setText("Añadir");
        button2.setAllCaps(false);
        button2.setTextColor(-1);
        button2.setTextSize(16.0f);
        button2.setTypeface(null, 1);
        button2.setBackground(fondoBoton(Color.rgb(22, 28, 38), Color.rgb(22, 28, 38)));
        LinearLayout.LayoutParams layoutParams6 = new LinearLayout.LayoutParams(0, dp(50), 1.0f);
        layoutParams6.setMargins(dp(6), 0, 0, 0);
        button2.setLayoutParams(layoutParams6);
        button2.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.ConfirmarAccesoActivity.4
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConfirmarAccesoActivity.this.m2x5e4bc413(view);
            }
        });
        linearLayout3.addView(button2);
        setContentView(linearLayout);
    }

    void m0x894ed1b6(View view) {
        cancelar();
    }

    void m1x6ca21df4(View view) {
        cancelar();
    }

    void m2x5e4bc413(View view) {
        aceptar();
    }

    private GradientDrawable fondoBoton(int i, int i2) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(i);
        gradientDrawable.setCornerRadius(dp(25));
        gradientDrawable.setStroke(dp(1), i2);
        return gradientDrawable;
    }

    private void procesarIntent(Intent intent) {
        Drawable drawableIcono;
        this.solicitudLeida = true;
        try {
            Object systemService = getSystemService("launcherapps");
            if (!(systemService instanceof LauncherApps) || intent == null) {
                throw new IllegalStateException("LauncherApps no disponible");
            }
            LauncherApps.PinItemRequest pinItemRequest = ((LauncherApps) systemService).getPinItemRequest(intent);
            if (pinItemRequest != null && pinItemRequest.isValid()) {
                if (pinItemRequest.getRequestType() != 1) {
                    Toast.makeText(this, "Nebulosa solo puede añadir accesos, no widgets de otra app", 1).show();
                    terminar();
                    return;
                }
                ShortcutInfo shortcutInfo = pinItemRequest.getShortcutInfo();
                if (shortcutInfo == null) {
                    Toast.makeText(this, "La app no envió datos del acceso", 1).show();
                    terminar();
                    return;
                }
                this.solicitud = pinItemRequest;
                this.acceso = shortcutInfo;
                this.resuelta = false;
                try {
                    drawableIcono = AccesosSplit.icono(this, shortcutInfo);
                } catch (Exception unused) {
                    drawableIcono = null;
                }
                this.vistaIcono.setImageDrawable(drawableIcono);
                this.vistaIcono.setVisibility(drawableIcono == null ? 8 : 0);
                this.vistaMensaje.setText("«" + AccesosSplit.etiqueta(shortcutInfo) + "» de " + AccesosSplit.nombreApp(this, shortcutInfo.getPackage()) + " se mostrará en la tarjeta «Pantalla dividida» para abrir el par de apps.");
                this.vistaDetalle.setText("Paquete: " + shortcutInfo.getPackage() + "\nID: " + shortcutInfo.getId());
                return;
            }
            Toast.makeText(this, "La petición de acceso ya no es válida", 1).show();
            terminar();
        } catch (Exception unused2) {
            Toast.makeText(this, "No se pudo leer la petición de acceso", 1).show();
            terminar();
        }
    }

    private void aceptar() {
        if (this.resuelta) {
            return;
        }
        this.resuelta = true;
        try {
            LauncherApps.PinItemRequest pinItemRequest = (LauncherApps.PinItemRequest) this.solicitud;
            ShortcutInfo shortcutInfo = (ShortcutInfo) this.acceso;
            if (pinItemRequest != null && shortcutInfo != null && pinItemRequest.isValid() && pinItemRequest.accept()) {
                AccesosSplit.guardarFijado(this, shortcutInfo);
                Toast.makeText(this, "Acceso añadido a Nebulosa", 0).show();
            } else {
                Toast.makeText(this, "Android no aceptó fijar el acceso", 1).show();
            }
        } catch (Exception unused) {
            Toast.makeText(this, "No se pudo fijar el acceso", 1).show();
        }
        terminar();
    }

    private void cancelar() {
        if (this.resuelta) {
            return;
        }
        this.resuelta = true;
        terminar();
    }

    private void terminar() {
        finishAndRemoveTask();
    }

    private int dp(int i) {
        return Math.round(i * getResources().getDisplayMetrics().density);
    }
}
