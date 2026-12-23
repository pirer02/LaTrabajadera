package com.example.trabajadera.Inicio_Seguridad;

import android.graphics.Color;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.example.trabajadera.databinding.ActivityMainBinding;
import com.example.trabajadera.datos.TipoPropietario;
import com.example.trabajadera.util.Bordes;
import com.example.trabajadera.util.BotonEspera;
import com.example.trabajadera.util.Pantalla;
import com.google.android.material.snackbar.Snackbar;

/** Entrar con Google. La primera vez se crea la cuenta sola. */
public class MainActivity extends Pantalla {

    private ActivityMainBinding v;
    private AccesoViewModel modelo;
    private Identificacion identificacion;

    @Override
    protected void onCreate(@Nullable Bundle estado) {
        // El terciopelo siempre es oscuro: los iconos de la barra de estado, claros
        EdgeToEdge.enable(this, SystemBarStyle.dark(Color.TRANSPARENT));
        super.onCreate(estado);
        modelo = new ViewModelProvider(this).get(AccesoViewModel.class);
        identificacion = new Identificacion(this, new Identificacion.Destino() {
            @Override public void token(@NonNull TipoPropietario con, @NonNull String token) { modelo.entrar(con, token); }
            @Override public void sinToken(int mensaje) { modelo.fallido(mensaje); }
        });
        v = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(v.getRoot());
        Bordes.menosBarraInferior(v.raiz);
        Bordes.barraInferior(v.formulario);

        v.botonGoogle.setOnClickListener(b -> empezar(TipoPropietario.GOOGLE));

        modelo.enMarcha().observe(this, this::mostrarEspera);
        modelo.aviso().observe(this, evento -> {
            Integer texto = evento.consumir();
            if (texto != null) Snackbar.make(v.getRoot(), texto, Snackbar.LENGTH_LONG).setTextMaxLines(5).show();
        });
        modelo.dentro().observe(this, evento -> {
            if (evento.consumir() != null) Rutas.continuar(this);
        });
    }

    private void empezar(@NonNull TipoPropietario con) {
        if (modelo.empezar(con)) identificacion.pedir(con);
    }

    private void mostrarEspera(@Nullable TipoPropietario enMarcha) {
        BotonEspera.poner(v.botonGoogle, enMarcha == TipoPropietario.GOOGLE);
        v.botonGoogle.setEnabled(enMarcha == null);
    }
}
