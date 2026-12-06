package com.fiadofacil.respaldo.data.repository;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import com.fiadofacil.respaldo.data.local.AppDatabase;
import com.fiadofacil.respaldo.data.model.Cliente;
import com.fiadofacil.respaldo.data.model.Movimiento;
import com.fiadofacil.respaldo.util.Formato;
import com.fiadofacil.respaldo.util.Hilos;
import com.fiadofacil.respaldo.util.Red;
import com.fiadofacil.respaldo.util.RepoCallback;
import com.fiadofacil.respaldo.util.Resultado;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.Source;
import com.google.firebase.firestore.WriteBatch;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

/**
 * Respaldo y restauración de datos:
 * - En la nube: Cloud Firestore (usuarios/{uid}/clientes y usuarios/{uid}/movimientos).
 * - En archivo: copia JSON que el bodeguero guarda donde quiera (funciona sin Firebase ni internet).
 */
public class RespaldoRepository {

    private static final int MAX_OPERACIONES = 450;
    private static final String PREFS = "respaldo";
    /** Marca interna de las copias (no se cambia para poder abrir respaldos antiguos). */
    private static final String APP = "MiFiadoFacil";

    /** Estructura del archivo de copia de seguridad. */
    static class Copia {
        String app = APP;
        int version = 2;
        long fecha;
        List<Cliente> clientes;
        List<Movimiento> movimientos;
    }
    private final Context context;
    private final AppDatabase db;

    public RespaldoRepository(Context context) {
        this.context = context.getApplicationContext();
        this.db = AppDatabase.get(context);
    }

    private String verificar() {
        if (!AuthRepository.firebaseDisponible(context)) {
            return "Firebase no está configurado. Agrega google-services.json (ver LEEME.md).";
        }
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            return "Inicia sesión con tu cuenta de Firebase para usar el respaldo.";
        }
        if (!Red.hayConexion(context)) {
            return "No hay internet. Tus datos siguen seguros en el celular.";
        }
        return null;
    }

    private DocumentReference documentoUsuario() {
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        return FirebaseFirestore.getInstance().collection("usuarios").document(u.getUid());
    }

    /** Respaldo manual (botón «Respaldar»): corre en segundo plano y avisa el resultado. */
    public void respaldar(RepoCallback<String> cb) {
        String error = verificar();
        if (error != null) {
            cb.alTerminar(Resultado.fallo(error));
            return;
        }
        Hilos.fondo(() -> {
            Resultado<String> r;
            try {
                r = Resultado.exito(respaldarAhora("nube"));
            } catch (Exception e) {
                Throwable causa = e instanceof ExecutionException && e.getCause() != null ? e.getCause() : e;
                r = Resultado.fallo("No se pudo respaldar: " + causa.getMessage());
            }
            Resultado<String> fin = r;
            Hilos.principal(() -> cb.alTerminar(fin));
        });
    }

    /**
     * Respaldo inteligente: sube a la nube solo los clientes y movimientos nuevos o que cambiaron
     * desde el último respaldo (cada uno guarda una «huella» de cómo se subió).
     * Así cada respaldo gasta pocas escrituras aunque la bodega tenga años de datos.
     * Se usa en el botón y en el respaldo automático. Debe llamarse en un hilo de fondo.
     *
     * @param tipo "nube" (manual) o "auto" (automático)
     * @return mensaje para mostrar
     */
    public String respaldarAhora(String tipo) throws Exception {
        String error = verificar();
        if (error != null) throw new IllegalStateException(error);
        FirebaseFirestore fs = FirebaseFirestore.getInstance();
        DocumentReference usuario = documentoUsuario();
        SharedPreferences huellas = huellas();

        // Si en la nube no hay nada (primera vez o se borró desde la consola), se sube todo
        DocumentSnapshot info = Tasks.await(usuario.get(Source.SERVER), 60, TimeUnit.SECONDS);
        if (!info.exists()) huellas.edit().clear().commit();

        List<Cliente> clientes = db.clienteDao().listarTodos();
        List<Movimiento> movimientos = db.movimientoDao().listarTodos();
        Map<String, String> nuevas = new HashMap<>();
        List<Task<Void>> tareas = new ArrayList<>();
        WriteBatch lote = fs.batch();
        int operaciones = 0;

        for (Cliente c : clientes) {
            Map<String, Object> datos = c.aMapa();
            String clave = "c" + c.id, huella = huella(datos);
            if (huella.equals(huellas.getString(clave, null))) continue;
            lote.set(usuario.collection("clientes").document(String.valueOf(c.id)), datos);
            nuevas.put(clave, huella);
            if (++operaciones == MAX_OPERACIONES) {
                tareas.add(lote.commit());
                lote = fs.batch();
                operaciones = 0;
            }
        }
        for (Movimiento m : movimientos) {
            Map<String, Object> datos = m.aMapa();
            String clave = "m" + m.id, huella = huella(datos);
            if (huella.equals(huellas.getString(clave, null))) continue;
            lote.set(usuario.collection("movimientos").document(String.valueOf(m.id)), datos);
            nuevas.put(clave, huella);
            if (++operaciones == MAX_OPERACIONES) {
                tareas.add(lote.commit());
                lote = fs.batch();
                operaciones = 0;
            }
        }
        Map<String, Object> resumen = new HashMap<>();
        resumen.put("ultimoRespaldo", FieldValue.serverTimestamp());
        resumen.put("tipo", tipo);
        resumen.put("clientes", clientes.size());
        resumen.put("movimientos", movimientos.size());
        lote.set(usuario, resumen, SetOptions.merge());
        tareas.add(lote.commit());
        Tasks.await(Tasks.whenAll(tareas), 3, TimeUnit.MINUTES);

        SharedPreferences.Editor e = huellas.edit();
        for (Map.Entry<String, String> h : nuevas.entrySet()) e.putString(h.getKey(), h.getValue());
        e.apply();
        marcar(tipo);

        if (nuevas.isEmpty()) {
            return "Todo ya estaba respaldado ✅ (" + clientes.size() + " clientes y "
                    + movimientos.size() + " movimientos).";
        }
        return "Respaldo listo ✅ Se subieron " + nuevas.size() + (nuevas.size() == 1 ? " cambio" : " cambios")
                + " (en total: " + clientes.size() + " clientes y " + movimientos.size() + " movimientos).";
    }

    /** Huella de un registro: si cambia algún dato, cambia la huella. */
    private static String huella(Map<String, Object> datos) {
        String texto = new TreeMap<>(datos).toString();
        return Integer.toHexString(texto.hashCode()) + ":" + texto.length();
    }

    /** Huellas de lo ya subido, separadas por cuenta (por si se cambia de usuario). */
    private SharedPreferences huellas() {
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        String uid = u == null ? "sin_usuario" : u.getUid();
        return context.getSharedPreferences("huellas_" + uid, Context.MODE_PRIVATE);
    }

    /** Después de restaurar, lo del celular es igual a la nube: no hay que volver a subirlo. */
    private void recordarComoSubido(List<Cliente> clientes, List<Movimiento> movimientos) {
        SharedPreferences.Editor e = huellas().edit().clear();
        for (Cliente c : clientes) e.putString("c" + c.id, huella(c.aMapa()));
        for (Movimiento m : movimientos) e.putString("m" + m.id, huella(m.aMapa()));
        e.apply();
    }

    public void restaurar(RepoCallback<String> cb) {
        String error = verificar();
        if (error != null) {
            cb.alTerminar(Resultado.fallo(error));
            return;
        }
        DocumentReference usuario = documentoUsuario();
        Task<QuerySnapshot> tClientes = usuario.collection("clientes").get(Source.SERVER);
        Task<QuerySnapshot> tMovimientos = usuario.collection("movimientos").get(Source.SERVER);

        Tasks.<Object>whenAllSuccess(tClientes, tMovimientos)
                .addOnSuccessListener(lista -> {
                    QuerySnapshot qc = (QuerySnapshot) lista.get(0);
                    QuerySnapshot qm = (QuerySnapshot) lista.get(1);
                    if (qc.isEmpty()) {
                        cb.alTerminar(Resultado.fallo("No hay ningún respaldo en la nube para esta cuenta."));
                        return;
                    }
                    List<Cliente> clientes = new ArrayList<>();
                    for (DocumentSnapshot d : qc.getDocuments()) {
                        if (d.getData() != null) clientes.add(Cliente.desdeMapa(d.getData()));
                    }
                    List<Movimiento> movimientos = new ArrayList<>();
                    for (DocumentSnapshot d : qm.getDocuments()) {
                        if (d.getData() != null) movimientos.add(Movimiento.desdeMapa(d.getData()));
                    }
                    Hilos.fondo(() -> {
                        Resultado<String> r;
                        try {
                            reemplazar(clientes, movimientos);
                            recordarComoSubido(clientes, movimientos);
                            r = Resultado.exito("Se restauraron " + clientes.size() + " clientes y "
                                    + movimientos.size() + " movimientos.");
                        } catch (Exception e) {
                            r = Resultado.fallo("El respaldo tiene datos inválidos y no se restauró: " + e.getMessage());
                        }
                        Resultado<String> fin = r;
                        Hilos.principal(() -> cb.alTerminar(fin));
                    });
                })
                .addOnFailureListener(e -> cb.alTerminar(Resultado.fallo("No se pudo restaurar: " + e.getMessage())));
    }

    // ---------------------------------------------------------------- copia en archivo

    public void exportarArchivo(Uri destino, RepoCallback<String> cb) {
        Hilos.fondo(() -> {
            Resultado<String> r;
            try (OutputStream os = context.getContentResolver().openOutputStream(destino, "wt")) {
                if (os == null) throw new IOException("No se pudo abrir el archivo.");
                Copia copia = new Copia();
                copia.fecha = System.currentTimeMillis();
                copia.clientes = db.clienteDao().listarTodos();
                copia.movimientos = db.movimientoDao().listarTodos();
                Gson gson = new GsonBuilder().setPrettyPrinting().create();
                os.write(gson.toJson(copia).getBytes(StandardCharsets.UTF_8));
                marcar("archivo");
                r = Resultado.exito("Copia guardada: " + copia.clientes.size() + " clientes y "
                        + copia.movimientos.size() + " movimientos.");
            } catch (Exception e) {
                r = Resultado.fallo("No se pudo guardar la copia: " + e.getMessage());
            }
            Resultado<String> fin = r;
            Hilos.principal(() -> cb.alTerminar(fin));
        });
    }

    public void importarArchivo(Uri origen, RepoCallback<String> cb) {
        Hilos.fondo(() -> {
            Resultado<String> r;
            try (InputStream is = context.getContentResolver().openInputStream(origen)) {
                if (is == null) throw new IOException("No se pudo abrir el archivo.");
                Reader lector = new InputStreamReader(is, StandardCharsets.UTF_8);
                Copia copia = new Gson().fromJson(lector, Copia.class);
                if (copia == null || !APP.equals(copia.app) || copia.clientes == null) {
                    r = Resultado.fallo("El archivo no es una copia de FiadoFácil.");
                } else {
                    List<Movimiento> movimientos = copia.movimientos == null ? new ArrayList<>() : copia.movimientos;
                    for (Cliente c : copia.clientes) if (c.nombre == null) c.nombre = "";
                    for (Movimiento m : movimientos) if (m.tipo == null) m.tipo = Movimiento.DEUDA;
                    reemplazar(copia.clientes, movimientos);
                    r = Resultado.exito("Se restauraron " + copia.clientes.size() + " clientes y "
                            + movimientos.size() + " movimientos de la copia del " + Formato.fecha(copia.fecha) + ".");
                }
            } catch (JsonParseException e) {
                r = Resultado.fallo("El archivo está dañado o no es una copia válida.");
            } catch (Exception e) {
                r = Resultado.fallo("No se pudo restaurar la copia: " + e.getMessage());
            }
            Resultado<String> fin = r;
            Hilos.principal(() -> cb.alTerminar(fin));
        });
    }

    // ---------------------------------------------------------------- utilidades

    private void reemplazar(List<Cliente> clientes, List<Movimiento> movimientos) {
        List<Cliente> limpios = limpiarClientes(clientes, movimientos);
        db.runInTransaction(() -> {
            db.movimientoDao().borrarTodo();
            db.clienteDao().borrarTodo();
            db.clienteDao().insertarTodos(limpios);
            db.movimientoDao().insertarTodos(movimientos);
        });
    }

    /**
     * Arregla respaldos con datos cruzados (por reinstalar la app o cambiar de cuenta):
     * - Dos clientes con el mismo celular: el segundo se queda sin celular (el celular es único).
     * - Movimientos de un cliente que no está en el respaldo: se crea un "Cliente recuperado"
     *   para no perder esas deudas ni pagos.
     */
    private static List<Cliente> limpiarClientes(List<Cliente> clientes, List<Movimiento> movimientos) {
        List<Cliente> lista = new ArrayList<>(clientes);
        java.util.Collections.sort(lista, (a, b) -> Long.compare(a.id, b.id));
        java.util.Set<String> celulares = new java.util.HashSet<>();
        java.util.Set<Long> ids = new java.util.HashSet<>();
        for (Cliente c : lista) {
            if (c.nombre == null) c.nombre = "";
            if (c.celular != null && c.celular.trim().isEmpty()) c.celular = null;
            if (c.celular != null && !celulares.add(c.celular)) c.celular = null;
            ids.add(c.id);
        }
        for (Movimiento m : movimientos) {
            if (m.tipo == null) m.tipo = Movimiento.DEUDA;
            if (!ids.contains(m.clienteId)) {
                Cliente nuevo = new Cliente();
                nuevo.id = m.clienteId;
                nuevo.nombre = "Cliente recuperado " + m.clienteId;
                lista.add(nuevo);
                ids.add(m.clienteId);
            }
        }
        return lista;
    }

    private void marcarYResponder(RepoCallback<String> cb, String tipo, String mensaje) {
        marcar(tipo);
        cb.alTerminar(Resultado.exito(mensaje));
    }

    private void marcar(String tipo) {
        prefs().edit().putLong("fecha", System.currentTimeMillis()).putString("tipo", tipo).apply();
    }

    /** Texto con la fecha del último respaldo, o null si nunca se hizo. */
    public String ultimoRespaldo() {
        long fecha = prefs().getLong("fecha", 0);
        if (fecha == 0) return null;
        String cuando = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(new Date(fecha));
        String tipo = prefs().getString("tipo", "");
        return cuando + ("auto".equals(tipo) ? " (automático, en la nube)"
                : "nube".equals(tipo) ? " (en la nube)" : " (en archivo)");
    }

    private SharedPreferences prefs() {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
