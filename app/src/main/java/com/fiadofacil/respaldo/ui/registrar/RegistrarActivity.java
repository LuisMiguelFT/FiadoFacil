package com.fiadofacil.respaldo.ui.registrar;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.fiadofacil.respaldo.R;
import com.fiadofacil.respaldo.data.model.Cliente;
import com.fiadofacil.respaldo.data.model.Movimiento;
import com.fiadofacil.respaldo.data.model.Producto;
import com.fiadofacil.respaldo.data.model.RegistroHecho;
import com.fiadofacil.respaldo.data.repository.MovimientoRepository;
import com.fiadofacil.respaldo.ui.BaseNavActivity;
import com.fiadofacil.respaldo.ui.EnvioWhatsApp;
import com.fiadofacil.respaldo.ui.productos.ProductosActivity;
import com.fiadofacil.respaldo.util.CalculadoraSaldo;
import com.fiadofacil.respaldo.util.Categoria;
import com.fiadofacil.respaldo.util.ConfigBodega;
import com.fiadofacil.respaldo.util.Formato;
import com.fiadofacil.respaldo.util.Fotos;
import com.fiadofacil.respaldo.util.MensajesWhatsApp;
import com.fiadofacil.respaldo.util.Resultado;
import com.fiadofacil.respaldo.util.WhatsAppHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

public class RegistrarActivity extends BaseNavActivity {

    public static final String EXTRA_ID = "clienteId";
    public static final String EXTRA_TIPO = "tipo";
    private static final long DIA = 86_400_000L;

    private RegistrarViewModel vm;
    private final Map<String, Long> idPorEtiqueta = new HashMap<>();
    private long clienteInicial;
    private boolean desdeDetalle;
    private long fecha = System.currentTimeMillis();
    /** -1 = aún no se decidió la mora para este registro. */
    private double moraPorcentaje = -1;

    private MaterialButtonToggleGroup toggle;
    private MaterialAutoCompleteTextView acCliente, acProducto;
    private ChipGroup chipsProductos;
    private View seccionProductos;
    private final Map<String, Double> precioPorProducto = new HashMap<>();
    private final Map<String, Producto> productoPorNombre = new HashMap<>();
    /** Saldo de cada cliente (id → S/) para mostrar cuánto debe y el botón «Pagar todo». */
    private final Map<Long, Double> saldoPorCliente = new HashMap<>();
    private TextView tvDebeTotal, tvDebeEtiqueta;
    private MaterialButton btnPagoTotal;
    private TextInputEditText etMonto, etFecha, etCantidad;
    private TextInputLayout tilCliente, tilMonto, tilFecha, tilProducto;
    private MaterialButton btnGuardar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registrar);

        toggle = findViewById(R.id.toggleTipo);
        acCliente = findViewById(R.id.acCliente);
        acProducto = findViewById(R.id.acProducto);
        tilProducto = findViewById(R.id.tilProducto);
        chipsProductos = findViewById(R.id.chipsProductos);
        seccionProductos = findViewById(R.id.seccionProductos);
        etMonto = findViewById(R.id.etMonto);
        etFecha = findViewById(R.id.etFecha);
        etCantidad = findViewById(R.id.etCantidad);
        tilCliente = findViewById(R.id.tilCliente);
        tilMonto = findViewById(R.id.tilMonto);
        tilFecha = findViewById(R.id.tilFecha);
        btnGuardar = findViewById(R.id.btnGuardar);
        tvDebeTotal = findViewById(R.id.tvDebeTotal);
        tvDebeEtiqueta = findViewById(R.id.tvDebeEtiqueta);
        btnPagoTotal = findViewById(R.id.btnPagoTotal);

        clienteInicial = getIntent().getLongExtra(EXTRA_ID, 0);
        desdeDetalle = clienteInicial != 0;
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        if (desdeDetalle) {
            toolbar.setNavigationIcon(R.drawable.ic_atras);
            toolbar.setNavigationOnClickListener(v -> finish());
            findViewById(R.id.bottomNav).setVisibility(View.GONE);
        } else {
            configurarNavegacion(R.id.nav_registrar);
        }
        toggle.addOnButtonCheckedListener((grupo, id, marcado) -> {
            if (marcado) {
                seccionProductos.setVisibility(id == R.id.btnTipoPago ? View.GONE : View.VISIBLE);
                actualizarDeuda();
            }
        });
        if (Movimiento.PAGO.equals(getIntent().getStringExtra(EXTRA_TIPO))) {
            toggle.check(R.id.btnTipoPago);
        }

        vm = new ViewModelProvider(this).get(RegistrarViewModel.class);
        vm.clientes.observe(this, this::cargarClientes);
        vm.productos.observe(this, productos -> {
            List<String> nombres = new ArrayList<>();
            precioPorProducto.clear();
            productoPorNombre.clear();
            for (Producto p : productos) {
                nombres.add(p.nombre);
                productoPorNombre.put(p.nombre, p);
                precioPorProducto.put(p.nombre, p.precio);
            }
            acProducto.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, nombres));
        });
        // Lista de productos que lleva el cliente
        acProducto.setOnItemClickListener((parent, view, pos, rowId) -> agregarProducto());
        acProducto.setOnEditorActionListener((v, accion, evento) -> {
            agregarProducto();
            return true;
        });
        tilProducto.setEndIconOnClickListener(v -> agregarProducto());
        etCantidad.setOnEditorActionListener((v, accion, evento) -> {
            if (acProducto.getText().toString().trim().isEmpty()) {
                acProducto.requestFocus();
            } else {
                agregarProducto();
            }
            return true;
        });
        findViewById(R.id.btnVerCatalogo).setOnClickListener(v ->
                startActivity(new android.content.Intent(this, ProductosActivity.class)));
        acCliente.setOnItemClickListener((parent, view, pos, rowId) -> {
            tilCliente.setError(null);
            actualizarDeuda();
        });
        acCliente.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable e) {
                actualizarDeuda();
            }
        });
        vm.movimientos.observe(this, movs -> {
            Map<Long, List<Movimiento>> porCliente = new HashMap<>();
            for (Movimiento m : movs) {
                List<Movimiento> l = porCliente.get(m.clienteId);
                if (l == null) {
                    l = new ArrayList<>();
                    porCliente.put(m.clienteId, l);
                }
                l.add(m);
            }
            saldoPorCliente.clear();
            for (Map.Entry<Long, List<Movimiento>> e : porCliente.entrySet()) {
                saldoPorCliente.put(e.getKey(), CalculadoraSaldo.saldo(e.getValue()));
            }
            actualizarDeuda();
        });
        // Pago total: pone en el monto todo lo que debe
        btnPagoTotal.setOnClickListener(v -> {
            Double saldo = saldoPorCliente.get(resolverCliente());
            if (saldo == null || saldo <= 0.009) return;
            etMonto.setText(String.format(Locale.US, "%.2f", saldo));
            etMonto.setSelection(etMonto.getText() == null ? 0 : etMonto.getText().length());
            tilMonto.setError(null);
        });

        // Fecha: calendario y atajos rápidos
        establecerFecha(System.currentTimeMillis());
        etFecha.setOnClickListener(v -> abrirCalendario());
        tilFecha.setEndIconOnClickListener(v -> abrirCalendario());
        findViewById(R.id.chipHoy).setOnClickListener(v -> establecerFecha(System.currentTimeMillis()));
        findViewById(R.id.chipAyer).setOnClickListener(v -> establecerFecha(System.currentTimeMillis() - DIA));
        findViewById(R.id.chipCalendario).setOnClickListener(v -> abrirCalendario());

        btnGuardar.setOnClickListener(v -> {
            moraPorcentaje = -1;   // cada registro nuevo vuelve a evaluar la mora
            guardar(false);
        });
    }

    private void cargarClientes(List<Cliente> clientes) {
        idPorEtiqueta.clear();
        List<String> etiquetas = new ArrayList<>();
        for (Cliente c : clientes) {
            String etiqueta = c.celular == null ? c.nombre : c.nombre + " · " + c.celular;
            idPorEtiqueta.put(etiqueta, c.id);
            etiquetas.add(etiqueta);
            if (c.id == clienteInicial && acCliente.getText().length() == 0) {
                acCliente.setText(etiqueta, false);
            }
        }
        acCliente.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, etiquetas));
    }

    /** Muestra a la derecha de Deuda/Pago cuánto debe el cliente y, en Pago, el botón «Pagar todo». */
    private void actualizarDeuda() {
        if (tvDebeTotal == null) return;
        long id = resolverCliente();
        boolean esPago = toggle.getCheckedButtonId() == R.id.btnTipoPago;
        if (id == 0) {
            tvDebeEtiqueta.setText("Debe en total");
            tvDebeTotal.setText("Elige cliente");
            tvDebeTotal.setTextColor(ContextCompat.getColor(this, R.color.texto_sec));
            com.google.android.material.card.MaterialCardView card = findViewById(R.id.cardDebe);
            card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.superficie));
            card.setStrokeColor(ContextCompat.getColor(this, R.color.gris_claro));
            btnPagoTotal.setVisibility(View.GONE);
            return;
        }
        Double s = saldoPorCliente.get(id);
        double saldo = s == null ? 0 : Math.max(0, s);
        boolean debe = saldo > 0.009;
        tvDebeEtiqueta.setText(debe ? "Debe en total" : "Estado");
        tvDebeTotal.setText(debe ? Formato.soles(saldo) : "Al día ✅");
        tvDebeTotal.setTextColor(ContextCompat.getColor(this, debe ? R.color.rojo : R.color.verde));
        // La tarjeta se pinta roja si debe y verde si está al día
        com.google.android.material.card.MaterialCardView card = findViewById(R.id.cardDebe);
        card.setCardBackgroundColor(ContextCompat.getColor(this, debe ? R.color.fondo_rojo : R.color.fondo_verde));
        card.setStrokeColor(ContextCompat.getColor(this, debe ? R.color.rojo : R.color.verde));
        btnPagoTotal.setVisibility(esPago && debe ? View.VISIBLE : View.GONE);
        btnPagoTotal.setText("Pagar todo  ·  " + Formato.soles(saldo));
    }

    /** Busca el cliente por la etiqueta elegida o por el nombre escrito (si es único). */
    private long resolverCliente() {
        String texto = acCliente.getText().toString().trim();
        Long id = idPorEtiqueta.get(texto);
        if (id != null) return id;
        long encontrado = 0;
        int coincidencias = 0;
        for (Map.Entry<String, Long> e : idPorEtiqueta.entrySet()) {
            String nombre = e.getKey().split(" · ")[0];
            if (nombre.equalsIgnoreCase(texto)) {
                encontrado = e.getValue();
                coincidencias++;
            }
        }
        return coincidencias == 1 ? encontrado : 0;
    }

    // ---------------------------------------------------------------- productos

    /** Producto elegido con su cantidad; se guarda en el tag de su chip. */
    private static class Seleccion {
        final String nombre;
        final double precio;   // precio unitario (0 si no está en el catálogo)
        int cantidad;

        Seleccion(String nombre, double precio, int cantidad) {
            this.nombre = nombre;
            this.precio = precio;
            this.cantidad = cantidad;
        }

        double total() {
            return precio * cantidad;
        }
    }

    /** Cantidad escrita junto al producto (1 si está vacía); entre 1 y 999. */
    private int cantidadEscrita() {
        try {
            int c = Integer.parseInt(etCantidad.getText() == null ? "" : etCantidad.getText().toString().trim());
            return Math.max(1, Math.min(999, c));
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    /**
     * Agrega el producto escrito o elegido con la cantidad indicada; si tiene precio en el catálogo,
     * suma precio × cantidad al monto. Si el producto ya está en la lista, solo aumenta su cantidad.
     */
    private void agregarProducto() {
        String nombre = acProducto.getText().toString().trim();
        if (nombre.isEmpty()) return;
        int cantidad = cantidadEscrita();
        Double p = precioPorProducto.get(nombre);
        double precio = p == null || p <= 0 ? 0 : p;

        Chip existente = buscarChip(nombre);
        if (existente != null) {
            cambiarCantidad(existente, ((Seleccion) existente.getTag()).cantidad + cantidad);
        } else {
            Seleccion sel = new Seleccion(nombre, precio, cantidad);
            Chip chip = new Chip(this);
            chip.setTag(sel);
            decorarChip(chip, nombre);
            chip.setCloseIconVisible(true);
            chip.setOnCloseIconClickListener(v -> {
                Seleccion s = (Seleccion) chip.getTag();
                chipsProductos.removeView(chip);
                if (s.precio > 0) sumarAlMonto(-s.total());
            });
            chip.setOnClickListener(v -> pedirCantidad(chip));
            textoChip(chip);
            chipsProductos.addView(chip);
            if (precio > 0) sumarAlMonto(sel.total());
        }
        acProducto.setText("", false);
        etCantidad.setText("1");
    }

    private Chip buscarChip(String nombre) {
        for (int i = 0; i < chipsProductos.getChildCount(); i++) {
            View v = chipsProductos.getChildAt(i);
            if (v instanceof Chip && v.getTag() instanceof Seleccion
                    && ((Seleccion) v.getTag()).nombre.equalsIgnoreCase(nombre)) {
                return (Chip) v;
            }
        }
        return null;
    }

    /** "4 × Galletas de vainilla · S/ 4.00" (o solo el nombre si es 1 y no tiene precio). */
    private void textoChip(Chip chip) {
        Seleccion s = (Seleccion) chip.getTag();
        String texto = s.cantidad > 1 ? s.cantidad + " × " + s.nombre : s.nombre;
        if (s.precio > 0) texto += " · " + Formato.soles(s.total());
        chip.setText(texto);
    }

    /** Cambia la cantidad de un producto ya agregado y ajusta el monto con la diferencia. */
    private void cambiarCantidad(Chip chip, int nueva) {
        Seleccion s = (Seleccion) chip.getTag();
        nueva = Math.max(1, Math.min(999, nueva));
        double antes = s.total();
        s.cantidad = nueva;
        if (s.precio > 0) sumarAlMonto(s.total() - antes);
        textoChip(chip);
    }

    /** Al tocar un producto agregado se puede corregir su cantidad. */
    private void pedirCantidad(Chip chip) {
        Seleccion s = (Seleccion) chip.getTag();
        TextInputEditText campo = new TextInputEditText(this);
        campo.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        campo.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(3)});
        campo.setText(String.valueOf(s.cantidad));
        campo.setSelectAllOnFocus(true);
        campo.setGravity(android.view.Gravity.CENTER);
        android.widget.FrameLayout marco = new android.widget.FrameLayout(this);
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        marco.setPadding(pad, pad / 2, pad, 0);
        marco.addView(campo);
        new MaterialAlertDialogBuilder(this)
                .setTitle("Cantidad de " + s.nombre)
                .setMessage(s.precio > 0 ? "Precio unitario: " + Formato.soles(s.precio) : null)
                .setView(marco)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Aceptar", (d, w) -> {
                    int nueva;
                    try {
                        nueva = Integer.parseInt(campo.getText() == null ? "" : campo.getText().toString().trim());
                    } catch (NumberFormatException e) {
                        return;
                    }
                    if (nueva <= 0) {
                        chipsProductos.removeView(chip);
                        if (s.precio > 0) sumarAlMonto(-s.total());
                    } else {
                        cambiarCantidad(chip, nueva);
                    }
                })
                .show();
        campo.requestFocus();
    }

    /** Ícono y color de la categoría (o la foto del producto, si tiene). */
    private void decorarChip(Chip chip, String nombre) {
        Producto p = productoPorNombre.get(nombre);
        if (p == null) {
            p = new Producto(0, nombre, 0);
        }
        Categoria cat = Categoria.de(p);
        int color = ContextCompat.getColor(this, cat.color);
        android.graphics.Bitmap foto = Fotos.cargar(p.imagen);
        if (foto != null) {
            androidx.core.graphics.drawable.RoundedBitmapDrawable redonda =
                    androidx.core.graphics.drawable.RoundedBitmapDrawableFactory.create(getResources(), foto);
            redonda.setCircular(true);
            chip.setChipIcon(redonda);
            chip.setChipIconTint(null);
            chip.setChipIconSize(24 * getResources().getDisplayMetrics().density);
        } else {
            chip.setChipIconResource(cat.icono);
            chip.setChipIconTint(ColorStateList.valueOf(color));
        }
        chip.setChipIconVisible(true);
        chip.setChipBackgroundColor(ColorStateList.valueOf((color & 0x00FFFFFF) | 0x26000000));
        chip.setChipStrokeColor(ColorStateList.valueOf(color));
        chip.setChipStrokeWidth(getResources().getDisplayMetrics().density);
    }

    private void sumarAlMonto(double cambio) {
        double actual = Math.max(0, Formato.leer(etMonto.getText()));
        double nuevo = Math.max(0, Math.round((actual + cambio) * 100) / 100.0);
        etMonto.setText(nuevo == 0 ? "" : String.format(Locale.US, "%.2f", nuevo));
    }

    /**
     * Productos elegidos, uno por unidad: 4 galletas = 4 líneas. Así la boleta y el historial
     * las agrupan como "4 × Galletas" sin cambiar cómo se guarda el movimiento.
     */
    private List<String> productosElegidos() {
        List<String> lista = new ArrayList<>();
        for (int i = 0; i < chipsProductos.getChildCount(); i++) {
            Object tag = chipsProductos.getChildAt(i).getTag();
            if (tag instanceof Seleccion) {
                Seleccion s = (Seleccion) tag;
                for (int k = 0; k < s.cantidad; k++) lista.add(s.nombre);
            }
        }
        String escrito = acProducto.getText().toString().trim();
        if (!escrito.isEmpty()) {
            int cantidad = cantidadEscrita();
            for (int k = 0; k < cantidad; k++) lista.add(escrito);
        }
        return lista;
    }

    // ---------------------------------------------------------------- calendario

    private void abrirCalendario() {
        CalendarConstraints restricciones = new CalendarConstraints.Builder()
                .setEnd(MaterialDatePicker.todayInUtcMilliseconds())
                .setValidator(DateValidatorPointBackward.now())
                .build();
        boolean esPago = toggle.getCheckedButtonId() == R.id.btnTipoPago;
        MaterialDatePicker<Long> calendario = MaterialDatePicker.Builder.datePicker()
                .setTitleText(esPago ? "Fecha del pago" : "Fecha de la deuda")
                .setSelection(aUtc(fecha))
                .setCalendarConstraints(restricciones)
                .setInputMode(MaterialDatePicker.INPUT_MODE_CALENDAR)
                .build();
        calendario.addOnPositiveButtonClickListener(seleccion -> establecerFecha(desdeUtc(seleccion)));
        calendario.show(getSupportFragmentManager(), "calendario");
    }

    private void establecerFecha(long nuevaFecha) {
        fecha = Math.min(nuevaFecha, System.currentTimeMillis());
        String texto = Formato.fecha(fecha);
        String hoy = Formato.fecha(System.currentTimeMillis());
        String ayer = Formato.fecha(System.currentTimeMillis() - DIA);
        if (texto.equals(hoy)) texto += "  (hoy)";
        else if (texto.equals(ayer)) texto += "  (ayer)";
        etFecha.setText(texto);
    }

    /** El calendario trabaja con la medianoche UTC del día elegido. */
    private static long aUtc(long local) {
        Calendar l = Calendar.getInstance();
        l.setTimeInMillis(local);
        Calendar u = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        u.clear();
        u.set(l.get(Calendar.YEAR), l.get(Calendar.MONTH), l.get(Calendar.DAY_OF_MONTH));
        return u.getTimeInMillis();
    }

    private static long desdeUtc(long utc) {
        Calendar u = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        u.setTimeInMillis(utc);
        Calendar l = Calendar.getInstance();
        l.set(u.get(Calendar.YEAR), u.get(Calendar.MONTH), u.get(Calendar.DAY_OF_MONTH));
        return l.getTimeInMillis();
    }

    // ---------------------------------------------------------------- guardar

    private void guardar(boolean confirmarLimite) {
        long clienteId = resolverCliente();
        if (clienteId == 0) {
            tilCliente.setError("Elige un cliente de la lista.");
            return;
        }
        tilCliente.setError(null);
        double monto = Formato.leer(etMonto.getText());
        if (monto <= 0) {
            tilMonto.setError("Escribe un monto mayor a S/ 0.00.");
            return;
        }
        tilMonto.setError(null);

        Movimiento m = new Movimiento();
        m.clienteId = clienteId;
        m.tipo = toggle.getCheckedButtonId() == R.id.btnTipoPago ? Movimiento.PAGO : Movimiento.DEUDA;
        m.monto = Math.round(monto * 100) / 100.0;
        List<String> productos = productosElegidos();
        List<String> lineas = new ArrayList<>();
        for (String nombre : productos) {
            Double precio = precioPorProducto.get(nombre);
            // Se guarda el precio del momento: si mañana sube, la boleta sigue mostrando lo que se cobró
            lineas.add(precio != null && precio > 0
                    ? nombre + MensajesWhatsApp.SEP_PRECIO + String.format(Locale.US, "%.2f", precio)
                    : nombre);
        }
        m.descripcion = m.esDeuda() && !lineas.isEmpty() ? TextUtils.join("\n", lineas) : null;
        m.fecha = fecha;

        btnGuardar.setEnabled(false);
        vm.registrar(m, confirmarLimite, moraPorcentaje, r -> {
            btnGuardar.setEnabled(true);
            if (r.esExito()) {
                RegistroHecho hecho = r.datos;
                Toast.makeText(this, hecho.mensaje, Toast.LENGTH_LONG).show();
                Runnable seguir = () -> {
                    if (desdeDetalle) finish();
                    else limpiar();
                };
                ofrecerComprobante(hecho, seguir);
            } else if (Resultado.COD_ROJO.equals(r.codigo)) {
                mostrarDialogoMora(r.error, r.valor);
            } else if (Resultado.COD_LIMITE.equals(r.codigo)) {
                new MaterialAlertDialogBuilder(this)
                        .setTitle("¡Supera el límite de crédito!")
                        .setMessage(r.error + "\n\n¿Deseas fiar de todos modos? (RN-06)")
                        .setNegativeButton("Cancelar", null)
                        .setPositiveButton("Fiar igual", (d, w) -> guardar(true))
                        .show();
            } else {
                Snackbar.make(btnGuardar, r.error, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    /**
     * Ofrece enviar por WhatsApp la boleta de lo que sacó (o la constancia de pago).
     * Si el cliente no tiene celular o no dio su permiso (RN-11), explica por qué y permite activarlo.
     */
    private void ofrecerComprobante(RegistroHecho hecho, Runnable seguir) {
        Cliente c = hecho.cliente;
        if (WhatsAppHelper.puedeRecibirMensajes(c)) {
            MensajesWhatsApp.Envio envio = MensajesWhatsApp.comprobante(hecho, new ConfigBodega(this));
            EnvioWhatsApp.ofrecer(this,
                    hecho.movimiento.esDeuda() ? "Enviar comprobante a " + c.nombre
                            : "Enviar constancia de pago a " + c.nombre,
                    envio, null, seguir);
            return;
        }
        if (c.celular == null || c.celular.isEmpty()) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("No se puede enviar por WhatsApp")
                    .setMessage(c.nombre + " no tiene celular registrado.\n\nPara enviarle la boleta, "
                            + "agrega su número en Clientes → " + c.nombre + " → Editar.")
                    .setPositiveButton("Entendido", null)
                    .setOnDismissListener(d -> seguir.run())
                    .show();
            return;
        }
        // Tiene celular pero no se marcó el permiso para mensajes
        new MaterialAlertDialogBuilder(this)
                .setTitle("¿Enviar la boleta a " + c.nombre + "?")
                .setMessage(c.nombre + " no tiene activado el permiso para recibir comprobantes por WhatsApp.\n\n"
                        + "¿El cliente acepta recibirlos? (se activará para las próximas veces)")
                .setNegativeButton("No", (d, w) -> seguir.run())
                .setPositiveButton("Sí, acepta", (d, w) -> vm.activarMensajes(c, r -> {
                    c.aceptaRecordatorios = true;
                    ofrecerComprobante(hecho, seguir);
                }))
                .setCancelable(false)
                .show();
    }

    /** Cliente en rojo: solo se le sigue fiando con la condición de cobrar una mora (RN-13). */
    private void mostrarDialogoMora(String info, double deudaActual) {
        View vista = getLayoutInflater().inflate(R.layout.dialog_mora, null);
        TextView tvInfo = vista.findViewById(R.id.tvInfoMora);
        TextInputLayout tilMora = vista.findViewById(R.id.tilMora);
        TextInputEditText etMora = vista.findViewById(R.id.etMora);
        tvInfo.setText(info);
        etMora.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable e) {
                double p = Formato.leer(e);
                tilMora.setHelperText(p < 0 ? "Escribe un porcentaje"
                        : String.format(Locale.US, "%.1f%% de %s = %s de mora", p,
                        Formato.soles(deudaActual), Formato.soles(Math.round(deudaActual * p) / 100.0)));
            }
        });
        etMora.setText(String.format(Locale.US, "%.0f", MovimientoRepository.MORA_SUGERIDA));

        new MaterialAlertDialogBuilder(this)
                .setTitle("Cliente en rojo")
                .setView(vista)
                .setNegativeButton("No fiar", null)
                .setPositiveButton("Fiar con mora", (d, w) -> {
                    double p = Formato.leer(etMora.getText());
                    if (p < 0 || p > 50) {
                        Snackbar.make(btnGuardar, "La mora debe estar entre 0 % y 50 %.", Snackbar.LENGTH_LONG).show();
                        return;
                    }
                    moraPorcentaje = p;
                    guardar(false);
                })
                .show();
    }

    private void limpiar() {
        acCliente.setText("", false);
        etMonto.setText("");
        acProducto.setText("", false);
        chipsProductos.removeAllViews();
        etCantidad.setText("1");
        establecerFecha(System.currentTimeMillis());
        toggle.check(R.id.btnTipoDeuda);
        moraPorcentaje = -1;
    }
}
