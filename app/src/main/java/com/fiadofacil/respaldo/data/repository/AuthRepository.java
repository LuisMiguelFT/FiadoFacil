package com.fiadofacil.respaldo.data.repository;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Patterns;

import com.fiadofacil.respaldo.util.Red;
import com.fiadofacil.respaldo.util.RepoCallback;
import com.fiadofacil.respaldo.util.Resultado;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Locale;

/**
 * Inicio de sesión con correo y contraseña.
 * Con google-services.json usa Firebase Authentication; sin él, una cuenta local en el celular.
 */
public class AuthRepository {

    private static final String PREFS = "cuenta_local";
    private final Context context;

    public AuthRepository(Context context) {
        this.context = context.getApplicationContext();
    }

    public static boolean firebaseDisponible(Context context) {
        return !FirebaseApp.getApps(context).isEmpty();
    }

    public String modo() {
        return firebaseDisponible(context)
                ? "Conectado a Firebase Authentication"
                : "Modo local (agrega google-services.json para usar Firebase)";
    }

    public boolean haySesion() {
        if (firebaseDisponible(context)) return FirebaseAuth.getInstance().getCurrentUser() != null;
        return prefs().getBoolean("sesion", false);
    }

    public void ingresar(String correo, String clave, RepoCallback<Void> cb) {
        String error = validar(correo, clave);
        if (error != null) {
            cb.alTerminar(Resultado.fallo(error));
            return;
        }
        if (firebaseDisponible(context)) {
            if (!Red.hayConexion(context)) {
                cb.alTerminar(Resultado.fallo("Sin conexión: conéctate a internet para iniciar sesión."));
                return;
            }
            FirebaseAuth.getInstance().signInWithEmailAndPassword(correo.trim(), clave)
                    .addOnSuccessListener(r -> {
                        recordarCorreo(correo);
                        cb.alTerminar(Resultado.exito(null));
                    })
                    .addOnFailureListener(e -> cb.alTerminar(Resultado.fallo(traducir(e))));
            return;
        }
        SharedPreferences p = prefs();
        String guardado = p.getString("correo", null);
        if (guardado == null) {
            cb.alTerminar(Resultado.fallo("No hay una cuenta en este celular. Toca «Crear cuenta»."));
        } else if (guardado.equalsIgnoreCase(correo.trim())
                && hash(correo.trim(), clave).equals(p.getString("hash", ""))) {
            p.edit().putBoolean("sesion", true).apply();
            recordarCorreo(correo);
            cb.alTerminar(Resultado.exito(null));
        } else {
            cb.alTerminar(Resultado.fallo("Correo o contraseña incorrectos."));
        }
    }

    public void crearCuenta(String correo, String clave, RepoCallback<Void> cb) {
        String error = validar(correo, clave);
        if (error != null) {
            cb.alTerminar(Resultado.fallo(error));
            return;
        }
        if (firebaseDisponible(context)) {
            if (!Red.hayConexion(context)) {
                cb.alTerminar(Resultado.fallo("Sin conexión: conéctate a internet para crear la cuenta."));
                return;
            }
            FirebaseAuth.getInstance().createUserWithEmailAndPassword(correo.trim(), clave)
                    .addOnSuccessListener(r -> {
                        recordarCorreo(correo);
                        cb.alTerminar(Resultado.exito(null));
                    })
                    .addOnFailureListener(e -> cb.alTerminar(Resultado.fallo(traducir(e))));
            return;
        }
        SharedPreferences p = prefs();
        String guardado = p.getString("correo", null);
        if (guardado != null && !guardado.equalsIgnoreCase(correo.trim())) {
            cb.alTerminar(Resultado.fallo("Este celular ya tiene una cuenta: " + guardado));
            return;
        }
        p.edit()
                .putString("correo", correo.trim())
                .putString("hash", hash(correo.trim(), clave))
                .putBoolean("sesion", true)
                .apply();
        recordarCorreo(correo);
        if (p.getString("hash_codigo", null) == null) generarCodigo();
        cb.alTerminar(Resultado.exito(null));
    }

    // ------------------------------------------------------------ recuperación

    /** Último correo con el que se ingresó en este celular (para «Olvidé mi correo»). */
    public String ultimoCorreo() {
        String ultimo = prefs().getString("ultimo_correo", null);
        return ultimo != null ? ultimo : prefs().getString("correo", null);
    }

    private void recordarCorreo(String correo) {
        prefs().edit().putString("ultimo_correo", correo.trim()).apply();
    }

    /**
     * Olvidé mi contraseña con Firebase: envía al correo un enlace para crear una nueva.
     */
    public void enviarCorreoRecuperacion(String correo, RepoCallback<String> cb) {
        if (correo == null || !Patterns.EMAIL_ADDRESS.matcher(correo.trim()).matches()) {
            cb.alTerminar(Resultado.fallo("Escribe un correo electrónico válido."));
            return;
        }
        if (!Red.hayConexion(context)) {
            cb.alTerminar(Resultado.fallo("Sin conexión: conéctate a internet para recuperar tu contraseña."));
            return;
        }
        FirebaseAuth auth = FirebaseAuth.getInstance();
        auth.setLanguageCode("es");
        auth.sendPasswordResetEmail(correo.trim())
                .addOnSuccessListener(r -> cb.alTerminar(Resultado.exito(
                        "Te enviamos un enlace a " + correo.trim() + " para crear una nueva contraseña. "
                                + "Revisa también la carpeta Spam o Promociones.")))
                .addOnFailureListener(e -> cb.alTerminar(Resultado.fallo(
                        e instanceof FirebaseAuthInvalidUserException
                                ? "No existe una cuenta con ese correo."
                                : traducir(e))));
    }

    /** true si la cuenta local ya tiene un código de recuperación. */
    public boolean tieneCodigoLocal() {
        return prefs().getString("hash_codigo", null) != null;
    }

    /**
     * Código que se muestra una sola vez después de crear la cuenta local (o de restablecerla).
     * Devuelve null si no hay nada pendiente por mostrar.
     */
    public String tomarCodigoParaMostrar() {
        String c = prefs().getString("codigo_mostrar", null);
        if (c != null) prefs().edit().remove("codigo_mostrar").apply();
        return c;
    }

    /** Crea un código nuevo tipo "K7PM-Q2XD"; solo se guarda su huella. */
    private void generarCodigo() {
        String letras = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        SecureRandom r = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            if (i == 4) sb.append('-');
            sb.append(letras.charAt(r.nextInt(letras.length())));
        }
        String codigo = sb.toString();
        prefs().edit()
                .putString("hash_codigo", hash("codigo", codigo))
                .putString("codigo_mostrar", codigo)
                .apply();
    }

    /**
     * Olvidé mi contraseña en modo local: con el código de recuperación se pone una contraseña nueva.
     * Las cuentas creadas antes de esta versión no tienen código; para ellas basta el correo.
     */
    public void restablecerLocal(String correo, String codigo, String nuevaClave, RepoCallback<Void> cb) {
        SharedPreferences p = prefs();
        String guardado = p.getString("correo", null);
        if (guardado == null) {
            cb.alTerminar(Resultado.fallo("No hay una cuenta en este celular. Toca «Crear cuenta»."));
            return;
        }
        if (correo == null || !guardado.equalsIgnoreCase(correo.trim())) {
            cb.alTerminar(Resultado.fallo("Ese correo no es el de la cuenta de este celular."));
            return;
        }
        if (nuevaClave == null || nuevaClave.length() < 6) {
            cb.alTerminar(Resultado.fallo("La nueva contraseña debe tener al menos 6 caracteres."));
            return;
        }
        String hashCodigo = p.getString("hash_codigo", null);
        if (hashCodigo != null) {
            String limpio = codigo == null ? "" : codigo.trim().toUpperCase(Locale.ROOT).replace(" ", "");
            if (limpio.length() == 8) limpio = limpio.substring(0, 4) + "-" + limpio.substring(4);
            if (!hash("codigo", limpio).equals(hashCodigo)) {
                cb.alTerminar(Resultado.fallo("El código de recuperación no es correcto."));
                return;
            }
        }
        p.edit()
                .putString("hash", hash(guardado, nuevaClave))
                .putBoolean("sesion", true)
                .apply();
        recordarCorreo(guardado);
        generarCodigo();
        cb.alTerminar(Resultado.exito(null));
    }

    public void cerrarSesion() {
        if (firebaseDisponible(context)) FirebaseAuth.getInstance().signOut();
        prefs().edit().putBoolean("sesion", false).apply();
    }

    private static String validar(String correo, String clave) {
        if (correo == null || !Patterns.EMAIL_ADDRESS.matcher(correo.trim()).matches()) {
            return "Escribe un correo electrónico válido.";
        }
        if (clave == null || clave.length() < 6) {
            return "La contraseña debe tener al menos 6 caracteres.";
        }
        return null;
    }

    private static String traducir(Exception e) {
        if (e instanceof FirebaseAuthWeakPasswordException) return "La contraseña debe tener al menos 6 caracteres.";
        if (e instanceof FirebaseAuthInvalidUserException
                || e instanceof FirebaseAuthInvalidCredentialsException) return "Correo o contraseña incorrectos.";
        if (e instanceof FirebaseAuthUserCollisionException) return "Ese correo ya tiene una cuenta.";
        if (e instanceof FirebaseNetworkException) return "Sin conexión a internet.";
        return "No se pudo completar: " + e.getMessage();
    }

    /** La contraseña nunca se guarda: solo su huella SHA-256. */
    private static String hash(String correo, String clave) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest((correo.toLowerCase(Locale.ROOT) + ":" + clave)
                    .getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private SharedPreferences prefs() {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
