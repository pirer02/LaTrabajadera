package com.example.trabajadera.CrearPaso;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.PasarLista.Paso;
import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.datos.EstadoGuardado;
import com.example.trabajadera.datos.Respuesta;
import com.example.trabajadera.logica.Cuadrante;
import com.example.trabajadera.logica.EditorMapa;
import com.example.trabajadera.util.Evento;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Borrador del paso que se está creando. Pertenece a FragCrearPaso, así que cada paso nuevo empieza
 * en blanco, y se guarda en el SavedStateHandle por si Android cierra la app en segundo plano.
 */
public class PasoViewModel extends ViewModel {

    public static final int MAX_TRABAJADERAS = 8;
    public static final int MAX_COSTALEROS = 100;
    public static final int MAX_CUADRILLAS = 3;

    private static final String PASO = "paso";
    private static final String COSTALEROS = "costaleros";
    private static final String CUADRILLAS = "cuadrillas";
    private static final String A_MANO = "colocadosAMano";

    private final SavedStateHandle guardado;
    private final Paso paso;
    private final ArrayList<Costalero> costaleros;
    private EditorMapa mapa;

    private final MutableLiveData<Boolean> ocupado = new MutableLiveData<>(false);
    private final MutableLiveData<Evento<EstadoGuardado>> terminado = new MutableLiveData<>();
    private final MutableLiveData<Evento<Integer>> error = new MutableLiveData<>();

    public PasoViewModel(@NonNull SavedStateHandle guardado) {
        this.guardado = guardado;
        paso = recuperar(PASO, new Paso());
        costaleros = recuperar(COSTALEROS, new ArrayList<>());
    }

    /** Deja el objeto dentro del SavedStateHandle: se guardará tal como esté en ese momento. */
    private <T extends Serializable> T recuperar(String clave, T nuevo) {
        T valor = guardado.get(clave);
        if (valor == null) guardado.set(clave, valor = nuevo);
        return valor;
    }

    public LiveData<Boolean> ocupado() { return ocupado; }
    public LiveData<Evento<EstadoGuardado>> terminado() { return terminado; }
    public LiveData<Evento<Integer>> error() { return error; }

    @NonNull public Paso paso() { return paso; }
    @NonNull public List<Costalero> costaleros() { return costaleros; }

    /** true si salir ahora haría perder trabajo. */
    public boolean hayDatos() {
        return !costaleros.isEmpty() || !paso.getPaso().isEmpty() || !paso.getHermandad().isEmpty()
                || !paso.getCiudad().isEmpty() || !paso.getCapataz().isEmpty();
    }

    /** Pone al costalero ya corregido en el lugar del que tiene su mismo id. */
    public void corregir(@NonNull Costalero c) {
        for (int i = 0; i < costaleros.size(); i++) {
            if (costaleros.get(i).getId().equals(c.getId())) costaleros.set(i, c);
        }
    }

    public int huecosLibres() {
        return Math.max(0, paso.getCostaleros() - costaleros.size());
    }

    // --------------------------------------------------------------- Reparto

    /**
     * Reparto de la primera cuadrilla. Va por altura hasta que se mueve a alguien a mano; desde
     * entonces se respeta, y los costaleros nuevos ocupan los huecos libres.
     */
    @NonNull
    public EditorMapa prepararMapa() {
        Cuadrante cuadrante = new Cuadrante(paso.getTrabajaderas(), Cuadrante.PUESTOS_POR_DEFECTO);
        if (Boolean.TRUE.equals(guardado.get(A_MANO))) cuadrante.colocarGuardados(costaleros);
        else cuadrante.colocarPorAltura(costaleros);
        mapa = new EditorMapa(cuadrante);
        return mapa;
    }

    @NonNull
    public EditorMapa mapa() {
        return mapa == null ? prepararMapa() : mapa;
    }

    public void marcarColocadosAMano(boolean aMano) {
        guardado.set(A_MANO, aMano);
    }

    // -------------------------------------------------------------- Cuadrillas

    /** La primera lleva a los costaleros; las demás se crean vacías y se rellenan al pasar lista. */
    public int numeroCuadrillas() {
        Integer n = guardado.get(CUADRILLAS);
        return n == null ? 1 : n;
    }

    public void cambiarCuadrillas(int cuantas) {
        guardado.set(CUADRILLAS, Math.max(1, Math.min(MAX_CUADRILLAS, cuantas)));
    }

    public void guardar() {
        if (ocupado.getValue()) return;
        ocupado.setValue(true);
        List<List<Costalero>> cuadrillas = new ArrayList<>();
        cuadrillas.add(costaleros);
        while (cuadrillas.size() < numeroCuadrillas()) cuadrillas.add(new ArrayList<>());
        Dependencias.pasos().crear(paso, cuadrillas, new Respuesta<EstadoGuardado>() {
            @Override
            public void bien(EstadoGuardado estado) {
                ocupado.setValue(false);
                terminado.setValue(new Evento<>(estado));
            }

            @Override
            public void error(int mensaje) {
                ocupado.setValue(false);
                error.setValue(new Evento<>(mensaje));
            }
        });
    }
}
