package com.fiadofacil.respaldo.ui.productos;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.fiadofacil.respaldo.R;
import com.fiadofacil.respaldo.data.model.Producto;
import com.fiadofacil.respaldo.ui.SelectorFoto;
import com.fiadofacil.respaldo.util.Categoria;
import com.fiadofacil.respaldo.util.Formato;
import com.fiadofacil.respaldo.util.Fotos;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Locale;

/** Catálogo «Mis productos»: ver, agregar, cambiar precio, eliminar e importar de la API REST. */
public class ProductosActivity extends AppCompatActivity {

    private ProductosViewModel vm;
    private RecyclerView lista;
    private SelectorFoto fotos;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        fotos = new SelectorFoto(this);
        setContentView(R.layout.activity_productos);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setTitle("Mis productos");
        toolbar.setNavigationOnClickListener(v -> finish());

        vm = new ViewModelProvider(this).get(ProductosViewModel.class);
        lista = findViewById(R.id.lista);
        TextView tvConteo = findViewById(R.id.tvConteo);
        LinearProgressIndicator progreso = findViewById(R.id.progreso);

        ProductosAdapter adapter = new ProductosAdapter(this::editar);
        lista.setLayoutManager(new LinearLayoutManager(this));
        lista.setAdapter(adapter);

        EditText etBuscar = findViewById(R.id.etBuscar);
        etBuscar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                vm.setTexto(s.toString());
            }

            @Override
            public void afterTextChanged(Editable e) {
            }
        });

        vm.filtrados.observe(this, l -> {
            adapter.setDatos(l);
            findViewById(R.id.tvVacio).setVisibility(l.isEmpty() ? View.VISIBLE : View.GONE);
            tvConteo.setText(l.size() + (l.size() == 1 ? " producto" : " productos")
                    + " · Toca uno para cambiar su precio");
        });
        vm.trabajando.observe(this, t ->
                progreso.setVisibility(Boolean.TRUE.equals(t) ? View.VISIBLE : View.GONE));
        vm.mensaje.observe(this, ev -> {
            String m = ev.tomar();
            if (m != null) Snackbar.make(lista, m, Snackbar.LENGTH_LONG).setAnchorView(R.id.fabNuevo).show();
        });

        findViewById(R.id.fabNuevo).setOnClickListener(v -> editar(null));
    }

    /** Diálogo para crear (p == null) o editar un producto, con foto y categoría. */
    private void editar(@Nullable Producto p) {
        View v = getLayoutInflater().inflate(R.layout.dialog_producto, null);
        TextInputEditText etNombre = v.findViewById(R.id.etNombre);
        TextInputEditText etPrecio = v.findViewById(R.id.etPrecio);
        MaterialAutoCompleteTextView acCategoria = v.findViewById(R.id.acCategoria);
        android.widget.ImageView ivProducto = v.findViewById(R.id.ivProducto);
        MaterialButton btnFoto = v.findViewById(R.id.btnFotoProducto);
        MaterialButton btnQuitar = v.findViewById(R.id.btnQuitarFotoProducto);

        // Copia de trabajo: así la foto nueva no se aplica si se cancela
        Producto borrador = new Producto(p == null ? 0 : p.id, p == null ? "" : p.nombre, p == null ? 0 : p.precio);
        borrador.categoria = p == null ? null : p.categoria;
        borrador.imagen = p == null ? null : p.imagen;
        String imagenOriginal = borrador.imagen;
        boolean[] categoriaElegida = {p != null && p.categoria != null};

        acCategoria.setSimpleItems(Categoria.nombres());
        if (p != null) {
            etNombre.setText(p.nombre);
            if (p.precio > 0) etPrecio.setText(String.format(Locale.US, "%.2f", p.precio));
            acCategoria.setText(Categoria.de(p).nombre, false);
        }

        Runnable refrescar = () -> {
            Categoria.pintar(ivProducto, borrador);
            boolean tieneFoto = Fotos.cargar(borrador.imagen) != null;
            btnFoto.setText(tieneFoto ? "Cambiar foto" : "Agregar foto");
            btnQuitar.setVisibility(tieneFoto ? View.VISIBLE : View.GONE);
        };
        refrescar.run();

        // Mientras escribe el nombre, se sugiere la categoría (si no la eligió a mano)
        etNombre.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable e) {
                borrador.nombre = e.toString();
                if (!categoriaElegida[0]) {
                    acCategoria.setText(Categoria.detectar(borrador.nombre).nombre, false);
                    refrescar.run();
                }
            }
        });
        acCategoria.setOnItemClickListener((parent, view, pos, id) -> {
            categoriaElegida[0] = true;
            borrador.categoria = Categoria.values()[pos].name();
            refrescar.run();
        });
        btnFoto.setOnClickListener(b -> fotos.imagenProducto(ruta -> {
            if (borrador.imagen != null && !borrador.imagen.equals(imagenOriginal)) Fotos.borrar(borrador.imagen);
            borrador.imagen = ruta;
            refrescar.run();
        }));
        btnQuitar.setOnClickListener(b -> {
            if (borrador.imagen != null && !borrador.imagen.equals(imagenOriginal)) Fotos.borrar(borrador.imagen);
            borrador.imagen = null;
            refrescar.run();
        });

        MaterialAlertDialogBuilder b = new MaterialAlertDialogBuilder(this)
                .setTitle(p == null ? "Nuevo producto" : "Editar producto")
                .setView(v)
                .setNegativeButton("Cancelar", (d, w) -> {
                    if (borrador.imagen != null && !borrador.imagen.equals(imagenOriginal)) Fotos.borrar(borrador.imagen);
                })
                .setPositiveButton("Guardar", null);
        if (p != null) {
            b.setNeutralButton("Eliminar", (d, w) -> new MaterialAlertDialogBuilder(this)
                    .setTitle("Eliminar producto")
                    .setMessage("¿Eliminar «" + p.nombre + "» del catálogo?")
                    .setNegativeButton("Cancelar", null)
                    .setPositiveButton("Eliminar", (d2, w2) -> vm.eliminar(p))
                    .show());
        }
        AlertDialog dialogo = b.create();
        dialogo.setOnShowListener(d -> dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(x -> {
            Producto nuevo = new Producto(p == null ? 0 : p.id,
                    etNombre.getText() == null ? "" : etNombre.getText().toString(),
                    Math.max(0, Formato.leer(etPrecio.getText())));
            nuevo.categoria = Categoria.porNombre(acCategoria.getText().toString()).name();
            nuevo.imagen = borrador.imagen;
            vm.guardar(nuevo, r -> {
                if (r.esExito()) {
                    if (imagenOriginal != null && !imagenOriginal.equals(nuevo.imagen)) Fotos.borrar(imagenOriginal);
                    Toast.makeText(this, "Producto guardado", Toast.LENGTH_SHORT).show();
                    dialogo.dismiss();
                } else {
                    Toast.makeText(this, r.error, Toast.LENGTH_LONG).show();
                }
            });
        }));
        dialogo.show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_productos, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.accion_importar) {
            vm.importarDeInternet();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
