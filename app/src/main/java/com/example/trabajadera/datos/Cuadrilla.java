package com.example.trabajadera.datos;

import androidx.annotation.NonNull;

import com.example.trabajadera.logica.Cuadrante;

import java.io.Serializable;

public final class Cuadrilla implements Serializable {

    private static final long serialVersionUID = 1L;

    @NonNull public final String id;
    @NonNull public final String nombre;
    public final int puestosPorTrabajadera;

    public Cuadrilla(@NonNull String id, @NonNull String nombre, int puestosPorTrabajadera) {
        this.id = id;
        this.nombre = nombre;
        this.puestosPorTrabajadera = puestosPorTrabajadera;
    }

    /** Cuadrilla vacía. Los números empiezan en 1 y no se repiten dentro de un paso. */
    @NonNull
    public static Cuadrilla nueva(int numero) {
        return new Cuadrilla("cuadrilla_" + numero, nombreDe(numero), Cuadrante.PUESTOS_POR_DEFECTO);
    }

    @NonNull
    static String nombreDe(int numero) {
        return "Cuadrilla " + numero;
    }
}
