package com.fiadofacil.respaldo.util;

/** Resultado de una operación: datos si salió bien o un mensaje de error. */
public class Resultado<T> {

    /** Código especial: el fiado supera el límite de crédito y requiere confirmación (RN-06). */
    public static final String COD_LIMITE = "LIMITE";
    /** Código especial: el cliente está en rojo; para seguir fiando se aplica mora. */
    public static final String COD_ROJO = "ROJO";

    public final T datos;
    public final String error;
    public final String codigo;
    /** Dato numérico extra (por ejemplo, la deuda actual del cliente en rojo). */
    public final double valor;

    private Resultado(T datos, String error, String codigo, double valor) {
        this.datos = datos;
        this.error = error;
        this.codigo = codigo;
        this.valor = valor;
    }

    public static <T> Resultado<T> exito(T datos) {
        return new Resultado<>(datos, null, null, 0);
    }

    public static <T> Resultado<T> fallo(String error) {
        return new Resultado<>(null, error, null, 0);
    }

    public static <T> Resultado<T> fallo(String codigo, String error) {
        return new Resultado<>(null, error, codigo, 0);
    }

    public static <T> Resultado<T> fallo(String codigo, String error, double valor) {
        return new Resultado<>(null, error, codigo, valor);
    }

    public boolean esExito() {
        return error == null;
    }
}
