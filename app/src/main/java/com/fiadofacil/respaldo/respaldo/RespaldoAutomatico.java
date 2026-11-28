package com.fiadofacil.respaldo.respaldo;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.Calendar;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/** Programa el respaldo automático diario (por defecto a las 10:00 p. m.). */
public final class RespaldoAutomatico {

    private static final String NOMBRE = "respaldo_diario";
    private static final String PREFS = "respaldo_auto";

    private RespaldoAutomatico() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean activo(Context c) {
        return prefs(c).getBoolean("activo", true);
    }

    public static int hora(Context c) {
        return prefs(c).getInt("hora", 22);
    }

    public static int minuto(Context c) {
        return prefs(c).getInt("minuto", 0);
    }

    /** Se llama al abrir la app: si ya estaba programado, lo deja como está. */
    public static void asegurar(Context c) {
        programar(c, false);
    }

    public static void configurar(Context c, boolean activo, int hora, int minuto) {
        prefs(c).edit().putBoolean("activo", activo).putInt("hora", hora).putInt("minuto", minuto).apply();
        programar(c, true);
    }

    private static void programar(Context c, boolean reprogramar) {
        WorkManager wm = WorkManager.getInstance(c.getApplicationContext());
        if (!activo(c)) {
            wm.cancelUniqueWork(NOMBRE);
            return;
        }
        PeriodicWorkRequest pedido = new PeriodicWorkRequest.Builder(RespaldoWorker.class, 24, TimeUnit.HOURS)
                .setInitialDelay(milisHastaLaHora(hora(c), minuto(c)), TimeUnit.MILLISECONDS)
                .setConstraints(new Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
                .build();
        wm.enqueueUniquePeriodicWork(NOMBRE,
                reprogramar ? ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE : ExistingPeriodicWorkPolicy.KEEP,
                pedido);
    }

    /** Cuánto falta para la próxima vez que el reloj marque esa hora. */
    static long milisHastaLaHora(int hora, int minuto) {
        Calendar ahora = Calendar.getInstance();
        Calendar objetivo = (Calendar) ahora.clone();
        objetivo.set(Calendar.HOUR_OF_DAY, hora);
        objetivo.set(Calendar.MINUTE, minuto);
        objetivo.set(Calendar.SECOND, 0);
        objetivo.set(Calendar.MILLISECOND, 0);
        if (!objetivo.after(ahora)) objetivo.add(Calendar.DAY_OF_MONTH, 1);
        return objetivo.getTimeInMillis() - ahora.getTimeInMillis();
    }

    /** "10:00 p. m." */
    public static String horaTexto(int hora, int minuto) {
        int h12 = hora % 12 == 0 ? 12 : hora % 12;
        return String.format(Locale.US, "%d:%02d %s", h12, minuto, hora < 12 ? "a. m." : "p. m.");
    }

    public static String descripcion(Context c) {
        if (!activo(c)) return "Desactivado";
        return "Todos los días a las " + horaTexto(hora(c), minuto(c)) + ", si hay internet";
    }
}
