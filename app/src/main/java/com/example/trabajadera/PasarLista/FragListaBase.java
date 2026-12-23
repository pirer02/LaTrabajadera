package com.example.trabajadera.PasarLista;

import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.R;
import com.example.trabajadera.databinding.FEditarPasoBinding;
import com.example.trabajadera.datos.EstadoGuardado;
import com.example.trabajadera.logica.Textos;
import com.example.trabajadera.util.Bordes;
import com.example.trabajadera.util.BotonEspera;
import com.example.trabajadera.util.Campos;
import com.example.trabajadera.util.Clics;
import com.example.trabajadera.util.DosColumnas;
import com.example.trabajadera.util.FragBase;
import com.example.trabajadera.util.PanelEstado;
import com.example.trabajadera.util.Salida;

import java.util.ArrayList;
import java.util.List;

/** Lista en la que se toca a los que han venido. La comparten pasar lista y corregir un ensayo. */
abstract class FragListaBase<M extends ListaViewModel> extends FragBase {

    private static final int ALTO_PEQUENO = 720;

    protected FEditarPasoBinding v;
    protected M modelo;
    protected PanelEstado panel;
    protected AsistenciaAdapter adaptador;
    private Salida salida;

    protected FragListaBase() {
        super(R.layout.f_editar_paso);
    }

    @NonNull protected abstract M crearModelo();
    @NonNull protected abstract AsistenciaAdapter crearAdaptador();

    /** Lo que va debajo de "Presentes: 23 de 40". */
    protected abstract void pintarRecuento(int presentes, int total);

    protected abstract void alGuardar(@NonNull EstadoGuardado resultado);

    protected void pintarVacia() {
        panel.mostrarContenido();
    }

    @Nullable
    @Override
    protected View anclaDeAvisos() {
        return v.barraInferior;
    }

    @Override
    public void onCreate(@Nullable Bundle estado) {
        super.onCreate(estado);
        modelo = crearModelo();
        salida = new Salida(this, modelo.ocupado()::getValue, modelo::hayCambios);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estado) {
        super.onViewCreated(vista, estado);
        v = FEditarPasoBinding.bind(vista);
        panel = new PanelEstado(v.estado, v.lista);
        adaptador = crearAdaptador();
        Bordes.margenSuperior(v.barra);
        Bordes.abajo(v.getRoot());
        Bordes.ocultarConTeclado(v.barraInferior);
        Dependencias.publicidad().banner(this, v.anuncio);
        DosColumnas.siEstaTumbado(v.cuerpo, v.cabecera, v.barraInferior);
        // En un teléfono pequeño, al buscar no quedaría sitio para ver los resultados
        if (getResources().getConfiguration().screenHeightDp < ALTO_PEQUENO) Bordes.ocultarConTeclado(v.recuento);

        v.barra.setNavigationOnClickListener(b -> salida.atras());
        v.lista.setAdapter(adaptador);
        Campos.alCambiar(v.buscador, texto -> pintarLista());
        v.botonTodos.setOnClickListener(b -> modelo.marcarTodos(true));
        v.botonNinguno.setOnClickListener(b -> modelo.marcarTodos(false));
        Clics.alPulsar(v.botonGuardar, modelo::guardar);
        observar();
    }

    private void observar() {
        modelo.lista().observe(getViewLifecycleOwner(), gente -> pintarLista());
        modelo.ocupado().observe(getViewLifecycleOwner(), ocupado -> {
            BotonEspera.poner(v.botonGuardar, ocupado);
            pintarLista();
        });
        modelo.error().observe(getViewLifecycleOwner(), evento -> {
            Integer texto = evento.consumir();
            if (texto != null) avisar(texto);
        });
        modelo.terminado().observe(getViewLifecycleOwner(), evento -> {
            EstadoGuardado resultado = evento.consumir();
            if (resultado != null) alGuardar(resultado);
        });
    }

    /** Botón en la barra de arriba. */
    protected final void ponerAccion(@StringRes int titulo, @DrawableRes int icono, @NonNull Runnable accion) {
        v.barra.getMenu().add(titulo).setIcon(icono)
                .setOnMenuItemClickListener(opcion -> {
                    accion.run();
                    return true;
                })
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);
    }

    /** Abre el panel para escribir a los que no están marcados. */
    protected final void avisarAusentes(@NonNull String paso, @NonNull String fecha) {
        List<Costalero> gente = modelo.lista().getValue();
        if (gente == null) return;
        if (modelo.presentes() == 0) {
            avisar(R.string.avisar_primero_marca);
            return;
        }
        List<Costalero> ausentes = new ArrayList<>();
        for (Costalero c : gente) if (!c.isAsistencia()) ausentes.add(c);
        if (ausentes.isEmpty()) avisar(R.string.avisar_nadie_falta);
        else AvisarDialog.para(ausentes, paso, fecha).show(getChildFragmentManager(), AvisarDialog.ETIQUETA);
    }

    protected final void pintarLista() {
        List<Costalero> gente = modelo.lista().getValue();
        if (gente == null) return;
        String busqueda = Campos.texto(v.buscador);
        List<Costalero> visibles = new ArrayList<>();
        for (Costalero c : gente) if (Textos.coincide(busqueda, c.getNombreCompleto())) visibles.add(c);
        adaptador.submitList(visibles);

        int presentes = modelo.presentes();
        v.presentes.setText(getString(R.string.presentes_de, presentes, gente.size()));
        v.botonTodos.setEnabled(presentes < gente.size());
        v.botonNinguno.setEnabled(presentes > 0);
        v.buscador.setVisibility(gente.isEmpty() ? View.GONE : View.VISIBLE);
        pintarRecuento(presentes, gente.size());

        if (gente.isEmpty()) {
            pintarVacia();
        } else if (visibles.isEmpty()) {
            panel.mostrarMensaje(R.drawable.ic_buscar, getString(R.string.sin_resultados_titulo),
                    getString(R.string.sin_resultados_texto, busqueda.trim()));
        } else {
            panel.mostrarContenido();
        }
    }

    @Override
    public void onDestroyView() {
        v.lista.setAdapter(null);
        v = null;
        super.onDestroyView();
    }
}
