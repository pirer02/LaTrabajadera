package com.example.trabajadera.PasarLista.Mapa;

import android.annotation.SuppressLint;
import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.util.Consumer;

/**
 * Amplía su contenido con dos dedos y lo mueve con uno. Transforma la propia vista, así que los
 * toques siguen llegando a cada puesto aunque el mapa esté ampliado.
 */
public class ZoomLayout extends FrameLayout {

    private static final float ESCALA_MAXIMA = 3f;

    private final ScaleGestureDetector pellizco;
    private final int distanciaMinima;
    private Consumer<Boolean> alAmpliar = ampliado -> {};
    private float escala = 1;
    private float ultimaX;
    private float ultimaY;
    /** El contenido está usando el gesto, por ejemplo para arrastrar una trabajadera. */
    private boolean gestoDelContenido;

    public ZoomLayout(@NonNull Context contexto, @Nullable AttributeSet atributos) {
        super(contexto, atributos);
        distanciaMinima = ViewConfiguration.get(contexto).getScaledTouchSlop();
        pellizco = new ScaleGestureDetector(contexto, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(@NonNull ScaleGestureDetector d) {
                ampliar(escala * d.getScaleFactor(), d.getFocusX(), d.getFocusY());
                return true;
            }
        });
        pellizco.setQuickScaleEnabled(false); // el doble toque es de los puestos
    }

    /** Avisa de si el mapa ha dejado de verse entero. */
    public void alAmpliar(@NonNull Consumer<Boolean> aviso) {
        alAmpliar = aviso;
    }

    public void verEntero() {
        escala = 1;
        getChildAt(0).animate().scaleX(1).scaleY(1).translationX(0).translationY(0).setDuration(200);
        alAmpliar.accept(false);
    }

    @Override
    public boolean onInterceptTouchEvent(@NonNull MotionEvent e) {
        pellizco.onTouchEvent(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                gestoDelContenido = false;
                recordar(e);
                return false;
            case MotionEvent.ACTION_POINTER_DOWN:
                recordar(e);
                return true;
            case MotionEvent.ACTION_MOVE:
                boolean seMueve = Math.hypot(centroX(e) - ultimaX, centroY(e) - ultimaY) > distanciaMinima;
                if (escala == 1 || gestoDelContenido || !seMueve) return false;
                recordar(e);
                return true;
            default:
                return false;
        }
    }

    @SuppressLint("ClickableViewAccessibility") // aquí no hay nada que pulsar: los toques son de los puestos
    @Override
    public boolean onTouchEvent(@NonNull MotionEvent e) {
        pellizco.onTouchEvent(e);
        if (e.getActionMasked() == MotionEvent.ACTION_MOVE && (escala > 1 || e.getPointerCount() > 1)) {
            mover(centroX(e) - ultimaX, centroY(e) - ultimaY);
        }
        recordar(e);
        return true;
    }

    /**
     * La lista lo pide al empezar a desplazarse y al arrastrar una fila. Lo anotamos en vez de
     * obedecer sin más, porque dos dedos siempre son para ampliar.
     */
    @Override
    public void requestDisallowInterceptTouchEvent(boolean noInterceptar) {
        gestoDelContenido = noInterceptar;
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(noInterceptar);
    }

    private void ampliar(float nueva, float x, float y) {
        float limitada = Math.max(1, Math.min(ESCALA_MAXIMA, nueva));
        float factor = limitada / escala;
        View c = getChildAt(0);
        escala = limitada;
        c.setPivotX(0);
        c.setPivotY(0);
        c.setScaleX(escala);
        c.setScaleY(escala);
        // El punto que hay entre los dedos no se mueve de sitio
        colocar(x - (x - c.getTranslationX()) * factor, y - (y - c.getTranslationY()) * factor);
        alAmpliar.accept(escala > 1.01f);
    }

    private void mover(float dx, float dy) {
        View c = getChildAt(0);
        float y = c.getTranslationY() + dy;
        colocar(c.getTranslationX() + dx, y);
        // Al llegar al borde de lo ampliado, el resto del gesto desplaza la lista
        float sobra = y - c.getTranslationY();
        if (sobra != 0) c.scrollBy(0, Math.round(-sobra / escala));
    }

    private void colocar(float x, float y) {
        View c = getChildAt(0);
        c.setTranslationX(Math.max(c.getWidth() * (1 - escala), Math.min(0, x)));
        c.setTranslationY(Math.max(c.getHeight() * (1 - escala), Math.min(0, y)));
    }

    /** Si cambia la altura disponible estando ampliado, el contenido no puede quedar descolgado. */
    @Override
    protected void onLayout(boolean cambia, int izquierda, int arriba, int derecha, int abajo) {
        super.onLayout(cambia, izquierda, arriba, derecha, abajo);
        if (escala > 1) colocar(getChildAt(0).getTranslationX(), getChildAt(0).getTranslationY());
    }

    private void recordar(@NonNull MotionEvent e) {
        ultimaX = centroX(e);
        ultimaY = centroY(e);
    }

    /** Punto medio de los dedos que quedan apoyados. */
    private static float centroX(@NonNull MotionEvent e) {
        float suma = 0;
        int dedos = 0;
        for (int i = 0; i < e.getPointerCount(); i++) {
            if (seLevanta(e, i)) continue;
            suma += e.getX(i);
            dedos++;
        }
        return dedos == 0 ? e.getX() : suma / dedos;
    }

    private static float centroY(@NonNull MotionEvent e) {
        float suma = 0;
        int dedos = 0;
        for (int i = 0; i < e.getPointerCount(); i++) {
            if (seLevanta(e, i)) continue;
            suma += e.getY(i);
            dedos++;
        }
        return dedos == 0 ? e.getY() : suma / dedos;
    }

    private static boolean seLevanta(@NonNull MotionEvent e, int dedo) {
        return e.getActionMasked() == MotionEvent.ACTION_POINTER_UP && e.getActionIndex() == dedo;
    }
}
