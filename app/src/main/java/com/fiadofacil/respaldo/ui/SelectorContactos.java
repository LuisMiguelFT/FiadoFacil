package com.fiadofacil.respaldo.ui;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.fiadofacil.respaldo.R;
import com.fiadofacil.respaldo.util.Formato;
import com.fiadofacil.respaldo.util.Hilos;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Elegir un cliente desde los contactos del teléfono.
 * Con permiso de contactos se muestra una lista propia con buscador (funciona igual en Xiaomi/MIUI,
 * donde la agenda del sistema a veces abre el administrador de archivos).
 * Si el usuario no da el permiso, se intenta con la agenda del sistema.
 */
public class SelectorContactos {

    public interface AlElegir {
        void elegido(String nombre, String celular);
    }

    /** Un contacto con su número ya normalizado. */
    private static final class Contacto {
        final String nombre;
        final String celular;
        final String busqueda;

        Contacto(String nombre, String celular) {
            this.nombre = nombre;
            this.celular = celular;
            this.busqueda = Formato.normalizar(nombre) + " " + celular;
        }
    }

    private final ComponentActivity act;
    private final ActivityResultLauncher<Intent> agendaSistema;
    private final ActivityResultLauncher<String> permiso;
    private AlElegir pendiente;
    private Runnable alCancelar;

    public SelectorContactos(ComponentActivity act) {
        this.act = act;
        agendaSistema = act.registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), r -> {
            if (r.getResultCode() != Activity.RESULT_OK || r.getData() == null
                    || r.getData().getData() == null || pendiente == null) {
                if (alCancelar != null) alCancelar.run();
                return;
            }
            leerUno(r.getData().getData());
        });
        permiso = act.registerForActivityResult(new ActivityResultContracts.RequestPermission(), concedido -> {
            if (concedido) mostrarLista();
            else abrirAgendaSistema();
        });
    }

    public void elegir(AlElegir cb) {
        elegir(cb, null);
    }

    /** Igual que elegir(cb), pero avisa si el usuario cerró sin escoger a nadie. */
    public void elegir(AlElegir cb, Runnable siCancela) {
        pendiente = cb;
        alCancelar = siCancela;
        if (ContextCompat.checkSelfPermission(act, Manifest.permission.READ_CONTACTS)
                == PackageManager.PERMISSION_GRANTED) {
            mostrarLista();
        } else {
            permiso.launch(Manifest.permission.READ_CONTACTS);
        }
    }

    // ------------------------------------------------------------ lista propia

    private void mostrarLista() {
        Hilos.fondo(() -> {
            List<Contacto> todos = cargarContactos();
            Hilos.principal(() -> abrirDialogo(todos));
        });
    }

    private List<Contacto> cargarContactos() {
        List<Contacto> lista = new ArrayList<>();
        Set<String> vistos = new HashSet<>();
        String[] columnas = {
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER};
        try (Cursor c = act.getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                columnas, null, null, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " COLLATE NOCASE ASC")) {
            while (c != null && c.moveToNext()) {
                String nombre = c.getString(0) == null ? "" : c.getString(0).trim();
                String numero = normalizar(c.getString(1));
                if (nombre.isEmpty() && numero.isEmpty()) continue;
                if (vistos.add(nombre.toLowerCase() + "|" + numero)) lista.add(new Contacto(nombre, numero));
            }
        } catch (Exception ignorado) {
            // sin contactos o sin permiso
        }
        return lista;
    }

    private void abrirDialogo(List<Contacto> todos) {
        if (todos.isEmpty()) {
            Toast.makeText(act, "No se encontraron contactos con número en este celular.", Toast.LENGTH_LONG).show();
            if (alCancelar != null) alCancelar.run();
            return;
        }
        View v = act.getLayoutInflater().inflate(R.layout.dialog_contactos, null);
        TextInputEditText etBuscar = v.findViewById(R.id.etBuscarContacto);
        ListView lista = v.findViewById(R.id.listaContactos);
        TextView tvSin = v.findViewById(R.id.tvSinContactos);

        List<Contacto> visibles = new ArrayList<>(todos);
        ArrayAdapter<Contacto> adapter = new ArrayAdapter<Contacto>(act, R.layout.item_contacto, visibles) {
            @NonNull
            @Override
            public View getView(int pos, View convertView, @NonNull ViewGroup parent) {
                View fila = convertView != null ? convertView
                        : act.getLayoutInflater().inflate(R.layout.item_contacto, parent, false);
                Contacto c = visibles.get(pos);
                ((TextView) fila.findViewById(R.id.tvInicial)).setText(
                        c.nombre.isEmpty() ? "#" : c.nombre.substring(0, 1).toUpperCase());
                ((TextView) fila.findViewById(R.id.tvNombreContacto)).setText(c.nombre.isEmpty() ? "(Sin nombre)" : c.nombre);
                ((TextView) fila.findViewById(R.id.tvNumeroContacto)).setText(c.celular.isEmpty() ? "Sin número" : c.celular);
                return fila;
            }
        };
        lista.setAdapter(adapter);

        boolean[] elegido = {false};
        AlertDialog dialogo = new MaterialAlertDialogBuilder(act)
                .setTitle("Elegir de mis contactos")
                .setView(v)
                .setNegativeButton("Cancelar", null)
                .create();
        dialogo.setOnDismissListener(d -> {
            if (!elegido[0] && alCancelar != null) alCancelar.run();
        });

        etBuscar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable e) {
                String t = Formato.normalizar(e.toString());
                visibles.clear();
                for (Contacto c : todos) if (t.isEmpty() || c.busqueda.contains(t)) visibles.add(c);
                adapter.notifyDataSetChanged();
                tvSin.setVisibility(visibles.isEmpty() ? View.VISIBLE : View.GONE);
            }
        });
        lista.setOnItemClickListener((parent, fila, pos, id) -> {
            Contacto c = visibles.get(pos);
            elegido[0] = true;
            dialogo.dismiss();
            if (pendiente != null) pendiente.elegido(c.nombre, c.celular);
        });
        dialogo.show();
    }

    // ------------------------------------------------------- agenda del sistema

    private void abrirAgendaSistema() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType(ContactsContract.CommonDataKinds.Phone.CONTENT_TYPE);
        try {
            agendaSistema.launch(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(act, "Da permiso de Contactos a FiadoFácil en Ajustes para elegir clientes.",
                    Toast.LENGTH_LONG).show();
            if (alCancelar != null) alCancelar.run();
        }
    }

    private void leerUno(Uri uri) {
        String[] columnas = {
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER};
        try (Cursor c = act.getContentResolver().query(uri, columnas, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                String nombre = c.getString(0);
                pendiente.elegido(nombre == null ? "" : nombre.trim(), normalizar(c.getString(1)));
            }
        } catch (Exception e) {
            Toast.makeText(act, "No se pudo leer el contacto. Da permiso de Contactos a la app.",
                    Toast.LENGTH_LONG).show();
        }
    }

    /** "+51 968 554 326" → "968554326" */
    static String normalizar(String numero) {
        if (numero == null) return "";
        String digitos = numero.replaceAll("\\D", "");
        if (digitos.startsWith("51") && digitos.length() == 11) digitos = digitos.substring(2);
        if (digitos.length() > 9) digitos = digitos.substring(digitos.length() - 9);
        return digitos;
    }
}
