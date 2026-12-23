package com.example.trabajadera.Relevos;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;

import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.datos.Relevos;
import com.example.trabajadera.datos.Respuesta;
import com.example.trabajadera.util.Estado;

/** El día de la salida: qué tramo toca, que sale de la hora o lo elige el capataz a mano. */
public class SalidaViewModel extends ViewModel {

    static final String ID_PASO = "idPaso";
    /** El tramo elegido a mano; sin él, el que toca por la hora. */
    private static final String MANUAL = "manual";

    private final SavedStateHandle guardado;
    public final String idPaso;
    private final MutableLiveData<Estado<Relevos>> estado = new MutableLiveData<>();

    /** Los argumentos del fragmento llegan dentro del SavedStateHandle. */
    public SalidaViewModel(@NonNull SavedStateHandle guardado) {
        this.guardado = guardado;
        idPaso = guardado.get(ID_PASO);
        cargar();
    }

    public LiveData<Estado<Relevos>> estado() { return estado; }

    public final void cargar() {
        estado.setValue(Estado.cargando());
        Dependencias.pasos().relevos(idPaso, new Respuesta<Relevos>() {
            @Override public void bien(Relevos datos) { estado.setValue(Estado.listo(datos)); }
            @Override public void error(int mensaje) { estado.setValue(Estado.fallo(mensaje)); }
        });
    }

    /** El tramo elegido a mano (-1 es antes del primero), o null si se sigue la hora. */
    @Nullable
    public Integer manual() {
        return guardado.get(MANUAL);
    }

    /** Pasa al tramo de al lado: con retraso o sin horas, manda el capataz. */
    public void mover(int desde, int cuanto, int tramos) {
        guardado.set(MANUAL, Math.max(-1, Math.min(tramos - 1, desde + cuanto)));
    }

    public void seguirLaHora() {
        guardado.set(MANUAL, null);
    }
}
