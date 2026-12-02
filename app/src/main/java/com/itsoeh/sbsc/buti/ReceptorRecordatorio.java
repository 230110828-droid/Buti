package com.itsoeh.sbsc.buti;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Se activa a la hora del recordatorio diario, y al encender el celular
 * (las alarmas se borran al apagarlo, así que se vuelven a programar).
 */
public class ReceptorRecordatorio extends BroadcastReceiver {

    public static final String ACCION = "com.itsoeh.sbsc.buti.RECORDATORIO_DIARIO";

    @Override
    public void onReceive(Context context, Intent intent) {

        String accion = intent.getAction();

        if (Intent.ACTION_BOOT_COMPLETED.equals(accion)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(accion)) {
            NotificacionesButi.programar(context);
            return;
        }

        if (ACCION.equals(accion)) {
            NotificacionesButi.mostrarRecordatorio(context);
        }
    }
}
