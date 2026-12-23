package com.example.trabajadera.logica;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import com.example.trabajadera.R;

/** Cada método devuelve el texto del error, o 0 si el dato es correcto. */
public final class Validador {

    public static final int NOMBRE_MAXIMO = 60;
    public static final double ALTURA_MINIMA = 100;
    public static final double ALTURA_MAXIMA = 250;

    private Validador() {}

    @StringRes
    public static int texto(@NonNull String texto) {
        if (texto.isEmpty()) return R.string.error_campo_vacio;
        return texto.length() <= NOMBRE_MAXIMO ? 0 : R.string.error_campo_largo;
    }

    @StringRes
    public static int altura(@NonNull String texto) {
        if (texto.trim().isEmpty()) return R.string.error_campo_vacio;
        Double altura = Formato.leer(texto);
        return altura != null && altura >= ALTURA_MINIMA && altura <= ALTURA_MAXIMA
                ? 0 : R.string.error_altura;
    }

    /** El teléfono es opcional: vacío vale. */
    @StringRes
    public static int telefono(@NonNull String texto) {
        return Telefonos.valido(texto) ? 0 : R.string.error_telefono;
    }

    /** Número entero entre dos límites, o -1 si no lo es. */
    public static int entero(@NonNull String texto, int minimo, int maximo) {
        String limpio = texto.trim();
        if (!limpio.matches("\\d{1,6}")) return -1;
        int valor = Integer.parseInt(limpio);
        return valor >= minimo && valor <= maximo ? valor : -1;
    }
}
