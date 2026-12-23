package com.example.trabajadera.PasarLista;

import androidx.annotation.Nullable;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;

/** Un puesto debajo de la trabajadera. Sin costalero, está libre. */
public class PositionCell {
    public int fila;
    public int columna;
    public int posicionAbs;
    @Nullable public Costalero costalero;

    public PositionCell(int fila, int columna, int posicionAbs) {
        this.fila = fila;
        this.columna = columna;
        this.posicionAbs = posicionAbs;
    }

    public boolean isEmpty() { return costalero == null; }
}
