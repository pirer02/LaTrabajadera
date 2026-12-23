package com.example.trabajadera;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.trabajadera.datos.Miembro;
import com.example.trabajadera.logica.PlanGratis;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.Arrays;

/** Lo que pasa al llegar a un límite del plan gratis, y que con Premium no los hay. */
@RunWith(AndroidJUnit4.class)
public class PremiumTest extends PruebaDePantalla {

    private static String texto(int id, Object... datos) {
        return InstrumentationRegistry.getInstrumentation().getTargetContext().getString(id, datos);
    }

    @Test
    public void sinPremium_alTercerPaso_ofrecePremiumConSusPrecios() {
        tienda.ponerPremium(false);
        ponerPaso();
        ponerPaso();
        entrarConSesion();
        pulsarBoton(R.id.botonNuevo);
        seVe(texto(R.string.premium_motivo_pasos, PlanGratis.PASOS));
        seVe("14,99 € al año");
        seVe("2,99 € al mes");
        seVe("14 días gratis · Ahorras un 58 %");
        seVe("Probar 14 días gratis");
        // Al elegir el mensual, que no tiene prueba gratis, cambia el botón
        pulsarBoton(R.id.planMensual);
        seVe(R.string.premium_suscribirme);
    }

    @Test
    public void alSuscribirse_yaSePuedeCrearElPaso() {
        tienda.ponerPremium(false);
        ponerPaso();
        ponerPaso();
        entrarConSesion();
        pulsarBoton(R.id.botonNuevo);
        pulsarBoton(R.id.botonSuscribir);
        assertEquals(1, tienda.compras);
        pulsarBoton(R.id.botonNuevo);
        seVeBoton(R.id.tipoMisterio);
    }

    @Test
    public void sinPremium_conUnPaso_seCreaOtroSinPagar() {
        tienda.ponerPremium(false);
        ponerPaso();
        entrarConSesion();
        pulsarBoton(R.id.botonNuevo);
        seVeBoton(R.id.tipoMisterio);
    }

    @Test
    public void sinPremium_compartirConMasGente_ofrecePremium() {
        tienda.ponerPremium(false);
        String paso = ponerPaso();
        pasos.miembros.put(paso, new ArrayList<>(Arrays.asList(
                new Miembro("a", "Antonio Santiago"), new Miembro("b", "Rafael Ruiz"))));
        entrarConSesion();
        menuDelPaso(R.string.compartir_paso);
        pulsar(R.string.compartir_crear_codigo);
        seVe(texto(R.string.premium_motivo_equipo, PlanGratis.EQUIPO));
        assertNull(pasos.ultimaInvitacion);
    }

    @Test
    public void sinPremium_elInformeCompleto_ofrecePremium() {
        tienda.ponerPremium(false);
        String paso = ponerPaso();
        ponerEnsayo(paso, "2026-12-01", "Ana", "Luis");
        entrarConSesion();
        menuDelPaso(R.string.historial);
        onView(withContentDescription(R.string.enviar_excel)).perform(click());
        seVe(R.string.excel_cuadrilla);
        pulsar(R.string.informe_completo_premium);
        seVe(R.string.premium_motivo_informe);
    }

    @Test
    public void ajustes_sinPremium_lleva_aPremium_yConPremium_aGestionarlo() {
        tienda.ponerPremium(false);
        entrarConSesion();
        pulsarBoton(R.id.botonAjustes);
        seVe(R.string.ajustes_premium_no);
        pulsar(R.string.premium_hazte);
        pulsarBoton(R.id.botonSuscribir);
        seVe(R.string.ajustes_premium_si);
        pulsar(R.string.premium_gestionar);
        assertEquals(1, tienda.gestiones);
    }
}
