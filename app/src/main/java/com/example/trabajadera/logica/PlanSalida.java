package com.example.trabajadera.logica;

import androidx.annotation.NonNull;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Las cuentas del día de la salida. Cada tramo lleva la hora como la escribió el capataz ("19:30",
 * "a las 21.15", "al salir"…); de ahí sale el minuto de cada relevo contado desde la medianoche
 * del día de la salida, que pasada la medianoche sigue contando (las 00:30 son el minuto 1470).
 */
public final class PlanSalida {

    public static final int SIN_HORA = -1;
    private static final int DIA = 24 * 60;
    /** Si el primer tramo con hora es antes de esta, la salida ya va de madrugada. */
    private static final int MADRUGADA = 5 * 60;
    /** Una hora que va más de esto por detrás de la anterior es que ya ha pasado la medianoche. */
    private static final int MEDIO_DIA = 12 * 60;

    /** "19:30", "19.30", "19h30", "19 h 30" */
    private static final Pattern CON_MINUTOS =
            Pattern.compile("(?<!\\d)([01]?\\d|2[0-3])\\s*(?::|\\.|h)\\s*([0-5]\\d)(?!\\d)", Pattern.CASE_INSENSITIVE);
    /** "19h", "19 h", "a las 19 horas" */
    private static final Pattern EN_PUNTO =
            Pattern.compile("(?<!\\d)([01]?\\d|2[0-3])\\s*h(?:oras?)?(?![\\p{L}\\d])", Pattern.CASE_INSENSITIVE);

    private PlanSalida() {}

    /** Minutos desde la medianoche, o {@link #SIN_HORA} si no lleva una hora reconocible. */
    public static int minutos(@NonNull String texto) {
        Matcher m = CON_MINUTOS.matcher(texto);
        if (m.find()) return Integer.parseInt(m.group(1)) * 60 + Integer.parseInt(m.group(2));
        m = EN_PUNTO.matcher(texto);
        if (m.find()) return Integer.parseInt(m.group(1)) * 60;
        return SIN_HORA;
    }

    /**
     * El minuto de cada tramo contado desde la medianoche del día de la salida, o {@link #SIN_HORA}.
     * Una hora muy por detrás de la anterior es del día siguiente; una un poco por detrás es un
     * despiste al escribirla y se queda en su día.
     */
    @NonNull
    public static int[] horario(@NonNull List<String> horas) {
        int[] horario = new int[horas.size()];
        int anterior = SIN_HORA;
        for (int i = 0; i < horas.size(); i++) {
            int m = minutos(horas.get(i));
            if (m != SIN_HORA) {
                if (anterior == SIN_HORA) {
                    if (m < MADRUGADA) m += DIA;
                } else {
                    m += (anterior / DIA) * DIA;
                    if (anterior - m > MEDIO_DIA) m += DIA;
                }
                anterior = m;
            }
            horario[i] = m;
        }
        return horario;
    }

    /** true si al menos un tramo tiene hora. */
    public static boolean tieneHoras(@NonNull int[] horario) {
        for (int m : horario) if (m != SIN_HORA) return true;
        return false;
    }

    /** El tramo que toca a esa hora: el último que ya ha empezado. -1 si todavía no ha empezado ninguno. */
    public static int enCurso(@NonNull int[] horario, int ahora) {
        int actual = -1;
        for (int i = 0; i < horario.length; i++) {
            if (horario[i] != SIN_HORA && horario[i] <= ahora) actual = i;
        }
        return actual;
    }

    /** El minuto, contado desde la medianoche de ese día, en que cae ese momento. */
    public static int minutoDe(long momento, @NonNull String dia, @NonNull TimeZone zona) {
        Calendar c = calendario(zona);
        c.setTimeInMillis(momento);
        int dias = Fechas.diasEntre(dia, Fechas.de(momento, zona));
        return dias * DIA + c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
    }

    /** El momento de ese minuto contado desde la medianoche de ese día. Respeta los cambios de hora. */
    public static long momento(@NonNull String dia, int minuto, @NonNull TimeZone zona) {
        Calendar c = calendario(zona);
        c.clear();
        c.set(Integer.parseInt(dia.substring(0, 4)), Integer.parseInt(dia.substring(5, 7)) - 1,
                Integer.parseInt(dia.substring(8, 10)));
        int dias = minuto >= 0 ? minuto / DIA : -((-minuto + DIA - 1) / DIA);
        c.add(Calendar.DAY_OF_MONTH, dias);
        int resto = minuto - dias * DIA;
        c.set(Calendar.HOUR_OF_DAY, resto / 60);
        c.set(Calendar.MINUTE, resto % 60);
        return c.getTimeInMillis();
    }

    /** "20:15", también pasada la medianoche. */
    @NonNull
    public static String hora(int minuto) {
        int resto = ((minuto % DIA) + DIA) % DIA;
        return String.format(Locale.ROOT, "%02d:%02d", resto / 60, resto % 60);
    }

    /** "5 min", "1 h 05 min", "2 h": lo que falta o lo que ha pasado, sin signo. */
    @NonNull
    public static String duracion(int minutos) {
        int m = Math.abs(minutos);
        if (m < 60) return m + " min";
        return m % 60 == 0 ? m / 60 + " h" : String.format(Locale.ROOT, "%d h %02d min", m / 60, m % 60);
    }

    private static Calendar calendario(@NonNull TimeZone zona) {
        return new GregorianCalendar(zona, Locale.ROOT);
    }
}
