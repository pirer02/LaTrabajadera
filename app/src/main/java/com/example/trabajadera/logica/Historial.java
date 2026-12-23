package com.example.trabajadera.logica;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.datos.Ensayo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.TreeSet;

/** Cuentas sobre los ensayos de una cuadrilla, que siempre van del más reciente al más antiguo. */
public final class Historial {

    private static final long HORA_MS = 60 * 60 * 1000L;
    /** Hasta esta hora todavía es la noche del día anterior. */
    private static final int FIN_DE_LA_NOCHE = 5;
    /** Lo que puede pasar entre dos guardados del mismo ensayo, o de una salida, que dura más. */
    private static final int MISMO_ENSAYO_H = 8;
    /** Un parón más largo que este separa dos temporadas. */
    private static final int PARON_DIAS = 90;

    /** Lo que ha venido un costalero. Solo cuentan los ensayos en los que ya estaba en la cuadrilla. */
    public static final class Asistencia {
        @NonNull public final Costalero costalero;
        public final int total;
        /** Días a los que faltó, del más reciente al más antiguo. */
        @NonNull public final List<String> faltas;
        /** Cuántos ensayos lleva sin venir. */
        public final int faltasSeguidas;

        private Asistencia(Costalero costalero, int total, List<String> faltas, int faltasSeguidas) {
            this.costalero = costalero;
            this.total = total;
            this.faltas = faltas;
            this.faltasSeguidas = faltasSeguidas;
        }

        public int vino() { return total - faltas.size(); }
    }

    private Historial() {}

    /** Día al que pertenece un ensayo que empieza ahora: a la una de la madrugada sigue siendo el de anoche. */
    @NonNull
    public static String hoy(long ahora, @NonNull TimeZone zona) {
        return Fechas.de(ahora - FIN_DE_LA_NOCHE * HORA_MS, zona);
    }

    /** true si al pasar lista hay que seguir con ese ensayo en vez de empezar otro. */
    public static boolean sigue(@Nullable Ensayo ultimo, long ahora, @NonNull TimeZone zona) {
        return ultimo != null && (ultimo.fecha.equals(hoy(ahora, zona))
                || Math.abs(ahora - ultimo.guardado) < MISMO_ENSAYO_H * HORA_MS);
    }

    /** Los ensayos de una temporada, del más reciente al más antiguo. */
    public static final class Temporada {
        /** El día en que empezó: el que marcó el capataz o, si no, el de su primer ensayo. */
        @NonNull public final String desde;
        @NonNull public final List<Ensayo> ensayos;
        /** "Temporada 2026"; si hay dos en el mismo año, también desde cuándo. */
        @NonNull public final String nombre;

        Temporada(@NonNull String desde, @NonNull List<Ensayo> ensayos, @NonNull String nombre) {
            this.desde = desde;
            this.ensayos = Collections.unmodifiableList(ensayos);
            this.nombre = nombre;
        }

        /** El año del ensayo más reciente, que es el de su Semana Santa. */
        @NonNull
        String anio() {
            return (ensayos.isEmpty() ? desde : ensayos.get(0).fecha).substring(0, 4);
        }
    }

    /**
     * De las temporadas de otra cuadrilla del mismo paso, la que se corresponde con esa: la que coincide
     * en fechas (la más reciente si coinciden varias) o, si no, la de la misma Semana Santa; null si
     * ninguna. Cada cuadrilla corta sus temporadas según sus propios ensayos, así que pueden empezar en
     * días distintos.
     */
    @Nullable
    public static Temporada coincidente(@NonNull List<Temporada> temporadas, @NonNull Temporada como) {
        String desde = como.desde;
        String hasta = ultimoDia(como);
        for (Temporada t : temporadas) {
            if (t.desde.compareTo(hasta) <= 0 && desde.compareTo(ultimoDia(t)) <= 0) return t;
        }
        for (Temporada t : temporadas) {
            if (t.anio().equals(como.anio())) return t;
        }
        return null;
    }

    @NonNull
    private static String ultimoDia(@NonNull Temporada t) {
        return t.ensayos.isEmpty() ? t.desde : t.ensayos.get(0).fecha;
    }

    /** Los ensayos de la última temporada: hacia atrás hasta que se encuentra un parón de tres meses. */
    @NonNull
    public static List<Ensayo> temporada(@NonNull List<Ensayo> ensayos) {
        return temporada(ensayos, Collections.emptyList());
    }

    /** Los de la temporada en curso, que está vacía si el capataz acaba de empezar una nueva. */
    @NonNull
    public static List<Ensayo> temporada(@NonNull List<Ensayo> ensayos, @NonNull Collection<String> inicios) {
        List<Temporada> todas = temporadas(ensayos, inicios);
        return todas.isEmpty() ? new ArrayList<>() : todas.get(0).ensayos;
    }

    /**
     * Todas las temporadas, de la más reciente a la más antigua. Una nueva empieza tras un parón de
     * tres meses sin ensayos o el día que la empezó el capataz.
     *
     * @param ensayos del más reciente al más antiguo
     * @param inicios días en los que el capataz empezó una temporada, en cualquier orden
     */
    @NonNull
    public static List<Temporada> temporadas(@NonNull List<Ensayo> ensayos, @NonNull Collection<String> inicios) {
        List<String> marcas = marcas(inicios);
        List<Temporada> todas = new ArrayList<>();
        // Recién empezada y todavía sin ensayos
        if (!marcas.isEmpty() && (ensayos.isEmpty() || marcas.get(0).compareTo(ensayos.get(0).fecha) > 0)) {
            todas.add(new Temporada(marcas.get(0), new ArrayList<>(), ""));
        }
        List<Ensayo> actual = new ArrayList<>();
        for (Ensayo e : ensayos) {
            if (!actual.isEmpty() && corte(e.fecha, actual.get(actual.size() - 1).fecha, marcas)) {
                todas.add(cerrar(actual, e, marcas));
                actual = new ArrayList<>();
            }
            actual.add(e);
        }
        if (!actual.isEmpty()) todas.add(cerrar(actual, null, marcas));
        return nombrar(todas);
    }

    /**
     * Los ensayos anteriores a ese día que son de su misma temporada, del más reciente al más antiguo.
     * Si el último fue hace más de tres meses o desde entonces se empezó otra temporada, ninguno.
     */
    @NonNull
    public static List<Ensayo> antesDe(@NonNull String dia, @NonNull List<Ensayo> ensayos,
                                       @NonNull Collection<String> inicios) {
        List<String> marcas = marcas(inicios);
        List<Ensayo> antes = new ArrayList<>();
        String siguiente = dia;
        for (Ensayo e : ensayos) {
            if (e.fecha.compareTo(dia) >= 0) continue;
            if (corte(e.fecha, siguiente, marcas)) break;
            antes.add(e);
            siguiente = e.fecha;
        }
        return antes;
    }

    /** true si entre esos dos días empieza otra temporada. */
    private static boolean corte(@NonNull String antes, @NonNull String despues, @NonNull List<String> marcas) {
        if (Fechas.diasEntre(antes, despues) > PARON_DIAS) return true;
        for (String m : marcas) if (m.compareTo(antes) > 0 && m.compareTo(despues) <= 0) return true;
        return false;
    }

    /** @param anterior el ensayo de justo antes, que ya es de otra temporada, o null si no hay más */
    @NonNull
    private static Temporada cerrar(@NonNull List<Ensayo> ensayos, @Nullable Ensayo anterior,
                                    @NonNull List<String> marcas) {
        String primero = ensayos.get(ensayos.size() - 1).fecha;
        String desde = primero;
        for (String m : marcas) {
            if (m.compareTo(primero) <= 0) { // la más reciente de las que quedan antes
                if (anterior == null || m.compareTo(anterior.fecha) > 0) desde = m;
                break;
            }
        }
        return new Temporada(desde, ensayos, "");
    }

    @NonNull
    private static List<Temporada> nombrar(@NonNull List<Temporada> todas) {
        Map<String, Integer> porAnio = new HashMap<>();
        for (Temporada t : todas) {
            Integer n = porAnio.get(t.anio());
            porAnio.put(t.anio(), n == null ? 1 : n + 1);
        }
        List<Temporada> nombradas = new ArrayList<>();
        for (Temporada t : todas) {
            String nombre = "Temporada " + t.anio();
            if (porAnio.get(t.anio()) > 1) nombre += " (desde el " + Fechas.corta(t.desde) + ")";
            nombradas.add(new Temporada(t.desde, t.ensayos, nombre));
        }
        return nombradas;
    }

    /** Los días válidos, sin repetir, del más reciente al más antiguo. */
    @NonNull
    private static List<String> marcas(@NonNull Collection<String> inicios) {
        TreeSet<String> dias = new TreeSet<>(Collections.reverseOrder());
        for (String d : inicios) if (d != null && Fechas.esDia(d)) dias.add(d);
        return new ArrayList<>(dias);
    }

    /** La asistencia de cada uno, empezando por quien más falta. Quien no tiene ensayos va al final. */
    @NonNull
    public static List<Asistencia> porCostalero(@NonNull List<Ensayo> ensayos, @NonNull List<Costalero> gente) {
        List<Asistencia> cuentas = new ArrayList<>();
        for (Costalero c : gente) cuentas.add(cuenta(c, ensayos));
        Collections.sort(cuentas, (a, b) -> {
            int orden = Boolean.compare(a.total == 0, b.total == 0);
            // Comparar a/b con c/d sin dividir: a·d con c·b
            if (orden == 0) orden = Integer.compare(a.vino() * b.total, b.vino() * a.total);
            return orden != 0 ? orden : Textos.normalizar(a.costalero.getNombreCompleto())
                    .compareTo(Textos.normalizar(b.costalero.getNombreCompleto()));
        });
        return cuentas;
    }

    /**
     * Cuántos ensayos seguidos, contando desde el último, lleva sin venir cada uno. Solo aparecen
     * los que faltaron al último en el que estaban.
     */
    @NonNull
    public static Map<String, Integer> faltasSeguidas(@NonNull List<Ensayo> ensayos, @NonNull List<Costalero> gente) {
        Map<String, Integer> faltas = new HashMap<>();
        for (Costalero c : gente) {
            int seguidas = cuenta(c, ensayos).faltasSeguidas;
            if (seguidas > 0) faltas.put(c.getId(), seguidas);
        }
        return faltas;
    }

    private static Asistencia cuenta(Costalero c, List<Ensayo> ensayos) {
        int total = 0;
        int seguidas = 0;
        List<String> faltas = new ArrayList<>();
        for (Ensayo e : ensayos) {
            if (!e.estaba(c.getId())) continue;
            if (!e.vino(c.getId())) {
                if (faltas.size() == total) seguidas++; // todavía no ha venido a ninguno de los últimos
                faltas.add(e.fecha);
            }
            total++;
        }
        return new Asistencia(c, total, faltas, seguidas);
    }
}
