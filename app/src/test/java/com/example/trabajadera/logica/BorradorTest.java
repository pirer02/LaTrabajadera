package com.example.trabajadera.logica;

import static org.junit.Assert.assertEquals;

import androidx.annotation.NonNull;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class BorradorTest {

    private final Costalero ana = new Costalero("Ana", "Ruiz", 180);
    private final Costalero luis = new Costalero("Luis", "Gil", 170);
    private final Costalero pepe = new Costalero("Pepe", "Vela", 160);

    @Test
    public void siNoCambiaNadaFuera_quedaComoSeDejo() {
        assertEquals("Ana 180 vino, Pepe 160", recuperar(
                lista(ana, luis), lista(ana.conAsistencia(true), pepe), lista(ana, luis)));
    }

    @Test
    public void deQuienNoSeHabiaTocado_valeLoDeAhora() {
        assertEquals("Ana 180 vino, Luis 172", recuperar(
                lista(ana, luis), lista(ana.conAsistencia(true), luis), lista(ana, conAltura(luis, 172))));
    }

    @Test
    public void siLosDosTocanAlMismo_valeLoDeAqui() {
        assertEquals("Ana 180 vino", recuperar(
                lista(ana), lista(ana.conAsistencia(true)), lista(conAltura(ana, 185))));
    }

    @Test
    public void elQueAnadeElOtro_entraAunqueAquiNoEstuviera() {
        assertEquals("Ana 180 vino, Pepe 160", recuperar(
                lista(ana), lista(ana.conAsistencia(true)), lista(ana, pepe)));
    }

    @Test
    public void elQueBorraElOtro_noVuelve() {
        assertEquals("Ana 180", recuperar(
                lista(ana, luis), lista(ana, luis.conAsistencia(true)), lista(ana)));
    }

    @Test
    public void elAltaQueYaLlegoAGuardarse_noSeDuplica() {
        assertEquals("Ana 180, Pepe 160 vino", recuperar(
                lista(ana), lista(ana, pepe.conAsistencia(true)), lista(ana, pepe)));
    }

    private static List<Costalero> lista(Costalero... gente) {
        return Arrays.asList(gente);
    }

    private static Costalero conAltura(@NonNull Costalero c, double altura) {
        Costalero otro = c.copia();
        otro.corregir(new Costalero(c.getNombre(), c.getApellido(), altura));
        return otro;
    }

    private static String recuperar(List<Costalero> antes, List<Costalero> borrador, List<Costalero> ahora) {
        StringBuilder texto = new StringBuilder();
        for (Costalero c : Borrador.recuperar(antes, borrador, ahora)) {
            texto.append(texto.length() == 0 ? "" : ", ").append(c.getNombre()).append(' ')
                    .append(Formato.numero(c.getAltura())).append(c.isAsistencia() ? " vino" : "");
        }
        return texto.toString();
    }
}
