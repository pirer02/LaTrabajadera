package com.example.trabajadera.logica;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.PasarLista.PositionCell;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Reparto de los costaleros debajo del paso: filas (trabajaderas) con sus puestos.
 * Garantiza que nadie se pierde: quien no cabe queda en {@link #fuera()}.
 */
public final class Cuadrante {

    public static final int PUESTOS_POR_DEFECTO = 5;

    private final int puestos;
    private final List<List<PositionCell>> filas = new ArrayList<>();
    private final List<Costalero> fuera = new ArrayList<>();

    public Cuadrante(int trabajaderas, int puestosPorTrabajadera) {
        puestos = Math.max(1, puestosPorTrabajadera);
        for (int f = 0; f < Math.max(1, trabajaderas); f++) {
            List<PositionCell> fila = new ArrayList<>();
            for (int c = 0; c < puestos; c++) {
                fila.add(new PositionCell(f, c, f * puestos + c + 1));
            }
            filas.add(fila);
        }
    }

    /**
     * Trabajaderas necesarias cuando el paso no las tiene anotadas (pasos guardados con
     * versiones antiguas): las que ocupan los costaleros ya colocados o, si no, las que caben.
     */
    public static int trabajaderasPara(int anotadas, int puestos, @NonNull List<Costalero> costaleros) {
        if (anotadas > 0) return anotadas;
        int necesarias = (costaleros.size() + puestos - 1) / puestos;
        for (Costalero c : costaleros) necesarias = Math.max(necesarias, c.getFila() + 1);
        return Math.max(1, necesarias);
    }

    @NonNull public List<List<PositionCell>> filas() { return filas; }
    @NonNull public List<Costalero> fuera() { return fuera; }
    public int puestosTotales() { return filas.size() * puestos; }

    public int ocupados() {
        int total = 0;
        for (List<PositionCell> fila : filas) {
            for (PositionCell celda : fila) if (!celda.isEmpty()) total++;
        }
        return total;
    }

    /** Cada uno a su puesto guardado; quien no tenga (o lo tenga ocupado), al primer hueco libre. */
    public void colocarGuardados(@NonNull List<Costalero> costaleros) {
        vaciar();
        List<Costalero> pendientes = new ArrayList<>();
        for (Costalero c : costaleros) {
            PositionCell celda = celda(c.getPosicionAbs());
            if (celda != null && celda.isEmpty()) celda.costalero = c;
            else pendientes.add(c);
        }
        for (Costalero c : pendientes) {
            PositionCell hueco = primerHueco();
            if (hueco != null) hueco.costalero = c;
            else fuera.add(c);
        }
        renumerar();
    }

    /** Los más altos delante y, dentro de cada trabajadera, de los extremos hacia el centro. */
    public void colocarPorAltura(@NonNull List<Costalero> costaleros) {
        vaciar();
        List<Costalero> ordenados = new ArrayList<>(costaleros);
        Collections.sort(ordenados, (a, b) -> {
            int porAltura = Double.compare(b.getAlturaTotal(), a.getAlturaTotal());
            return porAltura != 0 ? porAltura : a.getNombreCompleto().compareTo(b.getNombreCompleto());
        });
        int siguiente = 0;
        for (List<PositionCell> fila : filas) {
            for (int i = 0; i < puestos && siguiente < ordenados.size(); i++) {
                int columna = i % 2 == 0 ? i / 2 : puestos - 1 - i / 2;
                fila.get(columna).costalero = ordenados.get(siguiente++);
            }
        }
        while (siguiente < ordenados.size()) fuera.add(ordenados.get(siguiente++));
        renumerar();
    }

    public void intercambiar(@NonNull PositionCell a, @NonNull PositionCell b) {
        Costalero temporal = a.costalero;
        a.costalero = b.costalero;
        b.costalero = temporal;
        renumerar();
    }

    /** Mete en el puesto a alguien de fuera; quien lo ocupaba pasa a estar fuera. */
    public void sustituir(@NonNull PositionCell celda, @NonNull Costalero entra) {
        if (!fuera.remove(entra)) return;
        if (celda.costalero != null) fuera.add(celda.costalero);
        celda.costalero = entra;
        renumerar();
    }

    public void moverTrabajadera(int desde, int hasta) {
        if (desde == hasta || desde < 0 || hasta < 0 || desde >= filas.size() || hasta >= filas.size()) return;
        filas.add(hasta, filas.remove(desde));
        renumerar();
    }

    @Nullable
    public PositionCell celda(int posicionAbs) {
        if (posicionAbs < 1 || posicionAbs > puestosTotales()) return null;
        return filas.get((posicionAbs - 1) / puestos).get((posicionAbs - 1) % puestos);
    }

    @Nullable
    private PositionCell primerHueco() {
        for (List<PositionCell> fila : filas) {
            for (PositionCell celda : fila) if (celda.isEmpty()) return celda;
        }
        return null;
    }

    private void vaciar() {
        fuera.clear();
        for (List<PositionCell> fila : filas) {
            for (PositionCell celda : fila) celda.costalero = null;
        }
    }

    /** Deja a celdas y costaleros con el número de puesto que les toca ahora. */
    private void renumerar() {
        for (int f = 0; f < filas.size(); f++) {
            List<PositionCell> fila = filas.get(f);
            for (int c = 0; c < fila.size(); c++) {
                PositionCell celda = fila.get(c);
                celda.fila = f;
                celda.columna = c;
                celda.posicionAbs = f * puestos + c + 1;
                if (celda.costalero != null) celda.costalero.ponerEn(f, c, celda.posicionAbs);
            }
        }
        for (Costalero c : fuera) c.quitarPuesto();
    }
}
