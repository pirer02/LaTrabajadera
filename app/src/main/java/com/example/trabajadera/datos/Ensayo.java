package com.example.trabajadera.datos;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Quién vino un día. Cada cuadrilla tiene como mucho un ensayo por fecha, así que la fecha lo identifica. */
public final class Ensayo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Con el formato de {@link com.example.trabajadera.logica.Fechas}. */
    @NonNull public final String fecha;
    /** Cuándo se pasó lista por última vez, o 0 si se apuntó después, desde el historial. */
    public final long guardado;
    /** Los que estaban entonces en la cuadrilla, con su nombre: si luego se van, no se pierde. */
    private final HashMap<String, String> nombres;
    private final HashSet<String> presentes;

    public Ensayo(@NonNull String fecha, long guardado, @NonNull Map<String, String> nombres,
                  @NonNull Collection<String> presentes) {
        this.fecha = fecha;
        this.guardado = guardado;
        this.nombres = new HashMap<>(nombres);
        this.presentes = new HashSet<>(presentes);
        this.presentes.retainAll(this.nombres.keySet());
    }

    /** El ensayo que sale de una lista, o null si no ha venido nadie: entonces no ha habido ensayo. */
    @Nullable
    public static Ensayo de(@NonNull String fecha, long guardado, @NonNull List<Costalero> gente) {
        Map<String, String> nombres = new HashMap<>();
        List<String> presentes = new ArrayList<>();
        for (Costalero c : gente) {
            nombres.put(c.getId(), c.getNombreCompleto());
            if (c.isAsistencia()) presentes.add(c.getId());
        }
        return presentes.isEmpty() ? null : new Ensayo(fecha, guardado, nombres, presentes);
    }

    @NonNull public Map<String, String> nombres() { return nombres; }
    @NonNull public Set<String> presentes() { return presentes; }

    public boolean estaba(@NonNull String id) { return nombres.containsKey(id); }
    public boolean vino(@NonNull String id) { return presentes.contains(id); }

    /** Los de aquel día, con sus marcas. De quien ya no está en la cuadrilla solo se sabe el nombre. */
    @NonNull
    public List<Costalero> gente(@NonNull List<Costalero> cuadrilla) {
        List<Costalero> gente = new ArrayList<>();
        Map<String, String> quedan = new HashMap<>(nombres);
        for (Costalero c : cuadrilla) {
            if (quedan.remove(c.getId()) != null) gente.add(c.conAsistencia(vino(c.getId())));
        }
        for (Map.Entry<String, String> e : quedan.entrySet()) {
            Costalero c = new Costalero(e.getValue(), "", 0);
            c.setId(e.getKey());
            gente.add(c.conAsistencia(vino(e.getKey())));
        }
        return gente;
    }

    /** true si guardar este ensayo dejaría lo mismo que guardar el otro, sin contar la hora. */
    public boolean igualQue(@Nullable Ensayo otro) {
        return otro != null && fecha.equals(otro.fecha) && nombres.equals(otro.nombres)
                && presentes.equals(otro.presentes);
    }
}
