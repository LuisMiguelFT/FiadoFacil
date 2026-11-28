package com.fiadofacil.respaldo.ui.productos;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.fiadofacil.respaldo.R;
import com.fiadofacil.respaldo.data.model.Producto;
import com.fiadofacil.respaldo.data.repository.ProductoRepository;
import com.fiadofacil.respaldo.util.Categoria;
import com.fiadofacil.respaldo.util.Formato;

import java.util.ArrayList;
import java.util.List;

public class ProductosAdapter extends RecyclerView.Adapter<ProductosAdapter.VH> {

    public interface AlTocar {
        void tocar(Producto p);
    }

    private final List<Producto> datos = new ArrayList<>();
    private final AlTocar listener;

    public ProductosAdapter(AlTocar listener) {
        this.listener = listener;
    }

    @SuppressLint("NotifyDataSetChanged")
    public void setDatos(List<Producto> nuevos) {
        datos.clear();
        if (nuevos != null) datos.addAll(nuevos);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_producto, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Producto p = datos.get(position);
        boolean internet = ProductoRepository.esDeInternet(p);
        h.tvNombre.setText(p.nombre);
        Categoria.pintar(h.ivProducto, p);
        h.tvOrigen.setText(internet ? "De internet (API) · toca para ponerle precio" : Categoria.de(p).nombre);
        h.tvOrigen.setTextColor(ContextCompat.getColor(h.itemView.getContext(),
                internet ? R.color.azul : R.color.texto_sec));
        h.tvPrecio.setText(p.precio > 0 ? Formato.soles(p.precio) : "Sin precio");
        h.tvPrecio.setTextColor(ContextCompat.getColor(h.itemView.getContext(),
                p.precio > 0 ? R.color.titulo : R.color.texto_sec));
        h.itemView.setOnClickListener(v -> listener.tocar(p));
    }

    @Override
    public int getItemCount() {
        return datos.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView tvNombre, tvOrigen, tvPrecio;
        final ImageView ivProducto;

        VH(View v) {
            super(v);
            ivProducto = v.findViewById(R.id.ivProducto);
            tvNombre = v.findViewById(R.id.tvNombre);
            tvOrigen = v.findViewById(R.id.tvOrigen);
            tvPrecio = v.findViewById(R.id.tvPrecio);
        }
    }
}
