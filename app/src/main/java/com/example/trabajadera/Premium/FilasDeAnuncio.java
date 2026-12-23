package com.example.trabajadera.Premium;

import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trabajadera.R;

/**
 * Filas de anuncio para ponerlas detrás de otra lista con un ConcatAdapter. No hay ninguna hasta que
 * llega un anuncio que enseñar, para no dejar huecos vacíos.
 */
public final class FilasDeAnuncio extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private final Publicidad.Nativos nativos;
    private final int maximo;
    private int cargados;
    private boolean activas = true;
    private int filas;

    public FilasDeAnuncio(@NonNull Publicidad.Nativos nativos, int maximo) {
        this.nativos = nativos;
        this.maximo = maximo;
    }

    public void ponerCargados(int cuantos) {
        cargados = cuantos;
        actualizar();
    }

    /** Sin nada más en la lista (una búsqueda sin resultados), tampoco anuncios. */
    public void activar(boolean si) {
        activas = si;
        actualizar();
    }

    private void actualizar() {
        int nuevas = activas ? Math.min(cargados, maximo) : 0;
        if (nuevas == filas) return;
        filas = nuevas;
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return filas;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        return fila(nativos.crear(padre));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder vista, int posicion) {
        nativos.pintar(vista.itemView, posicion);
    }

    /** Una fila de anuncio, marcada para que no se pueda deslizar para borrar. */
    @NonNull
    public static RecyclerView.ViewHolder fila(@NonNull View tarjeta) {
        tarjeta.setTag(R.id.es_anuncio, Boolean.TRUE);
        return new RecyclerView.ViewHolder(tarjeta) {};
    }
}
