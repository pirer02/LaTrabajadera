package com.example.trabajadera.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Aviso de un solo uso dentro de un LiveData: al girar la pantalla no se repite. */
public final class Evento<T> {

    private T contenido;

    public Evento(@NonNull T contenido) {
        this.contenido = contenido;
    }

    /** El contenido la primera vez; después, null. */
    @Nullable
    public T consumir() {
        T valor = contenido;
        contenido = null;
        return valor;
    }
}
