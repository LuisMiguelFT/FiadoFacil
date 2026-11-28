package com.fiadofacil.respaldo.ui.resumen;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.fiadofacil.respaldo.R;
import com.fiadofacil.respaldo.data.model.ClienteConSaldo;
import com.fiadofacil.respaldo.data.model.Movimiento;
import com.fiadofacil.respaldo.data.repository.AuthRepository;
import com.fiadofacil.respaldo.respaldo.RespaldoAutomatico;
import com.fiadofacil.respaldo.ui.BaseNavActivity;
import com.fiadofacil.respaldo.ui.clientes.ClientesViewModel;
import com.fiadofacil.respaldo.ui.detalle.DetalleClienteActivity;
import com.fiadofacil.respaldo.util.Animar;
import com.fiadofacil.respaldo.util.Formato;
import com.fiadofacil.respaldo.util.Genero;
import com.fiadofacil.respaldo.util.Semaforo;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ResumenActivity extends BaseNavActivity {

    private static final long SEMANA = 7L * 86_400_000L;

    private TextView tvTotal, tvVerde, tvAmarillo, tvRojo, tvNadie, tvPagos, tvUltimoRespaldo;
    private LinearLayout contCobrar;
    private GraficoSemanas grafico;
    private TextView tvLeyendaFiado, tvLeyendaCobrado;
    private ClientesViewModel vm;

    /** Elegir dónde guardar la copia de seguridad (archivo JSON). */
    private final ActivityResultLauncher<String> guardarCopia = registerForActivityResult(
            new ActivityResultContracts.CreateDocument("application/json"), uri -> {
                if (uri != null) vm.exportarArchivo(uri);
            });

    /** Elegir el archivo de copia para restaurar. */
    private final ActivityResultLauncher<String[]> abrirCopia = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), this::confirmarRestaurarArchivo);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_resumen);
        configurarNavegacion(R.id.nav_resumen);

        tvTotal = findViewById(R.id.tvTotal);
        tvVerde = findViewById(R.id.tvVerde);
        tvAmarillo = findViewById(R.id.tvAmarillo);
        tvRojo = findViewById(R.id.tvRojo);
        tvNadie = findViewById(R.id.tvNadie);
        tvPagos = findViewById(R.id.tvPagos);
        contCobrar = findViewById(R.id.contCobrar);
        grafico = findViewById(R.id.grafico);
        tvLeyendaFiado = findViewById(R.id.tvLeyendaFiado);
        tvLeyendaCobrado = findViewById(R.id.tvLeyendaCobrado);
        tvUltimoRespaldo = findViewById(R.id.tvUltimoRespaldo);
        LinearProgressIndicator progreso = findViewById(R.id.progreso);

        vm = new ViewModelProvider(this).get(ClientesViewModel.class);
        vm.conSaldo.observe(this, this::pintar);
        vm.movimientos.observe(this, this::pintarPagos);
        vm.trabajando.observe(this, t ->
                progreso.setVisibility(Boolean.TRUE.equals(t) ? View.VISIBLE : View.GONE));
        vm.mensaje.observe(this, evento -> {
            String m = evento.tomar();
            if (m == null) return;
            Snackbar.make(tvTotal, m, Snackbar.LENGTH_LONG).show();
            pintarUltimoRespaldo();
        });
        pintarUltimoRespaldo();

        findViewById(R.id.btnRespaldarNube).setOnClickListener(v -> vm.respaldar());
        configurarRespaldoAutomatico();
        findViewById(R.id.btnRestaurarNube).setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setTitle("Restaurar desde la nube")
                .setMessage("Se reemplazarán los clientes y movimientos de este celular por los del último respaldo en la nube. ¿Continuar?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Restaurar", (d, w) -> vm.restaurar())
                .show());
        findViewById(R.id.btnGuardarArchivo).setOnClickListener(v -> {
            String hoy = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
            guardarCopia.launch("FiadoFacil_respaldo_" + hoy + ".json");
        });
        findViewById(R.id.btnRestaurarArchivo).setOnClickListener(v ->
                abrirCopia.launch(new String[]{"application/json", "application/octet-stream", "text/plain"}));
        findViewById(R.id.btnCerrarSesion).setOnClickListener(v -> confirmarCerrarSesion());
    }

    private void confirmarRestaurarArchivo(Uri uri) {
        if (uri == null) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle("Restaurar copia")
                .setMessage("Se reemplazarán los clientes y movimientos de este celular por los del archivo elegido. ¿Continuar?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Restaurar", (d, w) -> vm.importarArchivo(uri))
                .show();
    }

    /** Interruptor y hora del respaldo automático diario. */
    private void configurarRespaldoAutomatico() {
        MaterialSwitch sw = findViewById(R.id.swAuto);
        TextView tvDesc = findViewById(R.id.tvAutoDescripcion);
        TextView tvHora = findViewById(R.id.tvCambiarHora);
        boolean hayNube = AuthRepository.firebaseDisponible(this);

        Runnable pintar = () -> {
            tvDesc.setText(hayNube ? RespaldoAutomatico.descripcion(this)
                    : "Necesita Firebase (google-services.json)");
            tvHora.setVisibility(hayNube && RespaldoAutomatico.activo(this) ? View.VISIBLE : View.GONE);
        };
        sw.setChecked(hayNube && RespaldoAutomatico.activo(this));
        sw.setEnabled(hayNube);
        pintar.run();

        sw.setOnCheckedChangeListener((b, activo) -> {
            RespaldoAutomatico.configurar(this, activo, RespaldoAutomatico.hora(this), RespaldoAutomatico.minuto(this));
            pintar.run();
            Snackbar.make(tvTotal, activo ? "Respaldo automático activado" : "Respaldo automático desactivado",
                    Snackbar.LENGTH_SHORT).show();
        });
        tvHora.setOnClickListener(v -> {
            MaterialTimePicker reloj = new MaterialTimePicker.Builder()
                    .setTitleText("Hora del respaldo automático")
                    .setTimeFormat(TimeFormat.CLOCK_12H)
                    .setHour(RespaldoAutomatico.hora(this))
                    .setMinute(RespaldoAutomatico.minuto(this))
                    .build();
            reloj.addOnPositiveButtonClickListener(x -> {
                RespaldoAutomatico.configurar(this, true, reloj.getHour(), reloj.getMinute());
                pintar.run();
                Snackbar.make(tvTotal, "Se respaldará todos los días a las "
                        + RespaldoAutomatico.horaTexto(reloj.getHour(), reloj.getMinute()), Snackbar.LENGTH_SHORT).show();
            });
            reloj.show(getSupportFragmentManager(), "hora_respaldo");
        });
    }

    private void pintarUltimoRespaldo() {
        String ultimo = vm.ultimoRespaldo();
        tvUltimoRespaldo.setText(ultimo == null
                ? "Aún no has hecho ningún respaldo. ¡Haz uno hoy!"
                : "Último respaldo: " + ultimo);
    }

    private void pintar(List<ClienteConSaldo> lista) {
        double total = 0;
        int verdes = 0, amarillos = 0, rojos = 0;
        List<ClienteConSaldo> porCobrar = new ArrayList<>();
        for (ClienteConSaldo c : lista) {
            if (c.saldo <= 0.009) continue;
            total += c.saldo;
            if (c.semaforo == Semaforo.VERDE) {
                verdes++;
            } else {
                if (c.semaforo == Semaforo.AMARILLO) amarillos++;
                else rojos++;
                porCobrar.add(c);
            }
        }
        Animar.monto(tvTotal, total);
        tvVerde.setText(String.valueOf(verdes));
        tvAmarillo.setText(String.valueOf(amarillos));
        tvRojo.setText(String.valueOf(rojos));

        porCobrar.sort((a, b) -> Integer.compare(b.diasAtraso, a.diasAtraso));
        contCobrar.removeAllViews();
        LayoutInflater inflater = getLayoutInflater();
        for (int i = 0; i < Math.min(5, porCobrar.size()); i++) {
            ClienteConSaldo c = porCobrar.get(i);
            MaterialCardView card = (MaterialCardView) inflater.inflate(R.layout.item_cobrar, contCobrar, false);
            card.setCardBackgroundColor(ContextCompat.getColor(this, c.semaforo.fondo));
            TextView tvNombre = card.findViewById(R.id.tvNombre);
            TextView tvMonto = card.findViewById(R.id.tvMonto);
            TextView tvDias = card.findViewById(R.id.tvDias);
            tvNombre.setText(c.cliente.nombre);
            Genero.pintarAvatar(card.findViewById(R.id.avatar), c.cliente);
            tvMonto.setText(Formato.soles(c.saldo));
            tvMonto.setTextColor(ContextCompat.getColor(this, c.semaforo.color));
            tvDias.setText(Formato.dias(c.diasAtraso) + " de atraso");
            card.setOnClickListener(v -> {
                Intent intent = new Intent(this, DetalleClienteActivity.class);
                intent.putExtra(DetalleClienteActivity.EXTRA_ID, c.cliente.id);
                startActivity(intent);
            });
            contCobrar.addView(card);
            Animar.entrar(card, 80L * i);
        }
        tvNadie.setVisibility(porCobrar.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void pintarPagos(List<Movimiento> movimientos) {
        grafico.setMovimientos(movimientos);
        tvLeyendaFiado.setText("Fiado  " + Formato.soles(grafico.totalFiado()));
        tvLeyendaCobrado.setText("Cobrado  " + Formato.soles(grafico.totalCobrado()));
        long desde = System.currentTimeMillis() - SEMANA;
        double suma = 0;
        int cantidad = 0;
        for (Movimiento m : movimientos) {
            if (!m.esDeuda() && !m.anulado && m.fecha >= desde) {
                suma += m.monto;
                cantidad++;
            }
        }
        if (cantidad == 0) {
            tvPagos.setText("Sin pagos esta semana.");
            tvPagos.setTextColor(ContextCompat.getColor(this, R.color.texto_sec));
        } else {
            tvPagos.setText(Formato.soles(suma) + "  (" + cantidad + (cantidad == 1 ? " pago)" : " pagos)"));
            tvPagos.setTextColor(ContextCompat.getColor(this, R.color.verde));
        }
    }
}
