package com.example.trabajadera.datos;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.trabajadera.R;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.firestore.FirebaseFirestoreException;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

/** Traduce los fallos técnicos a mensajes útiles que no revelan detalles internos. */
final class Errores {

    private Errores() {}

    @StringRes
    static int de(@Nullable Exception e) {
        // Cuando se esperan varias tareas a la vez, el fallo llega envuelto
        if (e instanceof ExecutionException && e.getCause() instanceof Exception) return de((Exception) e.getCause());
        if (esDeConexion(e)) return R.string.error_sin_conexion;
        if (e instanceof FirebaseTooManyRequestsException) return R.string.error_demasiados_intentos;
        if (e instanceof FirebaseAuthRecentLoginRequiredException) return R.string.error_sesion_caducada;
        if (e instanceof FirebaseAuthUserCollisionException) return R.string.error_correo_en_uso;
        // Mismo mensaje exista o no la cuenta, para que nadie pueda averiguar quién está registrado
        if (e instanceof FirebaseAuthInvalidUserException
                || e instanceof FirebaseAuthInvalidCredentialsException) {
            return R.string.error_credenciales;
        }
        if (e instanceof FirebaseFirestoreException) {
            FirebaseFirestoreException.Code codigo = ((FirebaseFirestoreException) e).getCode();
            if (codigo == FirebaseFirestoreException.Code.UNAUTHENTICATED) return R.string.error_sesion_caducada;
            if (codigo == FirebaseFirestoreException.Code.PERMISSION_DENIED) return R.string.error_permiso;
            if (codigo == FirebaseFirestoreException.Code.NOT_FOUND) return R.string.error_paso_borrado;
        }
        return R.string.error_general;
    }

    static boolean esPermiso(@Nullable Exception e) {
        if (e instanceof ExecutionException && e.getCause() instanceof Exception) return esPermiso((Exception) e.getCause());
        return e instanceof FirebaseFirestoreException
                && ((FirebaseFirestoreException) e).getCode() == FirebaseFirestoreException.Code.PERMISSION_DENIED;
    }

    static boolean esDeConexion(@Nullable Exception e) {
        if (e instanceof FirebaseNetworkException || e instanceof TimeoutException) return true;
        if (!(e instanceof FirebaseFirestoreException)) return false;
        FirebaseFirestoreException.Code codigo = ((FirebaseFirestoreException) e).getCode();
        return codigo == FirebaseFirestoreException.Code.UNAVAILABLE
                || codigo == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED;
    }
}
