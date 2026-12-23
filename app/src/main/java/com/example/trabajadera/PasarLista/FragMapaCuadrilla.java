package com.example.trabajadera.PasarLista;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.PopupMenu;
import androidx.lifecycle.ViewModelProvider;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.FragPrincipal;
import com.example.trabajadera.PasarLista.Mapa.FragMapaBase;
import com.example.trabajadera.PasarLista.Mapa.ImagenMapa;
import com.example.trabajadera.R;
import com.example.trabajadera.datos.DatosCuadrilla;
import com.example.trabajadera.datos.EstadoGuardado;
import com.example.trabajadera.logica.Cuadrante;
import com.example.trabajadera.logica.EditorMapa;
import com.example.trabajadera.logica.Fechas;
import com.example.trabajadera.logica.Historial;
import com.example.trabajadera.util.Bordes;
import com.example.trabajadera.util.BotonEspera;
import com.example.trabajadera.util.Compartir;
import com.example.trabajadera.util.Estado;
import com.example.trabajadera.util.Salida;

import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.TimeZone;
import com.example.trabajadera.datos.Dependencias;
import com.example.trabajadera.Premium.Publicidad;

/** Reparto de los que han venido hoy. */
public class FragMapaCuadrilla extends FragMapaBase {

    private MapaViewModel modelo;
    private MenuItem compartir;
    private Salida salida;

    @NonNull
    public static FragMapaCuadrilla para(@NonNull String idPaso, @NonNull String idCuadrilla) {
        FragMapaCuadrilla f = new FragMapaCuadrilla();
        f.setArguments(FragEditarPaso.argumentos(idPaso, idCuadrilla));
        return f;
    }

    @Override
    public void onCreate(@Nullable Bundle estado) {
        super.onCreate(estado);
        modelo = new ViewModelProvider(this).get(MapaViewModel.class);
        salida = new Salida(this, modelo.ocupado()::getValue, modelo::hayCambios);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estado) {
        super.onViewCreated(vista, estado);
        Bordes.margenSuperior(v.barra);
        v.barra.setNavigationOnClickListener(b -> salida.atras());
        compartir = v.barra.getMenu().add(Menu.NONE, R.id.compartir_mapa, Menu.NONE, R.string.compartir_mapa)
                .setIcon(R.drawable.ic_compartir);
        compartir.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        compartir.setVisible(false);
        compartir.setOnMenuItemClickListener(m -> {
            elegirCompartir();
            return true;
        });

        modelo.estado().observe(getViewLifecycleOwner(), this::pintarEstado);
        modelo.ocupado().observe(getViewLifecycleOwner(), ocupado -> {
            BotonEspera.poner(v.botonGuardar, ocupado);
            v.botonOrdenar.setEnabled(!ocupado);
        });
        modelo.error().observe(getViewLifecycleOwner(), evento -> {
            Integer texto = evento.consumir();
            if (texto != null) avisar(texto);
        });
        modelo.terminado().observe(getViewLifecycleOwner(), evento -> {
            EstadoGuardado guardado = evento.consumir();
            if (guardado == null) return;
            FragPrincipal.volverCon(this, guardado == EstadoGuardado.SINCRONIZADO
                    ? R.string.mapa_guardado : R.string.guardado_pendiente);
        });
    }

    private void pintarEstado(@NonNull Estado<EditorMapa> estado) {
        boolean listo = estado.datos != null && !modelo.presentes().isEmpty();
        v.barra.setSubtitle(modelo.subtitulo());
        v.barraInferior.setVisibility(listo ? View.VISIBLE : View.GONE);
        compartir.setVisible(listo);
        v.cabeceraMapa.setVisibility(listo ? View.VISIBLE : View.GONE);
        if (estado.estaCargando()) {
            panel.mostrarEspera();
        } else if (estado.datos == null) {
            panel.mostrarMensaje(R.drawable.ic_error, getString(R.string.lista_error_titulo),
                    getString(estado.error), R.string.reintentar, modelo::cargar);
        } else if (!listo) {
            panel.mostrarMensaje(R.drawable.ic_grupo, getString(R.string.mapa_vacio_titulo),
                    getString(R.string.mapa_vacio_texto));
        } else {
            mostrarMapa(estado.datos);
        }
    }

    /** Sin Premium la imagen lleva la marca de la app, que también se puede quitar viendo un vídeo. */
    private void elegirCompartir() {
        boolean premium = Dependencias.premium();
        if (premium || !Dependencias.publicidad().hayVideo()) {
            compartirMapa(!premium);
            return;
        }
        View ancla = v.barra.findViewById(R.id.compartir_mapa);
        PopupMenu menu = new PopupMenu(requireContext(), ancla != null ? ancla : v.barra);
        menu.getMenu().add(R.string.mapa_con_marca).setOnMenuItemClickListener(m -> {
            compartirMapa(true);
            return true;
        });
        menu.getMenu().add(R.string.mapa_sin_marca_video).setOnMenuItemClickListener(m -> {
            if (!Dependencias.publicidad().verVideo(requireActivity(), () -> {
                if (isAdded()) compartirMapa(false);
            })) avisar(R.string.video_no_hay);
            return true;
        });
        menu.show();
    }

    /** Como imagen, que es como se reparte por el grupo de la cuadrilla. */
    private void compartirMapa(boolean conMarca) {
        Cuadrante cuadrante = cuadranteActual();
        DatosCuadrilla datos = modelo.datos();
        if (cuadrante == null || datos == null) return;
        String hoy = Fechas.larga(Historial.hoy(System.currentTimeMillis(), TimeZone.getDefault()));
        String titulo = datos.paso.getPaso();
        // Se dibuja aquí, con el reparto de este momento; en segundo plano solo se guarda
        Bitmap imagen = ImagenMapa.dibujar(requireContext(), cuadrante, titulo,
                getString(R.string.dos_datos, datos.cuadrilla.nombre, hoy), conMarca);
        Compartir.archivo(this, getString(R.string.mapa_archivo, titulo, datos.cuadrilla.nombre) + ".png",
                "image/png", archivo -> {
                    try (FileOutputStream salida = new FileOutputStream(archivo)) {
                        if (!imagen.compress(Bitmap.CompressFormat.PNG, 100, salida)) throw new IOException();
                    } finally {
                        imagen.recycle();
                    }
                }, () -> avisar(R.string.error_compartir),
                () -> Dependencias.publicidad().pausa(Publicidad.Pausa.ENVIO));
    }

    @NonNull
    @Override
    protected List<Costalero> costaleros() {
        return modelo.presentes();
    }

    @Override
    protected void alCambiarReparto(boolean aMano) {
        modelo.marcarTocado();
    }

    @Override
    protected void alCorregirDatos() {
        modelo.marcarTocado();
    }

    @Override
    protected void alGuardar() {
        modelo.guardar();
    }
}
