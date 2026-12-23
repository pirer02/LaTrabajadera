package com.example.trabajadera.CrearPaso;

import android.content.res.Configuration;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;

import com.example.trabajadera.PasarLista.Paso;
import com.example.trabajadera.R;
import com.example.trabajadera.databinding.FCrearPaso1Binding;
import com.example.trabajadera.logica.Textos;
import com.example.trabajadera.logica.Validador;
import com.example.trabajadera.util.Campos;
import com.google.android.material.textfield.TextInputLayout;

/** Campos con los datos de un paso, iguales al crearlo que al editarlo después. */
final class FormularioPaso {

    private static final int ANCHO_DOS_CAMPOS = 350;

    private final FCrearPaso1Binding v;
    private final Paso paso;
    private final TextInputLayout[] campos;

    /** Se va anotando en el paso según se escribe, para saber si al salir se perdería algo. */
    FormularioPaso(@NonNull FCrearPaso1Binding v, @NonNull Paso paso) {
        this.v = v;
        this.paso = paso;
        campos = new TextInputLayout[]{v.campoNombre, v.campoHermandad, v.campoCiudad, v.campoCapataz,
                v.campoTrabajaderas, v.campoCostaleros};
        separarNumerosSiNoCaben();

        v.nombre.setText(paso.getPaso());
        v.hermandad.setText(paso.getHermandad());
        v.ciudad.setText(paso.getCiudad());
        v.capataz.setText(paso.getCapataz());
        v.trabajaderas.setText(aTexto(paso.getTrabajaderas()));
        v.costaleros.setText(aTexto(paso.getCostaleros()));
        v.tipo.check(paso.esMisterio() ? R.id.tipoMisterio : R.id.tipoPalio);

        v.tipo.addOnButtonCheckedListener((grupo, id, marcado) -> anotarTipo());
        Campos.alCambiar(v.campoNombre, t -> paso.setPaso(Textos.limpiar(t)));
        Campos.alCambiar(v.campoHermandad, t -> paso.setHermandad(Textos.limpiar(t)));
        Campos.alCambiar(v.campoCiudad, t -> paso.setCiudad(Textos.limpiar(t)));
        Campos.alCambiar(v.campoCapataz, t -> paso.setCapataz(Textos.limpiar(t)));
        Campos.alCambiar(v.campoTrabajaderas, t -> paso.setTrabajaderas(
                Math.max(0, Validador.entero(t, 1, PasoViewModel.MAX_TRABAJADERAS))));
        Campos.alCambiar(v.campoCostaleros, t -> paso.setCostaleros(
                Math.max(0, Validador.entero(t, 1, PasoViewModel.MAX_COSTALEROS))));
        Campos.quitarErrorAlEscribir(campos);
    }

    void activar(boolean si) {
        v.tipo.setEnabled(si);
        for (TextInputLayout campo : campos) campo.setEnabled(si);
    }

    /** true si todo está bien; si no, deja señalado lo que falta. */
    boolean comprobar() {
        anotarTipo();
        boolean bien = Campos.comprobar(v.campoNombre, Validador.texto(paso.getPaso()))
                & Campos.comprobar(v.campoHermandad, Validador.texto(paso.getHermandad()))
                & Campos.comprobar(v.campoCiudad, Validador.texto(paso.getCiudad()))
                & Campos.comprobar(v.campoCapataz, Validador.texto(paso.getCapataz()))
                & Campos.comprobar(v.campoTrabajaderas, paso.getTrabajaderas() == 0 ? R.string.error_trabajaderas : 0)
                & Campos.comprobar(v.campoCostaleros, paso.getCostaleros() == 0 ? R.string.error_costaleros : 0);
        if (!bien) Campos.irAlPrimerError(campos);
        return bien;
    }

    private void anotarTipo() {
        paso.setTipoPaso(v.tipo.getCheckedButtonId() == R.id.tipoMisterio ? Paso.MISTERIO : Paso.PALIO);
    }

    /** Con la letra grande no caben los dos números en la misma fila: van uno debajo del otro. */
    private void separarNumerosSiNoCaben() {
        Configuration pantalla = v.getRoot().getResources().getConfiguration();
        if (pantalla.screenWidthDp >= ANCHO_DOS_CAMPOS * pantalla.fontScale) return;
        v.numeros.setOrientation(LinearLayout.VERTICAL);
        for (View campo : new View[]{v.campoTrabajaderas, v.campoCostaleros}) {
            campo.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    private static String aTexto(int numero) {
        return numero > 0 ? String.valueOf(numero) : "";
    }
}
