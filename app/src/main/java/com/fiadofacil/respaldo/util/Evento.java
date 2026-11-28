package com.fiadofacil.respaldo.util;

/** Envuelve un mensaje para mostrarlo una sola vez (por ejemplo, al girar la pantalla). */
public class Evento<T> {
    private final T contenido;
    private boolean usado;

    public Evento(T contenido) {
        this.contenido = contenido;
    }

    public T tomar() {
        if (usado) return null;
        usado = true;
        return contenido;
    }
}
