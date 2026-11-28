package com.fiadofacil.respaldo.ui.resumen;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.fiadofacil.respaldo.R;
import com.fiadofacil.respaldo.data.model.Movimiento;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Gráfico de barras dibujado a mano (sin librerías):
 * lo que se fió (rojo) contra lo que se cobró (verde) en las últimas 6 semanas.
 */
public class GraficoSemanas extends View {

    public static final int SEMANAS = 6;

    private final double[] fiado = new double[SEMANAS];
    private final double[] cobrado = new double[SEMANAS];
    private final String[] etiquetas = new String[SEMANAS];

    private final Paint pFiado = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pCobrado = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pTexto = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pLinea = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private float progreso = 1f;

    public GraficoSemanas(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        pFiado.setColor(ContextCompat.getColor(context, R.color.rojo));
        pCobrado.setColor(ContextCompat.getColor(context, R.color.verde));
        pTexto.setColor(ContextCompat.getColor(context, R.color.texto_sec));
        pTexto.setTextAlign(Paint.Align.CENTER);
        pTexto.setTextSize(dp(11));
        pLinea.setColor(ContextCompat.getColor(context, R.color.gris_claro));
        pLinea.setStrokeWidth(dp(1));
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    /** Suma los movimientos por semana (la última columna es la semana actual). */
    public void setMovimientos(List<Movimiento> movimientos) {
        Calendar inicio = Calendar.getInstance();
        inicio.set(Calendar.HOUR_OF_DAY, 0);
        inicio.set(Calendar.MINUTE, 0);
        inicio.set(Calendar.SECOND, 0);
        inicio.set(Calendar.MILLISECOND, 0);
        inicio.setFirstDayOfWeek(Calendar.MONDAY);
        inicio.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        if (inicio.getTimeInMillis() > System.currentTimeMillis()) inicio.add(Calendar.WEEK_OF_YEAR, -1);
        inicio.add(Calendar.WEEK_OF_YEAR, -(SEMANAS - 1));

        long[] limites = new long[SEMANAS + 1];
        SimpleDateFormat f = new SimpleDateFormat("dd/MM", Locale.US);
        for (int i = 0; i <= SEMANAS; i++) {
            limites[i] = inicio.getTimeInMillis();
            if (i < SEMANAS) etiquetas[i] = i == SEMANAS - 1 ? "Esta sem." : f.format(new Date(limites[i]));
            inicio.add(Calendar.WEEK_OF_YEAR, 1);
        }
        for (int i = 0; i < SEMANAS; i++) {
            fiado[i] = 0;
            cobrado[i] = 0;
        }
        if (movimientos != null) {
            for (Movimiento m : movimientos) {
                if (m.anulado || m.fecha < limites[0]) continue;
                for (int i = 0; i < SEMANAS; i++) {
                    if (m.fecha >= limites[i] && m.fecha < limites[i + 1]) {
                        if (m.esDeuda()) fiado[i] += m.monto;
                        else cobrado[i] += m.monto;
                        break;
                    }
                }
            }
        }
        // Las barras crecen desde abajo
        android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(0f, 1f);
        a.setDuration(800);
        a.setInterpolator(new android.view.animation.DecelerateInterpolator());
        a.addUpdateListener(x -> {
            progreso = (float) x.getAnimatedValue();
            invalidate();
        });
        a.start();
    }

    public double totalFiado() {
        double s = 0;
        for (double v : fiado) s += v;
        return s;
    }

    public double totalCobrado() {
        double s = 0;
        for (double v : cobrado) s += v;
        return s;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth(), h = getHeight();
        float abajo = h - dp(22);
        float arriba = dp(16);
        double max = 1;
        for (int i = 0; i < SEMANAS; i++) max = Math.max(max, Math.max(fiado[i], cobrado[i]));

        canvas.drawLine(0, abajo, w, abajo, pLinea);
        canvas.drawLine(0, arriba, w, arriba, pLinea);
        canvas.drawLine(0, (arriba + abajo) / 2, w, (arriba + abajo) / 2, pLinea);

        float col = w / SEMANAS;
        float barra = Math.min(dp(16), col / 3.2f);
        float radio = dp(4);
        for (int i = 0; i < SEMANAS; i++) {
            float centro = col * i + col / 2;
            float hf = (float) (fiado[i] / max * (abajo - arriba)) * progreso;
            float hc = (float) (cobrado[i] / max * (abajo - arriba)) * progreso;
            rect.set(centro - barra - dp(1), abajo - hf, centro - dp(1), abajo);
            if (hf > 0) canvas.drawRoundRect(rect, radio, radio, pFiado);
            rect.set(centro + dp(1), abajo - hc, centro + barra + dp(1), abajo);
            if (hc > 0) canvas.drawRoundRect(rect, radio, radio, pCobrado);
            canvas.drawText(etiquetas[i] == null ? "" : etiquetas[i], centro, h - dp(6), pTexto);
        }
        pTexto.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(String.format(Locale.US, "S/ %.0f", max), 0, arriba - dp(4), pTexto);
        pTexto.setTextAlign(Paint.Align.CENTER);
    }
}
