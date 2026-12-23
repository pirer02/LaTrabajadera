package com.example.trabajadera.CrearPaso;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.CrearPaso.Costaleros.CostaleroAdapter;
import com.example.trabajadera.CrearPaso.Costaleros.FichaCostaleroDialog;
import com.example.trabajadera.CrearPaso.Costaleros.ImportarArchivo;
import com.example.trabajadera.CrearPaso.Costaleros.NuevoCostaleroDialog;
import com.example.trabajadera.R;
import com.example.trabajadera.databinding.FCrearPaso2Binding;
import com.example.trabajadera.logica.Textos;
import com.example.trabajadera.util.Bordes;
import com.example.trabajadera.util.Campos;
import com.example.trabajadera.util.Clics;
import com.example.trabajadera.util.DeslizarParaBorrar;
import com.example.trabajadera.util.DosColumnas;
import com.example.trabajadera.util.FragBase;
import com.example.trabajadera.util.PanelEstado;

import java.util.ArrayList;
import java.util.List;

/** Etapa 2: costaleros de la primera cuadrilla. */
public class FragCrearPaso2 extends FragBase {

    private FCrearPaso2Binding v;
    private PasoViewModel modelo;
    private CostaleroAdapter adaptador;
    private PanelEstado panel;
    private final ImportarArchivo importar = new ImportarArchivo(this, new ImportarArchivo.Lista() {
        @NonNull @Override public List<Costalero> actuales() { return modelo.costaleros(); }
        @Override public int huecos() { return modelo.huecosLibres(); }
    }, this::avisar);

    public FragCrearPaso2() {
        super(R.layout.f_crear_paso2);
    }

    @Nullable
    @Override
    protected View anclaDeAvisos() {
        return v.barraInferior;
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estado) {
        super.onViewCreated(vista, estado);
        v = FCrearPaso2Binding.bind(vista);
        modelo = FragCrearPaso.modelo(this);
        panel = new PanelEstado(v.estado, v.lista);
        adaptador = new CostaleroAdapter(
                c -> FichaCostaleroDialog.abrir(getChildFragmentManager(), c), this::eliminar);
        Bordes.abajo(v.getRoot());
        Dependencias.publicidad().banner(this, v.anuncio);
        Bordes.ocultarConTeclado(v.barraInferior);
        DosColumnas.siEstaTumbado(v.cuerpo, v.cabecera, v.barraInferior);

        v.lista.setAdapter(adaptador);
        DeslizarParaBorrar.activar(v.lista, posicion -> eliminar(adaptador.getCurrentList().get(posicion)));
        Campos.alCambiar(v.buscador, texto -> pintar());
        Clics.alPulsar(v.botonAnadir, this::anadir);
        Clics.alPulsar(v.botonImportar, importar::elegir);
        getChildFragmentManager().setFragmentResultListener(ImportarArchivo.CLAVE, getViewLifecycleOwner(),
                (clave, b) -> {
                    List<Costalero> nuevos = ImportarArchivo.leer(b);
                    int caben = Math.min(nuevos.size(), modelo.huecosLibres());
                    modelo.costaleros().addAll(nuevos.subList(0, caben));
                    pintar();
                    avisar(getResources().getQuantityString(R.plurals.importados, caben, caben));
                });
        Clics.alPulsar(v.botonContinuar, this::continuar);
        getChildFragmentManager().setFragmentResultListener(NuevoCostaleroDialog.CLAVE, getViewLifecycleOwner(),
                (clave, b) -> {
                    modelo.costaleros().add(NuevoCostaleroDialog.leer(b));
                    pintar();
                });
        getChildFragmentManager().setFragmentResultListener(FichaCostaleroDialog.CLAVE, getViewLifecycleOwner(),
                (clave, b) -> {
                    modelo.corregir(FichaCostaleroDialog.leer(b));
                    pintar();
                });
        pintar();
    }

    private void pintar() {
        List<Costalero> todos = modelo.costaleros();
        String busqueda = Campos.texto(v.buscador);
        List<Costalero> visibles = new ArrayList<>();
        for (Costalero c : todos) if (Textos.coincide(busqueda, c.getNombreCompleto())) visibles.add(c);
        adaptador.submitList(visibles);

        v.contador.setText(getString(R.string.anadidos_de, todos.size(), modelo.paso().getCostaleros()));
        v.buscador.setVisibility(todos.isEmpty() ? View.GONE : View.VISIBLE);
        v.botonImportar.setVisibility(modelo.huecosLibres() > 0 ? View.VISIBLE : View.GONE);
        if (todos.isEmpty()) {
            panel.mostrarMensaje(R.drawable.ic_grupo, getString(R.string.costaleros_vacio_titulo),
                    getString(R.string.costaleros_vacio_texto));
        } else if (visibles.isEmpty()) {
            panel.mostrarMensaje(R.drawable.ic_buscar, getString(R.string.sin_resultados_titulo),
                    getString(R.string.sin_resultados_texto, busqueda.trim()));
        } else {
            panel.mostrarContenido();
        }
    }

    private void anadir() {
        int huecos = modelo.huecosLibres();
        if (huecos == 0) avisar(getString(R.string.costaleros_maximo, modelo.paso().getCostaleros()));
        else NuevoCostaleroDialog.conHuecos(huecos).show(getChildFragmentManager(), NuevoCostaleroDialog.CLAVE);
    }

    private void eliminar(@NonNull Costalero c) {
        int posicion = modelo.costaleros().indexOf(c);
        if (posicion < 0) return;
        modelo.costaleros().remove(posicion);
        pintar();
        crearAviso(getString(R.string.costalero_eliminado, c.getNombreCompleto()))
                .setAction(R.string.deshacer, b -> {
                    modelo.costaleros().add(Math.min(posicion, modelo.costaleros().size()), c);
                    if (v != null) pintar();
                }).show();
    }

    private void continuar() {
        int cuantos = modelo.costaleros().size();
        int maximo = modelo.paso().getCostaleros();
        if (cuantos == 0) {
            avisar(R.string.costaleros_falta_uno);
        } else if (cuantos > maximo) {
            avisar(getString(R.string.costaleros_de_mas, maximo));
        } else {
            modelo.prepararMapa();
            FragCrearPaso.siguiente(this, new FragCrearPaso3());
        }
    }

    @Override
    public void onDestroyView() {
        v.lista.setAdapter(null);
        v = null;
        super.onDestroyView();
    }
}
