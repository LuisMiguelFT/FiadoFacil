package com.fiadofacil.respaldo.data.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import java.util.HashMap;
import java.util.Map;

/** Cliente de la bodega (tabla "clientes"). */
@Entity(tableName = "clientes", indices = {@Index(value = "celular", unique = true)})
public class Cliente {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String nombre = "";

    /** 9 dígitos; puede ser null si el cliente no dio su número. */
    public String celular;

    public double limiteCredito = 100.0;

    /** Consentimiento para recibir recordatorios por WhatsApp (RN-11). */
    public boolean aceptaRecordatorios;

    /** Un cliente con deuda no se elimina: se desactiva (RN-09). */
    public boolean activo = true;

    public long ultimoRecordatorio;

    /** "M" = varón, "F" = mujer, null = sin dato. */
    public String genero;

    /** DNI (8 dígitos), opcional. */
    public String dni;

    /** Dirección o referencia de la casa, opcional. */
    public String direccion;

    /** Ruta de la foto de perfil guardada en el celular, opcional. */
    public String foto;

    public Cliente copia() {
        Cliente c = new Cliente();
        c.id = id;
        c.nombre = nombre;
        c.celular = celular;
        c.limiteCredito = limiteCredito;
        c.aceptaRecordatorios = aceptaRecordatorios;
        c.activo = activo;
        c.ultimoRecordatorio = ultimoRecordatorio;
        c.genero = genero;
        c.dni = dni;
        c.direccion = direccion;
        c.foto = foto;
        return c;
    }

    /** Convierte el cliente en un mapa para guardarlo en Cloud Firestore. */
    public Map<String, Object> aMapa() {
        Map<String, Object> m = new HashMap<>();
        m.put("id", id);
        m.put("nombre", nombre);
        m.put("celular", celular);
        m.put("limiteCredito", limiteCredito);
        m.put("aceptaRecordatorios", aceptaRecordatorios);
        m.put("activo", activo);
        m.put("ultimoRecordatorio", ultimoRecordatorio);
        m.put("genero", genero);
        m.put("dni", dni);
        m.put("direccion", direccion);
        return m;
    }

    public static Cliente desdeMapa(Map<String, Object> m) {
        Cliente c = new Cliente();
        c.id = largo(m.get("id"));
        Object nombre = m.get("nombre");
        c.nombre = nombre == null ? "" : nombre.toString();
        Object cel = m.get("celular");
        c.celular = cel == null ? null : cel.toString();
        c.limiteCredito = decimal(m.get("limiteCredito"));
        c.aceptaRecordatorios = Boolean.TRUE.equals(m.get("aceptaRecordatorios"));
        c.activo = m.get("activo") == null || Boolean.TRUE.equals(m.get("activo"));
        c.ultimoRecordatorio = largo(m.get("ultimoRecordatorio"));
        Object g = m.get("genero");
        c.genero = g == null ? null : g.toString();
        Object dni = m.get("dni");
        c.dni = dni == null ? null : dni.toString();
        Object dir = m.get("direccion");
        c.direccion = dir == null ? null : dir.toString();
        return c;
    }

    static long largo(Object o) {
        return o instanceof Number ? ((Number) o).longValue() : 0L;
    }

    static double decimal(Object o) {
        return o instanceof Number ? ((Number) o).doubleValue() : 0d;
    }
}
