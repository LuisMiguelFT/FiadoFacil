package com.fiadofacil.respaldo.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.fiadofacil.respaldo.data.model.Producto;

import java.util.List;

@Dao
public interface ProductoDao {

    @Query("SELECT * FROM productos ORDER BY nombre")
    LiveData<List<Producto>> observarTodos();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertarTodos(List<Producto> productos);

    @Query("SELECT * FROM productos")
    List<Producto> listarTodos();

    /** Siguiente id libre para productos propios (1 a 999). */
    @Query("SELECT COALESCE(MAX(id), 0) + 1 FROM productos WHERE id < 1000")
    int siguienteIdLocal();

    @Query("SELECT COUNT(*) FROM productos WHERE id < 1000 AND LOWER(nombre) = LOWER(:nombre) AND id != :excepto")
    int contarConNombre(String nombre, int excepto);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertar(Producto producto);

    @Query("DELETE FROM productos WHERE id = :id")
    void eliminar(int id);

    /** Los productos descargados de la API usan id desde 1000; los locales (con precio) se conservan. */
    @Query("DELETE FROM productos WHERE id >= 1000")
    void borrarDeApi();

    @Query("DELETE FROM productos")
    void borrarTodo();
}
