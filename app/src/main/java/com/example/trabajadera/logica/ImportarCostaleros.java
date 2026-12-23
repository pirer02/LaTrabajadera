package com.example.trabajadera.logica;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Convierte las filas de una hoja en costaleros. Admite la hoja con cabecera (Nombre, Apellidos,
 * Altura en cualquier orden) o sin ella; el nombre completo en una sola columna; y la altura en
 * centímetros ("175", "175,5 cm") o en metros ("1,75").
 */
public final class ImportarCostaleros {

    /** Por qué no se ha podido usar una fila. */
    public enum Motivo { SIN_NOMBRE, SIN_APELLIDOS, SIN_ALTURA, ALTURA_RARA, NOMBRE_LARGO }

    public static final class Fallo {
        public final int fila;
        @NonNull public final Motivo motivo;

        Fallo(int fila, @NonNull Motivo motivo) {
            this.fila = fila;
            this.motivo = motivo;
        }
    }

    public static final class Resultado {
        @NonNull public final List<Costalero> nuevos;
        @NonNull public final List<Fallo> fallos;
        /** Ya estaban en la lista con el mismo nombre y altura: el mismo archivo importado dos veces. */
        public final int repetidos;
        /** Leídos bien, pero no caben. */
        public final int sinHueco;

        Resultado(@NonNull List<Costalero> nuevos, @NonNull List<Fallo> fallos, int repetidos, int sinHueco) {
            this.nuevos = Collections.unmodifiableList(nuevos);
            this.fallos = Collections.unmodifiableList(fallos);
            this.repetidos = repetidos;
            this.sinHueco = sinHueco;
        }
    }

    private static final List<String> NOMBRE = Arrays.asList("nombre", "nombres", "name");
    private static final List<String> APELLIDOS = Arrays.asList("apellido", "apellidos", "surname", "apellido 1",
            "primer apellido", "1er apellido");
    private static final List<String> SEGUNDO = Arrays.asList("apellido 2", "segundo apellido", "2o apellido",
            "2º apellido");
    private static final List<String> COMPLETO = Arrays.asList("nombre completo", "nombre y apellidos",
            "costalero", "costaleros", "hermano", "persona");
    private static final List<String> TELEFONO = Arrays.asList("telefono", "telefonos", "tlf", "tfno", "tel",
            "movil", "telefono movil", "celular", "phone", "whatsapp", "numero de telefono");
    private static final List<String> ALTURA = Arrays.asList("altura", "alturas", "estatura", "talla",
            "altura cm", "altura (cm)", "medida", "cm");

    private ImportarCostaleros() {}

    /**
     * @param yaEstan los que hay en la lista, para no repetirlos
     * @param huecos  cuántos caben todavía
     */
    @NonNull
    public static Resultado de(@NonNull List<LeerTabla.Fila> filas, @NonNull List<Costalero> yaEstan, int huecos) {
        Set<String> conocidos = new HashSet<>();
        for (Costalero c : yaEstan) conocidos.add(clave(c));

        // La cabecera puede ir debajo de un título: se busca en las primeras filas
        Columnas columnas = null;
        int desde = 0;
        for (int i = 0; i < Math.min(5, filas.size()) && columnas == null; i++) {
            columnas = Columnas.de(filas.get(i));
            if (columnas != null) desde = i + 1;
        }
        List<Costalero> nuevos = new ArrayList<>();
        List<Fallo> fallos = new ArrayList<>();
        int repetidos = 0;
        int sinHueco = 0;
        for (int i = desde; i < filas.size(); i++) {
            LeerTabla.Fila fila = filas.get(i);
            Object leido = columnas == null ? sinCabecera(fila) : columnas.leer(fila);
            if (leido instanceof Motivo) {
                fallos.add(new Fallo(fila.numero, (Motivo) leido));
                continue;
            }
            Costalero c = (Costalero) leido;
            if (!conocidos.add(clave(c))) {
                repetidos++;
            } else if (nuevos.size() >= huecos) {
                sinHueco++;
            } else {
                nuevos.add(c);
            }
        }
        return new Resultado(nuevos, fallos, repetidos, sinHueco);
    }

    /** Qué columna es cada cosa, según la cabecera. */
    private static final class Columnas {
        int nombre = -1, apellidos = -1, segundo = -1, completo = -1, altura = -1, telefono = -1;

        /** null si la primera fila no parece una cabecera. */
        @Nullable
        static Columnas de(@NonNull LeerTabla.Fila primera) {
            Columnas c = new Columnas();
            for (int i = 0; i < primera.celdas.size(); i++) {
                String titulo = Textos.normalizar(primera.celdas.get(i)).replaceAll("[.:]", "").trim();
                if (c.altura < 0 && (ALTURA.contains(titulo) || titulo.startsWith("altura"))) c.altura = i;
                else if (c.telefono < 0 && TELEFONO.contains(titulo)) c.telefono = i;
                else if (c.completo < 0 && COMPLETO.contains(titulo)) c.completo = i;
                else if (c.segundo < 0 && SEGUNDO.contains(titulo)) c.segundo = i;
                else if (c.apellidos < 0 && (APELLIDOS.contains(titulo) || titulo.startsWith("apellido"))) c.apellidos = i;
                else if (c.nombre < 0 && NOMBRE.contains(titulo)) c.nombre = i;
            }
            boolean hayNombre = c.completo >= 0 || c.nombre >= 0;
            if (!hayNombre || c.altura < 0) return null;
            if (c.nombre >= 0 && c.apellidos < 0 && c.completo < 0) { // "Nombre" con el nombre completo
                c.completo = c.nombre;
                c.nombre = -1;
            }
            return c;
        }

        @NonNull
        Object leer(@NonNull LeerTabla.Fila fila) {
            String suNombre;
            String susApellidos;
            if (nombre >= 0 && apellidos >= 0) {
                suNombre = fila.celda(nombre).trim();
                susApellidos = (fila.celda(apellidos) + " " + fila.celda(segundo)).trim();
            } else {
                String[] partes = partir(fila.celda(completo));
                suNombre = partes[0];
                susApellidos = partes[1];
            }
            Object leido = crear(suNombre, susApellidos, fila.celda(altura));
            // Un teléfono mal escrito no estropea la fila: se apunta sin él
            String suTelefono = telefono < 0 ? "" : fila.celda(telefono);
            if (leido instanceof Costalero && Telefonos.valido(suTelefono)) ((Costalero) leido).setTelefono(suTelefono);
            return leido;
        }
    }

    /** Sin cabecera: la altura es la última celda que lo parece; lo de antes, el nombre. */
    @NonNull
    private static Object sinCabecera(@NonNull LeerTabla.Fila fila) {
        int altura = -1;
        for (int i = fila.celdas.size() - 1; i >= 0; i--) {
            if (altura(fila.celdas.get(i)) != null) {
                altura = i;
                break;
            }
        }
        List<String> textos = new ArrayList<>();
        int hasta = altura < 0 ? fila.celdas.size() : altura;
        for (int i = 0; i < hasta; i++) {
            String c = fila.celdas.get(i).trim();
            if (!c.isEmpty() && !c.matches("\\d+[.,]?")) textos.add(c); // fuera los números de orden
        }
        String nombre;
        String apellidos;
        if (textos.size() >= 2) {
            nombre = textos.get(0);
            StringBuilder resto = new StringBuilder();
            for (int i = 1; i < textos.size(); i++) resto.append(textos.get(i)).append(' ');
            apellidos = resto.toString().trim();
        } else {
            String[] partes = partir(textos.isEmpty() ? "" : textos.get(0));
            nombre = partes[0];
            apellidos = partes[1];
        }
        if (altura < 0) {
            boolean hayAlgo = false;
            for (String c : fila.celdas) hayAlgo |= c.matches(".*\\d.*");
            if (nombre.isEmpty()) return Motivo.SIN_NOMBRE;
            return hayAlgo ? Motivo.ALTURA_RARA : Motivo.SIN_ALTURA;
        }
        return crear(nombre, apellidos, fila.celdas.get(altura));
    }

    @NonNull
    private static Object crear(@NonNull String nombre, @NonNull String apellidos, @NonNull String textoAltura) {
        nombre = Textos.limpiar(nombre.replaceAll("\\p{Cntrl}", " "));
        apellidos = Textos.limpiar(apellidos.replaceAll("\\p{Cntrl}", " "));
        if (nombre.isEmpty()) return Motivo.SIN_NOMBRE;
        if (apellidos.isEmpty()) return Motivo.SIN_APELLIDOS;
        if (nombre.length() > Validador.NOMBRE_MAXIMO || apellidos.length() > Validador.NOMBRE_MAXIMO) {
            return Motivo.NOMBRE_LARGO;
        }
        if (textoAltura.trim().isEmpty()) return Motivo.SIN_ALTURA;
        Double altura = altura(textoAltura);
        if (altura == null) return Motivo.ALTURA_RARA;
        return new Costalero(nombre, apellidos, altura);
    }

    /**
     * "Nombre Apellido1 Apellido2": los dos últimos son los apellidos, y con cuatro o más palabras
     * lo de delante es un nombre compuesto ("José María García López").
     */
    @NonNull
    static String[] partir(@NonNull String completo) {
        String limpio = completo.trim().replaceAll("\\s+", " ");
        if (limpio.contains(",")) { // "García López, José María"
            String[] coma = limpio.split(",", 2);
            return new String[]{coma[1].trim(), coma[0].trim()};
        }
        String[] palabras = limpio.isEmpty() ? new String[0] : limpio.split(" ");
        if (palabras.length <= 1) return new String[]{limpio, ""};
        int apellidos = palabras.length == 2 ? 1 : 2;
        int corte = palabras.length - apellidos;
        // "de", "del", "la"… van con el apellido que les sigue: "Juan de la Rosa"
        while (corte > 1 && esParticula(palabras[corte - 1])) corte--;
        return new String[]{unir(palabras, 0, corte), unir(palabras, corte, palabras.length)};
    }

    private static boolean esParticula(@NonNull String palabra) {
        switch (palabra.toLowerCase(Locale.ROOT)) {
            case "de": case "del": case "la": case "las": case "los": case "y": case "san": case "santa":
                return true;
            default:
                return false;
        }
    }

    private static String unir(String[] palabras, int desde, int hasta) {
        StringBuilder s = new StringBuilder();
        for (int i = desde; i < hasta; i++) s.append(i > desde ? " " : "").append(palabras[i]);
        return s.toString();
    }

    /** En centímetros, o null si no es una altura de persona. */
    @Nullable
    static Double altura(@NonNull String texto) {
        String limpio = texto.toLowerCase(Locale.ROOT).replace("cm", "").replace("mts", "").replace("m", "")
                .replace(" ", "").trim();
        if (!limpio.matches("\\d{1,3}([.,]\\d+)?")) return null;
        double valor;
        try {
            valor = Double.parseDouble(limpio.replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
        if (valor > 0 && valor < 3) valor *= 100; // en metros
        valor = Formato.redondear(valor);
        return valor >= Validador.ALTURA_MINIMA && valor <= Validador.ALTURA_MAXIMA ? valor : null;
    }

    @NonNull
    private static String clave(@NonNull Costalero c) {
        return Textos.normalizar(c.getNombreCompleto()) + "|" + c.getAltura();
    }
}
