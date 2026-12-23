package com.example.trabajadera.logica;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.trabajadera.PasarLista.Paso;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Hasta dónde llega la app sin Premium. Solo se limita crear más: lo que ya existe sigue
 * funcionando aunque se deje de pagar.
 */
public final class PlanGratis {

    /** Un misterio y un palio, lo de una hermandad normal. */
    public static final int PASOS = 2;
    /** Personas con las que se comparte cada paso, además del dueño. */
    public static final int EQUIPO = 2;

    private static final Pattern PERIODO = Pattern.compile("P(\\d+)([DWMY])");

    private PlanGratis() {}

    /** Los compartidos por otro y el paso de ejemplo no cuentan. */
    public static int pasosPropios(@NonNull List<Paso> pasos) {
        int n = 0;
        for (Paso p : pasos) if (!p.esCompartido() && !Ejemplo.NOMBRE.equals(p.getPaso())) n++;
        return n;
    }

    public static boolean puedeCrearPaso(@NonNull List<Paso> pasos, boolean premium) {
        return premium || pasosPropios(pasos) < PASOS;
    }

    public static boolean puedeInvitar(int personas, boolean premium) {
        return premium || personas < EQUIPO;
    }

    /** "P14D", "P2W", "P1M"… en días, como los da Google Play; 0 si no se entiende. */
    public static int dias(@Nullable String periodo) {
        if (periodo == null) return 0;
        Matcher m = PERIODO.matcher(periodo.toUpperCase(Locale.ROOT));
        if (!m.matches()) return 0;
        int n = Integer.parseInt(m.group(1));
        switch (m.group(2)) {
            case "W": return 7 * n;
            case "M": return 30 * n;
            case "Y": return 365 * n;
            default: return n;
        }
    }

    /** Lo que se ahorra con el anual frente a doce meses, en tanto por ciento redondeado hacia abajo. */
    public static int ahorro(long anualMicros, long mensualMicros) {
        if (anualMicros <= 0 || mensualMicros <= 0) return 0;
        long doceMeses = 12 * mensualMicros;
        if (anualMicros >= doceMeses) return 0;
        return (int) ((doceMeses - anualMicros) * 100 / doceMeses);
    }
}
