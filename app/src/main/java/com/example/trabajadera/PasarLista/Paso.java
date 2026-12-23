package com.example.trabajadera.PasarLista;

import androidx.annotation.NonNull;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Paso implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Los dos tipos, tal como se guardan. */
    public static final String PALIO = "Palio";
    public static final String MISTERIO = "Misterio";

    private String id = "";
    private String capataz = "";
    private String ciudad = "";
    private String hermandad = "";
    private String paso = "";
    private String tipoPaso = "";
    private int trabajaderas;
    private int costaleros;
    /** Quién lo creó, si es de otro capataz que lo ha compartido; vacío si es propio. */
    private String propietario = "";
    private String propietarioNombre = "";
    /** Días en que el capataz empezó una temporada nueva. Null en uno guardado por una versión anterior. */
    private ArrayList<String> temporadas = new ArrayList<>();

    /**
     * Lo que identifica al paso en toda la app. En los compartidos lleva delante a su dueño
     * ("dueño/paso"), porque sus datos están en la cuenta de otro.
     */
    @NonNull public String getId() { return propietario.isEmpty() ? id : propietario + "/" + id; }
    /** El identificador del documento, sin el dueño. */
    @NonNull public String getIdDocumento() { return id; }
    public void setId(@NonNull String id) { this.id = id; }

    public boolean esCompartido() { return !propietario.isEmpty(); }
    @NonNull public String getPropietario() { return propietario; }
    @NonNull public String getPropietarioNombre() { return propietarioNombre; }
    public void setPropietario(@NonNull String uid, @NonNull String nombre) {
        propietario = uid;
        propietarioNombre = nombre;
    }

    @NonNull public String getCapataz() { return capataz; }
    public void setCapataz(@NonNull String capataz) { this.capataz = capataz; }

    @NonNull public String getCiudad() { return ciudad; }
    public void setCiudad(@NonNull String ciudad) { this.ciudad = ciudad; }

    @NonNull public String getHermandad() { return hermandad; }
    public void setHermandad(@NonNull String hermandad) { this.hermandad = hermandad; }

    /** Nombre del palio o del misterio. */
    @NonNull public String getPaso() { return paso; }
    public void setPaso(@NonNull String paso) { this.paso = paso; }

    @NonNull public String getTipoPaso() { return tipoPaso; }
    public void setTipoPaso(@NonNull String tipoPaso) { this.tipoPaso = tipoPaso; }
    public boolean esMisterio() { return MISTERIO.equalsIgnoreCase(tipoPaso); }

    /** 0 en pasos guardados con versiones antiguas, que no lo anotaban. */
    public int getTrabajaderas() { return trabajaderas; }
    public void setTrabajaderas(int trabajaderas) { this.trabajaderas = trabajaderas; }

    /** Máximo de costaleros previsto para el paso. */
    public int getCostaleros() { return costaleros; }
    public void setCostaleros(int costaleros) { this.costaleros = costaleros; }

    /** Días en que empezó una temporada nueva, en el orden en que se apuntaron. */
    @NonNull
    public List<String> getTemporadas() {
        return temporadas == null ? Collections.emptyList() : Collections.unmodifiableList(temporadas);
    }

    public void setTemporadas(@NonNull List<String> dias) { temporadas = new ArrayList<>(dias); }

    /** "Hermandad · Ciudad", sin separador suelto si falta alguno. */
    @NonNull
    public String getHermandadYCiudad() {
        if (hermandad.isEmpty()) return ciudad;
        return ciudad.isEmpty() ? hermandad : hermandad + " · " + ciudad;
    }

    @NonNull
    public Paso copia() {
        Paso p = new Paso();
        p.id = id;
        p.capataz = capataz;
        p.ciudad = ciudad;
        p.hermandad = hermandad;
        p.paso = paso;
        p.tipoPaso = tipoPaso;
        p.trabajaderas = trabajaderas;
        p.costaleros = costaleros;
        p.propietario = propietario;
        p.propietarioNombre = propietarioNombre;
        p.temporadas = new ArrayList<>(getTemporadas());
        return p;
    }

    public boolean igualQue(@NonNull Paso otro) {
        return id.equals(otro.id) && capataz.equals(otro.capataz) && ciudad.equals(otro.ciudad)
                && hermandad.equals(otro.hermandad) && paso.equals(otro.paso)
                && tipoPaso.equals(otro.tipoPaso) && trabajaderas == otro.trabajaderas
                && costaleros == otro.costaleros && propietario.equals(otro.propietario)
                && propietarioNombre.equals(otro.propietarioNombre)
                && getTemporadas().equals(otro.getTemporadas());
    }
}
