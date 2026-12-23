package com.example.trabajadera.CrearPaso.Costaleros;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.os.BundleCompat;

import com.example.trabajadera.R;
import com.example.trabajadera.databinding.DNuevoCostaleroBinding;
import com.example.trabajadera.util.Bordes;
import com.example.trabajadera.util.Campos;
import com.example.trabajadera.util.PanelBase;

/** Alta de costaleros, uno detrás de otro sin cerrar el panel. Lo usan crear paso y pasar lista. */
public class NuevoCostaleroDialog extends PanelBase {

    public static final String CLAVE = "nuevoCostalero";
    private static final String HUECOS = "huecos";
    private static final String COSTALERO = "costalero";

    private DNuevoCostaleroBinding v;
    private FormularioCostalero formulario;

    /** @param huecos cuántos se pueden añadir todavía */
    @NonNull
    public static NuevoCostaleroDialog conHuecos(int huecos) {
        Bundle b = new Bundle();
        b.putInt(HUECOS, huecos);
        NuevoCostaleroDialog dialogo = new NuevoCostaleroDialog();
        dialogo.setArguments(b);
        return dialogo;
    }

    /** Costalero que llega en el resultado del diálogo. */
    @NonNull
    public static Costalero leer(@NonNull Bundle resultado) {
        return BundleCompat.getSerializable(resultado, COSTALERO, Costalero.class);
    }

    @NonNull
    @Override
    public View onCreateView(@NonNull LayoutInflater inflador, @Nullable ViewGroup padre, @Nullable Bundle estado) {
        v = DNuevoCostaleroBinding.inflate(inflador, padre, false);
        return v.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estado) {
        formulario = new FormularioCostalero(v.datos);
        Campos.alTerminar(v.datos.campoAltura, () -> guardar(quedaSitioParaOtro()));
        Bordes.verBotonAlEscribirEn(v.datos.campoAltura, v.botonGuardar);
        v.botonGuardar.setOnClickListener(b -> guardar(false));
        v.botonOtro.setOnClickListener(b -> guardar(true));
        v.botonOtro.setVisibility(quedaSitioParaOtro() ? View.VISIBLE : View.GONE);
        v.datos.nombre.requestFocus();
    }

    /** Antes de enseñarse, para que el teclado salga a la vez que el panel. */
    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle estado) {
        Dialog dialogo = super.onCreateDialog(estado);
        dialogo.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
                | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        return dialogo;
    }

    private boolean quedaSitioParaOtro() {
        return requireArguments().getInt(HUECOS) > 1;
    }

    private void guardar(boolean otro) {
        Costalero nuevo = formulario.leer();
        if (nuevo == null) return;
        Bundle b = new Bundle();
        b.putSerializable(COSTALERO, nuevo);
        getParentFragmentManager().setFragmentResult(CLAVE, b);
        if (otro) prepararOtro(nuevo.getNombreCompleto());
        else dismiss();
    }

    private void prepararOtro(@NonNull String anterior) {
        requireArguments().putInt(HUECOS, requireArguments().getInt(HUECOS) - 1);
        v.anadido.setText(getString(R.string.costalero_anadido, anterior));
        v.anadido.setVisibility(View.VISIBLE);
        v.botonOtro.setVisibility(quedaSitioParaOtro() ? View.VISIBLE : View.GONE);
        formulario.vaciar();
    }

    @Override
    public void onDestroyView() {
        v = null;
        super.onDestroyView();
    }
}
