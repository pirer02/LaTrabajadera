package com.example.trabajadera;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.hasDescendant;
import static androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withParent;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.allOf;

import android.app.Activity;
import android.graphics.Rect;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewConfiguration;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.espresso.UiController;
import androidx.test.espresso.ViewAction;
import androidx.test.espresso.ViewInteraction;
import androidx.test.espresso.matcher.ViewMatchers.Visibility;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.PasarLista.Paso;
import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.util.Consejos;
import com.example.trabajadera.datos.Ensayo;
import com.example.trabajadera.datos.TipoPropietario;
import com.example.trabajadera.falsos.PasosFalsos;
import com.example.trabajadera.falsos.SesionFalsa;
import com.example.trabajadera.falsos.TiendaFalsa;
import com.example.trabajadera.logica.Historial;

import org.hamcrest.Description;
import org.hamcrest.Matcher;
import org.hamcrest.TypeSafeMatcher;
import org.junit.After;
import org.junit.Before;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.TimeZone;
import java.util.TreeSet;

/** Abre la app con una cuenta y unos datos de mentira: las pruebas nunca tocan el Firebase de verdad. */
public abstract class PruebaDePantalla {

    protected final SesionFalsa sesion = new SesionFalsa();
    protected final PasosFalsos pasos = new PasosFalsos();
    protected final TiendaFalsa tienda = new TiendaFalsa();
    protected ActivityScenario<? extends Activity> pantalla;

    @Before
    public void usarDatosFalsos() {
        Dependencias.sustituir(sesion, pasos);
        Dependencias.sustituir(tienda);
        // Los consejos de la primera vez taparían botones que las pruebas tienen que pulsar
        Consejos.apagar(ApplicationProvider.getApplicationContext());
    }

    @After
    public void cerrar() {
        if (pantalla != null) pantalla.close();
    }

    protected void abrir(@NonNull Class<? extends Activity> cual) {
        pantalla = ActivityScenario.launch(cual);
    }

    /** Sin decir cómo, entra con Google. */
    protected void entrarConSesion(@NonNull TipoPropietario... accesos) {
        sesion.usuario = SesionFalsa.capataz(accesos.length == 0 ? new TipoPropietario[]{TipoPropietario.GOOGLE} : accesos);
        abrir(PantallaSesionIniciada.class);
    }

    /** Un paso de dos trabajaderas con Ana (180), Luis (170) y Pepe (160), todos sin marcar. */
    protected String ponerPaso() {
        Paso p = new Paso();
        p.setPaso("Gran Poder");
        p.setHermandad("El Gran Poder");
        p.setCiudad("Sevilla");
        p.setCapataz("Manuel");
        p.setTipoPaso("Misterio");
        p.setTrabajaderas(2);
        p.setCostaleros(12);
        return pasos.poner(p, Collections.singletonList(Arrays.asList(
                new Costalero("Ana", "Ruiz", 180),
                new Costalero("Luis", "Gil", 170),
                new Costalero("Pepe", "Vela", 160))));
    }

    @NonNull
    protected Costalero guardado(@NonNull String idPaso, @NonNull String nombre) {
        for (Costalero c : pasos.cuadrilla(idPaso).costaleros.values()) {
            if (c.getNombre().equals(nombre)) return c;
        }
        throw new AssertionError("No está guardado " + nombre);
    }

    /** Apunta que ese día vinieron los de esos nombres, y quedan marcados como en la última lista. */
    protected void ponerEnsayo(@NonNull String idPaso, @NonNull String fecha, @NonNull String... vinieron) {
        PasosFalsos.Contenido cuadrilla = pasos.cuadrilla(idPaso);
        for (Costalero c : cuadrilla.costaleros.values()) {
            c.setAsistencia(Arrays.asList(vinieron).contains(c.getNombre()));
        }
        cuadrilla.ensayos.put(fecha, Ensayo.de(fecha, 0, new ArrayList<>(cuadrilla.costaleros.values())));
    }

    /** Nombres de los que vinieron ese día, por orden alfabético y seguidos: "Ana Ruiz, Luis Gil". */
    @NonNull
    protected String vinieron(@NonNull String idPaso, @NonNull String fecha) {
        Ensayo e = pasos.cuadrilla(idPaso).ensayos.get(fecha);
        if (e == null) return "no hay ensayo";
        TreeSet<String> nombres = new TreeSet<>();
        for (String id : e.presentes()) nombres.add(e.nombres().get(id));
        return TextUtils.join(", ", nombres);
    }

    @NonNull
    protected static String hoy() {
        return Historial.hoy(System.currentTimeMillis(), TimeZone.getDefault());
    }

    /** Elige una opción del menú de los tres puntos de la tarjeta del paso. */
    protected static void menuDelPaso(@StringRes int opcion) {
        pulsarBoton(R.id.botonMas);
        pulsar(opcion);
    }

    protected static void pulsar(@StringRes int texto) {
        pulsar(withText(texto));
    }

    protected static void pulsarBoton(@IdRes int id) {
        pulsar(withId(id));
    }

    /** Para los botones que solo llevan un icono. */
    protected static void pulsarIcono(@NonNull String descripcion) {
        pulsar(withContentDescription(descripcion));
    }

    private static void pulsar(@NonNull Matcher<View> cual) {
        aRitmoHumano();
        onView(allOf(cual, withEffectiveVisibility(Visibility.VISIBLE))).perform(traerALaVista(), click());
    }

    /** La app descarta los dobles toques, y sin animaciones las pruebas pulsan igual de rápido. */
    private static void aRitmoHumano() {
        SystemClock.sleep(ViewConfiguration.getDoubleTapTimeout());
    }

    /** El aviso de abajo tapa los botones unos segundos si la pantalla es pequeña. */
    protected static void esperarSinAviso() {
        for (int i = 0; i < 60; i++) {
            try {
                onView(withId(com.google.android.material.R.id.snackbar_text)).check(doesNotExist());
                return;
            } catch (AssertionError sigue) {
                SystemClock.sleep(100);
            }
        }
    }

    protected static void escribir(@IdRes int campo, @NonNull String texto) {
        onView(withId(campo)).perform(traerALaVista(), replaceText(texto), closeSoftKeyboard());
    }

    /** En los campos que se repiten y solo se distinguen por lo que llevan escrito. */
    protected static void cambiarTexto(@NonNull String antes, @NonNull String ahora) {
        onView(withText(antes)).perform(traerALaVista());
        onView(withText(antes)).perform(replaceText(ahora));
    }

    /**
     * Una tarjeta del mapa por lo que lee el lector de pantalla, sin contar el puesto (patero, fijador…),
     * que tiene su propia prueba: «Puesto 1, Ana Ruiz, 180 cm» es «Puesto 1, Patero, Ana Ruiz, 180 cm».
     */
    @NonNull
    protected static Matcher<View> enElMapa(@NonNull String descripcion) {
        int coma = descripcion.indexOf(", ");
        String numero = descripcion.substring(0, coma + 2);
        String resto = descripcion.substring(coma);
        return withContentDescription(new TypeSafeMatcher<CharSequence>() {
            @Override
            protected boolean matchesSafely(CharSequence leido) {
                String s = leido.toString();
                return s.startsWith(numero) && s.endsWith(resto) && s.length() > numero.length() + resto.length();
            }

            @Override
            public void describeTo(Description d) {
                d.appendText("tarjeta del mapa «" + numero + "(puesto)" + resto + "»");
            }
        });
    }

    protected static void seVe(@StringRes int texto) {
        onView(withText(texto)).perform(traerALaVista()).check(matches(isDisplayed()));
    }

    protected static void seVe(@NonNull String texto) {
        onView(withText(texto)).perform(traerALaVista()).check(matches(isDisplayed()));
    }

    /** Desplaza la pantalla si hace falta: en un teléfono pequeño o tumbado no cabe todo a la vez. */
    private static ViewAction traerALaVista() {
        return new ViewAction() {
            @Override
            public Matcher<View> getConstraints() {
                return withEffectiveVisibility(Visibility.VISIBLE);
            }

            @Override
            public String getDescription() {
                return "traer a la vista";
            }

            @Override
            public void perform(UiController hilo, View vista) {
                vista.requestRectangleOnScreen(new Rect(0, 0, vista.getWidth(), vista.getHeight()), true);
                hilo.loopMainThreadUntilIdle();
            }
        };
    }

    protected static void seVeBoton(@IdRes int id) {
        onView(withId(id)).perform(traerALaVista()).check(matches(isDisplayed()));
    }

    /** Fila de la lista en la que aparece ese texto, desplazando la lista hasta ella si existe. */
    protected static ViewInteraction fila(@NonNull String texto) {
        onView(withId(R.id.lista)).perform(new ViewAction() {
            @Override
            public Matcher<View> getConstraints() {
                return isAssignableFrom(RecyclerView.class);
            }

            @Override
            public String getDescription() {
                return "buscar en la lista " + texto;
            }

            @Override
            public void perform(UiController hilo, View vista) {
                RecyclerView lista = (RecyclerView) vista;
                for (int i = 0; i < lista.getAdapter().getItemCount(); i++) {
                    ((LinearLayoutManager) lista.getLayoutManager()).scrollToPositionWithOffset(i, 0);
                    hilo.loopMainThreadUntilIdle();
                    RecyclerView.ViewHolder fila = lista.findViewHolderForAdapterPosition(i);
                    if (fila != null && hasDescendant(withText(texto)).matches(fila.itemView)) return;
                }
            }
        });
        return onView(allOf(withParent(withId(R.id.lista)), hasDescendant(withText(texto))));
    }
}
