package com.example.trabajadera.CrearPaso.Costaleros;

import androidx.annotation.NonNull;

import com.example.trabajadera.logica.Formato;
import com.example.trabajadera.logica.Telefonos;

import java.io.Serializable;
import java.util.UUID;

public class Costalero implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final double SUPLEMENTO_MAXIMO = 15;
    public static final int SIN_PUESTO = -1;

    private String id;
    private String nombre;
    private String apellido;
    private double altura;
    private double suplementos;
    private boolean asistencia;
    /** Opcional. Puede ser null en un costalero guardado por una versión anterior de la app. */
    private String telefono = "";

    private int fila = SIN_PUESTO;
    private int columna = SIN_PUESTO;
    private int posicionAbs = SIN_PUESTO;

    public Costalero(@NonNull String nombre, @NonNull String apellido, double altura) {
        this.id = UUID.randomUUID().toString();
        this.nombre = nombre;
        this.apellido = apellido;
        this.altura = Formato.redondear(altura);
    }

    @NonNull
    public Costalero copia() {
        Costalero c = new Costalero(nombre, apellido, altura);
        c.id = id;
        c.suplementos = suplementos;
        c.asistencia = asistencia;
        c.telefono = telefono;
        c.fila = fila;
        c.columna = columna;
        c.posicionAbs = posicionAbs;
        return c;
    }

    /** La misma persona marcada como presente o ausente. */
    @NonNull
    public Costalero conAsistencia(boolean asistencia) {
        Costalero c = copia();
        c.asistencia = asistencia;
        return c;
    }

    /** Copia de otro lo que se puede corregir en su ficha. No toca ni el puesto ni la asistencia. */
    public void corregir(@NonNull Costalero otro) {
        nombre = otro.nombre;
        apellido = otro.apellido;
        altura = otro.altura;
        suplementos = otro.suplementos;
        telefono = otro.getTelefono();
    }

    /** true si guardar este costalero dejaría el mismo documento que guardar el otro. */
    public boolean igualQue(Costalero otro) {
        return otro != null
                && id.equals(otro.id)
                && nombre.equals(otro.nombre)
                && apellido.equals(otro.apellido)
                && altura == otro.altura
                && suplementos == otro.suplementos
                && asistencia == otro.asistencia
                && getTelefono().equals(otro.getTelefono())
                && posicionAbs == otro.posicionAbs;
    }

    @NonNull public String getId() { return id; }
    public void setId(@NonNull String id) { this.id = id; }

    @NonNull public String getNombre() { return nombre; }
    @NonNull public String getApellido() { return apellido; }
    @NonNull public String getNombreCompleto() { return (nombre + " " + apellido).trim(); }

    public double getAltura() { return altura; }

    public double getSuplementos() { return suplementos; }
    public void setSuplementos(double suplementos) { this.suplementos = Formato.redondear(suplementos); }

    public double getAlturaTotal() { return Formato.redondear(altura + suplementos); }

    /** Solo cifras y quizá un "+" delante; vacío si no se sabe. */
    @NonNull public String getTelefono() { return telefono == null ? "" : telefono; }
    public void setTelefono(@NonNull String telefono) { this.telefono = Telefonos.limpiar(telefono); }

    public boolean isAsistencia() { return asistencia; }
    public void setAsistencia(boolean asistencia) { this.asistencia = asistencia; }

    public int getFila() { return fila; }
    public int getColumna() { return columna; }
    /** Número de puesto contando desde 1, o {@link #SIN_PUESTO}. */
    public int getPosicionAbs() { return posicionAbs; }

    public void ponerEn(int fila, int columna, int posicionAbs) {
        this.fila = fila;
        this.columna = columna;
        this.posicionAbs = posicionAbs;
    }

    public void quitarPuesto() {
        ponerEn(SIN_PUESTO, SIN_PUESTO, SIN_PUESTO);
    }
}
