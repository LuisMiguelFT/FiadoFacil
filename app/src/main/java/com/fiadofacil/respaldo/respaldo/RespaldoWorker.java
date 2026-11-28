package com.fiadofacil.respaldo.respaldo;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.fiadofacil.respaldo.data.repository.AuthRepository;
import com.fiadofacil.respaldo.data.repository.RespaldoRepository;
import com.google.firebase.auth.FirebaseAuth;

/**
 * Tarea en segundo plano que hace el respaldo automático diario.
 * Android la ejecuta cerca de la hora elegida y solo cuando hay internet.
 * Usa el respaldo inteligente, así que si no hubo cambios casi no gasta nada.
 */
public class RespaldoWorker extends Worker {

    public RespaldoWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context c = getApplicationContext();
        // Sin Firebase o sin sesión no hay nube a donde subir: no es un error
        if (!AuthRepository.firebaseDisponible(c) || FirebaseAuth.getInstance().getCurrentUser() == null) {
            return Result.success();
        }
        try {
            new RespaldoRepository(c).respaldarAhora("auto");
            return Result.success();
        } catch (Exception e) {
            // Señal débil o falla temporal: se vuelve a intentar un poco más tarde
            return getRunAttemptCount() < 3 ? Result.retry() : Result.failure();
        }
    }
}
