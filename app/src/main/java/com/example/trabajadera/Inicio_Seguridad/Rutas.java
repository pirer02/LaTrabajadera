package com.example.trabajadera.Inicio_Seguridad;

import android.app.Activity;
import android.content.Intent;

import androidx.annotation.NonNull;

import com.example.trabajadera.PantallaSesionIniciada;
import com.example.trabajadera.datos.Dependencias;

/** Único sitio que decide qué pantalla toca según la sesión, para que nadie entre donde no debe. */
public final class Rutas {

    private Rutas() {}

    /** Abre el acceso o la app, y cierra todas las pantallas anteriores para que "Atrás" no vuelva a ellas. */
    public static void continuar(@NonNull Activity desde) {
        boolean dentro = Dependencias.sesion().usuario() != null;
        desde.startActivity(new Intent(desde, dentro ? PantallaSesionIniciada.class : MainActivity.class));
        desde.finishAffinity();
    }
}
