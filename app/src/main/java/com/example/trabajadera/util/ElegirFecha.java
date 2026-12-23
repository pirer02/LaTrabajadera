package com.example.trabajadera.util;

import androidx.annotation.NonNull;
import androidx.core.util.Consumer;
import androidx.fragment.app.FragmentManager;

import com.example.trabajadera.R;
import com.example.trabajadera.logica.Fechas;
import com.example.trabajadera.logica.Historial;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.DateValidatorPointForward;
import com.google.android.material.datepicker.MaterialDatePicker;

import java.util.TimeZone;

/** Calendario para elegir el día de un ensayo: uno que ya ha pasado o, para citar, uno que está por llegar. */
public final class ElegirFecha {

    private static final String ETIQUETA = "elegirFecha";
    private static final String ETIQUETA_FUTURA = "elegirFechaFutura";

    private final FragmentManager fm;
    private final Consumer<String> alElegir;
    private final boolean futura;
    private final String etiqueta;

    /** Hay que crearlo con la vista: si se gira el teléfono, vuelve a escuchar al calendario abierto. */
    public ElegirFecha(@NonNull FragmentManager fm, @NonNull Consumer<String> alElegir) {
        this(fm, false, alElegir);
    }

    /** @param futura true para elegir de hoy en adelante; false, de hoy hacia atrás */
    public ElegirFecha(@NonNull FragmentManager fm, boolean futura, @NonNull Consumer<String> alElegir) {
        this.fm = fm;
        this.alElegir = alElegir;
        this.futura = futura;
        etiqueta = futura ? ETIQUETA_FUTURA : ETIQUETA;
        MaterialDatePicker<?> abierto = (MaterialDatePicker<?>) fm.findFragmentByTag(etiqueta);
        if (abierto != null) escuchar(abierto);
    }

    public void abrir(@NonNull String marcada) {
        if (fm.isStateSaved() || fm.findFragmentByTag(etiqueta) != null) return;
        // El calendario marca cada día con su medianoche en UTC: hoy vale en los dos sentidos
        long hoy = Fechas.aUtc(Historial.hoy(System.currentTimeMillis(), TimeZone.getDefault()));
        CalendarConstraints.Builder limites = new CalendarConstraints.Builder().setValidator(futura
                ? DateValidatorPointForward.from(hoy) : DateValidatorPointBackward.now());
        if (futura) limites.setStart(hoy); // los meses pasados no hacen falta
        MaterialDatePicker<Long> calendario = MaterialDatePicker.Builder.datePicker()
                .setTitleText(futura ? R.string.citacion_elegir_dia : R.string.ensayo_elegir_fecha)
                .setSelection(Fechas.aUtc(marcada))
                .setCalendarConstraints(limites.build())
                .build();
        escuchar(calendario);
        calendario.show(fm, etiqueta);
    }

    private void escuchar(@NonNull MaterialDatePicker<?> calendario) {
        calendario.clearOnPositiveButtonClickListeners();
        calendario.addOnPositiveButtonClickListener(dia -> alElegir.accept(Fechas.deUtc((Long) dia)));
    }
}
