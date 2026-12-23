package com.example.trabajadera.logica;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.TimeZone;

public class RecordatorioTest {

    private static final TimeZone MADRID = TimeZone.getTimeZone("Europe/Madrid");

    private static long momento(String texto) throws Exception {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT);
        f.setTimeZone(MADRID);
        return f.parse(texto).getTime();
    }

    private static String texto(long momento) {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd HH:mm EEE", Locale.ROOT);
        f.setTimeZone(MADRID);
        return f.format(momento);
    }

    private static Recordatorio sabadosYMartes() {
        return new Recordatorio(new HashSet<>(Arrays.asList(Calendar.SATURDAY, Calendar.TUESDAY)), 20, 30);
    }

    @Test
    public void elMismoDia_siTodaviaNoEsLaHora() throws Exception {
        // 2026-12-12 es sábado
        assertEquals("2026-12-12 20:30 Sat", texto(sabadosYMartes().siguiente(momento("2026-12-12 18:00"), MADRID)));
    }

    @Test
    public void siYaHaPasado_elSiguienteDiaElegido() throws Exception {
        assertEquals("2026-12-15 20:30 Tue", texto(sabadosYMartes().siguiente(momento("2026-12-12 20:30"), MADRID)));
        assertEquals("2026-12-19 20:30 Sat", texto(sabadosYMartes().siguiente(momento("2026-12-16 09:00"), MADRID)));
    }

    @Test
    public void unSoloDia_alaSemanaSiguiente() throws Exception {
        Recordatorio sabados = new Recordatorio(Collections.singleton(Calendar.SATURDAY), 20, 30);
        assertEquals("2026-12-19 20:30 Sat", texto(sabados.siguiente(momento("2026-12-12 21:00"), MADRID)));
    }

    @Test
    public void elCambioDeHora_noMueveLaHoraDelAviso() throws Exception {
        // El 29 de marzo de 2026 (domingo) se adelanta la hora en España
        Recordatorio domingos = new Recordatorio(Collections.singleton(Calendar.SUNDAY), 20, 0);
        assertEquals("2026-03-29 20:00 Sun", texto(domingos.siguiente(momento("2026-03-28 21:00"), MADRID)));
    }

    @Test
    public void elAvisoLlegaEnLaHoraAntesDelEnsayo() throws Exception {
        long ensayo = momento("2026-12-12 20:30");
        assertEquals("2026-12-12 19:30 Sat", texto(Recordatorio.avisoPara(ensayo, momento("2026-12-10 10:00"))));
        // Si ya ha empezado esa hora, enseguida
        assertEquals(momento("2026-12-12 20:00") + 1000, Recordatorio.avisoPara(ensayo, momento("2026-12-12 20:00")));
    }

    @Test
    public void sinDias_noHayAviso() {
        assertEquals(-1, new Recordatorio(Collections.emptySet(), 20, 0).siguiente(0, MADRID));
    }

    @Test
    public void losDiasSeGuardanYSeLeen() {
        Recordatorio r = new Recordatorio(Recordatorio.diasDe("7, 3,x,9"), 25, -1);
        assertEquals("3,7", r.diasComoTexto());
        assertEquals(23, r.hora);
        assertEquals(0, r.minuto);
    }
}
