package com.fiadofacil.respaldo.ui.clientes;

import android.app.Application;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.fiadofacil.respaldo.data.model.Cliente;
import com.fiadofacil.respaldo.data.model.ClienteConSaldo;
import com.fiadofacil.respaldo.data.model.Movimiento;
import com.fiadofacil.respaldo.data.repository.AuthRepository;
import com.fiadofacil.respaldo.data.repository.ClienteRepository;
import com.fiadofacil.respaldo.data.repository.ProductoRepository;
import com.fiadofacil.respaldo.data.repository.RespaldoRepository;
import com.fiadofacil.respaldo.util.CalculadoraSaldo;
import com.fiadofacil.respaldo.util.Evento;
import com.fiadofacil.respaldo.util.Formato;
import com.fiadofacil.respaldo.util.RepoCallback;
import com.fiadofacil.respaldo.util.Semaforo;

import java.util.ArrayList;
import java.util.List;

/** ViewModel de la lista de clientes y del resumen. */
public class ClientesViewModel extends AndroidViewModel {

    private final ClienteRepository clientesRepo;
    private final ProductoRepository productosRepo;
    private final RespaldoRepository respaldoRepo;
    private final AuthRepository authRepo;

    private final LiveData<List<Cliente>> clientes;
    public final LiveData<List<Movimiento>> movimientos;

    /** Todos los clientes activos con su saldo calculado. */
    public final MediatorLiveData<List<ClienteConSaldo>> conSaldo = new MediatorLiveData<>();
    /** Lista filtrada por texto y color de semáforo. */
    public final MediatorLiveData<List<ClienteConSaldo>> filtrados = new MediatorLiveData<>();

    private final MutableLiveData<String> texto = new MutableLiveData<>("");
    private final MutableLiveData<Semaforo> filtro = new MutableLiveData<>(null);

    public final MutableLiveData<Evento<String>> mensaje = new MutableLiveData<>();
    public final MutableLiveData<Boolean> trabajando = new MutableLiveData<>(false);

    public ClientesViewModel(@NonNull Application app) {
        super(app);
        clientesRepo = new ClienteRepository(app);
        productosRepo = new ProductoRepository(app);
        respaldoRepo = new RespaldoRepository(app);
        authRepo = new AuthRepository(app);

        clientes = clientesRepo.observarActivos();
        movimientos = clientesRepo.observarMovimientos();

        conSaldo.addSource(clientes, x -> recalcular());
        conSaldo.addSource(movimientos, x -> recalcular());

        filtrados.addSource(conSaldo, x -> filtrar());
        filtrados.addSource(texto, x -> filtrar());
        filtrados.addSource(filtro, x -> filtrar());
    }

    private void recalcular() {
        List<Cliente> cs = clientes.getValue();
        List<Movimiento> ms = movimientos.getValue();
        if (cs == null || ms == null) return;
        List<ClienteConSaldo> lista = CalculadoraSaldo.calcularTodos(cs, ms);
        // Primero los que deben, del rojo al verde y de más a menos días de atraso
        lista.sort((a, b) -> {
            boolean da = a.saldo > 0.009, db = b.saldo > 0.009;
            if (da != db) return da ? -1 : 1;
            if (a.semaforo != b.semaforo) return b.semaforo.ordinal() - a.semaforo.ordinal();
            if (a.diasAtraso != b.diasAtraso) return b.diasAtraso - a.diasAtraso;
            return a.cliente.nombre.compareToIgnoreCase(b.cliente.nombre);
        });
        conSaldo.setValue(lista);
    }

    private void filtrar() {
        List<ClienteConSaldo> todos = conSaldo.getValue();
        if (todos == null) return;
        String t = Formato.normalizar(texto.getValue());
        Semaforo s = filtro.getValue();
        List<ClienteConSaldo> resultado = new ArrayList<>();
        for (ClienteConSaldo c : todos) {
            if (!t.isEmpty() && !Formato.normalizar(c.cliente.nombre).contains(t)) continue;
            if (s != null && c.semaforo != s) continue;
            resultado.add(c);
        }
        filtrados.setValue(resultado);
    }

    public void setTexto(String t) {
        texto.setValue(t);
    }

    public void setFiltro(Semaforo s) {
        filtro.setValue(s);
    }

    public void guardarCliente(Cliente c, RepoCallback<Long> cb) {
        clientesRepo.guardar(c, cb);
    }

    public void respaldar() {
        trabajando.setValue(true);
        respaldoRepo.respaldar(r -> {
            trabajando.setValue(false);
            mensaje.setValue(new Evento<>(r.esExito() ? r.datos : r.error));
        });
    }

    public void restaurar() {
        trabajando.setValue(true);
        respaldoRepo.restaurar(r -> {
            trabajando.setValue(false);
            mensaje.setValue(new Evento<>(r.esExito() ? r.datos : r.error));
        });
    }

    public void exportarArchivo(Uri destino) {
        trabajando.setValue(true);
        respaldoRepo.exportarArchivo(destino, r -> {
            trabajando.setValue(false);
            mensaje.setValue(new Evento<>(r.esExito() ? r.datos : r.error));
        });
    }

    public void importarArchivo(Uri origen) {
        trabajando.setValue(true);
        respaldoRepo.importarArchivo(origen, r -> {
            trabajando.setValue(false);
            mensaje.setValue(new Evento<>(r.esExito() ? r.datos : r.error));
        });
    }

    public String ultimoRespaldo() {
        return respaldoRepo.ultimoRespaldo();
    }

    public void actualizarCatalogo() {
        trabajando.setValue(true);
        productosRepo.actualizarDesdeApi(r -> {
            trabajando.setValue(false);
            mensaje.setValue(new Evento<>(r.esExito()
                    ? "Catálogo actualizado desde la API: " + r.datos + " productos."
                    : r.error));
        });
    }

    public void cerrarSesion() {
        authRepo.cerrarSesion();
    }
}
