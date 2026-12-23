package com.example.trabajadera.util;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.core.util.Consumer;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trabajadera.databinding.ItemOpcionBinding;

import java.util.List;

/** Lista corta de un panel en la que se elige una sola cosa. */
public final class OpcionesAdapter extends RecyclerView.Adapter<OpcionesAdapter.Vista> {

    public static final class Opcion {
        final String id;
        final String nombre;
        final String detalle;

        public Opcion(@NonNull String id, @NonNull String nombre, @NonNull String detalle) {
            this.id = id;
            this.nombre = nombre;
            this.detalle = detalle;
        }
    }

    static final class Vista extends RecyclerView.ViewHolder {
        final ItemOpcionBinding v;

        Vista(@NonNull ItemOpcionBinding v) {
            super(v.getRoot());
            this.v = v;
        }
    }

    @DrawableRes private final int icono;
    private final List<Opcion> opciones;
    private final Consumer<String> alElegir;

    public OpcionesAdapter(@DrawableRes int icono, @NonNull List<Opcion> opciones,
                           @NonNull Consumer<String> alElegir) {
        this.icono = icono;
        this.opciones = opciones;
        this.alElegir = alElegir;
    }

    @NonNull
    @Override
    public Vista onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        Vista vista = new Vista(ItemOpcionBinding.inflate(LayoutInflater.from(padre.getContext()), padre, false));
        vista.v.icono.setImageResource(icono);
        return vista;
    }

    @Override
    public void onBindViewHolder(@NonNull Vista vista, int posicion) {
        Opcion o = opciones.get(posicion);
        vista.v.nombre.setText(o.nombre);
        vista.v.detalle.setText(o.detalle);
        vista.v.detalle.setVisibility(o.detalle.isEmpty() ? View.GONE : View.VISIBLE);
        Clics.alPulsar(vista.itemView, () -> alElegir.accept(o.id));
    }

    @Override
    public int getItemCount() {
        return opciones.size();
    }
}
