package com.fiadofacil.respaldo.ui.login;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.fiadofacil.respaldo.R;
import com.fiadofacil.respaldo.data.repository.AuthRepository;
import com.fiadofacil.respaldo.ui.clientes.ClientesActivity;
import com.fiadofacil.respaldo.util.Resultado;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;

public class LoginActivity extends AppCompatActivity {

    private LoginViewModel vm;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        vm = new ViewModelProvider(this).get(LoginViewModel.class);
        if (vm.haySesion()) {
            irAClientes();
            return;
        }
        setContentView(R.layout.activity_login);
        ((TextView) findViewById(R.id.tvBodegaLogin)).setText(new com.fiadofacil.respaldo.util.ConfigBodega(this)
                .bodega().toUpperCase(new java.util.Locale("es", "PE")));
        findViewById(R.id.ivLogoLogin).startAnimation(
                android.view.animation.AnimationUtils.loadAnimation(this, R.anim.aparecer_logo));

        TextInputEditText etCorreo = findViewById(R.id.etCorreo);
        TextInputEditText etClave = findViewById(R.id.etClave);
        MaterialButton btnIngresar = findViewById(R.id.btnIngresar);
        MaterialButton btnCrear = findViewById(R.id.btnCrear);
        ProgressBar progreso = findViewById(R.id.progreso);
        TextView tvModo = findViewById(R.id.tvModo);
        tvModo.setText(vm.modo());
        String ultimo = vm.repo().ultimoCorreo();
        if (ultimo != null) etCorreo.setText(ultimo);
        findViewById(R.id.btnOlvide).setOnClickListener(v -> elegirRecuperacion(texto(etCorreo)));

        btnIngresar.setOnClickListener(v -> vm.ingresar(texto(etCorreo), texto(etClave)));
        btnCrear.setOnClickListener(v -> vm.crearCuenta(texto(etCorreo), texto(etClave)));

        vm.cargando.observe(this, c -> {
            boolean ocupado = Boolean.TRUE.equals(c);
            progreso.setVisibility(ocupado ? View.VISIBLE : View.GONE);
            btnIngresar.setEnabled(!ocupado);
            btnCrear.setEnabled(!ocupado);
        });
        vm.resultado.observe(this, evento -> {
            Resultado<Void> r = evento.tomar();
            if (r == null) return;
            if (r.esExito()) mostrarCodigoSiHay(this::irAClientes);
            else Snackbar.make(btnIngresar, r.error, Snackbar.LENGTH_LONG).show();
        });
    }

    private void irAClientes() {
        startActivity(new Intent(this, ClientesActivity.class));
        finish();
    }

    // ---------------------------------------------------------- recuperación

    private void elegirRecuperacion(String correoEscrito) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("¿Qué olvidaste?")
                .setItems(new String[]{"🔑  Olvidé mi contraseña", "📧  Olvidé mi correo"}, (d, i) -> {
                    if (i == 0) recuperarClave(correoEscrito);
                    else recordarCorreo();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void recordarCorreo() {
        String correo = vm.repo().ultimoCorreo();
        String mensaje = correo != null
                ? "El correo usado en este celular es:\n\n" + correo
                : AuthRepository.firebaseDisponible(this)
                ? "En este celular aún no se ha iniciado sesión. Busca en tu bandeja un correo de "
                        + "«noreply» de Firebase o prueba con los correos que sueles usar."
                : "Este celular todavía no tiene una cuenta. Toca «Crear cuenta».";
        MaterialAlertDialogBuilder b = new MaterialAlertDialogBuilder(this)
                .setTitle("📧 Tu correo")
                .setMessage(mensaje)
                .setNegativeButton("Cerrar", null);
        if (correo != null) {
            b.setPositiveButton("Usar este correo", (d, w) ->
                    ((TextInputEditText) findViewById(R.id.etCorreo)).setText(correo));
        }
        b.show();
    }

    private void recuperarClave(String correoEscrito) {
        AuthRepository repo = vm.repo();
        boolean firebase = AuthRepository.firebaseDisponible(this);
        View v = getLayoutInflater().inflate(R.layout.dialog_recuperar, null);
        TextView tvAyuda = v.findViewById(R.id.tvAyuda);
        TextInputEditText etCorreo = v.findViewById(R.id.etCorreoRec);
        TextInputEditText etCodigo = v.findViewById(R.id.etCodigo);
        TextInputEditText etNueva = v.findViewById(R.id.etNuevaClave);
        etCorreo.setText(!correoEscrito.trim().isEmpty() ? correoEscrito.trim() : repo.ultimoCorreo());

        if (firebase) {
            tvAyuda.setText("Escribe tu correo y te enviaremos un enlace para crear una contraseña nueva.");
            v.findViewById(R.id.tilCodigo).setVisibility(View.GONE);
            v.findViewById(R.id.tilNuevaClave).setVisibility(View.GONE);
        } else if (repo.tieneCodigoLocal()) {
            tvAyuda.setText("Escribe el código de recuperación que la app te mostró al crear tu cuenta y tu nueva contraseña.");
        } else {
            tvAyuda.setText("Tu cuenta es de una versión anterior y no tiene código. Escribe tu correo y una nueva contraseña; "
                    + "después la app te dará un código para la próxima vez.");
            v.findViewById(R.id.tilCodigo).setVisibility(View.GONE);
        }

        AlertDialog dialogo = new MaterialAlertDialogBuilder(this)
                .setTitle("🔑 Recuperar contraseña")
                .setView(v)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton(firebase ? "Enviar enlace" : "Cambiar contraseña", null)
                .create();
        dialogo.setOnShowListener(d -> dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b -> {
            if (firebase) {
                repo.enviarCorreoRecuperacion(texto(etCorreo), r -> {
                    if (r.esExito()) {
                        dialogo.dismiss();
                        new MaterialAlertDialogBuilder(this)
                                .setTitle("📬 Revisa tu correo")
                                .setMessage(r.datos)
                                .setPositiveButton("Entendido", null)
                                .show();
                    } else {
                        Toast.makeText(this, r.error, Toast.LENGTH_LONG).show();
                    }
                });
            } else {
                repo.restablecerLocal(texto(etCorreo), texto(etCodigo), texto(etNueva), r -> {
                    if (r.esExito()) {
                        dialogo.dismiss();
                        Toast.makeText(this, "Contraseña cambiada", Toast.LENGTH_SHORT).show();
                        mostrarCodigoSiHay(this::irAClientes);
                    } else {
                        Toast.makeText(this, r.error, Toast.LENGTH_LONG).show();
                    }
                });
            }
        }));
        dialogo.show();
    }

    /** En modo local muestra (una sola vez) el código de recuperación para que lo anote. */
    private void mostrarCodigoSiHay(Runnable despues) {
        String codigo = vm.repo().tomarCodigoParaMostrar();
        if (codigo == null) {
            despues.run();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle("🔐 Tu código de recuperación")
                .setMessage("Anótalo en un lugar seguro. Si olvidas tu contraseña, lo necesitarás:\n\n"
                        + codigo + "\n\nSolo se muestra esta vez.")
                .setCancelable(false)
                .setNeutralButton("Copiar", (d, w) -> {
                    android.content.ClipboardManager cm = (android.content.ClipboardManager)
                            getSystemService(CLIPBOARD_SERVICE);
                    if (cm != null) cm.setPrimaryClip(android.content.ClipData.newPlainText("Código FiadoFácil", codigo));
                    Toast.makeText(this, "Código copiado", Toast.LENGTH_SHORT).show();
                    despues.run();
                })
                .setPositiveButton("Ya lo anoté", (d, w) -> despues.run())
                .show();
    }

    private static String texto(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString();
    }
}
