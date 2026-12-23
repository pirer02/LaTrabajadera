package com.example.trabajadera.util;

import android.content.Context;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;

import com.example.trabajadera.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.progressindicator.CircularProgressIndicatorSpec;
import com.google.android.material.progressindicator.IndeterminateDrawable;

/** Convierte un botón en su propio indicador de espera, y evita así que se pulse dos veces. */
public final class BotonEspera {

    private BotonEspera() {}

    public static void poner(@NonNull MaterialButton boton, boolean esperando) {
        boolean yaEsperaba = boton.getIcon() instanceof IndeterminateDrawable;
        boton.setEnabled(!esperando);
        if (esperando == yaEsperaba) return;
        if (esperando) {
            boton.setTag(R.id.icono_original, boton.getIcon());
            boton.setIcon(rueda(boton.getContext()));
        } else {
            boton.setIcon((Drawable) boton.getTag(R.id.icono_original));
        }
    }

    private static Drawable rueda(Context contexto) {
        CircularProgressIndicatorSpec aspecto = new CircularProgressIndicatorSpec(contexto, null, 0,
                com.google.android.material.R.style.Widget_Material3_CircularProgressIndicator_ExtraSmall);
        aspecto.indicatorColors = new int[]{MaterialColors.getColor(contexto,
                com.google.android.material.R.attr.colorOnSurface, 0)};
        return IndeterminateDrawable.createCircularDrawable(contexto, aspecto);
    }
}
