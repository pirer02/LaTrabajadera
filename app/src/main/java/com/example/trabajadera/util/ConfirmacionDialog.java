package com.example.trabajadera.util;

import android.app.Dialog;
import android.content.DialogInterface;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;

import com.example.trabajadera.R;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Pregunta antes de algo que no se puede deshacer. Si el usuario acepta, el resultado llega al
 * setFragmentResultListener(clave) del mismo FragmentManager, aunque por medio se gire la pantalla.
 */
public class ConfirmacionDialog extends DialogFragment {

    private static final String CLAVE = "clave";
    private static final String TITULO = "titulo";
    private static final String MENSAJE = "mensaje";
    private static final String ACEPTAR = "aceptar";
    private static final String DATOS = "datos";
    private static final String PELIGRO = "peligro";

    /** Para algo que se puede volver a hacer. */
    public static void preguntar(@NonNull FragmentManager fm, @NonNull String clave, @StringRes int titulo,
                                 @NonNull CharSequence mensaje, @StringRes int aceptar) {
        mostrar(fm, clave, titulo, mensaje, aceptar, false, null);
    }

    /** Igual, devolviendo los datos con el resultado. */
    public static void preguntar(@NonNull FragmentManager fm, @NonNull String clave, @StringRes int titulo,
                                 @NonNull CharSequence mensaje, @StringRes int aceptar, @NonNull Bundle datos) {
        mostrar(fm, clave, titulo, mensaje, aceptar, false, datos);
    }

    /** Para algo que borra o pierde datos: el botón de aceptar va en rojo. */
    public static void advertir(@NonNull FragmentManager fm, @NonNull String clave, @StringRes int titulo,
                                @NonNull CharSequence mensaje, @StringRes int aceptar, @Nullable Bundle datos) {
        mostrar(fm, clave, titulo, mensaje, aceptar, true, datos);
    }

    private static void mostrar(FragmentManager fm, String clave, int titulo, CharSequence mensaje,
                                int aceptar, boolean peligro, @Nullable Bundle datos) {
        if (fm.isStateSaved() || fm.findFragmentByTag(clave) != null) return;
        Bundle b = new Bundle();
        b.putString(CLAVE, clave);
        b.putInt(TITULO, titulo);
        b.putCharSequence(MENSAJE, mensaje);
        b.putInt(ACEPTAR, aceptar);
        b.putBoolean(PELIGRO, peligro);
        b.putBundle(DATOS, datos == null ? new Bundle() : datos);
        ConfirmacionDialog dialogo = new ConfirmacionDialog();
        dialogo.setArguments(b);
        dialogo.show(fm, clave);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle estado) {
        Bundle b = requireArguments();
        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(b.getInt(TITULO))
                .setMessage(b.getCharSequence(MENSAJE))
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(b.getInt(ACEPTAR), (d, boton) -> getParentFragmentManager()
                        .setFragmentResult(b.getString(CLAVE, ""), b.getBundle(DATOS)))
                .create();
    }

    @Override
    public void onStart() {
        super.onStart();
        if (!requireArguments().getBoolean(PELIGRO)) return;
        AlertDialog dialogo = (AlertDialog) requireDialog();
        dialogo.getButton(DialogInterface.BUTTON_POSITIVE).setTextColor(
                MaterialColors.getColor(requireContext(), androidx.appcompat.R.attr.colorError, 0));
    }
}
