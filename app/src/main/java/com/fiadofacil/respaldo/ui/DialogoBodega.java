package com.fiadofacil.respaldo.ui;

import android.app.Activity;
import android.graphics.Bitmap;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;

import com.fiadofacil.respaldo.R;
import com.fiadofacil.respaldo.util.ConfigBodega;
import com.fiadofacil.respaldo.util.Fotos;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

/** Datos de la bodega y de Yape (número, titular y QR) que salen en mensajes y boletas. */
public final class DialogoBodega {

    private DialogoBodega() {
    }

    public static void mostrar(Activity act, SelectorFoto fotos) {
        ConfigBodega cfg = new ConfigBodega(act);
        View v = act.getLayoutInflater().inflate(R.layout.dialog_bodega, null);
        TextInputEditText etBodega = v.findViewById(R.id.etBodega);
        TextInputEditText etYape = v.findViewById(R.id.etYape);
        TextInputEditText etTitular = v.findViewById(R.id.etTitular);
        ImageView ivQr = v.findViewById(R.id.ivQr);
        etBodega.setText(cfg.bodega());
        etYape.setText(cfg.yape());
        etTitular.setText(cfg.titular());
        final String[] qr = {cfg.qrYape()};
        pintarQr(ivQr, qr[0]);
        v.findViewById(R.id.btnQr).setOnClickListener(b -> fotos.imagenQr(ruta -> {
            qr[0] = ruta;
            pintarQr(ivQr, ruta);
        }));

        new MaterialAlertDialogBuilder(act)
                .setTitle("Datos de la bodega y Yape")
                .setView(v)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", (d, w) -> {
                    cfg.guardar(texto(etBodega), texto(etYape), texto(etTitular));
                    com.fiadofacil.respaldo.MiFiadoApp.pintarFranja(act);
                    String anterior = cfg.qrYape();
                    if (qr[0] != null && !qr[0].equals(anterior)) {
                        cfg.guardarQr(qr[0]);
                        Fotos.borrar(anterior);
                    }
                    Toast.makeText(act, "Datos guardados", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    /** Muestra el QR de Yape en grande para que el cliente lo escanee en la bodega. */
    public static void mostrarQr(Activity act) {
        ConfigBodega cfg = new ConfigBodega(act);
        Bitmap qr = Fotos.cargar(cfg.qrYape());
        if (qr == null) {
            Toast.makeText(act, "Primero agrega la imagen del QR en «Datos de la bodega y Yape».", Toast.LENGTH_LONG).show();
            return;
        }
        ImageView iv = new ImageView(act);
        iv.setAdjustViewBounds(true);
        iv.setPadding(32, 16, 32, 16);
        iv.setImageBitmap(qr);
        new MaterialAlertDialogBuilder(act)
                .setTitle("Yape: " + cfg.yape())
                .setMessage("A nombre de " + cfg.titular())
                .setView(iv)
                .setPositiveButton("Cerrar", null)
                .show();
    }

    private static void pintarQr(ImageView iv, String ruta) {
        Bitmap bmp = Fotos.cargar(ruta);
        if (bmp != null) iv.setImageBitmap(bmp);
        else iv.setImageResource(R.drawable.ic_qr);
    }

    private static String texto(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }
}
