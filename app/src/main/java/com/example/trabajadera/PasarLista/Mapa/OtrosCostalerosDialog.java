package com.example.trabajadera.PasarLista.Mapa;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.R;
import com.example.trabajadera.databinding.DOpcionesBinding;
import com.example.trabajadera.logica.Formato;
import com.example.trabajadera.util.OpcionesAdapter;
import com.example.trabajadera.util.PanelBase;

import java.util.ArrayList;
import java.util.List;

/** Costaleros presentes que no caben en el paso, para meter a uno. */
public class OtrosCostalerosDialog extends PanelBase {

    static final String CLAVE = "otrosCostaleros";
    static final String ID = "id";
    /** Puesto que va a ocupar, o 0 si se decide después tocando el mapa. */
    static final String DESTINO = "destino";
    private static final String IDS = "ids";
    private static final String NOMBRES = "nombres";
    private static final String ALTURAS = "alturas";

    @NonNull
    static OtrosCostalerosDialog para(@NonNull List<Costalero> fuera, int destino) {
        ArrayList<String> ids = new ArrayList<>();
        ArrayList<String> nombres = new ArrayList<>();
        ArrayList<String> alturas = new ArrayList<>();
        for (Costalero c : fuera) {
            ids.add(c.getId());
            nombres.add(c.getNombreCompleto());
            alturas.add(Formato.cm(c.getAlturaTotal()));
        }
        Bundle b = new Bundle();
        b.putInt(DESTINO, destino);
        b.putStringArrayList(IDS, ids);
        b.putStringArrayList(NOMBRES, nombres);
        b.putStringArrayList(ALTURAS, alturas);
        OtrosCostalerosDialog dialogo = new OtrosCostalerosDialog();
        dialogo.setArguments(b);
        return dialogo;
    }

    @NonNull
    @Override
    public View onCreateView(@NonNull LayoutInflater inflador, @Nullable ViewGroup padre, @Nullable Bundle estado) {
        DOpcionesBinding v = DOpcionesBinding.inflate(inflador, padre, false);
        Bundle b = requireArguments();
        int destino = b.getInt(DESTINO);
        v.titulo.setText(R.string.mapa_elegir_fuera);
        v.texto.setVisibility(View.VISIBLE);
        v.texto.setText(destino > 0 ? getString(R.string.mapa_elegir_quien_entra, destino)
                : getString(R.string.mapa_elegir_primero));
        List<OpcionesAdapter.Opcion> opciones = new ArrayList<>();
        for (int i = 0; i < b.getStringArrayList(IDS).size(); i++) {
            opciones.add(new OpcionesAdapter.Opcion(b.getStringArrayList(IDS).get(i),
                    b.getStringArrayList(NOMBRES).get(i), b.getStringArrayList(ALTURAS).get(i)));
        }
        v.opciones.setAdapter(new OpcionesAdapter(R.drawable.ic_persona, opciones, this::elegir));
        return v.getRoot();
    }

    private void elegir(@NonNull String id) {
        Bundle b = new Bundle();
        b.putString(ID, id);
        b.putInt(DESTINO, requireArguments().getInt(DESTINO));
        getParentFragmentManager().setFragmentResult(CLAVE, b);
        dismiss();
    }
}
