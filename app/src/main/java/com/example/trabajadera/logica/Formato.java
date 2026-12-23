package com.example.trabajadera.logica;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.regex.Pattern;

/** Números siempre a la española (coma decimal), tenga el teléfono el idioma que tenga. */
public final class Formato {

    public static final Locale ESPANOL = new Locale("es", "ES");
    private static final Pattern NUMERO = Pattern.compile("\\d{1,4}([.,]\\d{0,3})?|[.,]\\d{1,3}");

    private Formato() {}

    /** 175 → "175" · 1.5 → "1,5" · 0.25 → "0,25" */
    @NonNull
    public static String numero(double valor) {
        return new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(ESPANOL))
                .format(redondear(valor));
    }

    @NonNull
    public static String cm(double valor) {
        return numero(valor) + " cm";
    }

    /** Sin decimales y con el espacio que pide el español, que además no se parte al final de la línea. */
    @NonNull
    public static String porcentaje(int parte, int total) {
        return Math.round(100f * parte / total) + "\u00a0%";
    }

    /** Lee un número escrito con coma o con punto. Devuelve null si no lo es. */
    @Nullable
    public static Double leer(@Nullable CharSequence texto) {
        if (texto == null) return null;
        String limpio = texto.toString().trim();
        if (!NUMERO.matcher(limpio).matches()) return null;
        return redondear(Double.parseDouble(limpio.replace(',', '.')));
    }

    /** Dos decimales: más precisión que cualquier cinta métrica y sin restos tipo 1,100000023. */
    public static double redondear(double valor) {
        return Math.round(valor * 100) / 100.0;
    }
}
