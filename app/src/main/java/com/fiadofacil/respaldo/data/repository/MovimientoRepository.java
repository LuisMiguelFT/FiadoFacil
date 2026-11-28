package com.fiadofacil.respaldo.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.fiadofacil.respaldo.data.local.AppDatabase;
import com.fiadofacil.respaldo.data.local.ClienteDao;
import com.fiadofacil.respaldo.data.local.MovimientoDao;
import com.fiadofacil.respaldo.data.model.Cliente;
import com.fiadofacil.respaldo.data.model.ClienteConSaldo;
import com.fiadofacil.respaldo.data.model.Movimiento;
import com.fiadofacil.respaldo.data.model.RegistroHecho;
import com.fiadofacil.respaldo.util.CalculadoraSaldo;
import com.fiadofacil.respaldo.util.Formato;
import com.fiadofacil.respaldo.util.Hilos;
import com.fiadofacil.respaldo.util.RepoCallback;
import com.fiadofacil.respaldo.util.Resultado;
import com.fiadofacil.respaldo.util.Semaforo;

import java.util.List;
import java.util.Locale;

/** Registro y anulación de deudas, pagos y moras aplicando las reglas de negocio. */
public class MovimientoRepository {

    /** Porcentaje de mora sugerido para clientes en rojo que siguen fiando. */
    public static final double MORA_SUGERIDA = 5.0;

    private final AppDatabase db;
    private final MovimientoDao dao;
    private final ClienteDao clienteDao;

    public MovimientoRepository(Context context) {
        db = AppDatabase.get(context);
        dao = db.movimientoDao();
        clienteDao = db.clienteDao();
    }

    public LiveData<List<Movimiento>> observarDeCliente(long clienteId) {
        return dao.observarDeCliente(clienteId);
    }

    /**
     * Guarda una deuda o un pago.
     *
     * @param confirmarLimite true si el bodeguero ya aceptó fiar por encima del límite (RN-06).
     * @param moraPorcentaje  -1 si aún no se decidió; 0 o más si el cliente está en rojo y se acepta fiar con mora (RN-13).
     */
    public void registrar(Movimiento m, boolean confirmarLimite, double moraPorcentaje, RepoCallback<RegistroHecho> cb) {
        if (m.clienteId == 0) {
            cb.alTerminar(Resultado.fallo("Elige un cliente de la lista."));
            return;
        }
        if (m.monto <= 0) {
            cb.alTerminar(Resultado.fallo("El monto debe ser mayor a S/ 0.00 (RN-03)."));
            return;
        }
        if (m.monto > 10000) {
            cb.alTerminar(Resultado.fallo("Revisa el monto: parece demasiado alto."));
            return;
        }
        Hilos.fondo(() -> {
            Resultado<RegistroHecho> r;
            Cliente c = clienteDao.buscarPorId(m.clienteId);
            if (c == null) {
                r = Resultado.fallo("El cliente no existe.");
            } else {
                List<Movimiento> movs = dao.listarDeCliente(m.clienteId);
                ClienteConSaldo estado = CalculadoraSaldo.calcular(c, movs, System.currentTimeMillis());
                double saldo = CalculadoraSaldo.saldo(movs);

                if (!m.esDeuda()) {
                    if (m.monto > saldo + 0.009) {
                        r = Resultado.fallo("El pago (" + Formato.soles(m.monto) + ") es mayor que la deuda ("
                                + Formato.soles(Math.max(0, saldo)) + ") (RN-05).");
                    } else {
                        r = insertar(c, m, null, saldo - m.monto);
                    }
                } else if (estado.semaforo == Semaforo.ROJO && moraPorcentaje < 0) {
                    r = Resultado.fallo(Resultado.COD_ROJO, c.nombre + " está en ROJO: debe "
                            + Formato.soles(estado.saldo) + " con " + Formato.dias(estado.diasAtraso)
                            + " de atraso.\n\nPara seguir fiándole se cobra una mora sobre su deuda actual.",
                            estado.saldo);
                } else {
                    double mora = 0;
                    if (estado.semaforo == Semaforo.ROJO && moraPorcentaje > 0) {
                        mora = Math.round(estado.saldo * moraPorcentaje) / 100.0;
                    }
                    if (!confirmarLimite && saldo + mora + m.monto > c.limiteCredito + 0.009) {
                        r = Resultado.fallo(Resultado.COD_LIMITE, "Con esta deuda"
                                + (mora > 0 ? " y la mora" : "") + ", " + c.nombre + " debería "
                                + Formato.soles(saldo + mora + m.monto) + " y su límite es "
                                + Formato.soles(c.limiteCredito) + ".");
                    } else {
                        Movimiento movMora = null;
                        if (mora > 0) {
                            movMora = new Movimiento();
                            movMora.clienteId = c.id;
                            movMora.tipo = Movimiento.MORA;
                            movMora.monto = mora;
                            movMora.fecha = System.currentTimeMillis();
                            movMora.descripcion = String.format(Locale.US, "Mora %.1f%% por %s de atraso",
                                    moraPorcentaje, Formato.dias(estado.diasAtraso));
                        }
                        r = insertar(c, m, movMora, saldo + mora + m.monto);
                    }
                }
            }
            Resultado<RegistroHecho> fin = r;
            Hilos.principal(() -> cb.alTerminar(fin));
        });
    }

    private Resultado<RegistroHecho> insertar(Cliente c, Movimiento m, Movimiento mora, double saldoNuevo) {
        try {
            db.runInTransaction(() -> {
                if (mora != null) dao.insertar(mora);
                dao.insertar(m);
            });
            String texto = m.esDeuda() ? "Deuda registrada" : "Pago registrado";
            if (mora != null) texto += " · Mora aplicada: " + Formato.soles(mora.monto);
            return Resultado.exito(new RegistroHecho(c, m, mora, saldoNuevo, texto));
        } catch (Exception e) {
            return Resultado.fallo("No se pudo guardar el movimiento.");
        }
    }

    /** Anula un movimiento sin borrarlo (RN-10). */
    public void anular(Movimiento m, RepoCallback<Void> cb) {
        Hilos.fondo(() -> {
            Resultado<Void> r;
            double saldo = CalculadoraSaldo.saldo(dao.listarDeCliente(m.clienteId));
            if (m.esDeuda() && saldo - m.monto < -0.009) {
                r = Resultado.fallo("No se puede anular porque ya fue pagado. Anula primero el pago.");
            } else {
                dao.anular(m.id);
                r = Resultado.exito(null);
            }
            Resultado<Void> fin = r;
            Hilos.principal(() -> cb.alTerminar(fin));
        });
    }
}
