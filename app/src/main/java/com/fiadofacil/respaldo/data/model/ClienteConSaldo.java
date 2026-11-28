package com.fiadofacil.respaldo.data.model;

import com.fiadofacil.respaldo.util.Semaforo;

/** Cliente con su saldo, días de atraso y color de semáforo ya calculados. */
public class ClienteConSaldo {
    public final Cliente cliente;
    public final double saldo;
    public final int diasAtraso;
    public final Semaforo semaforo;

    public ClienteConSaldo(Cliente cliente, double saldo, int diasAtraso, Semaforo semaforo) {
        this.cliente = cliente;
        this.saldo = saldo;
        this.diasAtraso = diasAtraso;
        this.semaforo = semaforo;
    }
}
