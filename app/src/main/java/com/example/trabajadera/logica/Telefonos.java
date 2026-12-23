package com.example.trabajadera.logica;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Números de teléfono tal como los escribe un capataz: "612 34 56 78", "+34 612-345-678",
 * "0034 612345678"… Se guardan sin adornos y, para WhatsApp, con el prefijo del país.
 */
public final class Telefonos {

    /** Un número sin prefijo de nueve cifras que empieza así es español. */
    private static final String PREFIJO_ESPANA = "34";
    private static final int MINIMO = 6;
    private static final int MAXIMO = 15;

    private Telefonos() {}

    /** Solo las cifras, con el "+" delante si lo llevaba; vacío si no hay número. */
    @NonNull
    public static String limpiar(@Nullable String texto) {
        if (texto == null) return "";
        String limpio = texto.trim();
        boolean mas = limpio.startsWith("+");
        String cifras = limpio.replaceAll("\\D", "");
        return cifras.isEmpty() ? "" : (mas ? "+" : "") + cifras;
    }

    /** true si está vacío (es opcional) o parece un teléfono: cifras y los adornos de siempre. */
    public static boolean valido(@NonNull String texto) {
        String t = texto.trim();
        if (t.isEmpty()) return true;
        if (!t.matches("\\+?[0-9 ().\\-/]+")) return false;
        int cifras = t.replaceAll("\\D", "").length();
        return cifras >= MINIMO && cifras <= MAXIMO;
    }

    /** Para un enlace de WhatsApp: solo cifras, con el prefijo del país. Vacío si no hay número. */
    @NonNull
    public static String internacional(@NonNull String telefono) {
        String limpio = limpiar(telefono);
        if (limpio.startsWith("+")) return limpio.substring(1);
        if (limpio.startsWith("00")) return limpio.substring(2);
        if (limpio.length() == 9 && "6789".indexOf(limpio.charAt(0)) >= 0) return PREFIJO_ESPANA + limpio;
        return limpio;
    }

    /** "612 345 678" para leerlo de un vistazo; los demás, tal cual. */
    @NonNull
    public static String paraVer(@NonNull String telefono) {
        String limpio = limpiar(telefono);
        if (limpio.length() != 9 || limpio.startsWith("+")) return limpio;
        return limpio.substring(0, 3) + " " + limpio.substring(3, 6) + " " + limpio.substring(6);
    }
}
