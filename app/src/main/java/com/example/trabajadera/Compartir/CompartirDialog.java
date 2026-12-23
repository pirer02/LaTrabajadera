package com.example.trabajadera.Compartir;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.os.BundleCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.trabajadera.PasarLista.Paso;
import com.example.trabajadera.R;
import com.example.trabajadera.databinding.DCompartirBinding;
import com.example.trabajadera.databinding.ItemMiembroBinding;
import com.example.trabajadera.datos.Invitacion;
import com.example.trabajadera.datos.Miembro;
import com.example.trabajadera.logica.Fechas;
import com.example.trabajadera.logica.Historial;
import com.example.trabajadera.util.BotonEspera;
import com.example.trabajadera.util.Clics;
import com.example.trabajadera.util.Estado;
import com.example.trabajadera.util.PanelBase;

import java.util.List;
import java.util.TimeZone;
import com.example.trabajadera.Premium.PremiumDialog;
import com.example.trabajadera.logica.PlanGratis;
import com.example.trabajadera.datos.Dependencias;

/** Para que el dueño de un paso cree un código y vea quién más lo usa. */
public class CompartirDialog extends PanelBase {

    public static final String ETIQUETA = "compartirPaso";
    private static final String PASO = "paso";

    private DCompartirBinding v;
    private CompartirViewModel modelo;

    @NonNull
    public static CompartirDialog para(@NonNull Paso paso) {
        Bundle b = new Bundle();
        b.putSerializable(PASO, paso);
        CompartirDialog d = new CompartirDialog();
        d.setArguments(b);
        return d;
    }

    @NonNull
    private Paso paso() {
        Paso p = BundleCompat.getSerializable(requireArguments(), PASO, Paso.class);
        if (p == null) throw new IllegalStateException("Sin paso");
        return p;
    }

    @NonNull
    @Override
    public View onCreateView(@NonNull LayoutInflater inflador, @Nullable ViewGroup padre, @Nullable Bundle estado) {
        v = DCompartirBinding.inflate(inflador, padre, false);
        return v.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estado) {
        super.onViewCreated(vista, estado);
        modelo = new ViewModelProvider(this).get(CompartirViewModel.class);
        modelo.empezar(paso());
        v.titulo.setText(getString(R.string.compartir_titulo, paso().getPaso()));
        Clics.alPulsar(v.botonCrear, this::crearCodigo);
        Clics.alPulsar(v.botonEnviar, this::enviar);
        modelo.creando().observe(getViewLifecycleOwner(), ocupado -> BotonEspera.poner(v.botonCrear, ocupado));
        modelo.invitacion().observe(getViewLifecycleOwner(), this::pintarCodigo);
        modelo.miembros().observe(getViewLifecycleOwner(), this::pintarMiembros);
        modelo.error().observe(getViewLifecycleOwner(), e -> {
            Integer texto = e.consumir();
            if (texto != null) mostrarAviso(getString(texto));
        });
        modelo.quitado().observe(getViewLifecycleOwner(), e -> {
            String nombre = e.consumir();
            if (nombre != null) mostrarAviso(getString(R.string.compartir_quitado, nombre));
        });
    }

    /** Sin Premium, cada paso se comparte con unas pocas personas; las que ya están se quedan. */
    private void crearCodigo() {
        Estado<List<Miembro>> estado = modelo.miembros().getValue();
        int personas = estado == null || estado.datos == null ? 0 : estado.datos.size();
        if (PlanGratis.puedeInvitar(personas, Dependencias.premium())) {
            modelo.crearCodigo();
        } else {
            PremiumDialog.abrir(this, R.string.premium_motivo_equipo);
        }
    }

    private void mostrarAviso(@NonNull String texto) {
        v.aviso.setText(texto);
        v.aviso.setVisibility(View.VISIBLE);
    }

    private void pintarCodigo(@Nullable Invitacion inv) {
        v.tarjetaCodigo.setVisibility(inv == null ? View.GONE : View.VISIBLE);
        v.botonCrear.setVisibility(inv == null ? View.VISIBLE : View.GONE);
        if (inv == null) return;
        v.aviso.setVisibility(View.GONE);
        v.codigo.setText(Invitacion.paraLeer(inv.codigo));
        v.codigo.setContentDescription(deletreado(inv.codigo));
        v.caduca.setText(getString(R.string.compartir_codigo_caduca, caducidad(inv)));
    }

    @NonNull
    private static String caducidad(@NonNull Invitacion inv) {
        return Fechas.larga(Historial.hoy(inv.caduca, TimeZone.getDefault())).toLowerCase(java.util.Locale.ROOT);
    }

    /** Para que el lector de pantalla lo lea letra a letra. */
    @NonNull
    private static String deletreado(@NonNull String codigo) {
        StringBuilder s = new StringBuilder();
        for (char c : codigo.toCharArray()) s.append(c).append(' ');
        return s.toString().trim();
    }

    private void pintarMiembros(@NonNull Estado<List<Miembro>> estado) {
        v.progreso.setVisibility(estado.estaCargando() ? View.VISIBLE : View.GONE);
        v.miembros.removeAllViews();
        if (estado.estaCargando()) {
            v.nadie.setVisibility(View.GONE);
            return;
        }
        if (estado.datos == null) {
            v.nadie.setText(estado.error);
            v.nadie.setVisibility(View.VISIBLE);
            return;
        }
        v.nadie.setText(R.string.compartir_nadie);
        v.nadie.setVisibility(estado.datos.isEmpty() ? View.VISIBLE : View.GONE);
        for (Miembro m : estado.datos) {
            ItemMiembroBinding fila = ItemMiembroBinding.inflate(getLayoutInflater(), v.miembros, true);
            String nombre = m.nombre.isEmpty() ? getString(R.string.sin_nombre) : m.nombre;
            fila.nombre.setText(nombre);
            fila.botonQuitar.setContentDescription(getString(R.string.compartir_quitar_desc, nombre));
            Clics.alPulsar(fila.botonQuitar, () -> modelo.quitar(m));
        }
    }

    private void enviar() {
        Invitacion inv = modelo.invitacion().getValue();
        if (inv == null) return;
        String texto = getString(R.string.compartir_mensaje, inv.nombrePaso, Invitacion.paraLeer(inv.codigo),
                caducidad(inv));
        Intent enviar = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, texto);
        try {
            startActivity(Intent.createChooser(enviar, getString(R.string.compartir_enviar_codigo)));
        } catch (ActivityNotFoundException e) {
            mostrarAviso(getString(R.string.error_general));
        }
    }

    @Override
    public void onDestroyView() {
        v = null;
        super.onDestroyView();
    }
}
