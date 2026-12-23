package com.example.trabajadera.logica;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.trabajadera.PasarLista.Paso;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class PlanGratisTest {

    private static Paso paso(String nombre) {
        Paso p = new Paso();
        p.setPaso(nombre);
        return p;
    }

    private static Paso deOtro(String nombre) {
        Paso p = paso(nombre);
        p.setPropietario("otro", "Pepe Vela");
        return p;
    }

    @Test
    public void soloCuentanLosPropios_niLosCompartidosNiElEjemplo() {
        List<Paso> pasos = Arrays.asList(paso("Gran Poder"), deOtro("Esperanza"), paso(Ejemplo.NOMBRE));
        assertEquals(1, PlanGratis.pasosPropios(pasos));
        assertTrue(PlanGratis.puedeCrearPaso(pasos, false));
    }

    @Test
    public void conDosPropios_haceFaltaPremiumParaElTercero() {
        List<Paso> pasos = new ArrayList<>(Arrays.asList(paso("Misterio"), paso("Palio")));
        assertFalse(PlanGratis.puedeCrearPaso(pasos, false));
        assertTrue(PlanGratis.puedeCrearPaso(pasos, true));
    }

    @Test
    public void equipo_hastaDosPersonasSinPremium() {
        assertTrue(PlanGratis.puedeInvitar(0, false));
        assertTrue(PlanGratis.puedeInvitar(1, false));
        assertFalse(PlanGratis.puedeInvitar(2, false));
        assertTrue(PlanGratis.puedeInvitar(25, true));
    }

    @Test
    public void periodosDeGooglePlay_enDias() {
        assertEquals(14, PlanGratis.dias("P14D"));
        assertEquals(14, PlanGratis.dias("P2W"));
        assertEquals(30, PlanGratis.dias("P1M"));
        assertEquals(365, PlanGratis.dias("P1Y"));
        assertEquals(0, PlanGratis.dias("loquesea"));
        assertEquals(0, PlanGratis.dias(null));
    }

    @Test
    public void ahorroDelAnual_frenteADoceMeses() {
        assertEquals(58, PlanGratis.ahorro(14_990_000L, 2_990_000L));
        assertEquals(0, PlanGratis.ahorro(40_000_000L, 2_990_000L));
        assertEquals(0, PlanGratis.ahorro(0, 2_990_000L));
    }
}
