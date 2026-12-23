package com.example.trabajadera.logica;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;

import org.junit.Test;

public class TelefonosTest {

    @Test
    public void seGuardaSinAdornos() {
        assertEquals("612345678", Telefonos.limpiar(" 612 34 56 78 "));
        assertEquals("+34612345678", Telefonos.limpiar("+34 612-345-678"));
        assertEquals("", Telefonos.limpiar(""));
        assertEquals("", Telefonos.limpiar(null));
    }

    @Test
    public void esOpcional_peroSiSeEscribeTieneQueParecerUnTelefono() {
        assertTrue(Telefonos.valido(""));
        assertTrue(Telefonos.valido("612 345 678"));
        assertTrue(Telefonos.valido("+34 (612) 345.678"));
        assertFalse(Telefonos.valido("no tiene"));
        assertFalse(Telefonos.valido("12345"));
        assertFalse(Telefonos.valido("1234567890123456"));
        assertFalse(Telefonos.valido("612+345678"));
    }

    @Test
    public void paraWhatsApp_llevaElPrefijoDelPais() {
        assertEquals("34612345678", Telefonos.internacional("612 345 678"));
        assertEquals("34612345678", Telefonos.internacional("0034 612 345 678"));
        assertEquals("351912345678", Telefonos.internacional("+351 912 345 678"));
        assertEquals("", Telefonos.internacional(""));
    }

    @Test
    public void paraVerlo_deTresEnTres() {
        assertEquals("612 345 678", Telefonos.paraVer("612345678"));
        assertEquals("+34612345678", Telefonos.paraVer("+34612345678"));
    }

    @Test
    public void elCostalero_loGuardaLimpio_yCuentaAlComparar() {
        Costalero c = new Costalero("Ana", "Ruiz", 170);
        assertEquals("", c.getTelefono());
        c.setTelefono("612 34 56 78");
        assertEquals("612345678", c.getTelefono());
        assertEquals("612345678", c.copia().getTelefono());

        Costalero otro = c.copia();
        otro.setTelefono("699 000 111");
        assertFalse(c.igualQue(otro));
        c.corregir(otro);
        assertTrue(c.igualQue(otro));
    }
}
