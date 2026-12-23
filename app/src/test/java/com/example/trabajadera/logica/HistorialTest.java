package com.example.trabajadera.logica;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.datos.Ensayo;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.TimeZone;

public class HistorialTest {

    private static final long HORA_MS = 60 * 60 * 1000L;
    private static final TimeZone MADRID = TimeZone.getTimeZone("Europe/Madrid");

    private final Costalero ana = new Costalero("Ana", "Ruiz", 180);
    private final Costalero luis = new Costalero("Luis", "Gil", 170);
    private final Costalero pepe = new Costalero("Pepe", "Vela", 160);

    // --------------------------------------------------------- ¿El mismo ensayo u otro?

    @Test
    public void despuesDeMedianoche_sigueSiendoElEnsayoDeAnoche() {
        assertEquals("2026-12-08", Historial.hoy(hora("2026-12-09", 1), MADRID));
        assertEquals("2026-12-09", Historial.hoy(hora("2026-12-09", 6), MADRID));
        assertTrue(Historial.sigue(guardado("2026-12-08", hora("2026-12-08", 22)), hora("2026-12-09", 1), MADRID));
    }

    @Test
    public void unaSalidaQueDuraHastaPorLaManana_esLaMisma() {
        Ensayo salida = guardado("2026-04-02", hora("2026-04-03", 4));
        assertTrue(Historial.sigue(salida, hora("2026-04-03", 10), MADRID));
    }

    @Test
    public void otroDia_empiezaOtroEnsayo() {
        Ensayo ultimo = guardado("2026-12-08", hora("2026-12-08", 23));
        assertFalse(Historial.sigue(ultimo, hora("2026-12-09", 20), MADRID));
        assertFalse(Historial.sigue(null, hora("2026-12-09", 20), MADRID));
    }

    @Test
    public void elApuntadoAManoParaHoy_tambienVale() {
        assertTrue(Historial.sigue(guardado("2026-12-09", 0), hora("2026-12-09", 20), MADRID));
    }

    // ------------------------------------------------------------------ Ensayos

    @Test
    public void sinNadie_noHayEnsayo() {
        assertNull(Ensayo.de("2026-12-08", 0, Arrays.asList(ana, luis)));
        assertEquals(1, ensayo("2026-12-08", Arrays.asList(ana, luis), ana).presentes().size());
    }

    @Test
    public void quienSeVaDeLaCuadrilla_sigueEnLosEnsayosAntiguos() {
        Ensayo e = ensayo("2026-12-08", Arrays.asList(ana, luis), luis);
        List<Costalero> gente = e.gente(Arrays.asList(ana, pepe)); // Luis se ha ido y Pepe es nuevo
        assertEquals(2, gente.size());
        assertEquals("Ana Ruiz", gente.get(0).getNombreCompleto());
        assertFalse(gente.get(0).isAsistencia());
        assertEquals("Luis Gil", gente.get(1).getNombreCompleto());
        assertTrue(gente.get(1).isAsistencia());
        assertTrue(e.igualQue(Ensayo.de(e.fecha, 0, gente)));
    }

    // -------------------------------------------------------------- Estadísticas

    @Test
    public void cadaUnoCuentaDesdeQueEntro() {
        List<Costalero> todos = Arrays.asList(ana, luis, pepe);
        List<Ensayo> ensayos = Arrays.asList(
                ensayo("2026-12-08", todos, ana, pepe),
                ensayo("2026-12-01", Arrays.asList(ana, luis), ana, luis),
                ensayo("2026-11-24", Arrays.asList(ana, luis), luis));
        List<Historial.Asistencia> cuentas = Historial.porCostalero(ensayos, todos);

        // Ana y Luis empatan a 2 de 3 y van por nombre; Pepe no ha faltado desde que entró
        assertEquals("Ana", cuentas.get(0).costalero.getNombre());
        assertEquals(2, cuentas.get(0).vino());
        assertEquals(3, cuentas.get(0).total);
        assertEquals(0, cuentas.get(0).faltasSeguidas);
        assertEquals(Collections.singletonList("2026-11-24"), cuentas.get(0).faltas);
        assertEquals("Luis", cuentas.get(1).costalero.getNombre());
        assertEquals(1, cuentas.get(1).faltasSeguidas);
        assertEquals("Pepe", cuentas.get(2).costalero.getNombre());
        assertEquals(1, cuentas.get(2).total);
    }

    @Test
    public void primeroQuienMasFalta_yAlFinalQuienNoTieneEnsayos() {
        List<Costalero> antiguos = Arrays.asList(ana, luis);
        List<Ensayo> ensayos = Arrays.asList(
                ensayo("2026-12-08", antiguos, ana), ensayo("2026-12-01", antiguos, ana));
        List<Historial.Asistencia> cuentas = Historial.porCostalero(ensayos, Arrays.asList(pepe, ana, luis));
        assertEquals("Luis", cuentas.get(0).costalero.getNombre());
        assertEquals(2, cuentas.get(0).faltasSeguidas);
        assertEquals("Ana", cuentas.get(1).costalero.getNombre());
        assertEquals("Pepe", cuentas.get(2).costalero.getNombre());
        assertEquals(0, cuentas.get(2).total);
    }

    @Test
    public void laTemporadaEmpiezaDespuesDelUltimoParon() {
        List<Ensayo> ensayos = new ArrayList<>();
        for (String dia : new String[]{"2027-01-20", "2026-12-08", "2026-11-10", "2026-03-28", "2026-02-01"}) {
            ensayos.add(guardado(dia, 0));
        }
        List<Ensayo> temporada = Historial.temporada(ensayos);
        assertEquals(3, temporada.size());
        assertEquals("2026-11-10", temporada.get(2).fecha);
        assertTrue(Historial.temporada(Collections.emptyList()).isEmpty());
    }

    private static long hora(@NonNull String dia, int hora) {
        long utc = Fechas.aUtc(dia) + hora * HORA_MS;
        return utc - MADRID.getOffset(utc);
    }

    private Ensayo guardado(@NonNull String fecha, long cuando) {
        return new Ensayo(fecha, cuando, Collections.singletonMap("1", "Ana"), Collections.singletonList("1"));
    }

    private static Ensayo ensayo(@NonNull String fecha, @NonNull List<Costalero> gente, @NonNull Costalero... vinieron) {
        List<Costalero> lista = new ArrayList<>();
        for (Costalero c : gente) lista.add(c.conAsistencia(Arrays.asList(vinieron).contains(c)));
        return Ensayo.de(fecha, 0, lista);
    }
}
