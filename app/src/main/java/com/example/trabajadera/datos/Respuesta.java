package com.example.trabajadera.datos;

import androidx.annotation.StringRes;

/** Resultado de una operación asíncrona. Siempre llega en el hilo principal. */
public interface Respuesta<T> {
    void bien(T valor);

    /** El error ya viene traducido: nunca se enseña al usuario el mensaje interno de Firebase. */
    void error(@StringRes int mensaje);
}
