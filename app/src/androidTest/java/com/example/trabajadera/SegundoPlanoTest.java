package com.example.trabajadera;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.os.Parcel;

import androidx.annotation.NonNull;
import androidx.core.util.Consumer;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.SavedStateHandle;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.CrearPaso.Costaleros.FichaCostaleroDialog;
import com.example.trabajadera.CrearPaso.Costaleros.NuevoCostaleroDialog;
import com.example.trabajadera.PasarLista.EditarPasoViewModel;
import com.example.trabajadera.PasarLista.MapaViewModel;
import com.example.trabajadera.logica.EditorMapa;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.HashMap;
import java.util.Map;

/**
 * Android cierra la app para ahorrar memoria y el capataz vuelve con algo a medias. La base de datos
 * se lee otra vez, puede tardar, y otro teléfono puede haber guardado mientras tanto.
 */
@RunWith(AndroidJUnit4.class)
public class SegundoPlanoTest extends PruebaDePantalla {

    @Test
    public void altaAntesDeTenerLaLista_noQuitaALosDemas() {
        String paso = ponerPaso();
        pasos.malaCobertura = true;
        entrarConSesion();
        fila("Gran Poder").perform(click());
        // El panel que estaba abierto sale solo al volver, aunque la lista todavía no haya llegado
        enLaPantalla(fm -> NuevoCostaleroDialog.conHuecos(5).show(fm, NuevoCostaleroDialog.CLAVE));
        escribir(R.id.nombre, "Rafa");
        escribir(R.id.apellidos, "Sanz");
        escribir(R.id.altura, "175");
        pulsarBoton(R.id.botonGuardar);
        enElHiloPrincipal(pasos::llegarDatos);
        seVe("Presentes: 1 de 4");
        pulsarBoton(R.id.botonGuardar);
        assertEquals(4, pasos.cuadrilla(paso).costaleros.size());
        assertEquals("Rafa Sanz", vinieron(paso, hoy()));
    }

    @Test
    public void correccionAntesDeTenerElMapa_noSePierde() {
        String paso = ponerPaso();
        ponerEnsayo(paso, "2020-01-10", "Ana");
        pasos.malaCobertura = true;
        entrarConSesion();
        menuDelPaso(R.string.ver_mapa);
        enLaPantalla(fm -> FichaCostaleroDialog.abrir(fm, guardado(paso, "Ana")));
        escribir(R.id.altura, "182");
        pulsarBoton(R.id.botonGuardar);
        enElHiloPrincipal(pasos::llegarDatos);
        onView(enElMapa("Puesto 1, Ana Ruiz, 182 cm")).check(matches(isDisplayed()));
    }

    @Test
    public void enLaLista_valeLoMarcadoAquiYLoGuardadoEnOtroTelefono() {
        String paso = ponerPaso();
        enElHiloPrincipal(() -> {
            SavedStateHandle estado = argumentos(paso);
            EditarPasoViewModel antes = new EditarPasoViewModel(estado);
            antes.cambiarAsistencia(antes.lista().getValue().get(0)); // Ana

            Costalero rafa = new Costalero("Rafa", "Sanz", 175);
            pasos.cuadrilla(paso).costaleros.put(rafa.getId(), rafa);
            guardado(paso, "Pepe").corregir(new Costalero("Pepe", "Vela", 165));
            ponerEnsayo(paso, hoy(), "Luis");

            EditarPasoViewModel despues = new EditarPasoViewModel(trasCerrarse(estado));
            assertTrue(despues.hayCambios());
            despues.guardar();
        });
        assertEquals("Ana Ruiz, Luis Gil", vinieron(paso, hoy()));
        assertEquals(4, pasos.cuadrilla(paso).costaleros.size());
        assertEquals(165, guardado(paso, "Pepe").getAltura(), 0);
    }

    @Test
    public void enElMapa_valeElCambioDeAquiYLaCorreccionDeOtroTelefono() {
        String paso = ponerPaso();
        ponerEnsayo(paso, hoy(), "Ana", "Luis", "Pepe");
        enElHiloPrincipal(() -> {
            SavedStateHandle estado = argumentos(paso);
            MapaViewModel antes = new MapaViewModel(estado);
            antes.guardar(); // los tres tienen ya su puesto
            EditorMapa mapa = antes.estado().getValue().datos;
            mapa.tocar(mapa.cuadrante().celda(1));
            mapa.tocar(mapa.cuadrante().celda(2));
            antes.marcarTocado();

            guardado(paso, "Pepe").corregir(new Costalero("Pepe", "Vela", 165));

            new MapaViewModel(trasCerrarse(estado)).guardar();
        });
        assertEquals(2, guardado(paso, "Ana").getPosicionAbs());
        assertEquals(1, guardado(paso, "Luis").getPosicionAbs());
        assertEquals(165, guardado(paso, "Pepe").getAltura(), 0);
    }

    @Test
    public void volverAtrasMientrasSeLee_avisaDeQueHayAlgoAMedias() {
        String paso = ponerPaso();
        enElHiloPrincipal(() -> {
            SavedStateHandle estado = argumentos(paso);
            EditarPasoViewModel antes = new EditarPasoViewModel(estado);
            antes.marcarTodos(true);
            pasos.malaCobertura = true;
            EditarPasoViewModel despues = new EditarPasoViewModel(trasCerrarse(estado));
            assertTrue(despues.hayCambios());
            pasos.llegarDatos();
            assertEquals(3, despues.presentes());
        });
    }

    private static void enElHiloPrincipal(@NonNull Runnable accion) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(accion);
    }

    /** Con los diálogos que cuelgan de la pantalla que se está viendo. */
    private void enLaPantalla(@NonNull Consumer<FragmentManager> accion) {
        pantalla.onActivity(a -> accion.accept(((FragmentActivity) a).getSupportFragmentManager()
                .findFragmentById(R.id.contenedorFragmentos).getChildFragmentManager()));
    }

    private static SavedStateHandle argumentos(@NonNull String idPaso) {
        Map<String, Object> argumentos = new HashMap<>();
        argumentos.put("idPaso", idPaso);
        argumentos.put("idCuadrilla", "cuadrilla_1");
        return new SavedStateHandle(argumentos);
    }

    /** Lo único que queda cuando Android cierra la app: una copia de lo que se guardó en ese momento. */
    @SuppressWarnings("unchecked")
    private static SavedStateHandle trasCerrarse(@NonNull SavedStateHandle estado) {
        Map<String, Object> guardado = new HashMap<>();
        for (String clave : estado.keys()) guardado.put(clave, estado.get(clave));
        Parcel copia = Parcel.obtain();
        copia.writeMap(guardado);
        copia.setDataPosition(0);
        Map<String, Object> recuperado = copia.readHashMap(SegundoPlanoTest.class.getClassLoader());
        copia.recycle();
        return new SavedStateHandle(recuperado);
    }
}
