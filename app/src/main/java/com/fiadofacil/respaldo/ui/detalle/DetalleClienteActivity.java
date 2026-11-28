package com.fiadofacil.respaldo.ui.detalle;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.fiadofacil.respaldo.R;
import com.fiadofacil.respaldo.data.model.ClienteConSaldo;
import com.fiadofacil.respaldo.data.model.Movimiento;
import com.fiadofacil.respaldo.ui.DialogoCliente;
import com.fiadofacil.respaldo.ui.EnvioWhatsApp;
import com.fiadofacil.respaldo.ui.SelectorContactos;
import com.fiadofacil.respaldo.ui.SelectorFoto;
import com.fiadofacil.respaldo.ui.registrar.RegistrarActivity;
import com.fiadofacil.respaldo.util.ConfigBodega;
import com.fiadofacil.respaldo.util.Formato;
import com.fiadofacil.respaldo.util.Genero;
import com.fiadofacil.respaldo.util.MensajesWhatsApp;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

public class DetalleClienteActivity extends AppCompatActivity {

    public static final String EXTRA_ID = "clienteId";

    private DetalleViewModel vm;
    private ClienteConSaldo actual;
    private TextView tvNombre, tvTelefono, tvEstado, tvEstadoDesc, tvSaldo, tvDias, tvLimite;
    private MaterialCardView banner;
    private SelectorContactos contactos;
    private SelectorFoto fotos;
    private View punto;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        long id = getIntent().getLongExtra(EXTRA_ID, 0);
        if (id == 0) {
            finish();
            return;
        }
        contactos = new SelectorContactos(this);
        fotos = new SelectorFoto(this);
        setContentView(R.layout.activity_detalle);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setTitle("Detalle del cliente");
        toolbar.setNavigationOnClickListener(v -> finish());

        tvNombre = findViewById(R.id.tvNombre);
        tvTelefono = findViewById(R.id.tvTelefono);
        tvEstado = findViewById(R.id.tvEstado);
        tvEstadoDesc = findViewById(R.id.tvEstadoDesc);
        tvSaldo = findViewById(R.id.tvSaldo);
        tvDias = findViewById(R.id.tvDias);
        tvLimite = findViewById(R.id.tvLimite);
        banner = findViewById(R.id.banner);
        punto = findViewById(R.id.puntoEstado);
        TextView tvSinMov = findViewById(R.id.tvSinMov);

        vm = new ViewModelProvider(this).get(DetalleViewModel.class);
        vm.cargar(id);

        MovimientosAdapter adapter = new MovimientosAdapter(this::confirmarAnulacion);
        RecyclerView historial = findViewById(R.id.historial);
        historial.setLayoutManager(new LinearLayoutManager(this));
        historial.setAdapter(adapter);

        vm.getEstado().observe(this, this::pintar);
        vm.getMovimientos().observe(this, l -> {
            adapter.setDatos(l);
            tvSinMov.setVisibility(l.isEmpty() ? View.VISIBLE : View.GONE);
        });

        findViewById(R.id.btnPago).setOnClickListener(v -> abrirRegistrar(id, Movimiento.PAGO));
        findViewById(R.id.btnDeuda).setOnClickListener(v -> abrirRegistrar(id, Movimiento.DEUDA));
        findViewById(R.id.btnWhatsApp).setOnClickListener(v -> enviarRecordatorio());
    }

    private void pintar(ClienteConSaldo e) {
        if (e == null) return;
        actual = e;
        int color = ContextCompat.getColor(this, e.semaforo.color);
        tvNombre.setText(e.cliente.nombre);
        Genero.pintarAvatar(findViewById(R.id.avatar), e.cliente);
        tvTelefono.setText(e.cliente.celular != null ? "Tel. " + e.cliente.celular : "Sin celular registrado");
        TextView tvExtra = findViewById(R.id.tvDatosExtra);
        StringBuilder extra = new StringBuilder();
        if (e.cliente.dni != null) extra.append("DNI ").append(e.cliente.dni);
        if (e.cliente.direccion != null) {
            if (extra.length() > 0) extra.append("  ·  ");
            extra.append(e.cliente.direccion);
        }
        tvExtra.setText(extra);
        tvExtra.setVisibility(extra.length() > 0 ? View.VISIBLE : View.GONE);
        banner.setCardBackgroundColor(ContextCompat.getColor(this, e.semaforo.fondo));
        banner.setStrokeColor(color);
        punto.setBackgroundTintList(ColorStateList.valueOf(color));
        tvEstado.setText(e.semaforo.nombre);
        tvEstado.setTextColor(color);
        tvEstadoDesc.setText(e.saldo > 0.009 ? e.semaforo.descripcion : "Sin deuda pendiente");
        tvSaldo.setText(Formato.soles(e.saldo));
        tvDias.setText(Formato.dias(e.diasAtraso));
        tvLimite.setText("Límite de crédito: " + Formato.soles(e.cliente.limiteCredito)
                + (e.cliente.aceptaRecordatorios ? "  ·  Acepta mensajes por WhatsApp" : "  ·  Sin permiso para WhatsApp"));
    }

    /** Recordatorio de deuda por WhatsApp: en texto o como boleta en imagen (una vez al día). */
    private void enviarRecordatorio() {
        String error = vm.validarRecordatorio();
        if (error != null) {
            aviso(error);
            return;
        }
        MensajesWhatsApp.Envio envio = vm.prepararRecordatorio(new ConfigBodega(this));
        if (envio == null) return;
        EnvioWhatsApp.ofrecer(this, "Recordatorio para " + actual.cliente.nombre, envio,
                vm::marcarRecordatorio, null);
    }

    private void abrirRegistrar(long clienteId, String tipo) {
        Intent i = new Intent(this, RegistrarActivity.class);
        i.putExtra(RegistrarActivity.EXTRA_ID, clienteId);
        i.putExtra(RegistrarActivity.EXTRA_TIPO, tipo);
        startActivity(i);
    }

    private void confirmarAnulacion(Movimiento m) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Anular movimiento")
                .setMessage("¿Anular " + (m.esMora() ? "la mora" : m.esDeuda() ? "la deuda" : "el pago") + " de " + Formato.soles(m.monto)
                        + "? Quedará en el historial como anulado (RN-10).")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Anular", (d, w) -> vm.anular(m, r ->
                        aviso(r.esExito() ? "Movimiento anulado." : r.error)))
                .show();
    }

    private void aviso(String mensaje) {
        Snackbar.make(findViewById(R.id.raiz), mensaje, Snackbar.LENGTH_LONG).show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_detalle, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.accion_editar && actual != null) {
            DialogoCliente.mostrar(this, actual.cliente, vm::guardar, contactos, fotos);
            return true;
        }
        if (item.getItemId() == R.id.accion_eliminar && actual != null) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Eliminar cliente")
                    .setMessage("¿Eliminar a " + actual.cliente.nombre + " de la lista?")
                    .setNegativeButton("Cancelar", null)
                    .setPositiveButton("Eliminar", (d, w) -> vm.desactivar(r -> {
                        if (r.esExito()) {
                            Toast.makeText(this, "Cliente eliminado", Toast.LENGTH_SHORT).show();
                            finish();
                        } else {
                            aviso(r.error);
                        }
                    }))
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
