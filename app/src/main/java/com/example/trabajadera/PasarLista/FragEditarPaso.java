package com.example.trabajadera.PasarLista;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.CrearPaso.Costaleros.FichaCostaleroDialog;
import com.example.trabajadera.CrearPaso.Costaleros.ImportarArchivo;
import com.example.trabajadera.CrearPaso.Costaleros.NuevoCostaleroDialog;
import com.example.trabajadera.CrearPaso.PasoViewModel;
import com.example.trabajadera.FragPrincipal;
import com.example.trabajadera.R;
import com.example.trabajadera.datos.DatosCuadrilla;
import com.example.trabajadera.datos.EstadoGuardado;
import com.example.trabajadera.logica.Fechas;
import com.example.trabajadera.logica.Historial;
import com.example.trabajadera.util.Clics;
import com.example.trabajadera.util.DeslizarParaBorrar;
import com.example.trabajadera.util.Estado;
import com.example.trabajadera.util.Navegacion;

import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;
import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.Premium.Publicidad;

/** Pasar lista: quién ha venido hoy y con qué suplemento. */
public class FragEditarPaso extends FragListaBase<EditarPasoViewModel> {

    private final ImportarArchivo importar = new ImportarArchivo(this, new ImportarArchivo.Lista() {
        @NonNull
        @Override
        public List<Costalero> actuales() {
            List<Costalero> gente = modelo.lista().getValue();
            return gente == null ? new ArrayList<>() : gente;
        }

        @Override
        public int huecos() {
            return FragEditarPaso.this.huecos();
        }
    }, this::avisar);

    @NonNull
    public static FragEditarPaso para(@NonNull String idPaso, @NonNull String idCuadrilla) {
        FragEditarPaso f = new FragEditarPaso();
        f.setArguments(argumentos(idPaso, idCuadrilla));
        return f;
    }

    @NonNull
    static Bundle argumentos(@NonNull String idPaso, @NonNull String idCuadrilla) {
        Bundle b = new Bundle();
        b.putString(ListaViewModel.ID_PASO, idPaso);
        b.putString(ListaViewModel.ID_CUADRILLA, idCuadrilla);
        return b;
    }

    @NonNull
    @Override
    protected EditarPasoViewModel crearModelo() {
        return new ViewModelProvider(this).get(EditarPasoViewModel.class);
    }

    @NonNull
    @Override
    protected AsistenciaAdapter crearAdaptador() {
        return new AsistenciaAdapter(modelo::cambiarAsistencia,
                c -> FichaCostaleroDialog.abrir(getChildFragmentManager(), c), this::eliminar);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estado) {
        super.onViewCreated(vista, estado);
        DeslizarParaBorrar.activar(v.lista, posicion -> eliminar(adaptador.getCurrentList().get(posicion)));
        Clics.alPulsar(v.botonAnadir, this::anadir);
        ponerAccion(R.string.importar_costaleros, R.drawable.ic_importar, importar::elegir);
        getChildFragmentManager().setFragmentResultListener(ImportarArchivo.CLAVE, getViewLifecycleOwner(),
                (clave, b) -> {
                    // Se apuntan sin marcar: la asistencia de hoy la pasa el capataz
                    List<Costalero> nuevos = new ArrayList<>();
                    for (Costalero c : ImportarArchivo.leer(b)) nuevos.add(c.conAsistencia(false));
                    int caben = Math.min(nuevos.size(), huecos());
                    modelo.anadirTodos(nuevos.subList(0, caben));
                    avisar(getResources().getQuantityString(R.plurals.importados, caben, caben));
                });
        ponerAccion(R.string.historial, R.drawable.ic_historial, () ->
                Navegacion.abrir(this, FragHistorial.para(modelo.idPaso, modelo.idCuadrilla)));
        ponerAccion(R.string.avisar_ausentes, R.drawable.ic_mensaje, () -> {
            DatosCuadrilla datos = modelo.estado().getValue().datos;
            if (datos != null) avisarAusentes(datos.paso.getPaso(), modelo.fecha());
        });

        modelo.estado().observe(getViewLifecycleOwner(), this::pintarEstado);
        modelo.listaNueva().observe(getViewLifecycleOwner(), evento -> {
            String anterior = evento.consumir();
            if (anterior != null) avisar(getString(R.string.lista_nueva, Fechas.corta(anterior)));
        });
        getChildFragmentManager().setFragmentResultListener(NuevoCostaleroDialog.CLAVE, getViewLifecycleOwner(),
                // Si se apunta en pleno ensayo es que ha venido
                (clave, b) -> modelo.anadir(NuevoCostaleroDialog.leer(b).conAsistencia(true)));
        getChildFragmentManager().setFragmentResultListener(FichaCostaleroDialog.CLAVE, getViewLifecycleOwner(),
                (clave, b) -> modelo.cambiar(FichaCostaleroDialog.leer(b)));
        getParentFragmentManager().setFragmentResultListener(FragHistorial.CAMBIADO, getViewLifecycleOwner(),
                (clave, b) -> modelo.recargar());
    }

    @Override
    public void onStart() {
        super.onStart();
        modelo.comprobarDia();
    }

    private void pintarEstado(@NonNull Estado<DatosCuadrilla> estado) {
        int visible = estado.datos == null ? View.GONE : View.VISIBLE;
        v.cabecera.setVisibility(visible);
        v.botones.setVisibility(visible);
        if (estado.estaCargando()) {
            panel.mostrarEspera();
        } else if (estado.datos == null) {
            panel.mostrarMensaje(R.drawable.ic_error, getString(R.string.lista_error_titulo),
                    getString(estado.error), R.string.reintentar, modelo::cargar);
        } else {
            boolean esHoy = modelo.fecha().equals(
                    Historial.hoy(System.currentTimeMillis(), TimeZone.getDefault()));
            adaptador.ponerFaltas(modelo.faltasSeguidas());
            if (!estado.datos.costaleros.isEmpty()) consejo("lista", R.string.consejo_lista);
            v.barra.setTitle(estado.datos.paso.getPaso());
            v.barra.setSubtitle(getString(R.string.dos_datos, estado.datos.cuadrilla.nombre, esHoy
                    ? getString(R.string.ensayo_de_hoy)
                    : getString(R.string.ensayo_del, Fechas.corta(modelo.fecha()))));
        }
    }

    @Override
    protected void pintarRecuento(int presentes, int total) {
        int puestos = modelo.puestos();
        v.faltan.setText(presentes == puestos ? getString(R.string.completo)
                : presentes < puestos ? getResources().getQuantityString(R.plurals.faltan,
                        puestos - presentes, puestos - presentes)
                : getString(R.string.sobran, presentes - puestos));
        v.faltan.setVisibility(puestos > 0 ? View.VISIBLE : View.GONE);
        v.progreso.setVisibility(puestos > 0 ? View.VISIBLE : View.GONE);
        v.progreso.setMax(Math.max(1, puestos));
        v.progreso.setProgressCompat(Math.min(presentes, puestos), true);
        v.botonGuardar.setText(presentes > 0 ? R.string.guardar_y_mapa : R.string.guardar);
        if (!modelo.ocupado().getValue()) v.botonGuardar.setEnabled(presentes > 0 || modelo.hayCambios());
    }

    @Override
    protected void pintarVacia() {
        panel.mostrarMensaje(R.drawable.ic_grupo, getString(R.string.lista_vacia_titulo),
                getString(R.string.lista_vacia_texto), R.string.anadir_costalero, this::anadir);
    }

    private int huecos() {
        List<Costalero> gente = modelo.lista().getValue();
        return PasoViewModel.MAX_COSTALEROS - (gente == null ? 0 : gente.size());
    }

    private void anadir() {
        NuevoCostaleroDialog.conHuecos(PasoViewModel.MAX_COSTALEROS)
                .show(getChildFragmentManager(), NuevoCostaleroDialog.CLAVE);
    }

    private void eliminar(@NonNull Costalero c) {
        modelo.quitar(c);
        crearAviso(getString(R.string.costalero_eliminado, c.getNombreCompleto()))
                .setAction(R.string.deshacer, b -> modelo.anadir(c))
                .show();
    }

    @Override
    protected void alGuardar(@NonNull EstadoGuardado resultado) {
        // El ensayo ya está guardado: si toca anuncio, sale al volver a la lista de pasos, no ahora
        Dependencias.publicidad().pausa(Publicidad.Pausa.LISTA_GUARDADA);
        if (modelo.presentes() > 0) {
            Navegacion.abrir(this, FragMapaCuadrilla.para(modelo.idPaso, modelo.idCuadrilla));
        } else {
            FragPrincipal.volverCon(this, resultado == EstadoGuardado.SINCRONIZADO
                    ? R.string.lista_guardada : R.string.guardado_pendiente);
        }
    }
}
