package com.example.trabajadera.datos;

import androidx.annotation.NonNull;

import java.io.Serializable;
import java.security.SecureRandom;

/** Un código para que otro capataz vea y use un paso. Vale para varias personas hasta que caduca. */
public final class Invitacion implements Serializable {

    /** Sin letras que se confunden al dictarlas o copiarlas (0/O, 1/I/L). */
    private static final String LETRAS = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    public static final int LARGO = 8;
    public static final long VALIDEZ_MS = 7L * 24 * 60 * 60 * 1000;
    private static final SecureRandom AZAR = new SecureRandom();

    @NonNull public final String codigo;
    @NonNull public final String propietario;
    @NonNull public final String propietarioNombre;
    /** El identificador del documento del paso, sin el dueño. */
    @NonNull public final String paso;
    @NonNull public final String nombrePaso;
    public final long caduca;

    public Invitacion(@NonNull String codigo, @NonNull String propietario, @NonNull String propietarioNombre,
                      @NonNull String paso, @NonNull String nombrePaso, long caduca) {
        this.codigo = codigo;
        this.propietario = propietario;
        this.propietarioNombre = propietarioNombre;
        this.paso = paso;
        this.nombrePaso = nombrePaso;
        this.caduca = caduca;
    }

    /** El identificador con el que lo verá quien se una. */
    @NonNull
    public String idCompartido() {
        return propietario + "/" + paso;
    }

    @NonNull
    public static String codigoNuevo() {
        StringBuilder s = new StringBuilder(LARGO);
        for (int i = 0; i < LARGO; i++) s.append(LETRAS.charAt(AZAR.nextInt(LETRAS.length())));
        return s.toString();
    }

    /** Lo escrito por la persona, sin espacios ni guiones y en mayúsculas; null si no puede ser un código. */
    public static String limpiar(@NonNull CharSequence escrito) {
        String c = escrito.toString().toUpperCase(java.util.Locale.ROOT).replaceAll("[\\s-]", "");
        if (c.length() != LARGO) return null;
        for (char ch : c.toCharArray()) if (LETRAS.indexOf(ch) < 0) return null;
        return c;
    }

    /** "K7M2 QX9P", más fácil de leer en voz alta. */
    @NonNull
    public static String paraLeer(@NonNull String codigo) {
        return codigo.length() == LARGO ? codigo.substring(0, 4) + " " + codigo.substring(4) : codigo;
    }
}
