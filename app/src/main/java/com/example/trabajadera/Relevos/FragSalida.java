package com.example.trabajadera.Relevos;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.Avisos.AvisosSalida;
import com.example.trabajadera.Avisos.Recordatorios;
import com.example.trabajadera.R;
import com.example.trabajadera.databinding.FSalidaBinding;
import com.example.trabajadera.datos.Relevos;
import com.example.trabajadera.datos.Tramo;
import com.example.trabajadera.logica.Historial;
import com.example.trabajadera.logica.PlanSalida;
import com.example.trabajadera.util.Bordes;
import com.example.trabajadera.util.Clics;
import com.example.trabajadera.util.Estado;
import com.example.trabajadera.util.FragBase;
import com.example.trabajadera.util.Navegacion;
import com.example.trabajadera.util.PanelEstado;

import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

/**
 * El día de la salida, en la calle: el tramo que toca, el que viene y cuánto falta. La pantalla no
 * se apaga mientras está abierta, y puede avisar unos minutos antes de cada relevo.
 */
public class FragSalida extends FragBase {

    private static final long CADA_MS = 15_000;

    private FSalidaBinding v;
    private SalidaViewModel modelo;
    private PanelEstado panel;
    private ActivityResultLauncher<String> permisoAvisos;
    private final Handler reloj = new Handler(Looper.getMainLooper());
    private final Runnable tic = new Runnable() {
        @Override
        public void run() {
            if (v != null) pintar();
            reloj.postDelayed(this, CADA_MS);
        }
    };
    /** Mientras se pintan los controles, sus cambios no son del usuario. */
    private boolean pintando;

    public FragSalida() {
        super(R.layout.f_salida);
    }

    @NonNull
    public static FragSalida para(@NonNull String idPaso) {
        Bundle b = new Bundle();
        b.putString(SalidaViewModel.ID_PASO, idPaso);
        FragSalida f = new FragSalida();
        f.setArguments(b);
        return f;
    }

    @Override
    public void onCreate(@Nullable Bundle estado) {
        super.onCreate(estado);
        permisoAvisos = registerForActivityResult(new ActivityResultContracts.RequestPermission(), concedido -> {
            if (concedido) ponerAvisos(false);
            else avisar(R.string.salida_sin_permiso);
            if (v != null) pintar();
        });
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estado) {
        super.onViewCreated(vista, estado);
        v = FSalidaBinding.bind(vista);
        modelo = new ViewModelProvider(this).get(SalidaViewModel.class);
        panel = new PanelEstado(v.estado, v.contenido);
        Bordes.margenSuperior(v.barra);
        Bordes.abajo(v.getRoot());
        Dependencias.publicidad().banner(this, v.anuncio);
        vista.setKeepScreenOn(true); // se mira de reojo en plena calle
        v.barra.setNavigationOnClickListener(b -> Navegacion.atras(this));

        Clics.alPulsar(v.botonAnterior, () -> mover(-1));
        Clics.alPulsar(v.botonSiguiente, () -> mover(1));
        Clics.alPulsar(v.botonSeguirHora, () -> {
            modelo.seguirLaHora();
            pintar();
        });
        v.interruptorAvisos.setOnCheckedChangeListener((boton, si) -> {
            if (pintando) return;
            if (si) pedirAvisos();
            else AvisosSalida.quitar(requireContext());
            pintar();
        });
        v.minutos.addOnButtonCheckedListener((grupo, id, marcado) -> {
            if (pintando || !marcado) return;
            if (AvisosSalida.activos(requireContext(), modelo.idPaso, hoy())) ponerAvisos(false);
            pintar();
        });
        Clics.alPulsar(v.botonPermitir, this::pedirExactas);
        modelo.estado().observe(getViewLifecycleOwner(), e -> {
            // Si los relevos han cambiado desde que se pusieron los avisos, se ponen otra vez
            if (e.datos != null && AvisosSalida.activos(requireContext(), modelo.idPaso, hoy())) ponerAvisos(true);
            pintar();
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        // Puede que se acabe de dar permiso para las alarmas exactas en los ajustes
        AvisosSalida.programar(requireContext());
        reloj.post(tic);
    }

    @Override
    public void onStop() {
        reloj.removeCallbacks(tic);
        super.onStop();
    }

    @NonNull
    private static String hoy() {
        return Historial.hoy(System.currentTimeMillis(), TimeZone.getDefault());
    }

    @NonNull
    private static int[] horario(@NonNull Relevos datos) {
        List<String> horas = new ArrayList<>();
        for (Tramo t : datos.tramos) horas.add(t.hora);
        return PlanSalida.horario(horas);
    }

    /** El tramo que se ve: el elegido a mano o el que toca por la hora; -1 si aún no se ha salido. */
    private int actual(@NonNull Relevos datos, @NonNull int[] horario, int ahora) {
        Integer manual = modelo.manual();
        if (manual != null) return Math.min(manual, datos.tramos.size() - 1);
        return PlanSalida.tieneHoras(horario) ? PlanSalida.enCurso(horario, ahora) : 0;
    }

    private void mover(int cuanto) {
        Relevos datos = modelo.estado().getValue().datos;
        if (datos == null || datos.tramos.isEmpty()) return;
        int[] horario = horario(datos);
        int ahora = PlanSalida.minutoDe(System.currentTimeMillis(), hoy(), TimeZone.getDefault());
        modelo.mover(actual(datos, horario, ahora), cuanto, datos.tramos.size());
        pintar();
    }

    // ------------------------------------------------------------------ Pintar

    private void pintar() {
        Estado<Relevos> estado = modelo.estado().getValue();
        Relevos datos = estado.datos;
        if (datos != null) v.barra.setSubtitle(datos.paso.getPaso());
        if (estado.estaCargando()) {
            panel.mostrarEspera();
            return;
        }
        if (datos == null) {
            panel.mostrarMensaje(R.drawable.ic_error, getString(R.string.relevos_error_titulo),
                    getString(estado.error), R.string.reintentar, modelo::cargar);
            return;
        }
        if (datos.tramos.isEmpty()) {
            panel.mostrarMensaje(R.drawable.ic_relevos, getString(R.string.salida_vacia_titulo),
                    getString(R.string.salida_vacia_texto));
            return;
        }
        panel.mostrarContenido();
        consejo("salida", R.string.consejo_salida);
        String dia = hoy();
        int[] horario = horario(datos);
        boolean hayHoras = PlanSalida.tieneHoras(horario);
        int ahora = PlanSalida.minutoDe(System.currentTimeMillis(), dia, TimeZone.getDefault());
        int actual = actual(datos, horario, ahora);
        int total = datos.tramos.size();

        pintarAhora(datos, horario, actual);
        pintarSiguiente(datos, horario, actual + 1, ahora);
        v.botonAnterior.setEnabled(actual > -1);
        v.botonSiguiente.setEnabled(actual < total - 1);
        v.botonSeguirHora.setVisibility(modelo.manual() != null && hayHoras ? View.VISIBLE : View.GONE);
        v.sinHoras.setVisibility(hayHoras ? View.GONE : View.VISIBLE);
        pintarAvisos(dia, hayHoras);
    }

    private void pintarAhora(@NonNull Relevos datos, @NonNull int[] horario, int actual) {
        if (actual < 0) {
            v.etiquetaAhora.setText(R.string.salida_antes);
            v.lugarAhora.setText(R.string.salida_sin_empezar);
            mostrar(v.cuadrillaAhora, null);
            int primera = PlanSalida.SIN_HORA;
            for (int m : horario) if (primera == PlanSalida.SIN_HORA) primera = m;
            mostrar(v.horaAhora, primera == PlanSalida.SIN_HORA ? null
                    : getString(R.string.salida_primera, PlanSalida.hora(primera)));
            mostrar(v.notaAhora, null);
            return;
        }
        Tramo t = datos.tramos.get(actual);
        v.etiquetaAhora.setText(getString(R.string.salida_ahora, actual + 1, datos.tramos.size()));
        v.lugarAhora.setText(t.lugar);
        mostrar(v.cuadrillaAhora, datos.nombreDe(t.idCuadrilla));
        mostrar(v.horaAhora, horario[actual] == PlanSalida.SIN_HORA ? null
                : getString(R.string.salida_desde, PlanSalida.hora(horario[actual])));
        mostrar(v.notaAhora, t.nota.isEmpty() ? null : t.nota);
    }

    private void pintarSiguiente(@NonNull Relevos datos, @NonNull int[] horario, int siguiente, int ahora) {
        if (siguiente >= datos.tramos.size()) {
            v.etiquetaSiguiente.setText(R.string.salida_siguiente_vacia);
            v.lugarSiguiente.setText(R.string.salida_ultimo);
            mostrar(v.cuadrillaSiguiente, null);
            mostrar(v.cuentaAtras, null);
            return;
        }
        Tramo t = datos.tramos.get(siguiente);
        v.etiquetaSiguiente.setText(getString(R.string.salida_siguiente, siguiente + 1));
        v.lugarSiguiente.setText(t.lugar);
        mostrar(v.cuadrillaSiguiente, datos.nombreDe(t.idCuadrilla));
        int cuando = horario[siguiente];
        if (cuando == PlanSalida.SIN_HORA) {
            mostrar(v.cuentaAtras, null);
            return;
        }
        int falta = cuando - ahora;
        String hora = PlanSalida.hora(cuando);
        mostrar(v.cuentaAtras, falta > 0 ? getString(R.string.salida_dentro, hora, PlanSalida.duracion(falta))
                : falta == 0 ? getString(R.string.salida_ya, hora)
                : getString(R.string.salida_tarde, hora, PlanSalida.duracion(falta)));
    }

    private static void mostrar(@NonNull TextView vista, @Nullable CharSequence texto) {
        vista.setText(texto);
        vista.setVisibility(texto == null || texto.length() == 0 ? View.GONE : View.VISIBLE);
    }

    // ------------------------------------------------------------------ Avisos

    private void pintarAvisos(@NonNull String dia, boolean hayHoras) {
        boolean activos = AvisosSalida.activos(requireContext(), modelo.idPaso, dia);
        int antes = AvisosSalida.antes(requireContext());
        pintando = true;
        v.interruptorAvisos.setChecked(activos);
        v.interruptorAvisos.setEnabled(hayHoras || activos);
        v.minutos.check(antes == 2 ? R.id.antes2 : antes == 10 ? R.id.antes10 : R.id.antes5);
        pintando = false;
        v.opcionesAvisos.setVisibility(hayHoras ? View.VISIBLE : View.GONE);
        int quedan = activos ? AvisosSalida.pendientes(requireContext()) : 0;
        v.resumenAvisos.setText(!activos ? getResources().getQuantityString(R.plurals.salida_avisos_apagados, antes, antes)
                : quedan == 0 ? getString(R.string.salida_avisos_terminados)
                : getResources().getQuantityString(R.plurals.salida_avisos_quedan, quedan, quedan, antes));
        v.avisoExactas.setVisibility(activos && quedan > 0 && !AvisosSalida.exactas(requireContext())
                ? View.VISIBLE : View.GONE);
    }

    private int antesElegido() {
        int id = v.minutos.getCheckedButtonId();
        return id == R.id.antes2 ? 2 : id == R.id.antes10 ? 10 : AvisosSalida.ANTES_POR_DEFECTO;
    }

    private void pedirAvisos() {
        if (Recordatorios.puedeAvisar(requireContext())) {
            ponerAvisos(false);
        } else if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            permisoAvisos.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else {
            avisar(R.string.salida_sin_permiso);
        }
    }

    /** @param callado true si es para poner al día unos que ya estaban puestos */
    private void ponerAvisos(boolean callado) {
        Relevos datos = modelo.estado().getValue().datos;
        if (datos == null || v == null) return;
        String dia = hoy();
        int antes = antesElegido();
        int[] horario = horario(datos);
        long ahora = System.currentTimeMillis();
        List<AvisosSalida.Aviso> avisos = new ArrayList<>();
        for (int i = 0; i < datos.tramos.size(); i++) {
            if (horario[i] == PlanSalida.SIN_HORA) continue;
            long relevo = PlanSalida.momento(dia, horario[i], TimeZone.getDefault());
            long cuando = relevo - antes * 60_000L;
            if (cuando <= ahora) continue;
            Tramo t = datos.tramos.get(i);
            String cuadrilla = datos.nombreDe(t.idCuadrilla);
            String hora = PlanSalida.hora(horario[i]);
            String texto = cuadrilla == null ? getString(R.string.salida_aviso_hora, hora)
                    : getString(R.string.salida_aviso_entra, cuadrilla, hora);
            if (!t.nota.isEmpty()) texto = getString(R.string.dos_datos, texto, t.nota);
            avisos.add(new AvisosSalida.Aviso(cuando, relevo, i == 0, t.lugar, texto));
        }
        if (avisos.isEmpty()) {
            AvisosSalida.quitar(requireContext());
            if (!callado) avisar(R.string.salida_sin_relevos_por_delante);
        } else {
            AvisosSalida.poner(requireContext(), modelo.idPaso, dia, antes, avisos);
        }
    }

    private void pedirExactas() {
        if (Build.VERSION.SDK_INT < 31) return;
        try {
            startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:" + requireContext().getPackageName())));
        } catch (ActivityNotFoundException e) {
            avisar(R.string.error_sin_app_ajustes);
        }
    }

    @Override
    public void onDestroyView() {
        reloj.removeCallbacks(tic);
        v = null;
        super.onDestroyView();
    }
}
