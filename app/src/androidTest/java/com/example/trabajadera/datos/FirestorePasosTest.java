package com.example.trabajadera.datos;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.PasarLista.Paso;
import com.example.trabajadera.R;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Guardar y leer de verdad con Firestore, como en un ensayo sin cobertura. Usa un proyecto
 * inventado y con la red cortada: es imposible que llegue a los datos reales.
 */
@RunWith(AndroidJUnit4.class)
public class FirestorePasosTest {

    private static final String CUADRILLA = "cuadrilla_1";

    private FirebaseApp app;
    private FirestorePasos pasos;

    @Before
    public void preparar() throws Exception {
        Context contexto = InstrumentationRegistry.getInstrumentation().getTargetContext();
        app = FirebaseApp.initializeApp(contexto, new FirebaseOptions.Builder()
                .setProjectId("demo-prueba").setApplicationId("1:1:android:1").setApiKey("ficticia").build(), "prueba");
        Tasks.await(db().clearPersistence());
        Tasks.await(db().disableNetwork());
        pasos = new FirestorePasos(this::db, () -> "uid", () -> false);
    }

    @After
    public void limpiar() throws Exception {
        FirebaseFirestore db = db();
        Tasks.await(db.terminate());
        Tasks.await(db.clearPersistence());
        app.delete();
    }

    private FirebaseFirestore db() {
        return FirebaseFirestore.getInstance(app);
    }

    @Test
    public void sinCobertura_seCreaYSeVuelveALeerIgual() throws Exception {
        Costalero ana = new Costalero("Ana", "Ruiz", 180.5);
        ana.setSuplementos(1.5);
        ana.ponerEn(0, 1, 2);
        Paso paso = paso();
        assertEquals(EstadoGuardado.PENDIENTE,
                crear(paso, Arrays.asList(Collections.singletonList(ana), new ArrayList<>())));

        List<Paso> lista = pedir(pasos::escuchar);
        assertEquals(1, lista.size());
        assertEquals("Gran Poder", lista.get(0).getPaso());
        assertEquals(7, lista.get(0).getTrabajaderas());

        List<Cuadrilla> cuadrillas = pedir(r -> pasos.cuadrillas(paso.getId(), r));
        assertEquals(2, cuadrillas.size());
        DatosCuadrilla datos = pedir(r -> pasos.cargar(paso.getId(), cuadrillas.get(0).id, r));
        assertEquals(1, datos.costaleros.size());
        assertTrue(ana.igualQue(datos.costaleros.get(0)));
    }

    @Test
    public void guardar_cambiaAUnosYBorraAOtros() throws Exception {
        Costalero ana = new Costalero("Ana", "Ruiz", 180);
        Costalero luis = new Costalero("Luis", "Gil", 170);
        Paso paso = paso();
        crear(paso, Collections.singletonList(Arrays.asList(ana, luis)));

        ana.setAsistencia(true);
        guardar(paso, new Cambios(Collections.singletonList(ana), Collections.singletonList(luis.getId()), null, null));
        DatosCuadrilla datos = pedir(r -> pasos.cargar(paso.getId(), CUADRILLA, r));
        assertEquals(1, datos.costaleros.size());
        assertTrue(datos.costaleros.get(0).isAsistencia());
        assertTrue(datos.ensayos.isEmpty());
    }

    @Test
    public void dosTelefonosPasandoLista_seSumanLosQueMarcaCadaUno() throws Exception {
        Costalero ana = new Costalero("Ana", "Ruiz", 180);
        Costalero luis = new Costalero("Luis", "Gil", 170);
        Paso paso = paso();
        crear(paso, Collections.singletonList(Arrays.asList(ana, luis)));

        // Los dos abrieron la lista antes de que hubiera nada guardado
        guardar(paso, Cambios.deEnsayo(null, ensayo("2026-12-08", ana.conAsistencia(true), luis)));
        guardar(paso, Cambios.deEnsayo(null, ensayo("2026-12-08", ana, luis.conAsistencia(true))));
        assertEquals(new HashSet<>(Arrays.asList(ana.getId(), luis.getId())), historial(paso).get(0).presentes());
    }

    @Test
    public void corregirUnEnsayo_desmarcaYOlvidaAQuienYaNoEsta() throws Exception {
        Costalero ana = new Costalero("Ana", "Ruiz", 180).conAsistencia(true);
        Costalero luis = new Costalero("Luis", "Gil", 170).conAsistencia(true);
        Costalero pepe = new Costalero("Pepe", "Vela", 160).conAsistencia(true);
        Paso paso = paso();
        crear(paso, Collections.singletonList(Arrays.asList(ana, luis, pepe)));
        Ensayo todos = ensayo("2026-12-08", ana, luis, pepe);
        guardar(paso, Cambios.deEnsayo(null, todos));

        Ensayo corregido = ensayo("2026-12-08", ana, luis.conAsistencia(false));
        guardar(paso, Cambios.deEnsayo(todos, corregido));
        List<Ensayo> ensayos = historial(paso);
        assertEquals(1, ensayos.size());
        assertTrue(corregido.igualQue(ensayos.get(0)));
    }

    @Test
    public void cambiarDeDiaOQuitarATodos_noDejaElEnsayoAntiguo() throws Exception {
        Costalero ana = new Costalero("Ana", "Ruiz", 180).conAsistencia(true);
        Paso paso = paso();
        crear(paso, Collections.singletonList(Collections.singletonList(ana)));
        Ensayo martes = ensayo("2026-12-08", ana);
        Ensayo lunes = ensayo("2026-12-07", ana);
        guardar(paso, Cambios.deEnsayo(null, martes));
        guardar(paso, Cambios.deEnsayo(martes, lunes));
        assertEquals(1, historial(paso).size());
        assertTrue(lunes.igualQue(historial(paso).get(0)));

        guardar(paso, Cambios.deEnsayo(lunes, null));
        assertTrue(historial(paso).isEmpty());
    }

    @Test
    public void elUltimoEnsayo_nuncaEsUnoConFechaFutura() throws Exception {
        Costalero ana = new Costalero("Ana", "Ruiz", 180).conAsistencia(true);
        Paso paso = paso();
        crear(paso, Collections.singletonList(Collections.singletonList(ana)));
        for (String dia : new String[]{"2020-01-03", "2999-01-01", "2020-01-10"}) {
            guardar(paso, Cambios.deEnsayo(null, ensayo(dia, ana)));
        }
        DatosCuadrilla datos = pedir(r -> pasos.cargar(paso.getId(), CUADRILLA, r));
        assertEquals(2, datos.ensayos.size()); // el del año 2999 no está
        assertEquals("2020-01-10", datos.ensayos.get(0).fecha);

        List<Ensayo> todos = historial(paso);
        assertEquals(3, todos.size());
        assertEquals("2020-01-03", todos.get(2).fecha);
    }

    @Test
    public void editarElPaso_noTocaCostalerosNiEnsayos() throws Exception {
        Costalero ana = new Costalero("Ana", "Ruiz", 180).conAsistencia(true);
        Paso paso = paso();
        crear(paso, Collections.singletonList(Collections.singletonList(ana)));
        guardar(paso, Cambios.deEnsayo(null, ensayo("2026-12-08", ana)));

        Paso editado = paso.copia();
        editado.setPaso("Señor del Gran Poder");
        editado.setTrabajaderas(5);
        pedir((Respuesta<EstadoGuardado> r) -> pasos.editar(editado, Arrays.asList(
                new Cuadrilla(CUADRILLA, "Los de abajo", 5), Cuadrilla.nueva(2)), r));

        assertEquals("Señor del Gran Poder", pedir(pasos::escuchar).get(0).getPaso());
        List<Cuadrilla> cuadrillas = pedir(r -> pasos.cuadrillas(paso.getId(), r));
        assertEquals(2, cuadrillas.size());
        assertEquals("Los de abajo", cuadrillas.get(0).nombre);
        DatosCuadrilla datos = pedir(r -> pasos.cargarHistorial(paso.getId(), CUADRILLA, r));
        assertEquals(5, datos.paso.getTrabajaderas());
        assertTrue(ana.igualQue(datos.costaleros.get(0)));
        assertEquals(1, datos.ensayos.size());
    }

    @Test
    public void datosDeLaVersionAnterior_seSiguenLeyendo() throws Exception {
        DocumentReference ref = db().document("usuarios/uid/pasos/viejo");
        Map<String, Object> paso = new HashMap<>();
        paso.put("id", null);
        paso.put("paso", "Antiguo");
        ref.set(paso); // sin trabajaderas ni costaleros
        ref.collection("cuadrillas").document("cuadrilla_1").set(Collections.singletonMap("nombre", "Cuadrilla 1"));
        Map<String, Object> costalero = new HashMap<>();
        costalero.put("nombre", "Pepe");
        costalero.put("apellido", "Vela");
        costalero.put("altura", 165L); // entero, en vez de decimal
        costalero.put("alturaTotal", 166.5);
        ref.collection("cuadrillas/cuadrilla_1/costaleros").document("c1").set(costalero);

        DatosCuadrilla datos = pedir(r -> pasos.cargar("viejo", "cuadrilla_1", r));
        assertEquals("Antiguo", datos.paso.getPaso());
        assertEquals(0, datos.paso.getTrabajaderas());
        assertEquals(165, datos.costaleros.get(0).getAltura(), 0);
        assertEquals(Costalero.SIN_PUESTO, datos.costaleros.get(0).getPosicionAbs());
    }

    @Test
    public void sinCobertura_noSeBorraAMedias() throws Exception {
        assertEquals(R.string.error_necesita_conexion, pedirFallo((Respuesta<Void> r) -> pasos.eliminar("x", r)));
        assertEquals(R.string.error_necesita_conexion,
                pedirFallo((Respuesta<Void> r) -> pasos.eliminarCuadrilla("x", CUADRILLA, r)));
        assertEquals(R.string.error_necesita_conexion, pedirFallo(pasos::eliminarTodo));
    }

    @Test
    public void alCerrarLaSesion_noQuedaNadaEnElTelefono() throws Exception {
        crear(paso(), Collections.singletonList(new ArrayList<>()));
        Suscripcion[] escucha = new Suscripcion[1];
        pedir((Respuesta<List<Paso>> r) -> escucha[0] = pasos.escuchar(r));

        // Lo mismo que hace FirebaseSesion.salir, con la lista de pasos todavía abierta
        FirebaseFirestore vieja = db();
        Tasks.await(vieja.terminate());
        Tasks.await(vieja.clearPersistence());
        escucha[0].cancelar();

        Tasks.await(db().disableNetwork());
        assertEquals(R.string.error_sin_datos_guardados, pedirFallo(pasos::escuchar));
    }

    private EstadoGuardado crear(Paso paso, List<List<Costalero>> cuadrillas) throws Exception {
        return pedir((Respuesta<EstadoGuardado> r) -> pasos.crear(paso, cuadrillas, r));
    }

    private void guardar(Paso paso, Cambios cambios) throws Exception {
        pedir((Respuesta<EstadoGuardado> r) -> pasos.guardar(paso.getId(), CUADRILLA, cambios, r));
    }

    private List<Ensayo> historial(Paso paso) throws Exception {
        DatosCuadrilla datos = pedir(r -> pasos.cargarHistorial(paso.getId(), CUADRILLA, r));
        return datos.ensayos;
    }

    private static Ensayo ensayo(String fecha, Costalero... gente) {
        return Ensayo.de(fecha, 1, Arrays.asList(gente));
    }

    private static Paso paso() {
        Paso p = new Paso();
        p.setPaso("Gran Poder");
        p.setHermandad("El Gran Poder");
        p.setCiudad("Sevilla");
        p.setCapataz("Manuel");
        p.setTipoPaso("Misterio");
        p.setTrabajaderas(7);
        p.setCostaleros(40);
        return p;
    }

    // ---------------------------------------------- Esperar la respuesta, que llega por el hilo principal

    @SuppressWarnings("unchecked")
    private static <T> T pedir(@NonNull Consumer<Respuesta<T>> operacion) throws Exception {
        Object[] r = esperar((Consumer<Respuesta<Object>>) (Consumer<?>) operacion);
        assertEquals("Ha fallado", 0, r[1]);
        return (T) r[0];
    }

    @SuppressWarnings("unchecked")
    private static <T> int pedirFallo(@NonNull Consumer<Respuesta<T>> operacion) throws Exception {
        return (int) esperar((Consumer<Respuesta<Object>>) (Consumer<?>) operacion)[1];
    }

    private static Object[] esperar(Consumer<Respuesta<Object>> operacion) throws Exception {
        BlockingQueue<Object[]> buzon = new LinkedBlockingQueue<>();
        new Handler(Looper.getMainLooper()).post(() -> operacion.accept(new Respuesta<Object>() {
            @Override public void bien(Object resultado) { buzon.add(new Object[]{resultado, 0}); }
            @Override public void error(int mensaje) { buzon.add(new Object[]{null, mensaje}); }
        }));
        Object[] r = buzon.poll(15, TimeUnit.SECONDS);
        if (r == null) throw new AssertionError("Sin respuesta");
        return r;
    }
}
