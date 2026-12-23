package com.example.trabajadera.datos;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.trabajadera.PasarLista.Paso;

import java.util.Collections;
import java.util.List;

/** El plan de relevos de un paso, con sus cuadrillas para poder nombrarlas. */
public final class Relevos {

    @NonNull public final Paso paso;
    @NonNull public final List<Cuadrilla> cuadrillas;
    @NonNull public final List<Tramo> tramos;

    public Relevos(@NonNull Paso paso, @NonNull List<Cuadrilla> cuadrillas, @NonNull List<Tramo> tramos) {
        this.paso = paso;
        this.cuadrillas = Collections.unmodifiableList(cuadrillas);
        this.tramos = Collections.unmodifiableList(tramos);
    }

    @NonNull
    public Relevos con(@NonNull List<Tramo> otros) {
        return new Relevos(paso, cuadrillas, otros);
    }

    /** Nombre de la cuadrilla, o null si no se eligió o ya no existe. */
    @Nullable
    public String nombreDe(@NonNull String idCuadrilla) {
        for (Cuadrilla c : cuadrillas) if (c.id.equals(idCuadrilla)) return c.nombre;
        return null;
    }
}
