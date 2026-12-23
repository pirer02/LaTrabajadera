package com.example.trabajadera.PasarLista;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.util.Consumer;
import androidx.core.widget.TextViewCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trabajadera.Premium.FilasDeAnuncio;
import com.example.trabajadera.Premium.Publicidad;
import com.example.trabajadera.R;
import com.example.trabajadera.databinding.ItemHistorialBinding;
import com.example.trabajadera.logica.Formato;
import com.example.trabajadera.util.Clics;
import com.google.android.material.color.MaterialColors;

/**
 * Filas con una barra de asistencia, de un ensayo o de una persona, los títulos que las agrupan y, sin
 * Premium, alguna tarjeta de anuncio entre medias.
 */
class HistorialAdapter extends ListAdapter<HistorialAdapter.Fila, RecyclerView.ViewHolder> {

    static final class Fila {
        /** Fecha del ensayo o id del costalero; vacío en los títulos. */
        final String id;
        /** Día del mes, o vacío si la fila es de una persona. */
        final String dia;
        final String titulo;
        final String detalle;
        final int vino;
        final int total;
        /** Lleva varios ensayos seguidos sin venir: el detalle va en rojo. */
        final boolean alerta;
        /** Qué anuncio va en esta fila, o -1 si no es un anuncio. */
        final int anuncio;

        Fila(@NonNull String id, @NonNull String dia, @NonNull String titulo, @NonNull String detalle,
             int vino, int total) {
            this(id, dia, titulo, detalle, vino, total, false);
        }

        Fila(@NonNull String id, @NonNull String dia, @NonNull String titulo, @NonNull String detalle,
             int vino, int total, boolean alerta) {
            this.id = id;
            this.dia = dia;
            this.titulo = titulo;
            this.detalle = detalle;
            this.vino = vino;
            this.total = total;
            this.alerta = alerta;
            this.anuncio = -1;
        }

        private Fila(int anuncio) {
            id = "\u0001anuncio" + anuncio; // ninguna fecha ni id de costalero empieza así
            dia = "";
            titulo = "";
            detalle = "";
            vino = 0;
            total = 0;
            alerta = false;
            this.anuncio = anuncio;
        }

        @NonNull
        static Fila anuncio(int cual) {
            return new Fila(cual);
        }

        @NonNull
        static Fila titulo(@NonNull String texto) {
            return new Fila("", "", texto, "", 0, 0);
        }

        /** De quien no ha faltado nunca no hay nada más que enseñar. */
        boolean pulsable() {
            return !dia.isEmpty() || vino < total;
        }
    }

    private static final DiffUtil.ItemCallback<Fila> COMPARADOR = new DiffUtil.ItemCallback<Fila>() {
        @Override
        public boolean areItemsTheSame(@NonNull Fila a, @NonNull Fila b) {
            return a.id.equals(b.id) && (!a.id.isEmpty() || a.titulo.equals(b.titulo));
        }

        @Override
        public boolean areContentsTheSame(@NonNull Fila a, @NonNull Fila b) {
            return a.titulo.equals(b.titulo) && a.detalle.equals(b.detalle)
                    && a.vino == b.vino && a.total == b.total && a.alerta == b.alerta && a.anuncio == b.anuncio;
        }
    };

    private static final class Titulo extends RecyclerView.ViewHolder {
        Titulo(@NonNull View vista) {
            super(vista);
        }
    }

    private static final class Vista extends RecyclerView.ViewHolder {
        final ItemHistorialBinding v;

        Vista(@NonNull ItemHistorialBinding v) {
            super(v.getRoot());
            this.v = v;
        }
    }

    private final Consumer<String> alPulsar;
    private final Publicidad.Nativos anuncios;

    HistorialAdapter(@NonNull Consumer<String> alPulsar, @NonNull Publicidad.Nativos anuncios) {
        super(COMPARADOR);
        this.alPulsar = alPulsar;
        this.anuncios = anuncios;
    }

    @Override
    public int getItemViewType(int posicion) {
        Fila f = getItem(posicion);
        return f.anuncio >= 0 ? R.layout.item_anuncio
                : f.id.isEmpty() ? R.layout.item_seccion : R.layout.item_historial;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        if (tipo == R.layout.item_anuncio) {
            View tarjeta = anuncios.crear(padre);
            // Con el mismo margen que las demás filas
            ViewGroup.MarginLayoutParams medidas = (ViewGroup.MarginLayoutParams) tarjeta.getLayoutParams();
            if (medidas != null) {
                int vertical = Math.round(4 * padre.getResources().getDisplayMetrics().density);
                medidas.setMargins(0, vertical, 0, vertical);
            }
            return FilasDeAnuncio.fila(tarjeta);
        }
        LayoutInflater inflador = LayoutInflater.from(padre.getContext());
        return tipo == R.layout.item_seccion ? new Titulo(inflador.inflate(tipo, padre, false))
                : new Vista(ItemHistorialBinding.inflate(inflador, padre, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder vista, int posicion) {
        Fila f = getItem(posicion);
        if (f.anuncio >= 0) {
            anuncios.pintar(vista.itemView, f.anuncio);
            return;
        }
        if (vista instanceof Titulo) {
            ((TextView) vista.itemView).setText(f.titulo);
            return;
        }
        ItemHistorialBinding v = ((Vista) vista).v;
        boolean hayDatos = f.total > 0;
        v.dia.setText(f.dia);
        v.dia.setVisibility(f.dia.isEmpty() ? View.GONE : View.VISIBLE);
        v.titulo.setText(f.titulo);
        v.titulo.setContentDescription(f.dia.isEmpty() ? null : f.titulo + " " + f.dia); // "Domingo 13"
        v.detalle.setText(f.detalle);
        int color = MaterialColors.getColor(v.detalle, f.alerta
                ? com.google.android.material.R.attr.colorError : com.google.android.material.R.attr.colorOnSurfaceVariant);
        v.detalle.setTextColor(color);
        v.detalle.setCompoundDrawablesRelativeWithIntrinsicBounds(f.alerta ? R.drawable.ic_alerta_pequena : 0, 0, 0, 0);
        TextViewCompat.setCompoundDrawableTintList(v.detalle, ColorStateList.valueOf(color));
        v.porcentaje.setText(hayDatos ? Formato.porcentaje(f.vino, f.total) : "");
        v.progreso.setVisibility(hayDatos ? View.VISIBLE : View.GONE);
        v.progreso.setMax(Math.max(1, f.total));
        v.progreso.setProgressCompat(f.vino, false);
        Clics.alPulsar(v.getRoot(), () -> alPulsar.accept(f.id));
        v.getRoot().setClickable(f.pulsable());
        v.getRoot().setFocusable(f.pulsable());
    }
}
