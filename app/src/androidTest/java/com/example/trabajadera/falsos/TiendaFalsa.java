package com.example.trabajadera.falsos;

import android.app.Activity;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.trabajadera.Premium.Tienda;
import com.example.trabajadera.datos.Respuesta;

import java.util.Arrays;
import java.util.List;

/** Google Play de mentira: Premium se pone a mano y comprar funciona a la primera. */
public class TiendaFalsa implements Tienda {

    /** Las pruebas de siempre no se tienen que encontrar con los límites del plan gratis. */
    private final MutableLiveData<Boolean> premium = new MutableLiveData<>(true);
    public int compras;
    public int gestiones;

    public void ponerPremium(boolean si) {
        premium.postValue(si);
    }

    @NonNull
    @Override
    public LiveData<Boolean> premium() {
        return premium;
    }

    @Override
    public void comprobar() {}

    @Override
    public void planes(@NonNull Respuesta<List<Plan>> respuesta) {
        respuesta.bien(Arrays.asList(
                new Plan(ANUAL, "14,99 €", 14_990_000L, 14, "oferta-anual"),
                new Plan(MENSUAL, "2,99 €", 2_990_000L, 0, "oferta-mensual")));
    }

    @Override
    public void comprar(@NonNull Activity pantalla, @NonNull Plan plan, @NonNull Respuesta<Boolean> resultado) {
        compras++;
        premium.setValue(true);
        resultado.bien(true);
    }

    @Override
    public void gestionar(@NonNull Activity pantalla) {
        gestiones++;
    }
}
