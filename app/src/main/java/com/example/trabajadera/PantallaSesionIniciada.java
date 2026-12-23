package com.example.trabajadera;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;

import com.example.trabajadera.Inicio_Seguridad.Bloqueo;
import com.example.trabajadera.Inicio_Seguridad.Rutas;
import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.datos.Suscripcion;
import com.example.trabajadera.util.Bordes;
import com.example.trabajadera.util.Pantalla;

/** Contiene todas las pantallas de la app una vez iniciada la sesión. */
public class PantallaSesionIniciada extends Pantalla {

    private Suscripcion vigilancia;
    private Bloqueo bloqueo;

    @Override
    protected void onCreate(Bundle estado) {
        EdgeToEdge.enable(this);
        super.onCreate(estado);
        // Se comprueba con Firebase, no con lo que diga quien abre la pantalla
        if (Dependencias.sesion().usuario() == null) {
            Rutas.continuar(this);
            return;
        }
        setContentView(R.layout.p_sesion_iniciada);
        bloqueo = new Bloqueo(this);
        Bordes.lados(findViewById(R.id.contenedorFragmentos));
        // Antes del primer anuncio se pide el consentimiento (UE); con Premium no hace falta
        Dependencias.publicidad().preparar(this);
        if (estado == null) {
            getSupportFragmentManager().beginTransaction()
                    .setReorderingAllowed(true)
                    .replace(R.id.contenedorFragmentos, new FragPrincipal())
                    .commit();
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        vigilancia = Dependencias.sesion().alCerrarse(() -> Rutas.continuar(this));
        Dependencias.tienda().comprobar(); // por si se ha suscrito o cancelado desde Google Play
        if (bloqueo != null) bloqueo.alVolver();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Nunca encima de la huella o el PIN
        if (bloqueo == null || !bloqueo.bloqueada()) Dependencias.publicidad().alVolver(this);
    }

    @Override
    protected void onStop() {
        vigilancia.cancelar();
        if (bloqueo != null) bloqueo.alSalir();
        super.onStop();
    }
}
