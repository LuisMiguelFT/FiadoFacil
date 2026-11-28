package com.fiadofacil.respaldo.util;

import com.fiadofacil.respaldo.data.model.Cliente;
import com.fiadofacil.respaldo.data.model.ClienteConSaldo;
import com.fiadofacil.respaldo.data.model.Movimiento;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Calcula saldo y días de atraso. Los pagos se aplican a las deudas más antiguas (RN-08). */
public final class CalculadoraSaldo {

    private static final long DIA = 86_400_000L;

    private CalculadoraSaldo() {
    }

    /** Saldo = suma de deudas − suma de pagos (RN-04). Ignora los anulados. */
    public static double saldo(List<Movimiento> movimientos) {
        double total = 0;
        for (Movimiento m : movimientos) {
            if (m.anulado) continue;
            total += m.esDeuda() ? m.monto : -m.monto;
        }
        return total;
    }

    public static ClienteConSaldo calcular(Cliente c, List<Movimiento> movimientos, long ahora) {
        List<Movimiento> deudas = new ArrayList<>();
        double pagos = 0;
        for (Movimiento m : movimientos) {
            if (m.clienteId != c.id || m.anulado) continue;
            if (m.esDeuda()) deudas.add(m);
            else pagos += m.monto;
        }
        deudas.sort((a, b) -> Long.compare(a.fecha, b.fecha));

        double saldo = 0;
        long deudaMasAntigua = 0;
        for (Movimiento d : deudas) {
            double pendiente = d.monto;
            if (pagos > 0) {
                double aplicado = Math.min(pagos, pendiente);
                pendiente -= aplicado;
                pagos -= aplicado;
            }
            if (pendiente > 0.009) {
                saldo += pendiente;
                if (deudaMasAntigua == 0) deudaMasAntigua = d.fecha;
            }
        }
        int dias = deudaMasAntigua == 0 ? 0 : (int) Math.max(0, (ahora - deudaMasAntigua) / DIA);
        return new ClienteConSaldo(c, saldo, dias, Semaforo.desde(saldo, dias));
    }

    public static List<ClienteConSaldo> calcularTodos(List<Cliente> clientes, List<Movimiento> movimientos) {
        Map<Long, List<Movimiento>> porCliente = new HashMap<>();
        for (Movimiento m : movimientos) {
            List<Movimiento> lista = porCliente.get(m.clienteId);
            if (lista == null) {
                lista = new ArrayList<>();
                porCliente.put(m.clienteId, lista);
            }
            lista.add(m);
        }
        long ahora = System.currentTimeMillis();
        List<ClienteConSaldo> resultado = new ArrayList<>();
        for (Cliente c : clientes) {
            List<Movimiento> movs = porCliente.get(c.id);
            resultado.add(calcular(c, movs == null ? new ArrayList<>() : movs, ahora));
        }
        return resultado;
    }

    /** Deuda (o mora) que todavía tiene monto por pagar. */
    public static class Pendiente {
        public final Movimiento movimiento;
        public final double pendiente;

        Pendiente(Movimiento movimiento, double pendiente) {
            this.movimiento = movimiento;
            this.pendiente = pendiente;
        }
    }

    /** Deudas que siguen sin pagar, de la más antigua a la más reciente (pagos aplicados según RN-08). */
    public static List<Pendiente> pendientes(List<Movimiento> movimientos) {
        List<Movimiento> deudas = new ArrayList<>();
        double pagos = 0;
        for (Movimiento m : movimientos) {
            if (m.anulado) continue;
            if (m.esDeuda()) deudas.add(m);
            else pagos += m.monto;
        }
        deudas.sort((a, b) -> Long.compare(a.fecha, b.fecha));
        List<Pendiente> resultado = new ArrayList<>();
        for (Movimiento d : deudas) {
            double pendiente = d.monto;
            if (pagos > 0) {
                double aplicado = Math.min(pagos, pendiente);
                pendiente -= aplicado;
                pagos -= aplicado;
            }
            if (pendiente > 0.009) resultado.add(new Pendiente(d, pendiente));
        }
        return resultado;
    }
}
