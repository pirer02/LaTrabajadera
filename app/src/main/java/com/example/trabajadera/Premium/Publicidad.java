package com.example.trabajadera.Premium;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

/** Los anuncios de quien no tiene Premium. En las pruebas no hay ninguno. */
public interface Publicidad {

    /** Al abrir la app: pide el consentimiento si la ley lo exige (UE) y prepara los anuncios. */
    void preparar(@NonNull Activity pantalla);

    /** Pone un banner en ese hueco mientras exista la vista, si toca. Si no, lo deja oculto. */
    void banner(@NonNull Fragment pantalla, @NonNull FrameLayout hueco);

    /** true si hay que ofrecer en Ajustes cambiar el consentimiento dado. */
    boolean hayOpcionesDePrivacidad();

    void opcionesDePrivacidad(@NonNull Activity pantalla);

    /** Pausas naturales tras las que cabe un anuncio a pantalla completa. */
    enum Pausa {
        /** Se ha guardado la lista del ensayo. */
        LISTA_GUARDADA,
        /** Se ha creado un paso o se han guardado sus datos. */
        PASO_GUARDADO,
        /** Se ha cambiado el plan de relevos. */
        RELEVOS_GUARDADOS,
        /** Se ha estado un rato mirando el historial. */
        HISTORIAL_VISTO,
        /** Se ha enviado el Excel, la imagen del mapa o los relevos: sale al volver a la app. */
        ENVIO;

        /** Todas salen al volver a la lista de pasos, menos la del envío. */
        public boolean enInicio() {
            return this != ENVIO;
        }
    }

    /** Apunta la pausa; el anuncio sale (si toca) al llegar a donde dice. */
    void pausa(@NonNull Pausa cual);

    /** La lista de pasos está a la vista. */
    void enInicio(@NonNull Activity pantalla);

    /** La app vuelve a estar a la vista, por ejemplo después de enviar algo por WhatsApp. */
    void alVolver(@NonNull Activity pantalla);

    /** Anuncios con aspecto de tarjeta para meterlos en una lista. */
    interface Nativos {
        /** Cuántos hay ya cargados: las filas de anuncio solo se ponen cuando hay uno que enseñar. */
        @NonNull
        LiveData<Integer> cargados();

        /** Una tarjeta de anuncio vacía. */
        @NonNull
        View crear(@NonNull ViewGroup padre);

        /** Pone en la tarjeta el anuncio número {@code cual}, de 0 a cargados - 1. */
        void pintar(@NonNull View tarjeta, int cual);
    }

    /** Pide hasta {@code cuantos} anuncios de lista, que se destruyen con la vista de la pantalla. */
    @NonNull
    Nativos nativos(@NonNull Fragment pantalla, int cuantos);

    /** Hay un vídeo listo para ofrecerlo a cambio de algo (sin Premium). */
    boolean hayVideo();

    /**
     * Pone el vídeo. Si se ve hasta el final, {@code alGanar} se llama al cerrarlo.
     *
     * @return false si no había ningún vídeo listo
     */
    boolean verVideo(@NonNull Activity pantalla, @NonNull Runnable alGanar);

    /** Sin anuncios de lista: nunca hay ninguno cargado. */
    Nativos SIN_NATIVOS = new Nativos() {
        private final LiveData<Integer> cero = new MutableLiveData<>(0);

        @NonNull @Override public LiveData<Integer> cargados() { return cero; }
        @NonNull @Override public View crear(@NonNull ViewGroup padre) { return new View(padre.getContext()); }
        @Override public void pintar(@NonNull View tarjeta, int cual) {}
    };

    /** Sin anuncios: para las pruebas. */
    Publicidad NINGUNA = new Publicidad() {
        @Override public void preparar(@NonNull Activity pantalla) {}
        @Override public void banner(@NonNull Fragment pantalla, @NonNull FrameLayout hueco) { hueco.setVisibility(View.GONE); }
        @Override public boolean hayOpcionesDePrivacidad() { return false; }
        @Override public void opcionesDePrivacidad(@NonNull Activity pantalla) {}
        @Override public void pausa(@NonNull Pausa cual) {}
        @Override public void enInicio(@NonNull Activity pantalla) {}
        @Override public void alVolver(@NonNull Activity pantalla) {}
        @NonNull @Override public Nativos nativos(@NonNull Fragment pantalla, int cuantos) { return SIN_NATIVOS; }
        @Override public boolean hayVideo() { return false; }
        @Override public boolean verVideo(@NonNull Activity pantalla, @NonNull Runnable alGanar) { return false; }
    };
}
