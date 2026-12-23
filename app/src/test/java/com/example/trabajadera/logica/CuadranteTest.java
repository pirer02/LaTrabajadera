package com.example.trabajadera.logica;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.PasarLista.PositionCell;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class CuadranteTest {

    private static Costalero costalero(String nombre, double altura) {
        return new Costalero(nombre, "Prueba", altura);
    }

    private static List<Costalero> cuadrilla(int cuantos) {
        List<Costalero> lista = new ArrayList<>();
        for (int i = 0; i < cuantos; i++) lista.add(costalero("C" + i, 160 + i));
        return lista;
    }

    private static Costalero enPuesto(String nombre, int puesto, int puestosPorFila) {
        Costalero c = costalero(nombre, 170);
        c.ponerEn((puesto - 1) / puestosPorFila, (puesto - 1) % puestosPorFila, puesto);
        return c;
    }

    /** Todos están exactamente una vez, y lo que dice cada costalero coincide con su celda. */
    private static void comprobarQueNadieSePierde(Cuadrante c, List<Costalero> todos) {
        Set<String> vistos = new HashSet<>();
        for (List<PositionCell> fila : c.filas()) {
            for (PositionCell celda : fila) {
                assertSame(celda, c.celda(celda.posicionAbs));
                if (celda.isEmpty()) continue;
                assertTrue("repetido", vistos.add(celda.costalero.getId()));
                assertEquals(celda.posicionAbs, celda.costalero.getPosicionAbs());
                assertEquals(celda.fila, celda.costalero.getFila());
                assertEquals(celda.columna, celda.costalero.getColumna());
            }
        }
        for (Costalero f : c.fuera()) {
            assertTrue("repetido", vistos.add(f.getId()));
            assertEquals(Costalero.SIN_PUESTO, f.getPosicionAbs());
        }
        assertEquals(todos.size(), vistos.size());
    }

    @Test
    public void porAltura_losMasAltosDelanteYDeFueraHaciaElCentro() {
        List<Costalero> diez = cuadrilla(10); // alturas 160..169
        Cuadrante c = new Cuadrante(2, 5);
        c.colocarPorAltura(diez);
        double[][] esperado = {{169, 167, 165, 166, 168}, {164, 162, 160, 161, 163}};
        for (int f = 0; f < 2; f++) {
            for (int i = 0; i < 5; i++) {
                assertEquals(esperado[f][i], c.filas().get(f).get(i).costalero.getAltura(), 0);
            }
        }
        comprobarQueNadieSePierde(c, diez);
    }

    @Test
    public void porAltura_cuentaElSuplemento() {
        Costalero bajo = costalero("Bajo", 165);
        bajo.setSuplementos(10);
        Costalero alto = costalero("Alto", 170);
        Cuadrante c = new Cuadrante(1, 5);
        c.colocarPorAltura(Arrays.asList(alto, bajo));
        assertSame(bajo, c.celda(1).costalero);
    }

    @Test
    public void porAltura_quienNoCabeQuedaFuera() {
        List<Costalero> doce = cuadrilla(12);
        Cuadrante c = new Cuadrante(2, 5);
        c.colocarPorAltura(doce);
        assertEquals(10, c.ocupados());
        assertEquals(2, c.fuera().size());
        assertEquals(161, c.fuera().get(0).getAltura(), 0);
        comprobarQueNadieSePierde(c, doce);
    }

    @Test
    public void guardados_cadaUnoASuPuesto() {
        Costalero a = enPuesto("A", 7, 5);
        Costalero b = enPuesto("B", 2, 5);
        Cuadrante c = new Cuadrante(2, 5);
        c.colocarGuardados(Arrays.asList(a, b));
        assertSame(a, c.celda(7).costalero);
        assertSame(b, c.celda(2).costalero);
    }

    @Test
    public void guardados_puestoRepetidoOInexistenteVaAlPrimerHueco() {
        Costalero primero = enPuesto("A", 1, 5);
        Costalero repetido = enPuesto("B", 1, 5);
        Costalero imposible = enPuesto("C", 99, 5);
        Costalero nuevo = costalero("D", 170);
        List<Costalero> todos = Arrays.asList(primero, repetido, imposible, nuevo);
        Cuadrante c = new Cuadrante(1, 5);
        c.colocarGuardados(todos);
        assertSame(primero, c.celda(1).costalero);
        assertSame(repetido, c.celda(2).costalero);
        assertSame(imposible, c.celda(3).costalero);
        assertSame(nuevo, c.celda(4).costalero);
        comprobarQueNadieSePierde(c, todos);
    }

    @Test
    public void intercambiar_conOtroYConUnHueco() {
        List<Costalero> dos = cuadrilla(2);
        Cuadrante c = new Cuadrante(1, 5);
        c.colocarGuardados(dos);
        c.intercambiar(c.celda(1), c.celda(2));
        assertSame(dos.get(1), c.celda(1).costalero);
        c.intercambiar(c.celda(1), c.celda(5));
        assertNull(c.celda(1).costalero);
        assertEquals(5, dos.get(1).getPosicionAbs());
        comprobarQueNadieSePierde(c, dos);
    }

    @Test
    public void sustituir_quienSalePasaAEstarFuera() {
        List<Costalero> seis = cuadrilla(6);
        Cuadrante c = new Cuadrante(1, 5);
        c.colocarPorAltura(seis);
        Costalero entra = c.fuera().get(0);
        Costalero sale = c.celda(3).costalero;
        c.sustituir(c.celda(3), entra);
        assertSame(entra, c.celda(3).costalero);
        assertEquals(Collections.singletonList(sale), c.fuera());
        comprobarQueNadieSePierde(c, seis);
    }

    @Test
    public void moverTrabajadera_renumeraATodos() {
        List<Costalero> quince = cuadrilla(15);
        Cuadrante c = new Cuadrante(3, 5);
        c.colocarPorAltura(quince);
        Costalero primeroDeLaPrimera = c.celda(1).costalero;
        c.moverTrabajadera(0, 2);
        assertEquals(11, primeroDeLaPrimera.getPosicionAbs());
        assertEquals(2, primeroDeLaPrimera.getFila());
        comprobarQueNadieSePierde(c, quince);
    }

    @Test
    public void moverTrabajadera_ignoraPosicionesImposibles() {
        Cuadrante c = new Cuadrante(3, 5);
        c.moverTrabajadera(-1, 2);
        c.moverTrabajadera(0, 3);
        assertEquals(3, c.filas().size());
    }

    @Test
    public void pasosAntiguosSinTrabajaderas() {
        assertEquals(1, Cuadrante.trabajaderasPara(0, 5, Collections.emptyList()));
        assertEquals(3, Cuadrante.trabajaderasPara(0, 5, cuadrilla(11)));
        assertEquals(4, Cuadrante.trabajaderasPara(0, 5, Collections.singletonList(enPuesto("A", 18, 5))));
        assertEquals(7, Cuadrante.trabajaderasPara(7, 5, cuadrilla(11)));
    }

    @Test
    public void mezclaLargaDeCambios_nuncaPierdeANadie() {
        Random azar = new Random(7);
        List<Costalero> todos = cuadrilla(33);
        Cuadrante c = new Cuadrante(5, 5);
        c.colocarPorAltura(todos);
        for (int i = 0; i < 2000; i++) {
            PositionCell a = c.celda(1 + azar.nextInt(25));
            PositionCell b = c.celda(1 + azar.nextInt(25));
            switch (azar.nextInt(3)) {
                case 0: c.intercambiar(a, b); break;
                case 1: c.sustituir(a, c.fuera().get(azar.nextInt(c.fuera().size()))); break;
                default: c.moverTrabajadera(azar.nextInt(5), azar.nextInt(5));
            }
        }
        comprobarQueNadieSePierde(c, todos);
        c.colocarGuardados(todos);
        comprobarQueNadieSePierde(c, todos);
    }
}
