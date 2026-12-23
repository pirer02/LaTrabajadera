package com.example.trabajadera.Inicio_Seguridad;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.datos.Respuesta;
import com.example.trabajadera.datos.Sesion;
import com.example.trabajadera.datos.TipoPropietario;
import com.example.trabajadera.datos.Usuario;
import com.example.trabajadera.util.Evento;

/** Entrar. Vive en el ViewModel para que girar el teléfono no lo interrumpa. */
public class AccesoViewModel extends ViewModel {

    private final Sesion sesion = Dependencias.sesion();
    private final MutableLiveData<TipoPropietario> enMarcha = new MutableLiveData<>(null);
    private final MutableLiveData<Evento<Boolean>> dentro = new MutableLiveData<>();
    private final MutableLiveData<Evento<Integer>> aviso = new MutableLiveData<>();

    /** Con qué se está entrando ahora mismo, o null si no hay nada en marcha. */
    public LiveData<TipoPropietario> enMarcha() { return enMarcha; }
    public LiveData<Evento<Boolean>> dentro() { return dentro; }
    public LiveData<Evento<Integer>> aviso() { return aviso; }

    /** Devuelve false si ya hay algo en marcha y no hay que abrir otra ventana. */
    public boolean empezar(@NonNull TipoPropietario con) {
        if (enMarcha.getValue() != null) return false;
        enMarcha.setValue(con);
        return true;
    }

    public void entrar(@NonNull TipoPropietario con, @NonNull String token) {
        sesion.entrar(con, token, new Respuesta<Usuario>() {
            @Override
            public void bien(Usuario usuario) {
                enMarcha.setValue(null);
                dentro.setValue(new Evento<>(true));
            }

            @Override public void error(int mensaje) { fallido(mensaje); }
        });
    }

    /** La ventana de Google se ha cerrado sin cuenta. Con 0 la ha cerrado el usuario. */
    public void fallido(@StringRes int mensaje) {
        enMarcha.setValue(null);
        if (mensaje != 0) aviso.setValue(new Evento<>(mensaje));
    }
}
