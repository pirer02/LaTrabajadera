package com.example.trabajadera.logica;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.PasarLista.PositionCell;

import java.util.List;

/**
 * Lo que pasa al tocar el mapa. Primero se selecciona a alguien (colocado o sin puesto) y después
 * se toca su destino: si ya está colocado se intercambian; si venía de fuera, entra en ese puesto.
 */
public final class EditorMapa {

    public enum Accion {
        /** No hay nada que hacer en ese puesto. */
        NADA,
        SELECCION,
        /** Alguien ha cambiado de puesto. */
        CAMBIO,
        /** Es un hueco y hay gente sin puesto: hay que preguntar quién entra. */
        ELEGIR_QUIEN_ENTRA
    }

    private final Cuadrante cuadrante;
    @Nullable private Costalero seleccionado;

    public EditorMapa(@NonNull Cuadrante cuadrante) {
        this.cuadrante = cuadrante;
    }

    @NonNull public Cuadrante cuadrante() { return cuadrante; }
    @Nullable public Costalero seleccionado() { return seleccionado; }

    /** El seleccionado está ocupando un puesto, es decir, no viene de la lista de fuera. */
    public boolean seleccionadoConPuesto() {
        return seleccionado != null && cuadrante.celda(seleccionado.getPosicionAbs()) != null;
    }

    @NonNull
    public Accion tocar(@NonNull PositionCell celda) {
        if (seleccionado == null) {
            if (!celda.isEmpty()) {
                seleccionado = celda.costalero;
                return Accion.SELECCION;
            }
            return cuadrante.fuera().isEmpty() ? Accion.NADA : Accion.ELEGIR_QUIEN_ENTRA;
        }
        if (celda.costalero == seleccionado) {
            soltar();
            return Accion.SELECCION;
        }
        PositionCell origen = cuadrante.celda(seleccionado.getPosicionAbs());
        if (origen == null) cuadrante.sustituir(celda, seleccionado);
        else cuadrante.intercambiar(origen, celda);
        soltar();
        return Accion.CAMBIO;
    }

    /**
     * Alguien elegido en la lista de fuera. Si ya se sabe el destino (un hueco tocado o el puesto
     * del seleccionado) entra directamente; si no, queda seleccionado hasta que se toque un puesto.
     */
    @NonNull
    public Accion elegirDeFuera(@NonNull String id, int destino) {
        Costalero entra = null;
        for (Costalero c : cuadrante.fuera()) if (c.getId().equals(id)) entra = c;
        if (entra == null) return Accion.NADA;
        PositionCell celda = cuadrante.celda(destino);
        if (celda == null) {
            seleccionado = entra;
            return Accion.SELECCION;
        }
        cuadrante.sustituir(celda, entra);
        soltar();
        return Accion.CAMBIO;
    }

    public void soltar() {
        seleccionado = null;
    }

    public void ordenarPorAltura(@NonNull List<Costalero> todos) {
        soltar();
        cuadrante.colocarPorAltura(todos);
    }
}
