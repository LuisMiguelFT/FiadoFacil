package com.fiadofacil.respaldo.util;

import com.fiadofacil.respaldo.R;

/** Semáforo de clientes (RN-07): verde hasta 15 días, amarillo 16 a 30, rojo más de 30. */
public enum Semaforo {
    VERDE(R.color.verde, R.color.fondo_verde, "Verde", "Al día: está pagando a tiempo"),
    AMARILLO(R.color.amarillo, R.color.fondo_amarillo, "Amarillo", "Se está atrasando: conviene recordarle"),
    ROJO(R.color.rojo, R.color.fondo_rojo, "Rojo", "Deuda antigua: cobrar primero. Si sigue fiando, se cobra mora");

    public final int color;
    public final int fondo;
    public final String nombre;
    public final String descripcion;

    Semaforo(int color, int fondo, String nombre, String descripcion) {
        this.color = color;
        this.fondo = fondo;
        this.nombre = nombre;
        this.descripcion = descripcion;
    }

    public static Semaforo desde(double saldo, int diasAtraso) {
        if (saldo <= 0.009 || diasAtraso <= 15) return VERDE;
        if (diasAtraso <= 30) return AMARILLO;
        return ROJO;
    }
}
