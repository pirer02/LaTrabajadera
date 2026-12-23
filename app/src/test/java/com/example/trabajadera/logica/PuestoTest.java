package com.example.trabajadera.logica;

import static com.example.trabajadera.logica.Puesto.CORRIENTE;
import static com.example.trabajadera.logica.Puesto.COSTERO;
import static com.example.trabajadera.logica.Puesto.FIJADOR;
import static com.example.trabajadera.logica.Puesto.PATERO;
import static org.junit.Assert.assertArrayEquals;

import org.junit.Test;

public class PuestoTest {

    private static Puesto[] trabajadera(int fila, int trabajaderas, int puestos) {
        Puesto[] fila_ = new Puesto[puestos];
        for (int c = 0; c < puestos; c++) fila_[c] = Puesto.de(fila, c, trabajaderas, puestos);
        return fila_;
    }

    @Test
    public void cincoPuestos_costeroFijadorCorriente() {
        assertArrayEquals(new Puesto[]{COSTERO, FIJADOR, CORRIENTE, FIJADOR, COSTERO}, trabajadera(3, 7, 5));
    }

    @Test
    public void primeraYUltima_losDeFueraSonPateros() {
        assertArrayEquals(new Puesto[]{PATERO, FIJADOR, CORRIENTE, FIJADOR, PATERO}, trabajadera(0, 7, 5));
        assertArrayEquals(new Puesto[]{PATERO, FIJADOR, CORRIENTE, FIJADOR, PATERO}, trabajadera(6, 7, 5));
    }

    @Test
    public void otrosAnchos() {
        assertArrayEquals(new Puesto[]{COSTERO, FIJADOR, CORRIENTE, CORRIENTE, FIJADOR, COSTERO}, trabajadera(1, 4, 6));
        assertArrayEquals(new Puesto[]{COSTERO, FIJADOR, FIJADOR, COSTERO}, trabajadera(1, 4, 4));
        assertArrayEquals(new Puesto[]{COSTERO, CORRIENTE, COSTERO}, trabajadera(1, 4, 3));
        assertArrayEquals(new Puesto[]{CORRIENTE}, trabajadera(1, 4, 1));
    }

    @Test
    public void unaSolaTrabajadera_todosLosDeFueraSonPateros() {
        assertArrayEquals(new Puesto[]{PATERO, FIJADOR, CORRIENTE, FIJADOR, PATERO}, trabajadera(0, 1, 5));
    }
}
