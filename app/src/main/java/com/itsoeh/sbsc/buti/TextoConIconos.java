package com.itsoeh.sbsc.buti;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ImageSpan;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

/**
 * Pone tus íconos en punto de cruz dentro de un texto.
 * Escribe la marca entre corchetes y se cambia por la imagen:
 *
 *   textView.setText(TextoConIconos.aplicar(contexto, "120 puntos · [diamante] 35", textView.getTextSize()));
 *
 * Marcas: [diamante] [estrella] [estrella_vacia] [oro] [plata] [bronce]
 *         [trofeo] [certificado] [copo] [reloj]
 */
public final class TextoConIconos {

    private static final String[][] MARCAS = {
            {"[diamante]", "ic_diamante"},
            {"[estrella]", "ic_estrella_llena"},
            {"[estrella_vacia]", "ic_estrella_vacia"},
            {"[oro]", "ic_medalla_oro"},
            {"[plata]", "ic_medalla_plata"},
            {"[bronce]", "ic_medalla_bronce"},
            {"[trofeo]", "ic_trofeo"},
            {"[certificado]", "ic_certificado"},
            {"[copo]", "ic_copo_nieve"},
            {"[reloj]", "ic_reloj"}
    };

    private TextoConIconos() {
    }

    /** Cambia cada marca por su ícono, del tamaño del texto (un poco más grande). */
    public static CharSequence aplicar(Context context, @Nullable CharSequence texto, float tamanoTextoPx) {

        if (texto == null) return "";

        SpannableStringBuilder resultado = new SpannableStringBuilder(texto);
        int lado = Math.round(tamanoTextoPx * 1.35f);

        for (String[] marca : MARCAS) {

            int desde = 0;

            while (true) {

                int inicio = resultado.toString().indexOf(marca[0], desde);
                if (inicio < 0) break;

                int fin = inicio + marca[0].length();
                Drawable icono = icono(context, marca[1]);

                if (icono == null) {
                    // Si falta la imagen, se quita la marca para que no se vea el texto raro.
                    resultado.delete(inicio, fin);
                    desde = inicio;
                    continue;
                }

                icono.setBounds(0, 0, lado, lado);
                resultado.setSpan(new ImageSpan(icono, ImageSpan.ALIGN_BOTTOM),
                        inicio, fin, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                desde = fin;
            }
        }

        return resultado;
    }

    /** Texto de estrellas: «[estrella][estrella][estrella_vacia]». */
    public static String estrellas(int llenas) {
        StringBuilder s = new StringBuilder();
        for (int i = 1; i <= 3; i++) s.append(i <= llenas ? "[estrella]" : "[estrella_vacia]");
        return s.toString();
    }

    /** Recurso del ícono por su nombre (0 si no existe). */
    @DrawableRes
    public static int recurso(Context context, String nombre) {
        return context.getResources().getIdentifier(nombre, "drawable", context.getPackageName());
    }

    @Nullable
    private static Drawable icono(Context context, String nombre) {
        int id = recurso(context, nombre);
        return id == 0 ? null : ContextCompat.getDrawable(context, id);
    }
}
