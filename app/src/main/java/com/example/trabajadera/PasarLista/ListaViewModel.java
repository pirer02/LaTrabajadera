package com.example.trabajadera.PasarLista;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.datos.Cambios;
import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.datos.EstadoGuardado;
import com.example.trabajadera.datos.Respuesta;
import com.example.trabajadera.logica.Borrador;
import com.example.trabajadera.logica.Textos;
import com.example.trabajadera.util.Evento;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Lista en la que se marca quién ha venido. Nada se escribe en la base de datos hasta pulsar Guardar.
 * Los costaleros de la lista no se modifican nunca: cada cambio pone uno nuevo en su lugar.
 */
public abstract class ListaViewModel extends ViewModel {

    static final String ID_PASO = "idPaso";
    static final String ID_CUADRILLA = "idCuadrilla";
    /** Lista a medio marcar, por si Android cierra la app en segundo plano, y cómo estaba antes. */
    private static final String BORRADOR = "borrador";
    private static final String SIN_TOCAR = "sinTocar";

    protected final SavedStateHandle guardado;
    public final String idPaso;
    public final String idCuadrilla;

    private ArrayList<Costalero> gente = new ArrayList<>();
    /** La lista como se abrió o como se guardó la última vez. */
    private ArrayList<Costalero> sinTocar = new ArrayList<>();
    /** Cambios que llegan antes que la lista, de un panel que seguía abierto al volver a la app. */
    private final List<Runnable> pendientes = new ArrayList<>();

    private final MutableLiveData<List<Costalero>> lista = new MutableLiveData<>();
    protected final MutableLiveData<Boolean> ocupado = new MutableLiveData<>(false);
    protected final MutableLiveData<Evento<EstadoGuardado>> terminado = new MutableLiveData<>();
    private final MutableLiveData<Evento<Integer>> error = new MutableLiveData<>();

    /** Los argumentos del fragmento llegan dentro del SavedStateHandle. */
    protected ListaViewModel(@NonNull SavedStateHandle guardado) {
        this.guardado = guardado;
        idPaso = guardado.get(ID_PASO);
        idCuadrilla = guardado.get(ID_CUADRILLA);
    }

    /** Siempre una lista nueva, para que la pantalla anime solo las filas que cambian. */
    public LiveData<List<Costalero>> lista() { return lista; }
    public LiveData<Boolean> ocupado() { return ocupado; }
    public LiveData<Evento<EstadoGuardado>> terminado() { return terminado; }
    public LiveData<Evento<Integer>> error() { return error; }

    protected final boolean hayBorrador() {
        return guardado.get(BORRADOR) != null;
    }

    /** Enseña esa lista o, si Android cerró la app con algo a medias, sigue donde se quedó. */
    protected final void abrir(@NonNull List<Costalero> ahora) {
        ArrayList<Costalero> borrador = guardado.get(BORRADOR);
        gente = borrador == null ? new ArrayList<>(ahora)
                : Borrador.recuperar(guardado.get(SIN_TOCAR), borrador, ahora);
        sinTocar = new ArrayList<>(ahora);
        for (Runnable cambio : pendientes) cambio.run();
        pendientes.clear();
        publicar();
    }

    protected final void publicar() {
        Collections.sort(gente, (a, b) -> Textos.normalizar(a.getNombreCompleto())
                .compareTo(Textos.normalizar(b.getNombreCompleto())));
        lista.setValue(new ArrayList<>(gente));
        recordar();
    }

    private void recordar() {
        boolean aMedias = hayCambios();
        guardado.set(BORRADOR, aMedias ? gente : null);
        guardado.set(SIN_TOCAR, aMedias ? sinTocar : null);
    }

    public int presentes() {
        int total = 0;
        for (Costalero c : gente) if (c.isAsistencia()) total++;
        return total;
    }

    /** true si salir ahora haría perder algo. */
    public boolean hayCambios() {
        if (lista.getValue() == null) return hayBorrador(); // todavía se está leyendo
        if (gente.size() != sinTocar.size()) return true;
        Map<String, Costalero> antes = new HashMap<>();
        for (Costalero c : sinTocar) antes.put(c.getId(), c);
        for (Costalero c : gente) if (!c.igualQue(antes.get(c.getId()))) return true;
        return false;
    }

    // --------------------------------------------------------------- Modificar

    /** Nunca antes de tener la lista: al guardar, los que faltaran en ella constarían como eliminados. */
    private void modificar(@NonNull Runnable cambio) {
        if (lista.getValue() == null) {
            pendientes.add(cambio);
        } else {
            cambio.run();
            publicar();
        }
    }

    private int posicion(@NonNull Costalero c) {
        for (int i = 0; i < gente.size(); i++) if (gente.get(i).getId().equals(c.getId())) return i;
        return -1;
    }

    public void cambiarAsistencia(@NonNull Costalero c) {
        cambiar(c.conAsistencia(!c.isAsistencia()));
    }

    public void marcarTodos(boolean presentes) {
        modificar(() -> {
            for (int i = 0; i < gente.size(); i++) gente.set(i, gente.get(i).conAsistencia(presentes));
        });
    }

    /** Pone al costalero en el lugar del que tiene su mismo id. */
    public void cambiar(@NonNull Costalero nuevo) {
        modificar(() -> {
            int i = posicion(nuevo);
            if (i >= 0) gente.set(i, nuevo);
        });
    }

    public void anadir(@NonNull Costalero c) {
        modificar(() -> gente.add(c));
    }

    public void anadirTodos(@NonNull List<Costalero> nuevos) {
        if (!nuevos.isEmpty()) modificar(() -> gente.addAll(nuevos));
    }

    public void quitar(@NonNull Costalero c) {
        modificar(() -> {
            int i = posicion(c);
            if (i >= 0) gente.remove(i);
        });
    }

    // ----------------------------------------------------------------- Guardar

    /** Lo que hay que escribir para que la base de datos quede como esta lista. */
    @NonNull
    protected abstract Cambios cambios(@NonNull List<Costalero> gente);

    protected abstract void alGuardar(@NonNull Cambios cambios);

    public void guardar() {
        if (ocupado.getValue()) return;
        ocupado.setValue(true);
        guardarLoQueFalte();
    }

    private void guardarLoQueFalte() {
        ArrayList<Costalero> enviada = new ArrayList<>(gente);
        Cambios cambios = cambios(enviada);
        Dependencias.pasos().guardar(idPaso, idCuadrilla, cambios, new Respuesta<EstadoGuardado>() {
            @Override
            public void bien(EstadoGuardado resultado) {
                alGuardar(cambios);
                sinTocar = enviada;
                recordar();
                if (hayCambios()) { // se ha tocado algo mientras se guardaba
                    guardarLoQueFalte();
                    return;
                }
                ocupado.setValue(false);
                terminado.setValue(new Evento<>(resultado));
            }

            @Override public void error(int mensaje) { fallar(mensaje); }
        });
    }

    protected final void fallar(int mensaje) {
        ocupado.setValue(false);
        error.setValue(new Evento<>(mensaje));
    }
}
