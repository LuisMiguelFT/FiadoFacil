package com.fiadofacil.respaldo.util;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import com.fiadofacil.respaldo.BuildConfig;
import com.fiadofacil.respaldo.data.repository.AuthRepository;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * Aviso de nueva versión sin Play Store.
 * En Firestore se guarda el documento config/app con:
 *   versionCode (número), versionName (texto), apkUrl (enlace de descarga),
 *   novedades (texto, opcional) y obligatoria (true/false, opcional).
 * Si versionCode es mayor que el de la app instalada, se muestra «Actualizar».
 */
public final class Actualizaciones {

    private Actualizaciones() {
    }

    /** Revisa en silencio al abrir la app (solo avisa si hay algo nuevo). */
    public static void revisar(Activity act) {
        revisar(act, false);
    }

    /** @param manual true cuando el usuario tocó «Buscar actualización»: avisa también si está al día. */
    public static void revisar(Activity act, boolean manual) {
        if (!AuthRepository.firebaseDisponible(act) || !Red.hayConexion(act)) {
            if (manual) Toast.makeText(act, "Necesitas internet para buscar actualizaciones.", Toast.LENGTH_LONG).show();
            return;
        }
        FirebaseFirestore.getInstance().collection("config").document("app").get()
                .addOnSuccessListener(doc -> {
                    if (act.isFinishing() || act.isDestroyed()) return;
                    Long remota = doc.exists() ? doc.getLong("versionCode") : null;
                    if (remota != null && remota > BuildConfig.VERSION_CODE) {
                        mostrar(act, doc);
                    } else if (manual) {
                        Toast.makeText(act, "Tienes la última versión (" + BuildConfig.VERSION_NAME + ") ✅",
                                Toast.LENGTH_LONG).show();
                    }
                })
                .addOnFailureListener(e -> {
                    if (manual) Toast.makeText(act, "No se pudo revisar: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private static void mostrar(Activity act, DocumentSnapshot doc) {
        String nombre = doc.getString("versionName");
        String url = doc.getString("apkUrl");
        String novedades = doc.getString("novedades");
        boolean obligatoria = Boolean.TRUE.equals(doc.getBoolean("obligatoria"));

        StringBuilder msg = new StringBuilder("Hay una nueva versión de FiadoFácil");
        if (nombre != null) msg.append(" (").append(nombre).append(")");
        msg.append(". Tu versión es la ").append(BuildConfig.VERSION_NAME).append(".");
        if (novedades != null && !novedades.trim().isEmpty()) msg.append("\n\nNovedades:\n").append(novedades.trim());
        msg.append("\n\nTus clientes y deudas no se pierden al actualizar.");

        MaterialAlertDialogBuilder b = new MaterialAlertDialogBuilder(act)
                .setTitle("🚀 Nueva versión disponible")
                .setMessage(msg.toString())
                .setCancelable(!obligatoria)
                .setPositiveButton("Actualizar", (d, w) -> abrir(act, url));
        if (!obligatoria) b.setNegativeButton("Más tarde", null);
        b.show();
    }

    private static void abrir(Activity act, String url) {
        if (url == null || url.trim().isEmpty()) {
            Toast.makeText(act, "El enlace de descarga no está configurado.", Toast.LENGTH_LONG).show();
            return;
        }
        try {
            act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url.trim())));
        } catch (Exception e) {
            Toast.makeText(act, "No se pudo abrir el enlace de descarga.", Toast.LENGTH_LONG).show();
        }
    }
}
