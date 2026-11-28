package com.fiadofacil.respaldo.data.remote;

import java.util.List;

/** JSON de respuesta: { "count": 1234, "page": 1, "products": [ ... ] } */
public class RespuestaBusqueda {
    private int count;
    private List<ProductoDto> products;

    public int getCount() {
        return count;
    }

    public List<ProductoDto> getProducts() {
        return products;
    }
}
