package com.example.trabajadera.logica;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.logica.EditorMapa.Accion;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class EditorMapaTest {

    private final List<Costalero> todos = new ArrayList<>();

    /** Un paso de una trabajadera de cinco puestos. */
    private EditorMapa editor(int costaleros) {
        for (int i = 0; i < costaleros; i++) todos.add(new Costalero("C" + i, "", 170 - i));
        Cuadrante c = new Cuadrante(1, 5);
        c.colocarGuardados(todos);
        return new EditorMapa(c);
    }

    @Test
    public void dosToques_intercambian() {
        EditorMapa e = editor(3);
        assertEquals(Accion.SELECCION, e.tocar(e.cuadrante().celda(1)));
        assertSame(todos.get(0), e.seleccionado());
        assertTrue(e.seleccionadoConPuesto());
        assertEquals(Accion.CAMBIO, e.tocar(e.cuadrante().celda(3)));
        assertNull(e.seleccionado());
        assertEquals(3, todos.get(0).getPosicionAbs());
        assertEquals(1, todos.get(2).getPosicionAbs());
    }

    @Test
    public void tocarDosVecesAlMismo_loSuelta() {
        EditorMapa e = editor(3);
        e.tocar(e.cuadrante().celda(2));
        e.tocar(e.cuadrante().celda(2));
        assertNull(e.seleccionado());
        assertEquals(2, todos.get(1).getPosicionAbs());
    }

    @Test
    public void huecoSinNadieFuera_noHaceNada() {
        EditorMapa e = editor(3);
        assertEquals(Accion.NADA, e.tocar(e.cuadrante().celda(5)));
        assertNull(e.seleccionado());
    }

    @Test
    public void huecoConGenteFuera_preguntaQuienEntra() {
        EditorMapa e = editor(6);
        e.tocar(e.cuadrante().celda(2));
        e.elegirDeFuera(todos.get(5).getId(), 2); // sale C1 y entra C5
        assertEquals(2, todos.get(5).getPosicionAbs());
        assertEquals(Costalero.SIN_PUESTO, todos.get(1).getPosicionAbs());

        e.cuadrante().celda(4).costalero = null;
        assertEquals(Accion.ELEGIR_QUIEN_ENTRA, e.tocar(e.cuadrante().celda(4)));
        assertEquals(Accion.CAMBIO, e.elegirDeFuera(todos.get(1).getId(), 4));
        assertEquals(4, todos.get(1).getPosicionAbs());
        assertTrue(e.cuadrante().fuera().isEmpty());
    }

    @Test
    public void elegirPrimeroYDespuesElPuesto() {
        EditorMapa e = editor(6);
        assertEquals(Accion.SELECCION, e.elegirDeFuera(todos.get(5).getId(), 0));
        assertFalse(e.seleccionadoConPuesto());
        assertEquals(Accion.CAMBIO, e.tocar(e.cuadrante().celda(1)));
        assertEquals(1, todos.get(5).getPosicionAbs());
        assertSame(todos.get(0), e.cuadrante().fuera().get(0));
    }

    @Test
    public void elegirAlguienQueYaNoEstaFuera_noHaceNada() {
        EditorMapa e = editor(6);
        assertEquals(Accion.NADA, e.elegirDeFuera("no-existe", 1));
        assertEquals(Accion.NADA, e.elegirDeFuera(todos.get(0).getId(), 2));
        assertEquals(1, todos.get(0).getPosicionAbs());
    }

    @Test
    public void ordenar_olvidaLaSeleccion() {
        EditorMapa e = editor(5);
        e.tocar(e.cuadrante().celda(1));
        e.ordenarPorAltura(todos);
        assertNull(e.seleccionado());
        assertEquals(1, todos.get(0).getPosicionAbs());
        assertEquals(5, todos.get(1).getPosicionAbs());
    }
}
