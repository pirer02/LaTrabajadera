package com.example.trabajadera.datos;

import androidx.annotation.NonNull;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

public final class Usuario {
    @NonNull public final String uid;
    @NonNull public final String nombre;
    /** Puede estar vacío si la cuenta no tiene correo. */
    @NonNull public final String correo;
    /** Todas las formas con las que puede identificarse. */
    @NonNull public final Set<TipoPropietario> accesos;
    /** La que se usa para confirmar que es él antes de algo delicado, como borrar la cuenta. */
    @NonNull public final TipoPropietario tipo;

    public Usuario(@NonNull String uid, @NonNull String nombre, @NonNull String correo,
                   @NonNull Set<TipoPropietario> accesos) {
        this.uid = uid;
        this.nombre = nombre;
        this.correo = correo;
        // Vacío si la cuenta solo tiene una forma de entrar que la app ya no ofrece (Facebook)
        Set<TipoPropietario> copia = EnumSet.noneOf(TipoPropietario.class);
        copia.addAll(accesos);
        this.accesos = Collections.unmodifiableSet(copia);
        this.tipo = this.accesos.contains(TipoPropietario.GOOGLE) ? TipoPropietario.GOOGLE : TipoPropietario.BASIC;
    }

    /** Cuenta antigua sin Google (con contraseña o con Facebook): si cierra la sesión, ya no podrá volver a entrar. */
    public boolean soloContrasenia() {
        return tipo == TipoPropietario.BASIC;
    }

    /** Nombre de pila para el saludo. */
    @NonNull
    public String nombreCorto() {
        int espacio = nombre.indexOf(' ');
        return espacio > 0 ? nombre.substring(0, espacio) : nombre;
    }
}
