package com.fiadofacil.respaldo.ui;

import android.app.Activity;
import android.net.Uri;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.fiadofacil.respaldo.util.BoletaImagen;
import com.fiadofacil.respaldo.util.MensajesWhatsApp;
import com.fiadofacil.respaldo.util.WhatsAppHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Pregunta cómo enviar por WhatsApp: boleta en imagen o mensaje de texto. */
public final class EnvioWhatsApp {

    private EnvioWhatsApp() {
    }

    public static void ofrecer(Activity act, String titulo, MensajesWhatsApp.Envio envio,
                               @Nullable Runnable alEnviar, @Nullable Runnable alTerminar) {
        AlertDialog dialogo = new MaterialAlertDialogBuilder(act)
                .setTitle(titulo)
                .setMessage("¿Cómo quieres enviarlo por WhatsApp?\n\n• Boleta en imagen: se ve como un ticket con los productos y el Yape.\n• Texto: mensaje con el detalle en negrita.")
                .setPositiveButton("Boleta (imagen)", (d, w) -> {
                    try {
                        Uri imagen = BoletaImagen.generar(act, envio.boleta);
                        WhatsAppHelper.enviarImagen(act, envio.celular, imagen, envio.leyenda);
                        if (alEnviar != null) alEnviar.run();
                    } catch (Exception e) {
                        Toast.makeText(act, "No se pudo crear la boleta: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("Texto", (d, w) -> {
                    if (WhatsAppHelper.enviarTexto(act, envio.celular, envio.texto)) {
                        if (alEnviar != null) alEnviar.run();
                    } else {
                        Toast.makeText(act, "No se pudo abrir WhatsApp.", Toast.LENGTH_LONG).show();
                    }
                })
                .setNeutralButton("Ahora no", null)
                .create();
        if (alTerminar != null) dialogo.setOnDismissListener(d -> alTerminar.run());
        dialogo.show();
    }
}
