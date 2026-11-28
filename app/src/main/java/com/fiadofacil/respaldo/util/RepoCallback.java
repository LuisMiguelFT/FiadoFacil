package com.fiadofacil.respaldo.util;

/** Respuesta de los repositorios hacia el ViewModel (siempre en el hilo principal). */
public interface RepoCallback<T> {
    void alTerminar(Resultado<T> resultado);
}
