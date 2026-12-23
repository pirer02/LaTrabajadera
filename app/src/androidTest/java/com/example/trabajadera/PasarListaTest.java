package com.example.trabajadera;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.swipeLeft;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.hasDescendant;
import static androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom;
import static androidx.test.espresso.matcher.ViewMatchers.isChecked;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.isEnabled;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.os.SystemClock;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.lifecycle.SavedStateHandle;
import androidx.test.espresso.InjectEventSecurityException;
import androidx.test.espresso.UiController;
import androidx.test.espresso.ViewAction;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.PasarLista.EditarPasoViewModel;
import com.example.trabajadera.PasarLista.Mapa.ZoomLayout;

import org.hamcrest.Matcher;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.HashMap;
import java.util.Map;

@RunWith(AndroidJUnit4.class)
public class PasarListaTest extends PruebaDePantalla {

    @Test
    public void marcarYGuardar_soloCambiaALosTocados() {
        String paso = abrirLista();
        fila("Ana Ruiz").perform(click());
        fila("Pepe Vela").perform(click());
        seVe("Presentes: 2 de 3");
        pulsarBoton(R.id.botonGuardar);
        onView(enElMapa("Puesto 1, Ana Ruiz, 180 cm")).check(matches(isDisplayed()));
        onView(enElMapa("Puesto 2, Pepe Vela, 160 cm")).check(matches(isDisplayed()));
        assertTrue(guardado(paso, "Ana").isAsistencia());
        assertFalse(guardado(paso, "Luis").isAsistencia());
        assertEquals("Ana Ruiz, Pepe Vela", vinieron(paso, hoy()));
    }

    @Test
    public void otroDia_laListaEmpiezaSinMarcarYNoPisaLaAnterior() {
        String paso = ponerPaso();
        ponerEnsayo(paso, "2020-01-10", "Ana", "Luis");
        entrarConSesion();
        fila("Gran Poder").perform(click());
        seVe("Lista nueva para hoy. La del 10 ene está en el historial.");
        seVe("Cuadrilla 1 · Ensayo de hoy");
        seVe("Presentes: 0 de 3");
        esperarSinAviso();
        fila("Pepe Vela").perform(click());
        pulsarBoton(R.id.botonGuardar);
        assertEquals("Pepe Vela", vinieron(paso, hoy()));
        assertEquals("Ana Ruiz, Luis Gil", vinieron(paso, "2020-01-10"));
        assertFalse(guardado(paso, "Ana").isAsistencia());
    }

    @Test
    public void elEnsayoDeHoy_sigueDondeSeDejo() {
        String paso = ponerPaso();
        ponerEnsayo(paso, hoy(), "Ana");
        entrarConSesion();
        fila("Gran Poder").perform(click());
        seVe("Presentes: 1 de 3");
        fila("Ana Ruiz").perform(click());
        fila("Luis Gil").perform(click());
        pulsarBoton(R.id.botonGuardar);
        assertEquals("Luis Gil", vinieron(paso, hoy()));
    }

    @Test
    public void sinMarcarANadie_seGuardanLosDatosYNoSeApuntaEnsayo() {
        String paso = ponerPaso();
        ponerEnsayo(paso, "2020-01-10", "Ana");
        entrarConSesion();
        fila("Gran Poder").perform(click());
        esperarSinAviso();
        onView(withId(R.id.botonGuardar)).check(matches(not(isEnabled()))); // todavía no hay nada que guardar
        fila("Luis Gil");
        pulsarIcono("Editar a Luis Gil");
        escribir(R.id.nombre, "Luis Miguel");
        escribir(R.id.altura, "172,5");
        pulsarBoton(R.id.botonSumar);
        pulsarBoton(R.id.botonGuardar);
        fila("Luis Miguel Gil").check(matches(hasDescendant(withText("172,5 + 0,5 = 173 cm"))));
        esperarSinAviso();
        pulsarBoton(R.id.botonGuardar);
        seVe(R.string.lista_guardada);

        assertEquals(172.5, guardado(paso, "Luis Miguel").getAltura(), 0);
        assertEquals(1, pasos.cuadrilla(paso).ensayos.size());
        assertTrue("El mapa sigue siendo el del último ensayo", guardado(paso, "Ana").isAsistencia());
    }

    @Test
    public void datosMalEnLaFicha_noSeGuardan() {
        abrirLista();
        pulsarIcono("Editar a Ana Ruiz");
        escribir(R.id.altura, "1,80");
        escribir(R.id.valor, "40");
        pulsarBoton(R.id.botonGuardar);
        seVe(R.string.error_altura);
        seVe(R.string.error_suplemento);
    }

    @Test
    public void verElMapa_desdeElMenuEnsenaElUltimoReparto() {
        String paso = ponerPaso();
        ponerEnsayo(paso, "2020-01-10", "Ana");
        entrarConSesion();
        menuDelPaso(R.string.ver_mapa);
        onView(enElMapa("Puesto 1, Ana Ruiz, 180 cm")).check(matches(isDisplayed()));
    }

    @Test
    public void girarElTelefono_conservaLasMarcas() {
        abrirLista();
        fila("Luis Gil").perform(click());
        pantalla.recreate();
        fila("Luis Gil").check(matches(hasDescendant(allOf(withId(R.id.presente), isChecked()))));
    }

    @Test
    public void deslizar_eliminaYSePuedeDeshacer() {
        String paso = abrirLista();
        fila("Luis Gil").perform(swipeLeft());
        fila("Luis Gil").check(doesNotExist());
        pulsar(R.string.deshacer);
        fila("Luis Gil").check(matches(isDisplayed()));

        fila("Luis Gil").perform(swipeLeft());
        pulsarBoton(R.id.botonGuardar);
        assertEquals(2, pasos.cuadrilla(paso).costaleros.size());
    }

    @Test
    public void salirConCambios_preguntaAntes() {
        String paso = abrirLista();
        fila("Ana Ruiz").perform(click());
        pressBack();
        seVe(R.string.descartar_titulo);
        onView(withId(android.R.id.button1)).perform(click());
        seVe("Gran Poder");
        assertFalse(guardado(paso, "Ana").isAsistencia());
    }

    @Test
    public void siFallaLaCarga_sePuedeReintentar() {
        ponerPaso();
        pasos.fallo = R.string.error_sin_conexion;
        entrarConSesion();
        seVe(R.string.error_sin_conexion);
        pasos.fallo = 0;
        pulsar(R.string.reintentar);
        seVe("Gran Poder");
    }

    @Test
    public void siFallaAlGuardar_noSePierdeLoMarcado() {
        String paso = abrirLista();
        fila("Ana Ruiz").perform(click());
        pasos.fallo = R.string.error_sin_conexion;
        pulsarBoton(R.id.botonGuardar);
        seVe(R.string.error_sin_conexion);
        seVe("Presentes: 1 de 3");
        pasos.fallo = 0;
        SystemClock.sleep(500); // repetir antes en el mismo botón cuenta como doble toque
        pulsarBoton(R.id.botonGuardar);
        assertTrue(guardado(paso, "Ana").isAsistencia());
    }

    @Test
    public void elMapa_intercambiaYGuardaElSuplemento() {
        String paso = abrirMapa();
        onView(enElMapa("Puesto 1, Ana Ruiz, 180 cm")).perform(click());
        onView(enElMapa("Puesto 2, Luis Gil, 170 cm")).perform(click());
        onView(enElMapa("Puesto 2, Ana Ruiz, 180 cm")).perform(click());
        pulsarBoton(R.id.botonSuplemento);
        pulsarBoton(R.id.botonSumar);
        pulsarBoton(R.id.botonGuardar);
        pulsarBoton(R.id.botonSoltar);
        pulsarBoton(R.id.botonGuardar);
        seVe("Gran Poder");

        assertEquals(2, guardado(paso, "Ana").getPosicionAbs());
        assertEquals(1, guardado(paso, "Luis").getPosicionAbs());
        assertTrue(guardado(paso, "Ana").getSuplementos() > 0);
    }

    @Test
    public void mapaAmpliadoConDosDedos_respondeDondeSeToca() {
        abrirMapa();
        onView(withId(R.id.zoom)).perform(pellizcar());
        onView(withId(R.id.botonVerEntero)).check(matches(isDisplayed()));
        onView(enElMapa("Puesto 1, Ana Ruiz, 180 cm")).perform(click());
        onView(withId(R.id.seleccionNombre)).check(matches(withText("Ana Ruiz")));
        pulsarBoton(R.id.botonVerEntero);
        onView(enElMapa("Puesto 5, libre")).check(matches(isDisplayed()));
    }

    @Test
    public void loQueSeTocaMientrasSeGuarda_tambienSeGuarda() {
        String paso = ponerPaso();
        Map<String, Object> argumentos = new HashMap<>();
        argumentos.put("idPaso", paso);
        argumentos.put("idCuadrilla", "cuadrilla_1");
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            EditarPasoViewModel modelo = new EditarPasoViewModel(new SavedStateHandle(argumentos));
            Costalero ana = modelo.lista().getValue().get(0);
            Costalero luis = modelo.lista().getValue().get(1);
            modelo.cambiarAsistencia(ana);
            pasos.mientrasGuarda = () -> modelo.cambiarAsistencia(luis);
            modelo.guardar();
            assertFalse(modelo.hayCambios());
        });
        assertTrue(guardado(paso, "Ana").isAsistencia());
        assertTrue(guardado(paso, "Luis").isAsistencia());
    }

    private String abrirLista() {
        String paso = ponerPaso();
        entrarConSesion();
        fila("Gran Poder").perform(click());
        return paso;
    }

    private String abrirMapa() {
        String paso = abrirLista();
        pulsarBoton(R.id.botonTodos);
        pulsarBoton(R.id.botonGuardar);
        return paso;
    }

    /** Separa dos dedos partiendo de la esquina de arriba a la izquierda del mapa. */
    private static ViewAction pellizcar() {
        return new ViewAction() {
            @Override
            public Matcher<View> getConstraints() {
                return isAssignableFrom(ZoomLayout.class);
            }

            @Override
            public String getDescription() {
                return "ampliar con dos dedos";
            }

            @Override
            public void perform(UiController dedos, View mapa) {
                int[] esquina = new int[2];
                mapa.getLocationOnScreen(esquina);
                float x = esquina[0] + mapa.getWidth() * 0.1f;
                float y = esquina[1] + mapa.getHeight() * 0.1f;
                float recorrido = mapa.getWidth() * 0.5f;
                long inicio = SystemClock.uptimeMillis();
                try {
                    enviar(dedos, inicio, MotionEvent.ACTION_DOWN, x, y, 1, 0);
                    enviar(dedos, inicio, MotionEvent.ACTION_POINTER_DOWN
                            | (1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT), x, y, 2, recorrido * 0.4f);
                    for (int i = 1; i <= 15; i++) {
                        enviar(dedos, inicio, MotionEvent.ACTION_MOVE, x, y, 2, recorrido * (0.4f + 0.04f * i));
                    }
                    enviar(dedos, inicio, MotionEvent.ACTION_POINTER_UP
                            | (1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT), x, y, 2, recorrido);
                    enviar(dedos, inicio, MotionEvent.ACTION_UP, x, y, 1, 0);
                } catch (InjectEventSecurityException e) {
                    throw new AssertionError(e);
                }
                dedos.loopMainThreadUntilIdle();
            }
        };
    }

    private static void enviar(@NonNull UiController dedos, long inicio, int accion, float x, float y,
                               int cuantos, float separacion) throws InjectEventSecurityException {
        MotionEvent.PointerProperties[] propiedades = new MotionEvent.PointerProperties[cuantos];
        MotionEvent.PointerCoords[] puntos = new MotionEvent.PointerCoords[cuantos];
        for (int i = 0; i < cuantos; i++) {
            propiedades[i] = new MotionEvent.PointerProperties();
            propiedades[i].id = i;
            propiedades[i].toolType = MotionEvent.TOOL_TYPE_FINGER;
            puntos[i] = new MotionEvent.PointerCoords();
            puntos[i].x = x + i * separacion;
            puntos[i].y = y + i * separacion;
            puntos[i].pressure = 1;
            puntos[i].size = 1;
        }
        MotionEvent evento = MotionEvent.obtain(inicio, SystemClock.uptimeMillis(), accion, cuantos,
                propiedades, puntos, 0, 0, 1, 1, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0);
        dedos.injectMotionEvent(evento);
        evento.recycle();
        dedos.loopMainThreadForAtLeast(10);
    }
}
