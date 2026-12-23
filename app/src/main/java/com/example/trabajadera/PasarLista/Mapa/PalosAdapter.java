package com.example.trabajadera.PasarLista.Mapa;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.PasarLista.PositionCell;
import com.example.trabajadera.R;
import com.example.trabajadera.databinding.ItemPaloBinding;
import com.example.trabajadera.databinding.ItemPosicionMapaBinding;
import com.example.trabajadera.logica.EditorMapa;
import com.example.trabajadera.logica.Formato;
import com.example.trabajadera.logica.Puesto;
import com.example.trabajadera.logica.Textos;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;

import java.util.List;

/** Dibuja cada trabajadera (palo) con sus puestos y deja cambiarlas de orden arrastrando. */
class PalosAdapter extends RecyclerView.Adapter<PalosAdapter.Palo> {

    interface Acciones {
        void tocar(@NonNull PositionCell celda);
        void trabajaderaMovida();
    }

    static final class Palo extends RecyclerView.ViewHolder {
        final ItemPaloBinding v;

        Palo(@NonNull ItemPaloBinding v) {
            super(v.getRoot());
            this.v = v;
        }
    }

    private final EditorMapa editor;
    private final Acciones acciones;
    private final ItemTouchHelper arrastre = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0) {
        private boolean movida;

        /** Se arrastra desde el asa: así mantener pulsado un puesto no mueve la trabajadera sin querer. */
        @Override public boolean isLongPressDragEnabled() { return false; }

        @Override
        public boolean onMove(@NonNull RecyclerView lista, @NonNull RecyclerView.ViewHolder de,
                              @NonNull RecyclerView.ViewHolder a) {
            mover(de.getBindingAdapterPosition(), a.getBindingAdapterPosition());
            movida = true;
            return true;
        }

        @Override public void onSwiped(@NonNull RecyclerView.ViewHolder palo, int direccion) {}

        @Override
        public void clearView(@NonNull RecyclerView lista, @NonNull RecyclerView.ViewHolder palo) {
            super.clearView(lista, palo);
            if (movida) acciones.trabajaderaMovida();
            movida = false;
        }
    });

    PalosAdapter(@NonNull EditorMapa editor, @NonNull Acciones acciones) {
        this.editor = editor;
        this.acciones = acciones;
    }

    @Override
    public void onAttachedToRecyclerView(@NonNull RecyclerView lista) {
        arrastre.attachToRecyclerView(lista);
    }

    @Override
    public int getItemCount() {
        return editor.cuadrante().filas().size();
    }

    private void mover(int de, int a) {
        if (de < 0 || a < 0) return;
        editor.cuadrante().moverTrabajadera(de, a);
        notifyItemMoved(de, a);
    }

    @NonNull
    @Override
    public Palo onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        LayoutInflater inflador = LayoutInflater.from(padre.getContext());
        Palo palo = new Palo(ItemPaloBinding.inflate(inflador, padre, false));
        int puestos = editor.cuadrante().filas().get(0).size();
        for (int i = 0; i < puestos; i++) {
            View puesto = ItemPosicionMapaBinding.inflate(inflador, palo.v.puestos, false).getRoot();
            LinearLayout.LayoutParams medidas = (LinearLayout.LayoutParams) puesto.getLayoutParams();
            medidas.width = 0;
            medidas.weight = 1; // todos los puestos se reparten el ancho, sean los que sean
            palo.v.puestos.addView(puesto);
        }
        prepararAsa(palo);
        return palo;
    }

    @SuppressLint("ClickableViewAccessibility") // la alternativa accesible son las acciones de onBindViewHolder
    private void prepararAsa(@NonNull Palo palo) {
        palo.v.asa.setOnTouchListener((asa, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) arrastre.startDrag(palo);
            return false;
        });
    }

    @Override
    public void onBindViewHolder(@NonNull Palo palo, int posicion) {
        Context c = palo.itemView.getContext();
        List<PositionCell> fila = editor.cuadrante().filas().get(posicion);
        palo.v.numero.setText(c.getString(R.string.mapa_trabajadera, posicion + 1));
        for (int i = 0; i < fila.size(); i++) {
            pintarPuesto(ItemPosicionMapaBinding.bind(palo.v.puestos.getChildAt(i)), fila.get(i));
        }

        View asa = palo.v.asa;
        asa.setContentDescription(c.getString(R.string.mapa_mover, posicion + 1));
        ViewCompat.removeAccessibilityAction(asa, R.id.mover_delante);
        ViewCompat.removeAccessibilityAction(asa, R.id.mover_detras);
        if (posicion > 0) accionAccesible(asa, R.id.mover_delante, R.string.mapa_mover_delante, posicion, posicion - 1);
        if (posicion < getItemCount() - 1) {
            accionAccesible(asa, R.id.mover_detras, R.string.mapa_mover_detras, posicion, posicion + 1);
        }
    }

    /** Con TalkBack no se puede arrastrar: se ofrece lo mismo en el menú de acciones. */
    private void accionAccesible(View asa, int id, int texto, int de, int a) {
        ViewCompat.replaceAccessibilityAction(asa,
                new androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat(id, null),
                asa.getContext().getString(texto), (vista, argumentos) -> {
                    mover(de, a);
                    acciones.trabajaderaMovida();
                    return true;
                });
    }

    private void pintarPuesto(@NonNull ItemPosicionMapaBinding v, @NonNull PositionCell celda) {
        Costalero costalero = celda.costalero;
        Context c = v.getRoot().getContext();
        MaterialCardView tarjeta = v.getRoot();
        boolean elegido = costalero != null && costalero == editor.seleccionado();
        boolean posibleDestino = editor.seleccionado() != null && !elegido;

        int fondo = elegido ? com.google.android.material.R.attr.colorPrimaryContainer
                : costalero == null ? com.google.android.material.R.attr.colorSurface
                : com.google.android.material.R.attr.colorSurfaceContainerHighest;
        int texto = elegido ? com.google.android.material.R.attr.colorOnPrimaryContainer
                : costalero == null ? com.google.android.material.R.attr.colorOnSurfaceVariant
                : com.google.android.material.R.attr.colorOnSurface;
        tarjeta.setCardBackgroundColor(MaterialColors.getColor(tarjeta, fondo));
        tarjeta.setStrokeColor(MaterialColors.getColor(tarjeta, posibleDestino
                ? androidx.appcompat.R.attr.colorPrimary
                : costalero == null ? com.google.android.material.R.attr.colorOutlineVariant : fondo));
        int color = MaterialColors.getColor(tarjeta, texto);
        v.nombre.setTextColor(color);
        v.rol.setTextColor(color);
        v.apellido.setTextColor(color);
        List<List<PositionCell>> filas = editor.cuadrante().filas();
        String rol = c.getString(Puesto.de(celda.fila, celda.columna, filas.size(), filas.get(0).size()).nombre);
        v.rol.setText(rol);
        v.altura.setTextColor(color);

        boolean ocupado = costalero != null;
        v.apellido.setVisibility(ocupado ? View.VISIBLE : View.GONE);
        v.altura.setVisibility(ocupado ? View.VISIBLE : View.GONE);
        if (ocupado) {
            v.nombre.setText(costalero.getNombre());
            v.apellido.setText(Textos.primerApellido(costalero.getApellido()));
            v.altura.setText(Formato.numero(costalero.getAlturaTotal()));
            tarjeta.setContentDescription(c.getString(R.string.mapa_desc_ocupado, celda.posicionAbs,
                    costalero.getNombreCompleto(), Formato.cm(costalero.getAlturaTotal()), rol));
        } else {
            v.nombre.setText(R.string.mapa_libre);
            tarjeta.setContentDescription(c.getString(R.string.mapa_desc_libre, celda.posicionAbs, rol));
        }
        tarjeta.setSelected(elegido);
        tarjeta.setOnClickListener(t -> acciones.tocar(celda));
    }
}
