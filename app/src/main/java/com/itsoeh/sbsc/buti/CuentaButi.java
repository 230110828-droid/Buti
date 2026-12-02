package com.itsoeh.sbsc.buti;

import androidx.annotation.Nullable;

import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserInfo;

/**
 * Reglas de la cuenta:
 *  · La sesión se queda abierta al cerrar la app (Firebase la recuerda).
 *  · Las cuentas con correo y contraseña deben verificar su correo.
 *  · Las cuentas de Google ya vienen verificadas.
 *  · Las cuentas creadas antes de activar la verificación siguen entrando
 *    (para no dejar fuera a quien ya usaba la app).
 */
public final class CuentaButi {

    /** 24 nov 2026, 00:00 hora del centro de México: las cuentas creadas desde aquí deben verificar su correo. */
    private static final long INICIO_VERIFICACION = 1795500000000L;

    private CuentaButi() {
    }

    /** ¿Puede entrar a la app con esta cuenta? */
    public static boolean puedeEntrar(@Nullable FirebaseUser usuario) {

        if (usuario == null) return false;

        if (usuario.isEmailVerified() || esDeGoogle(usuario)) return true;

        // Cuentas antiguas: entran sin verificar.
        return usuario.getMetadata() != null
                && usuario.getMetadata().getCreationTimestamp() < INICIO_VERIFICACION;
    }

    public static boolean esDeGoogle(FirebaseUser usuario) {
        for (UserInfo proveedor : usuario.getProviderData()) {
            if ("google.com".equals(proveedor.getProviderId())) return true;
        }
        return false;
    }
}