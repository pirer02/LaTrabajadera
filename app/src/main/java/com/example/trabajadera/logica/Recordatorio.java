package com.example.trabajadera.logica;

import androidx.annotation.NonNull;

import java.util.Calendar;
import java.util.Collections;
import java.util.Set;
import java.util.TimeZone;
import java.util.TreeSet;

/**
 * Cuándo toca el próximo aviso de ensayo: los días elegidos de la semana, a una hora.
 * Los días usan la numeración de {@link Calendar} (domingo = 1 … sábado = 7).
 */
public final class Recordatorio {

    /** Lunes primero, como en un calendario español. */
    public static final int[] SEMANA = {Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY,
            Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY};

    @NonNull public final Set<Integer> dias;
    public final int hora;
    public final int minuto;

    public Recordatorio(@NonNull Set<Integer> dias, int hora, int minuto) {
        TreeSet<Integer> validos = new TreeSet<>();
        for (int d : dias) if (d >= Calendar.SUNDAY && d <= Calendar.SATURDAY) validos.add(d);
        this.dias = Collections.unmodifiableSet(validos);
        this.hora = Math.max(0, Math.min(23, hora));
        this.minuto = Math.max(0, Math.min(59, minuto));
    }

    /** El primer momento de aviso estrictamente después de ahora, o -1 si no hay ningún día elegido. */
    public long siguiente(long ahora, @NonNull TimeZone zona) {
        if (dias.isEmpty()) return -1;
        Calendar c = Calendar.getInstance(zona);
        c.setTimeInMillis(ahora);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        for (int i = 0; i <= 7; i++) {
            Calendar dia = (Calendar) c.clone();
            dia.add(Calendar.DAY_OF_MONTH, i);
            // Se fija la hora después de cambiar de día para que los cambios de hora no la muevan
            dia.set(Calendar.HOUR_OF_DAY, hora);
            dia.set(Calendar.MINUTE, minuto);
            if (dias.contains(dia.get(Calendar.DAY_OF_WEEK)) && dia.getTimeInMillis() > ahora) {
                return dia.getTimeInMillis();
            }
        }
        return -1;
    }

    /**
     * Cuándo pedir el aviso para un ensayo: Android puede retrasar hasta una hora los avisos que no son
     * exactos, así que se pide una hora antes y llega en esa hora, nunca después del ensayo.
     * Si ya ha empezado esa hora, cuanto antes.
     */
    public static long avisoPara(long ensayo, long ahora) {
        return Math.max(ensayo - MARGEN_MS, ahora + 1000);
    }

    public static final long MARGEN_MS = 60 * 60 * 1000L;

    /** "1,7" para guardarlo en las preferencias. */
    @NonNull
    public String diasComoTexto() {
        StringBuilder s = new StringBuilder();
        for (int d : dias) s.append(s.length() == 0 ? "" : ",").append(d);
        return s.toString();
    }

    @NonNull
    public static Set<Integer> diasDe(@NonNull String texto) {
        Set<Integer> dias = new TreeSet<>();
        for (String parte : texto.split(",")) {
            try {
                dias.add(Integer.parseInt(parte.trim()));
            } catch (NumberFormatException ignorado) {
                // un valor estropeado se ignora
            }
        }
        return dias;
    }
}
