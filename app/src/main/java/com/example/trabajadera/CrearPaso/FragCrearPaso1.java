package com.example.trabajadera.CrearPaso;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.R;
import com.example.trabajadera.databinding.FCrearPaso1Binding;
import com.example.trabajadera.util.Bordes;
import com.example.trabajadera.util.Campos;
import com.example.trabajadera.util.Clics;
import com.example.trabajadera.util.FragBase;

/** Etapa 1: datos del paso. */
public class FragCrearPaso1 extends FragBase {

    public FragCrearPaso1() {
        super(R.layout.f_crear_paso1);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estado) {
        super.onViewCreated(vista, estado);
        FCrearPaso1Binding v = FCrearPaso1Binding.bind(vista);
        Bordes.abajo(v.getRoot());
        Dependencias.publicidad().banner(this, v.anuncio);
        FormularioPaso formulario = new FormularioPaso(v, FragCrearPaso.modelo(this).paso());
        Runnable continuar = () -> {
            if (formulario.comprobar()) FragCrearPaso.siguiente(this, new FragCrearPaso2());
        };
        Campos.alTerminar(v.campoCostaleros, continuar);
        Clics.alPulsar(v.botonContinuar, continuar);
    }
}
