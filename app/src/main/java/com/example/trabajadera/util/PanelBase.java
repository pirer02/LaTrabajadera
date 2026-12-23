package com.example.trabajadera.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

/** Panel inferior que se abre entero, también con el teléfono tumbado. */
public abstract class PanelBase extends BottomSheetDialogFragment {

    @Override
    public void onStart() {
        super.onStart();
        BottomSheetBehavior<?> panel = ((BottomSheetDialog) requireDialog()).getBehavior();
        panel.setSkipCollapsed(true);
        panel.setState(BottomSheetBehavior.STATE_EXPANDED);
    }

    @Override
    public void show(@NonNull FragmentManager fm, @Nullable String etiqueta) {
        // Si la app acaba de pasar a segundo plano no se puede abrir, y tampoco hace falta
        if (!fm.isStateSaved() && fm.findFragmentByTag(etiqueta) == null) super.show(fm, etiqueta);
    }
}
