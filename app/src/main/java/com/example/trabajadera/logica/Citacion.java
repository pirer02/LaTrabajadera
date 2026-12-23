package com.example.trabajadera.logica;

import androidx.annotation.NonNull;

import java.util.Locale;

/** El mensaje con el que se cita a la cuadrilla a un ensayo, pensado para un grupo de WhatsApp. */
public final class Citacion {

    @NonNull public final String fecha;
    public final int hora;
    public final int minuto;
    @NonNull public final String lugar;
    @NonNull public final String nota;

    public Citacion(@NonNull String fecha, int hora, int minuto, @NonNull String lugar, @NonNull String nota) {
        this.fecha = fecha;
        this.hora = Math.max(0, Math.min(23, hora));
        this.minuto = Math.max(0, Math.min(59, minuto));
        this.lugar = lugar.trim();
        this.nota = nota.trim();
    }

    /** "21:00" */
    @NonNull
    public String horaComoTexto() {
        return String.format(Locale.ROOT, "%02d:%02d", hora, minuto);
    }

    /**
     * El texto entero. Los asteriscos ponen en negrita en WhatsApp y en Telegram; en un SMS
     * se quedan como están, que también se lee bien.
     */
    @NonNull
    public String texto(@NonNull String paso, @NonNull String hermandadYCiudad) {
        StringBuilder s = new StringBuilder("📣 *Citación de ensayo*\n*").append(paso.trim()).append('*');
        if (!hermandadYCiudad.trim().isEmpty()) s.append('\n').append(hermandadYCiudad.trim());
        s.append("\n\n📅 ").append(Fechas.larga(fecha));
        s.append("\n🕘 ").append(horaComoTexto()).append(" h");
        if (!lugar.isEmpty()) s.append("\n📍 ").append(lugar);
        if (!nota.isEmpty()) s.append("\n\n").append(nota);
        return s.append("\n\nSi no puedes venir, avísale al capataz.").toString();
    }
}
