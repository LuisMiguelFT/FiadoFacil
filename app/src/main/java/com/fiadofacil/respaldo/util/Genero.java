package com.fiadofacil.respaldo.util;

import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.view.View;
import android.widget.ImageView;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.RoundedBitmapDrawable;
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory;

import com.fiadofacil.respaldo.R;
import com.fiadofacil.respaldo.data.model.Cliente;

/** Ícono de varón o mujer para identificar rápido a cada cliente. */
public final class Genero {

    public static final String VARON = "M";
    public static final String MUJER = "F";

    private Genero() {
    }

    public static void pintar(View fondo, ImageView icono, String genero) {
        int imagen, color, colorFondo;
        if (MUJER.equals(genero)) {
            imagen = R.drawable.ic_mujer;
            color = R.color.rosa;
            colorFondo = R.color.rosa_claro;
        } else if (VARON.equals(genero)) {
            imagen = R.drawable.ic_varon;
            color = R.color.azul;
            colorFondo = R.color.azul_claro;
        } else {
            imagen = R.drawable.ic_persona;
            color = R.color.texto_sec;
            colorFondo = R.color.gris_claro;
        }
        icono.setImageResource(imagen);
        icono.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(icono.getContext(), color)));
        fondo.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(fondo.getContext(), colorFondo)));
    }

    /** Avatar del cliente: su foto de perfil si tiene, o el ícono de varón/mujer. */
    public static void pintarAvatar(View avatar, Cliente c) {
        pintarAvatar(avatar, c.foto, c.genero);
    }

    public static void pintarAvatar(View avatar, String foto, String genero) {
        ImageView icono = avatar.findViewById(R.id.ivGenero);
        ImageView imagen = avatar.findViewById(R.id.ivFoto);
        Bitmap bmp = Fotos.cargar(foto);
        if (bmp != null) {
            RoundedBitmapDrawable redonda = RoundedBitmapDrawableFactory.create(avatar.getResources(), bmp);
            redonda.setCircular(true);
            imagen.setImageDrawable(redonda);
            imagen.setVisibility(View.VISIBLE);
            icono.setVisibility(View.GONE);
        } else {
            imagen.setVisibility(View.GONE);
            icono.setVisibility(View.VISIBLE);
        }
        pintar(avatar, icono, genero);
    }
}
