package com.example.trabajadera.logica;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CitacionTest {

    @Test
    public void llevaTodoLoQueHaceFalta() {
        String texto = new Citacion("2026-01-13", 21, 0, " Casa hermandad ", "Traed costal y faja")
                .texto("Cristo de la Sed", "Hermandad de la Sed · Sevilla");
        assertTrue(texto, texto.contains("*Cristo de la Sed*"));
        assertTrue(texto, texto.contains("Hermandad de la Sed · Sevilla"));
        assertTrue(texto, texto.contains("Martes 13 de enero"));
        assertTrue(texto, texto.contains("21:00 h"));
        assertTrue(texto, texto.contains("📍 Casa hermandad\n"));
        assertTrue(texto, texto.contains("Traed costal y faja"));
    }

    @Test
    public void loQueNoSeEscribe_noSale() {
        String texto = new Citacion("2026-01-13", 20, 30, "", " ").texto("Palio", "");
        assertFalse(texto, texto.contains("📍"));
        assertFalse(texto, texto.contains("\n\n\n"));
        assertTrue(texto, texto.contains("20:30 h"));
    }

    @Test
    public void unaHoraImposible_seQuedaEnElLimite() {
        assertEquals("23:59", new Citacion("2026-01-13", 25, 70, "", "").horaComoTexto());
        assertEquals("00:00", new Citacion("2026-01-13", -1, -5, "", "").horaComoTexto());
    }
}
