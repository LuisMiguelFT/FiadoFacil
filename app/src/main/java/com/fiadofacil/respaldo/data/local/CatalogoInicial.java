package com.fiadofacil.respaldo.data.local;

/** Productos típicos de bodega con precio referencial (S/). Se editan desde «Mis productos». */
public final class CatalogoInicial {

    private CatalogoInicial() {
    }

    static final Object[][] PRODUCTOS = {
            {"Arroz 1 kg", 4.50}, {"Aceite 1 L", 9.80}, {"Azúcar rubia 1 kg", 3.90},
            {"Fideos 500 g", 2.80}, {"Leche evaporada", 4.20}, {"Atún en lata", 6.50},
            {"Arroz a granel 1/2 kg", 2.30}, {"Azúcar blanca 1 kg", 4.30}, {"Sal de cocina 1 kg", 1.50},
            {"Avena 500 g", 3.50}, {"Harina 1 kg", 4.00}, {"Lentejas 1/2 kg", 4.00},
            {"Frejol canario 1/2 kg", 5.00}, {"Arveja seca 1/2 kg", 3.00}, {"Quinua 1/2 kg", 6.00},
            {"Fideos tallarín 1 kg", 5.50}, {"Sémola 250 g", 2.00}, {"Chuño 250 g", 3.50},
            {"Huevos (unidad)", 0.60}, {"Huevos 1 kg", 8.00}, {"Pan (unidad)", 0.30},
            {"Mantequilla 90 g", 3.00}, {"Margarina 200 g", 3.50}, {"Queso fresco 1/4 kg", 6.00},
            {"Yogurt 1 L", 7.50}, {"Leche fresca 1 L", 4.50}, {"Mayonesa sachet", 1.00},
            {"Ketchup sachet", 1.00}, {"Ají panca sobre", 1.00}, {"Ajinomoto sobre", 1.00},
            {"Sazonador sobre", 0.50}, {"Comino sobre", 0.50}, {"Caldo en cubo", 0.50},
            {"Café instantáneo sobre", 1.00}, {"Infusión de manzanilla (caja)", 3.00}, {"Cocoa 160 g", 4.50},
            {"Galletas soda", 1.00}, {"Galletas de vainilla", 1.00}, {"Chocolate de taza", 3.50},
            {"Caramelos (bolsa)", 3.00}, {"Gaseosa 500 ml", 2.50}, {"Gaseosa 1.5 L", 6.00},
            {"Gaseosa 3 L", 9.50}, {"Agua mineral 625 ml", 1.50}, {"Agua mineral 2.5 L", 4.00},
            {"Cerveza 620 ml", 7.00}, {"Jugo en caja 1 L", 4.50}, {"Velas (unidad)", 0.50},
            {"Fósforos (paquete)", 1.00}, {"Pilas AA (par)", 3.00}, {"Detergente 900 g", 8.90},
            {"Detergente 160 g", 1.50}, {"Jabón de lavar", 2.50}, {"Lejía 1 L", 3.00},
            {"Jabón de tocador", 2.50}, {"Pasta dental", 4.50}, {"Champú sachet", 0.50},
            {"Papel higiénico x4", 6.00}, {"Toallas higiénicas", 4.00}, {"Pañales (unidad)", 1.00},
    };

    /** SQL que agrega los productos sin duplicar los que ya existen (ids 1 a 60). */
    public static String sqlInsertar() {
        StringBuilder sb = new StringBuilder("INSERT OR IGNORE INTO productos (id, nombre, precio) VALUES ");
        for (int i = 0; i < PRODUCTOS.length; i++) {
            if (i > 0) sb.append(',');
            String nombre = ((String) PRODUCTOS[i][0]).replace("'", "''");
            sb.append('(').append(i + 1).append(",'").append(nombre).append("',").append(PRODUCTOS[i][1]).append(')');
        }
        return sb.toString();
    }
}
