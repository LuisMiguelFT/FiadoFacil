package com.fiadofacil.respaldo.ui;

import android.app.Activity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.fiadofacil.respaldo.R;
import com.fiadofacil.respaldo.data.model.Cliente;
import com.fiadofacil.respaldo.util.Formato;
import com.fiadofacil.respaldo.util.Fotos;
import com.fiadofacil.respaldo.util.Genero;
import com.fiadofacil.respaldo.util.RepoCallback;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Locale;

/** Diálogo para crear o editar un cliente (con contactos, DNI y foto opcional). */
public final class DialogoCliente {

    public interface Guardador {
        void guardar(Cliente cliente, RepoCallback<Long> cb);
    }

    private DialogoCliente() {
    }

    public static void mostrar(Activity act, @Nullable Cliente existente, Guardador guardador,
                               SelectorContactos contactos, SelectorFoto fotos) {
        View v = act.getLayoutInflater().inflate(R.layout.dialog_cliente, null);
        TextInputEditText etNombre = v.findViewById(R.id.etNombre);
        TextInputEditText etCelular = v.findViewById(R.id.etCelular);
        TextInputEditText etDni = v.findViewById(R.id.etDni);
        TextInputEditText etDireccion = v.findViewById(R.id.etDireccion);
        TextInputEditText etLimite = v.findViewById(R.id.etLimite);
        CheckBox cbConsentimiento = v.findViewById(R.id.cbConsentimiento);
        MaterialButtonToggleGroup tgGenero = v.findViewById(R.id.tgGenero);
        View avatar = v.findViewById(R.id.avatar);
        MaterialButton btnFoto = v.findViewById(R.id.btnFoto);
        MaterialButton btnQuitarFoto = v.findViewById(R.id.btnQuitarFoto);

        Cliente c = existente != null ? existente.copia() : new Cliente();
        String fotoOriginal = c.foto;

        if (existente != null) {
            etNombre.setText(c.nombre);
            etCelular.setText(c.celular);
            etDni.setText(c.dni);
            etDireccion.setText(c.direccion);
            etLimite.setText(String.format(Locale.US, "%.2f", c.limiteCredito));
            cbConsentimiento.setChecked(c.aceptaRecordatorios);
            if (Genero.VARON.equals(c.genero)) tgGenero.check(R.id.btnVaron);
            else if (Genero.MUJER.equals(c.genero)) tgGenero.check(R.id.btnMujer);
        } else {
            etLimite.setText("100.00");
        }

        Runnable refrescarAvatar = () -> {
            int elegido = tgGenero.getCheckedButtonId();
            c.genero = elegido == R.id.btnVaron ? Genero.VARON : elegido == R.id.btnMujer ? Genero.MUJER : null;
            Genero.pintarAvatar(avatar, c.foto, c.genero);
            boolean tieneFoto = Fotos.cargar(c.foto) != null;
            btnFoto.setText(tieneFoto ? "Cambiar foto" : "Agregar foto (opcional)");
            btnQuitarFoto.setVisibility(tieneFoto ? View.VISIBLE : View.GONE);
        };
        refrescarAvatar.run();
        tgGenero.addOnButtonCheckedListener((g, id, marcado) -> refrescarAvatar.run());

        btnFoto.setOnClickListener(b -> fotos.fotoPerfil(ruta -> {
            c.foto = ruta;
            refrescarAvatar.run();
        }));
        btnQuitarFoto.setOnClickListener(b -> {
            c.foto = null;
            refrescarAvatar.run();
        });
        v.findViewById(R.id.btnContactos).setOnClickListener(b -> contactos.elegir((nombre, celular) -> {
            if (!nombre.isEmpty()) etNombre.setText(nombre);
            etCelular.setText(celular);
            if (!celular.matches("9\\d{8}")) {
                Toast.makeText(act, "Revisa el celular: debe tener 9 dígitos y empezar con 9.", Toast.LENGTH_LONG).show();
            }
        }));

        AlertDialog dialogo = new MaterialAlertDialogBuilder(act)
                .setTitle(existente == null || existente.id == 0 ? "Nuevo cliente" : "Editar cliente")
                .setView(v)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", null)
                .create();

        dialogo.setOnShowListener(d -> dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b -> {
            c.nombre = texto(etNombre);
            c.celular = texto(etCelular);
            c.dni = texto(etDni);
            c.direccion = texto(etDireccion);
            double limite = Formato.leer(etLimite.getText());
            c.limiteCredito = limite < 0 ? 100.0 : limite;
            c.aceptaRecordatorios = cbConsentimiento.isChecked();
            int elegido = tgGenero.getCheckedButtonId();
            c.genero = elegido == R.id.btnVaron ? Genero.VARON : elegido == R.id.btnMujer ? Genero.MUJER : null;
            guardador.guardar(c, r -> {
                if (r.esExito()) {
                    if (fotoOriginal != null && !fotoOriginal.equals(c.foto)) Fotos.borrar(fotoOriginal);
                    Toast.makeText(act, "Cliente guardado", Toast.LENGTH_SHORT).show();
                    dialogo.dismiss();
                } else {
                    Toast.makeText(act, r.error, Toast.LENGTH_LONG).show();
                }
            });
        }));
        dialogo.show();
    }

    private static String texto(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }
}
