package com.example.trabajadera.CrearPaso;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;

import com.example.trabajadera.PasarLista.Paso;
import com.example.trabajadera.R;
import com.example.trabajadera.datos.Cuadrilla;
import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.datos.EstadoGuardado;
import com.example.trabajadera.datos.Respuesta;
import com.example.trabajadera.util.Evento;

import java.util.ArrayList;
import java.util.List;

/**
 * Datos de un paso que ya está guardado y nombres de sus cuadrillas. Todo se guarda junto al pulsar
 * Guardar, menos eliminar una cuadrilla, que se confirma aparte y se hace en el momento.
 */
public class DatosPasoViewModel extends ViewModel {

    static final String PASO = "paso";
    static final String CUADRILLAS = "cuadrillas";
    /** Lo que se está cambiando, por si Android cierra la app en segundo plano. */
    private static final String BORRADOR = "borrador";
    private static final String BORRADOR_CUADRILLAS = "borradorCuadrillas";

    private final Paso original;
    private final Paso paso;
    private final ArrayList<Cuadrilla> guardadas;
    private final ArrayList<Cuadrilla> cuadrillas;

    private final MutableLiveData<Boolean> ocupado = new MutableLiveData<>(false);
    private final MutableLiveData<Evento<EstadoGuardado>> terminado = new MutableLiveData<>();
    private final MutableLiveData<Evento<Integer>> aviso = new MutableLiveData<>();

    /** Los argumentos del fragmento llegan dentro del SavedStateHandle. */
    public DatosPasoViewModel(@NonNull SavedStateHandle guardado) {
        original = guardado.get(PASO);
        guardadas = guardado.get(CUADRILLAS);
        if (guardado.get(BORRADOR) == null) {
            guardado.set(BORRADOR, original.copia());
            guardado.set(BORRADOR_CUADRILLAS, new ArrayList<>(guardadas));
        }
        // Se guardarán tal como estén en ese momento
        paso = guardado.get(BORRADOR);
        cuadrillas = guardado.get(BORRADOR_CUADRILLAS);
    }

    public LiveData<Boolean> ocupado() { return ocupado; }
    public LiveData<Evento<EstadoGuardado>> terminado() { return terminado; }
    public LiveData<Evento<Integer>> aviso() { return aviso; }

    @NonNull public Paso paso() { return paso; }
    @NonNull public List<Cuadrilla> cuadrillas() { return cuadrillas; }

    public boolean hayCambios() {
        return !paso.igualQue(original) || !cuadrillasCambiadas().isEmpty();
    }

    /** Las nuevas y las que tienen otro nombre. */
    @NonNull
    private List<Cuadrilla> cuadrillasCambiadas() {
        List<Cuadrilla> cambiadas = new ArrayList<>();
        for (Cuadrilla c : cuadrillas) {
            Cuadrilla antes = buscar(guardadas, c.id);
            if (antes == null || !antes.nombre.equals(c.nombre)) cambiadas.add(c);
        }
        return cambiadas;
    }

    @Nullable
    private static Cuadrilla buscar(List<Cuadrilla> lista, String id) {
        for (Cuadrilla c : lista) if (c.id.equals(id)) return c;
        return null;
    }

    // -------------------------------------------------------------- Cuadrillas

    public void renombrar(@NonNull String id, @NonNull String nombre) {
        Cuadrilla c = buscar(cuadrillas, id);
        cuadrillas.set(cuadrillas.indexOf(c), new Cuadrilla(id, nombre, c.puestosPorTrabajadera));
    }

    /** Con el primer número que no lleve ninguna otra. */
    public void anadirCuadrilla() {
        int numero = 1;
        while (estaUsado(numero)) numero++;
        cuadrillas.add(Cuadrilla.nueva(numero));
    }

    private boolean estaUsado(int numero) {
        Cuadrilla nueva = Cuadrilla.nueva(numero);
        if (buscar(guardadas, nueva.id) != null) return true;
        for (Cuadrilla c : cuadrillas) if (c.id.equals(nueva.id) || c.nombre.equals(nueva.nombre)) return true;
        return false;
    }

    /** Como está en la base de datos, con su gente y sus ensayos, o null si todavía no se ha guardado. */
    @Nullable
    public Cuadrilla guardada(@NonNull String id) {
        return buscar(guardadas, id);
    }

    /**
     * Un paso no se puede quedar sin ninguna. Las guardadas se eliminan en el momento, así que tiene que
     * quedar otra también guardada: con las nuevas no se puede contar hasta que se pulse Guardar.
     */
    public boolean sePuedeEliminar(@NonNull String id) {
        return (guardada(id) == null ? cuadrillas : guardadas).size() > 1;
    }

    /** Quita una que todavía no se había guardado. */
    public void descartar(@NonNull String id) {
        cuadrillas.remove(buscar(cuadrillas, id));
    }

    public void eliminarCuadrilla(@NonNull String id) {
        if (ocupado.getValue()) return;
        ocupado.setValue(true);
        Dependencias.pasos().eliminarCuadrilla(paso.getId(), id, new Respuesta<Void>() {
            @Override
            public void bien(Void nada) {
                guardadas.remove(buscar(guardadas, id));
                cuadrillas.remove(buscar(cuadrillas, id));
                ocupado.setValue(false);
                aviso.setValue(new Evento<>(R.string.cuadrilla_eliminada));
            }

            @Override public void error(int mensaje) { fallar(mensaje); }
        });
    }

    // ----------------------------------------------------------------- Guardar

    public void guardar() {
        if (ocupado.getValue()) return;
        ocupado.setValue(true);
        Dependencias.pasos().editar(paso, cuadrillasCambiadas(), new Respuesta<EstadoGuardado>() {
            @Override
            public void bien(EstadoGuardado resultado) {
                ocupado.setValue(false);
                terminado.setValue(new Evento<>(resultado));
            }

            @Override public void error(int mensaje) { fallar(mensaje); }
        });
    }

    private void fallar(int mensaje) {
        ocupado.setValue(false);
        aviso.setValue(new Evento<>(mensaje));
    }
}
