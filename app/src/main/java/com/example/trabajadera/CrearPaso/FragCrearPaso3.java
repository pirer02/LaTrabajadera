package com.example.trabajadera.CrearPaso;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.PasarLista.Mapa.FragMapaBase;
import com.example.trabajadera.R;

import java.util.List;

/** Etapa 3: reparto de la primera cuadrilla debajo del paso. */
public class FragCrearPaso3 extends FragMapaBase {

    private PasoViewModel modelo;

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estado) {
        super.onViewCreated(vista, estado);
        modelo = FragCrearPaso.modelo(this);
        v.barra.setVisibility(View.GONE); // la barra es la del asistente
        v.botonGuardar.setText(R.string.continuar);
        mostrarMapa(modelo.mapa());
    }

    @NonNull
    @Override
    protected List<Costalero> costaleros() {
        return modelo.costaleros();
    }

    @Override
    protected void alCambiarReparto(boolean aMano) {
        modelo.marcarColocadosAMano(aMano);
    }

    @Override
    protected void alGuardar() {
        FragCrearPaso.siguiente(this, new FragCrearPaso4());
    }
}
