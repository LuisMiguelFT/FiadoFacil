package com.fiadofacil.respaldo.ui;

import android.content.Intent;

import androidx.appcompat.app.AppCompatActivity;

import com.fiadofacil.respaldo.R;
import com.fiadofacil.respaldo.data.repository.AuthRepository;
import com.fiadofacil.respaldo.ui.clientes.ClientesActivity;
import com.fiadofacil.respaldo.ui.login.LoginActivity;
import com.fiadofacil.respaldo.ui.registrar.RegistrarActivity;
import com.fiadofacil.respaldo.ui.resumen.ResumenActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Activity base con la barra inferior: Clientes · Registrar · Resumen. */
public abstract class BaseNavActivity extends AppCompatActivity {

    protected void configurarNavegacion(int actual) {
        BottomNavigationView nav = findViewById(R.id.bottomNav);
        nav.setSelectedItemId(actual);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == actual) return true;
            Class<?> destino;
            if (id == R.id.nav_clientes) destino = ClientesActivity.class;
            else if (id == R.id.nav_registrar) destino = RegistrarActivity.class;
            else destino = ResumenActivity.class;
            Intent intent = new Intent(this, destino);
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            startActivity(intent);
            overridePendingTransition(0, 0);
            return false;
        });
    }

    /** Pregunta y cierra la sesión, volviendo a la pantalla de ingreso. */
    protected void confirmarCerrarSesion() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Cerrar sesión")
                .setMessage("¿Deseas salir de tu cuenta? Tus datos se quedan guardados en el celular.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Cerrar sesión", (d, w) -> {
                    new AuthRepository(this).cerrarSesion();
                    Intent intent = new Intent(this, LoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                })
                .show();
    }
}
