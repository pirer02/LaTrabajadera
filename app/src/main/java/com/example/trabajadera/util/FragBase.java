package com.example.trabajadera.util;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.view.ViewGroupCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;

import com.example.trabajadera.R;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.transition.MaterialSharedAxis;

/** Lo común a todas las pantallas con la sesión iniciada: transición, teclado y barra de estado. */
public abstract class FragBase extends Fragment {

    protected FragBase(@LayoutRes int diseno) {
        super(diseno);
    }

    @Override
    public void onCreate(@Nullable Bundle estado) {
        super.onCreate(estado);
        setEnterTransition(new MaterialSharedAxis(MaterialSharedAxis.X, true));
        setReturnTransition(new MaterialSharedAxis(MaterialSharedAxis.X, false));
        setExitTransition(new MaterialSharedAxis(MaterialSharedAxis.X, true));
        setReenterTransition(new MaterialSharedAxis(MaterialSharedAxis.X, false));
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estado) {
        // La pantalla entra entera; si no, cada texto y cada botón se animaría por su cuenta
        ViewGroupCompat.setTransitionGroup((ViewGroup) vista, true);
    }

    @Override
    public void onStart() {
        super.onStart();
        int noche = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        boolean fondoOscuro = cabeceraOscura() || noche == Configuration.UI_MODE_NIGHT_YES;
        ventana().setAppearanceLightStatusBars(!fondoOscuro);
    }

    @Override
    public void onPause() {
        if (requireView().findFocus() != null) ventana().hide(WindowInsetsCompat.Type.ime());
        super.onPause();
    }

    /** true si arriba hay terciopelo: los iconos de la barra de estado tienen que ser claros. */
    protected boolean cabeceraOscura() {
        return false;
    }

    /** El último aviso normal, para que los consejos no lo pisen. */
    @Nullable private Snackbar ultimoAviso;
    @Nullable private Runnable consejoEnEspera;

    protected void avisar(@StringRes int texto) {
        avisar(getString(texto));
    }

    protected void avisar(@NonNull CharSequence texto) {
        crearAviso(texto).show();
    }

    @NonNull
    protected Snackbar crearAviso(@NonNull CharSequence texto) {
        Snackbar aviso = nuevoAviso(texto);
        ultimoAviso = aviso;
        aviso.addCallback(new Snackbar.Callback() {
            @Override
            public void onDismissed(Snackbar cerrado, int motivo) {
                // Si lo ha quitado otro aviso, será ese el que dé paso al consejo
                if (motivo != DISMISS_EVENT_CONSECUTIVE) mostrarConsejoEnEspera();
            }
        });
        return aviso;
    }

    @NonNull
    private Snackbar nuevoAviso(@NonNull CharSequence texto) {
        Snackbar aviso = Snackbar.make(requireView(), texto, Snackbar.LENGTH_LONG).setTextMaxLines(4);
        View ancla = anclaDeAvisos();
        if (ancla != null && ancla.isShown()) aviso.setAnchorView(ancla);
        return aviso;
    }

    /**
     * Un consejo breve que solo sale la primera vez. Se queda hasta que se pulsa «Entendido» o se
     * aparta con el dedo. Nunca pisa otro aviso: si hay uno, espera a que acabe, y si llega uno
     * mientras se ve el consejo, este vuelve a salir después.
     */
    protected void consejo(@NonNull String clave, @StringRes int texto) {
        if (getView() == null || !Consejos.toca(requireContext(), clave)) return;
        mostrarConsejo(clave, getString(texto));
    }

    private void mostrarConsejo(@NonNull String clave, @NonNull String texto) {
        if (getView() == null) return;
        if (ultimoAviso != null && ultimoAviso.isShownOrQueued()) {
            consejoEnEspera = () -> mostrarConsejo(clave, texto);
            return;
        }
        Context contexto = requireContext().getApplicationContext();
        nuevoAviso(texto)
                .setDuration(Snackbar.LENGTH_INDEFINITE)
                .setTextMaxLines(6)
                .setAction(R.string.entendido, b -> Consejos.leido(contexto, clave))
                .addCallback(new Snackbar.Callback() {
                    @Override
                    public void onDismissed(Snackbar aviso, int motivo) {
                        if (motivo == DISMISS_EVENT_SWIPE) Consejos.leido(contexto, clave);
                        else if (motivo == DISMISS_EVENT_CONSECUTIVE) consejoEnEspera = () -> mostrarConsejo(clave, texto);
                    }
                })
                .show();
    }

    private void mostrarConsejoEnEspera() {
        Runnable consejo = consejoEnEspera;
        consejoEnEspera = null;
        if (consejo != null && getView() != null) consejo.run();
    }

    /** Barra o botón inferior que los avisos no deben tapar. */
    @Nullable
    protected View anclaDeAvisos() {
        return null;
    }

    private WindowInsetsControllerCompat ventana() {
        return WindowCompat.getInsetsController(requireActivity().getWindow(), requireView());
    }
}
