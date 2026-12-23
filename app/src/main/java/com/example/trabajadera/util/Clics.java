package com.example.trabajadera.util;

import android.os.SystemClock;
import android.view.View;

import androidx.annotation.NonNull;

public final class Clics {

    private static final long DOBLE_TOQUE_MS = 500;
    private static final long DOS_DEDOS_MS = 100;
    private static long ultimo;
    private static int ultimaVista;

    private Clics() {}

    /**
     * Ignora lo que abriría dos pantallas o diálogos de una vez: el segundo toque de un doble toque
     * y dos botones pulsados al mismo tiempo. Pulsar deprisa uno detrás de otro sí funciona.
     */
    public static void alPulsar(@NonNull View vista, @NonNull Runnable accion) {
        vista.setOnClickListener(v -> {
            long ahora = SystemClock.elapsedRealtime();
            int esta = System.identityHashCode(v);
            if (ahora - ultimo < (esta == ultimaVista ? DOBLE_TOQUE_MS : DOS_DEDOS_MS)) return;
            ultimo = ahora;
            ultimaVista = esta;
            accion.run();
        });
    }
}
