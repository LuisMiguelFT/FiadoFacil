package com.fiadofacil.respaldo.util;

import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class Formato {

    private Formato() {
    }

    public static String soles(double monto) {
        return String.format(Locale.US, "S/ %.2f", monto);
    }

    public static String fecha(long millis) {
        return new SimpleDateFormat("dd/MM/yyyy", Locale.US).format(new Date(millis));
    }

    public static String dias(int dias) {
        return dias == 1 ? "1 día" : dias + " días";
    }

    /** Lee un número escrito por el usuario; devuelve -1 si no es válido. */
    public static double leer(CharSequence texto) {
        if (texto == null) return -1;
        String s = texto.toString().trim().replace(',', '.');
        if (s.isEmpty()) return -1;
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** Texto en minúsculas y sin tildes, para buscar "Andres" y encontrar "Andrés". */
    public static String normalizar(String s) {
        if (s == null) return "";
        return Normalizer.normalize(s, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .trim();
    }
}
