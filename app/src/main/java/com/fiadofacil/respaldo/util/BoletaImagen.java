package com.fiadofacil.respaldo.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.TextPaint;
import android.text.TextUtils;

import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.fiadofacil.respaldo.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Dibuja una boleta (PNG) bonita para enviar por WhatsApp. */
public final class BoletaImagen {

    private static final int W = 1080;
    private static final int M = 64;
    private static final int VERDE = 0xFF0F6B5B;
    private static final int VERDE_CLARO = 0xFFCDEBE0;
    private static final int VERDE_OSCURO = 0xFF0B5246;
    private static final int AMARILLO = 0xFFF5B31B;
    private static final int ROJO = 0xFFD64545;
    private static final int NARANJA = 0xFFE67E22;
    private static final int VERDE_PAGO = 0xFF2E9E55;
    private static final int TEXTO = 0xFF1E1E1E;
    private static final int GRIS = 0xFF6B6B6B;
    private static final int LINEA = 0xFFCFCFCF;
    private static final int YAPE = 0xFF742284;
    private static final int BLANCO = 0xFFFFFFFF;

    /** Un renglón de la boleta: una deuda, una mora o un pago. */
    public static class Linea {
        public String titulo;
        public double monto;
        public String detalle;
        public List<String> productos = new ArrayList<>();
        /** Precio unitario de cada producto (misma posición que productos; "" si no se sabe). */
        public List<String> precios = new ArrayList<>();
        public boolean mora;
        public boolean pago;
    }

    public static class Datos {
        public String titulo;
        public String bodega;
        public String cliente;
        public String emitido;
        public List<Linea> lineas = new ArrayList<>();
        public String totalEtiqueta;
        public double total;
        public int colorTotal = VERDE;
        public String nota;
        public boolean mostrarYape = true;
        public String yape;
        public String titular;
        /** Imagen del QR de Yape (opcional). */
        public String qrRuta;
        Bitmap qr;
        Drawable logo;
    }

    private BoletaImagen() {
    }

    public static Uri generar(Context context, Datos d) throws IOException {
        d.qr = Fotos.cargar(d.qrRuta);
        d.logo = ContextCompat.getDrawable(context, R.drawable.logo_bodega);
        int alto = (int) Math.ceil(dibujar(null, d));
        Bitmap bitmap = Bitmap.createBitmap(W, alto, Bitmap.Config.ARGB_8888);
        dibujar(new Canvas(bitmap), d);
        File carpeta = new File(context.getCacheDir(), "boletas");
        if (!carpeta.exists() && !carpeta.mkdirs()) throw new IOException("No se pudo crear la carpeta.");
        File archivo = new File(carpeta, "boleta_" + System.currentTimeMillis() + ".png");
        try (FileOutputStream salida = new FileOutputStream(archivo)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, salida);
        }
        bitmap.recycle();
        return FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", archivo);
    }

    /** Dibuja la boleta. Con canvas == null solo mide y devuelve el alto necesario. */
    private static float dibujar(Canvas c, Datos d) {
        TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        Paint f = new Paint(Paint.ANTI_ALIAS_FLAG);
        float ancho = W - 2 * M;

        // Encabezado como el banner de la app: degradado verde, toldo, logo y borde de ticket
        float cabecera = 340;
        if (c != null) {
            c.drawColor(BLANCO);
            f.setShader(new LinearGradient(0, 0, W, cabecera, VERDE, VERDE_OSCURO, Shader.TileMode.CLAMP));
            Path ruta = new Path();
            ruta.moveTo(0, 0);
            ruta.lineTo(W, 0);
            int dientes = 36;
            float paso = W / (float) dientes;
            for (int i = dientes; i >= 0; i--) {
                ruta.lineTo(i * paso, i % 2 == 0 ? cabecera : cabecera - 20);
            }
            ruta.close();
            c.drawPath(ruta, f);
            f.setShader(null);

            // Toldo amarillo y blanco con ondas
            int franjas = 12;
            float an = W / (float) franjas;
            for (int i = 0; i < franjas; i++) {
                f.setColor(i % 2 == 0 ? AMARILLO : BLANCO);
                float x = i * an;
                c.drawRect(x, 0, x + an, 34, f);
                c.drawArc(new RectF(x, 34 - an / 2f, x + an, 34 + an / 2f), 0, 180, true, f);
            }

            // Logo de la bodega a la derecha
            if (d.logo != null) {
                int lado = 180;
                int lx = W - M - lado, ly = 120;
                d.logo.setBounds(lx, ly, lx + lado, ly + lado);
                d.logo.draw(c);
            }
        }
        float anchoTexto = ancho - 200;
        texto(c, p, d.bodega, M, 172, 56, BLANCO, true, Paint.Align.LEFT, anchoTexto);
        texto(c, p, d.titulo.toUpperCase(), M, 236, 36, AMARILLO, true, Paint.Align.LEFT, anchoTexto);
        texto(c, p, "Emitido: " + d.emitido, M, 288, 30, VERDE_CLARO, false, Paint.Align.LEFT, anchoTexto);

        float y = cabecera + 80;
        texto(c, p, "Cliente", M, y, 30, GRIS, false, Paint.Align.LEFT, ancho);
        y += 58;
        texto(c, p, d.cliente, M, y, 48, TEXTO, true, Paint.Align.LEFT, ancho);
        y = separador(c, f, y + 40);

        for (Linea l : d.lineas) {
            y += 50;
            int color = l.pago ? VERDE_PAGO : l.mora ? NARANJA : ROJO;
            texto(c, p, l.titulo, M, y, 38, l.mora ? NARANJA : TEXTO, true, Paint.Align.LEFT, ancho - 330);
            texto(c, p, (l.pago ? "− " : "") + Formato.soles(l.monto), W - M, y, 40, color, true, Paint.Align.RIGHT, 320);
            if (l.detalle != null) {
                y += 40;
                texto(c, p, l.detalle, W - M, y, 26, GRIS, false, Paint.Align.RIGHT, ancho);
            }
            for (int i = 0; i < l.productos.size(); i++) {
                y += 48;
                String precio = i < l.precios.size() ? l.precios.get(i) : "";
                float anchoNombre = precio.isEmpty() ? ancho - 30 : ancho - 30 - 270;
                texto(c, p, "•  " + l.productos.get(i), M + 30, y, 32, TEXTO, false, Paint.Align.LEFT, anchoNombre);
                if (!precio.isEmpty()) {
                    texto(c, p, precio, W - M, y, 30, GRIS, false, Paint.Align.RIGHT, 260);
                }
            }
            y += 26;
        }
        y = separador(c, f, y + 14);

        y += 70;
        texto(c, p, d.totalEtiqueta, M, y, 36, TEXTO, true, Paint.Align.LEFT, ancho - 360);
        texto(c, p, Formato.soles(d.total), W - M, y + 6, 64, d.colorTotal, true, Paint.Align.RIGHT, 360);
        if (d.nota != null) {
            y += 56;
            texto(c, p, d.nota, M, y, 28, GRIS, false, Paint.Align.LEFT, ancho);
        }

        if (d.mostrarYape) {
            y += 56;
            boolean conQr = d.qr != null;
            float alto = conQr ? 400 : 240;
            if (c != null) {
                f.setColor(YAPE);
                c.drawRoundRect(new RectF(M, y, W - M, y + alto), 40, 40, f);
            }
            if (conQr) {
                // QR a la derecha sobre fondo blanco, datos a la izquierda
                float lado = 330, qx = W - M - 35 - lado, qy = y + 35;
                if (c != null) {
                    f.setColor(BLANCO);
                    c.drawRoundRect(new RectF(qx, qy, qx + lado, qy + lado), 24, 24, f);
                    float esc = Math.min((lado - 24) / d.qr.getWidth(), (lado - 24) / d.qr.getHeight());
                    float bw = d.qr.getWidth() * esc, bh = d.qr.getHeight() * esc;
                    RectF destino = new RectF(qx + (lado - bw) / 2, qy + (lado - bh) / 2,
                            qx + (lado + bw) / 2, qy + (lado + bh) / 2);
                    c.drawBitmap(d.qr, null, destino, new Paint(Paint.FILTER_BITMAP_FLAG));
                }
                float tx = M + 40, max = qx - tx - 20;
                texto(c, p, "Paga con Yape", tx, y + 90, 34, 0xFFE9D5F2, true, Paint.Align.LEFT, max);
                texto(c, p, d.yape, tx, y + 180, 58, BLANCO, true, Paint.Align.LEFT, max);
                texto(c, p, "A nombre de", tx, y + 245, 28, 0xFFE9D5F2, false, Paint.Align.LEFT, max);
                texto(c, p, d.titular, tx, y + 292, 32, BLANCO, true, Paint.Align.LEFT, max);
                texto(c, p, "Escanea el QR →", tx, y + 355, 28, 0xFFE9D5F2, false, Paint.Align.LEFT, max);
            } else {
                texto(c, p, "Paga con Yape", W / 2f, y + 64, 34, 0xFFE9D5F2, true, Paint.Align.CENTER, ancho);
                texto(c, p, d.yape, W / 2f, y + 148, 70, BLANCO, true, Paint.Align.CENTER, ancho);
                texto(c, p, "A nombre de " + d.titular, W / 2f, y + 205, 32, BLANCO, false, Paint.Align.CENTER, ancho - 40);
            }
            y += alto;
        }

        y += 90;
        texto(c, p, "¡Gracias por su preferencia!", W / 2f, y, 38, VERDE, true, Paint.Align.CENTER, ancho);
        y += 46;
        texto(c, p, "Generado con FiadoFácil", W / 2f, y, 24, GRIS, false, Paint.Align.CENTER, ancho);
        return y + 64;
    }

    private static float separador(Canvas c, Paint f, float y) {
        if (c != null) {
            Paint linea = new Paint(Paint.ANTI_ALIAS_FLAG);
            linea.setColor(LINEA);
            linea.setStrokeWidth(4);
            linea.setPathEffect(new DashPathEffect(new float[]{18, 14}, 0));
            c.drawLine(M, y, W - M, y, linea);
        }
        return y;
    }

    private static void texto(Canvas c, TextPaint p, String t, float x, float y, float tam, int color,
                              boolean negrita, Paint.Align alineacion, float maximo) {
        if (c == null || t == null) return;
        p.setTextSize(tam);
        p.setColor(color);
        p.setTypeface(negrita ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        p.setTextAlign(alineacion);
        CharSequence s = TextUtils.ellipsize(t, p, maximo, TextUtils.TruncateAt.END);
        c.drawText(s, 0, s.length(), x, y, p);
    }
}
