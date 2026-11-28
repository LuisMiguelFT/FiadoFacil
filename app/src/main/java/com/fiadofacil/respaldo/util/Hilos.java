package com.fiadofacil.respaldo.util;

import android.os.Handler;
import android.os.Looper;

import com.fiadofacil.respaldo.data.local.AppDatabase;

public final class Hilos {

    private static final Handler PRINCIPAL = new Handler(Looper.getMainLooper());

    private Hilos() {
    }

    public static void fondo(Runnable tarea) {
        AppDatabase.EXECUTOR.execute(tarea);
    }

    public static void principal(Runnable tarea) {
        PRINCIPAL.post(tarea);
    }
}
