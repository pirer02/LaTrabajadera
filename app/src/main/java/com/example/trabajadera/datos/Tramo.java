package com.example.trabajadera.datos;

import androidx.annotation.NonNull;

import java.io.Serializable;

/** Un tramo del recorrido en el plan de relevos: dónde empieza y quién carga el paso en él. */
public final class Tramo implements Serializable {

    @NonNull public final String lugar;
    /** Como la escribe el capataz ("19:30", "al salir"…); vacía si no la ha puesto. */
    @NonNull public final String hora;
    /** Cuadrilla que entra en este tramo; vacío si no se ha elegido. */
    @NonNull public final String idCuadrilla;
    @NonNull public final String nota;

    public Tramo(@NonNull String lugar, @NonNull String hora, @NonNull String idCuadrilla, @NonNull String nota) {
        this.lugar = lugar.trim();
        this.hora = hora.trim();
        this.idCuadrilla = idCuadrilla;
        this.nota = nota.trim();
    }

    public boolean igualQue(@NonNull Tramo otro) {
        return lugar.equals(otro.lugar) && hora.equals(otro.hora)
                && idCuadrilla.equals(otro.idCuadrilla) && nota.equals(otro.nota);
    }
}
