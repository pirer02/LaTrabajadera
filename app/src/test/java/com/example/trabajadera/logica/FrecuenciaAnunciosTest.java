package com.example.trabajadera.logica;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FrecuenciaAnunciosTest {

    private static final long MIN = 60_000L;
    private static final long DIA = 24 * 60 * MIN;
    private static final long INSTALADA = 1_000_000_000_000L;

    @Test
    public void losTresPrimerosDias_ninguno() {
        assertFalse(FrecuenciaAnuncios.toca(INSTALADA + 2 * DIA, INSTALADA, 0));
        assertTrue(FrecuenciaAnuncios.toca(INSTALADA + 3 * DIA, INSTALADA, 0));
    }

    @Test
    public void comoMuchoUnoCadaCuartoDeHora() {
        long ahora = INSTALADA + 10 * DIA;
        assertFalse(FrecuenciaAnuncios.toca(ahora, INSTALADA, ahora - 14 * MIN));
        assertTrue(FrecuenciaAnuncios.toca(ahora, INSTALADA, ahora - 15 * MIN));
    }

    @Test
    public void siElRelojSeAtrasa_noSeQuedaSinAnunciosParaSiempre() {
        long ahora = INSTALADA + 10 * DIA;
        assertTrue(FrecuenciaAnuncios.toca(ahora, INSTALADA, ahora + 5 * DIA));
    }
}
