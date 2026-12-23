package com.example.trabajadera.Relevos;

import android.annotation.SuppressLint;
import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trabajadera.R;
import com.example.trabajadera.databinding.ItemTramoBinding;
import com.example.trabajadera.datos.Relevos;
import com.example.trabajadera.datos.Tramo;
import com.example.trabajadera.util.Clics;

import java.util.ArrayList;
import java.util.List;

/** Tarjetas de los tramos, en orden. Se reordenan arrastrando el asa. */
class TramoAdapter extends RecyclerView.Adapter<TramoAdapter.Vista> {

    interface Acciones {
        void editar(int posicion);

        void mover(int desde, int hasta);
    }

    static final class Vista extends RecyclerView.ViewHolder {
        final ItemTramoBinding v;

        Vista(@NonNull ItemTramoBinding v) {
            super(v.getRoot());
            this.v = v;
        }
    }

    private final Acciones acciones;
    private final List<Tramo> tramos = new ArrayList<>();
    private Relevos datos;
    private int arrastreDesde = -1;
    private int arrastreHasta = -1;

    private final ItemTouchHelper arrastre = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0) {
        @Override
        public boolean isLongPressDragEnabled() {
            return false; // solo con el asa, para que tocar la tarjeta siga abriéndola
        }

        @Override
        public boolean onMove(@NonNull RecyclerView lista, @NonNull RecyclerView.ViewHolder de,
                              @NonNull RecyclerView.ViewHolder a) {
            int desde = de.getBindingAdapterPosition();
            int hasta = a.getBindingAdapterPosition();
            if (desde < 0 || hasta < 0) return false;
            if (arrastreDesde < 0) arrastreDesde = desde;
            arrastreHasta = hasta;
            tramos.add(hasta, tramos.remove(desde));
            notifyItemMoved(desde, hasta);
            return true;
        }

        @Override public void onSwiped(@NonNull RecyclerView.ViewHolder tarjeta, int direccion) {}

        @Override
        public void clearView(@NonNull RecyclerView lista, @NonNull RecyclerView.ViewHolder tarjeta) {
            super.clearView(lista, tarjeta);
            int desde = arrastreDesde;
            int hasta = arrastreHasta;
            arrastreDesde = arrastreHasta = -1;
            if (desde >= 0 && desde != hasta) acciones.mover(desde, hasta);
            else notifyItemRangeChanged(0, getItemCount()); // los números de las tarjetas
        }
    });

    TramoAdapter(@NonNull Acciones acciones) {
        this.acciones = acciones;
    }

    @SuppressLint("NotifyDataSetChanged") // cambia poco y los números de todas las tarjetas dependen del orden
    void mostrar(@NonNull Relevos datos) {
        if (arrastreDesde >= 0) return; // al soltar llegará el orden nuevo
        this.datos = datos;
        tramos.clear();
        tramos.addAll(datos.tramos);
        notifyDataSetChanged();
    }

    @Override
    public void onAttachedToRecyclerView(@NonNull RecyclerView lista) {
        arrastre.attachToRecyclerView(lista);
    }

    @Override
    public int getItemCount() {
        return tramos.size();
    }

    @NonNull
    @Override
    public Vista onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        Vista vista = new Vista(ItemTramoBinding.inflate(LayoutInflater.from(padre.getContext()), padre, false));
        prepararAsa(vista);
        return vista;
    }

    @SuppressLint("ClickableViewAccessibility") // la alternativa accesible son las acciones de onBindViewHolder
    private void prepararAsa(@NonNull Vista vista) {
        vista.v.asa.setOnTouchListener((asa, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) arrastre.startDrag(vista);
            return false;
        });
    }

    @Override
    public void onBindViewHolder(@NonNull Vista vista, int posicion) {
        ItemTramoBinding v = vista.v;
        Context c = v.getRoot().getContext();
        Tramo tramo = tramos.get(posicion);
        v.numero.setText(String.valueOf(posicion + 1));
        v.lugar.setText(tramo.lugar);
        List<String> detalle = new ArrayList<>();
        if (!tramo.hora.isEmpty()) detalle.add(tramo.hora);
        String cuadrilla = datos == null ? null : datos.nombreDe(tramo.idCuadrilla);
        if (cuadrilla != null) detalle.add(cuadrilla);
        v.detalle.setText(TextUtils.join(" · ", detalle));
        v.detalle.setVisibility(detalle.isEmpty() ? View.GONE : View.VISIBLE);
        v.nota.setText(tramo.nota);
        v.nota.setVisibility(tramo.nota.isEmpty() ? View.GONE : View.VISIBLE);
        v.getRoot().setContentDescription(c.getString(R.string.tramo_n, posicion + 1) + ". " + tramo.lugar
                + (detalle.isEmpty() ? "" : ". " + TextUtils.join(", ", detalle))
                + (tramo.nota.isEmpty() ? "" : ". " + tramo.nota));
        Clics.alPulsar(v.getRoot(), () -> {
            int ahora = vista.getBindingAdapterPosition();
            if (ahora >= 0) acciones.editar(ahora);
        });

        View asa = v.asa;
        asa.setContentDescription(c.getString(R.string.tramo_mover, posicion + 1));
        ViewCompat.removeAccessibilityAction(asa, R.id.mover_delante);
        ViewCompat.removeAccessibilityAction(asa, R.id.mover_detras);
        if (posicion > 0) accionAccesible(asa, R.id.mover_delante, R.string.tramo_subir, posicion, posicion - 1);
        if (posicion < getItemCount() - 1) {
            accionAccesible(asa, R.id.mover_detras, R.string.tramo_bajar, posicion, posicion + 1);
        }
    }

    /** Con TalkBack no se puede arrastrar: se ofrece lo mismo en el menú de acciones. */
    private void accionAccesible(View asa, int id, int texto, int de, int a) {
        ViewCompat.replaceAccessibilityAction(asa, new AccessibilityActionCompat(id, null),
                asa.getContext().getString(texto), (vista, argumentos) -> {
                    acciones.mover(de, a);
                    return true;
                });
    }
}
