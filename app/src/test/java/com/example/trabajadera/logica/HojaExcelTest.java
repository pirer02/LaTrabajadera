package com.example.trabajadera.logica;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import javax.xml.parsers.DocumentBuilderFactory;

public class HojaExcelTest {

    private static Map<String, String> abrir(HojaExcel libro) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        libro.escribir(bytes);
        Map<String, String> partes = new HashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            for (ZipEntry e; (e = zip.getNextEntry()) != null; ) {
                ByteArrayOutputStream contenido = new ByteArrayOutputStream();
                byte[] b = new byte[4096];
                for (int n; (n = zip.read(b)) > 0; ) contenido.write(b, 0, n);
                partes.put(e.getName(), contenido.toString(StandardCharsets.UTF_8.name()));
            }
        }
        return partes;
    }

    @Test
    public void columnas() {
        assertEquals("A", HojaExcel.columna(0));
        assertEquals("Z", HojaExcel.columna(25));
        assertEquals("AA", HojaExcel.columna(26));
        assertEquals("AZ", HojaExcel.columna(51));
        assertEquals("BA", HojaExcel.columna(52));
    }

    @Test
    public void textoConSimbolos_quedaEscapado() {
        assertEquals("A &amp; B &lt;3&gt; &quot;x&quot;", HojaExcel.xml("A & B <3> \"x\"\u0001"));
    }

    @Test
    public void elLibro_tieneTodasSusPartesYSonXmlValido() throws Exception {
        HojaExcel libro = new HojaExcel();
        libro.hoja("Asistencia: 1ª [prueba]").fila(HojaExcel.texto("Nombre", HojaExcel.Estilo.CABECERA),
                HojaExcel.numero(176.5, HojaExcel.Estilo.NORMAL), null, HojaExcel.numero(0.75, HojaExcel.Estilo.PORCENTAJE))
                .anchos(30, 8).fijar(1, 1);
        libro.hoja("Ensayos").fila(HojaExcel.texto("José & María", HojaExcel.Estilo.NORMAL));
        Map<String, String> partes = abrir(libro);
        for (String parte : new String[]{"[Content_Types].xml", "_rels/.rels", "xl/workbook.xml",
                "xl/_rels/workbook.xml.rels", "xl/styles.xml", "xl/worksheets/sheet1.xml", "xl/worksheets/sheet2.xml"}) {
            assertTrue("Falta " + parte, partes.containsKey(parte));
            DocumentBuilderFactory.newInstance().newDocumentBuilder()
                    .parse(new ByteArrayInputStream(partes.get(parte).getBytes(StandardCharsets.UTF_8)));
        }
        String hoja = partes.get("xl/worksheets/sheet1.xml");
        assertTrue(hoja.contains("<c r=\"B1\"><v>176.5</v></c>"));
        assertTrue("La celda vacía no se escribe", !hoja.contains("r=\"C1\""));
        assertTrue(hoja.contains("<c r=\"D1\" s=\"2\"><v>0.75</v></c>"));
        assertTrue(hoja.contains("state=\"frozen\""));
        assertTrue("Sin caracteres prohibidos en el nombre de la hoja",
                partes.get("xl/workbook.xml").contains("name=\"Asistencia  1ª  prueba\""));
        assertTrue(partes.get("xl/worksheets/sheet2.xml").contains("José &amp; María"));
    }
}
