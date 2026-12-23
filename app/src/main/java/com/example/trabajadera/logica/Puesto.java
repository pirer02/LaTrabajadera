package com.example.trabajadera.logica;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import com.example.trabajadera.R;

/**
 * Nombre del puesto según dónde cae debajo del paso. En cada trabajadera, de fuera hacia dentro:
 * costero, fijador y corrientes. Los costeros de la primera y la última trabajadera, junto a las
 * patas del paso, son los pateros.
 */
public enum Puesto {
    PATERO(R.string.puesto_patero),
    COSTERO(R.string.puesto_costero),
    FIJADOR(R.string.puesto_fijador),
    CORRIENTE(R.string.puesto_corriente);

    @StringRes public final int nombre;

    Puesto(@StringRes int nombre) {
        this.nombre = nombre;
    }

    /**
     * @param fila        trabajadera, desde 0 la de delante
     * @param columna     puesto dentro de la trabajadera, desde 0
     */
    @NonNull
    public static Puesto de(int fila, int columna, int trabajaderas, int puestosPorTrabajadera) {
        int desdeFuera = Math.min(columna, puestosPorTrabajadera - 1 - columna);
        if (puestosPorTrabajadera < 2 || desdeFuera < 0) return CORRIENTE;
        if (desdeFuera == 0) return fila == 0 || fila == trabajaderas - 1 ? PATERO : COSTERO;
        // Con tres puestos el del centro va entre dos costeros: no fija a nadie, es corriente
        if (desdeFuera == 1 && puestosPorTrabajadera >= 4) return FIJADOR;
        return CORRIENTE;
    }
}
