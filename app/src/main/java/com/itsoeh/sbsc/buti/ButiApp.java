package com.itsoeh.sbsc.buti;

import android.app.Application;
import android.content.Context;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.FirebaseDatabase;

import com.itsoeh.sbsc.buti.vocabulario.VocabularioNube;

/**
 * Clase de la aplicación: aplica el tema guardado (claro, oscuro o
 * según el celular) antes de que se abra cualquier pantalla.
 *
 * IMPORTANTE: en AndroidManifest.xml agrega dentro de <application ...>
 *     android:name=".ButiApp"
 */
public class ButiApp extends Application {

    private static Context contexto;

    /** Contexto de la app (para guardar datos locales desde cualquier clase). */
    public static Context contexto() {
        return contexto;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        contexto = getApplicationContext();

        // TABLETS: la app se ve más grande (como un celular grande).
        PantallaButi.instalar(this);

        // IDIOMA: la app abre en español aunque el celular esté en inglés.
        // Se cambia a inglés desde Configuración → Idioma · Language.
        if (AppCompatDelegate.getApplicationLocales().isEmpty()) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("es"));
        }

        // MODO SIN INTERNET: Firebase guarda una copia en el celular.
        // Lo que se haga sin conexión se sube solo al volver el internet.
        // (Debe ir antes de cualquier otro uso de la base de datos.)
        try {
            FirebaseDatabase.getInstance().setPersistenceEnabled(true);
        } catch (Exception ignored) {
            // Ya estaba activada.
        }

        // Mantener al día los datos del usuario con sesión (progreso, racha, puntos).
        FirebaseAuth.getInstance().addAuthStateListener(auth -> {
            if (auth.getCurrentUser() != null) {
                FirebaseDatabase.getInstance().getReference("usuarios")
                        .child(auth.getCurrentUser().getUid()).keepSynced(true);
            }

            // Tienda: lo comprado y el marco puesto, en vivo.
            TiendaButi.iniciar(auth.getCurrentUser() == null ? null : auth.getCurrentUser().getUid());
        });

        PreferenciasButi.aplicarTemaGuardado(this);

        // Notificaciones: canales y recordatorio diario.
        NotificacionesButi.crearCanales(this);
        NotificacionesButi.programar(this);

        // Vocabulario desde Firebase (con copia local para usarlo sin internet).
        VocabularioNube.iniciar(this);
    }
}