package com.example.trabajadera;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.isEnabled;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static org.junit.Assert.assertEquals;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModelProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.trabajadera.Inicio_Seguridad.AccesoViewModel;
import com.example.trabajadera.Inicio_Seguridad.MainActivity;
import com.example.trabajadera.Inicio_Seguridad.PantallaCarga;
import com.example.trabajadera.datos.TipoPropietario;

import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * La ventana de Google no se puede manejar desde una prueba: se hace como si ya hubiera
 * devuelto su token, que es lo que la pantalla le pasa al modelo.
 */
@RunWith(AndroidJUnit4.class)
public class AccesoTest extends PruebaDePantalla {

    @Test
    public void sinSesion_seAbreElAcceso() {
        abrir(PantallaCarga.class);
        seVeBoton(R.id.botonGoogle);
    }

    @Test
    public void laPantallaDeDentro_noSeAbreSinSesion() {
        abrir(PantallaSesionIniciada.class);
        seVeBoton(R.id.botonGoogle);
    }

    @Test
    public void conElTokenDeGoogle_llevaALosPasos() {
        abrir(MainActivity.class);
        conToken(TipoPropietario.GOOGLE);
        seVeBoton(R.id.botonAjustes);
        assertEquals("entrar GOOGLE", sesion.ultima);
    }

    @Test
    public void correoConCuentaAntigua_explicaQueHacer() {
        sesion.errorAlEntrar = R.string.error_cuenta_con_otro_acceso;
        abrir(MainActivity.class);
        conToken(TipoPropietario.GOOGLE);
        seVe(R.string.error_cuenta_con_otro_acceso);
        onView(withId(R.id.botonGoogle)).check(matches(isEnabled()));
        onView(withId(R.id.botonGoogle)).check(matches(isDisplayed()));
    }

    private void conToken(@NonNull TipoPropietario con) {
        pantalla.onActivity(a -> {
            AccesoViewModel modelo = new ViewModelProvider((MainActivity) a).get(AccesoViewModel.class);
            modelo.empezar(con);
            modelo.entrar(con, "token-de-prueba");
        });
    }
}
