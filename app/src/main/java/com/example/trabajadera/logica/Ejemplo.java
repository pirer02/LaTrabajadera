package com.example.trabajadera.logica;

import androidx.annotation.NonNull;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.PasarLista.Paso;
import com.example.trabajadera.datos.Tramo;

import java.util.ArrayList;
import java.util.List;

/**
 * Un paso inventado para practicar sin miedo a estropear nada: una cuadrilla con gente de sobra
 * y un plan de relevos con horas. Nadie lleva teléfono, para no escribir nunca a un desconocido.
 */
public final class Ejemplo {

    public static final String NOMBRE = "Paso de ejemplo";
    public static final int TRABAJADERAS = 6;
    /** Dos más de los que caben: así se ve qué pasa con los que se quedan sin puesto. */
    public static final int GENTE = TRABAJADERAS * Cuadrante.PUESTOS_POR_DEFECTO + 2;

    private static final String[] NOMBRES = {"Antonio", "Manuel", "José", "Francisco", "David", "Juan",
            "Javier", "Daniel", "Carlos", "Jesús", "Alejandro", "Miguel", "Rafael", "Pablo", "Ángel",
            "Sergio", "Fernando", "Luis", "Jorge", "Alberto", "Álvaro", "Diego", "Adrián", "Raúl",
            "Enrique", "Ramón", "Vicente", "Ignacio", "Rubén", "Óscar", "Andrés", "Joaquín"};
    private static final String[] APELLIDOS = {"García", "Rodríguez", "González", "Fernández", "López",
            "Martínez", "Sánchez", "Pérez", "Gómez", "Martín", "Jiménez", "Ruiz", "Hernández", "Díaz",
            "Moreno", "Muñoz", "Álvarez", "Romero", "Alonso", "Gutiérrez", "Navarro", "Torres",
            "Domínguez", "Vázquez", "Ramos", "Gil", "Ramírez", "Serrano", "Blanco", "Molina", "Morales",
            "Suárez", "Ortega", "Delgado", "Castro", "Ortiz", "Rubio", "Marín", "Sanz", "Núñez"};

    private Ejemplo() {}

    @NonNull
    public static Paso paso() {
        Paso p = new Paso();
        p.setPaso(NOMBRE);
        p.setHermandad("Para practicar: bórralo cuando quieras");
        p.setTipoPaso(Paso.MISTERIO);
        p.setTrabajaderas(TRABAJADERAS);
        p.setCostaleros(GENTE);
        return p;
    }

    /** Siempre los mismos, con alturas de 1,66 a 1,88 bien repartidas. */
    @NonNull
    public static List<Costalero> costaleros() {
        List<Costalero> gente = new ArrayList<>();
        for (int i = 0; i < GENTE; i++) {
            String apellidos = APELLIDOS[i % APELLIDOS.length] + " " + APELLIDOS[(i * 7 + 3) % APELLIDOS.length];
            double altura = 166 + (i * 13) % 23; // 166…188 sin repetirse en orden
            gente.add(new Costalero(NOMBRES[i % NOMBRES.length], apellidos, altura));
        }
        return gente;
    }

    /** Un recorrido corto con su hora en cada tramo, para probar el día de salida. */
    @NonNull
    public static List<Tramo> tramos(@NonNull String idCuadrilla) {
        List<Tramo> tramos = new ArrayList<>();
        tramos.add(new Tramo("Salida del templo", "18:30", idCuadrilla, "De rodillas bajo el dintel"));
        tramos.add(new Tramo("Plaza Mayor", "19:15", idCuadrilla, ""));
        tramos.add(new Tramo("Calle Ancha", "20:00", idCuadrilla, ""));
        tramos.add(new Tramo("Carrera oficial", "21:00", idCuadrilla, "Paso corto y sin prisa"));
        tramos.add(new Tramo("Vuelta al templo", "23:30", idCuadrilla, ""));
        return tramos;
    }
}
