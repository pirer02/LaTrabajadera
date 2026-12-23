package com.example.trabajadera.CrearPaso;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.trabajadera.FragPrincipal;
import com.example.trabajadera.PasarLista.Paso;
import com.example.trabajadera.R;
import com.example.trabajadera.databinding.FCrearPaso4Binding;
import com.example.trabajadera.databinding.ItemCuadrillaBinding;
import com.example.trabajadera.datos.EstadoGuardado;
import com.example.trabajadera.util.Bordes;
import com.example.trabajadera.util.BotonEspera;
import com.example.trabajadera.util.FragBase;
import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.Premium.Publicidad;

/** Etapa 4: resumen, número de cuadrillas y guardar. */
public class FragCrearPaso4 extends FragBase {

    private FCrearPaso4Binding v;
    private PasoViewModel modelo;

    public FragCrearPaso4() {
        super(R.layout.f_crear_paso4);
    }

    @Nullable
    @Override
    protected View anclaDeAvisos() {
        return v.barraInferior;
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estado) {
        super.onViewCreated(vista, estado);
        v = FCrearPaso4Binding.bind(vista);
        modelo = FragCrearPaso.modelo(this);
        Bordes.abajo(v.getRoot());
        Dependencias.publicidad().banner(this, v.anuncio);
        pintarPaso(modelo.paso());
        pintarCuadrillas();

        v.botonCuadrilla.setOnClickListener(b -> {
            modelo.cambiarCuadrillas(modelo.numeroCuadrillas() + 1);
            pintarCuadrillas();
        });
        v.botonGuardar.setOnClickListener(b -> modelo.guardar());
        modelo.ocupado().observe(getViewLifecycleOwner(), ocupado -> {
            BotonEspera.poner(v.botonGuardar, ocupado);
            pintarCuadrillas();
        });
        modelo.error().observe(getViewLifecycleOwner(), evento -> {
            Integer texto = evento.consumir();
            if (texto != null) avisar(texto);
        });
        modelo.terminado().observe(getViewLifecycleOwner(), evento -> {
            EstadoGuardado guardado = evento.consumir();
            if (guardado == null) return;
            Dependencias.publicidad().pausa(Publicidad.Pausa.PASO_GUARDADO);
            FragPrincipal.volverCon(requireParentFragment(), guardado == EstadoGuardado.SINCRONIZADO
                    ? R.string.paso_guardado : R.string.guardado_pendiente);
        });
    }

    private void pintarPaso(@NonNull Paso paso) {
        v.icono.setImageResource(paso.esMisterio() ? R.drawable.ic_cruz : R.drawable.ic_corona);
        v.nombre.setText(paso.getPaso());
        v.hermandad.setText(paso.getHermandadYCiudad());
        v.capataz.setText(getString(R.string.capataz_de, paso.getCapataz()));
        v.medidas.setText(getString(R.string.dos_datos, paso.getTipoPaso(),
                getResources().getQuantityString(R.plurals.trabajaderas, paso.getTrabajaderas(),
                        paso.getTrabajaderas())));
    }

    private void pintarCuadrillas() {
        boolean libre = !modelo.ocupado().getValue();
        int cuantas = modelo.numeroCuadrillas();
        v.cuadrillas.removeAllViews();
        for (int i = 1; i <= cuantas; i++) {
            ItemCuadrillaBinding fila = ItemCuadrillaBinding.inflate(getLayoutInflater(), v.cuadrillas, true);
            fila.nombre.setText(getString(R.string.cuadrilla_n, i));
            fila.detalle.setText(i == 1 ? detallePrimera() : getString(R.string.cuadrilla_vacia));
            // Solo se puede quitar la última, para que la numeración no deje huecos
            fila.botonQuitar.setVisibility(i > 1 && i == cuantas ? View.VISIBLE : View.GONE);
            fila.botonQuitar.setContentDescription(getString(R.string.quitar_cuadrilla, i));
            fila.botonQuitar.setEnabled(libre);
            fila.botonQuitar.setOnClickListener(b -> {
                modelo.cambiarCuadrillas(cuantas - 1);
                pintarCuadrillas();
            });
        }
        boolean alMaximo = cuantas >= PasoViewModel.MAX_CUADRILLAS;
        v.botonCuadrilla.setText(alMaximo ? R.string.cuadrillas_maximo : R.string.anadir_cuadrilla);
        v.botonCuadrilla.setEnabled(libre && !alMaximo);
    }

    @NonNull
    private String detallePrimera() {
        int costaleros = modelo.costaleros().size();
        int fuera = modelo.mapa().cuadrante().fuera().size();
        return getString(R.string.cuadrilla_colocados,
                getResources().getQuantityString(R.plurals.costaleros, costaleros, costaleros),
                fuera == 0 ? getString(R.string.todos_con_puesto)
                        : getResources().getQuantityString(R.plurals.sin_puesto, fuera, fuera));
    }

    @Override
    public void onDestroyView() {
        v = null;
        super.onDestroyView();
    }
}
