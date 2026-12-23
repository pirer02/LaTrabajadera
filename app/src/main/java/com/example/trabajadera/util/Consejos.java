package com.example.trabajadera.util;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

import java.util.HashSet;
import java.util.Set;

/**
 * Los consejos que se enseñan la primera vez que se abre cada pantalla. Se recuerda en el teléfono
 * cuáles se han leído; si otro aviso tapa uno antes de leerlo, sale otra vez el próximo día.
 */
public final class Consejos {

    private static final String PREFERENCIAS = "consejos";
    private static final String NINGUNO = "ninguno";
    /** Los enseñados desde que se abrió la app: al girar el teléfono no se repiten. */
    private static final Set<String> vistosAhora = new HashSet<>();

    private Consejos() {}

    /** true si toca enseñarlo, y lo apunta como enseñado en esta sesión. */
    static boolean toca(@NonNull Context c, @NonNull String clave) {
        SharedPreferences p = prefs(c);
        if (p.getBoolean(NINGUNO, false) || p.getBoolean(clave, false)) return false;
        return vistosAhora.add(clave);
    }

    static void leido(@NonNull Context c, @NonNull String clave) {
        prefs(c).edit().putBoolean(clave, true).apply();
    }

    /** Para las pruebas y para quien ya conoce la app: no se enseña ninguno más. */
    public static void apagar(@NonNull Context c) {
        prefs(c).edit().putBoolean(NINGUNO, true).apply();
    }

    @NonNull
    private static SharedPreferences prefs(@NonNull Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE);
    }
}
