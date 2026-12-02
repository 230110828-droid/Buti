package com.itsoeh.sbsc.buti.vocabulario;

import androidx.annotation.NonNull;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.Exclude;

import java.util.HashMap;
import java.util.Map;

/**
 * Una palabra del vocabulario guardada en Firebase:
 *   vocabulario/palabras/{categoria}/{id}
 *
 * imagen / audio / audio2 -> nombre del archivo que ya viene dentro de la app
 *                            (drawable y res/raw), por ejemplo "img_colores_blanco".
 * imagenBase64 / audioBase64 -> archivo subido desde el panel de Admin.
 * ingles -> significado en inglés (para la app en inglés; opcional).
 * ubicacion -> comunidad o lugar donde se dice así (opcional).
 * nota -> uso, variante o comentario (opcional).
 * estado -> "edicion" mientras el admin la prepara (los estudiantes no la ven);
 *           si no tiene estado, está publicada (así las palabras de antes siguen visibles).
 */
public class PalabraButi {

    public static final String PUBLICADO = "publicado";
    public static final String EDICION = "edicion";

    public String id = "";
    public String categoria = "";
    public String espanol = "";
    public String hnahnu = "";
    public int orden = 0;

    public String imagen = "";
    public String audio = "";
    public String audio2 = "";

    public String imagenBase64 = "";
    public String audioBase64 = "";

    public String ingles = "";
    public String ubicacion = "";
    public String nota = "";

    /** "" o "publicado" = la ven los estudiantes; "edicion" = solo el admin. */
    public String estado = "";

    public PalabraButi() {
        // Requerido por Firebase
    }

    public PalabraButi(String categoria, String espanol, String hnahnu) {
        this.categoria = categoria;
        this.espanol = espanol;
        this.hnahnu = hnahnu;
    }

    public static PalabraButi desde(@NonNull DataSnapshot dato, String categoria) {

        PalabraButi p = new PalabraButi();

        p.id = dato.getKey() == null ? "" : dato.getKey();
        p.categoria = categoria;
        p.espanol = texto(dato, "espanol");
        p.hnahnu = texto(dato, "hnahnu");
        p.imagen = texto(dato, "imagen");
        p.audio = texto(dato, "audio");
        p.audio2 = texto(dato, "audio2");
        p.imagenBase64 = texto(dato, "imagenBase64");
        p.audioBase64 = texto(dato, "audioBase64");
        p.estado = texto(dato, "estado");
        p.ingles = texto(dato, "ingles");
        p.ubicacion = texto(dato, "ubicacion");
        p.nota = texto(dato, "nota");

        Long orden = dato.child("orden").getValue(Long.class);
        p.orden = orden == null ? 0 : orden.intValue();

        return p;
    }

    /** Lo que se guarda en Firebase (sin id ni categoría, que van en la ruta). */
    @Exclude
    public Map<String, Object> aMapa() {

        Map<String, Object> mapa = new HashMap<>();

        mapa.put("espanol", espanol);
        mapa.put("hnahnu", hnahnu);
        mapa.put("orden", orden);
        mapa.put("imagen", vacioANull(imagen));
        mapa.put("audio", vacioANull(audio));
        mapa.put("audio2", vacioANull(audio2));
        mapa.put("imagenBase64", vacioANull(imagenBase64));
        mapa.put("audioBase64", vacioANull(audioBase64));
        mapa.put("ingles", vacioANull(ingles == null ? "" : ingles.trim()));
        mapa.put("ubicacion", vacioANull(ubicacion == null ? "" : ubicacion.trim()));
        mapa.put("nota", vacioANull(nota == null ? "" : nota.trim()));
        // Publicada no se guarda (es lo normal); solo se marca "edicion".
        mapa.put("estado", estaPublicada() ? null : EDICION);

        return mapa;
    }

    @Exclude
    public boolean estaPublicada() {
        return !EDICION.equals(estado);
    }

    @Exclude
    public boolean tieneImagen() {
        return !imagen.isEmpty() || !imagenBase64.isEmpty();
    }

    @Exclude
    public boolean tieneAudio() {
        return !audio.isEmpty() || !audioBase64.isEmpty();
    }

    @Exclude
    public PalabraButi copia() {

        PalabraButi p = new PalabraButi();

        p.id = id;
        p.categoria = categoria;
        p.espanol = espanol;
        p.hnahnu = hnahnu;
        p.orden = orden;
        p.imagen = imagen;
        p.audio = audio;
        p.audio2 = audio2;
        p.imagenBase64 = imagenBase64;
        p.audioBase64 = audioBase64;
        p.estado = estado;
        p.ingles = ingles;
        p.ubicacion = ubicacion;
        p.nota = nota;

        return p;
    }

    private static String texto(DataSnapshot dato, String campo) {
        String valor = dato.child(campo).getValue(String.class);
        return valor == null ? "" : valor;
    }

    // En Firebase, guardar null borra el campo (no deja textos vacíos).
    private static Object vacioANull(String valor) {
        return valor == null || valor.isEmpty() ? null : valor;
    }
}