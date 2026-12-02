package com.itsoeh.sbsc.buti.juegos;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.itsoeh.sbsc.buti.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Tablero de la sopa de letras.
 * Dibuja las letras (cada casilla puede tener una letra con diéresis o subrayado),
 * deja seleccionar con el dedo en línea recta (horizontal, vertical o diagonal)
 * y pinta las palabras ya encontradas.
 */
public class SopaLetrasView extends View {

    public interface AlSeleccionar {
        /** Devuelve true si la selección era una palabra (se queda pintada). */
        boolean seleccion(int filaInicio, int colInicio, int filaFin, int colFin);
    }

    private static class Marca {
        final int f1, c1, f2, c2, color;

        Marca(int f1, int c1, int f2, int c2, int color) {
            this.f1 = f1;
            this.c1 = c1;
            this.f2 = f2;
            this.c2 = c2;
            this.color = color;
        }
    }

    private String[][] letras = new String[0][0];
    private int filas = 0;
    private int columnas = 0;

    private final List<Marca> encontradas = new ArrayList<>();

    private final Paint pintaLetra = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pintaLinea = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pintaPista = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float tamCelda;
    private float margenX;
    private float margenY;

    // Selección en curso
    private boolean seleccionando = false;
    private int selF1, selC1, selF2, selC2;

    // Pista: una casilla que brilla un momento
    private int pistaF = -1, pistaC = -1;

    @Nullable
    private AlSeleccionar alSeleccionar;

    public SopaLetrasView(Context context) {
        super(context);
        iniciar();
    }

    public SopaLetrasView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        iniciar();
    }

    public SopaLetrasView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        iniciar();
    }

    private void iniciar() {
        pintaLetra.setTextAlign(Paint.Align.CENTER);
        pintaLetra.setTypeface(Typeface.DEFAULT_BOLD);
        pintaLetra.setColor(ContextCompat.getColor(getContext(), R.color.buti_titulo));

        pintaLinea.setStyle(Paint.Style.STROKE);
        pintaLinea.setStrokeCap(Paint.Cap.ROUND);

        pintaPista.setStyle(Paint.Style.FILL);
        pintaPista.setColor(ContextCompat.getColor(getContext(), R.color.buti_dorado));
        pintaPista.setAlpha(110);
    }

    // ------------------------------------------------
    // API
    // ------------------------------------------------

    public void setTablero(@NonNull String[][] tablero) {
        letras = tablero;
        filas = tablero.length;
        columnas = filas == 0 ? 0 : tablero[0].length;
        encontradas.clear();
        seleccionando = false;
        pistaF = -1;
        pistaC = -1;
        calcularMedidas(getWidth(), getHeight());
        invalidate();
    }

    public void setAlSeleccionar(@Nullable AlSeleccionar escucha) {
        alSeleccionar = escucha;
    }

    public void marcarEncontrada(int f1, int c1, int f2, int c2, int color) {
        encontradas.add(new Marca(f1, c1, f2, c2, color));
        invalidate();
    }

    public void mostrarPista(int fila, int columna) {
        pistaF = fila;
        pistaC = columna;
        invalidate();
        postDelayed(() -> {
            pistaF = -1;
            pistaC = -1;
            invalidate();
        }, 1600);
    }

    // ------------------------------------------------
    // MEDIDAS
    // ------------------------------------------------

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        // Siempre cuadrado: el lado es el ancho disponible (o el alto, si es menor).
        int ancho = MeasureSpec.getSize(widthMeasureSpec);
        int alto = MeasureSpec.getSize(heightMeasureSpec);
        int modoAlto = MeasureSpec.getMode(heightMeasureSpec);

        int lado = ancho;
        if (modoAlto != MeasureSpec.UNSPECIFIED && alto > 0) lado = Math.min(ancho, alto);

        setMeasuredDimension(lado, lado);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        calcularMedidas(w, h);
    }

    private void calcularMedidas(int w, int h) {
        if (filas == 0 || columnas == 0 || w == 0 || h == 0) return;

        int padH = getPaddingLeft() + getPaddingRight();
        int padV = getPaddingTop() + getPaddingBottom();

        tamCelda = Math.min((w - padH) / (float) columnas, (h - padV) / (float) filas);
        margenX = getPaddingLeft() + ((w - padH) - tamCelda * columnas) / 2f;
        margenY = getPaddingTop() + ((h - padV) - tamCelda * filas) / 2f;

        pintaLetra.setTextSize(tamCelda * 0.52f);
        pintaLinea.setStrokeWidth(tamCelda * 0.78f);
    }

    // ------------------------------------------------
    // DIBUJO
    // ------------------------------------------------

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (filas == 0 || tamCelda <= 0) return;

        // Palabras encontradas
        for (Marca m : encontradas) {
            pintaLinea.setColor(m.color);
            pintaLinea.setAlpha(120);
            canvas.drawLine(cx(m.c1), cy(m.f1), cx(m.c2), cy(m.f2), pintaLinea);
        }

        // Pista
        if (pistaF >= 0 && pistaC >= 0) {
            canvas.drawCircle(cx(pistaC), cy(pistaF), tamCelda * 0.45f, pintaPista);
        }

        // Selección en curso
        if (seleccionando) {
            pintaLinea.setColor(ContextCompat.getColor(getContext(), R.color.buti_acento));
            pintaLinea.setAlpha(140);
            canvas.drawLine(cx(selC1), cy(selF1), cx(selC2), cy(selF2), pintaLinea);
        }

        // Letras
        Paint.FontMetrics fm = pintaLetra.getFontMetrics();
        float ajuste = (fm.ascent + fm.descent) / 2f;

        for (int f = 0; f < filas; f++) {
            for (int c = 0; c < columnas; c++) {
                String l = letras[f][c];
                if (l == null) continue;
                canvas.drawText(l, cx(c), cy(f) - ajuste, pintaLetra);
            }
        }
    }

    private float cx(int columna) {
        return margenX + columna * tamCelda + tamCelda / 2f;
    }

    private float cy(int fila) {
        return margenY + fila * tamCelda + tamCelda / 2f;
    }

    // ------------------------------------------------
    // TOQUE
    // ------------------------------------------------

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (filas == 0 || tamCelda <= 0 || !isEnabled()) return false;

        int col = clamp((int) ((event.getX() - margenX) / tamCelda), columnas);
        int fil = clamp((int) ((event.getY() - margenY) / tamCelda), filas);

        switch (event.getActionMasked()) {

            case MotionEvent.ACTION_DOWN:
                // Que el ScrollView no se robe el gesto.
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                seleccionando = true;
                selF1 = fil;
                selC1 = col;
                selF2 = fil;
                selC2 = col;
                invalidate();
                return true;

            case MotionEvent.ACTION_MOVE:
                if (!seleccionando) return false;
                ajustarFin(fil, col);
                invalidate();
                return true;

            case MotionEvent.ACTION_UP:
                if (!seleccionando) return false;
                ajustarFin(fil, col);
                seleccionando = false;
                if (alSeleccionar != null && (selF1 != selF2 || selC1 != selC2)) {
                    alSeleccionar.seleccion(selF1, selC1, selF2, selC2);
                }
                invalidate();
                performClick();
                return true;

            case MotionEvent.ACTION_CANCEL:
                seleccionando = false;
                invalidate();
                return true;
        }

        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    /** Lleva el final a la línea recta más cercana (horizontal, vertical o diagonal). */
    private void ajustarFin(int fil, int col) {
        int df = fil - selF1;
        int dc = col - selC1;
        int af = Math.abs(df);
        int ac = Math.abs(dc);

        if (af == 0 || ac == 0 || af == ac) {
            selF2 = fil;
            selC2 = col;
            return;
        }

        if (af > ac * 2) {          // casi vertical
            selF2 = fil;
            selC2 = selC1;
        } else if (ac > af * 2) {   // casi horizontal
            selF2 = selF1;
            selC2 = col;
        } else {                    // diagonal
            int largo = Math.max(af, ac);
            int pf = selF1 + Integer.signum(df) * largo;
            int pc = selC1 + Integer.signum(dc) * largo;
            // Si se sale del tablero, se recorta igual en ambos ejes.
            while ((pf < 0 || pf >= filas || pc < 0 || pc >= columnas) && largo > 0) {
                largo--;
                pf = selF1 + Integer.signum(df) * largo;
                pc = selC1 + Integer.signum(dc) * largo;
            }
            selF2 = pf;
            selC2 = pc;
        }
    }

    private static int clamp(int v, int max) {
        return Math.max(0, Math.min(max - 1, v));
    }
}
