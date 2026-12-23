package com.example.trabajadera.logica;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;

import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ImportarCostalerosTest {

    private static List<LeerTabla.Fila> csv(String texto) throws IOException {
        return LeerTabla.leer(texto.getBytes(StandardCharsets.UTF_8));
    }

    private static ImportarCostaleros.Resultado importar(String texto) throws IOException {
        return ImportarCostaleros.de(csv(texto), Collections.emptyList(), 100);
    }

    private static String nombres(ImportarCostaleros.Resultado r) {
        List<String> s = new ArrayList<>();
        for (Costalero c : r.nuevos) s.add(c.getNombre() + "|" + c.getApellido() + "|" + Formato.numero(c.getAltura()));
        return String.join(" / ", s);
    }

    @Test
    public void csvDeExcelEspanol_conCabeceraYPuntoYComa() throws IOException {
        ImportarCostaleros.Resultado r = importar("\uFEFFApellidos;Nombre;Altura\r\n"
                + "García López;José María;1,75\r\n\r\nDe la Rosa;Juan;178 cm\r\n");
        assertEquals("José María|García López|175 / Juan|De la Rosa|178", nombres(r));
        assertTrue(r.fallos.isEmpty());
    }

    @Test
    public void conColumnaDeTelefono_seApunta_yUnoMalEscritoNoEstropeaLaFila() throws IOException {
        ImportarCostaleros.Resultado r = importar("Nombre;Apellidos;Altura;Teléfono\n"
                + "Juan;Pérez;180;612 34 56 78\nLuis;Gil;175;no tiene\n");
        assertEquals("Juan|Pérez|180 / Luis|Gil|175", nombres(r));
        assertEquals("612345678", r.nuevos.get(0).getTelefono());
        assertEquals("", r.nuevos.get(1).getTelefono());
    }

    @Test
    public void sinCabecera_nombreCompletoYAltura() throws IOException {
        ImportarCostaleros.Resultado r = importar("1,Manuel Pérez Ruiz,176.5\n2,José María García López,1.80\n"
                + "3,Juan de la Rosa Díaz,170\n");
        assertEquals("Manuel|Pérez Ruiz|176,5 / José María|García López|180 / Juan|de la Rosa Díaz|170", nombres(r));
    }

    @Test
    public void comillasConSeparadoresYSaltosDentro() {
        List<LeerTabla.Fila> filas = LeerTabla.csv("\"Pérez, Juan\";\"Dice \"\"hola\"\"\nadiós\";180\nOtro;x;1\n");
        assertEquals(2, filas.size());
        assertEquals("Pérez, Juan", filas.get(0).celda(0));
        assertEquals("Dice \"hola\"\nadiós", filas.get(0).celda(1));
        assertEquals("Se numeran por líneas del archivo", 3, filas.get(1).numero);
    }

    @Test
    public void filasQueNoSirven_dicenPorQue() throws IOException {
        ImportarCostaleros.Resultado r = importar("Nombre;Apellidos;Altura\n"
                + "Ana;;170\n;Ruiz;170\nLuis;Gil;\nPepe;Sanz;2,90\nAlberto;López;172\n");
        assertEquals(1, r.nuevos.size());
        assertEquals(4, r.fallos.size());
        assertEquals(ImportarCostaleros.Motivo.SIN_APELLIDOS, r.fallos.get(0).motivo);
        assertEquals(2, r.fallos.get(0).fila);
        assertEquals(ImportarCostaleros.Motivo.SIN_NOMBRE, r.fallos.get(1).motivo);
        assertEquals(ImportarCostaleros.Motivo.SIN_ALTURA, r.fallos.get(2).motivo);
        assertEquals(ImportarCostaleros.Motivo.ALTURA_RARA, r.fallos.get(3).motivo);
    }

    @Test
    public void losQueYaEstan_noSeRepiten_yLosQueNoCaben_seCuentan() throws IOException {
        List<Costalero> yaEstan = Collections.singletonList(new Costalero("Alberto", "López", 172));
        ImportarCostaleros.Resultado r = ImportarCostaleros.de(csv(
                "Alberto López;172\nÓscar Domínguez;179\nDiego Moreno;179,4\nEnrique Molina;160,5\n"), yaEstan, 2);
        assertEquals(1, r.repetidos);
        assertEquals(2, r.nuevos.size());
        assertEquals(1, r.sinHueco);
    }

    @Test
    public void cabeceraDebajoDeUnTitulo_yNombreCompleto() throws IOException {
        ImportarCostaleros.Resultado r = importar("Cuadrilla 2026\nNombre y apellidos,Estatura\n"
                + "\"García López, José\",1.76\n");
        assertEquals("José|García López|176", nombres(r));
    }

    @Test
    public void alturas() {
        assertEquals(175.0, ImportarCostaleros.altura("1,75"), 0);
        assertEquals(175.5, ImportarCostaleros.altura("175,5 cm"), 0);
        assertEquals(180.0, ImportarCostaleros.altura("1.80 m"), 0);
        assertEquals(175.0, ImportarCostaleros.altura("1.7500000000000002"), 0);
        assertNull(ImportarCostaleros.altura("17"));
        assertNull(ImportarCostaleros.altura("alto"));
        assertNull(ImportarCostaleros.altura("1750"));
    }

    @Test
    public void partirNombres() {
        assertArrayEquals(new String[]{"Juan", "Pérez"}, ImportarCostaleros.partir("Juan Pérez"));
        assertArrayEquals(new String[]{"Juan", "Pérez Ruiz"}, ImportarCostaleros.partir("Juan  Pérez Ruiz"));
        assertArrayEquals(new String[]{"José María", "García López"}, ImportarCostaleros.partir("José María García López"));
        assertArrayEquals(new String[]{"Juan", "de la Rosa"}, ImportarCostaleros.partir("Juan de la Rosa"));
        assertArrayEquals(new String[]{"Juan", ""}, ImportarCostaleros.partir("Juan"));
    }

    @Test
    public void csvDeExcelEnWindows_enWindows1252() throws IOException {
        byte[] bytes = "Nombre;Apellidos;Altura\nÁlvaro;Muñoz;170\n".getBytes(Charset.forName("windows-1252"));
        ImportarCostaleros.Resultado r = ImportarCostaleros.de(LeerTabla.leer(bytes), Collections.emptyList(), 10);
        assertEquals("Álvaro|Muñoz|170", nombres(r));
    }

    @Test
    public void xlsxHechoPorLaApp_seLeeDeVuelta() throws IOException {
        HojaExcel libro = new HojaExcel();
        libro.hoja("Cuadrilla").fila(HojaExcel.texto("Lista de la cuadrilla", HojaExcel.Estilo.TITULO))
                .fila(HojaExcel.texto("Nombre", HojaExcel.Estilo.CABECERA), null,
                        HojaExcel.texto("Apellidos", HojaExcel.Estilo.CABECERA),
                        HojaExcel.texto("Altura", HojaExcel.Estilo.CABECERA))
                .fila(HojaExcel.texto("Ángel", HojaExcel.Estilo.NORMAL), null,
                        HojaExcel.texto("Hernández & Marín", HojaExcel.Estilo.NORMAL),
                        HojaExcel.numero(1.835, HojaExcel.Estilo.NORMAL));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        libro.escribir(bytes);
        ImportarCostaleros.Resultado r = ImportarCostaleros.de(LeerTabla.leer(bytes.toByteArray()),
                Collections.emptyList(), 10);
        assertEquals("Ángel|Hernández & Marín|183,5", nombres(r));
    }

    @Test
    public void xlsxConCadenasCompartidas() throws IOException {
        java.util.zip.ZipOutputStream zip;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        zip = new java.util.zip.ZipOutputStream(bytes);
        poner(zip, "xl/workbook.xml", "<workbook xmlns:r=\"x\"><sheets><sheet name=\"A\" sheetId=\"1\" r:id=\"rId3\"/></sheets></workbook>");
        poner(zip, "xl/_rels/workbook.xml.rels", "<Relationships><Relationship Id=\"rId3\" Target=\"worksheets/hoja.xml\"/></Relationships>");
        poner(zip, "xl/sharedStrings.xml", "<sst><si><t>Altura</t></si><si><r><t>Ra</t></r><r><t xml:space=\"preserve\">úl </t></r></si>"
                + "<si><t>R&#233;gimen &amp; c&#xED;a</t></si><si><t>Nombre completo</t></si></sst>");
        poner(zip, "xl/worksheets/hoja.xml", "<worksheet><sheetData>"
                + "<row r=\"1\"><c r=\"A1\" t=\"s\"><v>3</v></c><c r=\"C1\" t=\"s\"><v>0</v></c></row>"
                + "<row r=\"4\"><c r=\"A4\" t=\"inlineStr\"><is><t>Raúl Ramos</t></is></c><c r=\"C4\"><v>186.8</v></c></row>"
                + "</sheetData></worksheet>");
        zip.close();
        List<LeerTabla.Fila> filas = LeerTabla.leer(bytes.toByteArray());
        assertEquals(2, filas.size());
        assertEquals(4, filas.get(1).numero);
        assertEquals("Régimen & cía", LeerTabla.entidades("R&#233;gimen &amp; c&#xED;a"));
        ImportarCostaleros.Resultado r = ImportarCostaleros.de(filas, Collections.emptyList(), 10);
        assertEquals("Raúl|Ramos|186,8", nombres(r));
    }

    @Test
    public void excelAntiguo_seRechazaConSuMotivo() {
        try {
            LeerTabla.leer(new byte[]{(byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0, 0, 0});
            fail();
        } catch (LeerTabla.FormatoNoAdmitido e) {
            assertTrue(e.esExcelAntiguo);
        } catch (IOException e) {
            fail(e.toString());
        }
    }

    private static void poner(java.util.zip.ZipOutputStream zip, String nombre, String xml) throws IOException {
        zip.putNextEntry(new java.util.zip.ZipEntry(nombre));
        zip.write(xml.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
