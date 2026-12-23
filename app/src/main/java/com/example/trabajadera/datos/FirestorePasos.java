package com.example.trabajadera.datos;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.util.Supplier;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.PasarLista.Paso;
import com.example.trabajadera.R;
import com.example.trabajadera.logica.Fechas;
import com.example.trabajadera.logica.Historial;
import com.example.trabajadera.logica.Textos;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.Source;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;

/**
 * Pasos guardados en Firestore, en usuarios/{uid}/pasos/{paso}/cuadrillas/{cuadrilla}, de donde cuelgan
 * costaleros/{id} y ensayos/{fecha}. Pensado para la calle: todo se puede leer y guardar sin cobertura.
 */
public final class FirestorePasos implements Pasos {

    /** Firestore admite 500 operaciones por lote; dejamos margen. */
    private static final int MAX_POR_LOTE = 450;
    /** El último ensayo y los tres anteriores: bastan para ver quién lleva tres seguidos sin venir. */
    private static final int ENSAYOS_AL_PASAR_LISTA = 4;
    private static final int ESPERA_LECTURA_S = 6;
    private static final int ESPERA_ESCRITURA_MS = 5000;

    private final Supplier<FirebaseFirestore> db;
    private final Supplier<String> uid;
    private final Supplier<Boolean> hayRed;
    private final Handler principal = new Handler(Looper.getMainLooper());

    /** La base de datos se pide en cada uso porque al cerrar sesión se destruye y se crea otra. */
    public FirestorePasos(@NonNull Supplier<FirebaseFirestore> db, @NonNull Supplier<String> uid,
                          @NonNull Supplier<Boolean> hayRed) {
        this.db = db;
        this.uid = uid;
        this.hayRed = hayRed;
    }

    // ---------------------------------------------------------------- Lectura

    @NonNull
    @Override
    public Suscripcion escuchar(@NonNull Respuesta<List<Paso>> respuesta) {
        if (sinSesion(respuesta)) return () -> {};
        Lista combinada = new Lista(respuesta);
        long inicio = SystemClock.elapsedRealtime();
        ListenerRegistration escucha = pasos().addSnapshotListener(MetadataChanges.INCLUDE, (lista, e) -> {
            if (e != null || lista == null) {
                respuesta.error(Errores.de(e));
                return;
            }
            // Vacío y sin confirmar por el servidor: no es que no haya pasos, es que no se han podido leer
            boolean sinConfirmar = lista.isEmpty() && lista.getMetadata().isFromCache();
            boolean servidorNoResponde = SystemClock.elapsedRealtime() - inicio > 5000;
            if (sinConfirmar && (!hayRed.get() || servidorNoResponde)) {
                respuesta.error(R.string.error_sin_datos_guardados);
                return;
            }
            List<Paso> pasos = new ArrayList<>();
            for (DocumentSnapshot d : lista) pasos.add(Mapeo.paso(d));
            combinada.propios(pasos);
        });
        ListenerRegistration indice = compartidos().addSnapshotListener(MetadataChanges.INCLUDE, (lista, e) ->
                // Sin poder leerlos (p. ej. reglas antiguas), se ven solo los propios
                combinada.indice(e == null && lista != null ? lista.getDocuments() : Collections.emptyList()));
        return () -> {
            escucha.remove();
            indice.remove();
            combinada.parar();
        };
    }

    /** Junta los pasos propios con los compartidos, que se escuchan uno a uno en la cuenta de su dueño. */
    private final class Lista {
        private final Respuesta<List<Paso>> respuesta;
        @Nullable private List<Paso> propios;
        private final Map<String, ListenerRegistration> escuchas = new HashMap<>();
        private final Map<String, Paso> deOtros = new HashMap<>();
        private boolean parada;

        Lista(@NonNull Respuesta<List<Paso>> respuesta) {
            this.respuesta = respuesta;
        }

        void propios(@NonNull List<Paso> pasos) {
            propios = pasos;
            publicar();
        }

        void indice(@NonNull List<DocumentSnapshot> entradas) {
            if (parada) return;
            Map<String, String> ahora = new HashMap<>(); // id compartido → nombre del dueño
            for (DocumentSnapshot d : entradas) {
                // Recién unido y aún sin confirmar: el servidor todavía no le deja leer el paso, y el
                // rechazo se tomaría por «me han quitado». Se escucha cuando llega la confirmación.
                if (d.getMetadata().hasPendingWrites() && !escuchas.containsKey(idDe(d))) continue;
                String dueno = Mapeo.texto(d, "propietario");
                String paso = Mapeo.texto(d, "paso");
                if (!esId(dueno) || !esId(paso)) continue;
                ahora.put(dueno + "/" + paso, Mapeo.texto(d, "propietarioNombre"));
            }
            for (String id : new ArrayList<>(escuchas.keySet())) {
                if (ahora.containsKey(id)) continue;
                ListenerRegistration fuera = escuchas.remove(id);
                if (fuera != null) fuera.remove();
                deOtros.remove(id);
            }
            for (Map.Entry<String, String> e : ahora.entrySet()) {
                if (escuchas.containsKey(e.getKey())) continue;
                String id = e.getKey();
                String dueno = e.getValue();
                escuchas.put(id, refPaso(id).addSnapshotListener((d, error) -> alCambiar(id, dueno, d, error)));
            }
            publicar();
        }

        private String idDe(@NonNull DocumentSnapshot d) {
            return Mapeo.texto(d, "propietario") + "/" + Mapeo.texto(d, "paso");
        }

        private void alCambiar(String id, String dueno, @Nullable DocumentSnapshot d,
                               @Nullable FirebaseFirestoreException error) {
            if (parada) return;
            boolean quitado = error != null && error.getCode() == FirebaseFirestoreException.Code.PERMISSION_DENIED;
            boolean borrado = d != null && !d.exists() && !d.getMetadata().isFromCache();
            if (quitado || borrado) {
                // El dueño lo ha borrado o ha quitado a esta cuenta: se olvida la referencia
                deOtros.remove(id);
                compartidos().document(claveCompartido(id)).delete();
            } else if (d != null && d.exists()) {
                deOtros.put(id, pasoDe(d, dueno));
            }
            publicar();
        }

        private void publicar() {
            if (parada || propios == null) return;
            List<Paso> todos = new ArrayList<>(propios);
            todos.addAll(deOtros.values());
            Collections.sort(todos, (a, b) ->
                    Textos.normalizar(a.getPaso()).compareTo(Textos.normalizar(b.getPaso())));
            respuesta.bien(todos);
        }

        void parar() {
            parada = true;
            for (ListenerRegistration r : escuchas.values()) r.remove();
            escuchas.clear();
        }
    }

    /** Los identificadores de Firebase: letras y números, sin barras que cambien la ruta. */
    private static boolean esId(@NonNull String texto) {
        return texto.matches("[A-Za-z0-9_-]{1,128}");
    }

    @Override
    public void cuadrillas(@NonNull String idPaso, @NonNull Respuesta<List<Cuadrilla>> respuesta) {
        if (sinSesion(respuesta)) return;
        leer(origen -> refPaso(idPaso).collection("cuadrillas").get(origen))
                .addOnFailureListener(e -> respuesta.error(Errores.de(e)))
                .addOnSuccessListener(lista -> {
                    if (lista.isEmpty() && lista.getMetadata().isFromCache()) {
                        respuesta.error(R.string.error_sin_datos_guardados);
                        return;
                    }
                    respuesta.bien(aCuadrillas(lista));
                });
    }

    @Override
    public void cargar(@NonNull String idPaso, @NonNull String idCuadrilla,
                       @NonNull Respuesta<DatosCuadrilla> respuesta) {
        cargar(idPaso, idCuadrilla, false, respuesta);
    }

    @Override
    public void cargarHistorial(@NonNull String idPaso, @NonNull String idCuadrilla,
                                @NonNull Respuesta<DatosCuadrilla> respuesta) {
        cargar(idPaso, idCuadrilla, true, respuesta);
    }

    private void cargar(String idPaso, String idCuadrilla, boolean todosLosEnsayos,
                        Respuesta<DatosCuadrilla> respuesta) {
        if (sinSesion(respuesta)) return;
        DocumentReference refPaso = refPaso(idPaso);
        DocumentReference refCuadrilla = cuadrilla(idPaso, idCuadrilla);
        Query recientes = refCuadrilla.collection("ensayos").orderBy("fecha", Query.Direction.DESCENDING);
        // Si alguien tuvo mal puesto el reloj, un ensayo con fecha futura no puede pasar por el último.
        // Con los anteriores se ve quién lleva varios seguidos sin venir.
        Query ultimos = recientes.whereLessThanOrEqualTo("fecha",
                Historial.hoy(System.currentTimeMillis(), TimeZone.getDefault())).limit(ENSAYOS_AL_PASAR_LISTA);
        Task<DocumentSnapshot> paso = leer(refPaso::get);
        Task<QuerySnapshot> cuadrillas = leer(o -> refPaso.collection("cuadrillas").get(o));
        Task<QuerySnapshot> costaleros = leer(o -> refCuadrilla.collection("costaleros").get(o));
        Task<QuerySnapshot> ensayos = leer(o -> (todosLosEnsayos ? recientes : ultimos).get(o));

        Tasks.whenAll(paso, cuadrillas, costaleros, ensayos)
                .addOnFailureListener(e -> respuesta.error(Errores.de(e)))
                .addOnSuccessListener(nada -> {
                    Cuadrilla cuadrilla = null;
                    for (Cuadrilla c : aCuadrillas(cuadrillas.getResult())) {
                        if (c.id.equals(idCuadrilla)) cuadrilla = c;
                    }
                    if (!paso.getResult().exists() || cuadrilla == null) {
                        respuesta.error(cuadrillas.getResult().getMetadata().isFromCache()
                                ? R.string.error_sin_datos_guardados : R.string.error_paso_borrado);
                        return;
                    }
                    // Sin conexión, una lista vacía solo es fiable si la cuadrilla se creó en este teléfono
                    boolean creadaAqui = cuadrillas.getResult().getMetadata().hasPendingWrites();
                    if (!creadaAqui && (puedeFaltar(costaleros.getResult())
                            || todosLosEnsayos && puedeFaltar(ensayos.getResult()))) {
                        respuesta.error(R.string.error_sin_datos_guardados);
                        return;
                    }
                    List<Costalero> gente = new ArrayList<>();
                    for (DocumentSnapshot d : costaleros.getResult()) gente.add(Mapeo.costalero(d));
                    List<Ensayo> dias = new ArrayList<>();
                    for (DocumentSnapshot d : ensayos.getResult()) {
                        if (Fechas.esDia(d.getId())) dias.add(Mapeo.ensayo(d));
                    }
                    respuesta.bien(new DatosCuadrilla(pasoDe(paso.getResult(), ""), cuadrilla, gente, dias,
                            ensayos.getResult().getMetadata().isFromCache()));
                });
    }

    @Override
    public void relevos(@NonNull String idPaso, @NonNull Respuesta<Relevos> respuesta) {
        if (sinSesion(respuesta)) return;
        DocumentReference refPaso = refPaso(idPaso);
        Task<DocumentSnapshot> paso = leer(refPaso::get);
        Task<QuerySnapshot> cuadrillas = leer(o -> refPaso.collection("cuadrillas").get(o));
        Tasks.whenAll(paso, cuadrillas)
                .addOnFailureListener(e -> respuesta.error(Errores.de(e)))
                .addOnSuccessListener(nada -> {
                    DocumentSnapshot d = paso.getResult();
                    if (!d.exists()) {
                        respuesta.error(d.getMetadata().isFromCache()
                                ? R.string.error_sin_datos_guardados : R.string.error_paso_borrado);
                        return;
                    }
                    respuesta.bien(new Relevos(pasoDe(d, ""), aCuadrillas(cuadrillas.getResult()), Mapeo.tramos(d)));
                });
    }

    private static boolean puedeFaltar(@NonNull QuerySnapshot lista) {
        return lista.isEmpty() && lista.getMetadata().isFromCache();
    }

    // --------------------------------------------------------------- Escritura

    @Override
    public void crear(@NonNull Paso paso, @NonNull List<List<Costalero>> cuadrillas,
                      @NonNull Respuesta<EstadoGuardado> respuesta) {
        if (sinSesion(respuesta)) return;
        WriteBatch lote = db.get().batch();
        DocumentReference ref = pasos().document();
        paso.setId(ref.getId());
        lote.set(ref, Mapeo.documento(paso));
        for (int i = 0; i < cuadrillas.size(); i++) {
            DocumentReference cuadrilla = ponerNombre(lote, ref, Cuadrilla.nueva(i + 1));
            for (Costalero c : cuadrillas.get(i)) {
                lote.set(cuadrilla.collection("costaleros").document(c.getId()), Mapeo.documento(c));
            }
        }
        confirmar(lote.commit(), respuesta);
    }

    @Override
    public void editar(@NonNull Paso paso, @NonNull List<Cuadrilla> cuadrillas,
                       @NonNull Respuesta<EstadoGuardado> respuesta) {
        if (sinSesion(respuesta)) return;
        DocumentReference ref = refPaso(paso.getId());
        WriteBatch lote = db.get().batch();
        // update, y no set: si el paso se ha borrado desde otro teléfono, no hay que resucitarlo
        lote.update(ref, Mapeo.documento(paso));
        for (Cuadrilla c : cuadrillas) ponerNombre(lote, ref, c);
        confirmar(lote.commit(), respuesta);
    }

    @Override
    public void guardarRelevos(@NonNull String idPaso, @NonNull List<Tramo> tramos,
                               @NonNull Respuesta<EstadoGuardado> respuesta) {
        if (sinSesion(respuesta)) return;
        confirmar(refPaso(idPaso).update("relevos", Mapeo.relevos(tramos)), respuesta);
    }

    @Override
    public void marcarTemporada(@NonNull String idPaso, @NonNull String dia, boolean nueva,
                                @NonNull Respuesta<EstadoGuardado> respuesta) {
        if (sinSesion(respuesta)) return;
        confirmar(refPaso(idPaso).update("temporadas",
                nueva ? FieldValue.arrayUnion(dia) : FieldValue.arrayRemove(dia)), respuesta);
    }

    private static DocumentReference ponerNombre(@NonNull WriteBatch lote, @NonNull DocumentReference paso,
                                                 @NonNull Cuadrilla c) {
        DocumentReference ref = paso.collection("cuadrillas").document(c.id);
        lote.set(ref, Collections.singletonMap("nombre", c.nombre), SetOptions.merge());
        return ref;
    }

    @Override
    public void guardar(@NonNull String idPaso, @NonNull String idCuadrilla, @NonNull Cambios cambios,
                        @NonNull Respuesta<EstadoGuardado> respuesta) {
        if (sinSesion(respuesta)) return;
        if (cambios.ninguno()) {
            respuesta.bien(EstadoGuardado.SINCRONIZADO);
            return;
        }
        DocumentReference cuadrilla = cuadrilla(idPaso, idCuadrilla);
        CollectionReference costaleros = cuadrilla.collection("costaleros");
        WriteBatch lote = db.get().batch();
        for (String id : cambios.borrados) lote.delete(costaleros.document(id));
        for (Costalero c : cambios.cambiados) {
            lote.set(costaleros.document(c.getId()), Mapeo.documento(c), SetOptions.merge());
        }
        apuntarEnsayo(lote, cuadrilla.collection("ensayos"), cambios.antes, cambios.ahora);
        confirmar(lote.commit(), respuesta);
    }

    private static void apuntarEnsayo(@NonNull WriteBatch lote, @NonNull CollectionReference ensayos,
                                      @Nullable Ensayo antes, @Nullable Ensayo ahora) {
        if (antes != null && (ahora == null || !ahora.fecha.equals(antes.fecha))) {
            lote.delete(ensayos.document(antes.fecha));
            antes = null;
        }
        if (ahora == null || ahora.igualQue(antes)) return;
        DocumentReference ref = ensayos.document(ahora.fecha);
        lote.set(ref, Mapeo.documento(antes, ahora), SetOptions.merge());
        if (antes == null) return;
        List<String> quitados = new ArrayList<>(antes.presentes());
        quitados.removeAll(ahora.presentes());
        if (!quitados.isEmpty()) lote.update(ref, "presentes", FieldValue.arrayRemove(quitados.toArray()));
    }

    // ------------------------------------------------------------------ Borrado

    @Override
    public void eliminar(@NonNull String idPaso, @NonNull Respuesta<Void> respuesta) {
        if (idPaso.contains("/")) { // de otro: no se borra, se deja de ver
            dejar(idPaso, respuesta);
            return;
        }
        if (sinSesion(respuesta) || sinRed(respuesta)) return;
        Task<List<DocumentReference>> invitaciones = siSePuede(invitaciones().whereEqualTo("paso", idPaso).get(Source.SERVER)
                .continueWith(t -> referencias(t.getResult())));
        borrar(Tasks.whenAllSuccess(invitaciones, documentosDePaso(pasos().document(idPaso)))
                .continueWith(t -> juntar(t.getResult())), respuesta);
    }

    @Override
    public void eliminarCuadrilla(@NonNull String idPaso, @NonNull String idCuadrilla,
                                  @NonNull Respuesta<Void> respuesta) {
        if (sinSesion(respuesta) || sinRed(respuesta)) return;
        borrar(documentosDeCuadrilla(cuadrilla(idPaso, idCuadrilla)), respuesta);
    }

    @Override
    public void eliminarTodo(@NonNull Respuesta<Void> respuesta) {
        if (sinSesion(respuesta) || sinRed(respuesta)) return;
        String yo = uid.get();
        // Primero se sale de los pasos de otros y se borran sus códigos; lo suyo, al final
        Task<List<DocumentReference>> deOtros = siSePuede(compartidos().get(Source.SERVER).continueWith(t -> {
            List<DocumentReference> refs = new ArrayList<>();
            for (DocumentSnapshot d : t.getResult()) {
                String dueno = Mapeo.texto(d, "propietario");
                String paso = Mapeo.texto(d, "paso");
                if (esId(dueno) && esId(paso)) {
                    refs.add(refPaso(dueno + "/" + paso).collection("miembros").document(yo));
                }
                refs.add(d.getReference());
            }
            return refs;
        }));
        Task<List<DocumentReference>> invitaciones = siSePuede(invitaciones().get(Source.SERVER)
                .continueWith(t -> referencias(t.getResult())));
        Task<List<DocumentReference>> propios = documentosDentroDe(db.get().collection("usuarios").document(yo),
                FirestorePasos::documentosDePaso, "pasos");
        borrar(Tasks.whenAllSuccess(deOtros, invitaciones, propios).continueWith(t -> juntar(t.getResult())),
                respuesta);
    }

    /**
     * Lo que acompaña a un paso (códigos, quién se ha unido, pasos de otros). Si las reglas no dejan
     * leerlo es que no puede existir, y no debe impedir borrar lo demás.
     */
    private static Task<List<DocumentReference>> siSePuede(@NonNull Task<List<DocumentReference>> tarea) {
        return tarea.continueWithTask(t -> !t.isSuccessful() && Errores.esPermiso(t.getException())
                ? Tasks.forResult(new ArrayList<>()) : t);
    }

    /** Las invitaciones de esta cuenta. Las reglas solo dejan listar las propias. */
    private Query invitaciones() {
        return db.get().collection("invitaciones").whereEqualTo("propietario", uid.get());
    }

    @NonNull
    private static List<DocumentReference> referencias(@NonNull QuerySnapshot lista) {
        List<DocumentReference> refs = new ArrayList<>();
        for (DocumentSnapshot d : lista) refs.add(d.getReference());
        return refs;
    }

    @NonNull
    private static List<DocumentReference> juntar(@NonNull List<Object> listas) {
        List<DocumentReference> todas = new ArrayList<>();
        for (Object l : listas) {
            for (Object r : (List<?>) l) todas.add((DocumentReference) r);
        }
        return todas;
    }

    private void borrar(@NonNull Task<List<DocumentReference>> documentos, @NonNull Respuesta<Void> respuesta) {
        documentos.continueWithTask(t -> borrarPorLotes(t.getResult(), 0))
                .addOnSuccessListener(nada -> respuesta.bien(null))
                .addOnFailureListener(e -> respuesta.error(Errores.de(e)));
    }

    private static Task<List<DocumentReference>> documentosDePaso(@NonNull DocumentReference paso) {
        // Quien se había unido deja de tener acceso antes de que desaparezca nada
        Task<List<DocumentReference>> miembros = siSePuede(paso.collection("miembros").get(Source.SERVER)
                .continueWith(t -> referencias(t.getResult())));
        Task<List<DocumentReference>> resto = documentosDentroDe(paso, FirestorePasos::documentosDeCuadrilla, "cuadrillas");
        return Tasks.whenAllSuccess(miembros, resto).continueWith(t -> {
            List<DocumentReference> refs = new ArrayList<>(miembros.getResult());
            refs.addAll(resto.getResult()); // el paso, el último
            return refs;
        });
    }

    private static Task<List<DocumentReference>> documentosDeCuadrilla(@NonNull DocumentReference cuadrilla) {
        return documentosDentroDe(cuadrilla, d -> Tasks.forResult(Collections.singletonList(d)),
                "costaleros", "ensayos");
    }

    private interface Contenido {
        Task<List<DocumentReference>> de(DocumentReference documento);
    }

    /**
     * Firestore no borra las subcolecciones al borrar un documento, así que hay que reunirlas.
     * El que las contiene va el último: si algo falla a medias, sigue ahí y se puede repetir.
     */
    private static Task<List<DocumentReference>> documentosDentroDe(
            @NonNull DocumentReference raiz, @NonNull Contenido contenido, @NonNull String... colecciones) {
        List<Task<QuerySnapshot>> listas = new ArrayList<>();
        for (String coleccion : colecciones) listas.add(raiz.collection(coleccion).get(Source.SERVER));
        return Tasks.<QuerySnapshot>whenAllSuccess(listas)
                .continueWithTask(t -> {
                    List<Task<List<DocumentReference>>> tareas = new ArrayList<>();
                    for (QuerySnapshot lista : t.getResult()) {
                        for (DocumentSnapshot d : lista) tareas.add(contenido.de(d.getReference()));
                    }
                    return Tasks.<List<DocumentReference>>whenAllSuccess(tareas);
                })
                .continueWith(t -> {
                    List<DocumentReference> refs = new ArrayList<>();
                    for (List<DocumentReference> unas : t.getResult()) refs.addAll(unas);
                    refs.add(raiz);
                    return refs;
                });
    }

    private Task<Void> borrarPorLotes(@NonNull List<DocumentReference> refs, int desde) {
        if (desde >= refs.size()) return Tasks.forResult(null);
        int hasta = Math.min(refs.size(), desde + MAX_POR_LOTE);
        WriteBatch lote = db.get().batch();
        for (DocumentReference ref : refs.subList(desde, hasta)) lote.delete(ref);
        return lote.commit().continueWithTask(t -> {
            t.getResult(); // relanza el error, si lo hubo
            return borrarPorLotes(refs, hasta);
        });
    }

    // ---------------------------------------------------------------- Compartir

    @Override
    public void invitar(@NonNull Paso paso, @NonNull String miNombre, @NonNull Respuesta<Invitacion> respuesta) {
        if (sinSesion(respuesta) || sinRed(respuesta)) return;
        if (paso.esCompartido()) {
            respuesta.error(R.string.compartir_solo_dueno);
            return;
        }
        crearInvitacion(paso, miNombre, 2, respuesta);
    }

    private void crearInvitacion(Paso paso, String miNombre, int intentos, Respuesta<Invitacion> respuesta) {
        Invitacion inv = new Invitacion(Invitacion.codigoNuevo(), uid.get(), miNombre, paso.getIdDocumento(),
                paso.getPaso(), System.currentTimeMillis() + Invitacion.VALIDEZ_MS);
        Map<String, Object> doc = new HashMap<>();
        doc.put("propietario", inv.propietario);
        doc.put("propietarioNombre", inv.propietarioNombre);
        doc.put("paso", inv.paso);
        doc.put("nombrePaso", inv.nombrePaso);
        doc.put("caduca", new Timestamp(new Date(inv.caduca)));
        enServidor(db.get().collection("invitaciones").document(inv.codigo).set(doc))
                .addOnSuccessListener(nada -> respuesta.bien(inv))
                .addOnFailureListener(e -> {
                    // Un código que ya existía cuenta como cambiar el de otro y se rechaza: se prueba otro
                    if (intentos > 1 && Errores.esPermiso(e)) crearInvitacion(paso, miNombre, intentos - 1, respuesta);
                    else respuesta.error(Errores.de(e));
                });
    }

    @Override
    public void miembros(@NonNull String idPaso, @NonNull Respuesta<List<Miembro>> respuesta) {
        if (sinSesion(respuesta)) return;
        leer(o -> refPaso(idPaso).collection("miembros").get(o))
                .addOnFailureListener(e -> respuesta.error(Errores.de(e)))
                .addOnSuccessListener(lista -> {
                    List<Miembro> gente = new ArrayList<>();
                    for (DocumentSnapshot d : lista) gente.add(new Miembro(d.getId(), Mapeo.texto(d, "nombre")));
                    Collections.sort(gente, (a, b) -> Textos.normalizar(a.nombre).compareTo(Textos.normalizar(b.nombre)));
                    respuesta.bien(gente);
                });
    }

    @Override
    public void quitarMiembro(@NonNull String idPaso, @NonNull String uidMiembro, @NonNull Respuesta<Void> respuesta) {
        if (sinSesion(respuesta) || sinRed(respuesta)) return;
        enServidor(refPaso(idPaso).collection("miembros").document(uidMiembro).delete())
                .addOnSuccessListener(nada -> respuesta.bien(null))
                .addOnFailureListener(e -> respuesta.error(Errores.de(e)));
    }

    @Override
    public void verInvitacion(@NonNull String codigo, @NonNull Respuesta<Invitacion> respuesta) {
        if (sinSesion(respuesta) || sinRed(respuesta)) return;
        Tasks.withTimeout(db.get().collection("invitaciones").document(codigo).get(Source.SERVER),
                        ESPERA_LECTURA_S, TimeUnit.SECONDS)
                .addOnFailureListener(e -> respuesta.error(Errores.esPermiso(e)
                        ? R.string.invitacion_no_existe : Errores.de(e)))
                .addOnSuccessListener(d -> {
                    Timestamp caduca = d.getTimestamp("caduca");
                    String dueno = Mapeo.texto(d, "propietario");
                    String paso = Mapeo.texto(d, "paso");
                    if (!d.exists() || caduca == null || !esId(dueno) || !esId(paso)) {
                        respuesta.error(R.string.invitacion_no_existe);
                    } else if (caduca.toDate().getTime() < System.currentTimeMillis()) {
                        respuesta.error(R.string.invitacion_caducada);
                    } else if (dueno.equals(uid.get())) {
                        respuesta.error(R.string.invitacion_propia);
                    } else {
                        Invitacion inv = new Invitacion(codigo, dueno, Mapeo.texto(d, "propietarioNombre"), paso,
                                Mapeo.texto(d, "nombrePaso"), caduca.toDate().getTime());
                        compartidos().document(claveCompartido(inv.idCompartido())).get(Source.SERVER)
                                .addOnFailureListener(e -> respuesta.bien(inv))
                                .addOnSuccessListener(ya -> {
                                    if (ya.exists()) respuesta.error(R.string.invitacion_ya_unido);
                                    else respuesta.bien(inv);
                                });
                    }
                });
    }

    @Override
    public void unirse(@NonNull Invitacion inv, @NonNull String miNombre, @NonNull Respuesta<Void> respuesta) {
        if (sinSesion(respuesta) || sinRed(respuesta)) return;
        WriteBatch lote = db.get().batch();
        Map<String, Object> miembro = new HashMap<>();
        miembro.put("codigo", inv.codigo);
        miembro.put("nombre", miNombre);
        miembro.put("desde", FieldValue.serverTimestamp());
        lote.set(refPaso(inv.idCompartido()).collection("miembros").document(uid.get()), miembro);
        Map<String, Object> entrada = new HashMap<>();
        entrada.put("propietario", inv.propietario);
        entrada.put("propietarioNombre", inv.propietarioNombre);
        entrada.put("paso", inv.paso);
        entrada.put("nombrePaso", inv.nombrePaso);
        entrada.put("desde", FieldValue.serverTimestamp());
        lote.set(compartidos().document(claveCompartido(inv.idCompartido())), entrada);
        enServidor(lote.commit())
                .addOnSuccessListener(nada -> respuesta.bien(null))
                .addOnFailureListener(e -> respuesta.error(Errores.esPermiso(e)
                        ? R.string.invitacion_no_existe : Errores.de(e)));
    }

    @Override
    public void dejar(@NonNull String idPaso, @NonNull Respuesta<Void> respuesta) {
        if (sinSesion(respuesta) || sinRed(respuesta)) return;
        if (!idPaso.contains("/")) {
            respuesta.error(R.string.error_permiso);
            return;
        }
        WriteBatch lote = db.get().batch();
        lote.delete(refPaso(idPaso).collection("miembros").document(uid.get()));
        lote.delete(compartidos().document(claveCompartido(idPaso)));
        enServidor(lote.commit())
                .addOnSuccessListener(nada -> respuesta.bien(null))
                .addOnFailureListener(e -> respuesta.error(Errores.de(e)));
    }

    /** Lo que solo tiene sentido si lo confirma el servidor, con un tope de espera. */
    private static <T> Task<T> enServidor(@NonNull Task<T> tarea) {
        return Tasks.withTimeout(tarea, ESPERA_LECTURA_S * 2L, TimeUnit.SECONDS);
    }

    // ---------------------------------------------------------------- Auxiliares

    private CollectionReference pasos() {
        return db.get().collection("usuarios").document(uid.get()).collection("pasos");
    }

    private DocumentReference cuadrilla(@NonNull String idPaso, @NonNull String idCuadrilla) {
        return refPaso(idPaso).collection("cuadrillas").document(idCuadrilla);
    }

    /** El documento de un paso: propio ("id") o compartido por otro capataz ("dueño/id"). */
    private DocumentReference refPaso(@NonNull String idPaso) {
        int barra = idPaso.indexOf('/');
        if (barra < 0) return pasos().document(idPaso);
        return db.get().collection("usuarios").document(idPaso.substring(0, barra))
                .collection("pasos").document(idPaso.substring(barra + 1));
    }

    private CollectionReference compartidos() {
        return db.get().collection("usuarios").document(uid.get()).collection("compartidos");
    }

    /** "dueño_paso": el documento en "compartidos" no puede llevar barras. */
    @NonNull
    private static String claveCompartido(@NonNull String idCompartido) {
        return idCompartido.replace('/', '_');
    }

    /** El paso con su dueño, si no es de esta cuenta. */
    @NonNull
    private Paso pasoDe(@NonNull DocumentSnapshot d, @NonNull String nombreDueno) {
        Paso p = Mapeo.paso(d);
        DocumentReference usuario = d.getReference().getParent().getParent();
        if (usuario != null && !usuario.getId().equals(uid.get())) p.setPropietario(usuario.getId(), nombreDueno);
        return p;
    }

    @NonNull
    private static List<Cuadrilla> aCuadrillas(@NonNull QuerySnapshot lista) {
        List<Cuadrilla> cuadrillas = new ArrayList<>();
        for (DocumentSnapshot d : lista) cuadrillas.add(Mapeo.cuadrilla(d, cuadrillas.size() + 1));
        return cuadrillas;
    }

    private interface Lectura<T> {
        Task<T> desde(Source origen);
    }

    /** Primero el servidor; si no hay red o tarda demasiado, la copia guardada en el teléfono. */
    private <T> Task<T> leer(@NonNull Lectura<T> lectura) {
        if (!hayRed.get()) return lectura.desde(Source.CACHE);
        return Tasks.withTimeout(lectura.desde(Source.SERVER), ESPERA_LECTURA_S, TimeUnit.SECONDS)
                .continueWithTask(t -> !t.isSuccessful() && Errores.esDeConexion(t.getException())
                        ? lectura.desde(Source.CACHE) : t);
    }

    /**
     * Firestore guarda en el teléfono al momento pero solo confirma cuando responde el servidor.
     * Para no dejar la pantalla esperando sin cobertura, a los pocos segundos se da por guardado.
     */
    private void confirmar(@NonNull Task<Void> escritura, @NonNull Respuesta<EstadoGuardado> respuesta) {
        boolean[] respondido = {false};
        Runnable plazo = () -> {
            if (respondido[0]) return;
            respondido[0] = true;
            respuesta.bien(EstadoGuardado.PENDIENTE);
        };
        principal.postDelayed(plazo, hayRed.get() ? ESPERA_ESCRITURA_MS : 0);
        escritura.addOnCompleteListener(t -> {
            principal.removeCallbacks(plazo);
            if (respondido[0]) return;
            respondido[0] = true;
            if (t.isSuccessful()) respuesta.bien(EstadoGuardado.SINCRONIZADO);
            else respuesta.error(Errores.de(t.getException()));
        });
    }

    private boolean sinSesion(@NonNull Respuesta<?> respuesta) {
        if (uid.get() != null) return false;
        respuesta.error(R.string.error_sesion_caducada);
        return true;
    }

    private boolean sinRed(@NonNull Respuesta<?> respuesta) {
        if (hayRed.get()) return false;
        respuesta.error(R.string.error_necesita_conexion);
        return true;
    }
}
