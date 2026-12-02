package com.itsoeh.sbsc.buti;

import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;

import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Certificados de B'ÜTI en PDF (hoja horizontal), con borde tipo bordado.
 *  · Uno por cada nivel completado.
 *  · Uno general al terminar los 11 niveles (nivel = 0).
 * Se guarda en la app y se abre el menú de compartir (Drive, WhatsApp, Archivos, imprimir…).
 */
public final class CertificadoButi {

    private static final int ANCHO = 842;   // A4 horizontal, en puntos
    private static final int ALTO = 595;

    private static final int VINO = Color.parseColor("#7A1F2B");
    private static final int DORADO = Color.parseColor("#C9962B");
    private static final int ROSA = Color.parseColor("#D6336C");
    private static final int VERDE = Color.parseColor("#4E7A3A");
    private static final int CAFE = Color.parseColor("#3C2815");
    private static final int CREMA = Color.parseColor("#FBF6EC");

    private CertificadoButi() {
    }

    /**
     * Crea el certificado y abre el menú para compartirlo o guardarlo.
     *
     * @param nivel      número de nivel (1-11) o 0 para el certificado general
     * @param tituloNivel nombre del nivel (por ejemplo «Saludos»); se ignora si nivel = 0
     * @param estrellas  estrellas obtenidas (0-3); 0 = no se muestran
     */
    public static boolean compartir(Context context, String nombre, int nivel,
                                    @Nullable String tituloNivel, int estrellas) {

        File archivo = crear(context, nombre, nivel, tituloNivel, estrellas);
        if (archivo == null) return false;

        Uri uri = FileProvider.getUriForFile(context,
                context.getPackageName() + ".archivos", archivo);

        Intent enviar = new Intent(Intent.ACTION_SEND);
        enviar.setType("application/pdf");
        enviar.putExtra(Intent.EXTRA_STREAM, uri);
        enviar.putExtra(Intent.EXTRA_SUBJECT, "Mi certificado de B'ÜTI");
        enviar.setClipData(ClipData.newRawUri(context.getString(R.string.t_certificado), uri));
        enviar.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        Intent elegir = Intent.createChooser(enviar, context.getString(R.string.t_guardar_o_compartir_tu_certificado));
        if (!(context instanceof android.app.Activity)) elegir.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(elegir);
        return true;
    }

    @Nullable
    public static File crear(Context context, String nombre, int nivel,
                             @Nullable String tituloNivel, int estrellas) {

        PdfDocument pdf = new PdfDocument();
        PdfDocument.Page pagina = pdf.startPage(
                new PdfDocument.PageInfo.Builder(ANCHO, ALTO, 1).create());

        dibujar(context, pagina.getCanvas(), nombre, nivel, tituloNivel, estrellas);
        pdf.finishPage(pagina);

        File carpeta = new File(context.getCacheDir(), "certificados");
        if (!carpeta.exists() && !carpeta.mkdirs()) {
            pdf.close();
            return null;
        }

        String nombreArchivo = nivel > 0
                ? "Certificado_BUTI_Nivel_" + nivel + ".pdf"
                : "Certificado_BUTI_Camino_completo.pdf";

        File archivo = new File(carpeta, nombreArchivo);

        try (FileOutputStream salida = new FileOutputStream(archivo)) {
            pdf.writeTo(salida);
            return archivo;
        } catch (Exception e) {
            return null;
        } finally {
            pdf.close();
        }
    }

    // =========================================
    // DIBUJO
    // =========================================

    private static void dibujar(Context context, Canvas c, String nombre, int nivel,
                                @Nullable String tituloNivel, int estrellas) {

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // Fondo crema.
        c.drawColor(CREMA);

        // Marco doble.
        p.setStyle(Paint.Style.STROKE);
        p.setColor(VINO);
        p.setStrokeWidth(6);
        c.drawRect(new RectF(22, 22, ANCHO - 22, ALTO - 22), p);
        p.setColor(DORADO);
        p.setStrokeWidth(2);
        c.drawRect(new RectF(34, 34, ANCHO - 34, ALTO - 34), p);

        // Cenefa tipo punto de cruz arriba y abajo.
        p.setStyle(Paint.Style.FILL);
        int[] colores = {ROSA, DORADO, VERDE, VINO};
        for (int x = 48, i = 0; x < ANCHO - 48; x += 14, i++) {
            p.setColor(colores[i % colores.length]);
            dibujarRombo(c, p, x + 5, 52, 5);
            dibujarRombo(c, p, x + 5, ALTO - 52, 5);
        }

        // Colibrí.
        Bitmap colibri = cargar(context, R.drawable.ic_colibri_meta, 110);
        if (colibri != null) {
            c.drawBitmap(colibri, (ANCHO - colibri.getWidth()) / 2f, 70, null);
        }

        TextPaint t = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        t.setTextAlign(Paint.Align.CENTER);

        // Encabezado.
        t.setColor(DORADO);
        t.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        t.setTextSize(13);
        t.setLetterSpacing(0.25f);
        c.drawText(context.getString(R.string.t_b_uti_lengua_y_cultura_hnahnu), ANCHO / 2f, 205, t);

        t.setLetterSpacing(0.05f);
        t.setColor(VINO);
        t.setTextSize(40);
        c.drawText(context.getString(R.string.t_certificado_2), ANCHO / 2f, 250, t);

        t.setTypeface(Typeface.create(Typeface.SERIF, Typeface.NORMAL));
        t.setColor(CAFE);
        t.setTextSize(16);
        c.drawText(context.getString(R.string.t_se_otorga_con_orgullo_a), ANCHO / 2f, 285, t);

        // Nombre.
        t.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC));
        t.setColor(VINO);
        t.setTextSize(34);
        c.drawText(recortar(nombre, t, ANCHO - 160), ANCHO / 2f, 330, t);

        p.setColor(DORADO);
        p.setStrokeWidth(1.5f);
        c.drawLine(ANCHO / 2f - 200, 342, ANCHO / 2f + 200, 342, p);

        // Motivo.
        String motivo = nivel > 0
                ? context.getString(R.string.cer_nivel, nivel,
                tituloNivel != null ? TextosButi.categoria(context, tituloNivel) : "")
                : context.getString(R.string.t_por_completar_los_11_niveles_del_camino);

        TextPaint tm = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        tm.setTypeface(Typeface.create(Typeface.SERIF, Typeface.NORMAL));
        tm.setColor(CAFE);
        tm.setTextSize(16);

        StaticLayout bloque = StaticLayout.Builder
                .obtain(motivo, 0, motivo.length(), tm, 560)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(4, 1f)
                .build();

        c.save();
        c.translate((ANCHO - 560) / 2f, 362);
        bloque.draw(c);
        c.restore();

        // Estrellas.
        if (estrellas > 0) {
            // Tus estrellas en punto de cruz (llenas y vacías).
            Bitmap llena = cargar(context, R.drawable.ic_estrella_llena, 34);
            Bitmap vacia = cargar(context, R.drawable.ic_estrella_vacia, 34);
            float y = 362 + bloque.getHeight() + 10;
            float x = ANCHO / 2f - (3 * 34 + 2 * 8) / 2f;
            for (int i = 1; i <= 3; i++) {
                Bitmap b = i <= estrellas ? llena : vacia;
                if (b != null) c.drawBitmap(b, x, y, null);
                x += 34 + 8;
            }
        }

        // Fecha y frase.
        Locale idioma = context.getResources().getConfiguration().getLocales().get(0);
        String fecha = (TextosButi.enIngles(context)
                ? new SimpleDateFormat("MMMM d, yyyy", Locale.ENGLISH)
                : new SimpleDateFormat("d 'de' MMMM 'de' yyyy", idioma))
                .format(new Date());

        t.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        t.setTextSize(12);
        t.setColor(CAFE);
        c.drawText(context.getString(R.string.cer_lugar_fecha, fecha), ANCHO / 2f, ALTO - 92, t);

        t.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC));
        t.setColor(VERDE);
        c.drawText(context.getString(R.string.t_cada_palabra_que_aprendes_ayuda_a_que_el), ANCHO / 2f, ALTO - 74, t);
    }

    private static void dibujarRombo(Canvas c, Paint p, float cx, float cy, float r) {
        android.graphics.Path rombo = new android.graphics.Path();
        rombo.moveTo(cx, cy - r);
        rombo.lineTo(cx + r, cy);
        rombo.lineTo(cx, cy + r);
        rombo.lineTo(cx - r, cy);
        rombo.close();
        c.drawPath(rombo, p);
    }

    private static String recortar(String texto, TextPaint t, float maximo) {
        if (texto == null || texto.trim().isEmpty()) return "Estudiante de B'ÜTI";
        String s = texto.trim();
        while (t.measureText(s) > maximo && s.length() > 4) s = s.substring(0, s.length() - 2);
        return s.equals(texto.trim()) ? s : s + "…";
    }

    @Nullable
    private static Bitmap cargar(Context context, int recurso, int lado) {
        try {
            // Sirve para imágenes PNG y para dibujos vectoriales.
            android.graphics.drawable.Drawable d =
                    androidx.core.content.ContextCompat.getDrawable(context, recurso);
            if (d == null) return null;
            int w = Math.max(1, d.getIntrinsicWidth());
            int h = Math.max(1, d.getIntrinsicHeight());
            float escala = lado / (float) Math.max(w, h);
            int ancho = Math.round(w * escala);
            int alto = Math.round(h * escala);
            Bitmap b = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888);
            Canvas lienzo = new Canvas(b);
            d.setBounds(0, 0, ancho, alto);
            d.draw(lienzo);
            return b;
        } catch (Exception e) {
            return null;
        }
    }
}