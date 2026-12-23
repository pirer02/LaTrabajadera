package com.example.trabajadera.PasarLista;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.os.BundleCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.R;
import com.example.trabajadera.datos.DatosCuadrilla;
import com.example.trabajadera.datos.Ensayo;
import com.example.trabajadera.datos.EstadoGuardado;
import com.example.trabajadera.logica.Fechas;
import com.example.trabajadera.logica.Formato;
import com.example.trabajadera.util.ConfirmacionDialog;
import com.example.trabajadera.util.ElegirFecha;
import com.example.trabajadera.util.Navegacion;

import java.util.ArrayList;

/** Un ensayo del historial: corregir quién vino, cambiarle el día o eliminarlo. */
public class FragEnsayo extends FragListaBase<EnsayoViewModel> {

    /** Resultado que recibe el historial cuando aquí se ha guardado o eliminado algo. */
    static final String CAMBIADO = "ensayoCambiado";
    private static final String ANTERIOR = "anterior";
    private static final String AHORA = "ahora";
    private static final String PENDIENTE = "pendiente";
    private static final String ELIMINAR = "eliminarEnsayo";
    private static final String NOMBRE_PASO = "nombrePaso";

    private ElegirFecha elegirFecha;

    /** @param ensayo el que se va a corregir, o null para apuntar uno nuevo en esa fecha */
    @NonNull
    static FragEnsayo para(@NonNull String idPaso, @NonNull DatosCuadrilla datos,
                           @Nullable Ensayo ensayo, @NonNull String fecha) {
        ArrayList<Costalero> gente = new ArrayList<>();
        if (ensayo != null) gente.addAll(ensayo.gente(datos.costaleros));
        else for (Costalero c : datos.costaleros) gente.add(c.conAsistencia(false));
        ArrayList<String> ocupadas = new ArrayList<>();
        for (Ensayo e : datos.ensayos) if (e != ensayo) ocupadas.add(e.fecha);

        Bundle b = FragEditarPaso.argumentos(idPaso, datos.cuadrilla.id);
        b.putSerializable(EnsayoViewModel.ENSAYO, ensayo);
        b.putString(EnsayoViewModel.FECHA, fecha);
        b.putSerializable(EnsayoViewModel.GENTE, gente);
        b.putStringArrayList(EnsayoViewModel.OCUPADAS, ocupadas);
        b.putString(NOMBRE_PASO, datos.paso.getPaso());
        FragEnsayo f = new FragEnsayo();
        f.setArguments(b);
        return f;
    }

    /** Pasa al historial lo que se ha hecho aquí y devuelve el aviso que hay que enseñar. */
    static int aplicar(@NonNull Bundle resultado, @NonNull HistorialViewModel historial) {
        Ensayo ahora = BundleCompat.getSerializable(resultado, AHORA, Ensayo.class);
        historial.aplicar(resultado.getString(ANTERIOR), ahora);
        return resultado.getBoolean(PENDIENTE) ? R.string.guardado_pendiente
                : ahora == null ? R.string.ensayo_eliminado : R.string.ensayo_guardado;
    }

    @NonNull
    @Override
    protected EnsayoViewModel crearModelo() {
        return new ViewModelProvider(this).get(EnsayoViewModel.class);
    }

    @NonNull
    @Override
    protected AsistenciaAdapter crearAdaptador() {
        return new AsistenciaAdapter(modelo::cambiarAsistencia, null, null);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estado) {
        super.onViewCreated(vista, estado);
        elegirFecha = new ElegirFecha(getChildFragmentManager(), fecha -> {
            if (!modelo.cambiarFecha(fecha)) avisar(getString(R.string.ensayo_repetido, Fechas.corta(fecha)));
        });
        v.barra.setTitle(R.string.ensayo);
        ponerAccion(R.string.ensayo_cambiar_fecha, R.drawable.ic_calendario,
                () -> elegirFecha.abrir(modelo.fecha().getValue()));
        ponerAccion(R.string.avisar_ausentes, R.drawable.ic_mensaje, () -> avisarAusentes(
                requireArguments().getString(NOMBRE_PASO, ""), modelo.fecha().getValue()));
        Ensayo guardado = modelo.ensayo();
        if (guardado != null) {
            ponerAccion(R.string.eliminar, R.drawable.ic_borrar, () -> ConfirmacionDialog.advertir(
                    getChildFragmentManager(), ELIMINAR, R.string.eliminar_ensayo_titulo,
                    getString(R.string.eliminar_ensayo_texto, Fechas.corta(guardado.fecha)),
                    R.string.eliminar, null));
        }
        v.cabecera.setVisibility(View.VISIBLE);
        v.botones.setVisibility(View.VISIBLE);
        v.botonAnadir.setVisibility(View.GONE);
        v.botonGuardar.setText(R.string.guardar);

        getChildFragmentManager().setFragmentResultListener(ELIMINAR, getViewLifecycleOwner(),
                (clave, b) -> modelo.eliminar());
        modelo.fecha().observe(getViewLifecycleOwner(), fecha -> v.barra.setSubtitle(Fechas.larga(fecha)));
    }

    @Override
    protected void pintarRecuento(int presentes, int total) {
        v.faltan.setText(presentes == 0 ? getString(R.string.ensayo_marca_quien_vino)
                : getString(R.string.ensayo_asistencia, Formato.porcentaje(presentes, total)));
        v.progreso.setMax(Math.max(1, total));
        v.progreso.setProgressCompat(presentes, true);
        // Sin nadie no hay ensayo que guardar: para eso está la papelera
        if (!modelo.ocupado().getValue()) v.botonGuardar.setEnabled(presentes > 0);
    }

    @Override
    protected void alGuardar(@NonNull EstadoGuardado resultado) {
        Ensayo anterior = BundleCompat.getSerializable(requireArguments(), EnsayoViewModel.ENSAYO, Ensayo.class);
        Bundle b = new Bundle();
        b.putString(ANTERIOR, anterior == null ? null : anterior.fecha);
        b.putSerializable(AHORA, modelo.ensayo());
        b.putBoolean(PENDIENTE, resultado == EstadoGuardado.PENDIENTE);
        getParentFragmentManager().setFragmentResult(CAMBIADO, b);
        Navegacion.atras(this);
    }
}
