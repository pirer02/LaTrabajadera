package com.example.trabajadera;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.trabajadera.datos.Tramo;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;
import java.util.List;

@RunWith(AndroidJUnit4.class)
public class RelevosTest extends PruebaDePantalla {

    private String paso;

    private void abrirRelevos() {
        paso = ponerPaso();
        entrarConSesion();
        menuDelPaso(R.string.relevos);
    }

    @Test
    public void sinTramos_explicaParaQueSirve() {
        abrirRelevos();
        seVe(R.string.relevos_vacio_titulo);
    }

    @Test
    public void unTramoNuevo_seGuarda() {
        abrirRelevos();
        pulsar(R.string.anadir_tramo);
        escribir(R.id.lugar, "Salida");
        escribir(R.id.hora, "19:30");
        escribir(R.id.nota, "Pateros los de siempre");
        pulsarBoton(R.id.botonGuardar);
        seVe("Salida");
        List<Tramo> tramos = pasos.relevos.get(paso);
        assertEquals(1, tramos.size());
        assertEquals("19:30", tramos.get(0).hora);
        assertEquals("Pateros los de siempre", tramos.get(0).nota);
        assertEquals("Con una sola cuadrilla no se elige", "", tramos.get(0).idCuadrilla);
    }

    @Test
    public void sinLugar_noSeGuarda() {
        abrirRelevos();
        pulsar(R.string.anadir_tramo);
        pulsarBoton(R.id.botonGuardar);
        seVe(R.string.error_campo_vacio);
        assertTrue(pasos.relevos.isEmpty());
    }

    @Test
    public void unTramoEliminado_vuelveConDeshacer() {
        paso = ponerPaso();
        pasos.relevos.put(paso, Arrays.asList(new Tramo("Salida", "19:30", "", ""),
                new Tramo("Campana", "22:00", "", "")));
        entrarConSesion();
        menuDelPaso(R.string.relevos);
        fila("Campana").perform(click());
        pulsarBoton(R.id.botonEliminar);
        seVe(R.string.tramo_eliminado);
        assertEquals(1, pasos.relevos.get(paso).size());
        pulsar(R.string.deshacer);
        seVe("Campana");
        assertEquals("Campana", pasos.relevos.get(paso).get(1).lugar);
    }

    @Test
    public void cambiarUnTramo_loSustituyeEnSuSitio() {
        paso = ponerPaso();
        pasos.relevos.put(paso, Arrays.asList(new Tramo("Salida", "", "", ""),
                new Tramo("Campana", "", "", "")));
        entrarConSesion();
        menuDelPaso(R.string.relevos);
        fila("Salida").perform(click());
        cambiarTexto("Salida", "Salida del templo");
        pulsarBoton(R.id.botonGuardar);
        seVe("Salida del templo");
        onView(withText("Salida")).check(doesNotExist());
        assertEquals("Salida del templo", pasos.relevos.get(paso).get(0).lugar);
        assertEquals("Campana", pasos.relevos.get(paso).get(1).lugar);
    }
}
