package com.example.trabajadera.falsos;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.trabajadera.Premium.Publicidad;

/** Apunta cuándo saldría cada anuncio, sin cargar ninguno de verdad. */
public class PublicidadFalsa implements Publicidad {

    @Nullable public volatile Pausa pendiente;
    public volatile int completos;
    /** Cuántos anuncios de lista hay «cargados» en cada pantalla. */
    public volatile int nativos;
    public volatile boolean hayVideo;
    public volatile int videos;
    /** Si el vídeo se ve hasta el final y se gana lo prometido. */
    public volatile boolean videoEntero = true;

    @Override public void preparar(@NonNull Activity pantalla) {}
    @Override public void banner(@NonNull Fragment pantalla, @NonNull FrameLayout hueco) { hueco.setVisibility(View.GONE); }
    @Override public boolean hayOpcionesDePrivacidad() { return false; }
    @Override public void opcionesDePrivacidad(@NonNull Activity pantalla) {}

    @Override
    public void pausa(@NonNull Pausa cual) {
        pendiente = cual;
    }

    @Override
    public void enInicio(@NonNull Activity pantalla) {
        if (pendiente == null || !pendiente.enInicio()) return;
        pendiente = null;
        completos++;
    }

    @Override
    public void alVolver(@NonNull Activity pantalla) {
        if (pendiente != Pausa.ENVIO) return;
        pendiente = null;
        completos++;
    }

    @NonNull
    @Override
    public Nativos nativos(@NonNull Fragment pantalla, int cuantos) {
        int hay = Math.min(nativos, cuantos);
        return new Nativos() {
            private final LiveData<Integer> cargados = new MutableLiveData<>(hay);

            @NonNull
            @Override
            public LiveData<Integer> cargados() {
                return cargados;
            }

            @NonNull
            @Override
            public View crear(@NonNull ViewGroup padre) {
                FrameLayout tarjeta = new FrameLayout(padre.getContext());
                tarjeta.setLayoutParams(new ViewGroup.MarginLayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                TextView texto = new TextView(padre.getContext());
                texto.setPadding(0, 60, 0, 60);
                tarjeta.addView(texto);
                return tarjeta;
            }

            @Override
            public void pintar(@NonNull View tarjeta, int cual) {
                ((TextView) ((FrameLayout) tarjeta).getChildAt(0)).setText("Anuncio falso " + cual);
            }
        };
    }

    @Override
    public boolean hayVideo() {
        return hayVideo;
    }

    @Override
    public boolean verVideo(@NonNull Activity pantalla, @NonNull Runnable alGanar) {
        if (!hayVideo) return false;
        videos++;
        if (videoEntero) alGanar.run();
        return true;
    }
}
