package com.example.trabajadera.falsos;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.trabajadera.R;
import com.example.trabajadera.datos.Respuesta;
import com.example.trabajadera.datos.Sesion;
import com.example.trabajadera.datos.Suscripcion;
import com.example.trabajadera.datos.TipoPropietario;
import com.example.trabajadera.datos.Usuario;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;

/** Sesión de mentira: las pruebas recorren las pantallas sin tocar el Firebase de verdad. */
public class SesionFalsa implements Sesion {

    public static final String CORREO = "capataz@ejemplo.es";
    /** Contraseña de la cuenta antigua de prueba: solo sirve para confirmar la baja. */
    public static final String CONTRASENIA = "costal2026";

    @Nullable public Usuario usuario;
    /** Lo que contestará entrar(): 0 para entrar bien, o el mensaje de error. */
    @StringRes public int errorAlEntrar;
    /** Última operación pedida, para comprobar que una pantalla la llama (o que no). */
    public String ultima = "";
    private Runnable alCerrarse = () -> {};

    public static Usuario capataz(@NonNull TipoPropietario... accesos) {
        return new Usuario("uid", "Manuel García", CORREO, EnumSet.copyOf(Arrays.asList(accesos)));
    }

    @Nullable
    @Override
    public Usuario usuario() {
        return usuario;
    }

    @Override
    public void entrar(@NonNull TipoPropietario con, @NonNull String token, @NonNull Respuesta<Usuario> r) {
        ultima = "entrar " + con;
        if (errorAlEntrar != 0) {
            r.error(errorAlEntrar);
            return;
        }
        usuario = capataz(con);
        r.bien(usuario);
    }

    @Override
    public void unir(@NonNull TipoPropietario con, @NonNull String token, @NonNull Respuesta<Void> r) {
        ultima = "unir " + con;
        if (usuario == null) {
            r.error(R.string.error_sesion_caducada);
            return;
        }
        Set<TipoPropietario> accesos = EnumSet.copyOf(usuario.accesos);
        accesos.add(con);
        usuario = new Usuario(usuario.uid, usuario.nombre, usuario.correo, accesos);
        r.bien(null);
    }

    @NonNull
    @Override
    public Suscripcion alCerrarse(@NonNull Runnable aviso) {
        alCerrarse = aviso;
        return () -> alCerrarse = () -> {};
    }

    @Override
    public void hayCambiosSinSubir(@NonNull Respuesta<Boolean> r) {
        r.bien(false);
    }

    @Override
    public void salir(@NonNull Runnable alTerminar) {
        ultima = "salir";
        usuario = null;
        alTerminar.run();
        alCerrarse.run();
    }

    @Override
    public void reautenticar(@NonNull TipoPropietario con, @NonNull String token, @NonNull Respuesta<Void> r) {
        r.bien(null);
    }

    @Override
    public void reautenticarConContrasenia(@NonNull String contrasenia, @NonNull Respuesta<Void> r) {
        if (contrasenia.equals(CONTRASENIA)) r.bien(null);
        else r.error(R.string.error_credenciales);
    }

    @Override
    public void eliminarCuenta(@NonNull Respuesta<Void> r) {
        ultima = "eliminarCuenta";
        usuario = null;
        r.bien(null);
        alCerrarse.run();
    }
}
