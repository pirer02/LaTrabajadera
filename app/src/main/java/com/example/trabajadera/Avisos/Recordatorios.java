package com.example.trabajadera.Avisos;

import android.Manifest;
import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.trabajadera.R;
import com.example.trabajadera.logica.Recordatorio;

import java.util.Calendar;
import java.util.Collections;
import java.util.Locale;
import java.util.TimeZone;

/**
 * El aviso de los días de ensayo. Es de este teléfono, no de la cuenta: se guarda en las
 * preferencias y se borra al cerrar sesión. Usa alarmas no exactas, que no piden permisos
 * especiales: el aviso puede llegar unos minutos tarde, lo que no importa para recordar un ensayo.
 */
public final class Recordatorios {

    static final String CANAL = "ensayos";
    private static final String PREFERENCIAS = "recordatorio";
    private static final String ACTIVO = "activo";
    private static final String DIAS = "dias";
    private static final String HORA = "hora";
    private static final String MINUTO = "minuto";
    /** El ensayo del que ya se ha avisado, para no avisar dos veces del mismo. */
    private static final String AVISADO = "avisado";
    static final String ENSAYO = "ensayo";
    private static final int AVISO = 1;

    private Recordatorios() {}

    public static boolean activo(@NonNull Context c) {
        return prefs(c).getBoolean(ACTIVO, false);
    }

    /** El guardado o, la primera vez, los sábados a las 20:00. */
    @NonNull
    public static Recordatorio actual(@NonNull Context c) {
        SharedPreferences p = prefs(c);
        String dias = p.getString(DIAS, null);
        return new Recordatorio(dias == null ? Collections.singleton(Calendar.SATURDAY) : Recordatorio.diasDe(dias),
                p.getInt(HORA, 20), p.getInt(MINUTO, 0));
    }

    public static void guardar(@NonNull Context c, boolean activo, @NonNull Recordatorio r) {
        prefs(c).edit()
                .putBoolean(ACTIVO, activo)
                .putString(DIAS, r.diasComoTexto())
                .putInt(HORA, r.hora)
                .putInt(MINUTO, r.minuto)
                .apply();
        programar(c);
    }

    /** Al cerrar sesión: el siguiente que use el teléfono decide si lo quiere. */
    public static void olvidar(@NonNull Context c) {
        prefs(c).edit().clear().apply();
        programar(c);
        NotificationManagerCompat.from(c).cancel(AVISO);
    }

    /** Pone la próxima alarma, o la quita si está apagado. */
    public static void programar(@NonNull Context c) {
        AlarmManager alarmas = ContextCompat.getSystemService(c, AlarmManager.class);
        if (alarmas == null) return;
        long ahora = System.currentTimeMillis();
        Recordatorio r = actual(c);
        long ensayo = activo(c) ? r.siguiente(ahora, TimeZone.getDefault()) : -1;
        if (ensayo > 0 && ensayo == prefs(c).getLong(AVISADO, -1)) ensayo = r.siguiente(ensayo, TimeZone.getDefault());
        PendingIntent alarma = alarma(c, ensayo);
        if (ensayo < 0) alarmas.cancel(alarma);
        else alarmas.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, Recordatorio.avisoPara(ensayo, ahora), alarma);
    }

    /** En Android 13 en adelante hay que pedir permiso para mostrar notificaciones. */
    public static boolean puedeAvisar(@NonNull Context c) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        return NotificationManagerCompat.from(c).areNotificationsEnabled();
    }

    static void avisar(@NonNull Context c, long ensayo) {
        if (ensayo > 0) prefs(c).edit().putLong(AVISADO, ensayo).apply();
        if (!activo(c) || !puedeAvisar(c)) return;
        // Si el teléfono estaba apagado y la alarma llega tarde, no se avisa de un ensayo ya pasado
        if (ensayo > 0 && System.currentTimeMillis() > ensayo + Recordatorio.MARGEN_MS) return;
        Calendar hora = Calendar.getInstance();
        hora.setTimeInMillis(ensayo > 0 ? ensayo : System.currentTimeMillis());
        crearCanal(c);
        Intent abrir = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        PendingIntent alTocar = abrir == null ? null : PendingIntent.getActivity(c, 0,
                abrir.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        NotificationCompat.Builder aviso = new NotificationCompat.Builder(c, CANAL)
                .setSmallIcon(R.drawable.ic_aviso)
                .setColor(ContextCompat.getColor(c, R.color.terciopelo_alto))
                .setContentTitle(c.getString(R.string.recordatorio_titulo))
                .setContentText(c.getString(R.string.recordatorio_texto, String.format(Locale.ROOT, "%02d:%02d",
                        hora.get(Calendar.HOUR_OF_DAY), hora.get(Calendar.MINUTE))))
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC) // no muestra datos de nadie
                .setAutoCancel(true);
        if (alTocar != null) aviso.setContentIntent(alTocar);
        try {
            NotificationManagerCompat.from(c).notify(AVISO, aviso.build());
        } catch (SecurityException e) {
            // Han quitado el permiso justo ahora: no se avisa
        }
    }

    private static void crearCanal(@NonNull Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager gestor = ContextCompat.getSystemService(c, NotificationManager.class);
        if (gestor == null) return;
        NotificationChannel canal = new NotificationChannel(CANAL, c.getString(R.string.recordatorio_canal),
                NotificationManager.IMPORTANCE_DEFAULT);
        canal.setDescription(c.getString(R.string.recordatorio_canal_texto));
        gestor.createNotificationChannel(canal);
    }

    @NonNull
    private static PendingIntent alarma(@NonNull Context c, long ensayo) {
        Intent i = new Intent(c, AvisoEnsayo.class).setAction(AvisoEnsayo.AVISAR).putExtra(ENSAYO, ensayo);
        return PendingIntent.getBroadcast(c, 0, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    @NonNull
    private static SharedPreferences prefs(@Nullable Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE);
    }
}
