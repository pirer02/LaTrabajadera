package com.example.trabajadera.util;

import android.content.res.Configuration;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Space;

import androidx.annotation.NonNull;

/**
 * Con el teléfono tumbado apenas hay altura: los controles de arriba y de abajo pasan a una columna
 * lateral y el contenido se queda con toda la altura.
 */
public final class DosColumnas {

    private static final int ANCHO_MINIMO_DP = 600;
    private static final int ANCHO_LATERAL_DP = 340;

    private DosColumnas() {}

    /**
     * @param cuerpo    columna con los controles y un único contenido
     * @param controles en orden; el último se coloca abajo, al alcance del pulgar
     * @return si la pantalla está tumbada y se ha repartido en dos columnas
     */
    public static boolean siEstaTumbado(@NonNull LinearLayout cuerpo, @NonNull View... controles) {
        Configuration pantalla = cuerpo.getResources().getConfiguration();
        if (pantalla.orientation != Configuration.ORIENTATION_LANDSCAPE
                || pantalla.screenWidthDp < ANCHO_MINIMO_DP) return false;

        LinearLayout lateral = new LinearLayout(cuerpo.getContext());
        lateral.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < controles.length; i++) {
            if (i == controles.length - 1) lateral.addView(new Space(cuerpo.getContext()), medidas(1, 0, 1));
            cuerpo.removeView(controles[i]);
            lateral.addView(controles[i]);
        }
        cuerpo.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < cuerpo.getChildCount(); i++) {
            cuerpo.getChildAt(i).setLayoutParams(medidas(0, ViewGroup.LayoutParams.MATCH_PARENT, 1));
        }
        float densidad = cuerpo.getResources().getDisplayMetrics().density;
        cuerpo.addView(lateral, medidas(Math.round(ANCHO_LATERAL_DP * densidad),
                ViewGroup.LayoutParams.MATCH_PARENT, 0));
        return true;
    }

    private static LinearLayout.LayoutParams medidas(int ancho, int alto, int peso) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ancho, alto, peso);
        p.gravity = Gravity.TOP;
        return p;
    }
}
