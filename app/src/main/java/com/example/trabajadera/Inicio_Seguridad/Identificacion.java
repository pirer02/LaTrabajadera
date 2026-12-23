package com.example.trabajadera.Inicio_Seguridad;

import android.app.Activity;
import android.os.CancellationSignal;

import androidx.activity.ComponentActivity;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.util.Supplier;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException;
import androidx.credentials.exceptions.GetCredentialUnsupportedException;
import androidx.credentials.exceptions.NoCredentialException;
import androidx.fragment.app.Fragment;

import com.example.trabajadera.R;
import com.example.trabajadera.datos.TipoPropietario;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;

/** Pide a Google que el usuario se identifique y entrega el token que lo demuestra. */
public final class Identificacion {

    public interface Destino {
        void token(@NonNull TipoPropietario con, @NonNull String token);

        /** Con 0 no hay nada que explicar: el usuario ha cerrado la ventana. */
        void sinToken(@StringRes int mensaje);
    }

    private final Supplier<Activity> actividad;
    private final Destino destino;

    public Identificacion(@NonNull ComponentActivity actividad, @NonNull Destino destino) {
        this(() -> actividad, destino);
    }

    public Identificacion(@NonNull Fragment fragmento, @NonNull Destino destino) {
        this(fragmento::requireActivity, destino);
    }

    private Identificacion(Supplier<Activity> actividad, Destino destino) {
        this.actividad = actividad;
        this.destino = destino;
    }

    public void pedir(@NonNull TipoPropietario con) {
        if (con == TipoPropietario.GOOGLE) pedirGoogle();
        else destino.sinToken(R.string.error_general);
    }

    /** Selector de cuentas de Credential Manager (el antiguo GoogleSignIn está retirado). */
    private void pedirGoogle() {
        Activity a = actividad.get();
        GetCredentialRequest peticion = new GetCredentialRequest.Builder()
                .addCredentialOption(new GetSignInWithGoogleOption.Builder(
                        a.getString(R.string.default_web_client_id)).build())
                .build();
        CredentialManager.create(a).getCredentialAsync(a, peticion, new CancellationSignal(),
                ContextCompat.getMainExecutor(a),
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override
                    public void onResult(GetCredentialResponse respuesta) {
                        Credential c = respuesta.getCredential();
                        if (c instanceof CustomCredential && GoogleIdTokenCredential
                                .TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(c.getType())) {
                            destino.token(TipoPropietario.GOOGLE,
                                    GoogleIdTokenCredential.createFrom(c.getData()).getIdToken());
                        } else {
                            destino.sinToken(R.string.error_general);
                        }
                    }

                    @Override
                    public void onError(@NonNull GetCredentialException e) {
                        destino.sinToken(mensaje(e));
                    }
                });
    }

    @StringRes
    private static int mensaje(@NonNull GetCredentialException e) {
        if (e instanceof GetCredentialCancellationException) return 0;
        if (e instanceof NoCredentialException) return R.string.error_google_sin_cuenta;
        if (e instanceof GetCredentialProviderConfigurationException
                || e instanceof GetCredentialUnsupportedException) return R.string.error_google_no_disponible;
        return R.string.error_general;
    }
}
