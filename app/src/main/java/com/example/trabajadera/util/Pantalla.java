package com.example.trabajadera.util;

import android.content.Context;
import android.content.res.Configuration;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.trabajadera.logica.Formato;

import java.util.Locale;

/**
 * Pantalla siempre en español. Nuestros textos ya lo están, pero en un teléfono en otro idioma el
 * calendario y lo que lee el lector de pantalla saldrían en el suyo, mezclado con lo demás.
 */
public abstract class Pantalla extends AppCompatActivity {

    @Override
    protected void attachBaseContext(@NonNull Context base) {
        Locale.setDefault(Formato.ESPANOL);
        Configuration idioma = new Configuration();
        idioma.fontScale = 0; // en Android 6 nace a 1 y anularía el tamaño de letra elegido en el teléfono
        idioma.setLocale(Formato.ESPANOL);
        super.attachBaseContext(base.createConfigurationContext(idioma));
    }
}
