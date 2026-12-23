package com.example.trabajadera;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.os.BundleCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ConcatAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trabajadera.Avisos.CitacionDialog;
import com.example.trabajadera.Compartir.CompartirDialog;
import com.example.trabajadera.Compartir.UnirseDialog;
import com.example.trabajadera.CrearPaso.FragCrearPaso;
import com.example.trabajadera.CrearPaso.FragDatosPaso;
import com.example.trabajadera.PasarLista.FragEditarPaso;
import com.example.trabajadera.PasarLista.FragHistorial;
import com.example.trabajadera.PasarLista.FragMapaCuadrilla;
import com.example.trabajadera.PasarLista.Paso;
import com.example.trabajadera.PasarLista.PasoAdapter;
import com.example.trabajadera.Relevos.FragRelevos;
import com.example.trabajadera.databinding.FPrincipalBinding;
import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.datos.Usuario;
import com.example.trabajadera.logica.Textos;
import com.example.trabajadera.util.Bordes;
import com.example.trabajadera.util.Campos;
import com.example.trabajadera.util.Clics;
import com.example.trabajadera.util.ConfirmacionDialog;
import com.example.trabajadera.util.DeslizarParaBorrar;
import com.example.trabajadera.util.Estado;
import com.example.trabajadera.util.FragBase;
import com.example.trabajadera.util.Navegacion;
import com.example.trabajadera.util.PanelEstado;
import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import java.util.ArrayList;
import java.util.List;
import com.example.trabajadera.Premium.FilasDeAnuncio;
import com.example.trabajadera.Premium.PremiumDialog;
import com.example.trabajadera.Premium.Publicidad;
import com.example.trabajadera.logica.PlanGratis;

/** Inicio: los pasos del capataz. */
public class FragPrincipal extends FragBase implements PasoAdapter.Acciones {

    private static final String AVISO = "avisoInicio";
    private static final String TEXTO = "texto";
    private static final String ELIMINAR = "eliminarPaso";
    private static final String ID = "id";

    private FPrincipalBinding v;
    private PrincipalViewModel modelo;
    private PasoAdapter adaptador;
    private FilasDeAnuncio anuncio;
    private PanelEstado panel;

    public FragPrincipal() {
        super(R.layout.f_principal);
    }

    /** Vuelve a esta pantalla desde otra y enseña un aviso ("Paso guardado"…). */
    public static void volverCon(@NonNull Fragment desde, @StringRes int texto) {
        Bundle b = new Bundle();
        b.putInt(TEXTO, texto);
        desde.getParentFragmentManager().setFragmentResult(AVISO, b);
        Navegacion.alInicio(desde);
    }

    @Override
    protected boolean cabeceraOscura() {
        return true;
    }

    @Nullable
    @Override
    protected View anclaDeAvisos() {
        return v.botonNuevo.getVisibility() == View.VISIBLE ? v.botonNuevo : null;
    }

    @Override
    public void onResume() {
        super.onResume();
        Dependencias.publicidad().enInicio(requireActivity());
    }

    /** Sin Premium hay un límite de pasos propios; los que ya hay no se tocan. */
    private void nuevoPaso() {
        List<Paso> pasos = modelo.estado().getValue() == null ? null : modelo.estado().getValue().datos;
        if (pasos != null && !PlanGratis.puedeCrearPaso(pasos, Dependencias.premium())) {
            PremiumDialog.abrir(this, R.string.premium_motivo_pasos);
        } else {
            Navegacion.abrir(this, new FragCrearPaso());
        }
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estado) {
        super.onViewCreated(vista, estado);
        v = FPrincipalBinding.bind(vista);
        modelo = new ViewModelProvider(this).get(PrincipalViewModel.class);
        panel = new PanelEstado(v.estado, v.lista);
        Bordes.arriba(v.cabecera);
        // Abajo puede ir el anuncio: la pantalla entera deja sitio a la barra de navegación
        Bordes.barraInferior(v.getRoot());
        Dependencias.publicidad().banner(this, v.anuncio);

        prepararCabecera();
        prepararLista();
        Clics.alPulsar(v.botonNuevo, this::nuevoPaso);
        escucharDialogos();

        modelo.estado().observe(getViewLifecycleOwner(), e -> pintar());
        modelo.ocupado().observe(getViewLifecycleOwner(),
                ocupado -> v.progreso.setVisibility(ocupado ? View.VISIBLE : View.GONE));
        modelo.aviso().observe(getViewLifecycleOwner(), evento -> {
            Integer texto = evento.consumir();
            if (texto != null) avisar(texto);
        });
        modelo.elegido().observe(getViewLifecycleOwner(), evento -> {
            PrincipalViewModel.Eleccion e = evento.consumir();
            if (e == null) return;
            if (e.destino == Destino.EDITAR) Navegacion.abrir(this, FragDatosPaso.para(e.paso, e.cuadrillas));
            else if (e.cuadrillas.size() == 1) ir(e.destino, e.paso.getId(), e.cuadrillas.get(0).id);
            else ElegirCuadrillaDialog.para(e).show(getChildFragmentManager(), ElegirCuadrillaDialog.CLAVE);
        });
        Dependencias.red().observe(getViewLifecycleOwner(),
                hay -> v.avisoConexion.setVisibility(hay ? View.GONE : View.VISIBLE));
    }

    private void prepararCabecera() {
        Usuario usuario = Dependencias.sesion().usuario();
        v.saludo.setText(usuario == null || usuario.nombre.isEmpty() ? getString(R.string.app_name)
                : getString(R.string.saludo, usuario.nombreCorto()));
        Clics.alPulsar(v.botonAjustes, () -> Navegacion.abrir(this, new FragAjustes()));
        Clics.alPulsar(v.botonUnirse, this::unirse);
        Campos.alCambiar(v.buscador, texto -> pintar());
        // Al bajar por la lista el saludo se esconde y solo queda el buscador
        View saludo = v.saludoFila;
        v.cabecera.addOnOffsetChangedListener((barra, desplazado) -> saludo.setAlpha(
                1 - Math.abs(desplazado) / (float) Math.max(1, barra.getTotalScrollRange())));
    }

    private void prepararLista() {
        adaptador = new PasoAdapter(this);
        // Sin Premium, una tarjeta de anuncio detrás de los pasos
        Publicidad.Nativos nativos = Dependencias.publicidad().nativos(this, 1);
        anuncio = new FilasDeAnuncio(nativos, 1);
        nativos.cargados().observe(getViewLifecycleOwner(), n -> anuncio.ponerCargados(n == null ? 0 : n));
        v.lista.setAdapter(new ConcatAdapter(adaptador, anuncio));
        ExtendedFloatingActionButton nuevo = v.botonNuevo;
        v.lista.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView lista, int dx, int dy) {
                if (dy > 4) nuevo.shrink();
                else if (dy < -4) nuevo.extend();
            }
        });
        if (getResources().getInteger(R.integer.columnas_pasos) == 1) {
            DeslizarParaBorrar.activar(v.lista, posicion -> {
                adaptador.notifyItemChanged(posicion); // la tarjeta vuelve a su sitio hasta que se confirme
                eliminar(adaptador.getCurrentList().get(posicion));
            });
        }
    }

    private void escucharDialogos() {
        getChildFragmentManager().setFragmentResultListener(ELIMINAR, getViewLifecycleOwner(),
                (clave, b) -> modelo.eliminar(b.getString(ID, "")));
        getChildFragmentManager().setFragmentResultListener(ElegirCuadrillaDialog.CLAVE, getViewLifecycleOwner(),
                (clave, b) -> ir(BundleCompat.getSerializable(b, ElegirCuadrillaDialog.DESTINO, Destino.class),
                        b.getString(ElegirCuadrillaDialog.ID_PASO, ""),
                        b.getString(ElegirCuadrillaDialog.ID_CUADRILLA, "")));
        getChildFragmentManager().setFragmentResultListener(UnirseDialog.CLAVE, getViewLifecycleOwner(),
                (clave, b) -> avisar(getString(R.string.unirse_hecho, b.getString(UnirseDialog.NOMBRE, ""))));
        getParentFragmentManager().setFragmentResultListener(AVISO, getViewLifecycleOwner(),
                (clave, b) -> avisar(b.getInt(TEXTO)));
    }

    private void pintar() {
        Estado<List<Paso>> estado = modelo.estado().getValue();
        boolean hayPasos = estado.datos != null && !estado.datos.isEmpty();
        boolean fallo = estado.datos == null && !estado.estaCargando();
        v.buscador.setVisibility(hayPasos ? View.VISIBLE : View.GONE);
        v.botonNuevo.setVisibility(fallo ? View.GONE : View.VISIBLE);
        plegarCabecera(hayPasos);
        v.resumen.setText(hayPasos ? getResources().getQuantityString(R.plurals.tus_pasos,
                estado.datos.size(), estado.datos.size()) : getString(R.string.lema));

        if (estado.estaCargando()) {
            panel.mostrarEspera();
        } else if (fallo) {
            panel.mostrarMensaje(R.drawable.ic_sin_conexion, getString(R.string.pasos_error_titulo),
                    getString(estado.error), R.string.reintentar, modelo::cargar);
        } else if (!hayPasos) {
            panel.mostrarMensaje(R.drawable.ic_trabajaderas, getString(R.string.pasos_vacio_titulo),
                    getString(R.string.pasos_vacio_texto), R.string.ejemplo_probar, modelo::crearEjemplo,
                    R.string.unirse, this::unirse);
        } else {
            pintarPasos(estado.datos);
        }
    }

    /** Sin lista no hay nada que desplazar, y una cabecera plegable dejaría el mensaje bajo el botón. */
    private void plegarCabecera(boolean plegable) {
        AppBarLayout.LayoutParams fila = (AppBarLayout.LayoutParams) v.saludoFila.getLayoutParams();
        int modo = plegable ? AppBarLayout.LayoutParams.SCROLL_FLAG_SCROLL
                | AppBarLayout.LayoutParams.SCROLL_FLAG_ENTER_ALWAYS
                | AppBarLayout.LayoutParams.SCROLL_FLAG_SNAP : AppBarLayout.LayoutParams.SCROLL_FLAG_NO_SCROLL;
        if (fila.getScrollFlags() == modo) return;
        fila.setScrollFlags(modo);
        v.saludoFila.setLayoutParams(fila);
    }

    private void pintarPasos(@NonNull List<Paso> todos) {
        String busqueda = Campos.texto(v.buscador);
        List<Paso> visibles = new ArrayList<>();
        for (Paso p : todos) {
            if (Textos.coincide(busqueda, p.getPaso(), p.getHermandad(), p.getCiudad(),
                    p.getCapataz(), p.getTipoPaso())) visibles.add(p);
        }
        adaptador.submitList(visibles);
        anuncio.activar(!visibles.isEmpty());
        consejo("inicio", R.string.consejo_inicio);
        if (visibles.isEmpty()) {
            panel.mostrarMensaje(R.drawable.ic_buscar, getString(R.string.sin_resultados_titulo),
                    getString(R.string.sin_resultados_texto, busqueda.trim()));
        } else {
            panel.mostrarContenido();
        }
    }

    @Override
    public void abrir(@NonNull Paso paso, @NonNull Destino destino) {
        if (destino == Destino.RELEVOS) Navegacion.abrir(this, FragRelevos.para(paso.getId()));
        else modelo.abrir(paso, destino);
    }

    @Override
    public void eliminar(@NonNull Paso paso) {
        Bundle b = new Bundle();
        b.putString(ID, paso.getId());
        if (paso.esCompartido()) {
            String dueno = paso.getPropietarioNombre().isEmpty() ? getString(R.string.sin_nombre)
                    : paso.getPropietarioNombre();
            ConfirmacionDialog.advertir(getChildFragmentManager(), ELIMINAR, R.string.dejar_pregunta,
                    getString(R.string.dejar_texto, paso.getPaso(), dueno), R.string.dejar_de_ver, b);
        } else {
            ConfirmacionDialog.advertir(getChildFragmentManager(), ELIMINAR, R.string.eliminar_paso_titulo,
                    getString(R.string.eliminar_paso_texto, paso.getPaso()), R.string.eliminar, b);
        }
    }

    @Override
    public void citar(@NonNull Paso paso) {
        CitacionDialog.para(paso).show(getChildFragmentManager(), CitacionDialog.ETIQUETA);
    }

    @Override
    public void compartir(@NonNull Paso paso) {
        if (getChildFragmentManager().findFragmentByTag(CompartirDialog.ETIQUETA) == null) {
            CompartirDialog.para(paso).show(getChildFragmentManager(), CompartirDialog.ETIQUETA);
        }
    }

    private void unirse() {
        if (getChildFragmentManager().findFragmentByTag(UnirseDialog.CLAVE) == null) {
            new UnirseDialog().show(getChildFragmentManager(), UnirseDialog.CLAVE);
        }
    }

    private void ir(@NonNull Destino destino, @NonNull String idPaso, @NonNull String idCuadrilla) {
        Navegacion.abrir(this, destino == Destino.MAPA ? FragMapaCuadrilla.para(idPaso, idCuadrilla)
                : destino == Destino.HISTORIAL ? FragHistorial.para(idPaso, idCuadrilla)
                : FragEditarPaso.para(idPaso, idCuadrilla));
    }

    @Override
    public void onDestroyView() {
        v.lista.setAdapter(null);
        v = null;
        super.onDestroyView();
    }
}
