package com.example.trabajadera.datos;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

/** Estado de la conexión. Como LiveData avisa de los cambios solo mientras alguien la observa. */
public final class Red extends LiveData<Boolean> {

    private final ConnectivityManager gestor;
    private final Handler principal = new Handler(Looper.getMainLooper());

    private final ConnectivityManager.NetworkCallback avisos = new ConnectivityManager.NetworkCallback() {
        @Override
        public void onCapabilitiesChanged(@NonNull Network red, @NonNull NetworkCapabilities c) {
            actualizar();
        }

        @Override
        public void onLost(@NonNull Network red) {
            actualizar();
        }
    };

    public Red(@NonNull Context contexto) {
        gestor = (ConnectivityManager) contexto.getApplicationContext()
                .getSystemService(Context.CONNECTIVITY_SERVICE);
    }

    public boolean hay() {
        Network activa = gestor.getActiveNetwork();
        NetworkCapabilities c = activa == null ? null : gestor.getNetworkCapabilities(activa);
        return c != null
                && c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }

    @Override
    protected void onActive() {
        setValue(hay());
        gestor.registerNetworkCallback(new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build(), avisos);
    }

    @Override
    protected void onInactive() {
        gestor.unregisterNetworkCallback(avisos);
        principal.removeCallbacksAndMessages(null);
    }

    /** Al cambiar de wifi a datos hay un hueco de un instante: esperamos para no parpadear. */
    private void actualizar() {
        principal.removeCallbacksAndMessages(null);
        principal.postDelayed(() -> {
            boolean ahora = hay();
            if (!Boolean.valueOf(ahora).equals(getValue())) setValue(ahora);
        }, 800);
    }
}
