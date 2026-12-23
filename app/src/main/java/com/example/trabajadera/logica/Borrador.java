package com.example.trabajadera.logica;

import androidx.annotation.NonNull;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Lista que se quedó a medio cambiar porque Android cerró la app en segundo plano. */
public final class Borrador {

    private Borrador() {}

    /**
     * Junta lo que se había cambiado con lo que haya ahora en la base de datos, donde otro teléfono puede
     * haber guardado mientras tanto. De cada costalero vale el del borrador si se había tocado y, si no,
     * el de ahora.
     *
     * @param antes    la lista antes de tocar nada
     * @param borrador como se quedó
     * @param ahora    la de la base de datos
     */
    @NonNull
    public static ArrayList<Costalero> recuperar(@NonNull Collection<Costalero> antes,
                                                 @NonNull Collection<Costalero> borrador,
                                                 @NonNull Collection<Costalero> ahora) {
        Map<String, Costalero> originales = porId(antes);
        Map<String, Costalero> cambiados = porId(borrador);
        ArrayList<Costalero> lista = new ArrayList<>();
        for (Costalero c : ahora) {
            Costalero original = originales.get(c.getId());
            Costalero cambiado = cambiados.remove(c.getId());
            if (cambiado != null) lista.add(cambiado.igualQue(original) ? c : cambiado);
            else if (original == null) lista.add(c); // lo ha añadido el otro teléfono
            // y si no, es que se había quitado aquí
        }
        // Los que quedan no están en la base de datos: si antes sí, los ha borrado el otro; si no, son altas
        for (Costalero c : borrador) {
            if (cambiados.containsKey(c.getId()) && !originales.containsKey(c.getId())) lista.add(c);
        }
        return lista;
    }

    private static Map<String, Costalero> porId(Collection<Costalero> gente) {
        Map<String, Costalero> mapa = new HashMap<>();
        for (Costalero c : gente) mapa.put(c.getId(), c);
        return mapa;
    }
}
