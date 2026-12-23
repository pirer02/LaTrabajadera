package com.example.trabajadera.util;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.Lifecycle;

import com.example.trabajadera.R;

public final class Navegacion {

    private Navegacion() {}

    /** false si la app ya no está en pantalla o si se pulsa en una pantalla que ya se está yendo. */
    private static boolean sePuede(@NonNull Fragment desde) {
        return desde.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.STARTED)
                && !desde.getParentFragmentManager().isStateSaved();
    }

    public static void abrir(@NonNull Fragment desde, @NonNull Fragment destino) {
        if (!sePuede(desde)) return;
        desde.getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.contenedorFragmentos, destino)
                .addToBackStack(null)
                .commit();
    }

    public static void atras(@NonNull Fragment desde) {
        if (sePuede(desde)) desde.getParentFragmentManager().popBackStack();
    }

    /** Vuelve a la lista de pasos, por muchas pantallas que haya abiertas encima. */
    public static void alInicio(@NonNull Fragment desde) {
        if (sePuede(desde)) {
            desde.getParentFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        }
    }
}
