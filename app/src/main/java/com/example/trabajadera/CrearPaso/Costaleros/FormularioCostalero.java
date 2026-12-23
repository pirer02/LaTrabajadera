package com.example.trabajadera.CrearPaso.Costaleros;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.trabajadera.databinding.CamposCostaleroBinding;
import com.example.trabajadera.logica.Formato;
import com.example.trabajadera.logica.Telefonos;
import com.example.trabajadera.logica.Textos;
import com.example.trabajadera.logica.Validador;
import com.example.trabajadera.util.Campos;

/** Nombre, apellidos, teléfono y altura, con las mismas comprobaciones al dar de alta que al corregir. */
final class FormularioCostalero {

    private final CamposCostaleroBinding v;

    FormularioCostalero(@NonNull CamposCostaleroBinding v) {
        this.v = v;
        Campos.quitarErrorAlEscribir(v.campoNombre, v.campoApellidos, v.campoTelefono, v.campoAltura);
    }

    void escribir(@NonNull Costalero c) {
        v.nombre.setText(c.getNombre());
        v.apellidos.setText(c.getApellido());
        v.telefono.setText(Telefonos.paraVer(c.getTelefono()));
        v.altura.setText(c.getAltura() > 0 ? Formato.numero(c.getAltura()) : "");
    }

    void vaciar() {
        v.nombre.setText("");
        v.apellidos.setText("");
        v.telefono.setText("");
        v.altura.setText("");
        v.nombre.requestFocus();
    }

    /** Un costalero con lo escrito, o null si algo está mal, que queda señalado en su campo. */
    @Nullable
    Costalero leer() {
        String nombre = Textos.limpiar(Campos.texto(v.campoNombre));
        String apellidos = Textos.limpiar(Campos.texto(v.campoApellidos));
        String telefono = Campos.texto(v.campoTelefono);
        String altura = Campos.texto(v.campoAltura);
        boolean bien = Campos.comprobar(v.campoNombre, Validador.texto(nombre))
                & Campos.comprobar(v.campoApellidos, Validador.texto(apellidos))
                & Campos.comprobar(v.campoTelefono, Validador.telefono(telefono))
                & Campos.comprobar(v.campoAltura, Validador.altura(altura));
        if (bien) {
            Costalero c = new Costalero(nombre, apellidos, Formato.leer(altura));
            c.setTelefono(telefono);
            return c;
        }
        Campos.irAlPrimerError(v.campoNombre, v.campoApellidos, v.campoTelefono, v.campoAltura);
        return null;
    }
}
