package com.fiadofacil.respaldo.util;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

/** Modo claro / oscuro manual (botón de la luna y el sol). */
public final class Tema {

    private static final String PREFS = "tema";
    private static final String CLAVE = "oscuro";

    private Tema() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean esOscuro(Context c) {
        return prefs(c).getBoolean(CLAVE, false);
    }

    public static void aplicarGuardado(Context c) {
        AppCompatDelegate.setDefaultNightMode(esOscuro(c)
                ? AppCompatDelegate.MODE_NIGHT_YES
                : AppCompatDelegate.MODE_NIGHT_NO);
    }

    /** Cambia de claro a oscuro (o al revés), lo guarda y lo aplica a toda la app. */
    public static void alternar(Context c) {
        prefs(c).edit().putBoolean(CLAVE, !esOscuro(c)).apply();
        aplicarGuardado(c);
    }
}
