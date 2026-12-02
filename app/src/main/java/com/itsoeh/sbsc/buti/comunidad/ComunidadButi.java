package com.itsoeh.sbsc.buti.comunidad;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.Build;
import android.util.Base64;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Comunidad con fotos moderadas · B'ÜTI
 *
 * Firebase (plan gratuito, sin Cloud Storage: la foto va comprimida en Base64):
 *
 *   comunidad/pendientes/{id}  → la sube el usuario; solo la ve él y el administrador
 *   comunidad/aprobadas/{id}   → la pasa el administrador; la ven todos
 *   comunidad/reportes/{id}/{uid} = true
 *   comunidad/calificaciones/{id}/{uid} = 1..5 (estrellas)
 *   usuarios/{uid}/publicaciones/{id} = {lugar, descripcion, fecha, estado, motivo}
 *
 * Cada publicación: {uid, nombre, lugar, descripcion, foto, fecha, estado}
 * estado: "pendiente" | "aprobada" | "rechazada"
 */
public final class ComunidadButi {

    private ComunidadButi() {
    }

    /** Fotos que puede tener cada persona (publicadas + en revisión). */
    public static final int MAX_FOTOS = 5;

    /** Tamaño máximo de la foto ya comprimida (bytes). */
    private static final int MAX_BYTES = 150 * 1024;

    /** Lado más largo de la foto (px). */
    private static final int MAX_LADO = 1080;

    public static final String PENDIENTE = "pendiente";
    public static final String APROBADA = "aprobada";
    public static final String RECHAZADA = "rechazada";

    /** Lugares que se pueden elegir (se guardan así, en español). */
    public static final String[] LUGARES = {
            "Ixmiquilpan", "El Dexthi", "El Nith", "Panales",
            "El Alberto", "El Dadhó", "El Betí", "Otro lugar del Valle"
    };

    public static DatabaseReference raiz() {
        return FirebaseDatabase.getInstance().getReference();
    }

    // =========================================================
    // FOTO → Base64 comprimido
    // =========================================================

    /**
     * Lee la foto, la gira bien (Android 9+ usa la orientación de la cámara),
     * la reduce a 1080 px y la comprime en JPG hasta que pese menos de 150 KB.
     * Llamar fuera del hilo principal.
     */
    @Nullable
    public static String comprimir(@NonNull ContentResolver resolver, @NonNull Uri uri) {
        try {
            Bitmap original = leer(resolver, uri);
            if (original == null) return null;

            Bitmap foto = escalar(original, MAX_LADO);

            int calidad = 82;
            byte[] bytes = jpg(foto, calidad);

            while (bytes.length > MAX_BYTES && calidad > 40) {
                calidad -= 8;
                bytes = jpg(foto, calidad);
            }

            // Si aún pesa mucho, se hace más chica.
            while (bytes.length > MAX_BYTES && Math.max(foto.getWidth(), foto.getHeight()) > 480) {
                foto = escalar(foto, (int) (Math.max(foto.getWidth(), foto.getHeight()) * 0.8f));
                bytes = jpg(foto, calidad);
            }

            return Base64.encodeToString(bytes, Base64.NO_WRAP);

        } catch (Exception | OutOfMemoryError e) {
            return null;
        }
    }

    @Nullable
    private static Bitmap leer(ContentResolver resolver, Uri uri) throws Exception {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ImageDecoder.Source fuente = ImageDecoder.createSource(resolver, uri);
            return ImageDecoder.decodeBitmap(fuente, (decoder, info, src) -> {
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                int lado = Math.max(info.getSize().getWidth(), info.getSize().getHeight());
                if (lado > MAX_LADO * 2) {
                    float f = (MAX_LADO * 2f) / lado;
                    decoder.setTargetSize(
                            Math.max(1, (int) (info.getSize().getWidth() * f)),
                            Math.max(1, (int) (info.getSize().getHeight() * f)));
                }
            });
        }

        // Android 8: primero se mide y luego se lee reducida.
        BitmapFactory.Options medir = new BitmapFactory.Options();
        medir.inJustDecodeBounds = true;
        try (InputStream in = resolver.openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, medir);
        }
        int muestra = 1;
        while (Math.max(medir.outWidth, medir.outHeight) / (muestra * 2) >= MAX_LADO) muestra *= 2;

        BitmapFactory.Options leer = new BitmapFactory.Options();
        leer.inSampleSize = muestra;
        try (InputStream in = resolver.openInputStream(uri)) {
            return BitmapFactory.decodeStream(in, null, leer);
        }
    }

    private static Bitmap escalar(Bitmap b, int maxLado) {
        int lado = Math.max(b.getWidth(), b.getHeight());
        if (lado <= maxLado) return b;
        float f = maxLado / (float) lado;
        return Bitmap.createScaledBitmap(b,
                Math.max(1, Math.round(b.getWidth() * f)),
                Math.max(1, Math.round(b.getHeight() * f)), true);
    }

    private static byte[] jpg(Bitmap b, int calidad) {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        b.compress(Bitmap.CompressFormat.JPEG, calidad, salida);
        return salida.toByteArray();
    }

    @Nullable
    public static Bitmap decodificar(@Nullable String base64) {
        if (base64 == null || base64.isEmpty()) return null;
        try {
            byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
        } catch (Exception | OutOfMemoryError e) {
            return null;
        }
    }

    // =========================================================
    // PUBLICAR, REPORTAR
    // =========================================================

    public interface AlTerminar {
        void listo(@Nullable DatabaseError error);
    }

    /** Guarda la foto en revisión y la anota en el perfil del usuario (una sola escritura). */
    public static void enviar(@NonNull String nombre, @NonNull String lugar,
                              @NonNull String descripcion, @NonNull String fotoBase64,
                              @NonNull AlTerminar alTerminar) {

        FirebaseUser usuario = FirebaseAuth.getInstance().getCurrentUser();
        if (usuario == null) {
            alTerminar.listo(DatabaseError.fromCode(DatabaseError.PERMISSION_DENIED));
            return;
        }

        String uid = usuario.getUid();
        String id = raiz().child("comunidad").child("pendientes").push().getKey();
        if (id == null) {
            alTerminar.listo(DatabaseError.fromCode(DatabaseError.UNKNOWN_ERROR));
            return;
        }

        Map<String, Object> publicacion = new HashMap<>();
        publicacion.put("uid", uid);
        publicacion.put("nombre", nombre);
        publicacion.put("lugar", lugar);
        publicacion.put("descripcion", descripcion);
        publicacion.put("foto", fotoBase64);
        publicacion.put("fecha", ServerValue.TIMESTAMP);
        publicacion.put("estado", PENDIENTE);

        Map<String, Object> mia = new HashMap<>();
        mia.put("lugar", lugar);
        mia.put("descripcion", descripcion);
        mia.put("fecha", ServerValue.TIMESTAMP);
        mia.put("estado", PENDIENTE);

        Map<String, Object> cambios = new HashMap<>();
        cambios.put("comunidad/pendientes/" + id, publicacion);
        cambios.put("usuarios/" + uid + "/publicaciones/" + id, mia);

        raiz().updateChildren(cambios, (error, ref) -> alTerminar.listo(error));
    }

    /**
     * Calificación de 1 a 5 estrellas de una foto publicada.
     * comunidad/calificaciones/{idFoto}/{uid} = estrellas (una por persona; se puede cambiar).
     */
    public static void calificar(@NonNull String idPublicacion, int estrellas, @Nullable AlTerminar alTerminar) {
        FirebaseUser usuario = FirebaseAuth.getInstance().getCurrentUser();
        if (usuario == null || estrellas < 1 || estrellas > 5) return;

        raiz().child("comunidad").child("calificaciones").child(idPublicacion).child(usuario.getUid())
                .setValue(estrellas, (error, ref) -> {
                    if (alTerminar != null) alTerminar.listo(error);
                });
    }

    public static void reportar(@NonNull String idPublicacion, @Nullable AlTerminar alTerminar) {
        FirebaseUser usuario = FirebaseAuth.getInstance().getCurrentUser();
        if (usuario == null) return;

        raiz().child("comunidad").child("reportes").child(idPublicacion).child(usuario.getUid())
                .setValue(true, (error, ref) -> {
                    if (alTerminar != null) alTerminar.listo(error);
                });
    }
}