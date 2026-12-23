package com.example.trabajadera.PasarLista;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.util.Consumer;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.CrearPaso.Costaleros.CostaleroAdapter;
import com.example.trabajadera.R;
import com.example.trabajadera.databinding.ItemCostaleroEditarBinding;
import com.example.trabajadera.util.Clics;
import com.google.android.material.color.MaterialColors;

import java.util.Collections;
import java.util.Map;

/** Lista de asistencia: tocar a alguien lo marca como presente o ausente. */
class AsistenciaAdapter extends ListAdapter<Costalero, AsistenciaAdapter.Vista> {

    static final class Vista extends RecyclerView.ViewHolder {
        final ItemCostaleroEditarBinding v;

        Vista(@NonNull ItemCostaleroEditarBinding v) {
            super(v.getRoot());
            this.v = v;
        }
    }

    private final Consumer<Costalero> alMarcar;
    /** Ensayos seguidos que lleva sin venir cada uno, si se sabe. */
    private Map<String, Integer> faltas = Collections.emptyMap();
    @Nullable private final Consumer<Costalero> alEditar;
    @Nullable private final Consumer<Costalero> alEliminar;

    /** Sin las dos últimas acciones la lista solo sirve para marcar. */
    AsistenciaAdapter(@NonNull Consumer<Costalero> alMarcar, @Nullable Consumer<Costalero> alEditar,
                      @Nullable Consumer<Costalero> alEliminar) {
        super(CostaleroAdapter.COMPARADOR);
        this.alMarcar = alMarcar;
        this.alEditar = alEditar;
        this.alEliminar = alEliminar;
    }

    void ponerFaltas(@NonNull Map<String, Integer> faltas) {
        if (faltas.equals(this.faltas)) return;
        this.faltas = faltas;
        notifyItemRangeChanged(0, getItemCount());
    }

    @NonNull
    @Override
    public Vista onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        Vista vista = new Vista(ItemCostaleroEditarBinding.inflate(
                LayoutInflater.from(padre.getContext()), padre, false));
        vista.v.botonEditar.setVisibility(alEditar == null ? View.GONE : View.VISIBLE);
        if (alEliminar == null) return vista;
        // Con TalkBack no se puede deslizar: se ofrece lo mismo en el menú de acciones
        ViewCompat.addAccessibilityAction(vista.itemView, padre.getContext().getString(R.string.eliminar),
                (fila, argumentos) -> {
                    int posicion = vista.getBindingAdapterPosition();
                    if (posicion != RecyclerView.NO_POSITION) alEliminar.accept(getItem(posicion));
                    return true;
                });
        return vista;
    }

    @Override
    public void onBindViewHolder(@NonNull Vista vista, int posicion) {
        Costalero c = getItem(posicion);
        ItemCostaleroEditarBinding v = vista.v;
        Context contexto = v.getRoot().getContext();

        v.presente.setChecked(c.isAsistencia());
        v.nombre.setText(c.getNombreCompleto());
        v.altura.setText(CostaleroAdapter.altura(contexto, c));
        // En un ensayo antiguo, de quien ya no está en la cuadrilla solo se conserva el nombre
        v.altura.setVisibility(c.getAltura() > 0 ? View.VISIBLE : View.GONE);
        // Si hoy ha venido, la racha se ha acabado
        Integer seguidas = c.isAsistencia() ? null : faltas.get(c.getId());
        boolean alerta = seguidas != null && seguidas >= FragHistorial.FALTAS_PARA_AVISAR;
        v.faltas.setVisibility(alerta ? View.VISIBLE : View.GONE);
        if (alerta) v.faltas.setText(contexto.getResources().getQuantityString(R.plurals.lleva_sin_venir, seguidas, seguidas));
        v.getRoot().setCardBackgroundColor(MaterialColors.getColor(v.getRoot(), c.isAsistencia()
                ? com.google.android.material.R.attr.colorSecondaryContainer
                : com.google.android.material.R.attr.colorSurfaceContainer));
        ViewCompat.setStateDescription(v.getRoot(),
                contexto.getString(c.isAsistencia() ? R.string.presente : R.string.ausente));
        v.getRoot().setOnClickListener(fila -> alMarcar.accept(c));
        if (alEditar == null) return;
        v.botonEditar.setContentDescription(contexto.getString(R.string.editar_a, c.getNombreCompleto()));
        Clics.alPulsar(v.botonEditar, () -> alEditar.accept(c));
    }
}
