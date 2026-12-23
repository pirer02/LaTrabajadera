package com.example.trabajadera;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.trabajadera.Avisos.Recordatorios;
import com.example.trabajadera.Inicio_Seguridad.Bloqueo;
import com.example.trabajadera.Inicio_Seguridad.Identificacion;
import com.example.trabajadera.databinding.FAjustesBinding;
import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.datos.TipoPropietario;
import com.example.trabajadera.datos.Usuario;
import com.example.trabajadera.logica.Recordatorio;
import com.example.trabajadera.util.Bordes;
import com.example.trabajadera.util.Clics;
import com.example.trabajadera.util.ConfirmacionDialog;
import com.example.trabajadera.util.FragBase;
import com.example.trabajadera.util.Navegacion;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import com.example.trabajadera.Premium.PremiumDialog;

public class FragAjustes extends FragBase {

    private static final String SALIR = "cerrarSesion";
    private static final String ELIMINAR = "eliminarCuenta";

    private AjustesViewModel modelo;
    private Identificacion identificacion;
    private ActivityResultLauncher<String> permisoAvisos;
    @Nullable private FAjustesBinding enPantalla;
    private boolean pintando;

    public FragAjustes() {
        super(R.layout.f_ajustes);
    }

    @Override
    public void onCreate(@Nullable Bundle estado) {
        super.onCreate(estado);
        modelo = new ViewModelProvider(this).get(AjustesViewModel.class);
        identificacion = new Identificacion(this, new Identificacion.Destino() {
            @Override public void token(@NonNull TipoPropietario con, @NonNull String token) { modelo.unir(con, token); }
            @Override public void sinToken(int mensaje) { modelo.sinToken(mensaje, false); }
        });
        permisoAvisos = registerForActivityResult(new ActivityResultContracts.RequestPermission(), concedido -> {
            if (concedido) {
                Recordatorios.guardar(requireContext(), true, Recordatorios.actual(requireContext()));
            } else {
                sinPermisoParaAvisar();
            }
            if (enPantalla != null) pintarTelefono(enPantalla);
        });
    }

    private void prepararPremium(@NonNull FAjustesBinding v) {
        Dependencias.tienda().premium().observe(getViewLifecycleOwner(), p -> {
            boolean si = Boolean.TRUE.equals(p);
            v.textoPremium.setText(si ? R.string.ajustes_premium_si : R.string.ajustes_premium_no);
            v.botonPremium.setText(si ? R.string.premium_gestionar : R.string.premium_hazte);
        });
        Clics.alPulsar(v.botonPremium, () -> {
            if (Dependencias.premium()) Dependencias.tienda().gestionar(requireActivity());
            else PremiumDialog.abrir(this, 0);
        });
        boolean privacidad = Dependencias.publicidad().hayOpcionesDePrivacidad();
        v.filaPrivacidadAnuncios.setVisibility(privacidad ? View.VISIBLE : View.GONE);
        v.divisorPrivacidad.setVisibility(privacidad ? View.VISIBLE : View.GONE);
        Clics.alPulsar(v.filaPrivacidadAnuncios,
                () -> Dependencias.publicidad().opcionesDePrivacidad(requireActivity()));
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estado) {
        super.onViewCreated(vista, estado);
        FAjustesBinding v = FAjustesBinding.bind(vista);
        Bordes.margenSuperior(v.barra);
        Bordes.abajo(v.getRoot());
        Dependencias.publicidad().banner(this, v.anuncio);
        prepararPremium(v);
        v.barra.setNavigationOnClickListener(b -> Navegacion.atras(this));
        pintarCuenta(v);
        enPantalla = v;
        prepararTelefono(v);
        v.version.setText(getString(R.string.version, BuildConfig.VERSION_NAME));

        v.botonUnirGoogle.setOnClickListener(b -> unir(TipoPropietario.GOOGLE));
        Clics.alPulsar(v.filaSalir, modelo::pedirSalir);
        Clics.alPulsar(v.filaEliminar, () ->
                new EliminarCuentaDialog().show(getChildFragmentManager(), ELIMINAR));

        getChildFragmentManager().setFragmentResultListener(SALIR, getViewLifecycleOwner(),
                (clave, b) -> modelo.salir());
        modelo.ocupado().observe(getViewLifecycleOwner(), ocupado -> {
            v.progreso.setVisibility(ocupado ? View.VISIBLE : View.INVISIBLE);
            v.filaSalir.setEnabled(!ocupado);
            v.filaEliminar.setEnabled(!ocupado);
            v.botonUnirGoogle.setEnabled(!ocupado);
        });
        modelo.aviso().observe(getViewLifecycleOwner(), evento -> {
            Integer texto = evento.consumir();
            if (texto == null) return;
            pintarCuenta(v);
            Snackbar.make(vista, texto, Snackbar.LENGTH_LONG).setTextMaxLines(5).show();
        });
        modelo.confirmarSalida().observe(getViewLifecycleOwner(), evento -> {
            Boolean sinSubir = evento.consumir();
            if (sinSubir == null) return;
            Usuario usuario = Dependencias.sesion().usuario();
            if (sinSubir) {
                ConfirmacionDialog.advertir(getChildFragmentManager(), SALIR, R.string.cerrar_sesion_titulo,
                        getString(R.string.cerrar_sesion_pendiente), R.string.cerrar_igualmente, null);
            } else if (usuario != null && usuario.soloContrasenia()) {
                ConfirmacionDialog.advertir(getChildFragmentManager(), SALIR, R.string.cerrar_sesion_titulo,
                        getString(R.string.cerrar_sesion_sin_acceso), R.string.cerrar_igualmente_sesion, null);
            } else {
                ConfirmacionDialog.preguntar(getChildFragmentManager(), SALIR, R.string.cerrar_sesion_titulo,
                        getString(R.string.cerrar_sesion_texto), R.string.cerrar_sesion);
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        if (enPantalla != null) pintarTelefono(enPantalla); // puede volver de los ajustes del teléfono
    }

    @Override
    public void onDestroyView() {
        enPantalla = null;
        super.onDestroyView();
    }

    // ------------------------------------------------------------ En este teléfono

    private void prepararTelefono(@NonNull FAjustesBinding v) {
        String[] cortos = getResources().getStringArray(R.array.dias_cortos);
        String[] nombres = getResources().getStringArray(R.array.dias_nombre);
        for (int i = 0; i < Recordatorio.SEMANA.length; i++) {
            MaterialButton dia = (MaterialButton) getLayoutInflater().inflate(R.layout.item_dia, v.diasRecordatorio, false);
            dia.setId(View.generateViewId());
            dia.setTag(Recordatorio.SEMANA[i]);
            dia.setText(cortos[i]);
            dia.setContentDescription(nombres[i]);
            v.diasRecordatorio.addView(dia);
        }
        v.diasRecordatorio.addOnButtonCheckedListener((grupo, id, marcado) -> {
            if (!pintando) guardarRecordatorio(v, null, -1);
        });
        v.interruptorRecordatorio.setOnCheckedChangeListener((boton, activo) -> {
            if (pintando) return;
            if (activo && !Recordatorios.puedeAvisar(requireContext())) {
                if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(requireContext(),
                        Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    permisoAvisos.launch(Manifest.permission.POST_NOTIFICATIONS);
                } else {
                    sinPermisoParaAvisar();
                }
                pintarTelefono(v);
                return;
            }
            Recordatorios.guardar(requireContext(), activo, Recordatorios.actual(requireContext()));
            pintarTelefono(v);
        });
        Clics.alPulsar(v.botonHora, () -> {
            Recordatorio r = Recordatorios.actual(requireContext());
            MaterialTimePicker reloj = new MaterialTimePicker.Builder()
                    .setTimeFormat(TimeFormat.CLOCK_24H)
                    .setHour(r.hora)
                    .setMinute(r.minuto)
                    .setTitleText(R.string.recordatorio_hora)
                    .build();
            reloj.addOnPositiveButtonClickListener(b -> {
                if (enPantalla != null) guardarRecordatorio(enPantalla, reloj.getHour(), reloj.getMinute());
            });
            reloj.show(getChildFragmentManager(), "hora");
        });
        v.interruptorBloqueo.setOnCheckedChangeListener((boton, activo) -> {
            if (pintando) return;
            Bloqueo.activar(requireContext(), activo);
            pintarTelefono(v);
        });
        pintarTelefono(v);
    }

    private void guardarRecordatorio(@NonNull FAjustesBinding v, @Nullable Integer hora, int minuto) {
        Recordatorio antes = Recordatorios.actual(requireContext());
        Set<Integer> dias = new TreeSet<>();
        for (int i = 0; i < v.diasRecordatorio.getChildCount(); i++) {
            MaterialButton dia = (MaterialButton) v.diasRecordatorio.getChildAt(i);
            if (dia.isChecked()) dias.add((Integer) dia.getTag());
        }
        Recordatorios.guardar(requireContext(), Recordatorios.activo(requireContext()), new Recordatorio(dias,
                hora == null ? antes.hora : hora, hora == null ? antes.minuto : minuto));
        pintarTelefono(v);
    }

    private void pintarTelefono(@NonNull FAjustesBinding v) {
        pintando = true;
        Context c = requireContext();
        boolean avisa = Recordatorios.activo(c) && Recordatorios.puedeAvisar(c);
        Recordatorio r = Recordatorios.actual(c);
        v.interruptorRecordatorio.setChecked(avisa);
        v.opcionesRecordatorio.setVisibility(avisa ? View.VISIBLE : View.GONE);
        for (int i = 0; i < v.diasRecordatorio.getChildCount(); i++) {
            MaterialButton dia = (MaterialButton) v.diasRecordatorio.getChildAt(i);
            dia.setChecked(r.dias.contains((Integer) dia.getTag()));
        }
        String hora = String.format(Locale.ROOT, "%02d:%02d", r.hora, r.minuto);
        v.botonHora.setText(hora);
        v.botonHora.setContentDescription(getString(R.string.recordatorio_hora) + ", " + hora);
        v.resumenRecordatorio.setText(r.dias.isEmpty() ? getString(R.string.recordatorio_sin_dias)
                : getString(R.string.recordatorio_resumen, dias(r), hora));

        boolean disponible = Bloqueo.disponible(c);
        v.interruptorBloqueo.setEnabled(disponible);
        v.interruptorBloqueo.setChecked(disponible && Bloqueo.activo(c));
        v.textoBloqueo.setText(disponible ? R.string.bloqueo_explicacion : R.string.bloqueo_no_disponible);
        pintando = false;
    }

    /** "los martes y los sábados" */
    @NonNull
    private String dias(@NonNull Recordatorio r) {
        if (r.dias.size() == Recordatorio.SEMANA.length) return getString(R.string.recordatorio_todos);
        String[] plurales = getResources().getStringArray(R.array.dias_plural);
        List<String> elegidos = new ArrayList<>();
        for (int i = 0; i < Recordatorio.SEMANA.length; i++) {
            if (r.dias.contains(Recordatorio.SEMANA[i])) elegidos.add(plurales[i]);
        }
        if (elegidos.size() == 1) return elegidos.get(0);
        String ultimo = elegidos.remove(elegidos.size() - 1);
        return getString(R.string.recordatorio_y, TextUtils.join(", ", elegidos), ultimo);
    }

    private void sinPermisoParaAvisar() {
        if (getView() == null) return;
        Snackbar.make(getView(), R.string.recordatorio_sin_permiso, Snackbar.LENGTH_LONG)
                .setTextMaxLines(4)
                .setAction(R.string.abrir_ajustes_telefono, b -> abrirAjustesDeAvisos())
                .show();
    }

    private void abrirAjustesDeAvisos() {
        Context c = requireContext();
        Intent ajustes = Build.VERSION.SDK_INT >= 26
                ? new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, c.getPackageName())
                : new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", c.getPackageName(), null));
        try {
            startActivity(ajustes);
        } catch (ActivityNotFoundException e) {
            // Sin pantalla de ajustes: el aviso ya ha dicho qué hacer
        }
    }

    private void unir(@NonNull TipoPropietario con) {
        if (modelo.empezar()) identificacion.pedir(con);
    }

    private void pintarCuenta(@NonNull FAjustesBinding v) {
        Usuario usuario = Dependencias.sesion().usuario();
        if (usuario == null) return;
        v.inicial.setText(usuario.nombre.isEmpty() ? ""
                : usuario.nombre.substring(0, 1).toUpperCase(Locale.ROOT));
        v.nombre.setText(usuario.nombre);
        v.correo.setText(usuario.correo);
        v.correo.setVisibility(usuario.correo.isEmpty() ? View.GONE : View.VISIBLE);
        v.acceso.setText(acceso(usuario.accesos));
        v.tarjetaUnir.setVisibility(usuario.soloContrasenia() ? View.VISIBLE : View.GONE);
    }

    @StringRes
    private static int acceso(@NonNull Set<TipoPropietario> accesos) {
        if (accesos.contains(TipoPropietario.GOOGLE)) return R.string.acceso_google;
        return accesos.contains(TipoPropietario.BASIC) ? R.string.acceso_correo : R.string.acceso_sin_google;
    }
}
