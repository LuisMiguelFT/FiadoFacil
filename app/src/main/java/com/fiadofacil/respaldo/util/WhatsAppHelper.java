package com.fiadofacil.respaldo.util;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import com.fiadofacil.respaldo.data.model.Cliente;

/** Envío de mensajes y boletas por WhatsApp. */
public final class WhatsAppHelper {

    private WhatsAppHelper() {
    }

    /** El cliente tiene celular y aceptó recibir mensajes (RN-11). */
    public static boolean puedeRecibirMensajes(Cliente c) {
        return c.celular != null && !c.celular.isEmpty() && c.aceptaRecordatorios;
    }

    /** Devuelve null si se puede enviar el recordatorio, o el motivo por el que no. Máximo uno por día. */
    public static String validarRecordatorio(Cliente c, double saldo, long ahora) {
        if (saldo <= 0.009) return "Este cliente no tiene deuda pendiente.";
        if (c.celular == null || c.celular.isEmpty()) return "El cliente no tiene celular registrado.";
        if (!c.aceptaRecordatorios) return "El cliente no aceptó recibir mensajes por WhatsApp (RN-11).";
        if (c.ultimoRecordatorio > 0 && Formato.fecha(ahora).equals(Formato.fecha(c.ultimoRecordatorio))) {
            return "Ya se envió un recordatorio hoy a " + c.nombre + ". Podrás enviar otro mañana.";
        }
        return null;
    }

    /** Abre el chat del cliente con el mensaje ya escrito (solo falta tocar Enviar). */
    public static boolean enviarTexto(Context context, String celular, String texto) {
        Uri uri = Uri.parse("https://wa.me/51" + celular + "?text=" + Uri.encode(texto));
        try {
            context.startActivity(new Intent(Intent.ACTION_VIEW, uri));
            return true;
        } catch (ActivityNotFoundException e) {
            return false;
        }
    }

    /** Comparte la boleta en imagen directo al chat del cliente (o con el selector si no se puede). */
    public static void enviarImagen(Context context, String celular, Uri imagen, String leyenda) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("image/png");
        intent.putExtra(Intent.EXTRA_STREAM, imagen);
        intent.putExtra(Intent.EXTRA_TEXT, leyenda);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.putExtra("jid", "51" + celular + "@s.whatsapp.net");
        for (String paquete : new String[]{"com.whatsapp", "com.whatsapp.w4b"}) {
            intent.setPackage(paquete);
            try {
                context.startActivity(intent);
                return;
            } catch (ActivityNotFoundException ignorado) {
                // se intenta con el siguiente
            }
        }
        intent.setPackage(null);
        intent.removeExtra("jid");
        context.startActivity(Intent.createChooser(intent, "Enviar boleta"));
    }
}
