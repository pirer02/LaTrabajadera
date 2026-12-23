package com.example.trabajadera.util;

import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.OneShotPreDrawListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.textfield.TextInputLayout;

/**
 * Deja sitio a la barra de estado, la de navegación, la muesca de la cámara y el teclado, que son
 * distintos en cada teléfono. Se suma al relleno que la vista ya tuviera en el XML.
 */
public final class Bordes {

    private static final int ARRIBA = 1;
    private static final int LADOS = 2;
    private static final int BARRA_INFERIOR = 4;
    private static final int TECLADO = 8;

    private Bordes() {}

    public static void arriba(@NonNull View v) { rellenar(v, ARRIBA); }
    public static void lados(@NonNull View v) { rellenar(v, LADOS); }
    public static void barraInferior(@NonNull View v) { rellenar(v, BARRA_INFERIOR); }

    /** Para pantallas cuyo contenido llega por debajo de la barra de navegación. */
    public static void menosBarraInferior(@NonNull View v) { rellenar(v, ARRIBA | LADOS | TECLADO); }

    public static void abajo(@NonNull View v) { rellenar(v, BARRA_INFERIOR | TECLADO); }

    /** Para la raíz de una pantalla con formulario: todo menos la parte de arriba, que es de la barra. */
    public static void menosArriba(@NonNull View v) { rellenar(v, LADOS | BARRA_INFERIOR | TECLADO); }

    public static void todos(@NonNull View v) { rellenar(v, ARRIBA | LADOS | BARRA_INFERIOR | TECLADO); }

    private static void rellenar(View v, int cuales) {
        int izquierda = v.getPaddingLeft();
        int superior = v.getPaddingTop();
        int derecha = v.getPaddingRight();
        int inferior = v.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(v, (vista, insets) -> {
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            boolean lados = (cuales & LADOS) != 0;
            int abajo = (cuales & BARRA_INFERIOR) != 0 ? barras.bottom : 0;
            if ((cuales & TECLADO) != 0) {
                abajo = Math.max(abajo, insets.getInsets(WindowInsetsCompat.Type.ime()).bottom);
            }
            vista.setPadding(
                    izquierda + (lados ? barras.left : 0),
                    superior + ((cuales & ARRIBA) != 0 ? barras.top : 0),
                    derecha + (lados ? barras.right : 0),
                    inferior + abajo);
            return insets;
        });
        pedirBordes(v);
    }

    /**
     * Barra de botones debajo de una lista: se aparta mientras está el teclado, que en un teléfono
     * pequeño no dejaría sitio para ver los resultados de la búsqueda.
     */
    public static void ocultarConTeclado(@NonNull View barra) {
        ViewCompat.setOnApplyWindowInsetsListener(barra, (vista, insets) -> {
            vista.setVisibility(insets.isVisible(WindowInsetsCompat.Type.ime()) ? View.GONE : View.VISIBLE);
            return insets;
        });
        pedirBordes(barra);
    }

    /** Al escribir en el último campo de un formulario, el teclado no debe tapar el botón de enviar. */
    public static void verBotonAlEscribirEn(@NonNull TextInputLayout ultimoCampo, @NonNull View boton) {
        View texto = ultimoCampo.getEditText();
        Runnable ver = () -> boton.requestRectangleOnScreen(
                new Rect(0, 0, boton.getWidth(), boton.getHeight() * 4 / 3));
        texto.setOnFocusChangeListener((vista, conFoco) -> {
            if (conFoco) boton.post(ver);
        });
        ViewCompat.setOnApplyWindowInsetsListener(boton, (vista, insets) -> {
            if (texto.hasFocus() && insets.isVisible(WindowInsetsCompat.Type.ime())) {
                OneShotPreDrawListener.add(vista, ver); // cuando la pantalla ya haya encogido
            }
            return insets;
        });
    }

    /** Para barras de título: las baja sin agrandarlas, que descolocaría la flecha de volver. */
    public static void margenSuperior(@NonNull View v) {
        separar(v, true);
    }

    /** Para botones flotantes: los separa de la barra inferior sin agrandarlos. */
    public static void margenInferior(@NonNull View v) {
        separar(v, false);
    }

    private static void separar(View v, boolean arriba) {
        ViewGroup.MarginLayoutParams original = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
        int margen = arriba ? original.topMargin : original.bottomMargin;
        ViewCompat.setOnApplyWindowInsetsListener(v, (vista, insets) -> {
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            ViewGroup.MarginLayoutParams p = (ViewGroup.MarginLayoutParams) vista.getLayoutParams();
            if (arriba) p.topMargin = margen + barras.top;
            else p.bottomMargin = margen + barras.bottom;
            vista.setLayoutParams(p);
            return insets;
        });
        pedirBordes(v);
    }

    private static void pedirBordes(View v) {
        if (v.isAttachedToWindow()) {
            ViewCompat.requestApplyInsets(v);
            return;
        }
        v.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(@NonNull View vista) {
                vista.removeOnAttachStateChangeListener(this);
                ViewCompat.requestApplyInsets(vista);
            }

            @Override
            public void onViewDetachedFromWindow(@NonNull View vista) {}
        });
    }
}
