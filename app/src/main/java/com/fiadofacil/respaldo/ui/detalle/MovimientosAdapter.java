package com.fiadofacil.respaldo.ui.detalle;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.fiadofacil.respaldo.R;
import com.fiadofacil.respaldo.data.model.Movimiento;
import com.fiadofacil.respaldo.util.Formato;
import com.fiadofacil.respaldo.util.MensajesWhatsApp;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

public class MovimientosAdapter extends RecyclerView.Adapter<MovimientosAdapter.VH> {

    public interface AlMantener {
        void mantener(Movimiento m);
    }

    private final List<Movimiento> datos = new ArrayList<>();
    private final AlMantener listener;

    public MovimientosAdapter(AlMantener listener) {
        this.listener = listener;
    }

    @SuppressLint("NotifyDataSetChanged")
    public void setDatos(List<Movimiento> nuevos) {
        datos.clear();
        if (nuevos != null) datos.addAll(nuevos);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_movimiento, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Movimiento m = datos.get(position);
        Context ctx = h.itemView.getContext();
        boolean deuda = m.esDeuda();
        int colorBase = m.esMora() ? R.color.naranja : deuda ? R.color.rojo : R.color.verde;
        int fondoBase = m.esMora() ? R.color.fondo_naranja : deuda ? R.color.fondo_rojo : R.color.fondo_verde;
        int color = ContextCompat.getColor(ctx, m.anulado ? R.color.texto_sec : colorBase);
        int fondo = ContextCompat.getColor(ctx, m.anulado ? R.color.gris_claro : fondoBase);

        h.card.setCardBackgroundColor(fondo);
        String nombreTipo = m.esMora() ? "Mora" : deuda ? "Deuda" : "Pago";
        h.tvTipo.setText(nombreTipo + (m.anulado ? " (anulado)" : ""));
        h.tvTipo.setTextColor(color);
        String detalle = Formato.fecha(m.fecha);
        if (m.descripcion != null && !m.descripcion.isEmpty()) {
            detalle += "  ·  " + (m.esMora() ? m.descripcion.trim() : MensajesWhatsApp.resumenProductos(m));
        }
        h.tvDetalle.setText(detalle);
        h.tvMonto.setText((deuda ? "+ " : "− ") + Formato.soles(m.monto));
        h.tvMonto.setTextColor(color);
        int flags = h.tvMonto.getPaintFlags();
        h.tvMonto.setPaintFlags(m.anulado ? flags | Paint.STRIKE_THRU_TEXT_FLAG : flags & ~Paint.STRIKE_THRU_TEXT_FLAG);
        h.itemView.setOnLongClickListener(v -> {
            if (!m.anulado) listener.mantener(m);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return datos.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final TextView tvTipo, tvDetalle, tvMonto;

        VH(View v) {
            super(v);
            card = (MaterialCardView) v;
            tvTipo = v.findViewById(R.id.tvTipo);
            tvDetalle = v.findViewById(R.id.tvDetalle);
            tvMonto = v.findViewById(R.id.tvMonto);
        }
    }
}
