package com.example.trabajadera;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.openActionBarOverflowOrOptionsMenu;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.hasDescendant;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import android.content.Context;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.espresso.NoMatchingViewException;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.trabajadera.PasarLista.Paso;
import com.example.trabajadera.datos.Tramo;
import com.example.trabajadera.logica.Ejemplo;
import com.example.trabajadera.logica.Fechas;
import com.example.trabajadera.logica.PlanSalida;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;
import java.util.Collections;
import java.util.TimeZone;

/** Paso de ejemplo, día de salida y avisar a los que faltan. */
@RunWith(AndroidJUnit4.class)
public class NovedadesTest extends PruebaDePantalla {

    private static String textoDe(@StringRes int id) {
        return ApplicationProvider.<Context>getApplicationContext().getString(id);
    }

    /** Las acciones de la barra salen como icono si caben, y si no en el menú de los tres puntos. */
    private static void accion(@StringRes int titulo) {
        SystemClock.sleep(300);
        try {
            onView(allOf(withContentDescription(titulo), isDisplayed())).perform(click());
        } catch (NoMatchingViewException noCabe) {
            openActionBarOverflowOrOptionsMenu(ApplicationProvider.getApplicationContext());
            onView(withText(titulo)).perform(click());
        }
    }

    // ------------------------------------------------------------------ Paso de ejemplo

    @Test
    public void sinPasos_sePuedeProbarConUnoDeEjemplo() {
        entrarConSesion();
        seVe(R.string.ejemplo_probar);
        pulsar(R.string.ejemplo_probar);
        seVe(R.string.ejemplo_creado);
        seVe(Ejemplo.NOMBRE);

        assertEquals(1, pasos.pasos.size());
        Paso paso = pasos.pasos.values().iterator().next();
        assertEquals(Ejemplo.GENTE, pasos.cuadrilla(paso.getId()).costaleros.size());
        assertEquals(Ejemplo.tramos("").size(), pasos.relevos.get(paso.getId()).size());
        assertEquals("cuadrilla_1", pasos.relevos.get(paso.getId()).get(0).idCuadrilla);
    }

    // ------------------------------------------------------------------ Día de salida

    private String conTramos(@NonNull Tramo... tramos) {
        String paso = ponerPaso();
        pasos.relevos.put(paso, Arrays.asList(tramos));
        entrarConSesion();
        menuDelPaso(R.string.relevos);
        accion(R.string.salida);
        return paso;
    }

    @Test
    public void sinHoras_sePasaDeTramoConLosBotones() {
        conTramos(new Tramo("Salida", "", "", "Al salir, de rodillas"), new Tramo("Campana", "", "", ""));
        seVe("AHORA · TRAMO 1 DE 2");
        seVe("Salida");
        seVe("Al salir, de rodillas");
        seVe("SIGUIENTE · TRAMO 2");
        seVe(R.string.salida_sin_horas);

        pulsarBoton(R.id.botonSiguiente);
        seVe("AHORA · TRAMO 2 DE 2");
        seVe(R.string.salida_ultimo);
        pulsarBoton(R.id.botonAnterior);
        seVe("AHORA · TRAMO 1 DE 2");
    }

    @Test
    public void conHoras_sabeQueTramoToca() {
        int ahora = PlanSalida.minutoDe(System.currentTimeMillis(), hoy(), TimeZone.getDefault());
        // De madrugada las horas cambian de día y la cuenta se complica: eso ya lo prueba PlanSalidaTest
        assumeTrue(ahora >= 6 * 60 && ahora <= 22 * 60);
        conTramos(new Tramo("Salida", PlanSalida.hora(ahora - 30), "", ""),
                new Tramo("Campana", PlanSalida.hora(ahora + 45), "", ""));
        seVe("AHORA · TRAMO 1 DE 2");
        seVe(textoDe(R.string.salida_desde).replace("%1$s", PlanSalida.hora(ahora - 30)));
        onView(withId(R.id.cuentaAtras)).check(matches(withText(containsString("dentro de"))));

        // Movido a mano, se puede volver a lo que dice el reloj
        pulsarBoton(R.id.botonSiguiente);
        seVe("AHORA · TRAMO 2 DE 2");
        pulsarBoton(R.id.botonSeguirHora);
        seVe("AHORA · TRAMO 1 DE 2");
    }

    // ------------------------------------------------------------------ Avisar a los que faltan

    @Test
    public void avisar_sinMarcarANadie_pidePrimeroPasarLista() {
        ponerPaso();
        entrarConSesion();
        fila("Gran Poder").perform(click());
        seVe("Presentes: 0 de 3");
        accion(R.string.avisar_ausentes);
        seVe(R.string.avisar_primero_marca);
    }

    @Test
    public void avisar_ensenaSoloALosQueFaltan() {
        String paso = ponerPaso();
        guardado(paso, "Luis").setTelefono("612 345 678");
        entrarConSesion();
        fila("Gran Poder").perform(click());
        fila("Ana Ruiz").perform(click());
        seVe("Presentes: 1 de 3");
        accion(R.string.avisar_ausentes);
        seVe("Luis Gil");
        seVe("612 345 678");
        seVe("Pepe Vela");
        seVe(R.string.sin_telefono);
        assertFalse("Ana ha venido", estaEnElPanel("Ana Ruiz"));
    }

    // ------------------------------------------------------------------ Faltas y temporadas

    private static String haceDias(int dias) {
        return Fechas.de(System.currentTimeMillis() - dias * 24L * 60 * 60 * 1000, TimeZone.getDefault());
    }

    @Test
    public void quienLlevaVariosEnsayosSinVenir_seVeAlPasarLista() {
        String paso = ponerPaso();
        ponerEnsayo(paso, haceDias(14), "Ana", "Luis");
        ponerEnsayo(paso, haceDias(7), "Ana");
        entrarConSesion();
        fila("Gran Poder").perform(click());
        fila("Pepe Vela").check(matches(hasDescendant(withText("Lleva 2 ensayos seguidos sin venir"))));
        fila("Luis Gil").check(matches(not(hasDescendant(withText(containsString("sin venir"))))));
        // En cuanto se le marca, deja de importar
        fila("Pepe Vela").perform(click());
        fila("Pepe Vela").check(matches(not(hasDescendant(withText(containsString("sin venir"))))));
    }

    @Test
    public void unaTemporadaNueva_empiezaVacia_ySeDeshace() {
        String paso = ponerPaso();
        ponerEnsayo(paso, haceDias(7), "Ana");
        entrarConSesion();
        menuDelPaso(R.string.historial);
        seVe("Vino 1 de 3");
        pulsarBoton(R.id.botonTemporada);
        pulsar(R.string.temporada_nueva);
        pulsar(R.string.temporada_nueva_empezar);
        seVe(R.string.temporada_vacia_titulo);
        assertEquals(Collections.singletonList(hoy()), pasos.pasos.get(paso).getTemporadas());
        pulsar(R.string.deshacer);
        seVe("Vino 1 de 3");
        assertTrue(pasos.pasos.get(paso).getTemporadas().isEmpty());
    }

    private static boolean estaEnElPanel(@NonNull String nombre) {
        try {
            onView(allOf(withId(R.id.nombre), withText(nombre))).check(matches(isDisplayed()));
            return true;
        } catch (NoMatchingViewException | AssertionError no) {
            return false;
        }
    }
}
