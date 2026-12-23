package com.example.trabajadera.datos;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import com.example.trabajadera.Premium.AnunciosAdMob;
import com.example.trabajadera.Premium.Publicidad;
import com.example.trabajadera.Premium.Tienda;
import com.example.trabajadera.Premium.TiendaPlay;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

/** Único sitio donde se decide qué implementación usa la app. Las pruebas pueden poner otras. */
public final class Dependencias {

    private static Red red;
    private static Pasos pasos;
    private static Sesion sesion;
    private static Context app;
    @Nullable private static Tienda tienda;
    @Nullable private static Publicidad publicidad;

    private Dependencias() {}

    public static void iniciar(@NonNull Context contexto) {
        app = contexto.getApplicationContext();
        red = new Red(contexto);
        pasos = new FirestorePasos(FirebaseFirestore::getInstance,
                () -> FirebaseAuth.getInstance().getUid(), red::hay);
        sesion = new FirebaseSesion(contexto, pasos);
    }

    @NonNull public static Red red() { return red; }
    @NonNull public static Pasos pasos() { return pasos; }
    @NonNull public static Sesion sesion() { return sesion; }

    /** Google Play se conecta la primera vez que hace falta, no al arrancar la app. */
    @NonNull
    public static Tienda tienda() {
        if (tienda == null) tienda = new TiendaPlay(app, () -> FirebaseAuth.getInstance().getUid());
        return tienda;
    }

    @NonNull
    public static Publicidad publicidad() {
        if (publicidad == null) publicidad = new AnunciosAdMob(app, tienda());
        return publicidad;
    }

    /** Si tiene Premium, según lo último que se sabe. */
    public static boolean premium() {
        return Boolean.TRUE.equals(tienda().premium().getValue());
    }

    @VisibleForTesting
    public static void sustituir(@NonNull Sesion otraSesion, @NonNull Pasos otrosPasos) {
        sesion = otraSesion;
        pasos = otrosPasos;
        // En las pruebas nunca hay anuncios ni formulario de consentimiento que tape la pantalla
        publicidad = Publicidad.NINGUNA;
    }

    @VisibleForTesting
    public static void sustituir(@NonNull Tienda otraTienda) {
        tienda = otraTienda;
    }

    @VisibleForTesting
    public static void sustituir(@NonNull Publicidad otra) {
        publicidad = otra;
    }
}
