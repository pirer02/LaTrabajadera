package com.example.trabajadera;

import android.app.Application;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.datos.Respuesta;
import com.example.trabajadera.datos.Sesion;
import com.example.trabajadera.datos.TipoPropietario;
import com.example.trabajadera.util.Evento;

/** Salir, unir la cuenta y darse de baja. Al terminar, PantallaSesionIniciada nota que no hay sesión. */
public class AjustesViewModel extends AndroidViewModel {

    private final Sesion sesion = Dependencias.sesion();
    private final MutableLiveData<Boolean> ocupado = new MutableLiveData<>(false);
    private final MutableLiveData<Evento<Boolean>> confirmarSalida = new MutableLiveData<>();
    private final MutableLiveData<Evento<Integer>> error = new MutableLiveData<>();
    private final MutableLiveData<Evento<Integer>> aviso = new MutableLiveData<>();

    public AjustesViewModel(@NonNull Application app) {
        super(app);
    }

    public LiveData<Boolean> ocupado() { return ocupado; }
    /** Hay que preguntar antes de salir; true si se perderían cambios sin subir. */
    public LiveData<Evento<Boolean>> confirmarSalida() { return confirmarSalida; }
    /** Fallos al darse de baja, que se enseñan dentro de su panel. */
    public LiveData<Evento<Integer>> error() { return error; }
    /** Resultado de unir la cuenta, para la pantalla de ajustes. */
    public LiveData<Evento<Integer>> aviso() { return aviso; }

    public void pedirSalir() {
        if (ocupado.getValue()) return;
        ocupado.setValue(true);
        sesion.hayCambiosSinSubir(new Respuesta<Boolean>() {
            @Override
            public void bien(Boolean hay) {
                ocupado.setValue(false);
                confirmarSalida.setValue(new Evento<>(hay));
            }

            @Override public void error(int mensaje) { fallar(mensaje); }
        });
    }

    public void salir() {
        ocupado.setValue(true);
        sesion.salir(() -> ocupado.setValue(false));
    }

    /** Devuelve false si ya hay algo en marcha y no hay que abrir la ventana de Google. */
    public boolean empezar() {
        if (ocupado.getValue()) return false;
        ocupado.setValue(true);
        return true;
    }

    /** La ventana de Google se ha cerrado sin cuenta. Con 0 la ha cerrado el usuario. */
    public void sinToken(int mensaje, boolean paraEliminar) {
        if (mensaje == 0) ocupado.setValue(false);
        else if (paraEliminar) fallar(mensaje);
        else avisar(mensaje);
    }

    // ------------------------------------------------------------------ Unir

    public void unir(@NonNull TipoPropietario con, @NonNull String token) {
        sesion.unir(con, token, new Respuesta<Void>() {
            @Override public void bien(Void nada) { avisar(R.string.cuenta_unida); }
            @Override public void error(int mensaje) { avisar(mensaje); }
        });
    }

    // --------------------------------------------------------------- Darse de baja

    public void eliminarConContrasenia(@NonNull String contrasenia) {
        if (ocupado.getValue()) return;
        ocupado.setValue(true);
        sesion.reautenticarConContrasenia(contrasenia, alIdentificarse);
    }

    public void eliminar(@NonNull TipoPropietario con, @NonNull String token) {
        sesion.reautenticar(con, token, alIdentificarse);
    }

    private final Respuesta<Void> alIdentificarse = new Respuesta<Void>() {
        @Override
        public void bien(Void nada) {
            sesion.eliminarCuenta(new Respuesta<Void>() {
                @Override
                public void bien(Void nada) {
                    ocupado.setValue(false);
                    Toast.makeText(getApplication(), R.string.cuenta_eliminada, Toast.LENGTH_LONG).show();
                }

                @Override public void error(int mensaje) { fallar(mensaje); }
            });
        }

        @Override public void error(int mensaje) { fallar(mensaje); }
    };

    private void fallar(int mensaje) {
        ocupado.setValue(false);
        error.setValue(new Evento<>(mensaje));
    }

    private void avisar(int mensaje) {
        ocupado.setValue(false);
        aviso.setValue(new Evento<>(mensaje));
    }
}
