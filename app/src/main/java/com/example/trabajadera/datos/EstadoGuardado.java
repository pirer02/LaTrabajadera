package com.example.trabajadera.datos;

public enum EstadoGuardado {
    SINCRONIZADO,
    /** Guardado en el teléfono; Firestore lo subirá solo cuando haya conexión. */
    PENDIENTE
}
