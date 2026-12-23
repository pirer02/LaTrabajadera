package com.example.trabajadera;

import android.app.Application;

import androidx.annotation.OptIn;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.PredictiveBackControl;

import com.example.trabajadera.datos.Dependencias;

public class TrabajaderaApp extends Application {

    @Override
    @OptIn(markerClass = PredictiveBackControl.class)
    public void onCreate() {
        super.onCreate();
        // Con la vista previa de "Atrás", una pulsación rápida del botón deja la animación a medias y
        // la pantalla congelada (comprobado con fragment 1.8.9). Sin ella se vuelve igual, sin el fallo.
        FragmentManager.enablePredictiveBack(false);
        Dependencias.iniciar(this);
    }
}
