package com.fiadofacil.respaldo.ui.clientes;

import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.fiadofacil.respaldo.R;
import com.fiadofacil.respaldo.data.model.ClienteConSaldo;
import com.fiadofacil.respaldo.data.model.Movimiento;
import com.fiadofacil.respaldo.ui.BaseNavActivity;
import com.fiadofacil.respaldo.ui.DialogoBodega;
import com.fiadofacil.respaldo.ui.DialogoCliente;
import com.fiadofacil.respaldo.ui.SelectorContactos;
import com.fiadofacil.respaldo.ui.SelectorFoto;
import com.fiadofacil.respaldo.ui.detalle.DetalleClienteActivity;
import com.fiadofacil.respaldo.ui.productos.ProductosActivity;
import com.fiadofacil.respaldo.ui.registrar.RegistrarActivity;
import com.fiadofacil.respaldo.util.Actualizaciones;
import com.fiadofacil.respaldo.util.Animar;
import com.fiadofacil.respaldo.util.Frases;
import com.fiadofacil.respaldo.util.Semaforo;
import com.fiadofacil.respaldo.util.Tema;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;

import java.util.Calendar;
import java.util.List;

public class ClientesActivity extends BaseNavActivity {

    private ClientesViewModel vm;
    private RecyclerView lista;
    private SelectorContactos contactos;
    private SelectorFoto fotos;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        contactos = new SelectorContactos(this);
        fotos = new SelectorFoto(this);
        setContentView(R.layout.activity_clientes);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setTitle("Clientes");
        configurarNavegacion(R.id.nav_clientes);

        vm = new ViewModelProvider(this).get(ClientesViewModel.class);

        lista = findViewById(R.id.lista);
        TextView tvVacio = findViewById(R.id.tvVacio);
        LinearProgressIndicator progreso = findViewById(R.id.progreso);

        ClientesAdapter adapter = new ClientesAdapter(c -> {
            Intent i = new Intent(this, DetalleClienteActivity.class);
            i.putExtra(DetalleClienteActivity.EXTRA_ID, c.cliente.id);
            startActivity(i);
        });
        lista.setLayoutManager(new LinearLayoutManager(this));
        lista.setAdapter(adapter);
        activarDeslizarParaCobrar(adapter);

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

        ChipGroup chips = findViewById(R.id.chips);
        chips.setOnCheckedStateChangeListener((grupo, ids) -> {
            int id = ids.isEmpty() ? R.id.chipTodos : ids.get(0);
            Semaforo s = null;
            if (id == R.id.chipVerde) s = Semaforo.VERDE;
            else if (id == R.id.chipAmarillo) s = Semaforo.AMARILLO;
            else if (id == R.id.chipRojo) s = Semaforo.ROJO;
            vm.setFiltro(s);
        });

        TextView tvSaludo = findViewById(R.id.tvSaludo);
        tvSaludo.setText(saludo());
        TextView tvFrase = findViewById(R.id.tvFrase);
        tvFrase.setText("«" + Frases.deHoy() + "»");
        findViewById(R.id.frasePanel).setOnClickListener(v -> mostrarFrase());
        Animar.entrar(findViewById(R.id.banner), 100);
        vm.conSaldo.observe(this, this::pintarBanner);

        boolean[] primeraVez = {true};
        vm.filtrados.observe(this, l -> {
            adapter.setDatos(l);
            if (primeraVez[0] && !l.isEmpty()) {
                lista.scheduleLayoutAnimation();
                primeraVez[0] = false;
            }
            tvVacio.setVisibility(l.isEmpty() ? View.VISIBLE : View.GONE);
        });
        vm.trabajando.observe(this, t ->
                progreso.setVisibility(Boolean.TRUE.equals(t) ? View.VISIBLE : View.GONE));
        vm.mensaje.observe(this, evento -> {
            String m = evento.tomar();
            if (m != null) {
                Snackbar.make(lista, m, Snackbar.LENGTH_LONG).setAnchorView(R.id.fabNuevo).show();
            }
        });

        // Nuevo cliente: el formulario trae el botón «Elegir de mis contactos»
        findViewById(R.id.fabNuevo).setOnClickListener(v ->
                DialogoCliente.mostrar(this, null, vm::guardarCliente, contactos, fotos));
        if (savedInstanceState == null) Actualizaciones.revisar(this);
    }

    /** Frase del día completa, con opción de compartirla (por ejemplo, en el estado de WhatsApp). */
    private void mostrarFrase() {
        String frase = Frases.deHoy();
        new MaterialAlertDialogBuilder(this)
                .setTitle("💭 Frase del día")
                .setMessage("«" + frase + "»\n\nMañana tendrás una nueva.")
                .setPositiveButton("Cerrar", null)
                .setNeutralButton("Compartir", (d, w) -> {
                    Intent i = new Intent(Intent.ACTION_SEND);
                    i.setType("text/plain");
                    i.putExtra(Intent.EXTRA_TEXT, "💭 " + frase + "\n— " + new com.fiadofacil.respaldo.util.ConfigBodega(this).bodega());
                    startActivity(Intent.createChooser(i, "Compartir frase"));
                })
                .show();
    }

    private static String saludo() {
        int hora = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hora < 12) return "¡Buenos días! ☀️";
        if (hora < 19) return "¡Buenas tardes! 🌤️";
        return "¡Buenas noches! 🌙";
    }

    private void pintarBanner(List<ClienteConSaldo> todos) {
        double total = 0;
        int conDeuda = 0, rojos = 0;
        for (ClienteConSaldo c : todos) {
            if (c.saldo <= 0.009) continue;
            total += c.saldo;
            conDeuda++;
            if (c.semaforo == Semaforo.ROJO) rojos++;
        }
        Animar.monto(findViewById(R.id.tvTotalBanner), total);
        TextView tvResumen = findViewById(R.id.tvResumenBanner);
        if (conDeuda == 0) {
            tvResumen.setText("¡Nadie te debe! Todo al día ✅");
        } else {
            String texto = conDeuda + (conDeuda == 1 ? " cliente con deuda" : " clientes con deuda");
            if (rojos > 0) texto += "  ·  " + rojos + " en rojo 🔴";
            tvResumen.setText(texto);
        }
    }

    /** Deslizar un cliente hacia la derecha abre "Registrar pago" para cobrarle. */
    private void activarDeslizarParaCobrar(ClientesAdapter adapter) {
        Paint fondo = new Paint();
        fondo.setColor(ContextCompat.getColor(this, R.color.verde));
        Paint texto = new Paint(Paint.ANTI_ALIAS_FLAG);
        texto.setColor(ContextCompat.getColor(this, R.color.white));
        texto.setTextSize(16 * getResources().getDisplayMetrics().scaledDensity);
        texto.setFakeBoldText(true);
        Drawable icono = ContextCompat.getDrawable(this, R.drawable.ic_cobrar);
        if (icono != null) icono.setTint(ContextCompat.getColor(this, R.color.white));
        float dp = getResources().getDisplayMetrics().density;

        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder a,
                                  @NonNull RecyclerView.ViewHolder b) {
                return false;
            }

            @Override
            public float getSwipeThreshold(@NonNull RecyclerView.ViewHolder vh) {
                return 0.35f;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int direccion) {
                int pos = vh.getBindingAdapterPosition();
                adapter.notifyItemChanged(pos);
                ClienteConSaldo c = adapter.obtener(pos);
                if (c == null) return;
                if (c.saldo <= 0.009) {
                    Snackbar.make(lista, c.cliente.nombre + " no tiene deuda. ¡Está al día!",
                            Snackbar.LENGTH_SHORT).setAnchorView(R.id.fabNuevo).show();
                    return;
                }
                Intent i = new Intent(ClientesActivity.this, RegistrarActivity.class);
                i.putExtra(RegistrarActivity.EXTRA_ID, c.cliente.id);
                i.putExtra(RegistrarActivity.EXTRA_TIPO, Movimiento.PAGO);
                startActivity(i);
            }

            @Override
            public void onChildDraw(@NonNull Canvas canvas, @NonNull RecyclerView rv,
                                    @NonNull RecyclerView.ViewHolder vh, float dX, float dY,
                                    int estado, boolean activo) {
                View item = vh.itemView;
                if (dX > 0) {
                    float radio = 14 * dp;
                    canvas.drawRoundRect(item.getLeft(), item.getTop(), item.getLeft() + dX + radio,
                            item.getBottom(), radio, radio, fondo);
                    int lado = (int) (26 * dp);
                    int top = item.getTop() + (item.getHeight() - lado) / 2;
                    int left = item.getLeft() + (int) (18 * dp);
                    if (icono != null && dX > lado + 18 * dp) {
                        icono.setBounds(left, top, left + lado, top + lado);
                        icono.draw(canvas);
                    }
                    if (dX > 130 * dp) {
                        canvas.drawText("Cobrar", left + lado + 8 * dp,
                                item.getTop() + item.getHeight() / 2f + 6 * dp, texto);
                    }
                }
                super.onChildDraw(canvas, rv, vh, dX, dY, estado, activo);
            }
        }).attachToRecyclerView(lista);
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        MenuItem tema = menu.findItem(R.id.accion_tema);
        if (tema != null) {
            boolean oscuro = Tema.esOscuro(this);
            tema.setIcon(oscuro ? R.drawable.ic_sol : R.drawable.ic_luna);
            tema.setTitle(oscuro ? "Modo claro" : "Modo oscuro");
        }
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_clientes, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.accion_tema) {
            Tema.alternar(this);
            return true;
        }
        if (id == R.id.accion_respaldar) {
            vm.respaldar();
            return true;
        }
        if (id == R.id.accion_restaurar) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Restaurar respaldo")
                    .setMessage("Se reemplazarán los clientes y movimientos de este celular por los de la nube. ¿Continuar?")
                    .setNegativeButton("Cancelar", null)
                    .setPositiveButton("Restaurar", (d, w) -> vm.restaurar())
                    .show();
            return true;
        }
        if (id == R.id.accion_catalogo) {
            startActivity(new Intent(this, ProductosActivity.class));
            return true;
        }
        if (id == R.id.accion_actualizar) {
            Actualizaciones.revisar(this, true);
            return true;
        }
        if (id == R.id.accion_bodega) {
            DialogoBodega.mostrar(this, fotos);
            return true;
        }
        if (id == R.id.accion_qr) {
            DialogoBodega.mostrarQr(this);
            return true;
        }
        if (id == R.id.accion_salir) {
            confirmarCerrarSesion();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
