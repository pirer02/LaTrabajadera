package com.example.trabajadera.util;

import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;

import com.example.trabajadera.R;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Prepara un archivo en segundo plano y abre el menú de Android para enviarlo (WhatsApp, correo,
 * Drive…). Los archivos se dejan en una carpeta temporal que se vacía en cada envío y al cerrar sesión.
 */
public final class Compartir {

    public interface Preparar {
        /** Escribe el archivo. Corre fuera del hilo principal. */
        void en(@NonNull File archivo) throws IOException;
    }

    private static final ExecutorService HILO = Executors.newSingleThreadExecutor();
    private static final Handler PRINCIPAL = new Handler(Looper.getMainLooper());
    private static final String CARPETA = "compartir";

    private Compartir() {}

    /**
     * @param nombre nombre del archivo, tal como lo verá quien lo reciba
     * @param alFallar se llama en el hilo principal si no se ha podido preparar
     */
    public static void archivo(@NonNull Fragment pantalla, @NonNull String nombre, @NonNull String tipo,
                               @NonNull Preparar preparar, @NonNull Runnable alFallar) {
        archivo(pantalla, nombre, tipo, preparar, alFallar, () -> {});
    }

    /** @param alEnviar se llama en cuanto se abre el menú para elegir con qué enviarlo */
    public static void archivo(@NonNull Fragment pantalla, @NonNull String nombre, @NonNull String tipo,
                               @NonNull Preparar preparar, @NonNull Runnable alFallar, @NonNull Runnable alEnviar) {
        Context app = pantalla.requireContext().getApplicationContext();
        HILO.execute(() -> {
            File archivo = null;
            try {
                File carpeta = vaciar(app);
                if (carpeta == null) throw new IOException("Sin carpeta temporal");
                archivo = new File(carpeta, nombreSeguro(nombre));
                preparar.en(archivo);
            } catch (IOException | RuntimeException e) {
                archivo = null;
            }
            File listo = archivo;
            PRINCIPAL.post(() -> {
                if (!pantalla.isAdded()) return;
                if (listo == null) {
                    alFallar.run();
                } else {
                    enviar(pantalla, listo, tipo, nombre);
                    alEnviar.run();
                }
            });
        });
    }

    private static void enviar(@NonNull Fragment pantalla, @NonNull File archivo, @NonNull String tipo,
                               @NonNull String asunto) {
        Context c = pantalla.requireContext();
        Uri uri = FileProvider.getUriForFile(c, c.getPackageName() + ".archivos", archivo);
        Intent enviar = new Intent(Intent.ACTION_SEND)
                .setType(tipo)
                .putExtra(Intent.EXTRA_STREAM, uri)
                .putExtra(Intent.EXTRA_SUBJECT, asunto)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        enviar.setClipData(ClipData.newRawUri(asunto, uri)); // para que la vista previa del menú pueda leerlo
        pantalla.startActivity(Intent.createChooser(enviar, c.getString(R.string.compartir)));
    }

    /** Lo que se envió la vez anterior ya no hace falta: lleva nombres y alturas. */
    @Nullable
    public static File vaciar(@NonNull Context contexto) {
        File carpeta = new File(contexto.getCacheDir(), CARPETA);
        File[] viejos = carpeta.listFiles();
        if (viejos != null) for (File f : viejos) //noinspection ResultOfMethodCallIgnored
            f.delete();
        return carpeta.isDirectory() || carpeta.mkdirs() ? carpeta : null;
    }

    /** Sin los caracteres que no admiten los sistemas de archivos. */
    @NonNull
    static String nombreSeguro(@NonNull String nombre) {
        String limpio = nombre.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", " ").replaceAll("\\s+", " ").trim();
        return limpio.isEmpty() ? "archivo" : limpio.length() > 120 ? limpio.substring(0, 120) : limpio;
    }
}
