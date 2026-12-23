package com.example.trabajadera.PasarLista;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.datos.Cambios;
import com.example.trabajadera.datos.DatosCuadrilla;
import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.datos.EstadoGuardado;
import com.example.trabajadera.datos.Respuesta;
import com.example.trabajadera.logica.Borrador;
import com.example.trabajadera.logica.Cuadrante;
import com.example.trabajadera.logica.EditorMapa;
import com.example.trabajadera.util.Estado;
import com.example.trabajadera.util.Evento;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MapaViewModel extends ViewModel {

    /** Reparto a medio hacer, por si Android cierra la app en segundo plano, y cómo estaba antes. */
    private static final String BORRADOR = "borrador";
    private static final String ORIGINALES = "originales";
    private static final String TOCADO = "tocado";

    private final SavedStateHandle guardado;
    private final String idPaso;
    private final String idCuadrilla;
    /** Cómo está cada uno en la base de datos, para guardar solo lo que cambia. */
    private final HashMap<String, Costalero> originales = new HashMap<>();
    private ArrayList<Costalero> presentes = new ArrayList<>();
    private String subtitulo = "";
    @Nullable private DatosCuadrilla datos;

    private final MutableLiveData<Estado<EditorMapa>> estado = new MutableLiveData<>();
    private final MutableLiveData<Boolean> ocupado = new MutableLiveData<>(false);
    private final MutableLiveData<Evento<EstadoGuardado>> terminado = new MutableLiveData<>();
    private final MutableLiveData<Evento<Integer>> error = new MutableLiveData<>();

    /** Los argumentos del fragmento llegan dentro del SavedStateHandle. */
    public MapaViewModel(@NonNull SavedStateHandle guardado) {
        this.guardado = guardado;
        idPaso = guardado.get(ListaViewModel.ID_PASO);
        idCuadrilla = guardado.get(ListaViewModel.ID_CUADRILLA);
        cargar();
    }

    public LiveData<Estado<EditorMapa>> estado() { return estado; }
    public LiveData<Boolean> ocupado() { return ocupado; }
    public LiveData<Evento<EstadoGuardado>> terminado() { return terminado; }
    public LiveData<Evento<Integer>> error() { return error; }
    @NonNull public List<Costalero> presentes() { return presentes; }
    /** Qué cuadrilla de qué paso es, en cuanto se sabe. */
    @NonNull public String subtitulo() { return subtitulo; }
    /** Paso y cuadrilla, para el título de la imagen; null mientras se leen. */
    @Nullable public DatosCuadrilla datos() { return datos; }

    /** El usuario ha cambiado algo: hay que avisar antes de salir sin guardar. */
    public void marcarTocado() { guardado.set(TOCADO, true); }
    public boolean hayCambios() { return Boolean.TRUE.equals(guardado.get(TOCADO)); }

    public final void cargar() {
        estado.setValue(Estado.cargando());
        Dependencias.pasos().cargar(idPaso, idCuadrilla, new Respuesta<DatosCuadrilla>() {
            @Override public void bien(DatosCuadrilla datos) { preparar(datos); }
            @Override public void error(int mensaje) { estado.setValue(Estado.fallo(mensaje)); }
        });
    }

    private void preparar(@NonNull DatosCuadrilla datos) {
        this.datos = datos;
        subtitulo = datos.cuadrilla.nombre + " · " + datos.paso.getPaso();
        presentes = new ArrayList<>();
        originales.clear();
        for (Costalero c : datos.costaleros) {
            if (!c.isAsistencia()) continue;
            originales.put(c.getId(), c.copia());
            presentes.add(c);
        }
        ArrayList<Costalero> borrador = guardado.get(BORRADOR);
        if (borrador != null) {
            Map<String, Costalero> antes = guardado.get(ORIGINALES);
            presentes = Borrador.recuperar(antes.values(), borrador, presentes);
        }
        // Se guardarán tal como estén en ese momento
        guardado.set(BORRADOR, presentes);
        guardado.set(ORIGINALES, originales);

        int puestos = datos.cuadrilla.puestosPorTrabajadera;
        Cuadrante cuadrante = new Cuadrante(
                Cuadrante.trabajaderasPara(datos.paso.getTrabajaderas(), puestos, presentes), puestos);
        cuadrante.colocarGuardados(presentes);
        estado.setValue(Estado.listo(new EditorMapa(cuadrante)));
    }

    /** Copias, porque el mapa puede seguir moviendo a los originales. */
    @NonNull
    private List<Costalero> cambiados() {
        List<Costalero> cambiados = new ArrayList<>();
        for (Costalero c : presentes) if (!c.igualQue(originales.get(c.getId()))) cambiados.add(c.copia());
        return cambiados;
    }

    public void guardar() {
        if (ocupado.getValue()) return;
        ocupado.setValue(true);
        guardarLoQueFalte();
    }

    private void guardarLoQueFalte() {
        List<Costalero> cambiados = cambiados();
        Dependencias.pasos().guardar(idPaso, idCuadrilla, Cambios.deCostaleros(cambiados),
                new Respuesta<EstadoGuardado>() {
                    @Override
                    public void bien(EstadoGuardado resultado) {
                        for (Costalero c : cambiados) originales.put(c.getId(), c);
                        if (!cambiados().isEmpty()) { // se ha movido a alguien mientras se guardaba
                            guardarLoQueFalte();
                            return;
                        }
                        ocupado.setValue(false);
                        terminado.setValue(new Evento<>(resultado));
                    }

                    @Override
                    public void error(int mensaje) {
                        ocupado.setValue(false);
                        error.setValue(new Evento<>(mensaje));
                    }
                });
    }
}
