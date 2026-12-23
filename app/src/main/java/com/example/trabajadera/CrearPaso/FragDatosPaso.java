package com.example.trabajadera.CrearPaso;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.example.trabajadera.FragPrincipal;
import com.example.trabajadera.PasarLista.Paso;
import com.example.trabajadera.R;
import com.example.trabajadera.databinding.FCrearPaso1Binding;
import com.example.trabajadera.databinding.FDatosPasoBinding;
import com.example.trabajadera.databinding.ItemCuadrillaEditarBinding;
import com.example.trabajadera.datos.Cuadrilla;
import com.example.trabajadera.datos.EstadoGuardado;
import com.example.trabajadera.logica.Textos;
import com.example.trabajadera.logica.Validador;
import com.example.trabajadera.util.Bordes;
import com.example.trabajadera.util.BotonEspera;
import com.example.trabajadera.util.Campos;
import com.example.trabajadera.util.Clics;
import com.example.trabajadera.util.ConfirmacionDialog;
import com.example.trabajadera.util.FragBase;
import com.example.trabajadera.util.Navegacion;
import com.example.trabajadera.util.Salida;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;
import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.Premium.Publicidad;

/** Editar un paso ya guardado: sus datos y sus cuadrillas. */
public class FragDatosPaso extends FragBase {

    private static final String ELIMINAR = "eliminarCuadrilla";
    private static final String ID = "id";

    private FCrearPaso1Binding v;
    private DatosPasoViewModel modelo;
    private Salida salida;

    public FragDatosPaso() {
        super(R.layout.f_datos_paso);
    }

    @NonNull
    public static FragDatosPaso para(@NonNull Paso paso, @NonNull List<Cuadrilla> cuadrillas) {
        Bundle b = new Bundle();
        b.putSerializable(DatosPasoViewModel.PASO, paso);
        b.putSerializable(DatosPasoViewModel.CUADRILLAS, new ArrayList<>(cuadrillas));
        FragDatosPaso f = new FragDatosPaso();
        f.setArguments(b);
        return f;
    }

    @Nullable
    @Override
    protected View anclaDeAvisos() {
        return v.barraInferior;
    }

    @Override
    public void onCreate(@Nullable Bundle estado) {
        super.onCreate(estado);
        modelo = new ViewModelProvider(this).get(DatosPasoViewModel.class);
        salida = new Salida(this, modelo.ocupado()::getValue, modelo::hayCambios);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estado) {
        super.onViewCreated(vista, estado);
        FDatosPasoBinding pantalla = FDatosPasoBinding.bind(vista);
        v = pantalla.formulario;
        Bordes.margenSuperior(pantalla.barra);
        Bordes.abajo(vista);
        // El hueco del anuncio viene con el formulario, que es el mismo de crear un paso
        Dependencias.publicidad().banner(this, pantalla.formulario.anuncio);
        pantalla.barra.setNavigationOnClickListener(b -> salida.atras());

        FormularioPaso formulario = new FormularioPaso(v, modelo.paso());
        v.seccionCuadrillas.setVisibility(View.VISIBLE);
        v.botonCuadrilla.setOnClickListener(b -> {
            modelo.anadirCuadrilla();
            pintarCuadrillas();
        });
        v.botonContinuar.setText(R.string.guardar);
        Clics.alPulsar(v.botonContinuar, () -> {
            // El formulario va después: si hay fallos en los dos sitios, el cursor va al de más arriba
            if (comprobarCuadrillas() & formulario.comprobar()) guardar();
        });
        getChildFragmentManager().setFragmentResultListener(ELIMINAR, getViewLifecycleOwner(),
                (clave, b) -> modelo.eliminarCuadrilla(b.getString(ID, "")));
        observar(formulario);
    }

    private void observar(@NonNull FormularioPaso formulario) {
        modelo.ocupado().observe(getViewLifecycleOwner(), ocupado -> {
            BotonEspera.poner(v.botonContinuar, ocupado);
            formulario.activar(!ocupado); // lo que se escribiera mientras se guarda se perdería
            pintarCuadrillas();
        });
        modelo.aviso().observe(getViewLifecycleOwner(), evento -> {
            Integer texto = evento.consumir();
            if (texto != null) avisar(texto);
        });
        modelo.terminado().observe(getViewLifecycleOwner(), evento -> {
            EstadoGuardado resultado = evento.consumir();
            if (resultado == null) return;
            Dependencias.publicidad().pausa(Publicidad.Pausa.PASO_GUARDADO);
            FragPrincipal.volverCon(this, resultado == EstadoGuardado.SINCRONIZADO
                    ? R.string.cambios_guardados : R.string.guardado_pendiente);
        });
    }

    private void guardar() {
        if (modelo.hayCambios()) modelo.guardar();
        else Navegacion.atras(this);
    }

    // -------------------------------------------------------------- Cuadrillas

    /** Solo añade o quita las filas que hagan falta: quien esté escribiendo en otra no pierde el cursor. */
    private void pintarCuadrillas() {
        List<Cuadrilla> cuadrillas = modelo.cuadrillas();
        for (int i = 0; i < cuadrillas.size(); i++) {
            while (i < v.cuadrillas.getChildCount() && !cuadrillas.get(i).id.equals(fila(i).getTag())) {
                v.cuadrillas.removeViewAt(i);
            }
            if (i == v.cuadrillas.getChildCount()) anadirFila(cuadrillas.get(i));
        }
        while (v.cuadrillas.getChildCount() > cuadrillas.size()) v.cuadrillas.removeViewAt(cuadrillas.size());

        boolean libre = !modelo.ocupado().getValue();
        for (int i = 0; i < cuadrillas.size(); i++) {
            fila(i).setEnabled(libre);
            fila(i).setEndIconVisible(modelo.sePuedeEliminar(cuadrillas.get(i).id));
        }
        boolean alMaximo = cuadrillas.size() >= PasoViewModel.MAX_CUADRILLAS;
        v.botonCuadrilla.setText(alMaximo ? R.string.cuadrillas_maximo : R.string.anadir_cuadrilla);
        v.botonCuadrilla.setEnabled(libre && !alMaximo);
    }

    private TextInputLayout fila(int posicion) {
        return (TextInputLayout) v.cuadrillas.getChildAt(posicion);
    }

    private void anadirFila(@NonNull Cuadrilla c) {
        TextInputLayout campo = ItemCuadrillaEditarBinding.inflate(getLayoutInflater(), v.cuadrillas, true).getRoot();
        campo.setTag(c.id);
        campo.getEditText().setText(c.nombre);
        Campos.alCambiar(campo, texto -> modelo.renombrar(c.id, Textos.limpiar(texto)));
        Campos.quitarErrorAlEscribir(campo);
        campo.setEndIconContentDescription(getString(R.string.eliminar_a, c.nombre));
        campo.setEndIconOnClickListener(b -> eliminar(c.id));
    }

    private boolean comprobarCuadrillas() {
        boolean bien = true;
        for (int i = modelo.cuadrillas().size() - 1; i >= 0; i--) {
            if (Campos.comprobar(fila(i), Validador.texto(modelo.cuadrillas().get(i).nombre))) continue;
            fila(i).requestFocus();
            bien = false;
        }
        return bien;
    }

    private void eliminar(@NonNull String id) {
        Cuadrilla guardada = modelo.guardada(id);
        if (guardada == null) {
            modelo.descartar(id);
            pintarCuadrillas();
            return;
        }
        Bundle b = new Bundle();
        b.putString(ID, id);
        ConfirmacionDialog.advertir(getChildFragmentManager(), ELIMINAR, R.string.eliminar_cuadrilla_titulo,
                getString(R.string.eliminar_cuadrilla_texto, guardada.nombre), R.string.eliminar, b);
    }

    @Override
    public void onDestroyView() {
        v = null;
        super.onDestroyView();
    }
}
