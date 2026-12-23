package com.example.trabajadera.logica;

/**
 * Cuándo puede salir un anuncio a pantalla completa. Pocos y en pausas naturales: un capataz harto
 * de anuncios deja la app, y AdMob castiga los que salen a cada paso.
 */
public final class FrecuenciaAnuncios {

    /** Como mucho uno cada cuarto de hora, sume lo que sume (vídeos voluntarios incluidos). */
    public static final long CADA_MS = 15 * 60_000L;
    /** Los primeros días, ninguno: quien estrena la app tiene que verla limpia. */
    public static final long GRACIA_MS = 3 * 24 * 60 * 60_000L;

    private FrecuenciaAnuncios() {}

    /**
     * @param instalada cuándo se instaló la app
     * @param ultimo cuándo salió el último, o 0 si nunca
     */
    public static boolean toca(long ahora, long instalada, long ultimo) {
        if (ahora - instalada < GRACIA_MS) return false;
        // Si el reloj se ha atrasado, no se espera a que vuelva a esa hora
        return ultimo <= 0 || ultimo > ahora || ahora - ultimo >= CADA_MS;
    }
}
