package com.example.trabajadera;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.trabajadera.PasarLista.Paso;
import com.example.trabajadera.datos.Invitacion;
import com.example.trabajadera.datos.Miembro;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@RunWith(AndroidJUnit4.class)
public class CompartirTest extends PruebaDePantalla {

    private static String textoDe(int id) {
        return InstrumentationRegistry.getInstrumentation().getTargetContext().getString(id);
    }

    @Test
    public void compartir_creaUnCodigoYDiceQuienLoVe() {
        String paso = ponerPaso();
        List<Miembro> gente = new ArrayList<>(Collections.singletonList(new Miembro("otro", "Antonio Santiago")));
        pasos.miembros.put(paso, gente);
        entrarConSesion();
        menuDelPaso(R.string.compartir_paso);
        seVe("Antonio Santiago");
        pulsar(R.string.compartir_crear_codigo);
        seVe("K7M2 QX9P");
        assertNotNull(pasos.ultimaInvitacion);
        assertEquals(paso, pasos.ultimaInvitacion.paso);
        pulsar(R.string.compartir_quitar);
        seVe(R.string.compartir_nadie);
        assertTrue(gente.isEmpty());
    }

    @Test
    public void unirse_conUnCodigo_apareceElPasoDeOtro() {
        pasos.invitaciones.put("ABCD2345", new Invitacion("ABCD2345", "otro", "Pepe Vela", "p1",
                "Cristo de la Buena Muerte", System.currentTimeMillis() + Invitacion.VALIDEZ_MS));
        entrarConSesion();
        pulsarIcono(textoDe(R.string.unirse));
        escribir(R.id.codigo, "abcd-2345");
        pulsarBoton(R.id.boton);
        seVe("«Cristo de la Buena Muerte», de Pepe Vela");
        pulsarBoton(R.id.boton);
        seVe("De Pepe Vela");
        Paso unido = pasos.pasos.get("otro/p1");
        assertNotNull(unido);
        assertTrue(unido.esCompartido());
    }

    @Test
    public void unCodigoMalEscrito_noSeBusca() {
        entrarConSesion();
        pulsarIcono(textoDe(R.string.unirse));
        escribir(R.id.codigo, "ABC");
        pulsarBoton(R.id.boton);
        seVe(R.string.invitacion_mal_escrita);
    }

    @Test
    public void unPasoCompartido_noSeBorraSinoQueSeDeja() {
        Paso p = new Paso();
        p.setId("p1");
        p.setPaso("Cristo de la Buena Muerte");
        p.setTipoPaso(Paso.MISTERIO);
        p.setPropietario("otro", "Pepe Vela");
        pasos.pasos.put(p.getId(), p);
        entrarConSesion();
        pulsarBoton(R.id.botonMas);
        onView(withText(R.string.compartir_paso)).check(doesNotExist());
        pulsar(R.string.dejar_de_ver);
        pulsar(R.string.dejar_de_ver); // el botón del diálogo
        seVe(R.string.dejado);
        assertFalse(pasos.pasos.containsKey("otro/p1"));
    }
}
