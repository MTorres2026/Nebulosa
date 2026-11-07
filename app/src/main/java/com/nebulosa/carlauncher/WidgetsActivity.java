package com.nebulosa.carlauncher;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/* JADX INFO: loaded from: classes.dex */
public class WidgetsActivity extends Activity {
    private final Map<String, CheckBox> casillas = new LinkedHashMap();

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        getWindow().addFlags(128);
        setContentView(R.layout.activity_widgets);
        findViewById(R.id.btn_volver_w).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.WidgetsActivity.1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WidgetsActivity.this.m50lambda$onCreate$0$comnebulosacarlauncherWidgetsActivity(view);
            }
        });
        LinearLayout linearLayout = (LinearLayout) findViewById(R.id.lista_widgets);
        List<String> listWidgetsActivos = Tema.widgetsActivos(this);
        float f = getResources().getDisplayMetrics().density;
        for (String[] strArr : Tema.WIDGETS) {
            CheckBox checkBox = new CheckBox(this);
            checkBox.setText(strArr[1]);
            checkBox.setTextColor(-658433);
            checkBox.setTextSize(18.0f);
            checkBox.setBackgroundResource(R.drawable.card);
            int iRound = Math.round(14.0f * f);
            checkBox.setPadding(iRound, iRound, iRound, iRound);
            checkBox.setChecked(listWidgetsActivos.contains(strArr[0]));
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
            layoutParams.setMargins(0, 0, 0, Math.round(8.0f * f));
            checkBox.setLayoutParams(layoutParams);
            checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.nebulosa.carlauncher.WidgetsActivity.2
                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                    WidgetsActivity.this.m51lambda$onCreate$1$comnebulosacarlauncherWidgetsActivity(compoundButton, z);
                }
            });
            this.casillas.put(strArr[0], checkBox);
            linearLayout.addView(checkBox);
        }
    }

    void m50lambda$onCreate$0$comnebulosacarlauncherWidgetsActivity(View view) {
        finish();
    }

    void m51lambda$onCreate$1$comnebulosacarlauncherWidgetsActivity(CompoundButton compoundButton, boolean z) {
        guardar();
    }

    private void guardar() {
        ArrayList arrayList = new ArrayList();
        for (Map.Entry<String, CheckBox> entry : this.casillas.entrySet()) {
            if (entry.getValue().isChecked()) {
                arrayList.add(entry.getKey());
            }
        }
        Tema.prefs(this).edit().putString(Tema.K_WIDGETS, ObdActivity$$ExternalSyntheticBackport0.m(",", arrayList)).apply();
    }
}
