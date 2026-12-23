package com.example.trabajadera.datos;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.CancellationSignal;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.exceptions.ClearCredentialException;

import com.example.trabajadera.Avisos.AvisosSalida;
import com.example.trabajadera.Avisos.CitacionDialog;
import com.example.trabajadera.Avisos.Recordatorios;
import com.example.trabajadera.Inicio_Seguridad.Bloqueo;
import com.example.trabajadera.R;
import com.example.trabajadera.util.Compartir;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.auth.UserInfo;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * La identidad sale siempre de Firebase Auth, nunca de datos guardados en el teléfono o recibidos
 * de otra pantalla, que se podrían falsificar.
 */
public final class FirebaseSesion implements Sesion {

    private static final String PREFERENCIAS = "sesion";
    private static final String CUENTA_CONFIRMADA = "cuenta_confirmada";
    private static final String COPIA_POR_BORRAR = "copia_por_borrar";
    /** Archivo de la versión 1.0, que guardaba nombre y correo sin cifrar. */
    private static final String PREFERENCIAS_V1 = "com.mouredev.firebasetutorial.PREFERENCE_FILE_KEY";

    private final Context contexto;
    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final Pasos pasos;
    /** Acceso que chocó con otra cuenta del mismo correo: se le une cuando el usuario entra en ella. */
    @Nullable private AuthCredential porUnir;

    public FirebaseSesion(@NonNull Context contexto, @NonNull Pasos pasos) {
        this.contexto = contexto.getApplicationContext();
        this.pasos = pasos;
        limpiarPreferenciasAntiguas();
        cerrarRegistroSinTerminar();
        // Android cerró la app a mitad de la última salida: se termina ahora, antes de usar los datos
        if (preferencias().getBoolean(COPIA_POR_BORRAR, false)) borrarCopia(FirebaseFirestore.getInstance());
    }

    // ------------------------------------------------------------------ Entrar

    @Nullable
    @Override
    public Usuario usuario() {
        FirebaseUser u = auth.getCurrentUser();
        if (u == null) return null;
        String correo = u.getEmail() == null ? "" : u.getEmail();
        String nombre = u.getDisplayName();
        if (nombre == null || nombre.trim().isEmpty()) {
            int arroba = correo.indexOf('@');
            nombre = arroba > 0 ? correo.substring(0, arroba) : correo;
        }
        return new Usuario(u.getUid(), nombre.trim(), correo, accesos(u));
    }

    @Override
    public void entrar(@NonNull TipoPropietario con, @NonNull String token, @NonNull Respuesta<Usuario> r) {
        AuthCredential credencial = credencial(con, token);
        auth.signInWithCredential(credencial)
                .addOnSuccessListener(resultado -> unirPendiente(resultado.getUser(), r))
                .addOnFailureListener(e -> {
                    if (e instanceof FirebaseAuthUserCollisionException) {
                        AuthCredential actualizada = ((FirebaseAuthUserCollisionException) e).getUpdatedCredential();
                        porUnir = actualizada != null ? actualizada : credencial;
                        r.error(R.string.error_cuenta_con_otro_acceso);
                    } else {
                        r.error(Errores.de(e));
                    }
                });
    }

    private void unirPendiente(@Nullable FirebaseUser u, @NonNull Respuesta<Usuario> r) {
        if (u == null) {
            r.error(R.string.error_general);
            return;
        }
        AuthCredential otra = porUnir;
        porUnir = null;
        if (otra == null) {
            terminarEntrada(u, r);
            return;
        }
        // Si la unión falla se entra igual: lo único que se pierde es poder entrar también de la otra forma
        u.linkWithCredential(otra).addOnCompleteListener(t -> terminarEntrada(u, r));
    }

    private void terminarEntrada(@NonNull FirebaseUser u, @NonNull Respuesta<Usuario> r) {
        guardarFicha(u);
        r.bien(usuario());
    }

    @Override
    public void unir(@NonNull TipoPropietario con, @NonNull String token, @NonNull Respuesta<Void> r) {
        FirebaseUser u = auth.getCurrentUser();
        if (u == null) {
            r.error(R.string.error_sesion_caducada);
            return;
        }
        u.linkWithCredential(credencial(con, token))
                .addOnSuccessListener(resultado -> {
                    guardarFicha(u);
                    r.bien(null);
                })
                .addOnFailureListener(e -> r.error(Errores.de(e)));
    }

    // -------------------------------------------------------------------- Salir

    @NonNull
    @Override
    public Suscripcion alCerrarse(@NonNull Runnable aviso) {
        FirebaseAuth.AuthStateListener escucha = a -> {
            if (a.getCurrentUser() == null) aviso.run();
        };
        auth.addAuthStateListener(escucha);
        return () -> auth.removeAuthStateListener(escucha);
    }

    @Override
    public void hayCambiosSinSubir(@NonNull Respuesta<Boolean> r) {
        Tasks.withTimeout(FirebaseFirestore.getInstance().waitForPendingWrites(), 3, TimeUnit.SECONDS)
                .addOnCompleteListener(t -> r.bien(!t.isSuccessful()));
    }

    @Override
    public void salir(@NonNull Runnable alTerminar) {
        preferencias().edit().clear().putBoolean(COPIA_POR_BORRAR, true).apply();
        porUnir = null;
        auth.signOut();
        olvidarCuentasExternas();
        Compartir.vaciar(contexto); // mapas y hojas enviados: llevan nombres y alturas
        Recordatorios.olvidar(contexto); // son de quien usaba el teléfono
        CitacionDialog.olvidar(contexto);
        AvisosSalida.olvidar(contexto);
        Bloqueo.olvidar(contexto);
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.terminate()
                .continueWithTask(t -> borrarCopia(db))
                .addOnCompleteListener(t -> alTerminar.run());
    }

    /** La copia sin conexión tiene nombres y alturas de los costaleros: no debe quedarse en el teléfono. */
    private Task<Void> borrarCopia(@NonNull FirebaseFirestore db) {
        return db.clearPersistence().addOnSuccessListener(nada ->
                preferencias().edit().remove(COPIA_POR_BORRAR).apply());
    }

    /** Para que el siguiente que entre en este teléfono tenga que elegir su cuenta, y no use la anterior. */
    private void olvidarCuentasExternas() {
        CredentialManager.create(contexto).clearCredentialStateAsync(
                new ClearCredentialStateRequest(), new CancellationSignal(),
                ContextCompat.getMainExecutor(contexto),
                new CredentialManagerCallback<Void, ClearCredentialException>() {
                    @Override
                    public void onResult(Void nada) {}

                    @Override
                    public void onError(@NonNull ClearCredentialException e) {
                        // Solo sirve para volver a preguntar la cuenta: si falla no pasa nada
                    }
                });
    }

    // --------------------------------------------------------------- Darse de baja

    @Override
    public void reautenticar(@NonNull TipoPropietario con, @NonNull String token, @NonNull Respuesta<Void> r) {
        reautenticar(credencial(con, token), r);
    }

    @Override
    public void reautenticarConContrasenia(@NonNull String contrasenia, @NonNull Respuesta<Void> r) {
        FirebaseUser u = auth.getCurrentUser();
        if (u == null || u.getEmail() == null) {
            r.error(R.string.error_sesion_caducada);
            return;
        }
        reautenticar(EmailAuthProvider.getCredential(u.getEmail(), contrasenia), r);
    }

    private void reautenticar(@NonNull AuthCredential credencial, @NonNull Respuesta<Void> r) {
        FirebaseUser u = auth.getCurrentUser();
        if (u == null) {
            r.error(R.string.error_sesion_caducada);
            return;
        }
        boolean conContrasenia = EmailAuthProvider.PROVIDER_ID.equals(credencial.getProvider());
        u.reauthenticate(credencial)
                .addOnSuccessListener(nada -> r.bien(null))
                .addOnFailureListener(e -> r.error(!conContrasenia && e instanceof FirebaseAuthInvalidUserException
                        ? R.string.error_otra_cuenta : Errores.de(e)));
    }

    @Override
    public void eliminarCuenta(@NonNull Respuesta<Void> r) {
        FirebaseUser u = auth.getCurrentUser();
        if (u == null) {
            r.error(R.string.error_sesion_caducada);
            return;
        }
        // Primero los datos: sin la cuenta ya no habría permiso para borrarlos
        pasos.eliminarTodo(new Respuesta<Void>() {
            @Override
            public void bien(Void nada) {
                u.delete()
                        .addOnSuccessListener(ok -> salir(() -> r.bien(null)))
                        .addOnFailureListener(e -> r.error(Errores.de(e)));
            }

            @Override
            public void error(int mensaje) {
                r.error(mensaje);
            }
        });
    }

    // ---------------------------------------------------------------- Auxiliares

    @NonNull
    private static AuthCredential credencial(@NonNull TipoPropietario con, @NonNull String token) {
        switch (con) {
            case GOOGLE: return GoogleAuthProvider.getCredential(token, null);
            default: throw new IllegalArgumentException("Con " + con + " no se entra con un token");
        }
    }

    @NonNull
    private static Set<TipoPropietario> accesos(@NonNull FirebaseUser u) {
        Set<TipoPropietario> accesos = EnumSet.noneOf(TipoPropietario.class);
        for (UserInfo proveedor : u.getProviderData()) {
            String id = proveedor.getProviderId();
            if (EmailAuthProvider.PROVIDER_ID.equals(id)) accesos.add(TipoPropietario.BASIC);
            else if (GoogleAuthProvider.PROVIDER_ID.equals(id)) accesos.add(TipoPropietario.GOOGLE);
        }
        return accesos;
    }

    /**
     * Ya no se entra con contraseña. Quien se registró así y nunca confirmó el correo no llegó a
     * usar la app: se cierra esa sesión a medias para que entre con Google.
     */
    private void cerrarRegistroSinTerminar() {
        FirebaseUser u = auth.getCurrentUser();
        if (u == null || u.isEmailVerified() || !accesos(u).equals(EnumSet.of(TipoPropietario.BASIC))) return;
        // Las cuentas de la versión 1.0 confirmaron el correo con un código que Firebase no conoce
        if (!u.getUid().equals(preferencias().getString(CUENTA_CONFIRMADA, null))) auth.signOut();
    }

    private void guardarFicha(@NonNull FirebaseUser u) {
        Usuario usuario = usuario();
        if (usuario == null) return;
        Map<String, Object> datos = new HashMap<>();
        datos.put("idUsuario", usuario.uid);
        // Sin nombre en el perfil, usuario.nombre sale del correo: no debe pisar el que ya hubiera
        if (!TextUtils.isEmpty(u.getDisplayName())) datos.put("nombre", usuario.nombre);
        datos.put("correo", usuario.correo);
        datos.put("tipoPropietario", usuario.tipo.name());
        ficha(u).set(datos, SetOptions.merge());
    }

    private static DocumentReference ficha(@NonNull FirebaseUser u) {
        return FirebaseFirestore.getInstance().collection("usuarios").document(u.getUid());
    }

    private SharedPreferences preferencias() {
        return contexto.getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE);
    }

    private void limpiarPreferenciasAntiguas() {
        SharedPreferences v1 = contexto.getSharedPreferences(PREFERENCIAS_V1, Context.MODE_PRIVATE);
        if (v1.getAll().isEmpty()) return;
        FirebaseUser u = auth.getCurrentUser();
        if (u != null && u.getUid().equals(v1.getString("idUsuario", null))) {
            preferencias().edit().putString(CUENTA_CONFIRMADA, u.getUid()).apply();
        }
        v1.edit().clear().apply();
    }
}
