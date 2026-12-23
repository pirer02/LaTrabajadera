package com.example.trabajadera.logica;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.TimeZone;

public class PlanSalidaTest {

    private static final int NO = PlanSalida.SIN_HORA;
    private static final TimeZone MADRID = TimeZone.getTimeZone("Europe/Madrid");

    @Test
    public void entiendeLasHorasComoSeEscriben() {
        assertEquals(19 * 60 + 30, PlanSalida.minutos("19:30"));
        assertEquals(19 * 60 + 30, PlanSalida.minutos("a las 19.30"));
        assertEquals(19 * 60 + 30, PlanSalida.minutos("19h30"));
        assertEquals(19 * 60, PlanSalida.minutos("19 h"));
        assertEquals(21 * 60, PlanSalida.minutos("sobre las 21 horas"));
        assertEquals(7 * 60 + 5, PlanSalida.minutos("7:05"));
        assertEquals(19 * 60 + 30, PlanSalida.minutos("Calle 3, 19:30"));
        assertEquals(NO, PlanSalida.minutos("al salir"));
        assertEquals(NO, PlanSalida.minutos("25:00"));
        assertEquals(NO, PlanSalida.minutos(""));
    }

    @Test
    public void pasadaLaMedianoche_siguenContando() {
        int[] h = PlanSalida.horario(Arrays.asList("18:30", "19:15", "al salir", "23:40", "00:15", "01:30"));
        assertArrayEquals(new int[]{1110, 1155, NO, 1420, 1455, 1530}, h);
        assertTrue(PlanSalida.tieneHoras(h));
        assertFalse(PlanSalida.tieneHoras(PlanSalida.horario(Arrays.asList("al salir", ""))));
    }

    @Test
    public void unDespisteAlEscribir_noSaltaDeDia() {
        assertArrayEquals(new int[]{1170, 1140}, PlanSalida.horario(Arrays.asList("19:30", "19:00")));
    }

    @Test
    public void unaSalidaDeMadrugada_esDelDiaSiguiente() {
        assertArrayEquals(new int[]{1470, 1500}, PlanSalida.horario(Arrays.asList("00:30", "01:00")));
    }

    @Test
    public void elTramoQueToca() {
        int[] h = {1110, 1155, NO, 1420, 1455, 1530};
        assertEquals(-1, PlanSalida.enCurso(h, 1100));
        assertEquals(0, PlanSalida.enCurso(h, 1110));
        assertEquals(1, PlanSalida.enCurso(h, 1300));
        assertEquals(3, PlanSalida.enCurso(h, 1430));
        assertEquals(5, PlanSalida.enCurso(h, 1600));
    }

    @Test
    public void deMinutoAMomento_yVuelta_tambienConCambioDeHora() {
        // La noche del 28 al 29 de marzo de 2026 se adelanta la hora en España
        for (int minuto : new int[]{0, 1110, 1439, 1470, 1530, 1620, 1800}) {
            long momento = PlanSalida.momento("2026-03-28", minuto, MADRID);
            assertEquals(minuto, PlanSalida.minutoDe(momento, "2026-03-28", MADRID));
        }
    }

    @Test
    public void textos() {
        assertEquals("00:15", PlanSalida.hora(1455));
        assertEquals("19:30", PlanSalida.hora(1170));
        assertEquals("5 min", PlanSalida.duracion(5));
        assertEquals("12 min", PlanSalida.duracion(-12));
        assertEquals("1 h 05 min", PlanSalida.duracion(65));
        assertEquals("2 h", PlanSalida.duracion(120));
    }
}
