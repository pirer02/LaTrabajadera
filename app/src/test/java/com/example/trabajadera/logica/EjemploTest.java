package com.example.trabajadera.logica;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.datos.Tramo;

import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class EjemploTest {

    @Test
    public void unaCuadrillaConGenteDeSobra_yDatosValidos() {
        List<Costalero> gente = Ejemplo.costaleros();
        assertEquals(Ejemplo.GENTE, gente.size());
        assertTrue(gente.size() > Ejemplo.TRABAJADERAS * Cuadrante.PUESTOS_POR_DEFECTO);
        Set<String> nombres = new HashSet<>();
        Set<Double> alturas = new HashSet<>();
        for (Costalero c : gente) {
            assertTrue(nombres.add(c.getNombreCompleto()));
            alturas.add(c.getAltura());
            assertEquals(0, Validador.texto(c.getNombre()));
            assertEquals(0, Validador.texto(c.getApellido()));
            assertEquals(0, Validador.altura(Formato.numero(c.getAltura())));
            // Nunca un teléfono inventado: podría ser de alguien de verdad
            assertEquals("", c.getTelefono());
        }
        assertTrue("alturas variadas", alturas.size() > 15);
        assertEquals(Ejemplo.TRABAJADERAS, Ejemplo.paso().getTrabajaderas());
    }

    @Test
    public void susRelevos_tienenHoraYVanEnOrden() {
        List<String> horas = new ArrayList<>();
        for (Tramo t : Ejemplo.tramos("cuadrilla_1")) {
            assertEquals("cuadrilla_1", t.idCuadrilla);
            horas.add(t.hora);
        }
        int[] horario = PlanSalida.horario(horas);
        for (int i = 1; i < horario.length; i++) assertTrue(horario[i] > horario[i - 1]);
    }
}
