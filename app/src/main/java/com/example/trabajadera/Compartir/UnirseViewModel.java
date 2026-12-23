package com.example.trabajadera.Compartir;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.datos.Invitacion;
import com.example.trabajadera.datos.Respuesta;
import com.example.trabajadera.datos.Usuario;
import com.example.trabajadera.util.Evento;

/** Buscar un código y, si es bueno, unirse a su paso. */
public class UnirseViewModel extends ViewModel {

    private final MutableLiveData<Invitacion> encontrada = new MutableLiveData<>();
    private final MutableLiveData<Boolean> ocupado = new MutableLiveData<>(false);
    private final MutableLiveData<Evento<Integer>> error = new MutableLiveData<>();
    private final MutableLiveData<Evento<String>> hecho = new MutableLiveData<>();

    public LiveData<Invitacion> encontrada() { return encontrada; }
    public LiveData<Boolean> ocupado() { return ocupado; }
    public LiveData<Evento<Integer>> error() { return error; }
    /** El nombre del paso al que se ha unido. */
    public LiveData<Evento<String>> hecho() { return hecho; }

    public void buscar(@NonNull String codigo) {
        if (Boolean.TRUE.equals(ocupado.getValue())) return;
        ocupado.setValue(true);
        encontrada.setValue(null);
        Dependencias.pasos().verInvitacion(codigo, new Respuesta<Invitacion>() {
            @Override
            public void bien(Invitacion inv) {
                ocupado.setValue(false);
                encontrada.setValue(inv);
            }

            @Override public void error(int mensaje) { fallar(mensaje); }
        });
    }

    /** Si se cambia el código después de buscarlo, hay que volver a buscar. */
    public void olvidar() {
        if (encontrada.getValue() != null) encontrada.setValue(null);
    }

    public void unirse() {
        Invitacion inv = encontrada.getValue();
        if (inv == null || Boolean.TRUE.equals(ocupado.getValue())) return;
        ocupado.setValue(true);
        Usuario yo = Dependencias.sesion().usuario();
        Dependencias.pasos().unirse(inv, yo == null ? "" : yo.nombre, new Respuesta<Void>() {
            @Override
            public void bien(Void nada) {
                ocupado.setValue(false);
                hecho.setValue(new Evento<>(inv.nombrePaso));
            }

            @Override public void error(int mensaje) { fallar(mensaje); }
        });
    }

    private void fallar(int mensaje) {
        ocupado.setValue(false);
        error.setValue(new Evento<>(mensaje));
    }
}
