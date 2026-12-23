package com.example.trabajadera.CrearPaso.Costaleros;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.util.Consumer;
import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trabajadera.R;
import com.example.trabajadera.databinding.ItemCostaleroBinding;
import com.example.trabajadera.logica.Formato;
import com.example.trabajadera.util.Clics;

/** Costaleros del paso que se está creando. Tocar a alguien abre su ficha. */
public class CostaleroAdapter extends ListAdapter<Costalero, CostaleroAdapter.Vista> {

    public static final DiffUtil.ItemCallback<Costalero> COMPARADOR = new DiffUtil.ItemCallback<Costalero>() {
        @Override
        public boolean areItemsTheSame(@NonNull Costalero a, @NonNull Costalero b) {
            return a.getId().equals(b.getId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull Costalero a, @NonNull Costalero b) {
            return a.igualQue(b);
        }
    };

    public static final class Vista extends RecyclerView.ViewHolder {
        final ItemCostaleroBinding v;

        Vista(@NonNull ItemCostaleroBinding v) {
            super(v.getRoot());
            this.v = v;
        }
    }

    private final Consumer<Costalero> alEditar;
    private final Consumer<Costalero> alEliminar;

    public CostaleroAdapter(@NonNull Consumer<Costalero> alEditar, @NonNull Consumer<Costalero> alEliminar) {
        super(COMPARADOR);
        this.alEditar = alEditar;
        this.alEliminar = alEliminar;
    }

    /** "175 cm" o, con suplemento, "175 + 1,5 = 176,5 cm". */
    @NonNull
    public static String altura(@NonNull Context contexto, @NonNull Costalero c) {
        return c.getSuplementos() > 0 ? contexto.getString(R.string.altura_con_suplemento,
                Formato.numero(c.getAltura()), Formato.numero(c.getSuplementos()),
                Formato.cm(c.getAlturaTotal())) : Formato.cm(c.getAltura());
    }

    @NonNull
    @Override
    public Vista onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        Vista vista = new Vista(ItemCostaleroBinding.inflate(
                LayoutInflater.from(padre.getContext()), padre, false));
        ViewCompat.replaceAccessibilityAction(vista.itemView, AccessibilityActionCompat.ACTION_CLICK,
                padre.getContext().getString(R.string.editar), null);
        return vista;
    }

    @Override
    public void onBindViewHolder(@NonNull Vista vista, int posicion) {
        Costalero c = getItem(posicion);
        Context contexto = vista.itemView.getContext();
        vista.v.nombre.setText(c.getNombreCompleto());
        vista.v.altura.setText(altura(contexto, c));
        vista.v.botonEliminar.setContentDescription(
                contexto.getString(R.string.eliminar_a, c.getNombreCompleto()));
        Clics.alPulsar(vista.itemView, () -> alEditar.accept(c));
        Clics.alPulsar(vista.v.botonEliminar, () -> alEliminar.accept(c));
    }
}
