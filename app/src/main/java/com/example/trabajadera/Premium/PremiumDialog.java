package com.example.trabajadera.Premium;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.trabajadera.R;
import com.example.trabajadera.databinding.DPremiumBinding;
import com.example.trabajadera.logica.PlanGratis;
import com.example.trabajadera.util.BotonEspera;
import com.example.trabajadera.util.Clics;
import com.example.trabajadera.util.Estado;
import com.example.trabajadera.util.PanelBase;
import com.google.android.material.card.MaterialCardView;

import java.util.List;

/** Qué da Premium y cuánto cuesta. Se abre desde Ajustes o al llegar a un límite del plan gratis. */
public class PremiumDialog extends PanelBase {

    public static final String ETIQUETA = "premium";
    private static final String MOTIVO = "motivo";

    private DPremiumBinding v;
    private PremiumViewModel modelo;

    /** @param motivo por qué se abre (un límite al que se ha llegado), o 0 */
    public static void abrir(@NonNull Fragment desde, @StringRes int motivo) {
        Bundle b = new Bundle();
        b.putInt(MOTIVO, motivo);
        PremiumDialog d = new PremiumDialog();
        d.setArguments(b);
        d.show(desde.getChildFragmentManager(), ETIQUETA);
    }

    @NonNull
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup contenedor, @Nullable Bundle estado) {
        v = DPremiumBinding.inflate(inflater, contenedor, false);
        return v.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estado) {
        super.onViewCreated(vista, estado);
        modelo = new ViewModelProvider(this).get(PremiumViewModel.class);
        int motivo = requireArguments().getInt(MOTIVO);
        if (motivo != 0) {
            v.motivo.setText(getString(motivo, motivo == R.string.premium_motivo_pasos ? PlanGratis.PASOS : PlanGratis.EQUIPO));
            v.motivo.setVisibility(View.VISIBLE);
        }
        ponerVentajas();
        v.planAnual.setOnClickListener(c -> elegir(0));
        v.planMensual.setOnClickListener(c -> elegir(1));
        Clics.alPulsar(v.botonSuscribir, () -> modelo.comprar(requireActivity()));
        Clics.alPulsar(v.botonReintentar, modelo::cargar);
        Clics.alPulsar(v.botonComprobar, () -> {
            modelo.comprobar();
            Toast.makeText(requireContext(), R.string.premium_comprobando, Toast.LENGTH_SHORT).show();
        });
        Clics.alPulsar(v.botonGestionar, () -> modelo.gestionar(requireActivity()));

        modelo.premium().observe(getViewLifecycleOwner(), p -> {
            boolean si = Boolean.TRUE.equals(p);
            v.yaPremium.setVisibility(si ? View.VISIBLE : View.GONE);
            v.comprar.setVisibility(si ? View.GONE : View.VISIBLE);
            v.lema.setVisibility(si ? View.GONE : View.VISIBLE);
            v.motivo.setVisibility(si || motivo == 0 ? View.GONE : View.VISIBLE);
        });
        modelo.planes().observe(getViewLifecycleOwner(), this::pintarPlanes);
        modelo.comprando().observe(getViewLifecycleOwner(), ocupado -> BotonEspera.poner(v.botonSuscribir, ocupado));
        modelo.error().observe(getViewLifecycleOwner(), e -> {
            Integer texto = e.consumir();
            if (texto == null) return;
            v.error.setText(texto);
            v.error.setVisibility(View.VISIBLE);
        });
        modelo.comprado().observe(getViewLifecycleOwner(), e -> {
            if (e.consumir() == null) return;
            Toast.makeText(requireContext(), R.string.premium_gracias, Toast.LENGTH_LONG).show();
            dismissAllowingStateLoss();
        });
    }

    private void ponerVentajas() {
        int[] textos = {R.string.premium_v_anuncios, R.string.premium_v_pasos, R.string.premium_v_equipo,
                R.string.premium_v_informe, R.string.premium_v_marca};
        for (int texto : textos) {
            TextView fila = (TextView) getLayoutInflater().inflate(R.layout.item_ventaja, v.ventajas, false);
            fila.setText(texto == R.string.premium_v_pasos ? getString(texto, PlanGratis.PASOS)
                    : texto == R.string.premium_v_equipo ? getString(texto, PlanGratis.EQUIPO) : getString(texto));
            v.ventajas.addView(fila);
        }
    }

    private void pintarPlanes(@NonNull Estado<List<Tienda.Plan>> estado) {
        v.rueda.setVisibility(estado.estaCargando() ? View.VISIBLE : View.GONE);
        boolean hay = estado.datos != null;
        v.planes.setVisibility(hay ? View.VISIBLE : View.GONE);
        v.botonReintentar.setVisibility(estado.error != 0 ? View.VISIBLE : View.GONE);
        if (estado.error != 0) {
            v.error.setText(estado.error);
            v.error.setVisibility(View.VISIBLE);
        } else {
            v.error.setVisibility(View.GONE);
        }
        if (!hay) return;
        List<Tienda.Plan> planes = estado.datos;
        Tienda.Plan anual = buscar(planes, Tienda.ANUAL);
        Tienda.Plan mensual = buscar(planes, Tienda.MENSUAL);
        v.planAnual.setVisibility(anual == null ? View.GONE : View.VISIBLE);
        v.planMensual.setVisibility(mensual == null ? View.GONE : View.VISIBLE);
        if (anual != null) {
            v.precioAnual.setText(getString(R.string.premium_por_anio, anual.precio));
            int ahorro = mensual == null ? 0 : PlanGratis.ahorro(anual.micros, mensual.micros);
            String prueba = anual.diasGratis > 0 ? getString(R.string.premium_dias_gratis, anual.diasGratis) : "";
            String ahorra = ahorro > 0 ? getString(R.string.premium_ahorro, ahorro) : "";
            String extra = prueba.isEmpty() ? ahorra : ahorra.isEmpty() ? prueba : getString(R.string.dos_datos, prueba, ahorra);
            v.extraAnual.setText(extra);
            v.extraAnual.setVisibility(extra.isEmpty() ? View.GONE : View.VISIBLE);
        }
        if (mensual != null) v.precioMensual.setText(getString(R.string.premium_por_mes, mensual.precio));
        elegir(Math.min(modelo.elegido(), planes.size() - 1));
    }

    /** El orden de la lista es el de las tarjetas: anual y mensual. */
    private void elegir(int plan) {
        modelo.elegir(plan);
        List<Tienda.Plan> planes = modelo.planes().getValue() == null ? null : modelo.planes().getValue().datos;
        if (planes == null || planes.isEmpty()) return;
        Tienda.Plan elegido = planes.get(Math.min(plan, planes.size() - 1));
        boolean esAnual = Tienda.ANUAL.equals(elegido.id);
        marcar(v.planAnual, esAnual);
        marcar(v.planMensual, !esAnual);
        v.botonSuscribir.setText(elegido.diasGratis > 0
                ? getString(R.string.premium_probar, elegido.diasGratis) : getString(R.string.premium_suscribirme));
        v.letraPequena.setText(elegido.diasGratis > 0
                ? getString(R.string.premium_letra_prueba, elegido.diasGratis,
                        getString(esAnual ? R.string.premium_por_anio : R.string.premium_por_mes, elegido.precio))
                : getString(R.string.premium_letra_pequena));
    }

    private static void marcar(@NonNull MaterialCardView tarjeta, boolean si) {
        tarjeta.setChecked(si);
    }

    @Nullable
    private static Tienda.Plan buscar(@NonNull List<Tienda.Plan> planes, @NonNull String id) {
        for (Tienda.Plan p : planes) if (p.id.equals(id)) return p;
        return null;
    }

    @Override
    public void onDestroyView() {
        v = null;
        super.onDestroyView();
    }
}
