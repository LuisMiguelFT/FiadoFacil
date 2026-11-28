package com.fiadofacil.respaldo.ui.login;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.fiadofacil.respaldo.data.repository.AuthRepository;
import com.fiadofacil.respaldo.util.Evento;
import com.fiadofacil.respaldo.util.Resultado;

public class LoginViewModel extends AndroidViewModel {

    private final AuthRepository repo;
    public final MutableLiveData<Boolean> cargando = new MutableLiveData<>(false);
    public final MutableLiveData<Evento<Resultado<Void>>> resultado = new MutableLiveData<>();

    public LoginViewModel(@NonNull Application app) {
        super(app);
        repo = new AuthRepository(app);
    }

    public boolean haySesion() {
        return repo.haySesion();
    }

    public String modo() {
        return repo.modo();
    }

    public AuthRepository repo() {
        return repo;
    }

    public void ingresar(String correo, String clave) {
        cargando.setValue(true);
        repo.ingresar(correo, clave, r -> {
            cargando.setValue(false);
            resultado.setValue(new Evento<>(r));
        });
    }

    public void crearCuenta(String correo, String clave) {
        cargando.setValue(true);
        repo.crearCuenta(correo, clave, r -> {
            cargando.setValue(false);
            resultado.setValue(new Evento<>(r));
        });
    }
}
