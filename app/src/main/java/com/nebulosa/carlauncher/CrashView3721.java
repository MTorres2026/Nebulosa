package com.nebulosa.carlauncher;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.io.FileInputStream;

/* JADX INFO: loaded from: classes2.dex */
public final class CrashView3721 extends Activity {
    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        String stringExtra = getIntent() == null ? null : getIntent().getStringExtra("trace");
        if (stringExtra == null || stringExtra.length() == 0) {
            try {
                File file = new File(getFilesDir(), "nebulosa-crash.txt");
                if (file.exists()) {
                    FileInputStream fileInputStream = new FileInputStream(file);
                    byte[] bArr = new byte[(int) Math.min(file.length(), 200000L)];
                    int i = fileInputStream.read(bArr);
                    fileInputStream.close();
                    if (i > 0) {
                        stringExtra = new String(bArr, 0, i, "UTF-8");
                    }
                }
            } catch (Throwable th) {
            }
        }
        if (stringExtra == null) {
            stringExtra = "No se ha podido leer el error.";
        }
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundColor(-1);
        int i2 = (int) (getResources().getDisplayMetrics().density * 16.0f);
        linearLayout.setPadding(i2, i2, i2, i2);
        TextView textView = new TextView(this);
        textView.setText("Nebulosa 3.7.40 - error de arranque");
        textView.setTextColor(-16777216);
        textView.setTextSize(18.0f);
        linearLayout.addView(textView, new LinearLayout.LayoutParams(-1, -2));
        TextView textView2 = new TextView(this);
        textView2.setText("Haz una foto a esta pantalla y envíamela. Debajo está el motivo del cierre.");
        textView2.setTextColor(-12303292);
        linearLayout.addView(textView2, new LinearLayout.LayoutParams(-1, -2));
        ScrollView scrollView = new ScrollView(this);
        TextView textView3 = new TextView(this);
        textView3.setText(stringExtra);
        textView3.setTextColor(-16777216);
        textView3.setTextSize(12.0f);
        textView3.setTextIsSelectable(true);
        scrollView.addView(textView3, new FrameLayout.LayoutParams(-1, -2));
        linearLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        Button button = new Button(this);
        button.setText("Cerrar");
        button.setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.CrashView3721$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                CrashView3721.this.m0lambda$onCreate$0$comnebulosacarlauncherCrashView3721(view);
            }
        });
        linearLayout.addView(button, new LinearLayout.LayoutParams(-1, -2));
        setContentView(linearLayout);
    }

    /* JADX INFO: renamed from: lambda$onCreate$0$com-nebulosa-carlauncher-CrashView3721, reason: not valid java name */
    /* synthetic */ void m0lambda$onCreate$0$comnebulosacarlauncherCrashView3721(View view) {
        finish();
    }
}
