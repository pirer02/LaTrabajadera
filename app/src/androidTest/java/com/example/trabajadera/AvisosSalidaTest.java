package com.example.trabajadera;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assume.assumeTrue;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.service.notification.StatusBarNotification;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.trabajadera.Avisos.AvisosSalida;
import com.example.trabajadera.Avisos.Recordatorios;
import com.example.trabajadera.logica.Historial;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.TimeZone;

/** Los avisos del día de salida llegan solos, con la app cerrada o no, y no se repiten. */
@RunWith(AndroidJUnit4.class)
public class AvisosSalidaTest {

    private final Context c = ApplicationProvider.getApplicationContext();
    private NotificationManager notificaciones;

    private static void shell(@NonNull String orden) throws IOException {
        ParcelFileDescriptor salida = InstrumentationRegistry.getInstrumentation().getUiAutomation()
                .executeShellCommand(orden);
        try (FileInputStream leer = new FileInputStream(salida.getFileDescriptor())) {
            byte[] b = new byte[1024];
            while (leer.read(b) != -1) { /* esperar a que acabe */ }
        }
    }

    @Before
    public void preparar() throws IOException {
        String app = c.getPackageName();
        if (Build.VERSION.SDK_INT >= 33) shell("pm grant " + app + " android.permission.POST_NOTIFICATIONS");
        if (Build.VERSION.SDK_INT >= 31) shell("appops set " + app + " SCHEDULE_EXACT_ALARM allow");
        notificaciones = c.getSystemService(NotificationManager.class);
        notificaciones.cancelAll();
        assumeTrue("El emulador tiene que dejar avisar", Recordatorios.puedeAvisar(c));
    }

    @After
    public void quitar() {
        AvisosSalida.olvidar(c);
        notificaciones.cancelAll();
    }

    @Nullable
    private Notification esperarAviso(long hastaMs) {
        long fin = SystemClock.elapsedRealtime() + hastaMs;
        while (SystemClock.elapsedRealtime() < fin) {
            for (StatusBarNotification n : notificaciones.getActiveNotifications()) {
                if ("relevos".equals(n.getNotification().getChannelId()) || Build.VERSION.SDK_INT < 26) {
                    return n.getNotification();
                }
            }
            SystemClock.sleep(250);
        }
        return null;
    }

    private static String titulo(@NonNull Notification n) {
        return String.valueOf(n.extras.getCharSequence(Notification.EXTRA_TITLE));
    }

    @Test
    public void llegaASuHora_conLosMinutosQueFaltan() {
        assumeTrue(AvisosSalida.exactas(c));
        long ahora = System.currentTimeMillis();
        long relevo = ahora + 3_000 + 5 * 60_000L;
        String hoy = Historial.hoy(ahora, TimeZone.getDefault());
        AvisosSalida.poner(c, "paso1", hoy, 5, Arrays.asList(
                new AvisosSalida.Aviso(ahora + 3_000, relevo, false, "Campana", "Entra Cuadrilla 2 a las 20:00"),
                new AvisosSalida.Aviso(ahora + 60 * 60_000L, relevo + 60 * 60_000L, false, "Catedral", "")));
        assertEquals(2, AvisosSalida.pendientes(c));

        Notification n = esperarAviso(20_000);
        assertNotNull("No ha llegado el aviso", n);
        assertEquals("Relevo en 5 min · Campana", titulo(n));
        assertEquals("Entra Cuadrilla 2 a las 20:00", String.valueOf(n.extras.getCharSequence(Notification.EXTRA_TEXT)));
        assertEquals(1, AvisosSalida.pendientes(c));
    }

    @Test
    public void laSalidaYaEmpezada_diceAhora() {
        assumeTrue(AvisosSalida.exactas(c));
        long ahora = System.currentTimeMillis();
        String hoy = Historial.hoy(ahora, TimeZone.getDefault());
        AvisosSalida.poner(c, "paso1", hoy, 5, Arrays.asList(
                new AvisosSalida.Aviso(ahora + 2_000, ahora + 2_000, true, "Salida del templo", "")));
        Notification n = esperarAviso(20_000);
        assertNotNull("No ha llegado el aviso", n);
        assertEquals("Salida ahora · Salida del templo", titulo(n));
    }

    @Test
    public void quitados_noLlegan() {
        long ahora = System.currentTimeMillis();
        String hoy = Historial.hoy(ahora, TimeZone.getDefault());
        AvisosSalida.poner(c, "paso1", hoy, 5, Arrays.asList(
                new AvisosSalida.Aviso(ahora + 2_000, ahora + 302_000, false, "Campana", "")));
        AvisosSalida.quitar(c);
        assertNull(esperarAviso(6_000));
        assertEquals(0, AvisosSalida.pendientes(c));
        assertEquals("La antelación elegida se recuerda", 5, AvisosSalida.antes(c));
    }
}
