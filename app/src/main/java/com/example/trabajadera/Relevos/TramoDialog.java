package com.example.trabajadera.Relevos;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.os.BundleCompat;
import androidx.fragment.app.FragmentManager;

import com.example.trabajadera.R;
import com.example.trabajadera.databinding.DTramoBinding;
import com.example.trabajadera.datos.Cuadrilla;
import com.example.trabajadera.datos.Relevos;
import com.example.trabajadera.datos.Tramo;
import com.example.trabajadera.util.Campos;
import com.example.trabajadera.util.PanelBase;
import com.google.android.material.chip.Chip;

import java.util.ArrayList;
import java.util.List;

/** Añadir o cambiar un tramo del plan de relevos. */
public class TramoDialog extends PanelBase {

    static final String CLAVE = "tramo";
    static final String POSICION = "posicion";
    static final String TRAMO = "tramo";
    static final String BORRAR = "borrar";
    private static final String IDS = "ids";
    private static final String NOMBRES = "nombres";
    private static final String ELEGIDA = "elegida";

    private DTramoBinding v;
    private final List<String> ids = new ArrayList<>();

    /** @param posicion la del tramo que se cambia, o -1 si es nuevo */
    static void abrir(@NonNull FragmentManager fm, int posicion, @Nullable Tramo tramo, @NonNull Relevos datos) {
        ArrayList<String> ids = new ArrayList<>();
        ArrayList<String> nombres = new ArrayList<>();
        for (Cuadrilla c : datos.cuadrillas) {
            ids.add(c.id);
            nombres.add(c.nombre);
        }
        Bundle b = new Bundle();
        b.putInt(POSICION, posicion);
        b.putSerializable(TRAMO, tramo);
        b.putStringArrayList(IDS, ids);
        b.putStringArrayList(NOMBRES, nombres);
        TramoDialog dialogo = new TramoDialog();
        dialogo.setArguments(b);
        dialogo.show(fm, CLAVE);
    }

    @Nullable
    static Tramo leer(@NonNull Bundle b) {
        return BundleCompat.getSerializable(b, TRAMO, Tramo.class);
    }

    @NonNull
    @Override
    public View onCreateView(@NonNull LayoutInflater inflador, @Nullable ViewGroup padre, @Nullable Bundle estado) {
        v = DTramoBinding.inflate(inflador, padre, false);
        return v.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estado) {
        Bundle args = requireArguments();
        int posicion = args.getInt(POSICION);
        Tramo tramo = leer(args);
        v.titulo.setText(tramo == null ? getString(R.string.tramo_nuevo) : getString(R.string.tramo_n, posicion + 1));
        v.botonEliminar.setVisibility(tramo == null ? View.GONE : View.VISIBLE);

        ids.addAll(args.getStringArrayList(IDS));
        List<String> nombres = args.getStringArrayList(NOMBRES);
        // Con una sola cuadrilla no hay nada que elegir
        boolean elegir = ids.size() > 1;
        v.tituloCuadrilla.setVisibility(elegir ? View.VISIBLE : View.GONE);
        v.cuadrillas.setVisibility(elegir ? View.VISIBLE : View.GONE);
        String elegida = estado != null ? estado.getString(ELEGIDA, "") : tramo == null ? "" : tramo.idCuadrilla;
        for (int i = 0; elegir && i < ids.size(); i++) {
            Chip chip = (Chip) getLayoutInflater().inflate(R.layout.item_chip_eleccion, v.cuadrillas, false);
            chip.setId(View.generateViewId());
            chip.setText(nombres.get(i));
            chip.setTag(ids.get(i));
            chip.setChecked(ids.get(i).equals(elegida));
            v.cuadrillas.addView(chip);
        }

        if (estado == null && tramo != null) {
            v.lugar.setText(tramo.lugar);
            v.hora.setText(tramo.hora);
            v.nota.setText(tramo.nota);
        }
        Campos.quitarErrorAlEscribir(v.campoLugar);
        v.botonGuardar.setOnClickListener(b -> guardar(posicion));
        v.botonEliminar.setOnClickListener(b -> {
            Bundle r = new Bundle();
            r.putInt(POSICION, posicion);
            r.putBoolean(BORRAR, true);
            r.putSerializable(TRAMO, tramo);
            getParentFragmentManager().setFragmentResult(CLAVE, r);
            dismiss();
        });
    }

    @NonNull
    private String elegida() {
        if (v == null) return "";
        View chip = v.cuadrillas.findViewById(v.cuadrillas.getCheckedChipId());
        return chip == null ? "" : (String) chip.getTag();
    }

    private void guardar(int posicion) {
        String lugar = Campos.texto(v.campoLugar).trim();
        if (!Campos.comprobar(v.campoLugar, lugar.isEmpty() ? R.string.error_campo_vacio : 0)) {
            v.campoLugar.requestFocus();
            return;
        }
        Bundle r = new Bundle();
        r.putInt(POSICION, posicion);
        r.putSerializable(TRAMO, new Tramo(lugar, Campos.texto(v.campoHora), elegida(), Campos.texto(v.campoNota)));
        getParentFragmentManager().setFragmentResult(CLAVE, r);
        dismiss();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putString(ELEGIDA, elegida());
    }

    @Override
    public void onDestroyView() {
        v = null;
        super.onDestroyView();
    }
}
