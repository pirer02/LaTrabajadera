package com.example.trabajadera.PasarLista;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.datos.Cambios;
import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.datos.Ensayo;
import com.example.trabajadera.datos.EstadoGuardado;
import com.example.trabajadera.datos.Respuesta;
import com.example.trabajadera.util.Evento;

import java.util.ArrayList;
import java.util.List;

/** Corregir un ensayo del historial, o apuntar uno al que no se pasó lista con la app. */
public class EnsayoViewModel extends ListaViewModel {

    static final String ENSAYO = "ensayo";
    static final String FECHA = "fecha";
    static final String GENTE = "gente";
    /** Días en los que ya hay otro ensayo. */
    static final String OCUPADAS = "ocupadas";

    /** Como está en la base de datos; null si todavía no se ha guardado o si ya se ha eliminado. */
    @Nullable private Ensayo ensayo;
    private final MutableLiveData<String> fecha;

    public EnsayoViewModel(@NonNull SavedStateHandle guardado) {
        super(guardado);
        ensayo = guardado.get(ENSAYO);
        fecha = guardado.getLiveData(FECHA);
        ArrayList<Costalero> gente = guardado.get(GENTE);
        abrir(gente);
    }

    public LiveData<String> fecha() { return fecha; }
    @Nullable public Ensayo ensayo() { return ensayo; }

    /** Devuelve false, y no cambia nada, si ese día ya hay otro ensayo. */
    public boolean cambiarFecha(@NonNull String nueva) {
        List<String> ocupadas = guardado.get(OCUPADAS);
        if (ocupadas.contains(nueva)) return false;
        fecha.setValue(nueva);
        publicar();
        return true;
    }

    @Override
    public boolean hayCambios() {
        return super.hayCambios() || ensayo != null && !ensayo.fecha.equals(fecha.getValue());
    }

    @NonNull
    @Override
    protected Cambios cambios(@NonNull List<Costalero> gente) {
        return Cambios.deEnsayo(ensayo,
                Ensayo.de(fecha.getValue(), ensayo == null ? 0 : ensayo.guardado, gente));
    }

    @Override
    protected void alGuardar(@NonNull Cambios cambios) {
        ensayo = cambios.ahora;
        guardado.set(ENSAYO, ensayo);
    }

    public void eliminar() {
        if (ocupado.getValue()) return;
        ocupado.setValue(true);
        Dependencias.pasos().guardar(idPaso, idCuadrilla, Cambios.deEnsayo(ensayo, null),
                new Respuesta<EstadoGuardado>() {
                    @Override
                    public void bien(EstadoGuardado resultado) {
                        ensayo = null;
                        guardado.set(ENSAYO, null);
                        ocupado.setValue(false);
                        terminado.setValue(new Evento<>(resultado));
                    }

                    @Override public void error(int mensaje) { fallar(mensaje); }
                });
    }
}
