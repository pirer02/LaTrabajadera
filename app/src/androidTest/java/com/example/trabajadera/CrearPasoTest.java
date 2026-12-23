package com.example.trabajadera;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.hasDescendant;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertEquals;

import androidx.annotation.NonNull;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.trabajadera.PasarLista.Paso;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class CrearPasoTest extends PruebaDePantalla {

    @Test
    public void dePrincipioAFin_seGuardaTodo() {
        entrarConSesion();
        rellenarDatos("1", "6");
        pulsarBoton(R.id.botonContinuar);
        pulsarBoton(R.id.botonAnadir);
        rellenarCostalero("Pepe", "Vela", "160");
        pulsarBoton(R.id.botonOtro);
        rellenarCostalero("Ana", "Ruiz", "180,5");
        pulsarBoton(R.id.botonGuardar);
        pulsarBoton(R.id.botonContinuar);
        // La más alta, delante
        onView(enElMapa("Puesto 1, Ana Ruiz, 180,5 cm")).check(matches(isDisplayed()));
        pulsarBoton(R.id.botonGuardar);
        pulsarBoton(R.id.botonCuadrilla);
        pulsarBoton(R.id.botonGuardar);
        seVe("Esperanza");

        Paso paso = pasos.pasos.values().iterator().next();
        assertEquals("Misterio", paso.getTipoPaso());
        assertEquals("Triana", paso.getHermandad());
        assertEquals(1, paso.getTrabajaderas());
        assertEquals(6, paso.getCostaleros());
        assertEquals(2, pasos.cuadrillas.get(paso.getId()).size());
        assertEquals(2, pasos.cuadrilla(paso.getId()).costaleros.size());
        assertEquals(180.5, guardado(paso.getId(), "Ana").getAltura(), 0);
        assertEquals(1, guardado(paso.getId(), "Ana").getPosicionAbs());
    }

    @Test
    public void girarElTelefono_noPierdeNada() {
        entrarConSesion();
        rellenarDatos("1", "6");
        pantalla.recreate();
        onView(withId(R.id.nombre)).check(matches(withText("Esperanza")));
        pulsarBoton(R.id.botonContinuar);
        pulsarBoton(R.id.botonAnadir);
        rellenarCostalero("Pepe", "Vela", "160");
        pulsarBoton(R.id.botonGuardar);
        pantalla.recreate();
        seVe("Pepe Vela");
        pulsarBoton(R.id.botonContinuar);
        pantalla.recreate();
        onView(enElMapa("Puesto 1, Pepe Vela, 160 cm")).check(matches(isDisplayed()));
    }

    @Test
    public void tocarAUnCostalero_permiteCorregirlo() {
        entrarConSesion();
        rellenarDatos("1", "6");
        pulsarBoton(R.id.botonContinuar);
        pulsarBoton(R.id.botonAnadir);
        rellenarCostalero("Pepe", "Bela", "160");
        pulsarBoton(R.id.botonGuardar);
        fila("Pepe Bela").perform(click());
        escribir(R.id.apellidos, "Vela");
        escribir(R.id.altura, "168");
        pulsarBoton(R.id.botonGuardar);
        fila("Pepe Vela").check(matches(hasDescendant(withText("168 cm"))));
        pulsarBoton(R.id.botonContinuar);
        onView(enElMapa("Puesto 1, Pepe Vela, 168 cm")).check(matches(isDisplayed()));
    }

    @Test
    public void datosQueNoTienenSentido_noDejanSeguir() {
        entrarConSesion();
        rellenarDatos("9", "6");
        pulsarBoton(R.id.botonContinuar);
        seVe(R.string.error_trabajaderas);
    }

    private static void rellenarDatos(@NonNull String trabajaderas, @NonNull String costaleros) {
        pulsarBoton(R.id.botonNuevo);
        pulsarBoton(R.id.tipoMisterio);
        escribir(R.id.nombre, "Esperanza");
        escribir(R.id.hermandad, "Triana");
        escribir(R.id.ciudad, "Sevilla");
        escribir(R.id.capataz, "Manuel");
        escribir(R.id.trabajaderas, trabajaderas);
        escribir(R.id.costaleros, costaleros);
    }

    private static void rellenarCostalero(@NonNull String nombre, @NonNull String apellidos,
                                          @NonNull String altura) {
        escribir(R.id.nombre, nombre);
        escribir(R.id.apellidos, apellidos);
        escribir(R.id.altura, altura);
    }
}
