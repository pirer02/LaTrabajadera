package com.example.trabajadera.CrearPaso;

import android.os.Bundle;
import android.view.View;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;

import com.example.trabajadera.R;
import com.example.trabajadera.databinding.FCrearPasoBinding;
import com.example.trabajadera.util.Bordes;
import com.example.trabajadera.util.ConfirmacionDialog;
import com.example.trabajadera.util.FragBase;
import com.example.trabajadera.util.Navegacion;

/** Asistente para crear un paso en cuatro etapas. Los datos los comparten en PasoViewModel. */
public class FragCrearPaso extends FragBase {

    private static final String SALIR = "salirSinGuardar";
    private static final int[] TITULOS = {
            R.string.crear_datos, R.string.crear_costaleros, R.string.crear_mapa, R.string.crear_resumen};

    private FCrearPasoBinding v;

    public FragCrearPaso() {
        super(R.layout.f_crear_paso);
    }

    @Override
    public void onCreate(@Nullable Bundle estado) {
        super.onCreate(estado);
        getChildFragmentManager().addOnBackStackChangedListener(this::pintarEtapa);
        requireActivity().getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                atras();
            }
        });
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estado) {
        super.onViewCreated(vista, estado);
        v = FCrearPasoBinding.bind(vista);
        Bordes.margenSuperior(v.barra);
        v.barra.setNavigationOnClickListener(b -> atras());
        FragmentManager etapas = getChildFragmentManager();
        if (etapas.findFragmentById(R.id.contenedorEtapas) == null) {
            etapas.beginTransaction().setReorderingAllowed(true)
                    .replace(R.id.contenedorEtapas, new FragCrearPaso1()).commit();
        }
        etapas.setFragmentResultListener(SALIR, getViewLifecycleOwner(), (clave, b) -> Navegacion.atras(this));
        pintarEtapa();
    }

    private void pintarEtapa() {
        if (v == null) return;
        int etapa = getChildFragmentManager().getBackStackEntryCount();
        v.barra.setTitle(TITULOS[etapa]);
        v.barra.setSubtitle(getString(R.string.crear_etapa, etapa + 1));
        v.progreso.setProgressCompat(etapa + 1, true);
    }

    private void atras() {
        FragmentManager etapas = getChildFragmentManager();
        PasoViewModel modelo = new ViewModelProvider(this).get(PasoViewModel.class);
        if (etapas.isStateSaved() || modelo.ocupado().getValue()) return;
        if (etapas.getBackStackEntryCount() > 0) {
            etapas.popBackStack();
        } else if (modelo.hayDatos()) {
            ConfirmacionDialog.advertir(etapas, SALIR, R.string.crear_descartar_titulo,
                    getString(R.string.crear_descartar_texto), R.string.descartar, null);
        } else {
            Navegacion.atras(this);
        }
    }

    /** Cambia de etapa dentro del asistente. */
    static void siguiente(@NonNull Fragment desde, @NonNull Fragment etapa) {
        FragmentManager etapas = desde.getParentFragmentManager();
        if (etapas.isStateSaved()) return;
        etapas.beginTransaction().setReorderingAllowed(true)
                .replace(R.id.contenedorEtapas, etapa).addToBackStack(null).commit();
    }

    @NonNull
    static PasoViewModel modelo(@NonNull Fragment etapa) {
        return new ViewModelProvider(etapa.requireParentFragment()).get(PasoViewModel.class);
    }

    @Override
    public void onDestroyView() {
        v = null;
        super.onDestroyView();
    }
}
