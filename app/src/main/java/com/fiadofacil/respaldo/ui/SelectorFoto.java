package com.fiadofacil.respaldo.ui;

import android.net.Uri;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;

import com.fiadofacil.respaldo.util.Fotos;
import com.fiadofacil.respaldo.util.Hilos;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Elegir una imagen de la galería o tomar una foto con la cámara.
 * Usa el selector de fotos de Android: no necesita permiso de almacenamiento ni de cámara.
 */
public class SelectorFoto {

    public interface AlGuardar {
        void guardada(String ruta);
    }

    private final ComponentActivity act;
    private final ActivityResultLauncher<PickVisualMediaRequest> galeria;
    private final ActivityResultLauncher<Void> camara;
    private String prefijo;
    private boolean cuadrada;
    private boolean png;
    private int maxLado;
    private AlGuardar pendiente;

    public SelectorFoto(ComponentActivity act) {
        this.act = act;
        galeria = act.registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
            if (uri != null) guardarUri(uri);
        });
        camara = act.registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), bmp -> {
            if (bmp == null || pendiente == null) return;
            Hilos.fondo(() -> {
                try {
                    String ruta = Fotos.guardar(act, bmp, prefijo, maxLado, cuadrada, png);
                    Hilos.principal(() -> pendiente.guardada(ruta));
                } catch (Exception e) {
                    Hilos.principal(() -> error(e));
                }
            });
        });
    }

    /** Foto de perfil: ofrece galería o cámara. */
    public void fotoPerfil(AlGuardar cb) {
        configurar("cliente", 512, true, false, cb);
        new MaterialAlertDialogBuilder(act)
                .setTitle("Foto de perfil")
                .setItems(new String[]{"Elegir de la galería", "Tomar foto con la cámara"}, (d, i) -> {
                    if (i == 0) abrirGaleria();
                    else camara.launch(null);
                })
                .show();
    }

    /** Foto de un producto del catálogo: galería o cámara, recortada cuadrada. */
    public void imagenProducto(AlGuardar cb) {
        configurar("producto", 400, true, false, cb);
        new MaterialAlertDialogBuilder(act)
                .setTitle("Foto del producto")
                .setItems(new String[]{"Elegir de la galería", "Tomar foto con la cámara"}, (d, i) -> {
                    if (i == 0) abrirGaleria();
                    else camara.launch(null);
                })
                .show();
    }

    /** QR de Yape: captura o imagen guardada en la galería. */
    public void imagenQr(AlGuardar cb) {
        configurar("qr_yape", 900, false, true, cb);
        abrirGaleria();
    }

    private void configurar(String prefijo, int maxLado, boolean cuadrada, boolean png, AlGuardar cb) {
        this.prefijo = prefijo;
        this.maxLado = maxLado;
        this.cuadrada = cuadrada;
        this.png = png;
        this.pendiente = cb;
    }

    private void abrirGaleria() {
        galeria.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    private void guardarUri(Uri uri) {
        if (pendiente == null) return;
        Hilos.fondo(() -> {
            try {
                String ruta = Fotos.guardar(act, uri, prefijo, maxLado, cuadrada, png);
                Hilos.principal(() -> pendiente.guardada(ruta));
            } catch (Exception e) {
                Hilos.principal(() -> error(e));
            }
        });
    }

    private void error(Exception e) {
        Toast.makeText(act, "No se pudo guardar la imagen: " + e.getMessage(), Toast.LENGTH_LONG).show();
    }
}
