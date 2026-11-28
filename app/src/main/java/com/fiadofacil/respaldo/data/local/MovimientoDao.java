package com.fiadofacil.respaldo.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.fiadofacil.respaldo.data.model.Movimiento;

import java.util.List;

@Dao
public interface MovimientoDao {

    @Query("SELECT * FROM movimientos ORDER BY fecha DESC, id DESC")
    LiveData<List<Movimiento>> observarTodos();

    @Query("SELECT * FROM movimientos WHERE clienteId = :clienteId ORDER BY fecha DESC, id DESC")
    LiveData<List<Movimiento>> observarDeCliente(long clienteId);

    @Query("SELECT * FROM movimientos WHERE clienteId = :clienteId")
    List<Movimiento> listarDeCliente(long clienteId);

    @Query("SELECT * FROM movimientos")
    List<Movimiento> listarTodos();

    @Insert
    long insertar(Movimiento movimiento);

    @Query("UPDATE movimientos SET anulado = 1 WHERE id = :id")
    void anular(long id);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertarTodos(List<Movimiento> movimientos);

    @Query("DELETE FROM movimientos")
    void borrarTodo();
}
