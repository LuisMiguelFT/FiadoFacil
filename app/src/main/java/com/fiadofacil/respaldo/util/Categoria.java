package com.fiadofacil.respaldo.util;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.widget.ImageView;

import androidx.core.content.ContextCompat;

import com.fiadofacil.respaldo.R;
import com.fiadofacil.respaldo.data.model.Producto;

/** Categorías de productos con su ícono y color (para el catálogo y los chips de Registrar). */
public enum Categoria {
    ABARROTES("Abarrotes", R.drawable.ic_cat_abarrotes, R.color.cat_abarrotes,
            "arroz", "aceite", "azucar", "fideo", "tallarin", "sal ", "sal de", "avena", "harina", "lenteja",
            "frejol", "arveja", "quinua", "semola", "chuno", "atun", "sardina", "mayonesa", "ketchup",
            "aji", "ajinomoto", "sazonador", "comino", "caldo", "cubo", "vinagre", "salsa", "conserva", "menestra"),
    BEBIDAS("Bebidas", R.drawable.ic_cat_bebidas, R.color.cat_bebidas,
            "gaseosa", "agua", "cola", "inca", "coca", "refresco", "jugo", "cerveza", "frugos", "sporade",
            "gatorade", "cifrut", "volt", "energizante", "te ", "cafe", "infusion", "anis", "manzanilla", "nescafe"),
    LACTEOS("Lácteos y huevos", R.drawable.ic_cat_lacteos, R.color.cat_lacteos,
            "leche", "yogurt", "yogur", "queso", "mantequilla", "margarina", "huevo", "gloria", "laive"),
    PANADERIA("Panadería y dulces", R.drawable.ic_cat_panaderia, R.color.cat_panaderia,
            "pan", "galleta", "chocolate", "caramelo", "chicle", "keke", "bizcocho", "wafer", "golosina",
            "sublime", "dulce", "mermelada", "piqueo", "papitas", "chizito", "snack"),
    LIMPIEZA("Limpieza", R.drawable.ic_cat_limpieza, R.color.cat_limpieza,
            "detergente", "lejia", "jabon de ropa", "ace", "ariel", "bolivar", "opal", "sapolio", "esponja",
            "lavavajilla", "ayudin", "escoba", "trapeador", "desinfectante", "poett", "suavizante", "vela", "fosforo"),
    ASEO("Aseo personal", R.drawable.ic_cat_aseo, R.color.cat_aseo,
            "papel higienico", "shampoo", "champu", "pasta dental", "dental", "cepillo", "jabon", "toalla",
            "panal", "desodorante", "colgate", "afeitar", "crema", "colonia"),
    OTROS("Otros", R.drawable.ic_cat_otros, R.color.cat_otros);

    public final String nombre;
    public final int icono;
    public final int color;
    private final String[] palabras;

    Categoria(String nombre, int icono, int color, String... palabras) {
        this.nombre = nombre;
        this.icono = icono;
        this.color = color;
        this.palabras = palabras;
    }

    /** Busca la categoría por su nombre guardado; si no hay, la adivina por el nombre del producto. */
    public static Categoria de(Producto p) {
        if (p.categoria != null) {
            for (Categoria c : values()) if (c.name().equals(p.categoria)) return c;
        }
        return detectar(p.nombre);
    }

    /** "Leche evaporada Gloria" → LACTEOS. El orden importa: primero lo más específico. */
    public static Categoria detectar(String nombreProducto) {
        // Se comparan palabras completas: "aceite" no es "ace" ni "ají panca" es "pan"
        String n = " " + Formato.normalizar(nombreProducto).replaceAll("[^a-z0-9ñ]+", " ").trim() + " ";
        Categoria[] orden = {ASEO, LIMPIEZA, LACTEOS, BEBIDAS, PANADERIA, ABARROTES};
        for (Categoria c : orden) {
            for (String palabra : c.palabras) {
                String p = palabra.trim();
                if (n.contains(" " + p + " ") || n.contains(" " + p + "s ") || n.contains(" " + p + "es ")) return c;
            }
        }
        return OTROS;
    }

    public static String[] nombres() {
        Categoria[] v = values();
        String[] r = new String[v.length];
        for (int i = 0; i < v.length; i++) r[i] = v[i].nombre;
        return r;
    }

    public static Categoria porNombre(String nombreVisible) {
        for (Categoria c : values()) if (c.nombre.equals(nombreVisible)) return c;
        return OTROS;
    }

    /** Muestra la foto del producto o, si no tiene, el ícono de su categoría con su color. */
    public static void pintar(ImageView iv, Producto p) {
        Context ctx = iv.getContext();
        Bitmap foto = Fotos.cargar(p.imagen);
        if (foto != null) {
            iv.setImageBitmap(foto);
            iv.setImageTintList(null);
            iv.setBackgroundTintList(null);
            iv.setPadding(0, 0, 0, 0);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setClipToOutline(true);
        } else {
            Categoria c = de(p);
            int color = ContextCompat.getColor(ctx, c.color);
            int pad = Math.round(9 * ctx.getResources().getDisplayMetrics().density);
            iv.setImageResource(c.icono);
            iv.setImageTintList(ColorStateList.valueOf(color));
            iv.setBackgroundTintList(ColorStateList.valueOf((color & 0x00FFFFFF) | 0x2E000000));
            iv.setPadding(pad, pad, pad, pad);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            iv.setClipToOutline(true);
        }
    }
}
