package com.example.trabajadera.PasarLista;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.datos.Cambios;
import com.example.trabajadera.datos.DatosCuadrilla;
import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.datos.Ensayo;
import com.example.trabajadera.datos.Respuesta;
import com.example.trabajadera.logica.Historial;
import com.example.trabajadera.util.Estado;
import com.example.trabajadera.util.Evento;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

/** Asistencia al ensayo de hoy. Cada ensayo empieza con la lista sin marcar y queda en el historial. */
public class EditarPasoViewModel extends ListaViewModel {

    private static final String FECHA = "fecha";

    /** Cómo está cada uno en la base de datos, para guardar solo lo que cambia. */
    private final Map<String, Costalero> originales = new HashMap<>();
    /** El ensayo que se está pasando como está en la base de datos, o null si aún no se ha guardado. */
    @Nullable private Ensayo ensayo;
    /** Cuántos ensayos seguidos lleva sin venir cada uno, sin contar el que se está pasando. */
    private Map<String, Integer> faltasSeguidas = Collections.emptyMap();

    private final MutableLiveData<Estado<DatosCuadrilla>> estado = new MutableLiveData<>();
    private final MutableLiveData<Evento<String>> listaNueva = new MutableLiveData<>();

    public EditarPasoViewModel(@NonNull SavedStateHandle guardado) {
        super(guardado);
        cargar();
    }

    public LiveData<Estado<DatosCuadrilla>> estado() { return estado; }
    /** Hoy toca un ensayo nuevo; lleva la fecha del anterior, que ya está en el historial. */
    public LiveData<Evento<String>> listaNueva() { return listaNueva; }
    @NonNull public Map<String, Integer> faltasSeguidas() { return faltasSeguidas; }

    // ------------------------------------------------------------------ Cargar

    public final void cargar() {
        estado.setValue(Estado.cargando());
        Dependencias.pasos().cargar(idPaso, idCuadrilla, new Respuesta<DatosCuadrilla>() {
            @Override public void bien(DatosCuadrilla datos) { preparar(datos); }
            @Override public void error(int mensaje) { estado.setValue(Estado.fallo(mensaje)); }
        });
    }

    private void preparar(@NonNull DatosCuadrilla datos) {
        Ensayo ultimo = datos.ensayos.isEmpty() ? null : datos.ensayos.get(0);
        long ahora = System.currentTimeMillis();
        boolean aMedias = hayBorrador();
        if (!aMedias) {
            guardado.set(FECHA, Historial.sigue(ultimo, ahora, TimeZone.getDefault())
                    ? ultimo.fecha : Historial.hoy(ahora, TimeZone.getDefault()));
        }
        ensayo = ultimo != null && ultimo.fecha.equals(fecha()) ? ultimo : null;

        faltasSeguidas = Historial.faltasSeguidas(
                Historial.antesDe(fecha(), datos.ensayos, datos.paso.getTemporadas()), datos.costaleros);
        originales.clear();
        List<Costalero> lista = new ArrayList<>();
        for (Costalero c : datos.costaleros) {
            originales.put(c.getId(), c);
            lista.add(c.conAsistencia(ensayo != null && ensayo.vino(c.getId())));
        }
        estado.setValue(Estado.listo(datos));
        abrir(lista);
        if (ultimo != null && ensayo == null && !aMedias) listaNueva.setValue(new Evento<>(ultimo.fecha));
    }

    /** Día del ensayo que se está pasando. */
    @NonNull
    public String fecha() {
        return guardado.get(FECHA);
    }

    /** Si la pantalla se quedó abierta desde otro día, toca empezar la lista de hoy. */
    public void comprobarDia() {
        if (estado.getValue().datos == null) return;
        long ahora = System.currentTimeMillis();
        boolean vale = ensayo != null ? Historial.sigue(ensayo, ahora, TimeZone.getDefault())
                : fecha().equals(Historial.hoy(ahora, TimeZone.getDefault()));
        if (!vale) recargar();
    }

    /** Vuelve a leer la lista, salvo que haya algo a medias: lo que se está marcando manda. */
    public void recargar() {
        if (estado.getValue().datos != null && !ocupado().getValue() && !hayCambios()) cargar();
    }

    /** Puestos que tiene el paso, o 0 si es antiguo y no consta cuántas trabajaderas lleva. */
    public int puestos() {
        DatosCuadrilla datos = estado.getValue().datos;
        return datos == null ? 0 : datos.paso.getTrabajaderas() * datos.cuadrilla.puestosPorTrabajadera;
    }

    // ----------------------------------------------------------------- Guardar

    @NonNull
    @Override
    protected Cambios cambios(@NonNull List<Costalero> gente) {
        Ensayo ahora = Ensayo.de(fecha(), System.currentTimeMillis(), gente);
        // Sin nadie marcado no es un ensayo: se guardan los datos y la última lista sigue como estaba
        boolean soloDatos = ahora == null && ensayo == null;
        List<Costalero> cambiados = new ArrayList<>();
        List<String> borrados = new ArrayList<>(originales.keySet());
        for (Costalero c : gente) {
            borrados.remove(c.getId());
            Costalero original = originales.get(c.getId());
            Costalero nuevo = soloDatos && original != null ? c.conAsistencia(original.isAsistencia()) : c;
            if (!nuevo.igualQue(original)) cambiados.add(nuevo);
        }
        return new Cambios(cambiados, borrados, ensayo, ahora);
    }

    @Override
    protected void alGuardar(@NonNull Cambios cambios) {
        for (String id : cambios.borrados) originales.remove(id);
        for (Costalero c : cambios.cambiados) originales.put(c.getId(), c);
        ensayo = cambios.ahora;
    }
}
