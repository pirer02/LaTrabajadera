package com.example.trabajadera.util;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.core.util.Supplier;
import androidx.fragment.app.Fragment;

import com.example.trabajadera.R;

/**
 * Volver atrás desde una pantalla en la que puede haber algo sin guardar: entonces pregunta antes.
 * Mientras se está guardando no deja salir. Hay que crearla en onCreate.
 */
public final class Salida {

    private static final String DESCARTAR = "descartarCambios";

    private final Fragment pantalla;
    private final Supplier<Boolean> ocupado;
    private final Supplier<Boolean> hayCambios;

    public Salida(@NonNull Fragment pantalla, @NonNull Supplier<Boolean> ocupado,
                  @NonNull Supplier<Boolean> hayCambios) {
        this.pantalla = pantalla;
        this.ocupado = ocupado;
        this.hayCambios = hayCambios;
        pantalla.requireActivity().getOnBackPressedDispatcher().addCallback(pantalla, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                atras();
            }
        });
        pantalla.getChildFragmentManager().setFragmentResultListener(DESCARTAR, pantalla,
                (clave, b) -> Navegacion.atras(pantalla));
    }

    public void atras() {
        if (ocupado.get()) return;
        if (hayCambios.get()) {
            ConfirmacionDialog.advertir(pantalla.getChildFragmentManager(), DESCARTAR, R.string.descartar_titulo,
                    pantalla.getString(R.string.descartar_texto), R.string.descartar, null);
        } else {
            Navegacion.atras(pantalla);
        }
    }
}
