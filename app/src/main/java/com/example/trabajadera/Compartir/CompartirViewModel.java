package com.example.trabajadera.Compartir;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.trabajadera.PasarLista.Paso;
import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.datos.Invitacion;
import com.example.trabajadera.datos.Miembro;
import com.example.trabajadera.datos.Respuesta;
import com.example.trabajadera.datos.Usuario;
import com.example.trabajadera.util.Estado;
import com.example.trabajadera.util.Evento;

import java.util.List;

/** El código para compartir un paso y quién lo ve ya. */
public class CompartirViewModel extends ViewModel {

    private final MutableLiveData<Estado<List<Miembro>>> miembros = new MutableLiveData<>(Estado.cargando());
    private final MutableLiveData<Invitacion> invitacion = new MutableLiveData<>();
    private final MutableLiveData<Boolean> creando = new MutableLiveData<>(false);
    private final MutableLiveData<Evento<Integer>> error = new MutableLiveData<>();
    private final MutableLiveData<Evento<String>> quitado = new MutableLiveData<>();
    @Nullable private Paso paso;

    public LiveData<Estado<List<Miembro>>> miembros() { return miembros; }
    public LiveData<Invitacion> invitacion() { return invitacion; }
    public LiveData<Boolean> creando() { return creando; }
    public LiveData<Evento<Integer>> error() { return error; }
    public LiveData<Evento<String>> quitado() { return quitado; }

    /** Solo la primera vez: al girar la pantalla se queda lo que había. */
    public void empezar(@NonNull Paso paso) {
        if (this.paso != null) return;
        this.paso = paso;
        cargarMiembros();
    }

    private void cargarMiembros() {
        if (paso == null) return;
        Dependencias.pasos().miembros(paso.getId(), new Respuesta<List<Miembro>>() {
            @Override public void bien(List<Miembro> lista) { miembros.setValue(Estado.listo(lista)); }
            @Override public void error(int mensaje) { miembros.setValue(Estado.fallo(mensaje)); }
        });
    }

    public void crearCodigo() {
        if (paso == null || Boolean.TRUE.equals(creando.getValue())) return;
        creando.setValue(true);
        Usuario yo = Dependencias.sesion().usuario();
        Dependencias.pasos().invitar(paso, yo == null ? "" : yo.nombre, new Respuesta<Invitacion>() {
            @Override
            public void bien(Invitacion nueva) {
                creando.setValue(false);
                invitacion.setValue(nueva);
            }

            @Override
            public void error(int mensaje) {
                creando.setValue(false);
                error.setValue(new Evento<>(mensaje));
            }
        });
    }

    public void quitar(@NonNull Miembro m) {
        if (paso == null) return;
        Dependencias.pasos().quitarMiembro(paso.getId(), m.uid, new Respuesta<Void>() {
            @Override
            public void bien(Void nada) {
                quitado.setValue(new Evento<>(m.nombre));
                cargarMiembros();
            }

            @Override public void error(int mensaje) { error.setValue(new Evento<>(mensaje)); }
        });
    }
}
