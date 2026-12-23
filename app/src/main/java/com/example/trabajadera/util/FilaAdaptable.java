package com.example.trabajadera.util;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Fila que pasa a columna si sus elementos no caben seguidos, por ejemplo con la letra muy grande. */
public class FilaAdaptable extends LinearLayout {

    public FilaAdaptable(@NonNull Context contexto, @Nullable AttributeSet atributos) {
        super(contexto, atributos);
    }

    @Override
    protected void onMeasure(int ancho, int alto) {
        int libre = MeasureSpec.getSize(ancho) - getPaddingLeft() - getPaddingRight();
        int sinLimite = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        for (int i = 0; i < getChildCount(); i++) {
            View hijo = getChildAt(i);
            if (hijo.getVisibility() == GONE) continue;
            hijo.measure(sinLimite, sinLimite);
            libre -= hijo.getMeasuredWidth();
        }
        setOrientation(libre >= 0 ? HORIZONTAL : VERTICAL);
        super.onMeasure(ancho, alto);
    }
}
