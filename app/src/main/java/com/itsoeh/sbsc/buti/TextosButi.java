package com.itsoeh.sbsc.buti;

import android.content.Context;

import androidx.annotation.Nullable;

import com.itsoeh.sbsc.buti.vocabulario.VocabularioNube;

import java.util.Locale;

/**
 * Textos que dependen del idioma de la app · B'ÜTI
 *
 * Las categorías se guardan y se buscan SIEMPRE en español
 * ("Saludos", "Números"…), porque así están en Firebase.
 * Este ayudante solo cambia cómo se MUESTRAN cuando la app está en inglés.
 */
public final class TextosButi {

    private TextosButi() {
    }

    /**
     * Contexto en el idioma elegido en la app. Sirve para avisos y
     * notificaciones, que se crean fuera de las pantallas.
     */
    public static Context contexto(Context context) {
        androidx.core.os.LocaleListCompat lista = androidx.appcompat.app.AppCompatDelegate.getApplicationLocales();
        if (context == null || lista.isEmpty() || lista.get(0) == null) return context;
        android.content.res.Configuration conf =
                new android.content.res.Configuration(context.getResources().getConfiguration());
        conf.setLocale(lista.get(0));
        return context.createConfigurationContext(conf);
    }

    /** true si la app está en inglés. */
    public static boolean enIngles(Context context) {
        if (context == null) return false;
        Locale l = context.getResources().getConfiguration().getLocales().get(0);
        return l != null && "en".equals(l.getLanguage());
    }

    /** "Saludos" → "Greetings" (solo en inglés; en español se queda igual). */
    public static String categoria(Context context, @Nullable String nombre) {
        if (nombre == null) return "";
        if (!enIngles(context)) return nombre;

        // Categoría nueva creada desde el Admin: su nombre en inglés de Firebase.
        String inglesNueva = VocabularioNube.nombreIngles(nombre);
        if (inglesNueva != null) return inglesNueva;

        String clave = VocabularioNube.clave(nombre);
        if (clave.startsWith("tiempo")) clave = "tiempo";

        int recurso = context.getResources().getIdentifier("cat_" + clave, "string", context.getPackageName());

        // Modos de práctica ("Reto general", "Escuchar y responder"…): t_<texto>
        if (recurso == 0) {
            recurso = context.getResources().getIdentifier("t_" + slug(nombre), "string", context.getPackageName());
        }
        return recurso != 0 ? context.getString(recurso) : nombre;
    }

    /**
     * Cualquier texto fijo en español que tenga traducción en strings_ui.xml
     * (nombres de lugares, diferencias, etc.). Si no la tiene, se queda igual.
     */
    /** Traducciones que vienen de Firebase (tienda, cultura…), escritas en el Admin. */
    private static final java.util.Map<String, String> registro = new java.util.HashMap<>();

    public static synchronized void registrar(@Nullable String espanol, @Nullable String ingles) {
        if (espanol == null || ingles == null) return;
        if (espanol.trim().isEmpty() || ingles.trim().isEmpty()) return;
        registro.put(espanol.trim(), ingles.trim());
    }

    public static String texto(Context context, @Nullable String espanol) {
        if (espanol == null) return "";
        if (!enIngles(context)) return espanol;

        synchronized (TextosButi.class) {
            String deFirebase = registro.get(espanol.trim());
            if (deFirebase != null) return deFirebase;
        }

        // Textos largos (cultura, relato, "¿Sabías que…?"): l_<hash del texto>
        int recurso = context.getResources().getIdentifier(
                "l_" + Integer.toHexString(espanol.hashCode()), "string", context.getPackageName());

        // Textos cortos: t_<texto>
        if (recurso == 0) {
            recurso = context.getResources().getIdentifier("t_" + slug(espanol), "string", context.getPackageName());
        }
        return recurso != 0 ? context.getString(recurso) : espanol;
    }

    /** "Escuchar y responder" → "escuchar_y_responder" (igual que las claves de strings_ui.xml). */
    static String slug(String texto) {
        String t = java.text.Normalizer.normalize(texto, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        if (t.length() > 40) t = t.substring(0, 40).replaceAll("_+$", "");
        return t;
    }
}