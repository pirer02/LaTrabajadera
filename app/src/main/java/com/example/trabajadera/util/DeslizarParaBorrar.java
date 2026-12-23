package com.example.trabajadera.util;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.util.Consumer;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trabajadera.R;
import com.google.android.material.color.MaterialColors;

/** Deslizar una fila hacia un lado para eliminarla, con el fondo rojo y la papelera detrás. */
public final class DeslizarParaBorrar extends ItemTouchHelper.SimpleCallback {

    private final Consumer<Integer> alDeslizar;
    private final Paint fondo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint texto = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Drawable icono;
    private final String etiqueta;
    private final float densidad;

    public static void activar(@NonNull RecyclerView lista, @NonNull Consumer<Integer> alDeslizar) {
        new ItemTouchHelper(new DeslizarParaBorrar(lista.getContext(), alDeslizar)).attachToRecyclerView(lista);
    }

    private DeslizarParaBorrar(@NonNull Context c, @NonNull Consumer<Integer> alDeslizar) {
        super(0, ItemTouchHelper.START);
        this.alDeslizar = alDeslizar;
        densidad = c.getResources().getDisplayMetrics().density;
        etiqueta = c.getString(R.string.eliminar);
        int sobreError = MaterialColors.getColor(c, com.google.android.material.R.attr.colorOnError, 0);
        fondo.setColor(MaterialColors.getColor(c, androidx.appcompat.R.attr.colorError, 0));
        texto.setColor(sobreError);
        texto.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 14,
                c.getResources().getDisplayMetrics()));
        texto.setFakeBoldText(true);
        icono = AppCompatResources.getDrawable(c, R.drawable.ic_borrar).mutate();
        icono.setTint(sobreError);
    }

    @Override
    public boolean onMove(@NonNull RecyclerView lista, @NonNull RecyclerView.ViewHolder v,
                          @NonNull RecyclerView.ViewHolder destino) {
        return false;
    }

    /** Los anuncios de la lista no se borran. */
    @Override
    public int getSwipeDirs(@NonNull RecyclerView lista, @NonNull RecyclerView.ViewHolder v) {
        return v.itemView.getTag(R.id.es_anuncio) != null ? 0 : super.getSwipeDirs(lista, v);
    }

    @Override
    public void onSwiped(@NonNull RecyclerView.ViewHolder v, int direccion) {
        int posicion = v.getBindingAdapterPosition();
        if (posicion != RecyclerView.NO_POSITION) alDeslizar.accept(posicion);
    }

    @Override
    public void onChildDraw(@NonNull Canvas lienzo, @NonNull RecyclerView lista,
                            @NonNull RecyclerView.ViewHolder v, float dx, float dy, int accion, boolean activo) {
        if (dx != 0) pintarFondo(lienzo, v.itemView, dx);
        super.onChildDraw(lienzo, lista, v, dx, dy, accion, activo);
    }

    private void pintarFondo(Canvas lienzo, View fila, float dx) {
        float radio = 20 * densidad;
        int margen = (int) (20 * densidad);
        int lado = (int) (24 * densidad);
        int centro = (fila.getTop() + fila.getBottom()) / 2;
        boolean haciaIzquierda = dx < 0;

        lienzo.save();
        // Solo el hueco que va dejando la fila, para que no asome por debajo de sus esquinas
        if (haciaIzquierda) lienzo.clipRect(fila.getRight() + dx - radio, fila.getTop(), fila.getRight(), fila.getBottom());
        else lienzo.clipRect(fila.getLeft(), fila.getTop(), fila.getLeft() + dx + radio, fila.getBottom());
        lienzo.drawRoundRect(fila.getLeft(), fila.getTop(), fila.getRight(), fila.getBottom(), radio, radio, fondo);

        int x = haciaIzquierda ? fila.getRight() - margen - lado : fila.getLeft() + margen;
        icono.setBounds(x, centro - lado / 2, x + lado, centro + lado / 2);
        icono.draw(lienzo);
        float base = centro - (texto.ascent() + texto.descent()) / 2;
        if (haciaIzquierda) {
            texto.setTextAlign(Paint.Align.RIGHT);
            lienzo.drawText(etiqueta, x - 8 * densidad, base, texto);
        } else {
            texto.setTextAlign(Paint.Align.LEFT);
            lienzo.drawText(etiqueta, x + lado + 8 * densidad, base, texto);
        }
        lienzo.restore();
    }
}
