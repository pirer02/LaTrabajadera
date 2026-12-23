package com.example.trabajadera.logica;

import androidx.annotation.NonNull;

import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Un libro de Excel (.xlsx) sencillo, escrito a mano para no cargar la app con una librería entera:
 * hojas con texto y números, negrita, porcentajes, anchos de columna y cabecera fija.
 * Se abre en Excel, Google Sheets, Numbers y LibreOffice.
 */
public final class HojaExcel {

    /** Aspecto de una celda. El orden coincide con cellXfs de styles.xml. */
    public enum Estilo { NORMAL, NEGRITA, PORCENTAJE, CABECERA, CENTRADO, TITULO }

    public static final class Celda {
        final Object valor;
        final Estilo estilo;

        private Celda(Object valor, Estilo estilo) {
            this.valor = valor;
            this.estilo = estilo;
        }
    }

    public static Celda texto(@NonNull String valor, @NonNull Estilo estilo) {
        return new Celda(valor, estilo);
    }

    public static Celda numero(double valor, @NonNull Estilo estilo) {
        return new Celda(valor, estilo);
    }

    public static final class Hoja {
        final String nombre;
        final List<List<Celda>> filas = new ArrayList<>();
        final List<Double> anchos = new ArrayList<>();
        int filasFijas;
        int columnasFijas;

        Hoja(@NonNull String nombre) {
            this.nombre = nombre;
        }

        /** Una fila más; una celda null queda vacía. */
        @NonNull
        public Hoja fila(@NonNull Celda... celdas) {
            List<Celda> fila = new ArrayList<>();
            for (Celda c : celdas) fila.add(c);
            filas.add(fila);
            return this;
        }

        @NonNull
        public Hoja fila(@NonNull List<Celda> celdas) {
            filas.add(new ArrayList<>(celdas));
            return this;
        }

        /** Ancho de cada columna, en caracteres. */
        @NonNull
        public Hoja anchos(double... caracteres) {
            for (double a : caracteres) anchos.add(a);
            return this;
        }

        /** Las primeras filas y columnas se quedan quietas al desplazarse. */
        @NonNull
        public Hoja fijar(int filas, int columnas) {
            filasFijas = filas;
            columnasFijas = columnas;
            return this;
        }
    }

    private final List<Hoja> hojas = new ArrayList<>();

    /** Excel no admite nombres de hoja de más de 31 letras ni con []:*?/\ */
    @NonNull
    public Hoja hoja(@NonNull String nombre) {
        String limpio = nombre.replaceAll("[\\[\\]:*?/\\\\]", " ").trim();
        if (limpio.isEmpty()) limpio = "Hoja" + (hojas.size() + 1);
        Hoja h = new Hoja(limpio.length() > 31 ? limpio.substring(0, 31) : limpio);
        hojas.add(h);
        return h;
    }

    public void escribir(@NonNull OutputStream destino) throws IOException {
        if (hojas.isEmpty()) hoja("Hoja1");
        ZipOutputStream zip = new ZipOutputStream(destino);
        Writer w = new OutputStreamWriter(zip, StandardCharsets.UTF_8);
        entrada(zip, w, "[Content_Types].xml", tipos());
        entrada(zip, w, "_rels/.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
                + "</Relationships>");
        entrada(zip, w, "xl/workbook.xml", libro());
        entrada(zip, w, "xl/_rels/workbook.xml.rels", relaciones());
        entrada(zip, w, "xl/styles.xml", ESTILOS);
        for (int i = 0; i < hojas.size(); i++) {
            zip.putNextEntry(new ZipEntry("xl/worksheets/sheet" + (i + 1) + ".xml"));
            hoja(w, hojas.get(i));
            w.flush();
            zip.closeEntry();
        }
        zip.finish();
        zip.flush();
    }

    private static void entrada(ZipOutputStream zip, Writer w, String nombre, String contenido) throws IOException {
        zip.putNextEntry(new ZipEntry(nombre));
        w.write(contenido);
        w.flush();
        zip.closeEntry();
    }

    private String tipos() {
        StringBuilder s = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
                + "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>");
        for (int i = 1; i <= hojas.size(); i++) {
            s.append("<Override PartName=\"/xl/worksheets/sheet").append(i)
                    .append(".xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>");
        }
        return s.append("</Types>").toString();
    }

    private String libro() {
        StringBuilder s = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" "
                + "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets>");
        for (int i = 0; i < hojas.size(); i++) {
            s.append("<sheet name=\"").append(xml(hojas.get(i).nombre)).append("\" sheetId=\"").append(i + 1)
                    .append("\" r:id=\"rId").append(i + 1).append("\"/>");
        }
        return s.append("</sheets></workbook>").toString();
    }

    private String relaciones() {
        StringBuilder s = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">");
        for (int i = 1; i <= hojas.size(); i++) {
            s.append("<Relationship Id=\"rId").append(i)
                    .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet")
                    .append(i).append(".xml\"/>");
        }
        s.append("<Relationship Id=\"rId").append(hojas.size() + 1)
                .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>");
        return s.append("</Relationships>").toString();
    }

    private static void hoja(Writer w, Hoja h) throws IOException {
        w.write("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">");
        if (h.filasFijas > 0 || h.columnasFijas > 0) {
            w.write("<sheetViews><sheetView workbookViewId=\"0\"><pane");
            if (h.columnasFijas > 0) w.write(" xSplit=\"" + h.columnasFijas + "\"");
            if (h.filasFijas > 0) w.write(" ySplit=\"" + h.filasFijas + "\"");
            w.write(" topLeftCell=\"" + columna(h.columnasFijas) + (h.filasFijas + 1) + "\" activePane=\""
                    + (h.filasFijas > 0 && h.columnasFijas > 0 ? "bottomRight" : h.filasFijas > 0 ? "bottomLeft" : "topRight")
                    + "\" state=\"frozen\"/></sheetView></sheetViews>");
        }
        if (!h.anchos.isEmpty()) {
            w.write("<cols>");
            for (int i = 0; i < h.anchos.size(); i++) {
                w.write("<col min=\"" + (i + 1) + "\" max=\"" + (i + 1) + "\" width=\"" + h.anchos.get(i)
                        + "\" customWidth=\"1\"/>");
            }
            w.write("</cols>");
        }
        w.write("<sheetData>");
        for (int f = 0; f < h.filas.size(); f++) {
            w.write("<row r=\"" + (f + 1) + "\">");
            List<Celda> fila = h.filas.get(f);
            for (int c = 0; c < fila.size(); c++) {
                Celda celda = fila.get(c);
                if (celda == null) continue;
                String ref = columna(c) + (f + 1);
                String estilo = celda.estilo == Estilo.NORMAL ? "" : " s=\"" + celda.estilo.ordinal() + "\"";
                if (celda.valor instanceof Number) {
                    w.write("<c r=\"" + ref + "\"" + estilo + "><v>" + numero(((Number) celda.valor).doubleValue())
                            + "</v></c>");
                } else {
                    w.write("<c r=\"" + ref + "\"" + estilo + " t=\"inlineStr\"><is><t xml:space=\"preserve\">"
                            + xml(String.valueOf(celda.valor)) + "</t></is></c>");
                }
            }
            w.write("</row>");
        }
        w.write("</sheetData></worksheet>");
    }

    /** 0 → A, 25 → Z, 26 → AA */
    @NonNull
    static String columna(int indice) {
        StringBuilder s = new StringBuilder();
        for (int n = indice + 1; n > 0; n = (n - 1) / 26) s.insert(0, (char) ('A' + (n - 1) % 26));
        return s.toString();
    }

    private static String numero(double valor) {
        return valor == Math.rint(valor) && Math.abs(valor) < 1e15 ? String.valueOf((long) valor) : String.valueOf(valor);
    }

    /** Sin los caracteres de control que XML no admite. */
    @NonNull
    static String xml(@NonNull String texto) {
        StringBuilder s = new StringBuilder(texto.length());
        for (int i = 0; i < texto.length(); i++) {
            char ch = texto.charAt(i);
            switch (ch) {
                case '&': s.append("&amp;"); break;
                case '<': s.append("&lt;"); break;
                case '>': s.append("&gt;"); break;
                case '"': s.append("&quot;"); break;
                default:
                    if (ch >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r') s.append(ch);
            }
        }
        return s.toString();
    }

    private static final String ESTILOS = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
            + "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
            + "<fonts count=\"3\">"
            + "<font><sz val=\"11\"/><name val=\"Calibri\"/></font>"
            + "<font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font>"
            + "<font><b/><sz val=\"14\"/><color rgb=\"FF6E1E32\"/><name val=\"Calibri\"/></font>"
            + "</fonts>"
            + "<fills count=\"3\"><fill><patternFill patternType=\"none\"/></fill>"
            + "<fill><patternFill patternType=\"gray125\"/></fill>"
            + "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFF4E4BD\"/><bgColor indexed=\"64\"/></patternFill></fill>"
            + "</fills>"
            + "<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>"
            + "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>"
            + "<cellXfs count=\"6\">"
            + "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>"
            + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>"
            + "<xf numFmtId=\"9\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>"
            + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"0\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\" wrapText=\"1\"/></xf>"
            + "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyAlignment=\"1\"><alignment horizontal=\"center\"/></xf>"
            + "<xf numFmtId=\"0\" fontId=\"2\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>"
            + "</cellXfs>"
            + "<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>"
            + "</styleSheet>";
}
