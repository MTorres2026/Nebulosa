package com.nebulosa.carlauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.view.View;
import java.util.List;

/* JADX INFO: loaded from: classes.dex */
public class SplitDock3726 implements View.OnClickListener {
    private final Activity a;

    public class Crear implements DialogInterface.OnClickListener {
        private final Activity a;

        public Crear(Activity activity) {
            this.a = activity;
        }

        @Override // android.content.DialogInterface.OnClickListener
        public void onClick(DialogInterface dialogInterface, int i) {
            AccesosSplit.abrirCreador(this.a, null);
        }
    }

    public class Eleccion implements DialogInterface.OnClickListener {
        private final Activity a;
        private final List l;

        public Eleccion(Activity activity, List list) {
            this.a = activity;
            this.l = list;
        }

        @Override // android.content.DialogInterface.OnClickListener
        public void onClick(DialogInterface dialogInterface, int i) {
            AccesosSplit.lanzar(this.a, (AccesosSplit.Entrada) this.l.get(i));
        }
    }

    public SplitDock3726(Activity activity) {
        this.a = activity;
    }

    @Override // android.view.View.OnClickListener
    public void onClick(View view) {
        int size;
        Activity activity = this.a;
        List listEntradasDock3731 = AccesosSplit.entradasDock3731(activity);
        if (listEntradasDock3731 == null || (size = listEntradasDock3731.size()) <= 0) {
            AccesosSplit.abrirCreador(activity, null);
            return;
        }
        CharSequence[] charSequenceArr = new CharSequence[size];
        for (int i = 0; i < size; i++) {
            charSequenceArr[i] = ((AccesosSplit.Entrada) listEntradasDock3731.get(i)).etiqueta;
        }
        new AlertDialog.Builder(activity).setTitle("Elige un par para iniciar").setItems(charSequenceArr, new Eleccion(activity, listEntradasDock3731)).setNeutralButton("Crear / app Split", new Crear(activity)).setNegativeButton("Cerrar", (DialogInterface.OnClickListener) null).show();
    }
}
