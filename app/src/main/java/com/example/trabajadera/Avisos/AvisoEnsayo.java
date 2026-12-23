package com.example.trabajadera.Avisos;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Llega con la alarma del día de ensayo y con las de los relevos del día de la salida, y también al
 * encender el teléfono, al actualizar la app, al cambiar la hora o al dar permiso para las alarmas
 * exactas, porque entonces hay que volver a ponerlas.
 */
public class AvisoEnsayo extends BroadcastReceiver {

    static final String AVISAR = "com.example.trabajadera.AVISAR_ENSAYO";

    @Override
    public void onReceive(Context c, Intent intent) {
        if (AVISAR.equals(intent.getAction())) Recordatorios.avisar(c, intent.getLongExtra(Recordatorios.ENSAYO, -1));
        if (AvisosSalida.AVISAR.equals(intent.getAction())) AvisosSalida.avisar(c, intent.getLongExtra(AvisosSalida.MOMENTO, 0));
        Recordatorios.programar(c); // la siguiente
        AvisosSalida.programar(c);
    }
}
