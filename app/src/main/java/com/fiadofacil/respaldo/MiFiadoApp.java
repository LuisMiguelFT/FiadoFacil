package com.fiadofacil.respaldo;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.fiadofacil.respaldo.respaldo.RespaldoAutomatico;
import com.fiadofacil.respaldo.util.ConfigBodega;
import com.fiadofacil.respaldo.util.Tema;

import java.util.Locale;

/**
 * Clase Application: aplica el modo claro/oscuro elegido por el usuario
 * y mantiene actualizada la franja fija "BODEGA CRUZ DE CHALPÓN" en todas las pantallas.
 */
public class MiFiadoApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        Tema.aplicarGuardado(this);
        RespaldoAutomatico.asegurar(this);
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override
            public void onActivityResumed(@NonNull Activity activity) {
                pintarFranja(activity);
            }

            @Override
            public void onActivityCreated(@NonNull Activity a, @Nullable Bundle b) {
            }

            @Override
            public void onActivityStarted(@NonNull Activity a) {
            }

            @Override
            public void onActivityPaused(@NonNull Activity a) {
            }

            @Override
            public void onActivityStopped(@NonNull Activity a) {
            }

            @Override
            public void onActivitySaveInstanceState(@NonNull Activity a, @NonNull Bundle b) {
            }

            @Override
            public void onActivityDestroyed(@NonNull Activity a) {
            }
        });
    }

    /** Escribe el nombre de la bodega (en mayúsculas) en la franja superior, si la pantalla la tiene. */
    public static void pintarFranja(Activity activity) {
        TextView tv = activity.findViewById(R.id.tvFranjaBodega);
        if (tv != null) {
            tv.setText(new ConfigBodega(activity).bodega().toUpperCase(new Locale("es", "PE")));
        }
    }
}
