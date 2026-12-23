package com.example.trabajadera.Premium;

import android.app.Activity;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.datos.Respuesta;
import com.example.trabajadera.util.Estado;
import com.example.trabajadera.util.Evento;

import java.util.List;

/** Los planes con su precio y la compra en curso; sobreviven a girar el teléfono. */
public class PremiumViewModel extends ViewModel {

    private final Tienda tienda = Dependencias.tienda();
    private final MutableLiveData<Estado<List<Tienda.Plan>>> planes = new MutableLiveData<>();
    private final MutableLiveData<Boolean> comprando = new MutableLiveData<>(false);
    private final MutableLiveData<Evento<Integer>> error = new MutableLiveData<>();
    private final MutableLiveData<Evento<Boolean>> comprado = new MutableLiveData<>();
    private int elegido;

    public PremiumViewModel() {
        cargar();
    }

    public LiveData<Estado<List<Tienda.Plan>>> planes() { return planes; }
    public LiveData<Boolean> comprando() { return comprando; }
    public LiveData<Evento<Integer>> error() { return error; }
    public LiveData<Evento<Boolean>> comprado() { return comprado; }
    public LiveData<Boolean> premium() { return tienda.premium(); }

    public int elegido() { return elegido; }
    public void elegir(int plan) { elegido = plan; }

    public final void cargar() {
        planes.setValue(Estado.cargando());
        tienda.planes(new Respuesta<List<Tienda.Plan>>() {
            @Override public void bien(List<Tienda.Plan> lista) { planes.setValue(Estado.listo(lista)); }
            @Override public void error(int mensaje) { planes.setValue(Estado.fallo(mensaje)); }
        });
    }

    public void comprar(@NonNull Activity pantalla) {
        List<Tienda.Plan> lista = planes.getValue() == null ? null : planes.getValue().datos;
        if (lista == null || lista.isEmpty() || Boolean.TRUE.equals(comprando.getValue())) return;
        comprando.setValue(true);
        tienda.comprar(pantalla, lista.get(Math.min(elegido, lista.size() - 1)), new Respuesta<Boolean>() {
            @Override
            public void bien(Boolean hecho) {
                comprando.setValue(false);
                if (hecho) comprado.setValue(new Evento<>(true));
            }

            @Override
            public void error(int mensaje) {
                comprando.setValue(false);
                error.setValue(new Evento<>(mensaje));
            }
        });
    }

    public void comprobar() {
        tienda.comprobar();
    }

    public void gestionar(@NonNull Activity pantalla) {
        tienda.gestionar(pantalla);
    }
}
