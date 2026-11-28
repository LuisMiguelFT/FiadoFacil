package com.fiadofacil.respaldo.data.model;

/** Resultado de registrar una deuda o un pago: sirve para armar el comprobante de WhatsApp. */
public class RegistroHecho {
    public final Cliente cliente;
    public final Movimiento movimiento;
    /** Mora aplicada junto con la deuda (puede ser null). */
    public final Movimiento mora;
    public final double saldoNuevo;
    public final String mensaje;

    public RegistroHecho(Cliente cliente, Movimiento movimiento, Movimiento mora, double saldoNuevo, String mensaje) {
        this.cliente = cliente;
        this.movimiento = movimiento;
        this.mora = mora;
        this.saldoNuevo = saldoNuevo;
        this.mensaje = mensaje;
    }
}
