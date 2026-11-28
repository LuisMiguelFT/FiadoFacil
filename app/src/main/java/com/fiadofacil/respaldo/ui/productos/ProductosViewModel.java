package com.fiadofacil.respaldo.ui.productos;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.fiadofacil.respaldo.data.model.Producto;
import com.fiadofacil.respaldo.data.repository.ProductoRepository;
import com.fiadofacil.respaldo.util.Evento;
import com.fiadofacil.respaldo.util.Formato;
import com.fiadofacil.respaldo.util.RepoCallback;

import java.util.ArrayList;
import java.util.List;

public class ProductosViewModel extends AndroidViewModel {

    private final ProductoRepository repo;
    private final LiveData<List<Producto>> todos;
    private final MutableLiveData<String> texto = new MutableLiveData<>("");
    public final MediatorLiveData<List<Producto>> filtrados = new MediatorLiveData<>();
    public final MutableLiveData<Boolean> trabajando = new MutableLiveData<>(false);
    public final MutableLiveData<Evento<String>> mensaje = new MutableLiveData<>();

    public ProductosViewModel(@NonNull Application app) {
        super(app);
        repo = new ProductoRepository(app);
        todos = repo.observar();
        filtrados.addSource(todos, x -> filtrar());
        filtrados.addSource(texto, x -> filtrar());
    }

    private void filtrar() {
        List<Producto> lista = todos.getValue();
        if (lista == null) return;
        String t = Formato.normalizar(texto.getValue());
        List<Producto> resultado = new ArrayList<>();
        // Primero los productos propios (con precio), luego los traídos de internet
        for (Producto p : lista) {
            if (!ProductoRepository.esDeInternet(p) && Formato.normalizar(p.nombre).contains(t)) resultado.add(p);
        }
        for (Producto p : lista) {
            if (ProductoRepository.esDeInternet(p) && Formato.normalizar(p.nombre).contains(t)) resultado.add(p);
        }
        filtrados.setValue(resultado);
    }

    public void setTexto(String t) {
        texto.setValue(t);
    }

    public void guardar(Producto p, RepoCallback<Void> cb) {
        repo.guardar(p, cb);
    }

    public void eliminar(Producto p) {
        repo.eliminar(p, r -> mensaje.setValue(new Evento<>("Producto eliminado.")));
    }

    public void importarDeInternet() {
        trabajando.setValue(true);
        repo.actualizarDesdeApi(r -> {
            trabajando.setValue(false);
            mensaje.setValue(new Evento<>(r.esExito()
                    ? "Se importaron " + r.datos + " productos de internet (API REST). Ponles precio tocándolos."
                    : r.error));
        });
    }
}
