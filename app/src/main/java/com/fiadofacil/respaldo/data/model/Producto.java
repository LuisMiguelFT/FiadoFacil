package com.fiadofacil.respaldo.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

/** Producto del catálogo (tabla "productos"): propio o descargado desde la API REST. */
@Entity(tableName = "productos")
public class Producto {

    @PrimaryKey
    public int id;

    @NonNull
    public String nombre = "";

    public double precio;

    /** Nombre de la categoría (Categoria.name()); null = se detecta por el nombre. */
    @Nullable
    public String categoria;

    /** Ruta de la foto del producto guardada en el celular (opcional). */
    @Nullable
    public String imagen;

    public Producto() {
    }

    @Ignore
    public Producto(int id, @NonNull String nombre, double precio) {
        this.id = id;
        this.nombre = nombre;
        this.precio = precio;
    }
}
