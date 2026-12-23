package com.example.trabajadera.util;

import android.view.View;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.trabajadera.databinding.VistaEstadoBinding;

/** Alterna entre el contenido de la pantalla, la rueda de espera y un mensaje (vacío, error…). */
public final class PanelEstado {

    private final VistaEstadoBinding v;
    private final View contenido;

    public PanelEstado(@NonNull VistaEstadoBinding v, @NonNull View contenido) {
        this.v = v;
        this.contenido = contenido;
    }

    public void mostrarContenido() {
        v.ruedaEstado.hide();
        v.getRoot().setVisibility(View.GONE);
        contenido.setVisibility(View.VISIBLE);
    }

    public void mostrarEspera() {
        v.mensajeEstado.setVisibility(View.GONE);
        v.ruedaEstado.show();
        ocuparPantalla();
    }

    public void mostrarMensaje(@DrawableRes int icono, @NonNull CharSequence titulo, @NonNull CharSequence texto) {
        mostrarMensaje(icono, titulo, texto, 0, null);
    }

    public void mostrarMensaje(@DrawableRes int icono, @NonNull CharSequence titulo, @NonNull CharSequence texto,
                               @StringRes int boton, @Nullable Runnable accion) {
        mostrarMensaje(icono, titulo, texto, boton, accion, 0, null);
    }

    /** Con una segunda opción, menos destacada, debajo de la primera. */
    public void mostrarMensaje(@DrawableRes int icono, @NonNull CharSequence titulo, @NonNull CharSequence texto,
                               @StringRes int boton, @Nullable Runnable accion,
                               @StringRes int boton2, @Nullable Runnable accion2) {
        v.botonEstado2.setVisibility(accion2 == null ? View.GONE : View.VISIBLE);
        if (accion2 != null) {
            v.botonEstado2.setText(boton2);
            v.botonEstado2.setOnClickListener(b -> accion2.run());
        }
        v.ruedaEstado.hide();
        v.iconoEstado.setImageResource(icono);
        v.tituloEstado.setText(titulo);
        v.textoEstado.setText(texto);
        v.botonEstado.setVisibility(accion == null ? View.GONE : View.VISIBLE);
        if (accion != null) {
            v.botonEstado.setText(boton);
            v.botonEstado.setOnClickListener(b -> accion.run());
        }
        v.mensajeEstado.setVisibility(View.VISIBLE);
        ocuparPantalla();
    }

    private void ocuparPantalla() {
        v.getRoot().setVisibility(View.VISIBLE);
        contenido.setVisibility(View.GONE);
    }
}
