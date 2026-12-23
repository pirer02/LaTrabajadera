package com.example.trabajadera.datos;

import androidx.annotation.NonNull;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.PasarLista.Paso;

import java.util.List;

/** Acceso a los pasos del usuario que tiene la sesión abierta. */
public interface Pasos {

    /** Avisa con la lista completa al empezar y cada vez que cambia. */
    @NonNull
    Suscripcion escuchar(@NonNull Respuesta<List<Paso>> respuesta);

    void cuadrillas(@NonNull String idPaso, @NonNull Respuesta<List<Cuadrilla>> respuesta);

    /**
     * Una cuadrilla con sus últimos ensayos, del más reciente al más antiguo (como mucho cuatro y
     * ninguno de un día que aún no ha llegado): lo que hace falta para pasar lista y para el mapa.
     */
    void cargar(@NonNull String idPaso, @NonNull String idCuadrilla,
                @NonNull Respuesta<DatosCuadrilla> respuesta);

    /** Lo mismo, pero con todos sus ensayos. */
    void cargarHistorial(@NonNull String idPaso, @NonNull String idCuadrilla,
                         @NonNull Respuesta<DatosCuadrilla> respuesta);

    /** Guarda el paso con sus cuadrillas en una sola operación: o entra todo o no entra nada. */
    void crear(@NonNull Paso paso, @NonNull List<List<Costalero>> cuadrillas,
               @NonNull Respuesta<EstadoGuardado> respuesta);

    /** Cambia los datos del paso y el nombre de esas cuadrillas. Las que no existan se crean vacías. */
    void editar(@NonNull Paso paso, @NonNull List<Cuadrilla> cuadrillas,
                @NonNull Respuesta<EstadoGuardado> respuesta);

    void guardar(@NonNull String idPaso, @NonNull String idCuadrilla, @NonNull Cambios cambios,
                 @NonNull Respuesta<EstadoGuardado> respuesta);

    /** Borra una cuadrilla con sus costaleros y sus ensayos. Necesita conexión. */
    /** El plan de relevos del paso: qué cuadrilla entra en cada tramo, o quién releva a quién. */
    void relevos(@NonNull String idPaso, @NonNull Respuesta<Relevos> respuesta);

    /** Sustituye el plan entero: es corto y así nunca queda a medias. */
    void guardarRelevos(@NonNull String idPaso, @NonNull List<Tramo> tramos,
                        @NonNull Respuesta<EstadoGuardado> respuesta);

    /**
     * Empieza una temporada nueva ese día o, con nueva a false, la deshace. Es del paso entero:
     * vale para todas sus cuadrillas. Los ensayos no se tocan.
     */
    void marcarTemporada(@NonNull String idPaso, @NonNull String dia, boolean nueva,
                         @NonNull Respuesta<EstadoGuardado> respuesta);

    void eliminarCuadrilla(@NonNull String idPaso, @NonNull String idCuadrilla,
                           @NonNull Respuesta<Void> respuesta);

    /** Borra el paso con todo lo que contiene. Necesita conexión. */
    void eliminar(@NonNull String idPaso, @NonNull Respuesta<Void> respuesta);

    /** Borra todos los datos del usuario. Necesita conexión. */
    void eliminarTodo(@NonNull Respuesta<Void> respuesta);

    // ------------------------------------------------------------ Compartir

    /** Crea un código para compartir un paso propio. Necesita conexión. */
    void invitar(@NonNull Paso paso, @NonNull String miNombre, @NonNull Respuesta<Invitacion> respuesta);

    /** Quién se ha unido a un paso propio. */
    void miembros(@NonNull String idPaso, @NonNull Respuesta<List<Miembro>> respuesta);

    void quitarMiembro(@NonNull String idPaso, @NonNull String uid, @NonNull Respuesta<Void> respuesta);

    /** Busca un código. Necesita conexión. */
    void verInvitacion(@NonNull String codigo, @NonNull Respuesta<Invitacion> respuesta);

    void unirse(@NonNull Invitacion invitacion, @NonNull String miNombre, @NonNull Respuesta<Void> respuesta);

    /** Deja de ver un paso compartido por otro. */
    void dejar(@NonNull String idPaso, @NonNull Respuesta<Void> respuesta);
}
