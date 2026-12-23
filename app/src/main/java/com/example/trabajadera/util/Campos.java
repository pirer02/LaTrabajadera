package com.example.trabajadera.util;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.core.util.Consumer;

import com.google.android.material.textfield.TextInputLayout;

/** Lo que se repite en todos los formularios. */
public final class Campos {

    private Campos() {}

    @NonNull
    public static String texto(@NonNull TextInputLayout campo) {
        EditText e = campo.getEditText();
        return e == null ? "" : e.getText().toString();
    }

    /** Enseña el error debajo del campo (0 = está bien) y devuelve si se puede seguir. */
    public static boolean comprobar(@NonNull TextInputLayout campo, @StringRes int error) {
        campo.setError(error == 0 ? null : campo.getContext().getString(error));
        return error == 0;
    }

    /** Lleva el cursor al primer campo con error, para no tener que buscarlo. */
    public static void irAlPrimerError(@NonNull TextInputLayout... campos) {
        for (TextInputLayout campo : campos) {
            if (campo.getError() != null) {
                campo.requestFocus();
                return;
            }
        }
    }

    /** El error se quita en cuanto se empieza a corregir. */
    public static void quitarErrorAlEscribir(@NonNull TextInputLayout... campos) {
        for (TextInputLayout campo : campos) {
            alCambiar(campo, t -> {
                if (campo.getError() != null) campo.setError(null);
            });
        }
    }

    public static void alCambiar(@NonNull TextInputLayout campo, @NonNull Consumer<String> accion) {
        EditText e = campo.getEditText();
        if (e == null) return;
        e.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int i, int n, int d) {}
            @Override public void onTextChanged(CharSequence s, int i, int a, int n) {}
            @Override public void afterTextChanged(Editable s) { accion.accept(s.toString()); }
        });
    }

    /** La tecla "Listo" del teclado hace lo mismo que el botón principal. */
    public static void alTerminar(@NonNull TextInputLayout campo, @NonNull Runnable accion) {
        EditText e = campo.getEditText();
        if (e == null) return;
        e.setOnEditorActionListener((v, tecla, evento) -> {
            if (tecla != EditorInfo.IME_ACTION_DONE) return false;
            accion.run();
            return true;
        });
    }
}
