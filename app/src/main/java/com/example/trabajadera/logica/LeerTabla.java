package com.example.trabajadera.logica;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Lee la primera hoja de un Excel (.xlsx) o un CSV como filas de texto. No usa un lector de XML
 * de verdad a propósito: así un archivo malicioso no puede colar entidades externas ni bombas de
 * expansión; solo se reconocen las cinco entidades de XML y los códigos numéricos.
 */
public final class LeerTabla {

    /** El archivo no es una tabla que sepamos leer (p. ej. un .xls antiguo o un PDF). */
    public static final class FormatoNoAdmitido extends IOException {
        public final boolean esExcelAntiguo;

        FormatoNoAdmitido(boolean esExcelAntiguo) {
            super(esExcelAntiguo ? "Excel 97-2003" : "Formato desconocido");
            this.esExcelAntiguo = esExcelAntiguo;
        }
    }

    /** Una fila con datos y su número en el archivo, para poder decir cuál no se ha podido leer. */
    public static final class Fila {
        public final int numero;
        @NonNull public final List<String> celdas;

        Fila(int numero, @NonNull List<String> celdas) {
            this.numero = numero;
            this.celdas = celdas;
        }

        @NonNull
        public String celda(int i) {
            return i >= 0 && i < celdas.size() ? celdas.get(i) : "";
        }
    }

    /** Lo máximo que se descomprime de cada parte del .xlsx: una lista de costaleros cabe de sobra. */
    private static final int MAXIMO_PARTE = 8 * 1024 * 1024;
    private static final int MAXIMO_FILAS = 2000;

    private static final Pattern CADENA = Pattern.compile("<si\\b[^>]*>(.*?)</si>", Pattern.DOTALL);
    private static final Pattern TEXTO = Pattern.compile("<t\\b[^>]*?(?:/>|>(.*?)</t>)", Pattern.DOTALL);
    private static final Pattern FILA = Pattern.compile("<row\\b([^>]*?)(?:/>|>(.*?)</row>)", Pattern.DOTALL);
    private static final Pattern CELDA = Pattern.compile("<c\\b([^>]*?)(?:/>|>(.*?)</c>)", Pattern.DOTALL);
    private static final Pattern VALOR = Pattern.compile("<v\\b[^>]*>(.*?)</v>", Pattern.DOTALL);
    private static final Pattern ATRIBUTO = Pattern.compile("\\b([\\w:]+)\\s*=\\s*\"([^\"]*)\"");
    private static final Pattern ENTIDAD = Pattern.compile("&(?:#(\\d+)|#x([0-9a-fA-F]+)|(amp|lt|gt|quot|apos));");
    private static final Pattern PRIMERA_HOJA = Pattern.compile("<sheet\\b[^>]*?\\br:id\\s*=\\s*\"([^\"]+)\"");

    private LeerTabla() {}

    /** Distingue el formato por los primeros bytes, no por el nombre del archivo. */
    @NonNull
    public static List<Fila> leer(@NonNull byte[] datos) throws IOException {
        if (datos.length >= 2 && datos[0] == 'P' && datos[1] == 'K') return xlsx(datos);
        if (datos.length >= 4 && (datos[0] & 0xFF) == 0xD0 && (datos[1] & 0xFF) == 0xCF) {
            throw new FormatoNoAdmitido(true);
        }
        for (int i = 0; i < Math.min(datos.length, 4096); i++) {
            if (datos[i] == 0) throw new FormatoNoAdmitido(false); // binario: no es un CSV
        }
        return csv(texto(datos));
    }

    // ---------------------------------------------------------------- CSV

    /** UTF-8 si lo es; si no, lo que guarda Excel en Windows. */
    @NonNull
    static String texto(@NonNull byte[] datos) {
        int desde = datos.length >= 3 && (datos[0] & 0xFF) == 0xEF && (datos[1] & 0xFF) == 0xBB
                && (datos[2] & 0xFF) == 0xBF ? 3 : 0;
        ByteBuffer bytes = ByteBuffer.wrap(datos, desde, datos.length - desde);
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(bytes).toString();
        } catch (CharacterCodingException e) {
            return new String(datos, desde, datos.length - desde, Charset.forName("windows-1252"));
        }
    }

    /** Separado por punto y coma, comas o tabuladores; con comillas a la manera de Excel. */
    @NonNull
    static List<Fila> csv(@NonNull String texto) {
        char separador = separador(texto);
        List<Fila> filas = new ArrayList<>();
        int linea = 1;
        int empieza = 1;
        List<String> fila = new ArrayList<>();
        StringBuilder celda = new StringBuilder();
        boolean entreComillas = false;
        for (int i = 0; i < texto.length() && filas.size() < MAXIMO_FILAS; i++) {
            char ch = texto.charAt(i);
            if (entreComillas) {
                if (ch != '"') {
                    celda.append(ch);
                    if (ch == '\n') linea++;
                } else if (i + 1 < texto.length() && texto.charAt(i + 1) == '"') {
                    celda.append('"'); // "" dentro de comillas es una comilla
                    i++;
                } else {
                    entreComillas = false;
                }
            } else if (ch == '"' && celda.toString().trim().isEmpty()) {
                celda.setLength(0);
                entreComillas = true;
            } else if (ch == separador) {
                fila.add(celda.toString().trim());
                celda.setLength(0);
            } else if (ch == '\n' || ch == '\r') {
                if (ch == '\r' && i + 1 < texto.length() && texto.charAt(i + 1) == '\n') i++;
                fila.add(celda.toString().trim());
                celda.setLength(0);
                filas.add(new Fila(empieza, fila));
                fila = new ArrayList<>();
                empieza = ++linea;
            } else {
                celda.append(ch);
            }
        }
        if (celda.length() > 0 || !fila.isEmpty()) {
            fila.add(celda.toString().trim());
            filas.add(new Fila(empieza, fila));
        }
        return sinFilasVacias(filas);
    }

    /** El que más aparece fuera de comillas en las primeras líneas (la primera puede ser un título). */
    private static char separador(@NonNull String texto) {
        int puntoYComa = 0, coma = 0, tabulador = 0, lineas = 0;
        boolean comillas = false;
        for (int i = 0; i < texto.length() && lineas < 20; i++) {
            char ch = texto.charAt(i);
            if (ch == '"') comillas = !comillas;
            else if (comillas) continue;
            else if (ch == '\n') lineas++;
            else if (ch == ';') puntoYComa++;
            else if (ch == ',') coma++;
            else if (ch == '\t') tabulador++;
        }
        if (tabulador > puntoYComa && tabulador > coma) return '\t';
        return coma > puntoYComa ? ',' : ';';
    }

    // ---------------------------------------------------------------- XLSX

    @NonNull
    static List<Fila> xlsx(@NonNull byte[] datos) throws IOException {
        Map<String, String> partes = new HashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(datos))) {
            for (ZipEntry e; (e = zip.getNextEntry()) != null; ) {
                String nombre = e.getName();
                if (nombre.equals("xl/workbook.xml") || nombre.equals("xl/_rels/workbook.xml.rels")
                        || nombre.equals("xl/sharedStrings.xml")
                        || (nombre.startsWith("xl/worksheets/") && nombre.endsWith(".xml"))) {
                    partes.put(nombre, leerParte(zip));
                }
            }
        } catch (IllegalArgumentException e) {
            throw new FormatoNoAdmitido(false);
        }
        String hoja = partes.get(rutaPrimeraHoja(partes));
        if (hoja == null) hoja = partes.get("xl/worksheets/sheet1.xml");
        if (hoja == null) throw new FormatoNoAdmitido(false);

        List<String> compartidas = new ArrayList<>();
        String cadenas = partes.get("xl/sharedStrings.xml");
        if (cadenas != null) {
            Matcher si = CADENA.matcher(cadenas);
            while (si.find()) compartidas.add(textoDe(si.group(1)));
        }

        List<Fila> filas = new ArrayList<>();
        Matcher row = FILA.matcher(hoja);
        while (row.find() && filas.size() < MAXIMO_FILAS) {
            List<String> fila = new ArrayList<>();
            int numero = numeroDeFila(row.group(), filas.isEmpty() ? 1 : filas.get(filas.size() - 1).numero + 1);
            if (row.group(2) != null) {
                Matcher c = CELDA.matcher(row.group(2));
                while (c.find()) {
                    Map<String, String> atributos = atributos(c.group(1));
                    int columna = columna(atributos.get("r"), fila.size());
                    if (columna > 200) continue;
                    while (fila.size() < columna) fila.add("");
                    String valor = valor(atributos.get("t"), c.group(2) == null ? "" : c.group(2), compartidas);
                    if (columna < fila.size()) fila.set(columna, valor);
                    else fila.add(valor);
                }
            }
            filas.add(new Fila(numero, fila));
        }
        return sinFilasVacias(filas);
    }

    private static int numeroDeFila(@NonNull String etiqueta, int siguiente) {
        Matcher r = Pattern.compile("^<row\\b[^>]*?\\br\\s*=\\s*\"(\\d{1,7})\"").matcher(etiqueta);
        return r.find() ? Integer.parseInt(r.group(1)) : siguiente;
    }

    @NonNull
    private static String leerParte(@NonNull ZipInputStream zip) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        byte[] trozo = new byte[16 * 1024];
        for (int n; (n = zip.read(trozo)) > 0; ) {
            if (bytes.size() + n > MAXIMO_PARTE) throw new FormatoNoAdmitido(false);
            bytes.write(trozo, 0, n);
        }
        return bytes.toString(StandardCharsets.UTF_8.name());
    }

    @Nullable
    private static String rutaPrimeraHoja(@NonNull Map<String, String> partes) {
        String libro = partes.get("xl/workbook.xml");
        String relaciones = partes.get("xl/_rels/workbook.xml.rels");
        if (libro == null || relaciones == null) return null;
        Matcher m = PRIMERA_HOJA.matcher(libro);
        if (!m.find()) return null;
        Matcher r = Pattern.compile("<Relationship\\b[^>]*>").matcher(relaciones);
        while (r.find()) {
            Map<String, String> a = atributos(r.group());
            if (!m.group(1).equals(a.get("Id"))) continue;
            String destino = a.get("Target");
            if (destino == null) return null;
            return destino.startsWith("/") ? destino.substring(1) : "xl/" + destino;
        }
        return null;
    }

    @NonNull
    private static String valor(@Nullable String tipo, @NonNull String contenido, @NonNull List<String> compartidas) {
        if ("inlineStr".equals(tipo)) return textoDe(contenido);
        Matcher v = VALOR.matcher(contenido);
        String crudo = v.find() ? entidades(v.group(1)).trim() : "";
        if ("s".equals(tipo)) {
            try {
                int i = Integer.parseInt(crudo);
                return i >= 0 && i < compartidas.size() ? compartidas.get(i) : "";
            } catch (NumberFormatException e) {
                return "";
            }
        }
        if ("b".equals(tipo) || "e".equals(tipo)) return "";
        return crudo;
    }

    /** Une los trozos de texto de una cadena con formato. */
    @NonNull
    private static String textoDe(@NonNull String xml) {
        StringBuilder s = new StringBuilder();
        Matcher t = TEXTO.matcher(xml);
        while (t.find()) if (t.group(1) != null) s.append(entidades(t.group(1)));
        return s.toString().trim();
    }

    @NonNull
    private static Map<String, String> atributos(@NonNull String etiqueta) {
        Map<String, String> a = new HashMap<>();
        Matcher m = ATRIBUTO.matcher(etiqueta);
        while (m.find()) a.put(m.group(1), entidades(m.group(2)));
        return a;
    }

    /** "C7" → 2; si no trae referencia, la siguiente. */
    static int columna(@Nullable String referencia, int siguiente) {
        if (referencia == null) return siguiente;
        int n = 0;
        int letras = 0;
        for (char ch : referencia.toCharArray()) {
            if (ch < 'A' || ch > 'Z') break;
            n = n * 26 + (ch - 'A' + 1);
            if (++letras > 3) return Integer.MAX_VALUE;
        }
        return letras == 0 ? siguiente : n - 1;
    }

    @NonNull
    static String entidades(@NonNull String texto) {
        if (texto.indexOf('&') < 0) return texto;
        Matcher m = ENTIDAD.matcher(texto);
        StringBuffer s = new StringBuffer();
        while (m.find()) {
            String sustituto;
            if (m.group(3) != null) {
                switch (m.group(3)) {
                    case "amp": sustituto = "&"; break;
                    case "lt": sustituto = "<"; break;
                    case "gt": sustituto = ">"; break;
                    case "quot": sustituto = "\""; break;
                    default: sustituto = "'";
                }
            } else {
                try {
                    int codigo = m.group(1) != null ? Integer.parseInt(m.group(1)) : Integer.parseInt(m.group(2), 16);
                    sustituto = Character.isValidCodePoint(codigo) ? new String(Character.toChars(codigo)) : "";
                } catch (NumberFormatException e) {
                    sustituto = "";
                }
            }
            m.appendReplacement(s, Matcher.quoteReplacement(sustituto));
        }
        m.appendTail(s);
        return s.toString();
    }

    @NonNull
    private static List<Fila> sinFilasVacias(@NonNull List<Fila> filas) {
        List<Fila> llenas = new ArrayList<>();
        for (Fila fila : filas) {
            for (String c : fila.celdas) {
                if (!c.trim().isEmpty()) {
                    llenas.add(fila);
                    break;
                }
            }
        }
        return llenas;
    }
}
