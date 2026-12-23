package com.example.trabajadera.Inicio_Seguridad;

import android.app.KeyguardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.SystemClock;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import com.example.trabajadera.R;
import com.example.trabajadera.databinding.PBloqueoBinding;
import com.example.trabajadera.util.Bordes;
import com.example.trabajadera.util.Clics;

/**
 * Pide la huella (o el PIN del teléfono) al abrir la app y al volver a ella tras un rato fuera,
 * para que nadie que coja el teléfono desbloqueado vea los datos de la cuadrilla. Es de este
 * teléfono: se guarda en sus preferencias y se olvida al cerrar sesión.
 */
public final class Bloqueo {

    private static final String PREFERENCIAS = "bloqueo";
    private static final String ACTIVO = "activo";
    private static final int AUTENTICADORES =
            BiometricManager.Authenticators.BIOMETRIC_WEAK | BiometricManager.Authenticators.DEVICE_CREDENTIAL;
    /** Tiempo fuera de la app que se permite sin volver a pedirla: lo justo para mirar un mensaje. */
    private static final long MARGEN_MS = 60_000;

    /** Del proceso: si Android lo cierra, al volver se pide de nuevo. */
    private static boolean desbloqueado;
    /** Cuándo se salió de la app estando desbloqueada, o -1 si no se ha salido. */
    private static long salida = -1;

    private final AppCompatActivity pantalla;
    private final OnBackPressedCallback atras;
    private View velo;
    private boolean pidiendo;

    public Bloqueo(@NonNull AppCompatActivity pantalla) {
        this.pantalla = pantalla;
        atras = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                pantalla.moveTaskToBack(true); // bloqueada, atrás no enseña nada de debajo
            }
        };
        pantalla.getOnBackPressedDispatcher().addCallback(pantalla, atras);
    }

    public static boolean activo(@NonNull Context c) {
        return prefs(c).getBoolean(ACTIVO, false);
    }

    public static void activar(@NonNull Context c, boolean activo) {
        prefs(c).edit().putBoolean(ACTIVO, activo).apply();
        desbloqueado = true; // quien lo activa ya está dentro
        salida = -1;
    }

    public static void olvidar(@NonNull Context c) {
        prefs(c).edit().clear().apply();
        desbloqueado = false;
        salida = -1;
    }

    /** Hay huella o, al menos, PIN, patrón o contraseña en el teléfono. */
    public static boolean disponible(@NonNull Context c) {
        if (BiometricManager.from(c).canAuthenticate(AUTENTICADORES) == BiometricManager.BIOMETRIC_SUCCESS) {
            return true;
        }
        KeyguardManager candado = ContextCompat.getSystemService(c, KeyguardManager.class);
        return candado != null && candado.isDeviceSecure();
    }

    /** Llamar en onStart de la pantalla. */
    public void alVolver() {
        if (Build.VERSION.SDK_INT >= 33) pantalla.setRecentsScreenshotEnabled(!activo(pantalla));
        if (!activo(pantalla) || !disponible(pantalla)) {
            quitarVelo();
            return;
        }
        boolean aTiempo = salida == -1 || SystemClock.elapsedRealtime() - salida <= MARGEN_MS;
        if (desbloqueado && aTiempo) {
            salida = -1;
            return;
        }
        ponerVelo();
    }

    /** true mientras tapa la app esperando la huella o el PIN. */
    public boolean bloqueada() {
        return velo != null;
    }

    /** Llamar en onStop: si no es un simple giro de pantalla, empieza a contar el tiempo fuera. */
    public void alSalir() {
        if (pantalla.isChangingConfigurations() || !desbloqueado) return;
        salida = SystemClock.elapsedRealtime();
    }

    private void ponerVelo() {
        desbloqueado = false;
        if (velo == null) {
            ViewGroup raiz = pantalla.findViewById(android.R.id.content);
            PBloqueoBinding v = PBloqueoBinding.inflate(LayoutInflater.from(pantalla), raiz, false);
            Bordes.lados(v.getRoot());
            Clics.alPulsar(v.botonDesbloquear, this::pedir);
            velo = v.getRoot();
            raiz.addView(velo);
        }
        atras.setEnabled(true);
        // Con el PIN, Android abre otra pantalla y esta se detiene: no hay que pedirla dos veces
        if (!pidiendo) pedir();
    }

    private void quitarVelo() {
        desbloqueado = true;
        salida = -1;
        atras.setEnabled(false);
        if (velo == null) return;
        ((ViewGroup) velo.getParent()).removeView(velo);
        velo = null;
    }

    private void pedir() {
        if (velo == null || pidiendo || pantalla.isFinishing()) return;
        pidiendo = true;
        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(pantalla.getString(R.string.bloqueo_titulo))
                .setSubtitle(pantalla.getString(R.string.bloqueo_texto))
                .setAllowedAuthenticators(AUTENTICADORES)
                .build();
        new BiometricPrompt(pantalla, ContextCompat.getMainExecutor(pantalla),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult r) {
                        pidiendo = false;
                        quitarVelo();
                    }

                    @Override
                    public void onAuthenticationError(int codigo, @NonNull CharSequence texto) {
                        pidiendo = false;
                        // Si el teléfono ya no tiene ningún bloqueo, no hay con qué proteger: se abre
                        if (codigo == BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL && !disponible(pantalla)) {
                            quitarVelo();
                        }
                        // En cualquier otro caso (cancelado, demasiados intentos…) sigue el velo con su botón
                    }
                }).authenticate(info);
    }

    @NonNull
    private static SharedPreferences prefs(@NonNull Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE);
    }
}
