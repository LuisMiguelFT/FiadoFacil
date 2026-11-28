package com.fiadofacil.respaldo.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.fiadofacil.respaldo.data.model.Cliente;

import java.util.List;

@Dao
public interface ClienteDao {

    @Query("SELECT * FROM clientes WHERE activo = 1 ORDER BY nombre COLLATE NOCASE")
    LiveData<List<Cliente>> observarActivos();

    @Query("SELECT * FROM clientes WHERE id = :id")
    LiveData<Cliente> observarPorId(long id);

    @Query("SELECT * FROM clientes WHERE id = :id")
    Cliente buscarPorId(long id);

    @Query("SELECT * FROM clientes")
    List<Cliente> listarTodos();

    @Insert(onConflict = OnConflictStrategy.ABORT)
    long insertar(Cliente cliente);

    @Update(onConflict = OnConflictStrategy.ABORT)
    void actualizar(Cliente cliente);

    @Query("UPDATE clientes SET activo = 0 WHERE id = :id")
    void desactivar(long id);

    @Query("UPDATE clientes SET ultimoRecordatorio = :momento WHERE id = :id")
    void marcarRecordatorio(long id, long momento);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertarTodos(List<Cliente> clientes);

    @Query("DELETE FROM clientes")
    void borrarTodo();
}
