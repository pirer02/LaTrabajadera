package com.example.trabajadera.PasarLista.Mapa;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.example.trabajadera.CrearPaso.Costaleros.Costalero;
import com.example.trabajadera.PasarLista.PositionCell;
import com.example.trabajadera.R;
import com.example.trabajadera.logica.Cuadrante;
import com.example.trabajadera.logica.Formato;
import com.example.trabajadera.logica.Puesto;
import com.example.trabajadera.logica.Textos;

import java.util.ArrayList;
import java.util.List;

/**
 * El mapa de la cuadrilla dibujado como una imagen para mandarla por WhatsApp: siempre con los
 * colores claros de la app, se vea como se vea el teléfono, para que se lea bien en cualquier sitio.
 */
public final class ImagenMapa {

    private static final int MARGEN = 44;
    private static final int ANCHO_PUESTO = 196;
    private static final int ALTO_PUESTO = 172;
    private static final int HUECO = 10;
    private static final int ALTO_CABECERA = 236;
    private static final int ALTO_ROTULO = 50;
    private static final int ALTO_PALO = 12;
    private static final int TRAS_TRABAJADERA = 30;

    private final Context c;
    private final TextPaint texto = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint relleno = new Paint(Paint.ANTI_ALIAS_FLAG);

    private ImagenMapa(@NonNull Context c) {
        Configuration claro = new Configuration(c.getResources().getConfiguration());
        claro.uiMode = (claro.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | Configuration.UI_MODE_NIGHT_NO;
        this.c = c.createConfigurationContext(claro);
    }

    /**
     * @param titulo    nombre del paso
     * @param subtitulo cuadrilla, hermandad, fecha…
     */
    @NonNull
    public static Bitmap dibujar(@NonNull Context c, @NonNull Cuadrante cuadrante, @NonNull String titulo,
                                 @NonNull String subtitulo, boolean conMarca) {
        return new ImagenMapa(c).pintar(cuadrante, titulo, subtitulo, conMarca);
    }

    @NonNull
    private Bitmap pintar(@NonNull Cuadrante cuadrante, @NonNull String titulo, @NonNull String subtitulo,
                          boolean conMarca) {
        List<List<PositionCell>> filas = cuadrante.filas();
        int puestos = filas.get(0).size();
        int ancho = Math.max(1080, 2 * MARGEN + puestos * ANCHO_PUESTO + (puestos - 1) * HUECO);
        StaticLayout fuera = sinPuesto(cuadrante.fuera(), ancho - 2 * MARGEN);
        int alto = ALTO_CABECERA + 90 + filas.size() * (ALTO_ROTULO + ALTO_PALO + 8 + ALTO_PUESTO + TRAS_TRABAJADERA)
                + (fuera == null ? 0 : fuera.getHeight() + 40) + (conMarca ? 90 : 20);

        Bitmap imagen = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888);
        Canvas lienzo = new Canvas(imagen);
        lienzo.drawColor(color(R.color.superficie));
        cabecera(lienzo, ancho, titulo, subtitulo);

        float y = ALTO_CABECERA + 62;
        escribir(lienzo, "↑ " + c.getString(R.string.mapa_delante), MARGEN, y, 32, true, color(R.color.primario));
        y += 28;
        float anchoFila = puestos * ANCHO_PUESTO + (puestos - 1) * HUECO;
        float x0 = (ancho - anchoFila) / 2f;
        for (int f = 0; f < filas.size(); f++) {
            y += ALTO_ROTULO;
            escribir(lienzo, c.getString(R.string.mapa_trabajadera, f + 1), x0 + 4, y - 14, 28, false,
                    color(R.color.sobre_superficie_variante));
            relleno.setShader(new LinearGradient(0, y, 0, y + ALTO_PALO, 0xFFA87B4F, 0xFF6B4A2B, Shader.TileMode.CLAMP));
            lienzo.drawRoundRect(new RectF(x0, y, x0 + anchoFila, y + ALTO_PALO), 6, 6, relleno);
            relleno.setShader(null);
            y += ALTO_PALO + 8;
            for (int p = 0; p < puestos; p++) {
                PositionCell celda = filas.get(f).get(p);
                float x = x0 + p * (ANCHO_PUESTO + HUECO);
                puesto(lienzo, new RectF(x, y, x + ANCHO_PUESTO, y + ALTO_PUESTO), celda.costalero,
                        Puesto.de(f, p, filas.size(), puestos));
            }
            y += ALTO_PUESTO + TRAS_TRABAJADERA;
        }

        if (fuera != null) {
            y += 10;
            lienzo.save();
            lienzo.translate(MARGEN, y);
            fuera.draw(lienzo);
            lienzo.restore();
            y += fuera.getHeight() + 30;
        }
        // La marca da a conocer la app en cada grupo de costaleros; con Premium no va
        if (conMarca) pie(lienzo, ancho, alto);
        return imagen;
    }

    private void cabecera(@NonNull Canvas lienzo, int ancho, @NonNull String titulo, @NonNull String subtitulo) {
        relleno.setShader(new LinearGradient(0, 0, 0, ALTO_CABECERA, color(R.color.terciopelo_alto),
                color(R.color.terciopelo_bajo), Shader.TileMode.CLAMP));
        lienzo.drawRect(0, 0, ancho, ALTO_CABECERA, relleno);
        relleno.setShader(null);
        relleno.setColor(color(R.color.oro));
        lienzo.drawRect(0, ALTO_CABECERA - 6, ancho, ALTO_CABECERA, relleno);

        texto.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        texto.setTextSize(56);
        texto.setColor(color(R.color.oro_claro));
        lienzo.drawText(ajustar(titulo, ancho - 2 * MARGEN), MARGEN, 104, texto);
        texto.setTypeface(Typeface.DEFAULT);
        texto.setTextSize(32);
        texto.setColor(color(R.color.oro));
        lienzo.drawText(ajustar(subtitulo, ancho - 2 * MARGEN), MARGEN, 168, texto);
    }

    private void puesto(@NonNull Canvas lienzo, @NonNull RectF caja, Costalero costalero, @NonNull Puesto rol) {
        boolean libre = costalero == null;
        relleno.setStyle(Paint.Style.FILL);
        relleno.setColor(color(libre ? R.color.superficie : R.color.superficie_maxima));
        lienzo.drawRoundRect(caja, 22, 22, relleno);
        if (libre) {
            relleno.setStyle(Paint.Style.STROKE);
            relleno.setStrokeWidth(3);
            relleno.setColor(color(R.color.contorno_suave));
            lienzo.drawRoundRect(caja, 22, 22, relleno);
            relleno.setStyle(Paint.Style.FILL);
        }
        float centro = caja.centerX();
        float ancho = caja.width() - 16;
        texto.setLetterSpacing(0.08f);
        centrado(lienzo, c.getString(rol.nombre).toUpperCase(Formato.ESPANOL), centro, caja.top + 34, ancho,
                19, false, color(R.color.sobre_superficie_variante));
        texto.setLetterSpacing(0);
        if (libre) {
            centrado(lienzo, c.getString(R.string.mapa_libre), centro, caja.top + 100, ancho, 28, false,
                    color(R.color.contorno));
            return;
        }
        centrado(lienzo, costalero.getNombre(), centro, caja.top + 76, ancho, 30, true, color(R.color.sobre_superficie));
        centrado(lienzo, Textos.primerApellido(costalero.getApellido()), centro, caja.top + 114, ancho, 26, false,
                color(R.color.sobre_superficie));
        centrado(lienzo, Formato.numero(costalero.getAlturaTotal()), centro, caja.top + 154, ancho, 30, true,
                color(R.color.primario));
    }

    private StaticLayout sinPuesto(@NonNull List<Costalero> fuera, int ancho) {
        if (fuera.isEmpty()) return null;
        List<String> nombres = new ArrayList<>();
        for (Costalero c : fuera) nombres.add(c.getNombreCompleto() + " (" + Formato.numero(c.getAlturaTotal()) + ")");
        TextPaint pintura = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        pintura.setTextSize(28);
        pintura.setColor(color(R.color.sobre_superficie));
        String cabeza = c.getResources().getQuantityString(R.plurals.sin_puesto, fuera.size(), fuera.size());
        String todo = cabeza + ": " + TextUtils.join(", ", nombres);
        return StaticLayout.Builder.obtain(todo, 0, todo.length(), pintura, ancho)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(6, 1)
                .build();
    }

    private void pie(@NonNull Canvas lienzo, int ancho, int alto) {
        relleno.setColor(color(R.color.contorno_suave));
        lienzo.drawRect(MARGEN, alto - 80, ancho - MARGEN, alto - 78, relleno);
        texto.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        texto.setTextSize(24);
        texto.setColor(color(R.color.contorno));
        String marca = c.getString(R.string.app_name) + " · " + c.getString(R.string.lema);
        lienzo.drawText(marca, (ancho - texto.measureText(marca)) / 2f, alto - 36, texto);
    }

    /** Centrado y, si no cabe, más pequeño hasta un límite; después, con puntos suspensivos. */
    private void centrado(@NonNull Canvas lienzo, @NonNull String cadena, float centro, float base, float ancho,
                          float tamano, boolean negrita, @ColorInt int color) {
        texto.setTypeface(negrita ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        texto.setColor(color);
        texto.setTextSize(tamano);
        while (texto.measureText(cadena) > ancho && texto.getTextSize() > tamano * 0.7f) {
            texto.setTextSize(texto.getTextSize() - 1);
        }
        String visible = ajustar(cadena, ancho);
        lienzo.drawText(visible, centro - texto.measureText(visible) / 2f, base, texto);
    }

    private void escribir(@NonNull Canvas lienzo, @NonNull String cadena, float x, float base, float tamano,
                          boolean negrita, @ColorInt int color) {
        texto.setTypeface(negrita ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        texto.setTextSize(tamano);
        texto.setColor(color);
        lienzo.drawText(cadena, x, base, texto);
    }

    @NonNull
    private String ajustar(@NonNull String cadena, float ancho) {
        return TextUtils.ellipsize(cadena, texto, ancho, TextUtils.TruncateAt.END).toString();
    }

    @ColorInt
    private int color(int id) {
        return ContextCompat.getColor(c, id);
    }
}
