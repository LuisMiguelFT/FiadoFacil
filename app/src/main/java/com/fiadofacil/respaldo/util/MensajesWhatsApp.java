package com.fiadofacil.respaldo.util;

import androidx.annotation.Nullable;

import com.fiadofacil.respaldo.data.model.ClienteConSaldo;
import com.fiadofacil.respaldo.data.model.Movimiento;
import com.fiadofacil.respaldo.data.model.RegistroHecho;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Arma los mensajes (texto con *negritas* de WhatsApp) y las boletas en imagen. */
public final class MensajesWhatsApp {

    private static final int MAX_LINEAS_BOLETA = 20;

    /** Todo lo necesario para enviar por WhatsApp: texto, boleta y leyenda corta. */
    public static class Envio {
        public final String celular;
        public final String texto;
        public final BoletaImagen.Datos boleta;
        public final String leyenda;

        Envio(String celular, String texto, BoletaImagen.Datos boleta, String leyenda) {
            this.celular = celular;
            this.texto = texto;
            this.boleta = boleta;
            this.leyenda = leyenda;
        }
    }

    private MensajesWhatsApp() {
    }

    /** Separa el nombre del precio unitario dentro de la descripción: "Arroz 1 kg | 4.50". */
    public static final String SEP_PRECIO = " | ";

    /** Un producto del fiado, con su precio unitario y cuántas veces lo llevó. */
    public static class Item {
        public final String nombre;
        public final double precio;
        public int cantidad = 1;

        Item(String nombre, double precio) {
            this.nombre = nombre;
            this.precio = precio;
        }

        /** "Gaseosa 500 ml" o "2 × Gaseosa 500 ml". */
        public String texto() {
            return cantidad > 1 ? cantidad + " × " + nombre : nombre;
        }

        /** "S/ 2.50" o "S/ 2.50 c/u"; vacío si no se sabe el precio. */
        public String textoPrecio() {
            if (precio <= 0) return "";
            return Formato.soles(precio) + (cantidad > 1 ? " c/u" : "");
        }

        /** "Gaseosa 500 ml (S/ 2.50)". */
        public String conPrecio() {
            String p = textoPrecio();
            return p.isEmpty() ? texto() : texto() + " (" + p + ")";
        }
    }

    /**
     * Lee los productos guardados en la descripción (uno por línea; antes también por comas).
     * Si un producto antiguo no tiene su precio guardado, se usa el del catálogo (si se conoce).
     * Los productos repetidos se agrupan: "2 × Gaseosa".
     */
    public static List<Item> items(Movimiento m, @Nullable Map<String, Double> catalogo) {
        List<Item> lista = new ArrayList<>();
        if (m.descripcion == null || m.esMora()) return lista;
        String[] partes = m.descripcion.contains("\n") || m.descripcion.contains(SEP_PRECIO)
                ? m.descripcion.split("\n") : m.descripcion.split(",");
        for (String linea : partes) {
            String limpio = linea.trim();
            if (limpio.isEmpty()) continue;
            String nombre = limpio;
            double precio = 0;
            int corte = limpio.lastIndexOf(SEP_PRECIO.trim());
            if (corte > 0) {
                nombre = limpio.substring(0, corte).trim();
                try {
                    precio = Double.parseDouble(limpio.substring(corte + 1).trim());
                } catch (NumberFormatException e) {
                    nombre = limpio;
                }
            }
            if (precio <= 0 && catalogo != null) {
                Double delCatalogo = catalogo.get(nombre);
                if (delCatalogo != null) precio = delCatalogo;
            }
            Item igual = null;
            for (Item it : lista) {
                if (it.nombre.equalsIgnoreCase(nombre) && Math.abs(it.precio - precio) < 0.001) igual = it;
            }
            if (igual != null) igual.cantidad++;
            else lista.add(new Item(nombre, precio));
        }
        return lista;
    }

    /** Texto corto de los productos para la lista de movimientos: "Arroz 1 kg (S/ 4.50), Gaseosa (S/ 2.50)". */
    public static String resumenProductos(Movimiento m) {
        List<Item> lista = items(m, null);
        if (lista.isEmpty()) return m.descripcion == null ? "" : m.descripcion.trim();
        StringBuilder sb = new StringBuilder();
        for (Item it : lista) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(it.conPrecio());
        }
        return sb.toString();
    }

    /** Pasa los productos a las líneas de la boleta: nombre a la izquierda y precio unitario a la derecha. */
    private static void ponerProductos(BoletaImagen.Linea l, List<Item> lista) {
        for (Item it : lista) {
            l.productos.add(it.texto());
            l.precios.add(it.textoPrecio());
        }
    }

    private static void yape(StringBuilder sb, ConfigBodega cfg) {
        sb.append("📲 Puede pagar por *Yape* al *").append(cfg.yape()).append("*\n")
                .append("a nombre de *").append(cfg.titular()).append("*.\n\n");
    }

    // ---------------------------------------------------------------- recordatorio

    public static Envio recordatorio(ClienteConSaldo e, List<CalculadoraSaldo.Pendiente> pendientes, ConfigBodega cfg) {
        return recordatorio(e, pendientes, cfg, null);
    }

    public static Envio recordatorio(ClienteConSaldo e, List<CalculadoraSaldo.Pendiente> pendientes,
                                     ConfigBodega cfg, @Nullable Map<String, Double> catalogo) {
        // Mensaje corto y cordial (el detalle de productos va en la boleta)
        String saldo = Formato.soles(e.saldo);
        String texto = "👋 ¡Hola, *" + e.cliente.nombre + "*!\n"
                + "Esperamos que se encuentre muy bien. 😊\n\n"
                + "Le recordamos que tiene un saldo pendiente de *" + saldo + "* en *" + cfg.bodega() + "*.\n\n"
                + "📲 Puede pagar por *Yape* al *" + cfg.yape() + "*\n"
                + "a nombre de *" + cfg.titular() + "*.\n\n"
                + "¡Gracias por su preferencia! 🛒\n"
                + "*" + cfg.bodega() + " – " + ConfigBodega.LUGAR + "*";

        BoletaImagen.Datos b = base(cfg, "Recordatorio de pago", e.cliente.nombre);
        int n = 0;
        for (CalculadoraSaldo.Pendiente p : pendientes) {
            if (n++ == MAX_LINEAS_BOLETA) {
                BoletaImagen.Linea mas = new BoletaImagen.Linea();
                mas.titulo = "… y " + (pendientes.size() - MAX_LINEAS_BOLETA) + " deudas más";
                mas.monto = 0;
                b.lineas.add(mas);
                break;
            }
            BoletaImagen.Linea l = new BoletaImagen.Linea();
            l.titulo = p.movimiento.esMora() ? "Mora · " + Formato.fecha(p.movimiento.fecha) : Formato.fecha(p.movimiento.fecha);
            l.monto = p.pendiente;
            l.mora = p.movimiento.esMora();
            if (p.pendiente < p.movimiento.monto - 0.009) l.detalle = "pendiente de " + Formato.soles(p.movimiento.monto);
            ponerProductos(l, items(p.movimiento, catalogo));
            b.lineas.add(l);
        }
        b.totalEtiqueta = "TOTAL PENDIENTE";
        b.total = e.saldo;
        b.colorTotal = 0xFFD64545;
        if (e.diasAtraso > 0) b.nota = "La deuda más antigua es de hace " + Formato.dias(e.diasAtraso) + ".";

        return new Envio(e.cliente.celular, texto, b, texto);
    }

    // ---------------------------------------------------------------- comprobantes

    public static Envio comprobante(RegistroHecho h, ConfigBodega cfg) {
        return h.movimiento.esDeuda() ? comprobanteDeuda(h, cfg) : comprobantePago(h, cfg);
    }

    private static Envio comprobanteDeuda(RegistroHecho h, ConfigBodega cfg) {
        Movimiento m = h.movimiento;
        List<Item> productos = items(m, null);
        StringBuilder sb = new StringBuilder();
        sb.append("Hola, *").append(h.cliente.nombre).append("* 👋\n");
        sb.append("Usted acaba de sacar al fiado en la *").append(cfg.bodega()).append("*:\n\n");
        sb.append("🗓️ *").append(Formato.fecha(m.fecha)).append("*\n");
        if (productos.isEmpty()) sb.append("    - Productos varios\n");
        for (Item producto : productos) sb.append("    - ").append(producto.conPrecio()).append("\n");
        sb.append("*Monto: ").append(Formato.soles(m.monto)).append("*\n");
        if (h.mora != null) {
            sb.append("⚠️ Se aplicó una *mora de ").append(Formato.soles(h.mora.monto))
                    .append("* por deuda atrasada.\n");
        }
        sb.append("\n📌 *Su deuda total es: ").append(Formato.soles(h.saldoNuevo)).append("*\n\n");
        yape(sb, cfg);
        sb.append("¡Gracias por su preferencia! 🙏");

        BoletaImagen.Datos b = base(cfg, "Comprobante de fiado", h.cliente.nombre);
        BoletaImagen.Linea l = new BoletaImagen.Linea();
        l.titulo = "Fiado del " + Formato.fecha(m.fecha);
        l.monto = m.monto;
        if (productos.isEmpty()) l.productos.add("Productos varios");
        else ponerProductos(l, productos);
        b.lineas.add(l);
        if (h.mora != null) {
            BoletaImagen.Linea lm = new BoletaImagen.Linea();
            lm.titulo = "Mora por atraso";
            lm.monto = h.mora.monto;
            lm.mora = true;
            lm.detalle = h.mora.descripcion;
            b.lineas.add(lm);
        }
        b.totalEtiqueta = "SU DEUDA TOTAL";
        b.total = h.saldoNuevo;
        b.colorTotal = 0xFFD64545;

        String leyenda = "Hola, *" + h.cliente.nombre + "* 👋 Usted acaba de sacar al fiado *"
                + Formato.soles(m.monto) + "*. Su deuda total es *" + Formato.soles(h.saldoNuevo)
                + "*. Yape: *" + cfg.yape() + "* (" + cfg.titular() + ").";
        return new Envio(h.cliente.celular, sb.toString(), b, leyenda);
    }

    private static Envio comprobantePago(RegistroHecho h, ConfigBodega cfg) {
        Movimiento m = h.movimiento;
        boolean alDia = h.saldoNuevo <= 0.009;
        StringBuilder sb = new StringBuilder();
        sb.append("Hola, *").append(h.cliente.nombre).append("* 👋\n");
        sb.append("La *").append(cfg.bodega()).append("* confirma su pago de *")
                .append(Formato.soles(m.monto)).append("* del ").append(Formato.fecha(m.fecha))
                .append(". ¡Muchas gracias! 🙌\n\n");
        if (alDia) {
            sb.append("✅ *¡Su cuenta quedó al día!*\n\n");
        } else {
            sb.append("📌 *Saldo pendiente: ").append(Formato.soles(h.saldoNuevo)).append("*\n\n");
            yape(sb, cfg);
        }
        sb.append("¡Gracias por su preferencia! 🙏");

        BoletaImagen.Datos b = base(cfg, "Constancia de pago", h.cliente.nombre);
        BoletaImagen.Linea l = new BoletaImagen.Linea();
        l.titulo = "Pago del " + Formato.fecha(m.fecha);
        l.monto = m.monto;
        l.pago = true;
        b.lineas.add(l);
        b.totalEtiqueta = alDia ? "¡CUENTA AL DÍA!" : "SALDO PENDIENTE";
        b.total = Math.max(0, h.saldoNuevo);
        b.colorTotal = alDia ? 0xFF2E9E55 : 0xFFD64545;
        b.mostrarYape = !alDia;

        String leyenda = "Hola, *" + h.cliente.nombre + "* 👋 Recibimos su pago de *" + Formato.soles(m.monto)
                + "*. " + (alDia ? "¡Su cuenta quedó al día! ✅" : "Saldo pendiente: *" + Formato.soles(h.saldoNuevo) + "*.");
        return new Envio(h.cliente.celular, sb.toString(), b, leyenda);
    }

    private static BoletaImagen.Datos base(ConfigBodega cfg, String titulo, String cliente) {
        BoletaImagen.Datos b = new BoletaImagen.Datos();
        b.titulo = titulo;
        b.bodega = cfg.bodega();
        b.cliente = cliente;
        b.emitido = Formato.fecha(System.currentTimeMillis());
        b.yape = cfg.yape();
        b.titular = cfg.titular();
        b.qrRuta = cfg.qrYape();
        return b;
    }
}
