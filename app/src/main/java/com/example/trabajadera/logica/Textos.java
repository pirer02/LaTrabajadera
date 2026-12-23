package com.example.trabajadera.logica;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.text.Normalizer;
import java.util.Locale;

public final class Textos {

    private Textos() {}

    /** Minúsculas y sin tildes, para que "jose" encuentre a "José". */
    @NonNull
    public static String normalizar(@Nullable String texto) {
        if (texto == null) return "";
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .trim();
    }

    /** true si todas las palabras de la búsqueda aparecen en alguno de los campos. */
    public static boolean coincide(@Nullable String busqueda, String... campos) {
        String filtro = normalizar(busqueda);
        if (filtro.isEmpty()) return true;
        StringBuilder todo = new StringBuilder();
        for (String campo : campos) todo.append(normalizar(campo)).append(' ');
        for (String palabra : filtro.split("\\s+")) {
            if (todo.indexOf(palabra) < 0) return false;
        }
        return true;
    }

    /** Para los sitios estrechos. "Pérez Gómez" → "Pérez" · "de la Torre Gil" → "de la Torre" */
    @NonNull
    public static String primerApellido(@NonNull String apellidos) {
        StringBuilder corto = new StringBuilder();
        for (String palabra : apellidos.split(" ")) {
            corto.append(corto.length() == 0 ? "" : " ").append(palabra);
            if (palabra.length() > 3) break; // hasta aquí eran partículas: de, del, la, las…
        }
        return corto.toString();
    }

    /** Quita espacios sobrantes: "  Juan   Luis " → "Juan Luis". */
    @NonNull
    public static String limpiar(@Nullable CharSequence texto) {
        return texto == null ? "" : texto.toString().trim().replaceAll("\\s+", " ");
    }
}
