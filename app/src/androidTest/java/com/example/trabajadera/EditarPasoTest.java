package com.example.trabajadera;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.hasDescendant;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import android.view.View;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.trabajadera.PasarLista.Paso;
import com.example.trabajadera.datos.EstadoGuardado;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class EditarPasoTest extends PruebaDePantalla {

    @Test
    public void cambiarLosDatos_yLasCuadrillas() {
        String id = ponerPaso();
        entrarConSesion();
        menuDelPaso(R.string.editar);
        escribir(R.id.nombre, "Señor del Gran Poder");
        pulsarBoton(R.id.tipoPalio);
        escribir(R.id.trabajaderas, "3");
        cambiarTexto("Cuadrilla 1", "Los de abajo");
        pulsarBoton(R.id.botonCuadrilla);
        pantalla.recreate();
        seVe("Los de abajo");
        pulsarBoton(R.id.botonContinuar);
        seVe(R.string.cambios_guardados);
        fila("Señor del Gran Poder").check(matches(hasDescendant(withText("3 trabajaderas"))));

        Paso paso = pasos.pasos.get(id);
        assertEquals(Paso.PALIO, paso.getTipoPaso());
        assertEquals("Manuel", paso.getCapataz());
        assertEquals("Los de abajo", pasos.cuadrilla(id).cuadrilla.nombre);
        assertEquals(3, pasos.cuadrilla(id).costaleros.size());
        assertEquals("Cuadrilla 2", pasos.cuadrillas.get(id).get("cuadrilla_2").cuadrilla.nombre);
    }

    @Test
    public void unaCuadrillaSinNombre_noDejaGuardar() {
        String id = ponerPaso();
        entrarConSesion();
        menuDelPaso(R.string.editar);
        cambiarTexto("Cuadrilla 1", " ");
        pulsarBoton(R.id.botonContinuar);
        seVe(R.string.error_campo_vacio);
        assertEquals("Cuadrilla 1", pasos.cuadrilla(id).cuadrilla.nombre);
    }

    @Test
    public void sinTocarNada_seSaleSinPreguntar() {
        ponerPaso();
        entrarConSesion();
        menuDelPaso(R.string.editar);
        pressBack();
        fila("Gran Poder").check(matches(isDisplayed()));
    }

    @Test
    public void salirConCambios_preguntaAntes() {
        String id = ponerPaso();
        entrarConSesion();
        menuDelPaso(R.string.editar);
        escribir(R.id.trabajaderas, "5");
        pressBack();
        seVe(R.string.descartar_titulo);
        onView(withId(android.R.id.button1)).perform(click());
        fila("Gran Poder").check(matches(hasDescendant(withText("2 trabajaderas"))));
        assertEquals(2, pasos.pasos.get(id).getTrabajaderas());
    }

    @Test
    public void eliminarUnaCuadrilla_preguntaYNoTocaLaOtra() {
        String id = ponerPaso();
        entrarConSesion();
        menuDelPaso(R.string.editar);
        pulsarBoton(R.id.botonCuadrilla);
        pulsarBoton(R.id.botonContinuar);
        esperarSinAviso();
        menuDelPaso(R.string.editar);
        pulsarIcono("Eliminar: Cuadrilla 2");
        seVe(R.string.eliminar_cuadrilla_titulo);
        onView(withId(android.R.id.button1)).perform(click());
        seVe(R.string.cuadrilla_eliminada);
        assertEquals(1, pasos.cuadrillas.get(id).size());
        assertEquals(3, pasos.cuadrilla(id).costaleros.size());
    }

    @Test
    public void laUnicaCuadrillaGuardada_noSePuedeEliminar() {
        ponerPaso();
        entrarConSesion();
        menuDelPaso(R.string.editar);
        pulsarBoton(R.id.botonCuadrilla);
        // La nueva todavía no cuenta: si al final no se guarda, el paso se quedaría sin ninguna
        onView(withContentDescription("Eliminar: Cuadrilla 1")).check(matches(not(isDisplayed())));
        pulsarIcono("Eliminar: Cuadrilla 2");
        onView(withText("Cuadrilla 2")).check(doesNotExist());
    }

    @Test
    public void unPasoSinCuadrillas_seArreglaDesdeEditar() {
        String id = ponerPaso();
        pasos.cuadrillas.get(id).clear();
        entrarConSesion();
        fila("Gran Poder").perform(click());
        seVe(R.string.paso_sin_cuadrillas);
        esperarSinAviso();
        menuDelPaso(R.string.editar);
        pulsarBoton(R.id.botonCuadrilla);
        pulsarBoton(R.id.botonContinuar);
        seVe(R.string.cambios_guardados);
        assertEquals("Cuadrilla 1", pasos.cuadrilla(id).cuadrilla.nombre);
    }

    @Test
    public void mientrasSeGuarda_noSePuedeEscribir() {
        ponerPaso();
        entrarConSesion();
        menuDelPaso(R.string.editar);
        escribir(R.id.capataz, "Antonio");
        View[] campo = new View[1];
        pantalla.onActivity(a -> campo[0] = a.findViewById(R.id.capataz));
        boolean[] sePodia = {true};
        pasos.mientrasGuarda = () -> sePodia[0] = campo[0].isEnabled();
        pulsarBoton(R.id.botonContinuar);
        seVe(R.string.cambios_guardados);
        assertFalse(sePodia[0]);
    }

    @Test
    public void sinConexion_avisaDeQueSeSubiraDespues() {
        ponerPaso();
        entrarConSesion();
        menuDelPaso(R.string.editar);
        escribir(R.id.capataz, "Antonio");
        pasos.resultado = EstadoGuardado.PENDIENTE;
        pulsarBoton(R.id.botonContinuar);
        seVe(R.string.guardado_pendiente);
    }
}
