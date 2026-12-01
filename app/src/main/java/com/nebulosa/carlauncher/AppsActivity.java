package com.nebulosa.carlauncher;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.ListAdapter;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/* JADX INFO: loaded from: classes.dex */
public class AppsActivity extends Activity {
    private AppsAdapter adapter;
    private EditText buscador;
    private final List<AppEntry> todas = new ArrayList();
    private final List<AppEntry> visibles = new ArrayList();
    /* v192: si se entra desde un botón (RadioVM…), el toque guarda la app para
       ese botón en lugar de abrirla. */
    private String elegirPara = "";

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        getWindow().addFlags(128);
        setContentView(R.layout.activity_apps);
        String para = getIntent() == null ? null : getIntent().getStringExtra("elegir_para");
        this.elegirPara = para == null ? "" : para;
        if (this.elegirPara.length() > 0) {
            Toast.makeText(this, "Toca la app que abrirá el botón " + this.elegirPara.toUpperCase(java.util.Locale.getDefault()),
                    Toast.LENGTH_LONG).show();
        }
        GridView gridView = (GridView) findViewById(R.id.gridApps);
        this.buscador = (EditText) findViewById(R.id.buscador);
        findViewById(R.id.btnVolver).setOnClickListener(new View.OnClickListener() { // from class: com.nebulosa.carlauncher.AppsActivity.1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AppsActivity.this.m18lambda$onCreate$0$comnebulosacarlauncherAppsActivity(view);
            }
        });
        AppsAdapter appsAdapter = new AppsAdapter(this, this.visibles);
        this.adapter = appsAdapter;
        gridView.setAdapter((ListAdapter) appsAdapter);
        gridView.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: com.nebulosa.carlauncher.AppsActivity.2
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                AppsActivity.this.m19lambda$onCreate$1$comnebulosacarlauncherAppsActivity(adapterView, view, i, j);
            }
        });
        gridView.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() { // from class: com.nebulosa.carlauncher.AppsActivity.3
            @Override // android.widget.AdapterView.OnItemLongClickListener
            public final boolean onItemLongClick(AdapterView adapterView, View view, int i, long j) {
                return AppsActivity.this.m20lambda$onCreate$2$comnebulosacarlauncherAppsActivity(adapterView, view, i, j);
            }
        });
        this.buscador.addTextChangedListener(new TextWatcher() { // from class: com.nebulosa.carlauncher.AppsActivity.4
            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
            }

            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
                AppsActivity.this.aplicarFiltro(charSequence.toString());
            }
        });
        new Thread(new Runnable() { // from class: com.nebulosa.carlauncher.AppsActivity.5
            @Override // java.lang.Runnable
            public final void run() {
                AppsActivity.this.m22lambda$onCreate$4$comnebulosacarlauncherAppsActivity();
            }
        }).start();
    }

    void m18lambda$onCreate$0$comnebulosacarlauncherAppsActivity(View view) {
        finish();
    }

    void m19lambda$onCreate$1$comnebulosacarlauncherAppsActivity(AdapterView adapterView, View view, int i, long j) {
        AppEntry appEntry = this.visibles.get(i);
        if (this.elegirPara.length() > 0) {
            Tema.prefs(this).edit().putString(Tema.K_APP_RADIO, appEntry.paquete).apply();
            Toast.makeText(this, appEntry.etiqueta + " asignada al botón", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        Intent launchIntentForPackage = getPackageManager().getLaunchIntentForPackage(appEntry.paquete);
        if (launchIntentForPackage != null) {
            startActivity(launchIntentForPackage);
        } else {
            Toast.makeText(this, "No se puede abrir " + appEntry.etiqueta, 0).show();
        }
    }

    boolean m20lambda$onCreate$2$comnebulosacarlauncherAppsActivity(AdapterView adapterView, View view, int i, long j) {
        AppEntry appEntry = this.visibles.get(i);
        int iAlternar = Favoritos.alternar(this, appEntry.paquete);
        if (iAlternar == 1) {
            Toast.makeText(this, appEntry.etiqueta + " fijada en la pantalla principal", 0).show();
        } else if (iAlternar == 0) {
            Toast.makeText(this, appEntry.etiqueta + " quitada de favoritas", 0).show();
        } else {
            Toast.makeText(this, "Ya tienes 6 favoritas. Quita una primero.", 0).show();
        }
        this.adapter.refrescarFavoritos();
        this.adapter.notifyDataSetChanged();
        return true;
    }

    void m22lambda$onCreate$4$comnebulosacarlauncherAppsActivity() {
        final List<AppEntry> listCargarAppsInstaladas = cargarAppsInstaladas();
        runOnUiThread(new Runnable() { // from class: com.nebulosa.carlauncher.AppsActivity.6
            @Override // java.lang.Runnable
            public final void run() {
                AppsActivity.this.m21lambda$onCreate$3$comnebulosacarlauncherAppsActivity(listCargarAppsInstaladas);
            }
        });
    }

    void m21lambda$onCreate$3$comnebulosacarlauncherAppsActivity(List list) {
        this.todas.clear();
        this.todas.addAll(list);
        aplicarFiltro(this.buscador.getText().toString());
    }

    private List<AppEntry> cargarAppsInstaladas() {
        PackageManager packageManager = getPackageManager();
        Intent intent = new Intent("android.intent.action.MAIN");
        intent.addCategory("android.intent.category.LAUNCHER");
        List<ResolveInfo> listQueryIntentActivities = packageManager.queryIntentActivities(intent, 0);
        ArrayList arrayList = new ArrayList();
        HashSet hashSet = new HashSet();
        for (ResolveInfo resolveInfo : listQueryIntentActivities) {
            String str = resolveInfo.activityInfo.packageName;
            if (!str.equals(getPackageName()) && hashSet.add(str)) {
                arrayList.add(new AppEntry(resolveInfo.loadLabel(packageManager).toString(), str, resolveInfo.loadIcon(packageManager)));
            }
        }
        Collections.sort(arrayList, new Comparator() { // from class: com.nebulosa.carlauncher.AppsActivity.7
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return ((AppEntry) obj).etiqueta.compareToIgnoreCase(((AppEntry) obj2).etiqueta);
            }
        });
        return arrayList;
    }

    public void aplicarFiltro(String str) {
        String lowerCase = str.trim().toLowerCase(Locale.ROOT);
        this.visibles.clear();
        for (AppEntry appEntry : this.todas) {
            if (lowerCase.isEmpty() || appEntry.etiqueta.toLowerCase(Locale.ROOT).contains(lowerCase)) {
                this.visibles.add(appEntry);
            }
        }
        this.adapter.notifyDataSetChanged();
    }

    private static class AppsAdapter extends BaseAdapter {
        private final Context ctx;
        private final List<AppEntry> datos;
        private final Set<String> favoritos = new HashSet();

        @Override // android.widget.Adapter
        public long getItemId(int i) {
            return i;
        }

        AppsAdapter(Context context, List<AppEntry> list) {
            this.ctx = context;
            this.datos = list;
            refrescarFavoritos();
        }

        void refrescarFavoritos() {
            this.favoritos.clear();
            this.favoritos.addAll(Favoritos.cargar(this.ctx));
        }

        @Override // android.widget.Adapter
        public int getCount() {
            return this.datos.size();
        }

        @Override // android.widget.Adapter
        public Object getItem(int i) {
            return this.datos.get(i);
        }

        @Override // android.widget.Adapter
        public View getView(int i, View view, ViewGroup viewGroup) {
            if (view == null) {
                view = LayoutInflater.from(this.ctx).inflate(R.layout.item_app, viewGroup, false);
            }
            AppEntry appEntry = this.datos.get(i);
            ((ImageView) view.findViewById(R.id.itemIcon)).setImageDrawable(appEntry.icono);
            ((TextView) view.findViewById(R.id.itemLabel)).setText(appEntry.etiqueta);
            view.findViewById(R.id.itemStar).setVisibility(this.favoritos.contains(appEntry.paquete) ? 0 : 8);
            return view;
        }
    }
}
