package com.example.trabajadera;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.hasDescendant;
import static androidx.test.espresso.matcher.ViewMatchers.isEnabled;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import androidx.lifecycle.SavedStateHandle;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.PasarLista.EnsayoViewModel;
import com.example.trabajadera.datos.Ensayo;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@RunWith(AndroidJUnit4.class)
public class HistorialPantallaTest extends PruebaDePantalla {

    private String paso;

    @Test
    public void unEnsayo_seCorrige() {
        abrirHistorial();
        fila("Vinieron 2 de 3").perform(click());
        seVe("Martes 8 de diciembre");
        fila("Luis Gil").perform(click());
        pulsarBoton(R.id.botonGuardar);
        seVe(R.string.ensayo_guardado);
        fila("Vino 1 de 3").check(matches(hasDescendant(withText("33\u00a0%"))));
        assertEquals("Ana Ruiz", vinieron(paso, "2026-12-08"));
        assertTrue("Las marcas de la última lista no cambian", guardado(paso, "Luis").isAsistencia());
    }

    @Test
    public void unEnsayo_seElimina() {
        abrirHistorial();
        fila("Vinieron 3 de 3").perform(click());
        onView(withContentDescription(R.string.eliminar)).perform(click());
        onView(withId(android.R.id.button1)).perform(click());
        seVe(R.string.ensayo_eliminado);
        assertEquals(Collections.singleton("2026-12-08"), pasos.cuadrilla(paso).ensayos.keySet());
    }

    @Test
    public void porCostalero_seVeQuienFaltaYQueDias() {
        abrirHistorial();
        pulsarBoton(R.id.verCostaleros);
        seVe("2 ensayos desde el 1 dic");
        fila("Pepe Vela").check(matches(hasDescendant(withText("Vino a 1 de 2 · faltó al último"))));
        escribir(R.id.busqueda, "pepe");
        fila("Pepe Vela").perform(click());
        seVe("Faltó a un ensayo");
        onView(withText("Martes 8 de diciembre")).perform(click());
        fila("Pepe Vela").perform(click());
        pulsarBoton(R.id.botonGuardar);
        assertEquals("Ana Ruiz, Luis Gil, Pepe Vela", vinieron(paso, "2026-12-08"));
        onView(withId(R.id.vistas)).check(matches(hasDescendant(withText(R.string.ensayos))));
    }

    @Test
    public void unEnsayoOlvidado_seAnade() {
        abrirHistorial();
        pulsarBoton(R.id.botonAnadir);
        // "Aceptar", y no "OK", aunque el teléfono esté en inglés
        onView(withId(com.google.android.material.R.id.confirm_button))
                .check(matches(withText("Aceptar"))).perform(click()); // hoy
        onView(withId(R.id.botonGuardar)).check(matches(not(isEnabled())));
        pulsarBoton(R.id.botonTodos);
        pulsarBoton(R.id.botonGuardar);
        seVe(R.string.ensayo_guardado);
        assertEquals("Ana Ruiz, Luis Gil, Pepe Vela", vinieron(paso, hoy()));
        assertEquals(3, pasos.cuadrilla(paso).ensayos.size());
    }

    @Test
    public void loCambiadoEnElHistorial_seVeAlVolverALaLista() {
        paso = ponerPaso();
        ponerEnsayo(paso, hoy(), "Ana");
        entrarConSesion();
        fila("Gran Poder").perform(click());
        onView(withContentDescription(R.string.historial)).perform(click());
        fila("Vino 1 de 3").perform(click());
        pulsarBoton(R.id.botonTodos);
        pulsarBoton(R.id.botonGuardar);
        seVe(R.string.ensayo_guardado);
        pressBack();
        seVe("Presentes: 3 de 3");
    }

    @Test
    public void sinEnsayos_seExplicaComoEmpezar() {
        ponerPaso();
        entrarConSesion();
        menuDelPaso(R.string.historial);
        seVe(R.string.historial_vacio_titulo);
        seVeBoton(R.id.botonAnadir);
    }

    @Test
    public void cambiarDeDia_mueveElEnsayoSinPisarOtro() {
        paso = ponerPaso();
        ponerEnsayo(paso, "2026-12-08", "Ana");
        Ensayo ensayo = pasos.cuadrilla(paso).ensayos.get("2026-12-08");
        Map<String, Object> argumentos = new HashMap<>();
        argumentos.put("idPaso", paso);
        argumentos.put("idCuadrilla", "cuadrilla_1");
        argumentos.put("ensayo", ensayo);
        argumentos.put("fecha", ensayo.fecha);
        argumentos.put("gente", new ArrayList<Costalero>(
                ensayo.gente(new ArrayList<>(pasos.cuadrilla(paso).costaleros.values()))));
        argumentos.put("ocupadas", new ArrayList<>(Collections.singletonList("2026-12-01")));
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            EnsayoViewModel modelo = new EnsayoViewModel(new SavedStateHandle(argumentos));
            assertFalse(modelo.cambiarFecha("2026-12-01"));
            assertFalse(modelo.hayCambios());
            assertTrue(modelo.cambiarFecha("2026-12-07"));
            assertTrue(modelo.hayCambios());
            modelo.guardar();
            assertFalse(modelo.hayCambios());
        });
        assertEquals(Collections.singleton("2026-12-07"), pasos.cuadrilla(paso).ensayos.keySet());
        assertEquals("Ana Ruiz", vinieron(paso, "2026-12-07"));
    }

    /** Dos ensayos: el día 1 vinieron todos; el día 8 faltó Pepe. */
    private void abrirHistorial() {
        paso = ponerPaso();
        ponerEnsayo(paso, "2026-12-01", "Ana", "Luis", "Pepe");
        ponerEnsayo(paso, "2026-12-08", "Ana", "Luis");
        entrarConSesion();
        menuDelPaso(R.string.historial);
    }
}
