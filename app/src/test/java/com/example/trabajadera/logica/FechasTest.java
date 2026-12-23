package com.example.trabajadera.logica;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Locale;
import java.util.TimeZone;

public class FechasTest {

    private static final long HORA_MS = 60 * 60 * 1000L;

    @Test
    public void elDiaEsElDelRelojDelTelefono() {
        long momento = Fechas.aUtc("2026-12-13") + 23 * HORA_MS + HORA_MS / 2;
        assertEquals("2026-12-14", Fechas.de(momento, TimeZone.getTimeZone("Europe/Madrid")));
        assertEquals("2026-12-13", Fechas.de(momento, TimeZone.getTimeZone("Atlantic/Canary")));
    }

    @Test
    public void seLeeIgualEnTodosLosTelefonos() {
        Locale anterior = Locale.getDefault();
        try {
            // Inglés, árabe con sus propias cifras y tailandés, que cuenta los años desde Buda
            for (Locale idioma : new Locale[]{Locale.US, new Locale("ar", "EG"), new Locale("th", "TH")}) {
                Locale.setDefault(idioma);
                assertEquals("2026-12-08", Fechas.deUtc(Fechas.aUtc("2026-12-08")));
                assertEquals("Martes 8 de diciembre", Fechas.larga("2026-12-08"));
                assertEquals("8 dic", Fechas.corta("2026-12-08"));
                assertEquals("Diciembre de 2026", Fechas.mes("2026-12-08"));
                assertEquals("8", Fechas.numero("2026-12-08"));
            }
        } finally {
            Locale.setDefault(anterior);
        }
    }

    @Test
    public void diasEntre_conCambioDeHoraYAnoBisiesto() {
        assertEquals(1, Fechas.diasEntre("2026-03-28", "2026-03-29"));
        assertEquals(2, Fechas.diasEntre("2028-02-28", "2028-03-01"));
        assertEquals(365, Fechas.diasEntre("2026-01-01", "2027-01-01"));
    }

    @Test
    public void esDia_soloConElFormatoExacto() {
        assertTrue(Fechas.esDia("2026-12-08"));
        for (String malo : new String[]{"", "2026-12-8", "08-12-2026", "2026-12-08x"}) {
            assertFalse(malo, Fechas.esDia(malo));
        }
    }
}
