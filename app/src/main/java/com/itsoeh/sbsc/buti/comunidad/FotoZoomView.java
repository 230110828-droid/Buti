package com.itsoeh.sbsc.buti.comunidad;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatImageView;

/**
 * Foto que se ve COMPLETA (sin recortar) y se puede acercar:
 *  - Pellizcar con dos dedos para acercar o alejar.
 *  - Arrastrar para moverla cuando está acercada.
 *  - Doble toque: acerca al doble; otro doble toque regresa.
 */
public class FotoZoomView extends AppCompatImageView {

    private static final float MAXIMO = 5f;

    private final Matrix matriz = new Matrix();
    private final float[] valores = new float[9];

    private float escalaBase = 1f;   // la que hace que la foto quepa completa
    private float zoom = 1f;         // 1 = completa

    private final ScaleGestureDetector pellizco;
    private final GestureDetector gestos;

    public FotoZoomView(@NonNull Context context) {
        this(context, null);
    }

    public FotoZoomView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setScaleType(ScaleType.MATRIX);

        pellizco = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(@NonNull ScaleGestureDetector d) {
                float nuevo = Math.max(1f, Math.min(MAXIMO, zoom * d.getScaleFactor()));
                float f = nuevo / zoom;
                zoom = nuevo;
                matriz.postScale(f, f, d.getFocusX(), d.getFocusY());
                acomodar();
                return true;
            }
        });

        gestos = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onScroll(MotionEvent e1, @NonNull MotionEvent e2, float dx, float dy) {
                if (zoom <= 1f) return false;
                matriz.postTranslate(-dx, -dy);
                acomodar();
                return true;
            }

            @Override
            public boolean onDoubleTap(@NonNull MotionEvent e) {
                if (zoom > 1f) {
                    ajustar();
                } else {
                    zoom = 2.5f;
                    matriz.postScale(2.5f, 2.5f, e.getX(), e.getY());
                    acomodar();
                }
                return true;
            }

            @Override
            public boolean onSingleTapConfirmed(@NonNull MotionEvent e) {
                return performClick();
            }
        });
    }

    @Override
    public void setImageDrawable(@Nullable Drawable drawable) {
        super.setImageDrawable(drawable);
        ajustar();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        ajustar();
    }

    /** Foto completa y centrada. */
    private void ajustar() {
        Drawable d = getDrawable();
        if (d == null || getWidth() == 0 || getHeight() == 0) return;

        float dw = d.getIntrinsicWidth();
        float dh = d.getIntrinsicHeight();
        if (dw <= 0 || dh <= 0) return;

        escalaBase = Math.min(getWidth() / dw, getHeight() / dh);
        zoom = 1f;

        matriz.reset();
        matriz.postScale(escalaBase, escalaBase);
        matriz.postTranslate((getWidth() - dw * escalaBase) / 2f, (getHeight() - dh * escalaBase) / 2f);
        setImageMatrix(matriz);
    }

    /** Evita que la foto se salga de la pantalla o deje huecos al moverla. */
    private void acomodar() {
        Drawable d = getDrawable();
        if (d == null) return;

        RectF r = new RectF(0, 0, d.getIntrinsicWidth(), d.getIntrinsicHeight());
        matriz.mapRect(r);

        float dx = 0, dy = 0;

        if (r.width() <= getWidth()) dx = (getWidth() - r.width()) / 2f - r.left;
        else if (r.left > 0) dx = -r.left;
        else if (r.right < getWidth()) dx = getWidth() - r.right;

        if (r.height() <= getHeight()) dy = (getHeight() - r.height()) / 2f - r.top;
        else if (r.top > 0) dy = -r.top;
        else if (r.bottom < getHeight()) dy = getHeight() - r.bottom;

        matriz.postTranslate(dx, dy);
        matriz.getValues(valores);
        setImageMatrix(matriz);
    }

    @Override
    public boolean onTouchEvent(MotionEvent evento) {
        pellizco.onTouchEvent(evento);
        gestos.onTouchEvent(evento);
        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
