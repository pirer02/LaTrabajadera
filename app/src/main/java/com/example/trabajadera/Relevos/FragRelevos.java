package com.example.trabajadera.Relevos;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.example.trabajadera.R;
import com.example.trabajadera.databinding.FRelevosBinding;
import com.example.trabajadera.datos.Relevos;
import com.example.trabajadera.datos.Tramo;
import com.example.trabajadera.util.Bordes;
import com.example.trabajadera.util.Clics;
import com.example.trabajadera.util.Estado;
import com.example.trabajadera.util.FragBase;
import com.example.trabajadera.util.Navegacion;
import com.example.trabajadera.util.PanelEstado;
import com.google.android.material.snackbar.Snackbar;
import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.Premium.Publicidad;

/** Plan de relevos de un paso: los tramos del recorrido y quién carga en cada uno. */
public class FragRelevos extends FragBase implements TramoAdapter.Acciones {

    private FRelevosBinding v;
    private RelevosViewModel modelo;
    private PanelEstado panel;
    private TramoAdapter adaptador;
    private MenuItem compartir;
    private MenuItem salida;

    public FragRelevos() {
        super(R.layout.f_relevos);
    }

    @NonNull
    public static FragRelevos para(@NonNull String idPaso) {
        Bundle b = new Bundle();
        b.putString(RelevosViewModel.ID_PASO, idPaso);
        FragRelevos f = new FragRelevos();
        f.setArguments(b);
        return f;
    }

    @Nullable
    @Override
    protected View anclaDeAvisos() {
        return v.barraInferior;
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estado) {
        super.onViewCreated(vista, estado);
        v = FRelevosBinding.bind(vista);
        modelo = new ViewModelProvider(this).get(RelevosViewModel.class);
        panel = new PanelEstado(v.estado, v.lista);
        adaptador = new TramoAdapter(this);
        v.lista.setAdapter(adaptador);
        Bordes.margenSuperior(v.barra);
        Bordes.abajo(v.getRoot());
        Dependencias.publicidad().banner(this, v.anuncio);
        v.barra.setNavigationOnClickListener(b -> Navegacion.atras(this));
        salida = v.barra.getMenu().add(R.string.salida).setIcon(R.drawable.ic_bandera);
        salida.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        salida.setOnMenuItemClickListener(m -> {
            Navegacion.abrir(this, FragSalida.para(modelo.idPaso));
            return true;
        });
        compartir = v.barra.getMenu().add(R.string.compartir).setIcon(R.drawable.ic_compartir);
        compartir.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        compartir.setOnMenuItemClickListener(m -> {
            compartir();
            return true;
        });
        Clics.alPulsar(v.botonAnadir, () -> {
            Relevos datos = modelo.estado().getValue().datos;
            if (datos != null) TramoDialog.abrir(getChildFragmentManager(), -1, null, datos);
        });
        getChildFragmentManager().setFragmentResultListener(TramoDialog.CLAVE, getViewLifecycleOwner(),
                (clave, b) -> alCerrarTramo(b));
        modelo.estado().observe(getViewLifecycleOwner(), this::pintar);
        modelo.aviso().observe(getViewLifecycleOwner(), evento -> {
            Integer texto = evento.consumir();
            if (texto != null) avisar(texto);
        });
    }

    private void pintar(@NonNull Estado<Relevos> estado) {
        Relevos datos = estado.datos;
        boolean hayTramos = datos != null && !datos.tramos.isEmpty();
        v.botonAnadir.setVisibility(datos != null ? View.VISIBLE : View.GONE);
        compartir.setVisible(hayTramos);
        salida.setVisible(hayTramos);
        if (datos != null) v.barra.setSubtitle(datos.paso.getPaso());
        if (estado.estaCargando()) {
            panel.mostrarEspera();
        } else if (datos == null) {
            panel.mostrarMensaje(R.drawable.ic_error, getString(R.string.relevos_error_titulo),
                    getString(estado.error), R.string.reintentar, modelo::cargar);
        } else if (!hayTramos) {
            adaptador.mostrar(datos);
            panel.mostrarMensaje(R.drawable.ic_relevos, getString(R.string.relevos_vacio_titulo),
                    getString(R.string.relevos_vacio_texto));
        } else {
            adaptador.mostrar(datos);
            panel.mostrarContenido();
            consejo("relevos", R.string.consejo_relevos);
        }
    }

    private void alCerrarTramo(@NonNull Bundle b) {
        int posicion = b.getInt(TramoDialog.POSICION);
        Tramo tramo = TramoDialog.leer(b);
        if (b.getBoolean(TramoDialog.BORRAR)) {
            modelo.quitar(posicion);
            if (tramo == null) return;
            crearAviso(getString(R.string.tramo_eliminado))
                    .setDuration(Snackbar.LENGTH_LONG)
                    .setAction(R.string.deshacer, d -> modelo.anadirEn(posicion, tramo))
                    .show();
        } else if (tramo != null) {
            if (posicion < 0) {
                modelo.anadir(tramo);
                v.lista.post(() -> {
                    if (v != null) v.lista.smoothScrollToPosition(Math.max(0, adaptador.getItemCount() - 1));
                });
            } else {
                modelo.poner(posicion, tramo);
            }
        }
    }

    @Override
    public void editar(int posicion) {
        Relevos datos = modelo.estado().getValue().datos;
        if (datos == null || posicion >= datos.tramos.size()) return;
        TramoDialog.abrir(getChildFragmentManager(), posicion, datos.tramos.get(posicion), datos);
    }

    @Override
    public void mover(int desde, int hasta) {
        modelo.mover(desde, hasta);
    }

    /** Como texto, que es lo que mejor se lee en un grupo de WhatsApp. */
    private void compartir() {
        Relevos datos = modelo.estado().getValue().datos;
        if (datos == null || datos.tramos.isEmpty()) return;
        StringBuilder texto = new StringBuilder(getString(R.string.relevos_texto_titulo, datos.paso.getPaso()));
        if (!datos.paso.getHermandadYCiudad().isEmpty()) texto.append('\n').append(datos.paso.getHermandadYCiudad());
        for (int i = 0; i < datos.tramos.size(); i++) {
            Tramo t = datos.tramos.get(i);
            texto.append("\n\n").append(i + 1).append(". ").append(t.lugar);
            if (!t.hora.isEmpty()) texto.append(" (").append(t.hora).append(')');
            String cuadrilla = datos.nombreDe(t.idCuadrilla);
            if (cuadrilla != null) texto.append("\n   ").append(cuadrilla);
            if (!t.nota.isEmpty()) texto.append("\n   ").append(t.nota.replace("\n", "\n   "));
        }
        Intent enviar = new Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, getString(R.string.relevos_texto_titulo, datos.paso.getPaso()))
                .putExtra(Intent.EXTRA_TEXT, texto.toString());
        startActivity(Intent.createChooser(enviar, getString(R.string.compartir)));
        Dependencias.publicidad().pausa(Publicidad.Pausa.ENVIO);
    }

    @Override
    public void onDestroyView() {
        v.lista.setAdapter(null);
        v = null;
        super.onDestroyView();
    }
}
