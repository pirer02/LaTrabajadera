package com.example.trabajadera.PasarLista;

import android.content.res.Resources;

import androidx.annotation.NonNull;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.R;
import com.example.trabajadera.datos.DatosCuadrilla;
import com.example.trabajadera.datos.Ensayo;
import com.example.trabajadera.logica.Fechas;
import com.example.trabajadera.logica.HojaExcel;
import com.example.trabajadera.logica.HojaExcel.Celda;
import com.example.trabajadera.logica.HojaExcel.Estilo;
import com.example.trabajadera.logica.Textos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.example.trabajadera.logica.Historial;

/**
 * La asistencia de una cuadrilla como libro de Excel: una hoja con cada costalero y cada ensayo,
 * y otra con el resumen de cada ensayo. Incluye a los que ya no están en la cuadrilla pero vinieron.
 */
final class ExcelAsistencia {

    private static final String SI = "✓";
    private static final String NO_ESTABA = "–";

    private ExcelAsistencia() {}

    @NonNull
    static HojaExcel de(@NonNull Resources r, @NonNull DatosCuadrilla datos) {
        List<Ensayo> ensayos = new ArrayList<>(datos.ensayos);
        Collections.sort(ensayos, (a, b) -> a.fecha.compareTo(b.fecha)); // del más antiguo al más reciente
        HojaExcel libro = new HojaExcel();
        porCostalero(libro.hoja(r.getString(R.string.excel_hoja_asistencia)), r, datos, ensayos);
        porEnsayo(libro.hoja(r.getString(R.string.ensayos)), r, datos, ensayos);
        return libro;
    }

    /**
     * Informe de una temporada de todo el paso (Premium): un resumen con cada costalero de cada
     * cuadrilla y, detrás, la hoja de asistencia de cada una.
     *
     * @param cuadrillas cada una solo con los ensayos de esa temporada
     */
    @NonNull
    static HojaExcel informe(@NonNull Resources r, @NonNull String temporada, @NonNull List<DatosCuadrilla> cuadrillas) {
        HojaExcel libro = new HojaExcel();
        HojaExcel.Hoja resumen = libro.hoja(r.getString(R.string.informe_hoja_resumen));
        DatosCuadrilla primera = cuadrillas.get(0);
        resumen.fila(HojaExcel.texto(r.getString(R.string.informe_titulo, primera.paso.getPaso()), Estilo.TITULO));
        resumen.fila(HojaExcel.texto(primera.paso.getHermandadYCiudad(), Estilo.NORMAL));
        resumen.fila(HojaExcel.texto(temporada, Estilo.NORMAL));
        resumen.fila(HojaExcel.texto("", Estilo.NORMAL));
        resumen.fila(HojaExcel.texto(r.getString(R.string.informe_cuadrilla), Estilo.CABECERA),
                HojaExcel.texto(r.getString(R.string.excel_costalero), Estilo.CABECERA),
                HojaExcel.texto(r.getString(R.string.altura_cm), Estilo.CABECERA),
                HojaExcel.texto(r.getString(R.string.excel_vino), Estilo.CABECERA),
                HojaExcel.texto(r.getString(R.string.ensayos), Estilo.CABECERA),
                HojaExcel.texto("%", Estilo.CABECERA),
                HojaExcel.texto(r.getString(R.string.informe_faltas_seguidas), Estilo.CABECERA));
        for (DatosCuadrilla datos : cuadrillas) {
            for (Historial.Asistencia a : Historial.porCostalero(datos.ensayos, datos.costaleros)) {
                Costalero c = a.costalero;
                resumen.fila(HojaExcel.texto(datos.cuadrilla.nombre, Estilo.NORMAL),
                        HojaExcel.texto(c.getNombreCompleto(), Estilo.NORMAL),
                        c.getAltura() > 0 ? HojaExcel.numero(c.getAlturaTotal(), Estilo.CENTRADO) : null,
                        HojaExcel.numero(a.vino(), Estilo.CENTRADO),
                        HojaExcel.numero(a.total, Estilo.CENTRADO),
                        a.total == 0 ? null : HojaExcel.numero((double) a.vino() / a.total, Estilo.PORCENTAJE),
                        a.faltasSeguidas == 0 ? null : HojaExcel.numero(a.faltasSeguidas, Estilo.CENTRADO));
            }
        }
        resumen.anchos(22, 30, 9, 7, 9, 7, 9).fijar(5, 2);
        for (DatosCuadrilla datos : cuadrillas) {
            List<Ensayo> ensayos = new ArrayList<>(datos.ensayos);
            Collections.sort(ensayos, (a, b) -> a.fecha.compareTo(b.fecha));
            porCostalero(libro.hoja(datos.cuadrilla.nombre), r, datos, ensayos);
        }
        return libro;
    }

    private static void porCostalero(HojaExcel.Hoja hoja, Resources r, DatosCuadrilla datos, List<Ensayo> ensayos) {
        cabecera(hoja, r, datos, ensayos);
        List<Celda> titulos = new ArrayList<>();
        titulos.add(HojaExcel.texto(r.getString(R.string.excel_costalero), Estilo.CABECERA));
        titulos.add(HojaExcel.texto(r.getString(R.string.altura_cm), Estilo.CABECERA));
        for (Ensayo e : ensayos) titulos.add(HojaExcel.texto(diaYMes(e.fecha), Estilo.CABECERA));
        titulos.add(HojaExcel.texto(r.getString(R.string.excel_vino), Estilo.CABECERA));
        titulos.add(HojaExcel.texto(r.getString(R.string.ensayos), Estilo.CABECERA));
        titulos.add(HojaExcel.texto("%", Estilo.CABECERA));
        hoja.fila(titulos);

        for (Map.Entry<String, Costalero> persona : gente(datos, ensayos).entrySet()) {
            Costalero c = persona.getValue();
            List<Celda> fila = new ArrayList<>();
            fila.add(HojaExcel.texto(c.getNombreCompleto(), Estilo.NORMAL));
            fila.add(c.getAltura() > 0 ? HojaExcel.numero(c.getAlturaTotal(), Estilo.CENTRADO) : null);
            int vino = 0;
            int estaba = 0;
            for (Ensayo e : ensayos) {
                boolean enLista = e.estaba(persona.getKey());
                boolean presente = e.vino(persona.getKey());
                if (enLista) estaba++;
                if (presente) vino++;
                fila.add(HojaExcel.texto(presente ? SI : enLista ? "" : NO_ESTABA, Estilo.CENTRADO));
            }
            fila.add(HojaExcel.numero(vino, Estilo.CENTRADO));
            fila.add(HojaExcel.numero(estaba, Estilo.CENTRADO));
            fila.add(estaba == 0 ? null : HojaExcel.numero((double) vino / estaba, Estilo.PORCENTAJE));
            hoja.fila(fila);
        }
        hoja.fila(HojaExcel.texto("", Estilo.NORMAL));
        hoja.fila(HojaExcel.texto(r.getString(R.string.excel_leyenda, SI, NO_ESTABA), Estilo.NORMAL));

        double[] anchos = new double[ensayos.size() + 5];
        anchos[0] = 30;
        anchos[1] = 9;
        for (int i = 0; i < ensayos.size(); i++) anchos[2 + i] = 7;
        anchos[ensayos.size() + 2] = 7;
        anchos[ensayos.size() + 3] = 9;
        anchos[ensayos.size() + 4] = 7;
        hoja.anchos(anchos).fijar(5, 1);
    }

    private static void porEnsayo(HojaExcel.Hoja hoja, Resources r, DatosCuadrilla datos, List<Ensayo> ensayos) {
        cabecera(hoja, r, datos, ensayos);
        hoja.fila(HojaExcel.texto(r.getString(R.string.excel_fecha), Estilo.CABECERA),
                HojaExcel.texto(r.getString(R.string.excel_dia), Estilo.CABECERA),
                HojaExcel.texto(r.getString(R.string.excel_vinieron), Estilo.CABECERA),
                HojaExcel.texto(r.getString(R.string.excel_en_lista), Estilo.CABECERA),
                HojaExcel.texto("%", Estilo.CABECERA));
        for (Ensayo e : ensayos) {
            int vinieron = e.presentes().size();
            int total = e.nombres().size();
            hoja.fila(HojaExcel.texto(fechaCompleta(e.fecha), Estilo.NORMAL),
                    HojaExcel.texto(Fechas.diaSemana(e.fecha), Estilo.NORMAL),
                    HojaExcel.numero(vinieron, Estilo.CENTRADO),
                    HojaExcel.numero(total, Estilo.CENTRADO),
                    total == 0 ? null : HojaExcel.numero((double) vinieron / total, Estilo.PORCENTAJE));
        }
        hoja.anchos(14, 12, 10, 10, 8).fijar(5, 0);
    }

    private static void cabecera(HojaExcel.Hoja hoja, Resources r, DatosCuadrilla datos, List<Ensayo> ensayos) {
        hoja.fila(HojaExcel.texto(r.getString(R.string.excel_titulo, datos.cuadrilla.nombre, datos.paso.getPaso()),
                Estilo.TITULO));
        hoja.fila(HojaExcel.texto(datos.paso.getHermandadYCiudad(), Estilo.NORMAL));
        String periodo = ensayos.isEmpty() ? ""
                : ensayos.size() == 1 ? r.getString(R.string.excel_un_ensayo, fechaCompleta(ensayos.get(0).fecha))
                : r.getString(R.string.excel_varios_ensayos, ensayos.size(), fechaCompleta(ensayos.get(0).fecha),
                        fechaCompleta(ensayos.get(ensayos.size() - 1).fecha));
        hoja.fila(HojaExcel.texto(periodo, Estilo.NORMAL));
        hoja.fila(HojaExcel.texto("", Estilo.NORMAL));
    }

    /** Los de ahora y los que vinieron alguna vez y ya no están, por orden alfabético. */
    private static Map<String, Costalero> gente(DatosCuadrilla datos, List<Ensayo> ensayos) {
        Map<String, Costalero> todos = new LinkedHashMap<>();
        for (Costalero c : datos.costaleros) todos.put(c.getId(), c);
        for (Ensayo e : ensayos) {
            for (Map.Entry<String, String> n : e.nombres().entrySet()) {
                if (todos.containsKey(n.getKey())) continue;
                Costalero antiguo = new Costalero(n.getValue(), "", 0);
                todos.put(n.getKey(), antiguo);
            }
        }
        List<Map.Entry<String, Costalero>> orden = new ArrayList<>(todos.entrySet());
        Collections.sort(orden, (a, b) -> Textos.normalizar(a.getValue().getNombreCompleto())
                .compareTo(Textos.normalizar(b.getValue().getNombreCompleto())));
        Map<String, Costalero> ordenados = new LinkedHashMap<>();
        for (Map.Entry<String, Costalero> e : orden) ordenados.put(e.getKey(), e.getValue());
        return ordenados;
    }

    /** "2026-12-14" → "14/12" */
    private static String diaYMes(String fecha) {
        return fecha.substring(8, 10) + "/" + fecha.substring(5, 7);
    }

    /** "2026-12-14" → "14/12/2026" */
    private static String fechaCompleta(String fecha) {
        return diaYMes(fecha) + "/" + fecha.substring(0, 4);
    }
}
