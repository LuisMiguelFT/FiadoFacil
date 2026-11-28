package com.fiadofacil.respaldo.data.remote;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

/**
 * API REST pública de Open Food Facts (https://world.openfoodfacts.org).
 * Ejemplo: GET api/v2/search?countries_tags_en=peru&fields=code,product_name,brands&page_size=100
 */
public interface FiadoApi {

    @GET("api/v2/search")
    Call<RespuestaBusqueda> buscarProductos(@Query("countries_tags_en") String pais,
                                           @Query("fields") String campos,
                                           @Query("page_size") int cantidad);
}
