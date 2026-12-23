package com.example.trabajadera.logica;

import androidx.annotation.NonNull;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.TimeZone;
import java.util.regex.Pattern;

/**
 * Días escritos "2026-12-13": al ordenarlos como texto quedan en orden. Los nombres de días y meses
 * van aquí, y no los del sistema, para que salgan igual en todos los teléfonos.
 */
public final class Fechas {

    private static final String[] DIAS = {
            "Domingo", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado"};
    private static final String[] MESES = {
            "enero", "febrero", "marzo", "abril", "mayo", "junio",
            "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre"};
    private static final Pattern DIA = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");
    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");
    private static final long DIA_MS = 24 * 60 * 60 * 1000L;

    private Fechas() {}

    @NonNull
    public static String de(long momento, @NonNull TimeZone zona) {
        Calendar c = calendario(momento, zona);
        return String.format(Locale.ROOT, "%04d-%02d-%02d",
                c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
    }

    public static boolean esDia(@NonNull String texto) {
        return DIA.matcher(texto).matches();
    }

    /** Medianoche en UTC, que es como entiende los días el calendario de Material. */
    public static long aUtc(@NonNull String dia) {
        Calendar c = calendario(0, UTC);
        c.set(Integer.parseInt(dia.substring(0, 4)), Integer.parseInt(dia.substring(5, 7)) - 1,
                Integer.parseInt(dia.substring(8)));
        return c.getTimeInMillis();
    }

    @NonNull
    public static String deUtc(long medianoche) {
        return de(medianoche, UTC);
    }

    public static int diasEntre(@NonNull String antes, @NonNull String despues) {
        return (int) ((aUtc(despues) - aUtc(antes)) / DIA_MS);
    }

    /** "13" */
    @NonNull
    public static String numero(@NonNull String dia) {
        return String.valueOf(Integer.parseInt(dia.substring(8)));
    }

    /** "Domingo" */
    @NonNull
    public static String diaSemana(@NonNull String dia) {
        return DIAS[calendario(aUtc(dia), UTC).get(Calendar.DAY_OF_WEEK) - 1];
    }

    /** "Domingo 13 de diciembre" */
    @NonNull
    public static String larga(@NonNull String dia) {
        return diaSemana(dia) + " " + numero(dia) + " de " + nombreMes(dia);
    }

    /** "13 dic" */
    @NonNull
    public static String corta(@NonNull String dia) {
        return numero(dia) + " " + nombreMes(dia).substring(0, 3);
    }

    /** "Diciembre de 2026" */
    @NonNull
    public static String mes(@NonNull String dia) {
        String mes = nombreMes(dia);
        return mes.substring(0, 1).toUpperCase(Locale.ROOT) + mes.substring(1) + " de " + dia.substring(0, 4);
    }

    @NonNull
    private static String nombreMes(@NonNull String dia) {
        return MESES[calendario(aUtc(dia), UTC).get(Calendar.MONTH)];
    }

    /** Siempre el gregoriano: en algunos países el del sistema cuenta los años de otra forma. */
    private static Calendar calendario(long momento, TimeZone zona) {
        Calendar c = new GregorianCalendar(zona, Locale.ROOT);
        c.setTimeInMillis(momento);
        return c;
    }
}
