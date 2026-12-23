package com.example.trabajadera;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.example.trabajadera.Inicio_Seguridad.Identificacion;
import com.example.trabajadera.databinding.DEliminarCuentaBinding;
import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.datos.TipoPropietario;
import com.example.trabajadera.datos.Usuario;
import com.example.trabajadera.util.BotonEspera;
import com.example.trabajadera.util.Campos;
import com.example.trabajadera.util.PanelBase;

/** Baja definitiva: exige identificarse otra vez por si el teléfono está en manos de otra persona. */
public class EliminarCuentaDialog extends PanelBase {

    private AjustesViewModel modelo;
    private Identificacion identificacion;
    private DEliminarCuentaBinding v;

    @Override
    public void onCreate(@Nullable Bundle estado) {
        super.onCreate(estado);
        modelo = new ViewModelProvider(requireParentFragment()).get(AjustesViewModel.class);
        identificacion = new Identificacion(this, new Identificacion.Destino() {
            @Override public void token(@NonNull TipoPropietario con, @NonNull String token) { modelo.eliminar(con, token); }
            @Override public void sinToken(int mensaje) { modelo.sinToken(mensaje, true); }
        });
    }

    @NonNull
    @Override
    public View onCreateView(@NonNull LayoutInflater inflador, @Nullable ViewGroup padre, @Nullable Bundle estado) {
        v = DEliminarCuentaBinding.inflate(inflador, padre, false);
        return v.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estado) {
        Usuario usuario = Dependencias.sesion().usuario();
        TipoPropietario con = usuario == null ? TipoPropietario.BASIC : usuario.tipo;

        v.instrucciones.setText(con == TipoPropietario.GOOGLE ? R.string.eliminar_cuenta_google
                : R.string.eliminar_cuenta_contrasenia);
        v.campoContrasenia.setVisibility(con == TipoPropietario.BASIC ? View.VISIBLE : View.GONE);
        Campos.quitarErrorAlEscribir(v.campoContrasenia);
        v.botonEliminar.setOnClickListener(b -> {
            v.error.setVisibility(View.GONE);
            if (con == TipoPropietario.BASIC) confirmarConContrasenia();
            else if (modelo.empezar()) identificacion.pedir(con);
        });

        modelo.ocupado().observe(getViewLifecycleOwner(), ocupado -> {
            BotonEspera.poner(v.botonEliminar, ocupado);
            v.campoContrasenia.setEnabled(!ocupado);
            setCancelable(!ocupado); // a medio borrar no se puede cerrar el panel
        });
        modelo.error().observe(getViewLifecycleOwner(), evento -> {
            Integer texto = evento.consumir();
            if (texto == null) return;
            v.error.setText(texto);
            v.error.setVisibility(View.VISIBLE);
        });
    }

    private void confirmarConContrasenia() {
        String contrasenia = Campos.texto(v.campoContrasenia);
        if (Campos.comprobar(v.campoContrasenia, contrasenia.isEmpty() ? R.string.error_contrasenia_vacia : 0)) {
            modelo.eliminarConContrasenia(contrasenia);
        }
    }

    @Override
    public void onDestroyView() {
        v = null;
        super.onDestroyView();
    }
}
