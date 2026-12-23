package com.example.trabajadera;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.trabajadera.databinding.DOpcionesBinding;
import com.example.trabajadera.datos.Cuadrilla;
import com.example.trabajadera.util.OpcionesAdapter;
import com.example.trabajadera.util.PanelBase;

import java.util.ArrayList;
import java.util.List;

/** Cuando el paso tiene varias cuadrillas, pregunta con cuál se va a trabajar. */
public class ElegirCuadrillaDialog extends PanelBase {

    static final String CLAVE = "elegirCuadrilla";
    static final String ID_PASO = "idPaso";
    static final String ID_CUADRILLA = "idCuadrilla";
    static final String DESTINO = "destino";
    private static final String IDS = "ids";
    private static final String NOMBRES = "nombres";

    @NonNull
    static ElegirCuadrillaDialog para(@NonNull PrincipalViewModel.Eleccion eleccion) {
        ArrayList<String> ids = new ArrayList<>();
        ArrayList<String> nombres = new ArrayList<>();
        for (Cuadrilla c : eleccion.cuadrillas) {
            ids.add(c.id);
            nombres.add(c.nombre);
        }
        Bundle b = new Bundle();
        b.putString(ID_PASO, eleccion.paso.getId());
        b.putSerializable(DESTINO, eleccion.destino);
        b.putStringArrayList(IDS, ids);
        b.putStringArrayList(NOMBRES, nombres);
        ElegirCuadrillaDialog dialogo = new ElegirCuadrillaDialog();
        dialogo.setArguments(b);
        return dialogo;
    }

    @NonNull
    @Override
    public View onCreateView(@NonNull LayoutInflater inflador, @Nullable ViewGroup padre, @Nullable Bundle estado) {
        DOpcionesBinding v = DOpcionesBinding.inflate(inflador, padre, false);
        v.titulo.setText(R.string.elegir_cuadrilla);
        List<String> ids = requireArguments().getStringArrayList(IDS);
        List<String> nombres = requireArguments().getStringArrayList(NOMBRES);
        List<OpcionesAdapter.Opcion> opciones = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            opciones.add(new OpcionesAdapter.Opcion(ids.get(i), nombres.get(i), ""));
        }
        v.opciones.setAdapter(new OpcionesAdapter(R.drawable.ic_grupo, opciones, this::elegir));
        return v.getRoot();
    }

    private void elegir(@NonNull String idCuadrilla) {
        Bundle b = new Bundle(requireArguments()); // con el paso y el destino que ya traía
        b.putString(ID_CUADRILLA, idCuadrilla);
        getParentFragmentManager().setFragmentResult(CLAVE, b);
        dismiss();
    }
}
