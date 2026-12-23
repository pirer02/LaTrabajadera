package com.example.trabajadera;

import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;

import androidx.core.content.ContextCompat;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.PasarLista.Paso;
import com.example.trabajadera.datos.Ensayo;
import com.example.trabajadera.datos.Miembro;
import com.example.trabajadera.datos.Tramo;
import com.example.trabajadera.falsos.PasosFalsos;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import com.example.trabajadera.Premium.AnunciosAdMob;
import com.example.trabajadera.datos.Dependencias;

/**
 * No es una prueba: abre la app con un paso de ejemplo completo y la deja abierta unos minutos, para
 * mirarla o hacer capturas (las de Google Play salen de aquí). Solo corre si se pide:
 * am instrument -e escaparate si -e class com.example.trabajadera.Escaparate ...
 */
@RunWith(AndroidJUnit4.class)
public class Escaparate extends PruebaDePantalla {

    private static final String[] NOMBRES = {"Antonio", "Manuel", "José", "Francisco", "Juan", "David",
            "Javier", "Daniel", "Carlos", "Jesús", "Alejandro", "Miguel", "Rafael", "Pablo", "Pedro",
            "Ángel", "Fernando", "Luis", "Sergio", "Jorge", "Alberto", "Álvaro", "Diego", "Adrián",
            "Raúl", "Enrique", "Ramón", "Vicente", "Ignacio", "Rubén", "Óscar", "Andrés"};
    private static final String[] APELLIDOS = {"García Romero", "Fernández Ruiz", "González Mora",
            "Rodríguez Gil", "López Vela", "Martínez Ortiz", "Sánchez Rubio", "Pérez Molina",
            "Gómez Delgado", "Martín Castro", "Jiménez Ortega", "Hernández Marín", "Ruiz Serrano",
            "Díaz Blanco", "Moreno Suárez", "Muñoz Navarro", "Álvarez Torres", "Romero Domínguez",
            "Alonso Vázquez", "Gutiérrez Ramos", "Navarro Gil", "Torres Ramírez", "Domínguez Pastor",
            "Vázquez Santos", "Ramos Castillo", "Gil Iglesias", "Ramírez Medina", "Serrano Garrido",
            "Blanco Cortés", "Molina Lozano", "Morales Guerrero", "Suárez Cano"};

    @Test
    public void mostrar() throws InterruptedException {
        assumeTrue(InstrumentationRegistry.getArguments().getString("escaparate") != null);
        String misterio = ponerPaso("Misterio de la Sagrada Cena", "Hermandad de la Sagrada Cena",
                "Misterio", 7, 2, 34);
        ponerPaso("Nuestra Señora del Subterráneo", "Hermandad de la Sagrada Cena", "Palio", 6, 1, 30);
        PasosFalsos.Contenido cuadrilla = pasos.cuadrilla(misterio);
        List<Costalero> gente = new ArrayList<>(cuadrilla.costaleros.values());
        String[] fechas = {"2026-11-21", "2026-11-28", "2026-12-05", "2026-12-12"};
        for (int d = 0; d < fechas.length; d++) {
            for (int i = 0; i < gente.size(); i++) gente.get(i).setAsistencia((i * 7 + d * 3) % 11 != 0);
            cuadrilla.ensayos.put(fechas[d], Ensayo.de(fechas[d], 0, gente));
        }
        // Uno que comparte otro capataz, y alguien que ya ve el primero
        Paso deOtro = new Paso();
        deOtro.setId("buenaMuerte");
        deOtro.setPaso("Cristo de la Buena Muerte");
        deOtro.setHermandad("Hermandad de los Estudiantes");
        deOtro.setCiudad("Sevilla");
        deOtro.setCapataz("José Luis Vela");
        deOtro.setTipoPaso(Paso.MISTERIO);
        deOtro.setTrabajaderas(6);
        deOtro.setCostaleros(30);
        deOtro.setPropietario("otro", "José Luis Vela");
        pasos.pasos.put(deOtro.getId(), deOtro);
        List<String> suyas = new ArrayList<>(pasos.cuadrillas.get(misterio).keySet());
        String primera = suyas.get(0);
        String segunda = suyas.size() > 1 ? suyas.get(1) : primera;
        pasos.relevos.put(misterio, new ArrayList<>(Arrays.asList(
                new Tramo("Salida de la capilla", "17:30", primera, "Pateros de siempre"),
                new Tramo("Campana", "19:45", segunda, ""),
                new Tramo("Catedral", "21:10", primera, "Relevo en la puerta de Palos"),
                new Tramo("Recogida", "00:30", segunda, "Todos a la izquierda al entrar"))));
        pasos.miembros.put(misterio, new ArrayList<>(Collections.singletonList(
                new Miembro("aux", "Rafael Blanco"))));
        if (InstrumentationRegistry.getArguments().getString("consejos") != null) {
            // Para ver los consejos de la primera vez, que las pruebas apagan
            ApplicationProvider.getApplicationContext().getSharedPreferences("consejos", 0).edit().clear().commit();
        }
        if (InstrumentationRegistry.getArguments().getString("anuncios") != null) {
            // Para ver los anuncios de prueba de Google y la ventana de Premium, sin Premium
            tienda.ponerPremium(false);
            Dependencias.sustituir(new AnunciosAdMob(ApplicationProvider.getApplicationContext(), tienda));
        }
        entrarConSesion();
        Thread.sleep(15 * 60 * 1000);
    }

    private String ponerPaso(String nombre, String hermandad, String tipo, int trabajaderas,
                             int cuadrillas, int porCuadrilla) {
        Paso p = new Paso();
        p.setPaso(nombre);
        p.setHermandad(hermandad);
        p.setCiudad("Sevilla");
        p.setCapataz("Antonio Santiago");
        p.setTipoPaso(tipo);
        p.setTrabajaderas(trabajaderas);
        p.setCostaleros(trabajaderas * 5);
        List<List<Costalero>> todas = new ArrayList<>();
        for (int c = 0; c < cuadrillas; c++) {
            List<Costalero> una = new ArrayList<>();
            for (int i = 0; i < porCuadrilla; i++) {
                int n = (i + c * 11) % NOMBRES.length;
                Costalero costalero = new Costalero(NOMBRES[n], APELLIDOS[(n * 5 + c) % APELLIDOS.length],
                        158 + ((i * 37 + c * 13) % 300) / 10.0);
                costalero.setAsistencia(true);
                una.add(costalero);
            }
            Collections.shuffle(una, new java.util.Random(c));
            todas.add(una);
        }
        return pasos.poner(p, todas.isEmpty() ? Collections.singletonList(Arrays.asList()) : todas);
    }

    /** El icono y la imagen destacada de la ficha de Google Play, dibujados con lo de la app. */
    @Test
    public void graficosDePlay() throws Exception {
        assumeTrue(InstrumentationRegistry.getArguments().getString("graficos") != null);
        Context c = InstrumentationRegistry.getInstrumentation().getTargetContext();
        File carpeta = new File(c.getFilesDir(), "play");
        assertTrue(carpeta.isDirectory() || carpeta.mkdirs());

        // Icono: 512 × 512, a sangre (Google Play redondea las esquinas)
        Bitmap icono = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888);
        Canvas lienzo = new Canvas(icono);
        AdaptiveIconDrawable adaptable = (AdaptiveIconDrawable) ContextCompat.getDrawable(c, R.mipmap.ic_launcher);
        int capa = 512 * 108 / 72; // la zona visible de un icono adaptable es 72 de 108
        int margen = (capa - 512) / 2;
        for (Drawable d : new Drawable[]{adaptable.getBackground(), adaptable.getForeground()}) {
            d.setBounds(-margen, -margen, 512 + margen, 512 + margen);
            d.draw(lienzo);
        }
        guardar(icono, new File(carpeta, "icono-512.png"));

        // Imagen destacada: 1024 × 500
        Bitmap grafico = Bitmap.createBitmap(1024, 500, Bitmap.Config.ARGB_8888);
        lienzo = new Canvas(grafico);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0, 0, 0, 500, ContextCompat.getColor(c, R.color.terciopelo_alto),
                ContextCompat.getColor(c, R.color.terciopelo_bajo), Shader.TileMode.CLAMP));
        lienzo.drawRect(0, 0, 1024, 500, p);
        p.setShader(new RadialGradient(250, 230, 320, ContextCompat.getColor(c, R.color.resplandor),
                ContextCompat.getColor(c, R.color.resplandor_fin), Shader.TileMode.CLAMP));
        lienzo.drawRect(0, 0, 1024, 500, p);
        p.setShader(null);
        Drawable emblema = ContextCompat.getDrawable(c, R.drawable.emblema_arranque);
        emblema.setBounds(70, 90, 390, 410);
        emblema.draw(lienzo);
        TextPaint texto = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        texto.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        texto.setTextSize(84);
        String nombre = c.getString(R.string.app_name);
        float ancho = 1024 - 420 - 48;
        if (texto.measureText(nombre) > ancho) texto.setTextSize(84 * ancho / texto.measureText(nombre));
        texto.setColor(ContextCompat.getColor(c, R.color.oro_claro));
        lienzo.drawText(nombre, 420, 240, texto);
        texto.setTypeface(Typeface.DEFAULT);
        texto.setTextSize(38);
        texto.setColor(ContextCompat.getColor(c, R.color.oro));
        lienzo.drawText(c.getString(R.string.lema), 424, 305, texto);
        p.setColor(ContextCompat.getColor(c, R.color.oro));
        lienzo.drawRect(424, 270, 424 + 120, 273, p);
        guardar(grafico, new File(carpeta, "grafico-destacado.png"));
    }

    private static void guardar(Bitmap imagen, File archivo) throws Exception {
        try (FileOutputStream salida = new FileOutputStream(archivo)) {
            assertTrue(imagen.compress(Bitmap.CompressFormat.PNG, 100, salida));
        }
    }
}
