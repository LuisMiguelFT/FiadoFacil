package com.fiadofacil.respaldo.ui.detalle;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.Observer;

import com.fiadofacil.respaldo.data.model.Cliente;
import com.fiadofacil.respaldo.data.model.ClienteConSaldo;
import com.fiadofacil.respaldo.data.model.Movimiento;
import com.fiadofacil.respaldo.data.model.Producto;
import com.fiadofacil.respaldo.data.repository.ClienteRepository;
import com.fiadofacil.respaldo.data.repository.MovimientoRepository;
import com.fiadofacil.respaldo.data.repository.ProductoRepository;
import com.fiadofacil.respaldo.util.CalculadoraSaldo;
import com.fiadofacil.respaldo.util.RepoCallback;
import com.fiadofacil.respaldo.util.ConfigBodega;
import com.fiadofacil.respaldo.util.MensajesWhatsApp;
import com.fiadofacil.respaldo.util.WhatsAppHelper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DetalleViewModel extends AndroidViewModel {

    private final ClienteRepository clientesRepo;
    private final MovimientoRepository movimientosRepo;

    private LiveData<Cliente> cliente;
    private LiveData<List<Movimiento>> movimientos;
    private final MediatorLiveData<ClienteConSaldo> estado = new MediatorLiveData<>();
    /** Precios del catálogo, para fiados antiguos que no guardaron el precio unitario. */
    private final Map<String, Double> catalogo = new HashMap<>();
    private final Observer<List<Producto>> observadorCatalogo = lista -> {
        catalogo.clear();
        for (Producto p : lista) if (p.precio > 0) catalogo.put(p.nombre, p.precio);
    };
    private final LiveData<List<Producto>> productos;

    public DetalleViewModel(@NonNull Application app) {
        super(app);
        clientesRepo = new ClienteRepository(app);
        movimientosRepo = new MovimientoRepository(app);
        productos = new ProductoRepository(app).observar();
        productos.observeForever(observadorCatalogo);
    }

    @Override
    protected void onCleared() {
        productos.removeObserver(observadorCatalogo);
        super.onCleared();
    }

    public void cargar(long clienteId) {
        if (cliente != null) return;
        cliente = clientesRepo.observar(clienteId);
        movimientos = movimientosRepo.observarDeCliente(clienteId);
        estado.addSource(cliente, c -> recalcular());
        estado.addSource(movimientos, m -> recalcular());
    }

    private void recalcular() {
        Cliente c = cliente.getValue();
        List<Movimiento> m = movimientos.getValue();
        if (c == null || m == null) return;
        estado.setValue(CalculadoraSaldo.calcular(c, m, System.currentTimeMillis()));
    }

    public LiveData<ClienteConSaldo> getEstado() {
        return estado;
    }

    public LiveData<List<Movimiento>> getMovimientos() {
        return movimientos;
    }

    public void guardar(Cliente c, RepoCallback<Long> cb) {
        clientesRepo.guardar(c, cb);
    }

    public void desactivar(RepoCallback<Void> cb) {
        ClienteConSaldo e = estado.getValue();
        if (e != null) clientesRepo.desactivar(e.cliente, e.saldo, cb);
    }

    public void anular(Movimiento m, RepoCallback<Void> cb) {
        movimientosRepo.anular(m, cb);
    }

    /** Devuelve null si se puede enviar el recordatorio de hoy, o el motivo por el que no. */
    public String validarRecordatorio() {
        ClienteConSaldo e = estado.getValue();
        if (e == null) return "Cargando datos del cliente…";
        return WhatsAppHelper.validarRecordatorio(e.cliente, e.saldo, System.currentTimeMillis());
    }

    public MensajesWhatsApp.Envio prepararRecordatorio(ConfigBodega cfg) {
        ClienteConSaldo e = estado.getValue();
        List<Movimiento> movs = movimientos.getValue();
        if (e == null || movs == null) return null;
        return MensajesWhatsApp.recordatorio(e, CalculadoraSaldo.pendientes(movs), cfg, catalogo);
    }

    public void marcarRecordatorio() {
        ClienteConSaldo e = estado.getValue();
        if (e != null) clientesRepo.marcarRecordatorio(e.cliente.id);
    }
}
