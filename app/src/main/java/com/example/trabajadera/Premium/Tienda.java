package com.example.trabajadera.Premium;

import android.app.Activity;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import com.example.trabajadera.datos.Respuesta;

import java.util.List;

/** La suscripción Premium. En la app es Google Play; en las pruebas, una de mentira. */
public interface Tienda {

    /** La suscripción tal como se crea en Play Console, con sus dos planes base. */
    String PRODUCTO = "premium";
    String ANUAL = "anual";
    String MENSUAL = "mensual";

    /** Un plan con su precio en la moneda de quien compra, tal como lo da Google Play. */
    final class Plan {
        @NonNull public final String id;
        @NonNull public final String precio;
        public final long micros;
        /** Días de prueba gratis a los que tiene derecho esta persona; 0 si ya la usó. */
        public final int diasGratis;
        @NonNull final String oferta;

        public Plan(@NonNull String id, @NonNull String precio, long micros, int diasGratis, @NonNull String oferta) {
            this.id = id;
            this.precio = precio;
            this.micros = micros;
            this.diasGratis = diasGratis;
            this.oferta = oferta;
        }
    }

    /** Si tiene Premium. Arranca con lo último que se supo, para no enseñar anuncios sin conexión. */
    @NonNull
    LiveData<Boolean> premium();

    /** Vuelve a preguntar a Google Play, por ejemplo al volver a la app. */
    void comprobar();

    /** El anual primero. */
    void planes(@NonNull Respuesta<List<Plan>> respuesta);

    /** Abre el pago de Google Play. Llega true si ya es Premium y false si se echó atrás. */
    void comprar(@NonNull Activity pantalla, @NonNull Plan plan, @NonNull Respuesta<Boolean> resultado);

    /** La suscripción se cancela o se cambia en Google Play, no en la app. */
    void gestionar(@NonNull Activity pantalla);
}
