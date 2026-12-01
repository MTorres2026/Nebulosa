package com.nebulosa.carlauncher;

import android.app.Application;
import android.content.Intent;
import android.os.Process;
import android.util.Log;
import java.io.File;
import java.io.FileOutputStream;

/* JADX INFO: loaded from: classes2.dex */
public final class CrashApp3721 extends Application {
    @Override // android.app.Application
    public void onCreate() {
        super.onCreate();
        /* v125: botón «Inicio» en todas las pantallas. */
        InicioGlobal.instalar(this);
        final Thread.UncaughtExceptionHandler defaultUncaughtExceptionHandler = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() { // from class: com.nebulosa.carlauncher.CrashApp3721.1
            @Override // java.lang.Thread.UncaughtExceptionHandler
            public void uncaughtException(Thread thread, Throwable th) {
                try {
                    String stackTraceString = Log.getStackTraceString(th);
                    FileOutputStream fileOutputStream = new FileOutputStream(new File(CrashApp3721.this.getFilesDir(), "nebulosa-crash.txt"));
                    fileOutputStream.write(stackTraceString.getBytes("UTF-8"));
                    fileOutputStream.close();
                    Intent intent = new Intent(CrashApp3721.this, (Class<?>) CrashView3721.class);
                    intent.putExtra("trace", stackTraceString);
                    intent.addFlags(268468224);
                    CrashApp3721.this.startActivity(intent);
                } catch (Throwable th2) {
                }
                Thread.UncaughtExceptionHandler uncaughtExceptionHandler = defaultUncaughtExceptionHandler;
                if (uncaughtExceptionHandler != null) {
                    uncaughtExceptionHandler.uncaughtException(thread, th);
                } else {
                    Process.killProcess(Process.myPid());
                    System.exit(10);
                }
            }
        });
    }
}
