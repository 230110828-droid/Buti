package com.itsoeh.sbsc.buti;

import android.Manifest;
import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import java.util.Calendar;

/**
 * Notificaciones locales de B'ÜTI (no necesitan servidor ni plan de pago):
 *  · Recordatorio diario si todavía no practicas (hora configurable).
 *  · Aviso de racha en peligro o maguey congelado.
 *  · Logros (nivel desbloqueado, diamantes) cuando la app está en segundo plano.
 */
public final class NotificacionesButi {

    public static final String CANAL_RECORDATORIOS = "buti_recordatorios";
    public static final String CANAL_LOGROS = "buti_logros";

    private static final String PREFS = "buti_prefs";
    private static final String ACTIVO = "recordatorio_activo";
    private static final String HORA = "recordatorio_hora";
    private static final String MINUTO = "recordatorio_minuto";

    // Último día con actividad y días de racha (los guarda ProgresoButi).
    public static final String ULTIMA_ACTIVIDAD = "ultima_actividad";
    public static final String RACHA_DIAS = "racha_dias";

    private static final int ID_RECORDATORIO = 1001;
    private static int siguienteId = 2000;

    private NotificacionesButi() {
    }

    // =========================================
    // CANALES
    // =========================================

    private static String dias(Context context, int n) {
        return n == 1 ? context.getString(R.string.rac_dias_1) : context.getString(R.string.rac_dias_n, n);
    }

    public static void crearCanales(Context context) {
        context = TextosButi.contexto(context);   // en el idioma de la app

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;

        NotificationManager gestor = context.getSystemService(NotificationManager.class);
        if (gestor == null) return;

        NotificationChannel recordatorios = new NotificationChannel(
                CANAL_RECORDATORIOS, context.getString(R.string.t_recordatorio_diario), NotificationManager.IMPORTANCE_DEFAULT);
        recordatorios.setDescription(context.getString(R.string.t_te_recuerda_practicar_hnahnu_para_no_per));

        NotificationChannel logros = new NotificationChannel(
                CANAL_LOGROS, context.getString(R.string.t_logros_y_rachas), NotificationManager.IMPORTANCE_DEFAULT);
        logros.setDescription(context.getString(R.string.t_avisos_de_niveles_desbloqueados_diamante));

        gestor.createNotificationChannel(recordatorios);
        gestor.createNotificationChannel(logros);
    }

    public static boolean tienePermiso(Context context) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    // =========================================
    // CONFIGURACIÓN DEL RECORDATORIO
    // =========================================

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean recordatorioActivo(Context context) {
        return prefs(context).getBoolean(ACTIVO, true);
    }

    public static int hora(Context context) {
        return prefs(context).getInt(HORA, 19);
    }

    public static int minuto(Context context) {
        return prefs(context).getInt(MINUTO, 0);
    }

    /** «7:00 p. m.» */
    public static String textoHora(Context context) {
        int h = hora(context);
        int m = minuto(context);
        int h12 = h % 12 == 0 ? 12 : h % 12;
        return h12 + ":" + (m < 10 ? "0" + m : m) + (h < 12 ? " a. m." : " p. m.");
    }

    public static void guardar(Context context, boolean activo, int hora, int minuto) {
        prefs(context).edit()
                .putBoolean(ACTIVO, activo)
                .putInt(HORA, hora)
                .putInt(MINUTO, minuto)
                .apply();
        programar(context);
    }

    /** Guarda el día de la última actividad y la racha (para el recordatorio). */
    public static void registrarActividad(Context context, String dia, int racha) {
        prefs(context).edit().putString(ULTIMA_ACTIVIDAD, dia).putInt(RACHA_DIAS, racha).apply();
    }

    // =========================================
    // PROGRAMAR LA ALARMA DIARIA
    // =========================================

    public static void programar(Context context) {

        Context app = context.getApplicationContext();
        AlarmManager alarmas = (AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
        if (alarmas == null) return;

        PendingIntent pendiente = PendingIntent.getBroadcast(
                app, ID_RECORDATORIO,
                new Intent(app, ReceptorRecordatorio.class).setAction(ReceptorRecordatorio.ACCION),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        alarmas.cancel(pendiente);

        if (!recordatorioActivo(app)) return;

        Calendar cuando = Calendar.getInstance();
        cuando.set(Calendar.HOUR_OF_DAY, hora(app));
        cuando.set(Calendar.MINUTE, minuto(app));
        cuando.set(Calendar.SECOND, 0);
        cuando.set(Calendar.MILLISECOND, 0);

        if (cuando.getTimeInMillis() <= System.currentTimeMillis()) {
            cuando.add(Calendar.DAY_OF_YEAR, 1);
        }

        // Inexacta: el sistema la agrupa para ahorrar batería (puede variar unos minutos).
        alarmas.setInexactRepeating(AlarmManager.RTC_WAKEUP,
                cuando.getTimeInMillis(), AlarmManager.INTERVAL_DAY, pendiente);
    }

    // =========================================
    // MOSTRAR
    // =========================================

    /** El aviso del recordatorio diario, según cómo va la racha. */
    public static void mostrarRecordatorio(Context context) {
        context = TextosButi.contexto(context);   // en el idioma de la app

        if (!recordatorioActivo(context)) return;

        String ultima = prefs(context).getString(ULTIMA_ACTIVIDAD, null);
        int racha = prefs(context).getInt(RACHA_DIAS, 0);
        int sinPracticar = ProgresoButi.diasDesde(ultima);

        // Ya practicó hoy: no molesta.
        if (sinPracticar == 0) return;

        String titulo;
        String texto;

        if (sinPracticar == 1 && racha > 0) {
            titulo = context.getString(R.string.t_no_pierdas_tu_racha);
            texto = context.getString(R.string.not_no_pierdas_msg, dias(context, racha));
        } else if (sinPracticar == 2 && racha > 0) {
            titulo = context.getString(R.string.t_tu_maguey_se_congelo);
            texto = context.getString(R.string.not_congelado_msg, dias(context, racha));
        } else {
            titulo = context.getString(R.string.t_el_colibri_te_espera);
            texto = context.getString(R.string.t_unos_minutos_al_dia_bastan_para_aprender);
        }

        mostrar(context, CANAL_RECORDATORIOS, ID_RECORDATORIO, titulo, texto);
    }

    /** Un logro (nivel desbloqueado, diamantes, racha…). */
    public static void mostrarLogro(Context context, String titulo, String texto) {
        mostrar(context, CANAL_LOGROS, siguienteId++, titulo, texto);
    }

    private static void mostrar(Context context, String canal, int id, String titulo, String texto) {

        if (!tienePermiso(context)) return;

        crearCanales(context);

        Intent abrir = new Intent(context, SplashActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent alTocar = PendingIntent.getActivity(context, id, abrir,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder aviso = new NotificationCompat.Builder(context, canal)
                .setSmallIcon(R.drawable.ic_notificacion)
                .setContentTitle(titulo)
                .setContentText(texto)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(texto))
                .setColor(ContextCompat.getColor(context, R.color.buti_vino))
                .setContentIntent(alTocar)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);

        // Imagen a color a la derecha del aviso (el colibrí con la campana).
        // Solo se usa si ya pusiste ic_notificacion_grande.png en res/drawable.
        int grande = TextoConIconos.recurso(context, "ic_notificacion_grande");
        if (grande != 0) {
            Bitmap imagen = BitmapFactory.decodeResource(context.getResources(), grande);
            if (imagen != null) aviso.setLargeIcon(imagen);
        }

        try {
            NotificationManagerCompat.from(context).notify(id, aviso.build());
        } catch (SecurityException ignored) {
            // Sin permiso de notificaciones.
        }
    }
}