package com.example.trabajadera;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom;
import static androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA;
import static androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static org.hamcrest.Matchers.allOf;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.test.espresso.matcher.ViewMatchers.Visibility;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.trabajadera.datos.TipoPropietario;
import com.example.trabajadera.falsos.SesionFalsa;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class AjustesTest extends PruebaDePantalla {

    @Test
    public void cerrarSesion_preguntaYVuelveAlAcceso() {
        entrarConSesion();
        pulsarBoton(R.id.botonAjustes);
        pulsarBoton(R.id.filaSalir);
        seVe(R.string.cerrar_sesion_texto);
        assertNotEquals("salir", sesion.ultima);

        onView(withId(android.R.id.button1)).perform(click());
        seVeBoton(R.id.botonGoogle);
        assertEquals("salir", sesion.ultima);
    }

    @Test
    public void cuentaDeGoogle_confirmaLaBajaConGoogleYNoPideContrasenia() {
        entrarConSesion(TipoPropietario.GOOGLE);
        pulsarBoton(R.id.botonAjustes);
        seVe(R.string.acceso_google);
        visible(R.id.tarjetaUnir, false);
        pulsarBoton(R.id.filaEliminar);
        seVe(R.string.eliminar_cuenta_google);
        visible(R.id.campoContrasenia, false);
    }

    @Test
    public void cuentaAntigua_eliminarExigeLaContrasenia() {
        entrarConSesion(TipoPropietario.BASIC);
        pulsarBoton(R.id.botonAjustes);
        pulsarBoton(R.id.filaEliminar);
        escribirContrasenia("equivocada1");
        pulsarBoton(R.id.botonEliminar);
        seVe(R.string.error_credenciales);
        assertNotEquals("eliminarCuenta", sesion.ultima);

        escribirContrasenia(SesionFalsa.CONTRASENIA);
        pulsarBoton(R.id.botonEliminar);
        seVeBoton(R.id.botonGoogle);
        assertEquals("eliminarCuenta", sesion.ultima);
    }

    @Test
    public void cuentaAntigua_avisaDeQueSinUnirlaNoPodraVolverAEntrar() {
        entrarConSesion(TipoPropietario.BASIC);
        pulsarBoton(R.id.botonAjustes);
        seVe(R.string.unir_titulo);
        pulsarBoton(R.id.filaSalir);
        seVe(R.string.cerrar_sesion_sin_acceso);
    }

    @Test
    public void unirLaCuentaAntigua_quitaElAviso() {
        entrarConSesion(TipoPropietario.BASIC);
        pulsarBoton(R.id.botonAjustes);
        seVe(R.string.unir_titulo);
        pantalla.onActivity(a -> {
            Fragment ajustes = ((PantallaSesionIniciada) a).getSupportFragmentManager()
                    .findFragmentById(R.id.contenedorFragmentos);
            AjustesViewModel modelo = new ViewModelProvider(ajustes).get(AjustesViewModel.class);
            modelo.empezar();
            modelo.unir(TipoPropietario.GOOGLE, "token-de-prueba");
        });
        seVe(R.string.cuenta_unida);
        visible(R.id.tarjetaUnir, false);
        seVe(R.string.acceso_google);
        assertEquals("unir GOOGLE", sesion.ultima);
    }

    private static void visible(int id, boolean si) {
        onView(withId(id)).check(matches(withEffectiveVisibility(si ? Visibility.VISIBLE : Visibility.GONE)));
    }

    private static void escribirContrasenia(@NonNull String texto) {
        onView(allOf(isDescendantOfA(withId(R.id.campoContrasenia)), isAssignableFrom(EditText.class)))
                .perform(replaceText(texto));
    }
}
