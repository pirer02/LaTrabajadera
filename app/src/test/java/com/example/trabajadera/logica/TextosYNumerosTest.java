package com.example.trabajadera.logica;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.R;

import org.junit.Test;

import java.util.Locale;

public class TextosYNumerosTest {

    @Test
    public void numeros_conComaSeaCualSeaElIdiomaDelTelefono() {
        Locale anterior = Locale.getDefault();
        try {
            for (Locale idioma : new Locale[]{Locale.US, new Locale("es", "ES"), new Locale("ar", "EG")}) {
                Locale.setDefault(idioma);
                assertEquals("175", Formato.numero(175));
                assertEquals("1,5", Formato.numero(1.5));
                assertEquals("0,25 cm", Formato.cm(0.25));
                assertEquals("66\u00a0%", Formato.porcentaje(23, 35));
            }
        } finally {
            Locale.setDefault(anterior);
        }
    }

    @Test
    public void numeros_sinRestosDeComaFlotante() {
        Costalero c = new Costalero("Juan", "Pérez", 170.1);
        c.setSuplementos(1.1f); // 1.10000002384...
        assertEquals("171,2", Formato.numero(c.getAlturaTotal()));
        assertEquals(1.1, c.getSuplementos(), 0);
    }

    @Test
    public void leer_aceptaComaYPunto() {
        assertEquals(175.5, Formato.leer("175,5"), 0);
        assertEquals(175.5, Formato.leer(" 175.5 "), 0);
        assertEquals(175, Formato.leer("175,"), 0);
        assertEquals(0.5, Formato.leer(",5"), 0);
        for (String malo : new String[]{"", " ", ",", "abc", "-3", "1,2,3", "1e5", "99999"}) {
            assertNull(malo, Formato.leer(malo));
        }
        assertNull(Formato.leer(null));
    }

    @Test
    public void buscar_sinTildesNiMayusculasYEnCualquierOrden() {
        assertTrue(Textos.coincide("jose", "José Luis Muñoz"));
        assertTrue(Textos.coincide("muñoz jo", "José Luis Muñoz"));
        assertTrue(Textos.coincide("  ", "lo que sea"));
        assertTrue(Textos.coincide("macarena sevilla", "La Macarena", "Sevilla"));
        assertFalse(Textos.coincide("pepe", "José Luis"));
    }

    @Test
    public void limpiar_quitaEspaciosSobrantes() {
        assertEquals("Juan Luis", Textos.limpiar("  Juan \t Luis "));
        assertEquals("", Textos.limpiar(null));
    }

    @Test
    public void primerApellido_conSusParticulas() {
        assertEquals("Pérez", Textos.primerApellido("Pérez Gómez"));
        assertEquals("de la Torre", Textos.primerApellido("de la Torre Gil"));
        assertEquals("Gil", Textos.primerApellido("Gil"));
        assertEquals("", Textos.primerApellido(""));
    }

    @Test
    public void altura() {
        assertEquals(0, Validador.altura("175,5"));
        assertEquals(R.string.error_campo_vacio, Validador.altura(" "));
        for (String mala : new String[]{"1,75", "99", "251", "alto"}) {
            assertEquals(mala, R.string.error_altura, Validador.altura(mala));
        }
    }

    @Test
    public void entero() {
        assertEquals(5, Validador.entero(" 5 ", 1, 8));
        for (String malo : new String[]{"", "0", "9", "5,5", "-1", "99999999999"}) {
            assertEquals(malo, -1, Validador.entero(malo, 1, 8));
        }
    }
}
