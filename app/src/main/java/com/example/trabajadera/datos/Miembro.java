package com.example.trabajadera.datos;

import androidx.annotation.NonNull;

/** Alguien que se ha unido a un paso con un código. */
public final class Miembro {
    @NonNull public final String uid;
    @NonNull public final String nombre;

    public Miembro(@NonNull String uid, @NonNull String nombre) {
        this.uid = uid;
        this.nombre = nombre;
    }
}
