package com.fiadofacil.respaldo.data.remote;

import com.google.gson.annotations.SerializedName;

/** Producto del JSON: { "code": "7750...", "product_name": "Leche Gloria", "brands": "Gloria" } */
public class ProductoDto {

    @SerializedName("code")
    private String codigo;

    @SerializedName("product_name")
    private String nombre;

    @SerializedName("brands")
    private String marcas;

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public String getMarcas() {
        return marcas;
    }
}
