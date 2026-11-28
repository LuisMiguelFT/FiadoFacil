package com.fiadofacil.respaldo.ui.clientes;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.fiadofacil.respaldo.R;
import com.fiadofacil.respaldo.data.model.ClienteConSaldo;
import com.fiadofacil.respaldo.util.Formato;
import com.fiadofacil.respaldo.util.Genero;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

public class ClientesAdapter extends RecyclerView.Adapter<ClientesAdapter.VH> {

    public interface AlTocar {
        void tocar(ClienteConSaldo cliente);
    }

    private final List<ClienteConSaldo> datos = new ArrayList<>();
    private final AlTocar listener;

    public ClientesAdapter(AlTocar listener) {
        this.listener = listener;
    }

    @SuppressLint("NotifyDataSetChanged")
    public void setDatos(List<ClienteConSaldo> nuevos) {
        datos.clear();
        if (nuevos != null) datos.addAll(nuevos);
        notifyDataSetChanged();
    }

    /** Cliente en la posición indicada (o null si ya no existe). */
    public ClienteConSaldo obtener(int pos) {
        return pos >= 0 && pos < datos.size() ? datos.get(pos) : null;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_cliente, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        ClienteConSaldo c = datos.get(position);
        Context ctx = h.itemView.getContext();
        int color = ContextCompat.getColor(ctx, c.semaforo.color);

        h.card.setCardBackgroundColor(ContextCompat.getColor(ctx, c.semaforo.fondo));
        h.card.setStrokeColor(color);
        h.tvNombre.setText(c.cliente.nombre);
        Genero.pintarAvatar(h.avatar, c.cliente);
        if (c.saldo > 0.009) {
            h.tvSaldo.setText(Formato.soles(c.saldo) + "  ·  Saldo pendiente");
            h.tvDias.setText(Formato.dias(c.diasAtraso));
            h.tvDiasLabel.setVisibility(View.VISIBLE);
        } else {
            h.tvSaldo.setText("Sin deuda");
            h.tvDias.setText("Al día");
            h.tvDiasLabel.setVisibility(View.GONE);
        }
        h.tvDias.setTextColor(color);
        h.punto.setBackgroundTintList(ColorStateList.valueOf(color));
        h.itemView.setOnClickListener(v -> listener.tocar(c));
    }

    @Override
    public int getItemCount() {
        return datos.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final TextView tvNombre, tvSaldo, tvDias, tvDiasLabel;
        final View punto, avatar;
        final ImageView ivGenero;

        VH(View v) {
            super(v);
            card = (MaterialCardView) v;
            tvNombre = v.findViewById(R.id.tvNombre);
            tvSaldo = v.findViewById(R.id.tvSaldo);
            tvDias = v.findViewById(R.id.tvDias);
            tvDiasLabel = v.findViewById(R.id.tvDiasLabel);
            punto = v.findViewById(R.id.punto);
            avatar = v.findViewById(R.id.avatar);
            ivGenero = v.findViewById(R.id.ivGenero);
        }
    }
}
