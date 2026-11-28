package com.fiadofacil.respaldo.util;

import android.content.Context;
import android.content.SharedPreferences;

/** Datos de la bodega que aparecen en los mensajes y boletas (editables desde el menú ⋮). */
public class ConfigBodega {

    public static final String BODEGA = "Bodega Cruz de Chalpón";
    public static final String YAPE = "931 859 507";
    public static final String YAPE_TITULAR = "Ana Torres Montalvo";
    /** Lugar que se firma al final de los mensajes. */
    public static final String LUGAR = "Miracosta";

    private final SharedPreferences prefs;

    public ConfigBodega(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences("config_bodega", Context.MODE_PRIVATE);
    }

    public String bodega() {
        return prefs.getString("bodega", BODEGA);
    }

    public String yape() {
        return prefs.getString("yape", YAPE);
    }

    public String titular() {
        return prefs.getString("titular", YAPE_TITULAR);
    }

    /** Imagen del QR de Yape guardada en el celular (o null). */
    public String qrYape() {
        return prefs.getString("qr", null);
    }

    public void guardarQr(String ruta) {
        prefs.edit().putString("qr", ruta).apply();
    }

    public void guardar(String bodega, String yape, String titular) {
        prefs.edit()
                .putString("bodega", bodega.isEmpty() ? BODEGA : bodega)
                .putString("yape", yape.isEmpty() ? YAPE : yape)
                .putString("titular", titular.isEmpty() ? YAPE_TITULAR : titular)
                .apply();
    }
}
