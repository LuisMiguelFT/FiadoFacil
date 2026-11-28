package com.fiadofacil.respaldo.data.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import java.util.HashMap;
import java.util.Map;

/** Deuda o pago de un cliente (tabla "movimientos"). */
@Entity(tableName = "movimientos",
        foreignKeys = @ForeignKey(entity = Cliente.class,
                parentColumns = "id",
                childColumns = "clienteId",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index("clienteId")})
public class Movimiento {

    public static final String DEUDA = "DEUDA";
    public static final String PAGO = "PAGO";
    /** Recargo por mora: se cobra cuando un cliente en rojo sigue fiando. */
    public static final String MORA = "MORA";

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long clienteId;

    @NonNull
    public String tipo = DEUDA;

    public double monto;

    public String descripcion;

    /** Fecha en milisegundos. */
    public long fecha;

    /** Los movimientos no se borran: se anulan y quedan en el historial (RN-10). */
    public boolean anulado;

    /** Deuda y mora suman al saldo; el pago resta. */
    public boolean esDeuda() {
        return DEUDA.equals(tipo) || MORA.equals(tipo);
    }

    public boolean esMora() {
        return MORA.equals(tipo);
    }

    public Map<String, Object> aMapa() {
        Map<String, Object> m = new HashMap<>();
        m.put("id", id);
        m.put("clienteId", clienteId);
        m.put("tipo", tipo);
        m.put("monto", monto);
        m.put("descripcion", descripcion);
        m.put("fecha", fecha);
        m.put("anulado", anulado);
        return m;
    }

    public static Movimiento desdeMapa(Map<String, Object> m) {
        Movimiento x = new Movimiento();
        x.id = Cliente.largo(m.get("id"));
        x.clienteId = Cliente.largo(m.get("clienteId"));
        Object t = m.get("tipo");
        x.tipo = PAGO.equals(t) ? PAGO : MORA.equals(t) ? MORA : DEUDA;
        x.monto = Cliente.decimal(m.get("monto"));
        Object d = m.get("descripcion");
        x.descripcion = d == null ? null : d.toString();
        x.fecha = Cliente.largo(m.get("fecha"));
        x.anulado = Boolean.TRUE.equals(m.get("anulado"));
        return x;
    }
}
