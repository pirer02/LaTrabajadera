package com.example.trabajadera.Relevos;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;

import com.example.trabajadera.R;
import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.datos.EstadoGuardado;
import com.example.trabajadera.datos.Relevos;
import com.example.trabajadera.datos.Respuesta;
import com.example.trabajadera.datos.Tramo;
import com.example.trabajadera.util.Estado;
import com.example.trabajadera.util.Evento;

import java.util.ArrayList;
import java.util.List;
import com.example.trabajadera.Premium.Publicidad;

/** El plan de relevos de un paso. Cada cambio se guarda en el momento, con la lista entera. */
public class RelevosViewModel extends ViewModel {

    static final String ID_PASO = "idPaso";

    public final String idPaso;
    private final MutableLiveData<Estado<Relevos>> estado = new MutableLiveData<>();
    private final MutableLiveData<Evento<Integer>> aviso = new MutableLiveData<>();
    private boolean avisadoSinConexion;

    /** Los argumentos del fragmento llegan dentro del SavedStateHandle. */
    public RelevosViewModel(@NonNull SavedStateHandle guardado) {
        idPaso = guardado.get(ID_PASO);
        cargar();
    }

    public LiveData<Estado<Relevos>> estado() { return estado; }
    public LiveData<Evento<Integer>> aviso() { return aviso; }

    public final void cargar() {
        estado.setValue(Estado.cargando());
        Dependencias.pasos().relevos(idPaso, new Respuesta<Relevos>() {
            @Override public void bien(Relevos datos) { estado.setValue(Estado.listo(datos)); }
            @Override public void error(int mensaje) { estado.setValue(Estado.fallo(mensaje)); }
        });
    }

    public void poner(int posicion, @NonNull Tramo tramo) {
        List<Tramo> tramos = tramos();
        if (tramos == null) return;
        if (posicion >= 0 && posicion < tramos.size()) tramos.set(posicion, tramo);
        else tramos.add(Math.max(0, Math.min(-posicion - 1, tramos.size())), tramo);
        guardar(tramos);
    }

    /** Para volver a ponerlo con "Deshacer". */
    public void anadirEn(int posicion, @NonNull Tramo tramo) {
        poner(-posicion - 1, tramo);
    }

    public void anadir(@NonNull Tramo tramo) {
        List<Tramo> tramos = tramos();
        if (tramos != null) anadirEn(tramos.size(), tramo);
    }

    public void quitar(int posicion) {
        List<Tramo> tramos = tramos();
        if (tramos == null || posicion < 0 || posicion >= tramos.size()) return;
        tramos.remove(posicion);
        guardar(tramos);
    }

    public void mover(int desde, int hasta) {
        List<Tramo> tramos = tramos();
        if (tramos == null || desde == hasta || desde < 0 || hasta < 0
                || desde >= tramos.size() || hasta >= tramos.size()) return;
        tramos.add(hasta, tramos.remove(desde));
        guardar(tramos);
    }

    private List<Tramo> tramos() {
        Relevos datos = estado.getValue().datos;
        return datos == null ? null : new ArrayList<>(datos.tramos);
    }

    private void guardar(@NonNull List<Tramo> tramos) {
        Dependencias.publicidad().pausa(Publicidad.Pausa.RELEVOS_GUARDADOS);
        Relevos antes = estado.getValue().datos;
        if (antes == null) return;
        Relevos ahora = antes.con(tramos);
        estado.setValue(Estado.listo(ahora));
        Dependencias.pasos().guardarRelevos(idPaso, tramos, new Respuesta<EstadoGuardado>() {
            @Override
            public void bien(EstadoGuardado guardado) {
                if (guardado != EstadoGuardado.PENDIENTE || avisadoSinConexion) return;
                avisadoSinConexion = true;
                aviso.setValue(new Evento<>(R.string.guardado_pendiente));
            }

            @Override
            public void error(int mensaje) {
                // Si no ha llegado otro cambio detrás, la pantalla vuelve a como estaba
                if (estado.getValue().datos == ahora) estado.setValue(Estado.listo(antes));
                aviso.setValue(new Evento<>(mensaje));
            }
        });
    }
}
