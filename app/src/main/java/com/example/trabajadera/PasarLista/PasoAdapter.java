package com.example.trabajadera.PasarLista;

import android.content.res.Resources;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.widget.PopupMenu;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trabajadera.Destino;
import com.example.trabajadera.R;
import com.example.trabajadera.databinding.ItemPasoBinding;
import com.example.trabajadera.util.Clics;

/** Tarjetas de la pantalla de inicio. */
public class PasoAdapter extends ListAdapter<Paso, PasoAdapter.Vista> {

    public interface Acciones {
        void abrir(@NonNull Paso paso, @NonNull Destino destino);

        void citar(@NonNull Paso paso);

        void compartir(@NonNull Paso paso);
        void eliminar(@NonNull Paso paso);
    }

    public static final class Vista extends RecyclerView.ViewHolder {
        final ItemPasoBinding v;

        Vista(@NonNull ItemPasoBinding v) {
            super(v.getRoot());
            this.v = v;
        }
    }

    private final Acciones acciones;

    public PasoAdapter(@NonNull Acciones acciones) {
        super(new DiffUtil.ItemCallback<Paso>() {
            @Override
            public boolean areItemsTheSame(@NonNull Paso a, @NonNull Paso b) {
                return a.getId().equals(b.getId());
            }

            @Override
            public boolean areContentsTheSame(@NonNull Paso a, @NonNull Paso b) {
                return a.igualQue(b);
            }
        });
        this.acciones = acciones;
    }

    @NonNull
    @Override
    public Vista onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        return new Vista(ItemPasoBinding.inflate(LayoutInflater.from(padre.getContext()), padre, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Vista vista, int posicion) {
        Paso paso = getItem(posicion);
        ItemPasoBinding v = vista.v;
        Resources r = v.getRoot().getResources();

        v.icono.setImageResource(paso.esMisterio() ? R.drawable.ic_cruz : R.drawable.ic_corona);
        v.nombre.setText(paso.getPaso());
        v.hermandad.setText(paso.getHermandadYCiudad());
        v.capataz.setText(r.getString(R.string.capataz_de, paso.getCapataz()));
        v.compartido.setVisibility(paso.esCompartido() ? View.VISIBLE : View.GONE);
        v.compartido.setText(paso.getPropietarioNombre().isEmpty() ? r.getString(R.string.compartido)
                : r.getString(R.string.compartido_por, paso.getPropietarioNombre()));
        mostrarSi(!paso.getCapataz().isEmpty(), v.capataz);
        v.tipo.setText(paso.getTipoPaso());
        mostrarSi(!paso.getTipoPaso().isEmpty(), v.tipo);
        v.trabajaderas.setText(r.getQuantityString(R.plurals.trabajaderas,
                paso.getTrabajaderas(), paso.getTrabajaderas()));
        mostrarSi(paso.getTrabajaderas() > 0, v.trabajaderas);
        v.costaleros.setText(r.getQuantityString(R.plurals.costaleros,
                paso.getCostaleros(), paso.getCostaleros()));
        mostrarSi(paso.getCostaleros() > 0, v.costaleros);

        Clics.alPulsar(v.tarjeta, () -> acciones.abrir(paso, Destino.LISTA));
        v.botonMas.setContentDescription(r.getString(R.string.mas_opciones) + ": " + paso.getPaso());
        Clics.alPulsar(v.botonMas, () -> {
            PopupMenu menu = new PopupMenu(v.getRoot().getContext(), v.botonMas, Gravity.END);
            opcion(menu, R.string.ver_mapa, () -> acciones.abrir(paso, Destino.MAPA));
            opcion(menu, R.string.historial, () -> acciones.abrir(paso, Destino.HISTORIAL));
            opcion(menu, R.string.relevos, () -> acciones.abrir(paso, Destino.RELEVOS));
            opcion(menu, R.string.citacion, () -> acciones.citar(paso));
            opcion(menu, R.string.editar, () -> acciones.abrir(paso, Destino.EDITAR));
            if (!paso.esCompartido()) opcion(menu, R.string.compartir_paso, () -> acciones.compartir(paso));
            // Uno compartido no se puede borrar: es de otro
            opcion(menu, paso.esCompartido() ? R.string.dejar_de_ver : R.string.eliminar, () -> acciones.eliminar(paso));
            menu.show();
        });
    }

    private static void opcion(@NonNull PopupMenu menu, @StringRes int texto, @NonNull Runnable accion) {
        menu.getMenu().add(texto).setOnMenuItemClickListener(pulsada -> {
            accion.run();
            return true;
        });
    }

    private static void mostrarSi(boolean visible, @NonNull View vista) {
        vista.setVisibility(visible ? View.VISIBLE : View.GONE);
    }
}
