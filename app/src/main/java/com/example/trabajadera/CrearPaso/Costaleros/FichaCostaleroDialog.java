package com.example.trabajadera.CrearPaso.Costaleros;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.os.BundleCompat;
import androidx.fragment.app.FragmentManager;

import com.example.trabajadera.R;
import com.example.trabajadera.databinding.DFichaCostaleroBinding;
import com.example.trabajadera.logica.Formato;
import com.example.trabajadera.logica.Validador;
import com.example.trabajadera.util.Bordes;
import com.example.trabajadera.util.Campos;
import com.example.trabajadera.util.PanelBase;

/** Corrige los datos de un costalero y su suplemento: los centímetros que se añaden al zanco. */
public class FichaCostaleroDialog extends PanelBase {

    public static final String CLAVE = "fichaCostalero";
    private static final String COSTALERO = "costalero";
    private static final double ESCALON = 0.5;

    private DFichaCostaleroBinding v;
    private FormularioCostalero formulario;
    private Costalero costalero;

    public static void abrir(@NonNull FragmentManager fm, @NonNull Costalero c) {
        Bundle b = new Bundle();
        b.putSerializable(COSTALERO, c);
        FichaCostaleroDialog dialogo = new FichaCostaleroDialog();
        dialogo.setArguments(b);
        dialogo.show(fm, CLAVE);
    }

    /** El mismo costalero, ya corregido, que llega en el resultado del diálogo. */
    @NonNull
    public static Costalero leer(@NonNull Bundle resultado) {
        return BundleCompat.getSerializable(resultado, COSTALERO, Costalero.class);
    }

    @NonNull
    @Override
    public View onCreateView(@NonNull LayoutInflater inflador, @Nullable ViewGroup padre, @Nullable Bundle estado) {
        v = DFichaCostaleroBinding.inflate(inflador, padre, false);
        return v.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estado) {
        costalero = leer(requireArguments());
        formulario = new FormularioCostalero(v.datos);
        v.titulo.setText(costalero.getNombreCompleto());
        if (estado == null) {
            formulario.escribir(costalero);
            v.valor.setText(Formato.numero(costalero.getSuplementos()));
        }
        v.datos.altura.setImeOptions(EditorInfo.IME_ACTION_NEXT); // aquí detrás viene el suplemento
        Campos.quitarErrorAlEscribir(v.campoValor);
        Campos.alCambiar(v.datos.campoAltura, texto -> pintarTotal());
        Campos.alCambiar(v.campoValor, texto -> pintarTotal());
        Campos.alTerminar(v.campoValor, this::guardar);
        Bordes.verBotonAlEscribirEn(v.campoValor, v.botonGuardar);
        v.botonRestar.setOnClickListener(b -> sumar(-ESCALON));
        v.botonSumar.setOnClickListener(b -> sumar(ESCALON));
        v.botonGuardar.setOnClickListener(b -> guardar());
        pintarTotal();
    }

    /** Lo escrito en el campo, o null si no es un suplemento válido. Vacío cuenta como cero. */
    @Nullable
    private Double suplemento() {
        String texto = Campos.texto(v.campoValor).trim();
        Double valor = texto.isEmpty() ? Double.valueOf(0) : Formato.leer(texto);
        return valor == null || valor > Costalero.SUPLEMENTO_MAXIMO ? null : valor;
    }

    private void sumar(double cuanto) {
        Double actual = suplemento();
        double nuevo = (actual == null ? 0 : actual) + cuanto;
        v.valor.setText(Formato.numero(Math.max(0, Math.min(Costalero.SUPLEMENTO_MAXIMO, nuevo))));
        v.valor.setSelection(v.valor.length());
    }

    private void pintarTotal() {
        String altura = Campos.texto(v.datos.campoAltura);
        Double suplemento = suplemento();
        v.total.setText(Validador.altura(altura) != 0 || suplemento == null ? ""
                : getString(R.string.altura_total, Formato.cm(Formato.leer(altura) + suplemento)));
    }

    private void guardar() {
        Costalero datos = formulario.leer();
        Double suplemento = suplemento();
        Campos.comprobar(v.campoValor, suplemento == null ? R.string.error_suplemento : 0);
        if (datos == null) return;
        if (suplemento == null) {
            v.campoValor.requestFocus();
            return;
        }
        datos.setSuplementos(suplemento);
        Costalero corregido = costalero.copia();
        corregido.corregir(datos);
        Bundle b = new Bundle();
        b.putSerializable(COSTALERO, corregido);
        getParentFragmentManager().setFragmentResult(CLAVE, b);
        dismiss();
    }

    @Override
    public void onDestroyView() {
        v = null;
        super.onDestroyView();
    }
}
