package com.example.trabajadera.datos;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Cuenta del usuario: entrar con Google, salir y darse de baja. */
public interface Sesion {

    /** Usuario con la sesión abierta, o null. */
    @Nullable
    Usuario usuario();

    /**
     * Entra con el token que da Google; la primera vez crea la cuenta. Si el correo ya tenía una
     * cuenta antigua con contraseña, avisa con R.string.error_cuenta_con_otro_acceso.
     */
    void entrar(@NonNull TipoPropietario con, @NonNull String token, @NonNull Respuesta<Usuario> r);

    /** Añade otra forma de entrar a la cuenta abierta. */
    void unir(@NonNull TipoPropietario con, @NonNull String token, @NonNull Respuesta<Void> r);

    /** Avisa si la sesión se cierra por cualquier motivo (baja, cuenta bloqueada o borrada). */
    @NonNull
    Suscripcion alCerrarse(@NonNull Runnable aviso);

    /** true si hay cambios guardados solo en el teléfono, que se perderían al salir. */
    void hayCambiosSinSubir(@NonNull Respuesta<Boolean> r);

    /** Cierra la sesión y borra del teléfono la copia de los datos. */
    void salir(@NonNull Runnable alTerminar);

    void reautenticar(@NonNull TipoPropietario con, @NonNull String token, @NonNull Respuesta<Void> r);

    /** Solo para las cuentas antiguas, que no tienen otra forma de identificarse. */
    void reautenticarConContrasenia(@NonNull String contrasenia, @NonNull Respuesta<Void> r);

    /** Borra todos los datos y la cuenta. Requiere haberse identificado de nuevo justo antes. */
    void eliminarCuenta(@NonNull Respuesta<Void> r);
}
