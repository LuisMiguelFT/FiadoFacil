package com.fiadofacil.respaldo.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.util.LruCache;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** Guarda y carga imágenes (fotos de clientes y QR de Yape) dentro de la app. */
public final class Fotos {

    private static final LruCache<String, Bitmap> CACHE = new LruCache<>(40);

    private Fotos() {
    }

    /** Copia la imagen elegida, la achica y la guarda. Si cuadrada = true la recorta al centro. */
    public static String guardar(Context ctx, Uri origen, String prefijo, int maxLado, boolean cuadrada, boolean png)
            throws IOException {
        BitmapFactory.Options opciones = new BitmapFactory.Options();
        opciones.inJustDecodeBounds = true;
        try (InputStream is = ctx.getContentResolver().openInputStream(origen)) {
            BitmapFactory.decodeStream(is, null, opciones);
        }
        int muestra = 1;
        while (Math.max(opciones.outWidth, opciones.outHeight) / (muestra * 2) >= maxLado) muestra *= 2;
        opciones = new BitmapFactory.Options();
        opciones.inSampleSize = muestra;
        Bitmap bmp;
        try (InputStream is = ctx.getContentResolver().openInputStream(origen)) {
            bmp = BitmapFactory.decodeStream(is, null, opciones);
        }
        if (bmp == null) throw new IOException("La imagen no es válida.");
        int rotacion = 0;
        try (InputStream is = ctx.getContentResolver().openInputStream(origen)) {
            if (is != null) {
                int o = new ExifInterface(is).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
                if (o == ExifInterface.ORIENTATION_ROTATE_90) rotacion = 90;
                else if (o == ExifInterface.ORIENTATION_ROTATE_180) rotacion = 180;
                else if (o == ExifInterface.ORIENTATION_ROTATE_270) rotacion = 270;
            }
        } catch (Exception ignorado) {
            // sin datos EXIF
        }
        if (rotacion != 0) {
            Matrix m = new Matrix();
            m.postRotate(rotacion);
            bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
        }
        return guardar(ctx, bmp, prefijo, maxLado, cuadrada, png);
    }

    public static String guardar(Context ctx, Bitmap bmp, String prefijo, int maxLado, boolean cuadrada, boolean png)
            throws IOException {
        if (cuadrada) {
            int lado = Math.min(bmp.getWidth(), bmp.getHeight());
            bmp = Bitmap.createBitmap(bmp, (bmp.getWidth() - lado) / 2, (bmp.getHeight() - lado) / 2, lado, lado);
        }
        float escala = Math.min(1f, maxLado / (float) Math.max(bmp.getWidth(), bmp.getHeight()));
        if (escala < 1f) {
            bmp = Bitmap.createScaledBitmap(bmp, Math.round(bmp.getWidth() * escala),
                    Math.round(bmp.getHeight() * escala), true);
        }
        File carpeta = new File(ctx.getFilesDir(), "fotos");
        if (!carpeta.exists() && !carpeta.mkdirs()) throw new IOException("No se pudo crear la carpeta.");
        File archivo = new File(carpeta, prefijo + "_" + System.currentTimeMillis() + (png ? ".png" : ".jpg"));
        try (FileOutputStream salida = new FileOutputStream(archivo)) {
            bmp.compress(png ? Bitmap.CompressFormat.PNG : Bitmap.CompressFormat.JPEG, png ? 100 : 88, salida);
        }
        return archivo.getAbsolutePath();
    }

    /** Devuelve la imagen guardada, o null si no existe (por ejemplo, tras restaurar en otro celular). */
    public static Bitmap cargar(String ruta) {
        if (ruta == null) return null;
        Bitmap enCache = CACHE.get(ruta);
        if (enCache != null) return enCache;
        File archivo = new File(ruta);
        if (!archivo.exists()) return null;
        Bitmap bmp = BitmapFactory.decodeFile(ruta);
        if (bmp != null) CACHE.put(ruta, bmp);
        return bmp;
    }

    public static void borrar(String ruta) {
        if (ruta == null) return;
        CACHE.remove(ruta);
        //noinspection ResultOfMethodCallIgnored
        new File(ruta).delete();
    }
}
