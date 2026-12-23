package com.example.trabajadera;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.swipeLeft;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.trabajadera.Premium.Publicidad;
import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.falsos.PublicidadFalsa;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Los anuncios salen en las pausas y en las listas, nunca mientras se pasa lista. */
@RunWith(AndroidJUnit4.class)
public class AnunciosTest extends PruebaDePantalla {

    private final PublicidadFalsa publicidad = new PublicidadFalsa();

    @Before
    public void conAnuncios() {
        Dependencias.sustituir(publicidad);
    }

    @Test
    public void trasGuardarLaLista_saleAlVolverALosPasos_noEnElMapa() {
        ponerPaso();
        entrarConSesion();
        fila("Gran Poder").perform(click());
        fila("Ana Ruiz").perform(click());
        pulsarBoton(R.id.botonGuardar);
        onView(enElMapa("Puesto 1, Ana Ruiz, 180 cm")).check(matches(isDisplayed()));
        assertEquals(Publicidad.Pausa.LISTA_GUARDADA, publicidad.pendiente);
        assertEquals("En el mapa todavía no", 0, publicidad.completos);
        pressBack();
        pressBack();
        seVeBoton(R.id.botonNuevo);
        assertEquals(1, publicidad.completos);
    }

    @Test
    public void sinGuardarNada_noSale() {
        ponerPaso();
        entrarConSesion();
        fila("Gran Poder").perform(click());
        pressBack();
        seVeBoton(R.id.botonNuevo);
        assertEquals(0, publicidad.completos);
    }

    @Test
    public void trasGuardarLosDatosDelPaso_saleAlVolverALosPasos() {
        ponerPaso();
        entrarConSesion();
        menuDelPaso(R.string.editar);
        escribir(R.id.nombre, "Señor del Gran Poder");
        pulsarBoton(R.id.botonContinuar);
        seVe(R.string.cambios_guardados);
        assertEquals(1, publicidad.completos);
    }

    @Test
    public void enLaListaDePasos_unaTarjetaDeAnuncio_queNoSeBorraAlDeslizar() {
        publicidad.nativos = 1;
        ponerPaso();
        entrarConSesion();
        fila("Gran Poder").check(matches(isDisplayed()));
        fila("Anuncio falso 0").check(matches(isDisplayed())).perform(swipeLeft());
        onView(withText(R.string.eliminar_paso_titulo)).check(doesNotExist());
        fila("Anuncio falso 0").check(matches(isDisplayed()));
        fila("Gran Poder").perform(click());
        seVeBoton(R.id.botonGuardar);
    }

    @Test
    public void enElHistorial_anunciosEntreLasFilas_queSiguenFuncionando() {
        publicidad.nativos = 3;
        String paso = ponerPaso();
        for (int dia = 1; dia <= 12; dia++) {
            ponerEnsayo(paso, String.format("2026-12-%02d", dia), "Ana");
        }
        entrarConSesion();
        menuDelPaso(R.string.historial);
        fila("Anuncio falso 0").check(matches(isDisplayed()));
        fila("Anuncio falso 1").check(matches(isDisplayed()));
        pressBack();
        seVeBoton(R.id.botonNuevo);
        assertEquals("Un vistazo de unos segundos no cuenta como pausa", 0, publicidad.completos);
    }

    @Test
    public void sinPremium_elInformeCompleto_tambienViendoUnVideo() {
        tienda.ponerPremium(false);
        publicidad.hayVideo = true;
        publicidad.videoEntero = false; // así no se abre el menú de compartir del sistema
        String paso = ponerPaso();
        ponerEnsayo(paso, "2026-12-01", "Ana", "Luis");
        entrarConSesion();
        menuDelPaso(R.string.historial);
        onView(withContentDescription(R.string.enviar_excel)).perform(click());
        pulsar(R.string.informe_con_video);
        assertEquals(1, publicidad.videos);
    }

    @Test
    public void conPremium_noSeOfreceElVideo() {
        publicidad.hayVideo = true;
        String paso = ponerPaso();
        ponerEnsayo(paso, "2026-12-01", "Ana", "Luis");
        entrarConSesion();
        menuDelPaso(R.string.historial);
        onView(withContentDescription(R.string.enviar_excel)).perform(click());
        seVe(R.string.informe_completo);
        onView(withText(R.string.informe_con_video)).check(doesNotExist());
        assertFalse(publicidad.videos > 0);
    }
}
