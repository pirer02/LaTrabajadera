package com.example.trabajadera;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.trabajadera.PasarLista.Paso;
import com.example.trabajadera.datos.Cuadrilla;
import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.datos.EstadoGuardado;
import com.example.trabajadera.datos.Pasos;
import com.example.trabajadera.datos.Respuesta;
import com.example.trabajadera.datos.Suscripcion;
import com.example.trabajadera.logica.Ejemplo;
import com.example.trabajadera.util.Estado;
import com.example.trabajadera.util.Evento;

import java.util.Collections;
import java.util.List;

public class PrincipalViewModel extends ViewModel {

    /** Paso elegido, con las cuadrillas que tiene, y lo que se quiere hacer con él. */
    public static final class Eleccion {
        public final Paso paso;
        public final List<Cuadrilla> cuadrillas;
        public final Destino destino;

        Eleccion(Paso paso, List<Cuadrilla> cuadrillas, Destino destino) {
            this.paso = paso;
            this.cuadrillas = cuadrillas;
            this.destino = destino;
        }
    }

    private final Pasos pasos = Dependencias.pasos();
    private final MutableLiveData<Estado<List<Paso>>> estado = new MutableLiveData<>();
    private final MutableLiveData<Boolean> ocupado = new MutableLiveData<>(false);
    private final MutableLiveData<Evento<Eleccion>> elegido = new MutableLiveData<>();
    private final MutableLiveData<Evento<Integer>> aviso = new MutableLiveData<>();
    private Suscripcion escucha = () -> {};

    public PrincipalViewModel() {
        cargar();
    }

    public LiveData<Estado<List<Paso>>> estado() { return estado; }
    public LiveData<Boolean> ocupado() { return ocupado; }
    public LiveData<Evento<Eleccion>> elegido() { return elegido; }
    public LiveData<Evento<Integer>> aviso() { return aviso; }

    /** A partir de aquí la lista se actualiza sola, aunque el cambio venga de otro teléfono. */
    public final void cargar() {
        escucha.cancelar();
        estado.setValue(Estado.cargando());
        escucha = pasos.escuchar(new Respuesta<List<Paso>>() {
            @Override
            public void bien(List<Paso> lista) {
                estado.setValue(Estado.listo(lista));
            }

            @Override
            public void error(int mensaje) {
                // Mejor seguir viendo los pasos ya cargados que cambiarlos por un error
                if (estado.getValue().datos == null) estado.setValue(Estado.fallo(mensaje));
            }
        });
    }

    public void abrir(@NonNull Paso paso, @NonNull Destino destino) {
        if (ocupado.getValue()) return;
        ocupado.setValue(true);
        pasos.cuadrillas(paso.getId(), new Respuesta<List<Cuadrilla>>() {
            @Override
            public void bien(List<Cuadrilla> cuadrillas) {
                ocupado.setValue(false);
                // Puede pasar con uno antiguo que se quedó a medio crear. Se arregla desde Editar
                boolean faltan = cuadrillas.isEmpty() && destino != Destino.EDITAR;
                if (faltan) aviso.setValue(new Evento<>(R.string.paso_sin_cuadrillas));
                else elegido.setValue(new Evento<>(new Eleccion(paso, cuadrillas, destino)));
            }

            @Override public void error(int mensaje) { fallar(mensaje); }
        });
    }

    /** Un paso inventado, con su cuadrilla y sus relevos, para practicar. */
    public void crearEjemplo() {
        if (ocupado.getValue()) return;
        ocupado.setValue(true);
        Paso paso = Ejemplo.paso();
        pasos.crear(paso, Collections.singletonList(Ejemplo.costaleros()), new Respuesta<EstadoGuardado>() {
            @Override
            public void bien(EstadoGuardado resultado) {
                ocupado.setValue(false);
                aviso.setValue(new Evento<>(R.string.ejemplo_creado));
                // Si no entraran los relevos, el ejemplo sirve igual para pasar lista
                pasos.guardarRelevos(paso.getId(), Ejemplo.tramos(Cuadrilla.nueva(1).id), new Respuesta<EstadoGuardado>() {
                    @Override public void bien(EstadoGuardado r) {}
                    @Override public void error(int mensaje) {}
                });
            }

            @Override public void error(int mensaje) { fallar(mensaje); }
        });
    }

    public void eliminar(@NonNull String idPaso) {
        if (ocupado.getValue()) return;
        ocupado.setValue(true);
        pasos.eliminar(idPaso, new Respuesta<Void>() {
            @Override
            public void bien(Void nada) {
                ocupado.setValue(false);
                aviso.setValue(new Evento<>(idPaso.contains("/") ? R.string.dejado : R.string.paso_eliminado));
            }

            @Override public void error(int mensaje) { fallar(mensaje); }
        });
    }

    private void fallar(int mensaje) {
        ocupado.setValue(false);
        aviso.setValue(new Evento<>(mensaje));
    }

    @Override
    protected void onCleared() {
        escucha.cancelar();
    }
}
