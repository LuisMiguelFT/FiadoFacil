package com.fiadofacil.respaldo.data.repository;

import android.content.Context;
import android.database.sqlite.SQLiteConstraintException;

import androidx.lifecycle.LiveData;

import com.fiadofacil.respaldo.data.local.AppDatabase;
import com.fiadofacil.respaldo.data.local.ClienteDao;
import com.fiadofacil.respaldo.data.local.MovimientoDao;
import com.fiadofacil.respaldo.data.model.Cliente;
import com.fiadofacil.respaldo.data.model.Movimiento;
import com.fiadofacil.respaldo.util.Hilos;
import com.fiadofacil.respaldo.util.RepoCallback;
import com.fiadofacil.respaldo.util.Resultado;

import java.util.List;

/** CRUD de clientes con validaciones y manejo de errores. */
public class ClienteRepository {

    private final ClienteDao dao;
    private final MovimientoDao movimientoDao;

    public ClienteRepository(Context context) {
        AppDatabase db = AppDatabase.get(context);
        dao = db.clienteDao();
        movimientoDao = db.movimientoDao();
    }

    public LiveData<List<Cliente>> observarActivos() {
        return dao.observarActivos();
    }

    public LiveData<Cliente> observar(long id) {
        return dao.observarPorId(id);
    }

    public LiveData<List<Movimiento>> observarMovimientos() {
        return movimientoDao.observarTodos();
    }

    /** Crea (id = 0) o actualiza un cliente. */
    public void guardar(Cliente c, RepoCallback<Long> cb) {
        String error = validar(c);
        if (error != null) {
            cb.alTerminar(Resultado.fallo(error));
            return;
        }
        Hilos.fondo(() -> {
            Resultado<Long> r;
            try {
                if (c.id == 0) {
                    r = Resultado.exito(dao.insertar(c));
                } else {
                    dao.actualizar(c);
                    r = Resultado.exito(c.id);
                }
            } catch (SQLiteConstraintException e) {
                r = Resultado.fallo("Ese celular ya está registrado en otro cliente (RN-02).");
            } catch (Exception e) {
                r = Resultado.fallo("No se pudo guardar el cliente.");
            }
            Resultado<Long> fin = r;
            Hilos.principal(() -> cb.alTerminar(fin));
        });
    }

    static String validar(Cliente c) {
        c.nombre = c.nombre == null ? "" : c.nombre.trim();
        if (c.nombre.isEmpty()) return "Escribe el nombre del cliente (RN-01).";
        if (c.celular != null) {
            c.celular = c.celular.trim();
            if (c.celular.isEmpty()) c.celular = null;
        }
        if (c.celular != null && !c.celular.matches("9\\d{8}")) {
            return "El celular debe tener 9 dígitos y empezar con 9.";
        }
        c.dni = vacioANulo(c.dni);
        c.direccion = vacioANulo(c.direccion);
        if (c.dni != null && !c.dni.matches("\\d{8}")) return "El DNI debe tener 8 dígitos.";
        if (c.limiteCredito <= 0) return "El límite de crédito debe ser mayor a S/ 0.00.";
        if (c.aceptaRecordatorios && c.celular == null) {
            return "Para enviar recordatorios se necesita el celular del cliente.";
        }
        return null;
    }

    private static String vacioANulo(String s) {
        if (s == null) return null;
        s = s.trim();
        return s.isEmpty() ? null : s;
    }

    /** Un cliente con deuda no se elimina; uno sin deuda se desactiva (RN-09). */
    public void desactivar(Cliente c, double saldo, RepoCallback<Void> cb) {
        if (saldo > 0.009) {
            cb.alTerminar(Resultado.fallo("No se puede eliminar: el cliente tiene deuda pendiente (RN-09)."));
            return;
        }
        Hilos.fondo(() -> {
            dao.desactivar(c.id);
            Hilos.principal(() -> cb.alTerminar(Resultado.exito(null)));
        });
    }

    public void marcarRecordatorio(long id) {
        long ahora = System.currentTimeMillis();
        Hilos.fondo(() -> dao.marcarRecordatorio(id, ahora));
    }
}
