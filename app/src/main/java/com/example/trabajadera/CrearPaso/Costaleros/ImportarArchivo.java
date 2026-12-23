package com.example.trabajadera.CrearPaso.Costaleros;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.res.Resources;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.trabajadera.R;
import com.example.trabajadera.logica.Formato;
import com.example.trabajadera.logica.ImportarCostaleros;
import com.example.trabajadera.logica.LeerTabla;
import com.example.trabajadera.util.ConfirmacionDialog;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Añadir de golpe la lista de costaleros desde un Excel o un CSV: se elige el archivo, se lee en
 * segundo plano y se pregunta antes de añadir, contando qué filas no se han podido leer y por qué.
 * Se crea al construir la pantalla (necesita registrarse antes de que se muestre).
 */
public final class ImportarArchivo {

    public interface Lista {
        @NonNull List<Costalero> actuales();
        int huecos();
    }

    public interface Avisar {
        void avisar(@NonNull CharSequence texto);
    }

    /** Clave del resultado que llega cuando se acepta la importación. */
    public static final String CLAVE = "importarCostaleros";
    private static final String NUEVOS = "nuevos";
    private static final int MAXIMO_BYTES = 5 * 1024 * 1024;
    private static final int FALLOS_A_LA_VISTA = 5;
    private static final int NOMBRES_A_LA_VISTA = 4;
    private static final String[] TIPOS = {
            "text/csv", "text/comma-separated-values", "text/tab-separated-values", "text/plain", "application/csv",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/vnd.ms-excel",
            "application/octet-stream"};

    private static final ExecutorService HILO = Executors.newSingleThreadExecutor();
    private static final Handler PRINCIPAL = new Handler(Looper.getMainLooper());

    private final Fragment pantalla;
    private final Lista lista;
    private final Avisar avisar;
    private final ActivityResultLauncher<String[]> elegir;

    public ImportarArchivo(@NonNull Fragment pantalla, @NonNull Lista lista, @NonNull Avisar avisar) {
        this.pantalla = pantalla;
        this.lista = lista;
        this.avisar = avisar;
        elegir = pantalla.registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::leer);
    }

    public void elegir() {
        if (lista.huecos() <= 0) {
            avisar.avisar(pantalla.getString(R.string.importar_lleno));
            return;
        }
        try {
            elegir.launch(TIPOS);
        } catch (ActivityNotFoundException e) {
            avisar.avisar(pantalla.getString(R.string.importar_sin_app));
        }
    }

    /** Los costaleros que se han aceptado, del resultado con la clave {@link #CLAVE}. */
    @NonNull
    @SuppressWarnings("unchecked")
    public static List<Costalero> leer(@NonNull Bundle resultado) {
        Object nuevos = resultado.getSerializable(NUEVOS);
        return nuevos instanceof ArrayList ? (ArrayList<Costalero>) nuevos : new ArrayList<>();
    }

    private void leer(@Nullable Uri archivo) {
        if (archivo == null || !pantalla.isAdded()) return; // no ha elegido ninguno
        Context app = pantalla.requireContext().getApplicationContext();
        List<Costalero> actuales = new ArrayList<>(lista.actuales());
        int huecos = lista.huecos();
        HILO.execute(() -> {
            Object leido;
            try {
                leido = ImportarCostaleros.de(LeerTabla.leer(bytes(app, archivo)), actuales, huecos);
            } catch (LeerTabla.FormatoNoAdmitido e) {
                leido = e.esExcelAntiguo ? R.string.importar_excel_antiguo : R.string.importar_formato;
            } catch (Demasiado e) {
                leido = R.string.importar_grande;
            } catch (IOException | RuntimeException e) {
                leido = R.string.importar_error;
            }
            Object fin = leido;
            PRINCIPAL.post(() -> {
                if (!pantalla.isAdded() || pantalla.getView() == null) return;
                if (fin instanceof Integer) avisar.avisar(pantalla.getString((Integer) fin));
                else preguntar((ImportarCostaleros.Resultado) fin);
            });
        });
    }

    private static final class Demasiado extends IOException {}

    @NonNull
    private static byte[] bytes(@NonNull Context c, @NonNull Uri archivo) throws IOException {
        try (InputStream entrada = c.getContentResolver().openInputStream(archivo)) {
            if (entrada == null) throw new IOException("Sin datos");
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] trozo = new byte[16 * 1024];
            for (int n; (n = entrada.read(trozo)) > 0; ) {
                if (bytes.size() + n > MAXIMO_BYTES) throw new Demasiado();
                bytes.write(trozo, 0, n);
            }
            return bytes.toByteArray();
        } catch (SecurityException e) {
            throw new IOException(e);
        }
    }

    private void preguntar(@NonNull ImportarCostaleros.Resultado r) {
        Resources res = pantalla.getResources();
        if (r.nuevos.isEmpty()) {
            avisar.avisar(res.getString(r.repetidos > 0 && r.fallos.isEmpty()
                    ? R.string.importar_ya_estaban : r.sinHueco > 0 ? R.string.importar_lleno : R.string.importar_nada));
            return;
        }
        StringBuilder mensaje = new StringBuilder();
        mensaje.append(res.getQuantityString(R.plurals.importar_nuevos, r.nuevos.size(), r.nuevos.size()))
                .append('\n');
        List<String> nombres = new ArrayList<>();
        for (int i = 0; i < Math.min(NOMBRES_A_LA_VISTA, r.nuevos.size()); i++) {
            Costalero c = r.nuevos.get(i);
            nombres.add(c.getNombreCompleto() + " (" + Formato.numero(c.getAltura()) + ")");
        }
        String lista = TextUtils.join(", ", nombres);
        mensaje.append(r.nuevos.size() > NOMBRES_A_LA_VISTA
                ? res.getString(R.string.importar_y_mas, lista, r.nuevos.size() - NOMBRES_A_LA_VISTA) : lista);
        if (!r.fallos.isEmpty()) {
            mensaje.append("\n\n").append(res.getQuantityString(R.plurals.importar_fallos, r.fallos.size(),
                    r.fallos.size()));
            for (int i = 0; i < Math.min(FALLOS_A_LA_VISTA, r.fallos.size()); i++) {
                ImportarCostaleros.Fallo f = r.fallos.get(i);
                mensaje.append('\n').append(res.getString(R.string.importar_fila, f.fila, res.getString(motivo(f.motivo))));
            }
            if (r.fallos.size() > FALLOS_A_LA_VISTA) {
                mensaje.append('\n').append(res.getString(R.string.importar_mas_filas, r.fallos.size() - FALLOS_A_LA_VISTA));
            }
        }
        if (r.repetidos > 0) {
            mensaje.append("\n\n").append(res.getQuantityString(R.plurals.importar_repetidos, r.repetidos, r.repetidos));
        }
        if (r.sinHueco > 0) {
            mensaje.append(r.repetidos > 0 ? "\n" : "\n\n")
                    .append(res.getQuantityString(R.plurals.importar_sin_hueco, r.sinHueco, r.sinHueco));
        }
        Bundle datos = new Bundle();
        datos.putSerializable(NUEVOS, new ArrayList<>(r.nuevos));
        ConfirmacionDialog.preguntar(pantalla.getChildFragmentManager(), CLAVE, R.string.importar_titulo,
                mensaje.toString(), R.string.anadir, datos);
    }

    private static int motivo(@NonNull ImportarCostaleros.Motivo motivo) {
        switch (motivo) {
            case SIN_NOMBRE: return R.string.importar_sin_nombre;
            case SIN_APELLIDOS: return R.string.importar_sin_apellidos;
            case SIN_ALTURA: return R.string.importar_sin_altura;
            case NOMBRE_LARGO: return R.string.importar_nombre_largo;
            default: return R.string.importar_altura_rara;
        }
    }
}
