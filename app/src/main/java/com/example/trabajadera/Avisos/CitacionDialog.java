package com.example.trabajadera.Avisos;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.trabajadera.PasarLista.Paso;
import com.example.trabajadera.R;
import com.example.trabajadera.databinding.DCitacionBinding;
import com.example.trabajadera.logica.Citacion;
import com.example.trabajadera.logica.Fechas;
import com.example.trabajadera.logica.Historial;
import com.example.trabajadera.logica.Recordatorio;
import com.example.trabajadera.util.Campos;
import com.example.trabajadera.util.Clics;
import com.example.trabajadera.util.ElegirFecha;
import com.example.trabajadera.util.PanelBase;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * Prepara la citación de un ensayo: día, hora, lugar y una nota, y la manda al grupo de la cuadrilla
 * con la app que elija el capataz. El lugar y la hora se recuerdan para la próxima vez.
 */
public class CitacionDialog extends PanelBase {

    public static final String ETIQUETA = "citacion";
    private static final String PREFERENCIAS = "citaciones";
    private static final String ID = "id";
    private static final String PASO = "paso";
    private static final String HERMANDAD = "hermandad";
    private static final String FECHA = "fecha";
    private static final String HORA = "hora";
    private static final String MINUTO = "minuto";
    private static final String RELOJ = "reloj";
    private static final int HORA_POR_DEFECTO = 21;

    private DCitacionBinding v;
    private ElegirFecha elegirFecha;
    private String fecha;
    private int hora;
    private int minuto;

    @NonNull
    public static CitacionDialog para(@NonNull Paso paso) {
        Bundle b = new Bundle();
        b.putString(ID, paso.getId());
        b.putString(PASO, paso.getPaso());
        b.putString(HERMANDAD, paso.getHermandadYCiudad());
        CitacionDialog d = new CitacionDialog();
        d.setArguments(b);
        return d;
    }

    /** Al cerrar sesión: los lugares de ensayo son de quien usaba el teléfono. */
    public static void olvidar(@NonNull Context c) {
        prefs(c).edit().clear().apply();
    }

    @NonNull
    @Override
    public View onCreateView(@NonNull LayoutInflater inflador, @Nullable ViewGroup padre, @Nullable Bundle estado) {
        v = DCitacionBinding.inflate(inflador, padre, false);
        return v.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estado) {
        String id = requireArguments().getString(ID, "");
        if (estado != null) {
            fecha = estado.getString(FECHA);
            hora = estado.getInt(HORA);
            minuto = estado.getInt(MINUTO);
        } else {
            ponerPorDefecto(id);
            v.lugar.setText(prefs(requireContext()).getString(id + "/lugar", ""));
        }
        v.subtitulo.setText(requireArguments().getString(PASO, ""));
        elegirFecha = new ElegirFecha(getChildFragmentManager(), true, dia -> {
            fecha = dia;
            pintar();
        });
        MaterialTimePicker abierto = (MaterialTimePicker) getChildFragmentManager().findFragmentByTag(RELOJ);
        if (abierto != null) escuchar(abierto);
        Clics.alPulsar(v.botonDia, () -> elegirFecha.abrir(fecha));
        Clics.alPulsar(v.botonHora, this::elegirHora);
        Campos.alCambiar(v.campoLugar, texto -> pintar());
        Campos.alCambiar(v.campoNota, texto -> pintar());
        Clics.alPulsar(v.botonEnviar, this::enviar);
        pintar();
    }

    /** El próximo ensayo del recordatorio, si está puesto; si no, hoy a la hora de la última vez. */
    private void ponerPorDefecto(@NonNull String id) {
        long ahora = System.currentTimeMillis();
        SharedPreferences p = prefs(requireContext());
        if (Recordatorios.activo(requireContext())) {
            Recordatorio r = Recordatorios.actual(requireContext());
            long siguiente = r.siguiente(ahora, TimeZone.getDefault());
            if (siguiente > 0) {
                fecha = Fechas.de(siguiente, TimeZone.getDefault());
                hora = r.hora;
                minuto = r.minuto;
                return;
            }
        }
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ahora);
        hora = p.getInt(id + "/hora", HORA_POR_DEFECTO);
        minuto = p.getInt(id + "/minuto", 0);
        // Si a esa hora ya ha pasado, lo normal es citar para mañana
        boolean pasada = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE) >= hora * 60 + minuto;
        fecha = pasada ? Fechas.de(ahora + 24 * 60 * 60 * 1000L, TimeZone.getDefault())
                : Historial.hoy(ahora, TimeZone.getDefault());
    }

    @NonNull
    private Citacion citacion() {
        return new Citacion(fecha, hora, minuto, Campos.texto(v.campoLugar), Campos.texto(v.campoNota));
    }

    private void pintar() {
        Citacion c = citacion();
        // Larga no cabe junto a la hora en un teléfono estrecho; el mensaje sí la lleva entera
        v.botonDia.setText(getString(R.string.citacion_dia, Fechas.diaSemana(c.fecha), Fechas.corta(c.fecha)));
        v.botonDia.setContentDescription(Fechas.larga(c.fecha));
        v.botonHora.setText(c.horaComoTexto());
        v.vistaPrevia.setText(texto(c));
    }

    @NonNull
    private String texto(@NonNull Citacion c) {
        return c.texto(requireArguments().getString(PASO, ""), requireArguments().getString(HERMANDAD, ""));
    }

    private void elegirHora() {
        if (getChildFragmentManager().isStateSaved() || getChildFragmentManager().findFragmentByTag(RELOJ) != null) return;
        MaterialTimePicker reloj = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(hora)
                .setMinute(minuto)
                .setTitleText(R.string.citacion_hora)
                .build();
        escuchar(reloj);
        reloj.show(getChildFragmentManager(), RELOJ);
    }

    private void escuchar(@NonNull MaterialTimePicker reloj) {
        reloj.clearOnPositiveButtonClickListeners();
        reloj.addOnPositiveButtonClickListener(b -> {
            hora = reloj.getHour();
            minuto = reloj.getMinute();
            if (v != null) pintar();
        });
    }

    private void enviar() {
        Citacion c = citacion();
        String id = requireArguments().getString(ID, "");
        prefs(requireContext()).edit()
                .putString(id + "/lugar", c.lugar)
                .putInt(id + "/hora", c.hora)
                .putInt(id + "/minuto", c.minuto)
                .apply();
        Intent enviar = new Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, texto(c));
        startActivity(Intent.createChooser(enviar, getString(R.string.citacion_enviar)));
        dismiss();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putString(FECHA, fecha);
        estado.putInt(HORA, hora);
        estado.putInt(MINUTO, minuto);
    }

    @Override
    public void onDestroyView() {
        v = null;
        super.onDestroyView();
    }

    @NonNull
    private static SharedPreferences prefs(@NonNull Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE);
    }
}
