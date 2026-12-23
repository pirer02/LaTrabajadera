package com.example.trabajadera.Inicio_Seguridad;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

/** Puerta de entrada: enseña el emblema mientras arranca y deja paso a la pantalla que toque. */
public class PantallaCarga extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle estado) {
        SplashScreen.installSplashScreen(this);
        super.onCreate(estado);
        Rutas.continuar(this);
    }
}
