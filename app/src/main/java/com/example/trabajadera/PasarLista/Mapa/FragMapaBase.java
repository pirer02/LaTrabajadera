package com.example.trabajadera.PasarLista.Mapa;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.CrearPaso.Costaleros.CostaleroAdapter;
import com.example.trabajadera.CrearPaso.Costaleros.FichaCostaleroDialog;
import com.example.trabajadera.PasarLista.PositionCell;
import com.example.trabajadera.R;
import com.example.trabajadera.databinding.FMapaCuadrillaBinding;
import com.example.trabajadera.logica.Cuadrante;
import com.example.trabajadera.logica.EditorMapa;
import com.example.trabajadera.logica.Puesto;
import com.example.trabajadera.util.Bordes;
import com.example.trabajadera.util.Clics;
import com.example.trabajadera.util.ConfirmacionDialog;
import com.example.trabajadera.util.DosColumnas;
import com.example.trabajadera.util.FragBase;
import com.example.trabajadera.util.PanelEstado;

import java.util.List;

/** Mapa de la cuadrilla. Lo comparten la creación del paso y el de después de pasar lista. */
public abstract class FragMapaBase extends FragBase implements PalosAdapter.Acciones {

    private static final String ORDENAR = "ordenarPorAltura";

    protected FMapaCuadrillaBinding v;
    protected PanelEstado panel;
    private EditorMapa editor;
    private PalosAdapter adaptador;

    protected FragMapaBase() {
        super(R.layout.f_mapa_cuadrilla);
    }

    /** Todos los que hay que repartir, tengan puesto o no. */
    @NonNull
    protected abstract List<Costalero> costaleros();

    /** @param aMano false si el reparto ha vuelto a ser el automático, por altura */
    protected abstract void alCambiarReparto(boolean aMano);

    protected void alCorregirDatos() {}

    protected abstract void alGuardar();

    @Nullable
    @Override
    protected View anclaDeAvisos() {
        return v.barraInferior;
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estado) {
        super.onViewCreated(vista, estado);
        v = FMapaCuadrillaBinding.bind(vista);
        panel = new PanelEstado(v.estado, v.zoom);
        Bordes.abajo(v.getRoot());
        Dependencias.publicidad().banner(this, v.anuncio);
        v.cuerpo.removeView(v.separador);
        if (!DosColumnas.siEstaTumbado(v.cuerpo, v.barraInferior)) v.cuerpo.addView(v.separador, 1);

        View verEntero = v.botonVerEntero;
        v.zoom.alAmpliar(ampliado -> verEntero.setVisibility(ampliado ? View.VISIBLE : View.GONE));
        v.botonVerEntero.setOnClickListener(b -> v.zoom.verEntero());
        Clics.alPulsar(v.botonOrdenar, () -> ConfirmacionDialog.preguntar(getChildFragmentManager(), ORDENAR,
                R.string.mapa_ordenar_titulo, getString(R.string.mapa_ordenar_texto), R.string.mapa_ordenar_si));
        Clics.alPulsar(v.botonGuardar, this::alGuardar);
        v.botonSoltar.setOnClickListener(b -> {
            editor.soltar();
            pintar();
        });
        Clics.alPulsar(v.botonFuera, () -> elegirDeFuera(0));
        Clics.alPulsar(v.botonCambiar, () -> elegirDeFuera(editor.seleccionado().getPosicionAbs()));
        Clics.alPulsar(v.botonSuplemento, () ->
                FichaCostaleroDialog.abrir(getChildFragmentManager(), editor.seleccionado()));
    }

    /**
     * Hay que llamarlo cuando ya está el mapa. Si Android cerró la app con un diálogo abierto, al volver
     * puede contestarse antes de que lleguen los datos: la respuesta espera hasta que se escucha.
     */
    private void escucharDialogos() {
        getChildFragmentManager().setFragmentResultListener(ORDENAR, getViewLifecycleOwner(), (clave, b) -> {
            editor.ordenarPorAltura(costaleros());
            alCambiarReparto(false);
            pintar();
        });
        getChildFragmentManager().setFragmentResultListener(OtrosCostalerosDialog.CLAVE, getViewLifecycleOwner(),
                (clave, b) -> alTerminar(editor.elegirDeFuera(
                        b.getString(OtrosCostalerosDialog.ID, ""), b.getInt(OtrosCostalerosDialog.DESTINO))));
        getChildFragmentManager().setFragmentResultListener(FichaCostaleroDialog.CLAVE, getViewLifecycleOwner(),
                (clave, b) -> {
                    Costalero corregido = FichaCostaleroDialog.leer(b);
                    for (Costalero c : costaleros()) {
                        if (c.getId().equals(corregido.getId())) c.corregir(corregido);
                    }
                    alCorregirDatos();
                    pintar();
                });
    }

    protected final void mostrarMapa(@NonNull EditorMapa nuevo) {
        panel.mostrarContenido();
        consejo("mapa", R.string.consejo_mapa);
        if (editor != nuevo || adaptador == null || v.filas.getAdapter() == null) {
            editor = nuevo;
            adaptador = new PalosAdapter(editor, this);
            v.filas.setAdapter(adaptador);
            escucharDialogos();
        }
        pintar();
    }

    /** El reparto tal como se ve ahora, o null si todavía no hay mapa. */
    @Nullable
    protected final Cuadrante cuadranteActual() {
        return editor == null ? null : editor.cuadrante();
    }

    @Override
    public void tocar(@NonNull PositionCell celda) {
        EditorMapa.Accion accion = editor.tocar(celda);
        alTerminar(accion);
        if (accion == EditorMapa.Accion.ELEGIR_QUIEN_ENTRA) elegirDeFuera(celda.posicionAbs);
        else if (accion == EditorMapa.Accion.SELECCION) v.filas.post(this::verSeleccionado);
    }

    @Override
    public void trabajaderaMovida() {
        alCambiarReparto(true);
        // Espera a que termine la animación: la lista no admite cambios mientras se recoloca
        v.filas.post(this::pintar);
    }

    private void alTerminar(@NonNull EditorMapa.Accion accion) {
        if (accion == EditorMapa.Accion.CAMBIO) alCambiarReparto(true);
        pintar();
    }

    /** La ficha de abajo puede tapar al que se acaba de tocar si está en las últimas filas. */
    private void verSeleccionado() {
        Costalero c = editor.seleccionado();
        if (v != null && c != null && c.getFila() >= 0) v.filas.scrollToPosition(c.getFila());
    }

    private void elegirDeFuera(int destino) {
        OtrosCostalerosDialog.para(editor.cuadrante().fuera(), destino)
                .show(getChildFragmentManager(), OtrosCostalerosDialog.CLAVE);
    }

    private void pintar() {
        if (v == null || editor == null) return;
        adaptador.notifyItemRangeChanged(0, adaptador.getItemCount());
        Cuadrante cuadrante = editor.cuadrante();
        int fuera = cuadrante.fuera().size();
        v.botonFuera.setVisibility(fuera == 0 ? View.GONE : View.VISIBLE);
        v.botonFuera.setText(getResources().getQuantityString(R.plurals.sin_puesto, fuera, fuera));

        Costalero c = editor.seleccionado();
        v.acciones.setVisibility(c == null ? View.VISIBLE : View.GONE);
        v.seleccion.setVisibility(c == null ? View.GONE : View.VISIBLE);
        if (c == null) return;
        boolean conPuesto = editor.seleccionadoConPuesto();
        v.seleccionNombre.setText(c.getNombreCompleto());
        v.seleccionPuesto.setText(conPuesto
                ? getString(R.string.mapa_puesto, c.getPosicionAbs(), c.getFila() + 1, getString(Puesto.de(
                        c.getFila(), c.getColumna(), cuadrante.filas().size(), cuadrante.filas().get(0).size()).nombre))
                : getString(R.string.mapa_elegir_fuera));
        v.seleccionAltura.setText(CostaleroAdapter.altura(requireContext(), c));
        v.seleccionAyuda.setText(conPuesto ? R.string.mapa_toca_otro : R.string.mapa_toca_destino);
        v.botonCambiar.setVisibility(conPuesto && fuera > 0 ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onDestroyView() {
        v.filas.setAdapter(null);
        v = null;
        super.onDestroyView();
    }
}
