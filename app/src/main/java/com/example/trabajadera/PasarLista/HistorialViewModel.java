package com.example.trabajadera.PasarLista;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;

import com.example.trabajadera.R;
import com.example.trabajadera.datos.DatosCuadrilla;
import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.datos.Ensayo;
import com.example.trabajadera.datos.EstadoGuardado;
import com.example.trabajadera.datos.Respuesta;
import com.example.trabajadera.logica.Historial;
import com.example.trabajadera.util.Estado;
import com.example.trabajadera.util.Evento;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import com.example.trabajadera.datos.Cuadrilla;

/** Todos los ensayos de una cuadrilla. */
public class HistorialViewModel extends ViewModel {

    private static final String POR_COSTALERO = "porCostalero";
    /** Cuál de las temporadas se ve: 0 es la más reciente. */
    private static final String TEMPORADA = "temporada";

    private final SavedStateHandle guardado;
    public final String idPaso;
    public final String idCuadrilla;
    private final MutableLiveData<Estado<DatosCuadrilla>> estado = new MutableLiveData<>();
    private final MutableLiveData<Evento<Integer>> aviso = new MutableLiveData<>();
    private final MutableLiveData<Boolean> preparandoInforme = new MutableLiveData<>(false);
    private final MutableLiveData<Evento<Informe>> informe = new MutableLiveData<>();

    /** Todas las cuadrillas del paso, cada una con los ensayos de la temporada que se estaba viendo. */
    public static final class Informe {
        @NonNull public final String temporada;
        @NonNull public final List<DatosCuadrilla> cuadrillas;

        Informe(@NonNull String temporada, @NonNull List<DatosCuadrilla> cuadrillas) {
            this.temporada = temporada;
            this.cuadrillas = cuadrillas;
        }
    }

    /** Los argumentos del fragmento llegan dentro del SavedStateHandle. */
    public HistorialViewModel(@NonNull SavedStateHandle guardado) {
        this.guardado = guardado;
        idPaso = guardado.get(ListaViewModel.ID_PASO);
        idCuadrilla = guardado.get(ListaViewModel.ID_CUADRILLA);
        cargar();
    }

    public LiveData<Estado<DatosCuadrilla>> estado() { return estado; }
    public LiveData<Evento<Integer>> aviso() { return aviso; }
    public LiveData<Boolean> preparandoInforme() { return preparandoInforme; }
    public LiveData<Evento<Informe>> informe() { return informe; }

    /** Carga el historial de las demás cuadrillas del paso para el informe de la temporada que se ve. */
    public void prepararInforme() {
        DatosCuadrilla esta = estado.getValue() == null ? null : estado.getValue().datos;
        Historial.Temporada vista = temporada();
        if (esta == null || vista == null || Boolean.TRUE.equals(preparandoInforme.getValue())) return;
        preparandoInforme.setValue(true);
        Dependencias.pasos().cuadrillas(idPaso, new Respuesta<List<Cuadrilla>>() {
            @Override
            public void bien(List<Cuadrilla> cuadrillas) {
                cargarTodas(cuadrillas, esta, vista);
            }

            @Override
            public void error(int mensaje) {
                fallarInforme(mensaje);
            }
        });
    }

    private void cargarTodas(@NonNull List<Cuadrilla> cuadrillas, @NonNull DatosCuadrilla esta,
                             @NonNull Historial.Temporada vista) {
        if (cuadrillas.isEmpty()) {
            terminarInforme(new DatosCuadrilla[]{esta}, vista);
            return;
        }
        DatosCuadrilla[] cargadas = new DatosCuadrilla[cuadrillas.size()];
        int[] faltan = {cuadrillas.size()};
        boolean[] fallado = {false};
        for (int i = 0; i < cuadrillas.size(); i++) {
            int cual = i;
            Cuadrilla c = cuadrillas.get(i);
            if (c.id.equals(idCuadrilla)) { // la que se está viendo ya está cargada
                cargadas[cual] = esta;
                if (--faltan[0] == 0) terminarInforme(cargadas, vista);
                continue;
            }
            Dependencias.pasos().cargarHistorial(idPaso, c.id, new Respuesta<DatosCuadrilla>() {
                @Override
                public void bien(DatosCuadrilla datos) {
                    if (fallado[0]) return;
                    cargadas[cual] = datos;
                    if (--faltan[0] == 0) terminarInforme(cargadas, vista);
                }

                @Override
                public void error(int mensaje) {
                    if (fallado[0]) return;
                    fallado[0] = true;
                    fallarInforme(mensaje);
                }
            });
        }
    }

    private void terminarInforme(@NonNull DatosCuadrilla[] cargadas, @NonNull Historial.Temporada vista) {
        List<DatosCuadrilla> conEnsayos = new ArrayList<>();
        for (DatosCuadrilla d : cargadas) {
            Historial.Temporada suya = Historial.coincidente(
                    Historial.temporadas(d.ensayos, d.paso.getTemporadas()), vista);
            if (suya == null || suya.ensayos.isEmpty()) continue;
            conEnsayos.add(new DatosCuadrilla(d.paso, d.cuadrilla, d.costaleros, suya.ensayos, d.puedenFaltarEnsayos));
        }
        preparandoInforme.setValue(false);
        if (conEnsayos.isEmpty()) aviso.setValue(new Evento<>(R.string.informe_vacio));
        else informe.setValue(new Evento<>(new Informe(vista.nombre, conEnsayos)));
    }

    private void fallarInforme(int mensaje) {
        preparandoInforme.setValue(false);
        aviso.setValue(new Evento<>(mensaje));
    }

    /** Pestaña elegida: los ensayos uno a uno o el total de cada costalero. */
    public boolean porCostalero() { return Boolean.TRUE.equals(guardado.get(POR_COSTALERO)); }
    public void verPorCostalero(boolean si) { guardado.set(POR_COSTALERO, si); }

    /** Todas, de la más reciente a la más antigua; ninguna si aún no hay datos. */
    @NonNull
    public List<Historial.Temporada> temporadas() {
        DatosCuadrilla datos = estado.getValue().datos;
        return datos == null ? Collections.emptyList() : Historial.temporadas(datos.ensayos, datos.paso.getTemporadas());
    }

    /** La que se está viendo, o null si no hay ninguna. */
    @Nullable
    public Historial.Temporada temporada() {
        List<Historial.Temporada> todas = temporadas();
        if (todas.isEmpty()) return null;
        Integer elegida = guardado.get(TEMPORADA);
        return todas.get(Math.max(0, Math.min(todas.size() - 1, elegida == null ? 0 : elegida)));
    }

    public void elegirTemporada(int cual) { guardado.set(TEMPORADA, cual); }

    /** Desde hoy, todo va a una temporada nueva. La anterior se sigue pudiendo ver. */
    public void empezarTemporada(@NonNull String hoy) {
        cambiarTemporadas(hoy, true);
    }

    public void deshacerTemporada(@NonNull String dia) {
        cambiarTemporadas(dia, false);
    }

    private void cambiarTemporadas(@NonNull String dia, boolean nueva) {
        DatosCuadrilla antes = estado.getValue().datos;
        if (antes == null || antes.paso.getTemporadas().contains(dia) == nueva) return;
        List<String> dias = new ArrayList<>(antes.paso.getTemporadas());
        if (nueva) dias.add(dia);
        else dias.remove(dia);
        Paso paso = antes.paso.copia();
        paso.setTemporadas(dias);
        DatosCuadrilla ahora = new DatosCuadrilla(paso, antes.cuadrilla, antes.costaleros, antes.ensayos,
                antes.puedenFaltarEnsayos);
        guardado.set(TEMPORADA, 0);
        estado.setValue(Estado.listo(ahora));
        Dependencias.pasos().marcarTemporada(idPaso, dia, nueva, new Respuesta<EstadoGuardado>() {
            @Override
            public void bien(EstadoGuardado resultado) {
                if (resultado == EstadoGuardado.PENDIENTE) aviso.setValue(new Evento<>(R.string.guardado_pendiente));
            }

            @Override
            public void error(int mensaje) {
                // Si no ha llegado otro cambio detrás, la pantalla vuelve a como estaba
                if (estado.getValue().datos == ahora) estado.setValue(Estado.listo(antes));
                aviso.setValue(new Evento<>(mensaje));
            }
        });
    }

    public final void cargar() {
        estado.setValue(Estado.cargando());
        Dependencias.pasos().cargarHistorial(idPaso, idCuadrilla, new Respuesta<DatosCuadrilla>() {
            @Override public void bien(DatosCuadrilla datos) { estado.setValue(Estado.listo(datos)); }
            @Override public void error(int mensaje) { estado.setValue(Estado.fallo(mensaje)); }
        });
    }

    /**
     * Pone al día la lista con lo que se ha guardado en la pantalla de un ensayo.
     *
     * @param anterior fecha que tenía, o null si es nuevo
     * @param ahora    como ha quedado, o null si se ha eliminado
     */
    public void aplicar(@Nullable String anterior, @Nullable Ensayo ahora) {
        DatosCuadrilla datos = estado.getValue().datos;
        if (datos == null) return; // todavía se está leyendo y ya llegará con el cambio
        List<Ensayo> ensayos = new ArrayList<>();
        for (Ensayo e : datos.ensayos) if (!e.fecha.equals(anterior)) ensayos.add(e);
        if (ahora != null) ensayos.add(ahora);
        Collections.sort(ensayos, (a, b) -> b.fecha.compareTo(a.fecha));
        estado.setValue(Estado.listo(new DatosCuadrilla(datos.paso, datos.cuadrilla, datos.costaleros,
                ensayos, datos.puedenFaltarEnsayos)));
    }
}
