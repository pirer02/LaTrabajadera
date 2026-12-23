package com.example.trabajadera;

/** Lo que se puede hacer con un paso desde la pantalla de inicio. */
public enum Destino {
    /** Pasar lista, que es lo que se hace al tocar la tarjeta. */
    LISTA,
    /** Ver cómo quedaron repartidos la última vez, sin pasar lista. */
    MAPA,
    HISTORIAL,
    /** El plan de relevos es del paso entero: no hace falta elegir cuadrilla. */
    RELEVOS,
    EDITAR
}
