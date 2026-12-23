package com.example.trabajadera.Compartir;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.example.trabajadera.R;
import com.example.trabajadera.databinding.DUnirseBinding;
import com.example.trabajadera.datos.Invitacion;
import com.example.trabajadera.util.BotonEspera;
import com.example.trabajadera.util.Campos;
import com.example.trabajadera.util.Clics;
import com.example.trabajadera.util.PanelBase;

/** Para unirse con un código a un paso que ha compartido otro capataz. */
public class UnirseDialog extends PanelBase {

    /** Resultado al unirse, con el nombre del paso. */
    public static final String CLAVE = "unirse";
    public static final String NOMBRE = "nombre";

    private DUnirseBinding v;
    private UnirseViewModel modelo;

    @NonNull
    @Override
    public View onCreateView(@NonNull LayoutInflater inflador, @Nullable ViewGroup padre, @Nullable Bundle estado) {
        v = DUnirseBinding.inflate(inflador, padre, false);
        return v.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estado) {
        super.onViewCreated(vista, estado);
        modelo = new ViewModelProvider(this).get(UnirseViewModel.class);
        Campos.alCambiar(v.campoCodigo, texto -> {
            v.campoCodigo.setError(null);
            modelo.olvidar();
        });
        v.codigo.setOnEditorActionListener((campo, accion, tecla) -> {
            if (accion != EditorInfo.IME_ACTION_SEARCH) return false;
            pulsar();
            return true;
        });
        Clics.alPulsar(v.boton, this::pulsar);
        modelo.ocupado().observe(getViewLifecycleOwner(), ocupado -> BotonEspera.poner(v.boton, ocupado));
        modelo.encontrada().observe(getViewLifecycleOwner(), this::pintar);
        modelo.error().observe(getViewLifecycleOwner(), e -> {
            Integer texto = e.consumir();
            if (texto != null) v.campoCodigo.setError(getString(texto));
        });
        modelo.hecho().observe(getViewLifecycleOwner(), e -> {
            String nombre = e.consumir();
            if (nombre == null) return;
            Bundle b = new Bundle();
            b.putString(NOMBRE, nombre);
            getParentFragmentManager().setFragmentResult(CLAVE, b);
            dismiss();
        });
    }

    private void pulsar() {
        if (modelo.encontrada().getValue() != null) {
            modelo.unirse();
            return;
        }
        String codigo = Invitacion.limpiar(Campos.texto(v.campoCodigo));
        if (codigo == null) {
            v.campoCodigo.setError(getString(R.string.invitacion_mal_escrita));
            return;
        }
        modelo.buscar(codigo);
    }

    private void pintar(@Nullable Invitacion inv) {
        v.tarjetaPaso.setVisibility(inv == null ? View.GONE : View.VISIBLE);
        v.boton.setText(inv == null ? R.string.unirse_buscar : R.string.unirse_confirmar);
        if (inv == null) return;
        String dueno = inv.propietarioNombre.isEmpty() ? getString(R.string.sin_nombre) : inv.propietarioNombre;
        v.encontrado.setText(getString(R.string.unirse_encontrado, inv.nombrePaso, dueno));
    }

    @Override
    public void onDestroyView() {
        v = null;
        super.onDestroyView();
    }
}
