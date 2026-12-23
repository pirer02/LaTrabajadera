package com.example.trabajadera.PasarLista;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.os.BundleCompat;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.R;
import com.example.trabajadera.databinding.DAvisarBinding;
import com.example.trabajadera.databinding.ItemAvisarBinding;
import com.example.trabajadera.logica.Fechas;
import com.example.trabajadera.logica.Historial;
import com.example.trabajadera.logica.Telefonos;
import com.example.trabajadera.util.PanelBase;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Para escribir a los que no han venido: un WhatsApp o un SMS a cada uno, con el texto ya puesto.
 * La app no envía nada: abre el mensaje y el capataz decide si lo manda.
 */
public class AvisarDialog extends PanelBase {

    public static final String ETIQUETA = "avisarAusentes";
    private static final String GENTE = "gente";
    private static final String PASO = "paso";
    private static final String FECHA = "fecha";
    private static final String AVISADOS = "avisados";

    private DAvisarBinding v;
    private final ArrayList<String> avisados = new ArrayList<>();

    @NonNull
    public static AvisarDialog para(@NonNull List<Costalero> ausentes, @NonNull String paso, @NonNull String fecha) {
        // Primero los que tienen teléfono, que son a los que se puede escribir
        ArrayList<Costalero> gente = new ArrayList<>();
        for (Costalero c : ausentes) if (!c.getTelefono().isEmpty()) gente.add(c);
        for (Costalero c : ausentes) if (c.getTelefono().isEmpty()) gente.add(c);
        Bundle b = new Bundle();
        b.putSerializable(GENTE, gente);
        b.putString(PASO, paso);
        b.putString(FECHA, fecha);
        AvisarDialog d = new AvisarDialog();
        d.setArguments(b);
        return d;
    }

    @NonNull
    @Override
    public View onCreateView(@NonNull LayoutInflater inflador, @Nullable ViewGroup padre, @Nullable Bundle estado) {
        v = DAvisarBinding.inflate(inflador, padre, false);
        return v.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estado) {
        if (estado != null && estado.getStringArrayList(AVISADOS) != null) {
            avisados.addAll(estado.getStringArrayList(AVISADOS));
        }
        pintar();
    }

    @SuppressWarnings("unchecked")
    @NonNull
    private List<Costalero> gente() {
        List<Costalero> gente = BundleCompat.getSerializable(requireArguments(), GENTE, ArrayList.class);
        return gente == null ? new ArrayList<>() : gente;
    }

    private void pintar() {
        List<Costalero> gente = gente();
        int conTelefono = 0;
        for (Costalero c : gente) if (!c.getTelefono().isEmpty()) conTelefono++;
        v.texto.setText(conTelefono == gente.size() ? getString(R.string.avisar_texto)
                : getString(R.string.avisar_texto_sin_telefono));
        v.filas.removeAllViews();
        LayoutInflater inflador = LayoutInflater.from(requireContext());
        for (Costalero c : gente) {
            ItemAvisarBinding fila = ItemAvisarBinding.inflate(inflador, v.filas, true);
            boolean hay = !c.getTelefono().isEmpty();
            boolean avisado = avisados.contains(c.getId());
            fila.nombre.setText(c.getNombreCompleto());
            fila.telefono.setText(!hay ? getString(R.string.sin_telefono)
                    : avisado ? getString(R.string.dos_datos, Telefonos.paraVer(c.getTelefono()), getString(R.string.avisado))
                    : Telefonos.paraVer(c.getTelefono()));
            fila.hecho.setVisibility(avisado ? View.VISIBLE : View.GONE);
            fila.botonWhatsapp.setVisibility(hay ? View.VISIBLE : View.GONE);
            fila.botonSms.setVisibility(hay ? View.VISIBLE : View.GONE);
            fila.botonWhatsapp.setContentDescription(getString(R.string.avisar_whatsapp_a, c.getNombreCompleto()));
            fila.botonSms.setContentDescription(getString(R.string.avisar_sms_a, c.getNombreCompleto()));
            fila.botonWhatsapp.setOnClickListener(b -> abrir(new Intent(Intent.ACTION_VIEW, Uri.parse(
                    "https://wa.me/" + Telefonos.internacional(c.getTelefono()) + "?text=" + Uri.encode(mensaje(c)))), c));
            fila.botonSms.setOnClickListener(b -> abrir(new Intent(Intent.ACTION_SENDTO,
                    Uri.fromParts("smsto", Telefonos.limpiar(c.getTelefono()), null))
                    .putExtra("sms_body", mensaje(c)), c));
        }
    }

    /** "Hola, Manuel. Hoy te hemos echado de menos en el ensayo de…" */
    @NonNull
    private String mensaje(@NonNull Costalero c) {
        String paso = requireArguments().getString(PASO, "");
        String fecha = requireArguments().getString(FECHA, "");
        String nombre = c.getNombre().isEmpty() ? c.getNombreCompleto() : c.getNombre();
        if (fecha.equals(Historial.hoy(System.currentTimeMillis(), TimeZone.getDefault())) || !Fechas.esDia(fecha)) {
            return getString(R.string.mensaje_falta_hoy, nombre, paso);
        }
        String dia = Fechas.larga(fecha);
        return getString(R.string.mensaje_falta_dia, nombre, paso,
                dia.substring(0, 1).toLowerCase(Locale.ROOT) + dia.substring(1));
    }

    private void abrir(@NonNull Intent mensaje, @NonNull Costalero c) {
        try {
            startActivity(mensaje);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(requireContext(), R.string.error_sin_app_mensajes, Toast.LENGTH_LONG).show();
            return;
        }
        if (!avisados.contains(c.getId())) avisados.add(c.getId());
        pintar();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putStringArrayList(AVISADOS, avisados);
    }

    @Override
    public void onDestroyView() {
        v = null;
        super.onDestroyView();
    }
}
