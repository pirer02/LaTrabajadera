package com.example.trabajadera.Avisos;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.trabajadera.R;

import java.util.ArrayList;
import java.util.List;
import com.example.trabajadera.logica.Historial;
import java.util.TimeZone;

/**
 * Los avisos del día de la salida: unos minutos antes de cada relevo. Son de este teléfono, como el
 * recordatorio de ensayo. Aquí sí importa el minuto, así que se usan alarmas exactas si Android las
 * deja poner. Si no, se piden dos: una con margen de pocos minutos, que llega a tiempo mientras el
 * teléfono no está dormido, y otra que llega aunque lo esté, quizá algo tarde. Avisa la primera que
 * llegue, y el título dice los minutos que faltan de verdad en ese momento.
 */
public final class AvisosSalida {

    /** Lo que hay que avisar y cuándo. */
    public static final class Aviso {
        /** Cuándo avisar. */
        public final long momento;
        /** Cuándo es el relevo. */
        public final long relevo;
        /** El primero: es la salida, no un relevo. */
        public final boolean salida;
        @NonNull public final String lugar;
        @NonNull public final String texto;

        public Aviso(long momento, long relevo, boolean salida, @NonNull String lugar, @NonNull String texto) {
            this.momento = momento;
            this.relevo = relevo;
            this.salida = salida;
            this.lugar = limpio(lugar);
            this.texto = limpio(texto);
        }

        /** Se guardan separados por tabuladores y saltos de línea: no pueden llevarlos dentro. */
        private static String limpio(String s) {
            return s.replace('\t', ' ').replace('\n', ' ');
        }
    }

    static final String AVISAR = "com.example.trabajadera.AVISAR_RELEVO";
    static final String MOMENTO = "momento";
    private static final String CANAL = "relevos";
    private static final String PREFERENCIAS = "salida";
    private static final String PASO = "paso";
    private static final String DIA = "dia";
    private static final String ANTES = "antes";
    private static final String AVISOS = "avisos";
    /** El último del que ya se ha avisado, para no repetirlo. */
    private static final String AVISADO = "avisado";
    private static final int NOTIFICACION = 2;
    /** Las dos alarmas: con margen corto, y la que despierta al teléfono (o la exacta). */
    private static final int AJUSTADA = 1;
    private static final int DESPIERTA = 2;
    /** Si la alarma llega más tarde que esto después del relevo, ya no se avisa. */
    private static final long TARDE_MS = 2 * 60 * 1000L;
    /** Sin alarmas exactas, Android puede retrasar hasta este margen la que no despierta al teléfono. */
    private static final long VENTANA_MS = 10 * 60 * 1000L;
    private static final long ADELANTO_MS = 3 * 60 * 1000L;
    public static final int ANTES_POR_DEFECTO = 5;

    private AvisosSalida() {}

    /** true si están puestos para ese paso y ese día. */
    public static boolean activos(@NonNull Context c, @NonNull String idPaso, @NonNull String dia) {
        SharedPreferences p = prefs(c);
        return idPaso.equals(p.getString(PASO, null)) && dia.equals(p.getString(DIA, null));
    }

    /** true si hoy es el día de salida para el que se pusieron los avisos. */
    public static boolean hoyHaySalida(@NonNull Context c) {
        return Historial.hoy(System.currentTimeMillis(), TimeZone.getDefault()).equals(prefs(c).getString(DIA, null));
    }

    /** Minutos de antelación elegidos la última vez. */
    public static int antes(@NonNull Context c) {
        return prefs(c).getInt(ANTES, ANTES_POR_DEFECTO);
    }

    /** Cuántos quedan por llegar. */
    public static int pendientes(@NonNull Context c) {
        int n = 0;
        long ahora = System.currentTimeMillis();
        for (Aviso a : leer(c)) if (a.momento > ahora) n++;
        return n;
    }

    /** Sustituye los que hubiera, de este paso o de otro: solo se sale con uno a la vez. */
    public static void poner(@NonNull Context c, @NonNull String idPaso, @NonNull String dia, int antes,
                             @NonNull List<Aviso> avisos) {
        StringBuilder s = new StringBuilder();
        for (Aviso a : avisos) {
            s.append(a.momento).append('\t').append(a.relevo).append('\t').append(a.salida ? 'S' : 'R')
                    .append('\t').append(a.lugar).append('\t').append(a.texto).append('\n');
        }
        prefs(c).edit()
                .putString(PASO, idPaso)
                .putString(DIA, dia)
                .putInt(ANTES, antes)
                .putString(AVISOS, s.toString())
                .remove(AVISADO)
                .apply();
        programar(c);
    }

    /** Los quita, pero recuerda la antelación elegida. */
    public static void quitar(@NonNull Context c) {
        int antes = antes(c);
        prefs(c).edit().clear().putInt(ANTES, antes).apply();
        programar(c);
    }

    /** Al cerrar sesión. */
    public static void olvidar(@NonNull Context c) {
        prefs(c).edit().clear().apply();
        programar(c);
        NotificationManagerCompat.from(c).cancel(NOTIFICACION);
    }

    /** true si Android deja poner alarmas a la hora exacta. Desde Android 12 hay que pedirlo. */
    public static boolean exactas(@NonNull Context c) {
        if (Build.VERSION.SDK_INT < 31) return true;
        AlarmManager alarmas = ContextCompat.getSystemService(c, AlarmManager.class);
        return alarmas != null && alarmas.canScheduleExactAlarms();
    }

    /** Pone la alarma del próximo aviso, o la quita si no queda ninguno. */
    public static void programar(@NonNull Context c) {
        AlarmManager alarmas = ContextCompat.getSystemService(c, AlarmManager.class);
        if (alarmas == null) return;
        long ahora = System.currentTimeMillis();
        long avisado = prefs(c).getLong(AVISADO, 0);
        Aviso proximo = null;
        for (Aviso a : leer(c)) {
            if (a.momento > avisado && a.relevo > ahora - TARDE_MS && (proximo == null || a.momento < proximo.momento)) {
                proximo = a;
            }
        }
        long momento = proximo == null ? 0 : proximo.momento;
        PendingIntent ajustada = alarma(c, AJUSTADA, momento);
        PendingIntent despierta = alarma(c, DESPIERTA, momento);
        if (proximo == null) {
            alarmas.cancel(ajustada);
            alarmas.cancel(despierta);
            return;
        }
        long cuando = Math.max(momento, ahora + 1000);
        if (exactas(c)) {
            try {
                alarmas.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cuando, despierta);
                alarmas.cancel(ajustada);
                return;
            } catch (SecurityException e) {
                // Han quitado el permiso justo ahora: se sigue como sin él
            }
        }
        long desde = Math.max(cuando - ADELANTO_MS, ahora + 1000);
        alarmas.setWindow(AlarmManager.RTC_WAKEUP, desde, VENTANA_MS, ajustada);
        alarmas.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cuando, despierta);
    }

    static void avisar(@NonNull Context c, long momento) {
        Aviso aviso = null;
        for (Aviso a : leer(c)) if (a.momento == momento) aviso = a;
        if (aviso == null || momento <= prefs(c).getLong(AVISADO, 0)) return; // ya llegó la otra alarma
        prefs(c).edit().putLong(AVISADO, momento).apply();
        long ahora = System.currentTimeMillis();
        if (ahora > aviso.relevo + TARDE_MS || !Recordatorios.puedeAvisar(c)) return;
        long faltan = Math.round((aviso.relevo - ahora) / 60000.0);
        String titulo = faltan >= 1
                ? c.getString(aviso.salida ? R.string.salida_aviso_salida : R.string.salida_aviso_relevo, faltan, aviso.lugar)
                : c.getString(aviso.salida ? R.string.salida_aviso_salida_ya : R.string.salida_aviso_relevo_ya, aviso.lugar);
        crearCanal(c);
        Intent abrir = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        PendingIntent alTocar = abrir == null ? null : PendingIntent.getActivity(c, 1,
                abrir.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        NotificationCompat.Builder n = new NotificationCompat.Builder(c, CANAL)
                .setSmallIcon(R.drawable.ic_aviso)
                .setColor(ContextCompat.getColor(c, R.color.terciopelo_alto))
                .setContentTitle(titulo)
                .setWhen(aviso.relevo)
                .setShowWhen(true)
                .setContentText(aviso.texto)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(aviso.texto))
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC) // lugares y cuadrillas, nada de nadie
                .setTimeoutAfter(TARDE_MS * 3)
                .setAutoCancel(true);
        if (alTocar != null) n.setContentIntent(alTocar);
        try {
            NotificationManagerCompat.from(c).notify(NOTIFICACION, n.build());
        } catch (SecurityException e) {
            // Han quitado el permiso justo ahora: no se avisa
        }
    }

    private static void crearCanal(@NonNull Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager gestor = ContextCompat.getSystemService(c, NotificationManager.class);
        if (gestor == null) return;
        NotificationChannel canal = new NotificationChannel(CANAL, c.getString(R.string.salida_canal),
                NotificationManager.IMPORTANCE_HIGH);
        canal.setDescription(c.getString(R.string.salida_canal_texto));
        canal.enableVibration(true);
        gestor.createNotificationChannel(canal);
    }

    @NonNull
    private static List<Aviso> leer(@NonNull Context c) {
        List<Aviso> avisos = new ArrayList<>();
        String guardados = prefs(c).getString(AVISOS, "");
        for (String linea : guardados.split("\n")) {
            String[] partes = linea.split("\t", -1);
            if (partes.length != 5) continue;
            try {
                avisos.add(new Aviso(Long.parseLong(partes[0]), Long.parseLong(partes[1]), "S".equals(partes[2]),
                        partes[3], partes[4]));
            } catch (NumberFormatException ignorado) {
                // una línea estropeada se salta
            }
        }
        return avisos;
    }

    @NonNull
    private static PendingIntent alarma(@NonNull Context c, int cual, long momento) {
        Intent i = new Intent(c, AvisoEnsayo.class).setAction(AVISAR).putExtra(MOMENTO, momento);
        return PendingIntent.getBroadcast(c, cual, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    @NonNull
    private static SharedPreferences prefs(@Nullable Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE);
    }
}
