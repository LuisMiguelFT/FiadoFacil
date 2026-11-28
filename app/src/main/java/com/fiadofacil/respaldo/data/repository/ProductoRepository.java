package com.fiadofacil.respaldo.data.repository;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import com.fiadofacil.respaldo.data.local.AppDatabase;
import com.fiadofacil.respaldo.data.model.Producto;
import com.fiadofacil.respaldo.data.remote.ProductoDto;
import com.fiadofacil.respaldo.data.remote.RespuestaBusqueda;
import com.fiadofacil.respaldo.data.remote.RetrofitClient;
import com.fiadofacil.respaldo.util.Fotos;
import com.fiadofacil.respaldo.util.Hilos;
import com.fiadofacil.respaldo.util.Red;
import com.fiadofacil.respaldo.util.RepoCallback;
import com.fiadofacil.respaldo.util.Resultado;
import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Catálogo de productos: se descarga de la API REST de Open Food Facts (Retrofit + JSON)
 * filtrando productos vendidos en Perú, y se guarda en Room para usarlo sin conexión.
 */
public class ProductoRepository {

    private static final String TAG = "FiadoAPI";
    private static final int ID_INICIAL_API = 1000;
    private static final int CANTIDAD = 100;

    private final Context context;
    private final AppDatabase db;

    public ProductoRepository(Context context) {
        this.context = context.getApplicationContext();
        this.db = AppDatabase.get(context);
    }

    public LiveData<List<Producto>> observar() {
        return db.productoDao().observarTodos();
    }

    public void actualizarDesdeApi(RepoCallback<Integer> cb) {
        if (!Red.hayConexion(context)) {
            cb.alTerminar(Resultado.fallo("Sin conexión: se usará el último catálogo guardado."));
            return;
        }
        RetrofitClient.getApi()
                .buscarProductos("peru", "code,product_name,brands", CANTIDAD)
                .enqueue(new Callback<RespuestaBusqueda>() {
                    @Override
                    public void onResponse(@NonNull Call<RespuestaBusqueda> call,
                                           @NonNull Response<RespuestaBusqueda> respuesta) {
                        RespuestaBusqueda cuerpo = respuesta.body();
                        if (!respuesta.isSuccessful() || cuerpo == null || cuerpo.getProducts() == null) {
                            Log.w(TAG, "Respuesta HTTP " + respuesta.code());
                            cb.alTerminar(Resultado.fallo("El servidor respondió con error " + respuesta.code()
                                    + ". Se mantiene el catálogo guardado."));
                            return;
                        }
                        Log.d(TAG, "JSON recibido (" + cuerpo.getCount() + " productos en Perú): "
                                + new Gson().toJson(cuerpo));
                        guardar(cuerpo.getProducts(), cb);
                    }

                    @Override
                    public void onFailure(@NonNull Call<RespuestaBusqueda> call, @NonNull Throwable t) {
                        Log.e(TAG, "Fallo de red", t);
                        cb.alTerminar(Resultado.fallo("No se pudo conectar con la API. Se mantiene el catálogo guardado."));
                    }
                });
    }

    private void guardar(List<ProductoDto> recibidos, RepoCallback<Integer> cb) {
        Hilos.fondo(() -> {
            Resultado<Integer> r;
            try {
                // Nombres de los productos locales (con precio) para no duplicarlos
                Set<String> existentes = new HashSet<>();
                for (Producto p : db.productoDao().listarTodos()) {
                    if (p.id < ID_INICIAL_API) existentes.add(clave(p.nombre));
                }
                List<Producto> nuevos = new ArrayList<>();
                int id = ID_INICIAL_API;
                for (ProductoDto dto : recibidos) {
                    String nombre = armarNombre(dto);
                    if (nombre == null || !existentes.add(clave(nombre))) continue;
                    nuevos.add(new Producto(id++, nombre, 0));
                }
                db.runInTransaction(() -> {
                    db.productoDao().borrarDeApi();
                    db.productoDao().insertarTodos(nuevos);
                });
                r = Resultado.exito(nuevos.size());
            } catch (Exception e) {
                r = Resultado.fallo("No se pudo guardar el catálogo: " + e.getMessage());
            }
            Resultado<Integer> fin = r;
            Hilos.principal(() -> cb.alTerminar(fin));
        });
    }

    /** "Leche evaporada" + marca "Gloria" → "Leche evaporada Gloria". */
    private static String armarNombre(ProductoDto dto) {
        String nombre = dto.getNombre() == null ? "" : dto.getNombre().trim().replaceAll("\\s+", " ");
        if (nombre.length() < 3) return null;
        String marca = dto.getMarcas() == null ? "" : dto.getMarcas().split(",")[0].trim();
        if (!marca.isEmpty() && !nombre.toLowerCase(Locale.ROOT).contains(marca.toLowerCase(Locale.ROOT))) {
            nombre = nombre + " " + marca;
        }
        if (nombre.length() > 45) nombre = nombre.substring(0, 45).trim();
        return Character.toUpperCase(nombre.charAt(0)) + nombre.substring(1);
    }

    private static String clave(String s) {
        return s.toLowerCase(Locale.ROOT).trim();
    }

    // ---------------------------------------------------------------- Mis productos (CRUD local)

    /**
     * Guarda un producto propio con su precio. Si venía de internet (id >= 1000),
     * pasa a ser propio para que no se borre en la próxima importación.
     */
    public void guardar(Producto p, RepoCallback<Void> cb) {
        String nombre = p.nombre == null ? "" : p.nombre.trim();
        if (nombre.length() < 2) {
            cb.alTerminar(Resultado.fallo("Escribe el nombre del producto."));
            return;
        }
        if (p.precio < 0 || p.precio > 5000) {
            cb.alTerminar(Resultado.fallo("Revisa el precio."));
            return;
        }
        Hilos.fondo(() -> {
            Resultado<Void> r;
            try {
                int idActual = p.id;
                boolean esPropio = idActual > 0 && idActual < ID_INICIAL_API;
                if (db.productoDao().contarConNombre(nombre, esPropio ? idActual : -1) > 0) {
                    r = Resultado.fallo("Ya tienes un producto con ese nombre.");
                } else {
                    db.runInTransaction(() -> {
                        Producto nuevo = new Producto(esPropio ? idActual : db.productoDao().siguienteIdLocal(),
                                nombre, Math.round(p.precio * 100) / 100.0);
                        nuevo.categoria = p.categoria;
                        nuevo.imagen = p.imagen;
                        if (idActual >= ID_INICIAL_API) db.productoDao().eliminar(idActual);
                        db.productoDao().insertar(nuevo);
                    });
                    r = Resultado.exito(null);
                }
            } catch (Exception e) {
                r = Resultado.fallo("No se pudo guardar el producto.");
            }
            Resultado<Void> fin = r;
            Hilos.principal(() -> cb.alTerminar(fin));
        });
    }

    public void eliminar(Producto p, RepoCallback<Void> cb) {
        Hilos.fondo(() -> {
            db.productoDao().eliminar(p.id);
            Fotos.borrar(p.imagen);
            Hilos.principal(() -> cb.alTerminar(Resultado.exito(null)));
        });
    }

    public static boolean esDeInternet(Producto p) {
        return p.id >= ID_INICIAL_API;
    }
}
