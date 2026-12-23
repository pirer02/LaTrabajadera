package com.example.trabajadera.PasarLista;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.trabajadera.R;
import com.example.trabajadera.databinding.DOpcionesBinding;
import com.example.trabajadera.logica.Fechas;
import com.example.trabajadera.logica.Historial;
import com.example.trabajadera.util.OpcionesAdapter;
import com.example.trabajadera.util.PanelBase;

import java.util.ArrayList;
import java.util.List;

/** Días a los que ha faltado un costalero. Tocar uno abre ese ensayo. */
public class FaltasDialog extends PanelBase {

    static final String CLAVE = "faltas";
    static final String FECHA = "fecha";
    private static final String NOMBRE = "nombre";
    private static final String FECHAS = "fechas";

    @NonNull
    static FaltasDialog de(@NonNull Historial.Asistencia asistencia) {
        Bundle b = new Bundle();
        b.putString(NOMBRE, asistencia.costalero.getNombreCompleto());
        b.putStringArrayList(FECHAS, new ArrayList<>(asistencia.faltas));
        FaltasDialog dialogo = new FaltasDialog();
        dialogo.setArguments(b);
        return dialogo;
    }

    @NonNull
    @Override
    public View onCreateView(@NonNull LayoutInflater inflador, @Nullable ViewGroup padre, @Nullable Bundle estado) {
        DOpcionesBinding v = DOpcionesBinding.inflate(inflador, padre, false);
        List<String> fechas = requireArguments().getStringArrayList(FECHAS);
        v.titulo.setText(requireArguments().getString(NOMBRE));
        v.texto.setVisibility(View.VISIBLE);
        v.texto.setText(getResources().getQuantityString(R.plurals.falto_a, fechas.size(), fechas.size()));
        List<OpcionesAdapter.Opcion> opciones = new ArrayList<>();
        for (String fecha : fechas) opciones.add(new OpcionesAdapter.Opcion(fecha, Fechas.larga(fecha), ""));
        v.opciones.setAdapter(new OpcionesAdapter(R.drawable.ic_calendario, opciones, this::elegir));
        return v.getRoot();
    }

    private void elegir(@NonNull String fecha) {
        Bundle b = new Bundle();
        b.putString(FECHA, fecha);
        getParentFragmentManager().setFragmentResult(CLAVE, b);
        dismiss();
    }
}
