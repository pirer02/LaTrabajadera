package com.example.trabajadera.datos;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.PasarLista.Paso;
import com.example.trabajadera.logica.Cuadrante;
import com.example.trabajadera.logica.Fechas;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Traduce entre documentos de Firestore y objetos. Lo hace campo a campo a propósito: un dato
 * ausente o con otro tipo se queda en su valor por defecto en vez de cerrar la aplicación.
 */
final class Mapeo {

    private Mapeo() {}

    @NonNull
    static Paso paso(@NonNull DocumentSnapshot d) {
        Paso p = new Paso();
        p.setId(d.getId());
        p.setCapataz(texto(d, "capataz"));
        p.setCiudad(texto(d, "ciudad"));
        p.setHermandad(texto(d, "hermandad"));
        p.setPaso(texto(d, "paso"));
        p.setTipoPaso(texto(d, "tipoPaso"));
        p.setTrabajaderas((int) numero(d, "trabajaderas", 0));
        p.setCostaleros((int) numero(d, "costaleros", 0));
        List<String> temporadas = new ArrayList<>();
        if (d.get("temporadas") instanceof List) {
            for (Object dia : (List<?>) d.get("temporadas")) {
                if (dia instanceof String && Fechas.esDia((String) dia)) temporadas.add((String) dia);
            }
        }
        p.setTemporadas(temporadas);
        return p;
    }

    @NonNull
    static Map<String, Object> documento(@NonNull Paso p) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", p.getIdDocumento());
        m.put("capataz", p.getCapataz());
        m.put("ciudad", p.getCiudad());
        m.put("hermandad", p.getHermandad());
        m.put("paso", p.getPaso());
        m.put("tipoPaso", p.getTipoPaso());
        m.put("trabajaderas", p.getTrabajaderas());
        m.put("costaleros", p.getCostaleros());
        return m;
    }

    @NonNull
    static Cuadrilla cuadrilla(@NonNull DocumentSnapshot d, int orden) {
        String nombre = texto(d, "nombre");
        int puestos = (int) numero(d, "tamTrabajadera", 0);
        return new Cuadrilla(d.getId(),
                nombre.isEmpty() ? Cuadrilla.nombreDe(orden) : nombre,
                puestos > 0 ? puestos : Cuadrante.PUESTOS_POR_DEFECTO);
    }

    @NonNull
    static Costalero costalero(@NonNull DocumentSnapshot d) {
        Costalero c = new Costalero(texto(d, "nombre"), texto(d, "apellido"), numero(d, "altura", 0));
        c.setId(d.getId());
        c.setSuplementos(Math.max(0, numero(d, "suplementos", 0)));
        c.setAsistencia(Boolean.TRUE.equals(d.get("asistencia")));
        c.setTelefono(texto(d, "telefono"));
        int posicion = (int) numero(d, "posicionAbs", Costalero.SIN_PUESTO);
        if (posicion > 0) {
            c.ponerEn((int) numero(d, "fila", 0), (int) numero(d, "columna", 0), posicion);
        }
        return c;
    }

    @NonNull
    static Map<String, Object> documento(@NonNull Costalero c) {
        Map<String, Object> m = new HashMap<>();
        m.put("nombre", c.getNombre());
        m.put("apellido", c.getApellido());
        m.put("altura", c.getAltura());
        m.put("suplementos", c.getSuplementos());
        m.put("asistencia", c.isAsistencia());
        m.put("telefono", c.getTelefono());
        m.put("posicionAbs", c.getPosicionAbs());
        m.put("fila", c.getFila());
        m.put("columna", c.getColumna());
        return m;
    }

    /** El identificador del documento es la fecha del ensayo. */
    @NonNull
    static Ensayo ensayo(@NonNull DocumentSnapshot d) {
        Map<String, String> nombres = new HashMap<>();
        if (d.get("nombres") instanceof Map) {
            for (Map.Entry<?, ?> e : ((Map<?, ?>) d.get("nombres")).entrySet()) {
                nombres.put(String.valueOf(e.getKey()), String.valueOf(e.getValue()));
            }
        }
        List<String> presentes = new ArrayList<>();
        if (d.get("presentes") instanceof List) {
            for (Object id : (List<?>) d.get("presentes")) presentes.add(String.valueOf(id));
        }
        return new Ensayo(d.getId(), (long) numero(d, "guardado", 0), nombres, presentes);
    }

    /**
     * Lo que hay que sumar al ensayo que ya hubiera. Nunca se sustituye entero: si dos teléfonos
     * pasan lista a la vez, valen los que ha marcado cada uno.
     */
    @NonNull
    static Map<String, Object> documento(@Nullable Ensayo antes, @NonNull Ensayo ahora) {
        Map<String, Object> nombres = new HashMap<>(ahora.nombres());
        if (antes != null) {
            for (String id : antes.nombres().keySet()) {
                if (!ahora.estaba(id)) nombres.put(id, FieldValue.delete());
            }
        }
        Map<String, Object> m = new HashMap<>();
        m.put("fecha", ahora.fecha);
        m.put("guardado", ahora.guardado);
        m.put("nombres", nombres);
        m.put("presentes", FieldValue.arrayUnion(ahora.presentes().toArray()));
        return m;
    }

    @NonNull
    static List<Tramo> tramos(@NonNull DocumentSnapshot d) {
        List<Tramo> tramos = new ArrayList<>();
        Object lista = d.get("relevos");
        if (!(lista instanceof List)) return tramos;
        for (Object o : (List<?>) lista) {
            if (!(o instanceof Map)) continue;
            Map<?, ?> m = (Map<?, ?>) o;
            tramos.add(new Tramo(cadena(m.get("lugar")), cadena(m.get("hora")),
                    cadena(m.get("cuadrilla")), cadena(m.get("nota"))));
        }
        return tramos;
    }

    @NonNull
    static List<Map<String, Object>> relevos(@NonNull List<Tramo> tramos) {
        List<Map<String, Object>> lista = new ArrayList<>();
        for (Tramo t : tramos) {
            Map<String, Object> m = new HashMap<>();
            m.put("lugar", t.lugar);
            m.put("hora", t.hora);
            m.put("cuadrilla", t.idCuadrilla);
            m.put("nota", t.nota);
            lista.add(m);
        }
        return lista;
    }

    @NonNull
    private static String cadena(@Nullable Object valor) {
        return valor instanceof String ? (String) valor : "";
    }

    @NonNull
    static String texto(@NonNull DocumentSnapshot d, @NonNull String campo) {
        Object valor = d.get(campo);
        return valor == null ? "" : valor.toString().trim();
    }

    private static double numero(@NonNull DocumentSnapshot d, @NonNull String campo, double defecto) {
        Object valor = d.get(campo);
        if (!(valor instanceof Number)) return defecto;
        double n = ((Number) valor).doubleValue();
        return Double.isNaN(n) || Double.isInfinite(n) ? defecto : n;
    }
}
