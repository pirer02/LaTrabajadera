package com.example.trabajadera.datos;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;

import java.util.Collections;
import java.util.List;

/** Lo que hay que escribir en una cuadrilla. Va todo en una operación: o entra entero o no entra nada. */
public final class Cambios {
    @NonNull public final List<Costalero> cambiados;
    @NonNull public final List<String> borrados;
    /** El ensayo como está en la base de datos, o null si todavía no existe. */
    @Nullable public final Ensayo antes;
    /** El ensayo como tiene que quedar, o null si no debe existir. */
    @Nullable public final Ensayo ahora;

    public Cambios(@NonNull List<Costalero> cambiados, @NonNull List<String> borrados,
                   @Nullable Ensayo antes, @Nullable Ensayo ahora) {
        this.cambiados = cambiados;
        this.borrados = borrados;
        this.antes = antes;
        this.ahora = ahora;
    }

    @NonNull
    public static Cambios deCostaleros(@NonNull List<Costalero> cambiados) {
        return new Cambios(cambiados, Collections.emptyList(), null, null);
    }

    @NonNull
    public static Cambios deEnsayo(@Nullable Ensayo antes, @Nullable Ensayo ahora) {
        return new Cambios(Collections.emptyList(), Collections.emptyList(), antes, ahora);
    }

    public boolean ninguno() {
        return cambiados.isEmpty() && borrados.isEmpty()
                && (ahora == null ? antes == null : ahora.igualQue(antes));
    }
}
