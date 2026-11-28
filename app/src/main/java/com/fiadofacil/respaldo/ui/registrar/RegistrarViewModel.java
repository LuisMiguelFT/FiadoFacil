package com.fiadofacil.respaldo.ui.registrar;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.fiadofacil.respaldo.data.model.Cliente;
import com.fiadofacil.respaldo.data.model.Movimiento;
import com.fiadofacil.respaldo.data.model.Producto;
import com.fiadofacil.respaldo.data.model.RegistroHecho;
import com.fiadofacil.respaldo.data.repository.ClienteRepository;
import com.fiadofacil.respaldo.data.repository.MovimientoRepository;
import com.fiadofacil.respaldo.data.repository.ProductoRepository;
import com.fiadofacil.respaldo.util.RepoCallback;

import java.util.List;

public class RegistrarViewModel extends AndroidViewModel {

    private final MovimientoRepository movimientosRepo;
    private final ClienteRepository clientesRepo;
    public final LiveData<List<Cliente>> clientes;
    public final LiveData<List<Producto>> productos;
    /** Todos los movimientos, para mostrar cuánto debe el cliente elegido. */
    public final LiveData<List<Movimiento>> movimientos;

    public RegistrarViewModel(@NonNull Application app) {
        super(app);
        movimientosRepo = new MovimientoRepository(app);
        clientesRepo = new ClienteRepository(app);
        clientes = clientesRepo.observarActivos();
        movimientos = clientesRepo.observarMovimientos();
        productos = new ProductoRepository(app).observar();
    }

    /** El cliente dio su permiso: desde ahora se le pueden enviar comprobantes por WhatsApp. */
    public void activarMensajes(Cliente c, RepoCallback<Long> cb) {
        Cliente copia = c.copia();
        copia.aceptaRecordatorios = true;
        clientesRepo.guardar(copia, cb);
    }

    public void registrar(Movimiento m, boolean confirmarLimite, double moraPorcentaje, RepoCallback<RegistroHecho> cb) {
        movimientosRepo.registrar(m, confirmarLimite, moraPorcentaje, cb);
    }
}
