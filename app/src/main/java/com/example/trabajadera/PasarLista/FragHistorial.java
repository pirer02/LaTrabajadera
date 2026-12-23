package com.example.trabajadera.PasarLista;

import android.os.Bundle;
import android.os.SystemClock;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.PopupMenu;
import androidx.lifecycle.ViewModelProvider;

import com.example.trabajadera.PasarLista.HistorialAdapter.Fila;
import com.example.trabajadera.R;
import com.example.trabajadera.databinding.FHistorialBinding;
import com.example.trabajadera.datos.DatosCuadrilla;
import com.example.trabajadera.datos.Ensayo;
import com.example.trabajadera.logica.Fechas;
import com.example.trabajadera.logica.Historial;
import com.example.trabajadera.logica.HojaExcel;
import com.example.trabajadera.logica.Textos;
import com.example.trabajadera.util.Bordes;
import com.example.trabajadera.util.Campos;
import com.example.trabajadera.util.Clics;
import com.example.trabajadera.util.Compartir;
import com.example.trabajadera.util.ConfirmacionDialog;
import com.example.trabajadera.util.DosColumnas;
import com.example.trabajadera.util.ElegirFecha;
import com.example.trabajadera.util.Estado;
import com.example.trabajadera.util.FragBase;
import com.example.trabajadera.util.Navegacion;
import com.example.trabajadera.util.PanelEstado;

import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;
import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.Premium.PremiumDialog;
import com.example.trabajadera.Premium.Publicidad;

/** Ensayos de una cuadrilla: quién vino cada día y cuánto ha venido cada uno. */
public class FragHistorial extends FragBase {

    /** Desde cuántas faltas seguidas se señala a alguien. */
    static final int FALTAS_PARA_AVISAR = 2;

    /** Resultado que recibe pasar lista si aquí se ha tocado algún ensayo. */
    static final String CAMBIADO = "historialCambiado";
    private static final String EMPEZAR_TEMPORADA = "empezarTemporada";
    /** Anuncios en la lista: el primero tras unas pocas filas y luego uno cada ocho, hasta tres. */
    private static final int MAX_ANUNCIOS = 3;
    private static final int PRIMER_ANUNCIO = 3;
    private static final int ENTRE_ANUNCIOS = 8;
    /** Lo que hay que estar en el historial para que salir de él cuente como pausa. */
    private static final long RATO_MS = 20_000;

    private FHistorialBinding v;
    private HistorialViewModel modelo;
    private PanelEstado panel;
    private HistorialAdapter ensayos;
    private HistorialAdapter costaleros;
    private Publicidad.Nativos anuncios;
    private long abiertoDesde;
    private ElegirFecha elegirFecha;
    private MenuItem excel;

    public FragHistorial() {
        super(R.layout.f_historial);
    }

    @NonNull
    public static FragHistorial para(@NonNull String idPaso, @NonNull String idCuadrilla) {
        FragHistorial f = new FragHistorial();
        f.setArguments(FragEditarPaso.argumentos(idPaso, idCuadrilla));
        return f;
    }

    @Nullable
    @Override
    protected View anclaDeAvisos() {
        return v.botonAnadir.getVisibility() == View.VISIBLE ? v.barraInferior : null;
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estado) {
        super.onViewCreated(vista, estado);
        v = FHistorialBinding.bind(vista);
        modelo = new ViewModelProvider(this).get(HistorialViewModel.class);
        panel = new PanelEstado(v.estado, v.lista);
        anuncios = Dependencias.publicidad().nativos(this, MAX_ANUNCIOS);
        ensayos = new HistorialAdapter(this::abrir, anuncios);
        costaleros = new HistorialAdapter(this::verFaltas, anuncios);
        elegirFecha = new ElegirFecha(getChildFragmentManager(), this::abrir);
        Bordes.margenSuperior(v.barra);
        Bordes.abajo(v.getRoot());
        Dependencias.publicidad().banner(this, v.anuncio);
        DosColumnas.siEstaTumbado(v.cuerpo, v.cabecera, v.barraInferior);

        v.barra.setNavigationOnClickListener(b -> Navegacion.atras(this));
        excel = v.barra.getMenu().add(Menu.NONE, R.id.enviar_excel, Menu.NONE, R.string.enviar_excel)
                .setIcon(R.drawable.ic_tabla);
        excel.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        excel.setVisible(false);
        excel.setOnMenuItemClickListener(m -> {
            elegirExcel();
            return true;
        });
        modelo.preparandoInforme().observe(getViewLifecycleOwner(), preparando -> {
            if (Boolean.TRUE.equals(preparando)) avisar(R.string.informe_preparando);
        });
        modelo.informe().observe(getViewLifecycleOwner(), evento -> {
            HistorialViewModel.Informe informe = evento.consumir();
            if (informe != null) enviarInforme(informe);
        });
        v.vistas.check(modelo.porCostalero() ? R.id.verCostaleros : R.id.verEnsayos);
        v.vistas.addOnButtonCheckedListener((grupo, id, marcado) -> {
            if (!marcado) return;
            modelo.verPorCostalero(id == R.id.verCostaleros);
            pintar();
        });
        Campos.alCambiar(v.buscador, texto -> pintar());
        Clics.alPulsar(v.botonTemporada, this::elegirTemporada);
        Clics.alPulsar(v.botonAnadir, () ->
                elegirFecha.abrir(Historial.hoy(System.currentTimeMillis(), TimeZone.getDefault())));
        getChildFragmentManager().setFragmentResultListener(FaltasDialog.CLAVE, getViewLifecycleOwner(),
                (clave, b) -> abrir(b.getString(FaltasDialog.FECHA, "")));
        getParentFragmentManager().setFragmentResultListener(FragEnsayo.CAMBIADO, getViewLifecycleOwner(),
                (clave, b) -> {
                    avisar(FragEnsayo.aplicar(b, modelo));
                    getParentFragmentManager().setFragmentResult(CAMBIADO, Bundle.EMPTY);
                });
        getChildFragmentManager().setFragmentResultListener(EMPEZAR_TEMPORADA, getViewLifecycleOwner(),
                (clave, b) -> empezarTemporada());
        modelo.estado().observe(getViewLifecycleOwner(), e -> pintar());
        anuncios.cargados().observe(getViewLifecycleOwner(), n -> {
            if (n != null && n > 0) pintar();
        });
        modelo.aviso().observe(getViewLifecycleOwner(), evento -> {
            Integer texto = evento.consumir();
            if (texto != null) avisar(texto);
        });
    }

    // ------------------------------------------------------------------ Pintar

    private void pintar() {
        Estado<DatosCuadrilla> estado = modelo.estado().getValue();
        DatosCuadrilla datos = estado.datos;
        Historial.Temporada temporada = modelo.temporada();
        boolean hayEnsayos = datos != null && temporada != null;
        boolean enEsta = hayEnsayos && !temporada.ensayos.isEmpty();
        boolean porCostalero = hayEnsayos && modelo.porCostalero();
        v.cabecera.setVisibility(hayEnsayos ? View.VISIBLE : View.GONE);
        v.buscador.setVisibility(porCostalero && enEsta ? View.VISIBLE : View.GONE);
        if (temporada != null) v.botonTemporada.setText(temporada.nombre);
        v.botonAnadir.setVisibility(datos != null && !datos.costaleros.isEmpty() && !porCostalero
                ? View.VISIBLE : View.GONE);
        v.avisoConexion.setVisibility(hayEnsayos && datos.puedenFaltarEnsayos ? View.VISIBLE : View.GONE);
        excel.setVisible(enEsta);
        if (datos != null) v.barra.setSubtitle(
                getString(R.string.dos_datos, datos.cuadrilla.nombre, datos.paso.getPaso()));

        if (estado.estaCargando()) {
            panel.mostrarEspera();
        } else if (datos == null) {
            panel.mostrarMensaje(R.drawable.ic_error, getString(R.string.historial_error_titulo),
                    getString(estado.error), R.string.reintentar, modelo::cargar);
        } else if (!hayEnsayos) {
            panel.mostrarMensaje(R.drawable.ic_calendario, getString(R.string.historial_vacio_titulo),
                    getString(R.string.historial_vacio_texto));
        } else if (!enEsta) {
            panel.mostrarMensaje(R.drawable.ic_calendario, getString(R.string.temporada_vacia_titulo),
                    getString(R.string.temporada_vacia_texto));
        } else if (porCostalero) {
            pintarCostaleros(datos, temporada.ensayos);
        } else {
            mostrar(ensayos, filas(temporada.ensayos));
        }
        if (enEsta) consejo("historial", R.string.consejo_historial);
    }

    /** El de esta cuadrilla es gratis; el informe de todo el paso, de Premium. */
    private void elegirExcel() {
        View ancla = v.barra.findViewById(R.id.enviar_excel);
        PopupMenu menu = new PopupMenu(requireContext(), ancla != null ? ancla : v.barra);
        menu.getMenu().add(R.string.excel_cuadrilla).setOnMenuItemClickListener(m -> {
            enviarExcel();
            return true;
        });
        menu.getMenu().add(Dependencias.premium() ? R.string.informe_completo : R.string.informe_completo_premium)
                .setOnMenuItemClickListener(m -> {
                    if (Dependencias.premium()) modelo.prepararInforme();
                    else PremiumDialog.abrir(this, R.string.premium_motivo_informe);
                    return true;
                });
        // Sin Premium, también a cambio de ver un vídeo
        if (!Dependencias.premium() && Dependencias.publicidad().hayVideo()) {
            menu.getMenu().add(R.string.informe_con_video).setOnMenuItemClickListener(m -> {
                if (!Dependencias.publicidad().verVideo(requireActivity(), () -> {
                    if (isAdded()) modelo.prepararInforme();
                })) avisar(R.string.video_no_hay);
                return true;
            });
        }
        menu.show();
    }

    private void enviarInforme(@NonNull HistorialViewModel.Informe informe) {
        HojaExcel libro = ExcelAsistencia.informe(getResources(), informe.temporada, informe.cuadrillas);
        String paso = informe.cuadrillas.get(0).paso.getPaso();
        Compartir.archivo(this, getString(R.string.informe_archivo, paso) + ".xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", archivo -> {
                    try (FileOutputStream salida = new FileOutputStream(archivo)) {
                        libro.escribir(salida);
                    }
                }, () -> avisar(R.string.error_compartir));
    }

    /** La temporada que se está viendo. */
    private void enviarExcel() {
        DatosCuadrilla todo = modelo.estado().getValue().datos;
        Historial.Temporada temporada = modelo.temporada();
        if (todo == null || temporada == null || temporada.ensayos.isEmpty()) return;
        DatosCuadrilla datos = new DatosCuadrilla(todo.paso, todo.cuadrilla, todo.costaleros,
                temporada.ensayos, todo.puedenFaltarEnsayos);
        HojaExcel libro = ExcelAsistencia.de(getResources(), datos);
        Compartir.archivo(this, getString(R.string.excel_archivo, datos.cuadrilla.nombre, datos.paso.getPaso()) + ".xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", archivo -> {
                    try (FileOutputStream salida = new FileOutputStream(archivo)) {
                        libro.escribir(salida);
                    }
                }, () -> avisar(R.string.error_compartir),
                () -> Dependencias.publicidad().pausa(Publicidad.Pausa.ENVIO));
    }

    private void mostrar(@NonNull HistorialAdapter adaptador, @NonNull List<Fila> filas) {
        adaptador.submitList(conAnuncios(filas));
        if (v.lista.getAdapter() != adaptador) v.lista.setAdapter(adaptador);
        panel.mostrarContenido();
    }

    /** Una tarjeta de anuncio tras las primeras filas y luego cada pocas, con las que haya cargadas. */
    @NonNull
    private List<Fila> conAnuncios(@NonNull List<Fila> filas) {
        Integer cargados = anuncios.cargados().getValue();
        if (cargados == null || cargados == 0 || filas.isEmpty()) return filas;
        List<Fila> todas = new ArrayList<>(filas);
        int puestos = 0;
        for (int i = Math.min(PRIMER_ANUNCIO, todas.size()); i <= todas.size() && puestos < cargados;
             i += ENTRE_ANUNCIOS + 1) {
            todas.add(i, Fila.anuncio(puestos++));
        }
        return todas;
    }

    @Override
    public void onResume() {
        super.onResume();
        abiertoDesde = SystemClock.elapsedRealtime();
    }

    @Override
    public void onPause() {
        // Al salir tras un rato mirándolo cabe un anuncio; si solo se ha echado un vistazo, no
        if (isRemoving() && SystemClock.elapsedRealtime() - abiertoDesde >= RATO_MS) {
            Dependencias.publicidad().pausa(Publicidad.Pausa.HISTORIAL_VISTO);
        }
        super.onPause();
    }

    /** Del más reciente al más antiguo, agrupados por meses. */
    @NonNull
    private List<Fila> filas(@NonNull List<Ensayo> lista) {
        List<Fila> filas = new ArrayList<>();
        String mes = "";
        for (Ensayo e : lista) {
            if (!Fechas.mes(e.fecha).equals(mes)) {
                mes = Fechas.mes(e.fecha);
                filas.add(Fila.titulo(mes));
            }
            int vinieron = e.presentes().size();
            int total = e.nombres().size();
            filas.add(new Fila(e.fecha, Fechas.numero(e.fecha), Fechas.diaSemana(e.fecha),
                    getResources().getQuantityString(R.plurals.vinieron, vinieron, vinieron, total),
                    vinieron, total));
        }
        return filas;
    }

    private void pintarCostaleros(@NonNull DatosCuadrilla datos, @NonNull List<Ensayo> temporada) {
        String primero = temporada.get(temporada.size() - 1).fecha;
        String busqueda = Campos.texto(v.buscador);
        List<Fila> filas = new ArrayList<>();
        filas.add(Fila.titulo(getResources().getQuantityString(R.plurals.ensayos_desde,
                temporada.size(), temporada.size(), Fechas.corta(primero))));
        for (Historial.Asistencia a : Historial.porCostalero(temporada, datos.costaleros)) {
            String nombre = a.costalero.getNombreCompleto();
            if (!Textos.coincide(busqueda, nombre)) continue;
            filas.add(new Fila(a.costalero.getId(), "", nombre, detalle(a), a.vino(), a.total,
                    a.faltasSeguidas >= FALTAS_PARA_AVISAR));
        }
        if (filas.size() > 1 || busqueda.trim().isEmpty()) {
            mostrar(costaleros, filas);
        } else {
            panel.mostrarMensaje(R.drawable.ic_buscar, getString(R.string.sin_resultados_titulo),
                    getString(R.string.sin_resultados_texto, busqueda.trim()));
        }
    }

    /** "Vino a 7 de 12 · faltó a los 3 últimos" */
    @NonNull
    private String detalle(@NonNull Historial.Asistencia a) {
        if (a.total == 0) return getString(R.string.sin_ensayos);
        String vino = getString(R.string.vino_a, a.vino(), a.total);
        if (a.faltasSeguidas == 0 || a.vino() == 0) return vino;
        return getString(R.string.dos_datos, vino, getResources().getQuantityString(
                R.plurals.falto_ultimos, a.faltasSeguidas, a.faltasSeguidas));
    }

    // ---------------------------------------------------------------- Acciones

    /** Abre el ensayo de ese día o, si no lo hay, prepara uno nuevo. */
    private void abrir(@NonNull String fecha) {
        DatosCuadrilla datos = modelo.estado().getValue().datos;
        if (datos == null) return; // el diálogo se ha recuperado antes que los datos
        Ensayo ensayo = null;
        for (Ensayo e : datos.ensayos) if (e.fecha.equals(fecha)) ensayo = e;
        Navegacion.abrir(this, FragEnsayo.para(modelo.idPaso, datos, ensayo, fecha));
    }

    private void verFaltas(@NonNull String idCostalero) {
        DatosCuadrilla datos = modelo.estado().getValue().datos;
        Historial.Temporada temporada = modelo.temporada();
        if (datos == null || temporada == null) return;
        for (Historial.Asistencia a : Historial.porCostalero(temporada.ensayos, datos.costaleros)) {
            if (a.costalero.getId().equals(idCostalero)) {
                FaltasDialog.de(a).show(getChildFragmentManager(), FaltasDialog.CLAVE);
            }
        }
    }

    // -------------------------------------------------------------- Temporadas

    private void elegirTemporada() {
        List<Historial.Temporada> todas = modelo.temporadas();
        Historial.Temporada vista = modelo.temporada();
        PopupMenu menu = new PopupMenu(requireContext(), v.botonTemporada);
        for (int i = 0; i < todas.size(); i++) {
            int cual = i;
            menu.getMenu().add(1, i, i, todas.get(i).nombre)
                    .setChecked(todas.get(i) == vista || vista != null && todas.get(i).desde.equals(vista.desde))
                    .setOnMenuItemClickListener(m -> {
                        modelo.elegirTemporada(cual);
                        pintar();
                        return true;
                    });
        }
        menu.getMenu().setGroupCheckable(1, true, true);
        menu.getMenu().add(2, Menu.NONE, todas.size(), R.string.temporada_nueva).setOnMenuItemClickListener(m -> {
            ConfirmacionDialog.preguntar(getChildFragmentManager(), EMPEZAR_TEMPORADA, R.string.temporada_nueva_titulo,
                    getString(R.string.temporada_nueva_texto), R.string.temporada_nueva_empezar);
            return true;
        });
        menu.show();
    }

    private void empezarTemporada() {
        DatosCuadrilla datos = modelo.estado().getValue().datos;
        String hoy = Historial.hoy(System.currentTimeMillis(), TimeZone.getDefault());
        if (datos == null) return;
        if (datos.paso.getTemporadas().contains(hoy)) {
            avisar(R.string.temporada_ya_empezada);
            return;
        }
        modelo.empezarTemporada(hoy);
        crearAviso(getString(R.string.temporada_empezada))
                .setAction(R.string.deshacer, b -> modelo.deshacerTemporada(hoy))
                .show();
    }

    @Override
    public void onDestroyView() {
        v.lista.setAdapter(null);
        v = null;
        super.onDestroyView();
    }
}
