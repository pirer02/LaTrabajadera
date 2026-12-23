package com.example.trabajadera.datos;

import androidx.annotation.NonNull;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.PasarLista.Paso;

import java.util.List;

/** Lo que necesitan las pantallas que trabajan con una cuadrilla. */
public final class DatosCuadrilla {
    @NonNull public final Paso paso;
    @NonNull public final Cuadrilla cuadrilla;
    @NonNull public final List<Costalero> costaleros;
    /** Del más reciente al más antiguo. */
    @NonNull public final List<Ensayo> ensayos;
    /** true si los ensayos son los que había en el teléfono, que sin conexión pueden no ser todos. */
    public final boolean puedenFaltarEnsayos;

    public DatosCuadrilla(@NonNull Paso paso, @NonNull Cuadrilla cuadrilla,
                          @NonNull List<Costalero> costaleros, @NonNull List<Ensayo> ensayos,
                          boolean puedenFaltarEnsayos) {
        this.paso = paso;
        this.cuadrilla = cuadrilla;
        this.costaleros = costaleros;
        this.ensayos = ensayos;
        this.puedenFaltarEnsayos = puedenFaltarEnsayos;
    }
}
