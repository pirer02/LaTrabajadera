package com.example.trabajadera.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

/** Lo que enseña una pantalla que carga datos: esperando, con datos o con un error. */
public final class Estado<T> {

    @Nullable public final T datos;
    @StringRes public final int error;

    private Estado(@Nullable T datos, int error) {
        this.datos = datos;
        this.error = error;
    }

    public static <T> Estado<T> cargando() { return new Estado<>(null, 0); }
    public static <T> Estado<T> listo(@NonNull T datos) { return new Estado<>(datos, 0); }
    public static <T> Estado<T> fallo(@StringRes int error) { return new Estado<>(null, error); }

    public boolean estaCargando() { return datos == null && error == 0; }
}
