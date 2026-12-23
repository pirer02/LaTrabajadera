package com.example.trabajadera.falsos;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.PasarLista.Paso;
import com.example.trabajadera.R;
import com.example.trabajadera.datos.Cambios;
import com.example.trabajadera.datos.Cuadrilla;
import com.example.trabajadera.datos.DatosCuadrilla;
import com.example.trabajadera.datos.Ensayo;
import com.example.trabajadera.datos.EstadoGuardado;
import com.example.trabajadera.datos.Invitacion;
import com.example.trabajadera.datos.Miembro;
import com.example.trabajadera.datos.Pasos;
import com.example.trabajadera.datos.Relevos;
import com.example.trabajadera.datos.Respuesta;
import com.example.trabajadera.datos.Suscripcion;
import com.example.trabajadera.datos.Tramo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Base de datos de mentira, en memoria. */
public class PasosFalsos implements Pasos {

    /** Una cuadrilla con todo lo que cuelga de ella. */
    public static final class Contenido {
        public Cuadrilla cuadrilla;
        public final Map<String, Costalero> costaleros = new LinkedHashMap<>();
        /** Por fecha, del más reciente al más antiguo. */
        public final Map<String, Ensayo> ensayos = new TreeMap<>(Collections.reverseOrder());

        Contenido(@NonNull Cuadrilla cuadrilla) {
            this.cuadrilla = cuadrilla;
        }
    }

    public final Map<String, Paso> pasos = new LinkedHashMap<>();
    /** Cuadrillas de cada paso, por id. */
    public final Map<String, Map<String, Contenido>> cuadrillas = new LinkedHashMap<>();
    /** Si no es 0, todo falla con este mensaje. */
    public int fallo;
    /** Lo que se responde al guardar: con PENDIENTE se comporta como si no hubiera conexión. */
    public EstadoGuardado resultado = EstadoGuardado.SINCRONIZADO;
    /** Lo que hace el usuario entre que pulsa Guardar y el servidor responde. */
    public Runnable mientrasGuarda = () -> {};
    /** Con mala cobertura, abrir una cuadrilla se queda esperando hasta que se llama a {@link #llegarDatos}. */
    public boolean malaCobertura;
    private Runnable lectura;
    private Respuesta<List<Paso>> oyente;

    public String poner(@NonNull Paso paso, @NonNull List<List<Costalero>> gente) {
        paso.setId("paso" + (pasos.size() + 1));
        pasos.put(paso.getId(), paso);
        Map<String, Contenido> suyas = new TreeMap<>();
        for (List<Costalero> una : gente) {
            Contenido contenido = new Contenido(Cuadrilla.nueva(suyas.size() + 1));
            for (Costalero c : una) contenido.costaleros.put(c.getId(), c.copia());
            suyas.put(contenido.cuadrilla.id, contenido);
        }
        cuadrillas.put(paso.getId(), suyas);
        return paso.getId();
    }

    /** La primera del paso, que es la única en casi todas las pruebas. */
    @NonNull
    public Contenido cuadrilla(@NonNull String idPaso) {
        return cuadrillas.get(idPaso).values().iterator().next();
    }

    private void avisar() {
        if (oyente == null) return;
        if (fallo != 0) oyente.error(fallo);
        else oyente.bien(new ArrayList<>(pasos.values()));
    }

    private boolean falla(@NonNull Respuesta<?> r) {
        if (fallo != 0) r.error(fallo);
        return fallo != 0;
    }

    private void contestar(@NonNull Respuesta<EstadoGuardado> r) {
        Runnable mientras = mientrasGuarda;
        mientrasGuarda = () -> {};
        mientras.run();
        r.bien(resultado);
    }

    @NonNull
    @Override
    public Suscripcion escuchar(@NonNull Respuesta<List<Paso>> respuesta) {
        oyente = respuesta;
        avisar();
        return () -> oyente = null;
    }

    @Override
    public void cuadrillas(@NonNull String idPaso, @NonNull Respuesta<List<Cuadrilla>> r) {
        if (falla(r)) return;
        List<Cuadrilla> lista = new ArrayList<>();
        for (Contenido c : cuadrillas.get(idPaso).values()) lista.add(c.cuadrilla);
        r.bien(lista);
    }

    @Override
    public void cargar(@NonNull String idPaso, @NonNull String idCuadrilla, @NonNull Respuesta<DatosCuadrilla> r) {
        leer(idPaso, idCuadrilla, 4, r);
    }

    @Override
    public void cargarHistorial(@NonNull String idPaso, @NonNull String idCuadrilla,
                                @NonNull Respuesta<DatosCuadrilla> r) {
        leer(idPaso, idCuadrilla, Integer.MAX_VALUE, r);
    }

    public void llegarDatos() {
        malaCobertura = false;
        lectura.run();
    }

    private void leer(String idPaso, String idCuadrilla, int maximo, Respuesta<DatosCuadrilla> r) {
        if (malaCobertura) {
            lectura = () -> leer(idPaso, idCuadrilla, maximo, r);
            return;
        }
        if (falla(r)) return;
        if (!pasos.containsKey(idPaso)) {
            r.error(R.string.error_paso_borrado);
            return;
        }
        Contenido contenido = cuadrillas.get(idPaso).get(idCuadrilla);
        List<Costalero> gente = new ArrayList<>();
        for (Costalero c : contenido.costaleros.values()) gente.add(c.copia());
        List<Ensayo> ensayos = new ArrayList<>(contenido.ensayos.values());
        r.bien(new DatosCuadrilla(pasos.get(idPaso), contenido.cuadrilla, gente,
                ensayos.subList(0, Math.min(maximo, ensayos.size())), resultado == EstadoGuardado.PENDIENTE));
    }

    @Override
    public void crear(@NonNull Paso paso, @NonNull List<List<Costalero>> gente, @NonNull Respuesta<EstadoGuardado> r) {
        if (falla(r)) return;
        poner(paso, gente);
        avisar();
        contestar(r);
    }

    @Override
    public void editar(@NonNull Paso paso, @NonNull List<Cuadrilla> nuevas, @NonNull Respuesta<EstadoGuardado> r) {
        if (falla(r)) return;
        pasos.put(paso.getId(), paso.copia());
        for (Cuadrilla c : nuevas) {
            Contenido contenido = cuadrillas.get(paso.getId()).get(c.id);
            if (contenido != null) contenido.cuadrilla = c;
            else cuadrillas.get(paso.getId()).put(c.id, new Contenido(c));
        }
        avisar();
        contestar(r);
    }

    @Override
    public void guardar(@NonNull String idPaso, @NonNull String idCuadrilla, @NonNull Cambios cambios,
                        @NonNull Respuesta<EstadoGuardado> r) {
        if (falla(r)) return;
        Contenido contenido = cuadrillas.get(idPaso).get(idCuadrilla);
        for (String id : cambios.borrados) contenido.costaleros.remove(id);
        for (Costalero c : cambios.cambiados) contenido.costaleros.put(c.getId(), c.copia());
        if (cambios.antes != null) contenido.ensayos.remove(cambios.antes.fecha);
        if (cambios.ahora != null) contenido.ensayos.put(cambios.ahora.fecha, cambios.ahora);
        contestar(r);
    }

    @Override
    public void eliminar(@NonNull String idPaso, @NonNull Respuesta<Void> r) {
        if (falla(r)) return;
        pasos.remove(idPaso);
        cuadrillas.remove(idPaso);
        avisar();
        r.bien(null);
    }

    /** Plan de relevos de cada paso. */
    public final Map<String, List<Tramo>> relevos = new HashMap<>();

    @Override
    public void relevos(@NonNull String idPaso, @NonNull Respuesta<Relevos> r) {
        if (falla(r)) return;
        if (!pasos.containsKey(idPaso)) {
            r.error(R.string.error_paso_borrado);
            return;
        }
        List<Cuadrilla> lista = new ArrayList<>();
        for (Contenido c : cuadrillas.get(idPaso).values()) lista.add(c.cuadrilla);
        r.bien(new Relevos(pasos.get(idPaso), lista, new ArrayList<>(relevos.getOrDefault(idPaso, new ArrayList<>()))));
    }

    @Override
    public void guardarRelevos(@NonNull String idPaso, @NonNull List<Tramo> tramos,
                               @NonNull Respuesta<EstadoGuardado> r) {
        if (falla(r)) return;
        relevos.put(idPaso, new ArrayList<>(tramos));
        contestar(r);
    }

    @Override
    public void marcarTemporada(@NonNull String idPaso, @NonNull String dia, boolean nueva,
                                @NonNull Respuesta<EstadoGuardado> r) {
        if (falla(r)) return;
        Paso paso = pasos.get(idPaso).copia();
        List<String> dias = new ArrayList<>(paso.getTemporadas());
        dias.remove(dia);
        if (nueva) dias.add(dia);
        paso.setTemporadas(dias);
        pasos.put(idPaso, paso);
        contestar(r);
    }

    @Override
    public void eliminarCuadrilla(@NonNull String idPaso, @NonNull String idCuadrilla, @NonNull Respuesta<Void> r) {
        if (falla(r)) return;
        cuadrillas.get(idPaso).remove(idCuadrilla);
        r.bien(null);
    }

    @Override
    public void eliminarTodo(@NonNull Respuesta<Void> r) {
        pasos.clear();
        cuadrillas.clear();
        r.bien(null);
    }

    // ------------------------------------------------------------ Compartir

    /** Miembros de cada paso propio. */
    public final Map<String, List<Miembro>> miembros = new HashMap<>();
    /** Códigos que existen, como si estuvieran en el servidor. */
    public final Map<String, Invitacion> invitaciones = new HashMap<>();
    @Nullable public Invitacion ultimaInvitacion;

    @Override
    public void invitar(@NonNull Paso paso, @NonNull String miNombre, @NonNull Respuesta<Invitacion> r) {
        if (falla(r)) return;
        Invitacion inv = new Invitacion("K7M2QX9P", "yo", miNombre, paso.getIdDocumento(), paso.getPaso(),
                System.currentTimeMillis() + Invitacion.VALIDEZ_MS);
        invitaciones.put(inv.codigo, inv);
        ultimaInvitacion = inv;
        r.bien(inv);
    }

    @Override
    public void miembros(@NonNull String idPaso, @NonNull Respuesta<List<Miembro>> r) {
        if (falla(r)) return;
        List<Miembro> lista = miembros.get(idPaso);
        r.bien(lista == null ? new ArrayList<>() : new ArrayList<>(lista));
    }

    @Override
    public void quitarMiembro(@NonNull String idPaso, @NonNull String uid, @NonNull Respuesta<Void> r) {
        if (falla(r)) return;
        List<Miembro> lista = miembros.get(idPaso);
        if (lista != null) lista.removeIf(m -> m.uid.equals(uid));
        r.bien(null);
    }

    @Override
    public void verInvitacion(@NonNull String codigo, @NonNull Respuesta<Invitacion> r) {
        if (falla(r)) return;
        Invitacion inv = invitaciones.get(codigo);
        if (inv == null) r.error(R.string.invitacion_no_existe);
        else r.bien(inv);
    }

    @Override
    public void unirse(@NonNull Invitacion inv, @NonNull String miNombre, @NonNull Respuesta<Void> r) {
        if (falla(r)) return;
        Paso p = new Paso();
        p.setId(inv.paso);
        p.setPaso(inv.nombrePaso);
        p.setTipoPaso(Paso.PALIO);
        p.setTrabajaderas(6);
        p.setCostaleros(30);
        p.setPropietario(inv.propietario, inv.propietarioNombre);
        pasos.put(p.getId(), p);
        avisar();
        r.bien(null);
    }

    @Override
    public void dejar(@NonNull String idPaso, @NonNull Respuesta<Void> r) {
        eliminar(idPaso, r);
    }
}
