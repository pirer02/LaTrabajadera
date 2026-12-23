package com.example.trabajadera.logica;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.datos.Ensayo;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TemporadasTest {

    private static final List<String> NINGUNA = Collections.emptyList();

    /** Del más reciente al más antiguo, como llegan de la base de datos. */
    private static List<Ensayo> ensayos(String... fechas) {
        List<Ensayo> lista = new ArrayList<>();
        for (String f : fechas) {
            lista.add(new Ensayo(f, 0, Collections.singletonMap("a", "Ana"), Collections.singleton("a")));
        }
        return lista;
    }

    private static String fechas(List<Ensayo> lista) {
        List<String> s = new ArrayList<>();
        for (Ensayo e : lista) s.add(e.fecha);
        return String.join(",", s);
    }

    @Test
    public void sinMarcas_unParonDeTresMesesLasSepara() {
        List<Historial.Temporada> t = Historial.temporadas(
                ensayos("2026-03-20", "2026-03-01", "2026-02-10", "2025-03-30", "2025-03-01"), NINGUNA);
        assertEquals(2, t.size());
        assertEquals("Temporada 2026", t.get(0).nombre);
        assertEquals("2026-02-10", t.get(0).desde);
        assertEquals("2026-03-20,2026-03-01,2026-02-10", fechas(t.get(0).ensayos));
        assertEquals("Temporada 2025", t.get(1).nombre);
        assertEquals("2025-03-01", t.get(1).desde);
    }

    @Test
    public void laMarcaDelCapataz_separaAunqueNoHayaParon() {
        List<Historial.Temporada> t = Historial.temporadas(
                ensayos("2026-06-10", "2026-05-20", "2026-03-28", "2026-03-01"), Arrays.asList("2026-05-01"));
        assertEquals(2, t.size());
        assertEquals("2026-05-01", t.get(0).desde);
        assertEquals("2026-06-10,2026-05-20", fechas(t.get(0).ensayos));
        // Dos en el mismo año: se distinguen por desde cuándo
        assertEquals("Temporada 2026 (desde el 1 may)", t.get(0).nombre);
        assertEquals("Temporada 2026 (desde el 1 mar)", t.get(1).nombre);
    }

    @Test
    public void recienEmpezada_estaVacia_yLaAnteriorSigueAhi() {
        List<Ensayo> lista = ensayos("2026-03-28", "2026-03-01");
        List<String> marcas = Arrays.asList("2026-09-15");
        List<Historial.Temporada> t = Historial.temporadas(lista, marcas);
        assertEquals(2, t.size());
        assertTrue(t.get(0).ensayos.isEmpty());
        assertEquals("2026-09-15", t.get(0).desde);
        assertEquals(2, t.get(1).ensayos.size());
        assertTrue(Historial.temporada(lista, marcas).isEmpty());
    }

    @Test
    public void unEnsayoDelMismoDiaDeLaMarca_esDeLaNueva() {
        List<Historial.Temporada> t = Historial.temporadas(ensayos("2026-09-15", "2026-08-01"),
                Arrays.asList("2026-09-15"));
        assertEquals("2026-09-15", fechas(t.get(0).ensayos));
        assertEquals("2026-08-01", fechas(t.get(1).ensayos));
    }

    @Test
    public void marcasRaras_seIgnoran() {
        List<Historial.Temporada> t = Historial.temporadas(ensayos("2026-03-20", "2026-03-01"),
                Arrays.asList("ayer", null, "2026-13-45x"));
        assertEquals(1, t.size());
        assertTrue(Historial.temporadas(new ArrayList<>(), NINGUNA).isEmpty());
    }

    @Test
    public void losAnterioresAUnDia_sonSoloLosDeSuTemporada() {
        List<Ensayo> lista = ensayos("2026-03-20", "2026-03-13", "2026-03-06");
        assertEquals("2026-03-20,2026-03-13,2026-03-06", fechas(Historial.antesDe("2026-03-27", lista, NINGUNA)));
        // El del mismo día es el que se está pasando: no cuenta
        assertEquals("2026-03-13,2026-03-06", fechas(Historial.antesDe("2026-03-20", lista, NINGUNA)));
        assertEquals("2026-03-20", fechas(Historial.antesDe("2026-03-27", lista, Arrays.asList("2026-03-15"))));
        assertTrue(Historial.antesDe("2026-12-01", lista, NINGUNA).isEmpty());
    }

    @Test
    public void faltasSeguidas_desdeElUltimoEnElQueEstaba() {
        Costalero ana = new Costalero("Ana", "Ruiz", 170);
        Costalero luis = new Costalero("Luis", "Gil", 175);
        Costalero pepe = new Costalero("Pepe", "Vela", 180);
        Map<String, String> los3 = new HashMap<>();
        for (Costalero c : Arrays.asList(ana, luis, pepe)) los3.put(c.getId(), c.getNombreCompleto());
        Map<String, String> sinPepe = new HashMap<>(los3);
        sinPepe.remove(pepe.getId());
        List<Ensayo> lista = Arrays.asList(
                new Ensayo("2026-03-20", 0, los3, Collections.singleton(pepe.getId())),
                new Ensayo("2026-03-13", 0, los3, Arrays.asList(luis.getId(), pepe.getId())),
                new Ensayo("2026-03-06", 0, sinPepe, Collections.singleton(luis.getId())));
        Map<String, Integer> faltas = Historial.faltasSeguidas(lista, Arrays.asList(ana, luis, pepe));
        assertEquals(Integer.valueOf(3), faltas.get(ana.getId()));
        assertEquals(Integer.valueOf(1), faltas.get(luis.getId()));
        assertTrue(!faltas.containsKey(pepe.getId()));
    }

    @Test
    public void informe_buscaEnOtraCuadrillaLaTemporadaDeLasMismasFechas() {
        List<Historial.Temporada> esta = Historial.temporadas(
                ensayos("2026-03-20", "2026-02-10", "2025-03-30", "2025-03-01"), NINGUNA);
        // La otra empezó más tarde este año y no ensayó el anterior hasta abril
        List<Historial.Temporada> otra = Historial.temporadas(
                ensayos("2026-03-25", "2026-03-01", "2025-04-02"), NINGUNA);
        assertEquals("2026-03-25,2026-03-01", fechas(Historial.coincidente(otra, esta.get(0)).ensayos));
        assertEquals("2025-04-02", fechas(Historial.coincidente(otra, esta.get(1)).ensayos));
    }

    @Test
    public void informe_sinTemporadaEnEsasFechas_ninguna() {
        List<Historial.Temporada> esta = Historial.temporadas(ensayos("2026-03-20", "2026-02-10"), NINGUNA);
        List<Historial.Temporada> otra = Historial.temporadas(ensayos("2024-03-20"), NINGUNA);
        assertNull(Historial.coincidente(otra, esta.get(0)));
    }
}
