package com.example.trabajadera.util;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Columna que respeta android:maxWidth, para que los formularios y las listas no se estiren de
 * lado a lado en tabletas y pantallas apaisadas. Se centra con layout_gravity.
 */
public class ColumnaCentrada extends LinearLayout {

    private final int anchoMaximo;

    public ColumnaCentrada(@NonNull Context contexto, @Nullable AttributeSet atributos) {
        super(contexto, atributos);
        TypedArray a = contexto.obtainStyledAttributes(atributos, new int[]{android.R.attr.maxWidth});
        anchoMaximo = a.getDimensionPixelSize(0, Integer.MAX_VALUE);
        a.recycle();
    }

    @Override
    protected void onMeasure(int ancho, int alto) {
        int modo = MeasureSpec.getMode(ancho);
        if (modo != MeasureSpec.UNSPECIFIED && MeasureSpec.getSize(ancho) > anchoMaximo) {
            ancho = MeasureSpec.makeMeasureSpec(anchoMaximo, modo);
        }
        super.onMeasure(ancho, alto);
    }
}
