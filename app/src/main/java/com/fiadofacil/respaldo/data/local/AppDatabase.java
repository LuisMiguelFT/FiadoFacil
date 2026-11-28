package com.fiadofacil.respaldo.data.local;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.fiadofacil.respaldo.data.model.Cliente;
import com.fiadofacil.respaldo.data.model.Movimiento;
import com.fiadofacil.respaldo.data.model.Producto;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Base de datos local (Room): la app funciona sin internet. */
@Database(entities = {Cliente.class, Movimiento.class, Producto.class}, version = 5, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    public abstract ClienteDao clienteDao();

    public abstract MovimientoDao movimientoDao();

    public abstract ProductoDao productoDao();

    /** Hilos de fondo para no bloquear la pantalla. */
    public static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(4);

    private static volatile AppDatabase instancia;

    /** Versión 4: catálogo ampliado de productos típicos de bodega. */
    static final Migration MIGRACION_3_4 = new Migration(3, 4) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL(CatalogoInicial.sqlInsertar());
        }
    };

    /** Versión 5: categoría y foto de cada producto. */
    static final Migration MIGRACION_4_5 = new Migration(4, 5) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE productos ADD COLUMN categoria TEXT");
            db.execSQL("ALTER TABLE productos ADD COLUMN imagen TEXT");
        }
    };

    /** Versión 2: se agrega el género del cliente. */
    static final Migration MIGRACION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE clientes ADD COLUMN genero TEXT");
        }
    };

    /** Versión 3: DNI, dirección y foto de perfil del cliente. */
    static final Migration MIGRACION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE clientes ADD COLUMN dni TEXT");
            db.execSQL("ALTER TABLE clientes ADD COLUMN direccion TEXT");
            db.execSQL("ALTER TABLE clientes ADD COLUMN foto TEXT");
        }
    };

    public static AppDatabase get(Context context) {
        if (instancia == null) {
            synchronized (AppDatabase.class) {
                if (instancia == null) {
                    instancia = Room.databaseBuilder(context.getApplicationContext(),
                                    AppDatabase.class, "mifiadofacil.db")
                            .addMigrations(MIGRACION_1_2, MIGRACION_2_3, MIGRACION_3_4, MIGRACION_4_5)
                            .addCallback(new RoomDatabase.Callback() {
                                @Override
                                public void onCreate(@NonNull SupportSQLiteDatabase db) {
                                    super.onCreate(db);
                                    // Catálogo inicial para usar sin conexión
                                    db.execSQL(CatalogoInicial.sqlInsertar());
                                }
                            })
                            .build();
                }
            }
        }
        return instancia;
    }
}
