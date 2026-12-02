package com.itsoeh.sbsc.buti;

import android.app.Activity;
import android.app.Application;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.util.DisplayMetrics;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentContainerView;
import androidx.fragment.app.FragmentManager;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Diseño adaptable para tablets (y celulares acostados) · B'ÜTI
 *
 * En pantallas anchas:
 *  - El FONDO (imagen, velo, cenefas) ocupa TODA la pantalla.
 *  - El CONTENIDO (tarjetas, textos, listas) queda en una columna centrada
 *    de máximo 680 dp, para que no se estire de lado a lado.
 *  - En Login, Registro, Recuperar, etc. (tablet) el contenido queda
 *    también centrado de arriba a abajo, no pegado arriba.
 *  - Los diálogos tienen un ancho máximo.
 *
 *  - En tablets TODO se ve un poco más grande (letras, imágenes, botones),
 *    como un celular grande, en lugar de verse diminuto.
 *  - Personajes, logos, ilustraciones y barras de carga se ven 60 % extra en tablet.
 *  - Cenefas: en celular se usa la imagen original (ic_margen_otomi_verde).
 *    En tablet se usa ic_cenefa_repetible, repetida a lo ancho sin estirarse.
 *
 * En ButiApp.onCreate():  PantallaButi.instalar(this);
 *
 * Y en las pantallas, igual que antes:
 *   PantallaButi.centrarActividad(this);              // en cada Activity
 *   PantallaButi.centrar(findViewById(R.id.nav_host)); // en MainActivity (fragments)
 */
public final class PantallaButi {

    /** Ancho máximo del contenido (dp). */
    private static final int ANCHO_CONTENIDO_DP = 680;

    /** Ancho máximo de las ventanas emergentes (dp). */
    private static final int ANCHO_DIALOGO_DP = 560;

    /** Vistas ya ajustadas (para no repetir). */
    private static final Set<View> ajustadas =
            Collections.newSetFromMap(new WeakHashMap<>());

    /** Activities que ya escuchan sus fragments. */
    private static final Set<FragmentActivity> escuchando =
            Collections.newSetFromMap(new WeakHashMap<>());

    /** Cuánto se agranda la app en tablets (máximo). */
    private static final float ESCALA_MAXIMA = 1.35f;

    /** Ancho (dp) a partir del cual se empieza a agrandar. */
    private static final float ANCHO_BASE_DP = 600f;

    private PantallaButi() {
    }

    // =========================================================
    // ESCALA EN TABLETS (se instala una vez en ButiApp)
    // =========================================================

    /**
     * En tablets agranda toda la app de forma pareja (como un celular grande).
     * En celulares no cambia nada.
     */
    public static void instalar(Application app) {

        app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {

            @Override
            public void onActivityPreCreated(@NonNull Activity a, @Nullable Bundle b) {
                escalar(a);
            }

            @Override
            public void onActivityCreated(@NonNull Activity a, @Nullable Bundle b) {
                escalar(a);   // Android 8 y 9 (no tienen onActivityPreCreated)
            }

            @Override
            public void onActivityStarted(@NonNull Activity a) {
                vigilarPantalla(a);
            }

            @Override
            public void onActivityResumed(@NonNull Activity a) {
                escalar(a);   // por si Android regresó la escala original
            }

            @Override
            public void onActivityPaused(@NonNull Activity a) {
            }

            @Override
            public void onActivityStopped(@NonNull Activity a) {
            }

            @Override
            public void onActivitySaveInstanceState(@NonNull Activity a, @NonNull Bundle b) {
            }

            @Override
            public void onActivityDestroyed(@NonNull Activity a) {
            }
        });
    }

    /** 1.0 en celular; en tablet, de 1.0 a 1.35 según el tamaño. */
    private static float factor() {
        int lado = Resources.getSystem().getConfiguration().smallestScreenWidthDp;
        if (lado < 600) return 1f;
        return Math.min(ESCALA_MAXIMA, Math.max(1f, lado / ANCHO_BASE_DP));
    }

    private static void escalar(Activity a) {

        float factor = factor();
        if (factor <= 1f) return;

        DisplayMetrics sistema = Resources.getSystem().getDisplayMetrics();
        DisplayMetrics m = a.getResources().getDisplayMetrics();

        float densidad = sistema.density * factor;
        if (m.density == densidad) return;

        // Respeta el tamaño de letra elegido (Configuración y del celular).
        float letra = m.density == 0 ? 1f : m.scaledDensity / m.density;

        m.density = densidad;
        m.scaledDensity = densidad * letra;
        m.densityDpi = Math.round(densidad * DisplayMetrics.DENSITY_DEFAULT);
    }

    // =========================================================
    // CENEFAS EN TABLET (ic_cenefa_repetible repetida a lo ancho)
    // =========================================================

    /** Cuánto más grandes se ven las ilustraciones (personajes, logos) en tablet. */
    private static final float EXTRA_ILUSTRACION = 1.6f;

    /** Una imagen cuenta como ilustración si mide al menos esto (dp). */
    private static final int MIN_ILUSTRACION_DP = 90;

    /** Activities que ya se vigilan. */
    private static final Set<Activity> vigiladas =
            Collections.newSetFromMap(new WeakHashMap<>());

    /** Ilustraciones ya agrandadas. */
    private static final Set<View> agrandadas =
            Collections.newSetFromMap(new WeakHashMap<>());

    /**
     * Revisa TODA la pantalla cada vez que se acomoda (splash, menú lateral,
     * fragments que se abren después, etc.): cambia las cenefas y agranda las
     * ilustraciones nuevas. Lo que ya se ajustó no se vuelve a tocar.
     */
    private static void vigilarPantalla(Activity a) {

        if (!esTablet(a) || vigiladas.contains(a)) return;
        vigiladas.add(a);

        View decor = a.getWindow().getDecorView();
        repetirCenefas(decor);
        decor.getViewTreeObserver().addOnGlobalLayoutListener(() -> repetirCenefas(decor));
    }

    /** Para ventanas emergentes: PantallaButi.cenefas(dialogo). */
    public static void cenefas(@Nullable android.app.Dialog dialogo) {
        if (dialogo == null || dialogo.getWindow() == null) return;
        if (!esTablet(dialogo.getContext())) return;
        repetirCenefas(dialogo.getWindow().getDecorView());
    }

    /**
     * Personajes, logos e ilustraciones grandes (90 dp o más) se ven 60 % más
     * grandes en tablet. Los íconos chicos no cambian. Si la imagen está dentro
     * de una caja de tamaño fijo, no se toca (para no salirse de la caja).
     */
    private static void agrandarIlustracion(ImageView img) {

        if (agrandadas.contains(img)) return;

        ViewGroup.LayoutParams lp = img.getLayoutParams();
        if (lp == null) return;

        boolean anchoFijo = lp.width > 0;
        boolean altoFijo = lp.height > 0;
        if (!anchoFijo && !altoFijo) return;

        int minimo = dp(img.getContext(), MIN_ILUSTRACION_DP);
        if ((anchoFijo ? lp.width : 0) < minimo && (altoFijo ? lp.height : 0) < minimo) return;

        if (img.getParent() instanceof ViewGroup) {
            ViewGroup.LayoutParams caja = ((ViewGroup) img.getParent()).getLayoutParams();
            if (caja != null && ((anchoFijo && caja.width > 0) || (altoFijo && caja.height > 0))) {
                agrandadas.add(img);   // dentro de caja fija: se deja igual
                return;
            }
        }

        agrandadas.add(img);
        if (anchoFijo) lp.width = Math.round(lp.width * EXTRA_ILUSTRACION);
        if (altoFijo) lp.height = Math.round(lp.height * EXTRA_ILUSTRACION);
        img.setLayoutParams(lp);
    }

    /** Barras de carga/avance con ancho fijo (como la del splash): más largas y gruesas. */
    private static void agrandarBarra(android.widget.ProgressBar barra) {

        if (agrandadas.contains(barra)) return;
        agrandadas.add(barra);

        ViewGroup.LayoutParams lp = barra.getLayoutParams();
        if (lp == null || lp.width <= 0) return;   // solo las de ancho fijo
        if (lp.width < dp(barra.getContext(), MIN_ILUSTRACION_DP)) return;

        lp.width = Math.round(lp.width * EXTRA_ILUSTRACION);
        if (lp.height > 0) lp.height = Math.round(lp.height * EXTRA_ILUSTRACION);
        barra.setLayoutParams(lp);
    }

    private static void repetirCenefas(View vista) {

        if (vista instanceof android.widget.ProgressBar) {
            agrandarBarra((android.widget.ProgressBar) vista);
            return;
        }

        if (vista instanceof ImageView) {
            repetirCenefa((ImageView) vista);
            agrandarIlustracion((ImageView) vista);
            return;
        }

        if (vista instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) vista;
            for (int i = 0; i < g.getChildCount(); i++) repetirCenefas(g.getChildAt(i));
        }
    }

    /** Cenefa = imagen estirada (fitXY), a todo lo ancho y bajita. */
    private static void repetirCenefa(ImageView img) {

        if (ajustadas.contains(img)) return;
        if (img.getScaleType() != ImageView.ScaleType.FIT_XY) return;

        ViewGroup.LayoutParams lp = img.getLayoutParams();
        if (lp == null || lp.width != ViewGroup.LayoutParams.MATCH_PARENT) return;
        if (lp.height <= 0 || lp.height > dp(img.getContext(), 100)) return;

        Context c = img.getContext();

        // Pedazo de bordado que se repite sin cortes (res/drawable/ic_cenefa_repetible.png).
        Bitmap pedazo = BitmapFactory.decodeResource(c.getResources(), R.drawable.ic_cenefa_repetible);
        if (pedazo == null || pedazo.getHeight() == 0) return;

        ajustadas.add(img);

        int alto = lp.height;
        int ancho = Math.max(1, Math.round(pedazo.getWidth() * (alto / (float) pedazo.getHeight())));

        BitmapDrawable mosaico = new BitmapDrawable(c.getResources(),
                Bitmap.createScaledBitmap(pedazo, ancho, alto, true));
        mosaico.setTileModeX(Shader.TileMode.REPEAT);

        img.setImageDrawable(null);
        img.setBackground(mosaico);
    }

    /** true en tablets (pantalla de 600 dp o más en su lado corto). */
    public static boolean esTablet(Context context) {
        return context.getResources().getConfiguration().smallestScreenWidthDp >= 600;
    }

    /** true si la pantalla es más ancha que la columna de contenido. */
    public static boolean esAncha(Context context) {
        Configuration c = context.getResources().getConfiguration();
        return c.screenWidthDp > ANCHO_CONTENIDO_DP;
    }

    // =========================================================
    // USO DESDE LAS PANTALLAS
    // =========================================================

    /** Ajusta toda la pantalla de una Activity (Login, Registro, etc.). */
    public static void centrarActividad(Activity actividad) {
        ViewGroup raiz = actividad.findViewById(android.R.id.content);
        if (raiz != null && raiz.getChildCount() > 0) {
            adaptar(raiz.getChildAt(0), esTablet(actividad));
        }
    }

    /**
     * Ajusta una vista. Si es el contenedor de fragments (nav_host),
     * ajusta cada pantalla (fragment) cuando se abre.
     */
    public static void centrar(View vista) {

        if (vista == null) return;

        if (vista instanceof FragmentContainerView) {
            FragmentActivity actividad = actividad(vista.getContext());
            if (actividad != null) {
                escucharFragments(actividad);
                return;
            }
        }

        adaptar(vista, false);
    }

    // =========================================================
    // FRAGMENTS
    // =========================================================

    private static void escucharFragments(FragmentActivity actividad) {

        if (escuchando.contains(actividad)) return;
        escuchando.add(actividad);

        actividad.getSupportFragmentManager().registerFragmentLifecycleCallbacks(
                new FragmentManager.FragmentLifecycleCallbacks() {
                    @Override
                    public void onFragmentViewCreated(@NonNull FragmentManager fm,
                                                      @NonNull Fragment f,
                                                      @NonNull View v,
                                                      @Nullable Bundle estado) {

                        // Ni las ventanas emergentes ni el contenedor de navegación.
                        if (f instanceof DialogFragment) return;
                        if (v instanceof FragmentContainerView) return;

                        adaptar(v, false);
                    }
                }, true);

        // Las que ya estaban abiertas antes de empezar a escuchar.
        adaptarAbiertos(actividad.getSupportFragmentManager());
    }

    private static void adaptarAbiertos(FragmentManager fm) {
        for (Fragment f : fm.getFragments()) {
            View v = f.getView();
            if (v != null && !(f instanceof DialogFragment) && !(v instanceof FragmentContainerView)) {
                adaptar(v, false);
            }
            if (f.isAdded()) adaptarAbiertos(f.getChildFragmentManager());
        }
    }

    @Nullable
    private static FragmentActivity actividad(Context context) {
        while (context instanceof ContextWrapper) {
            if (context instanceof FragmentActivity) return (FragmentActivity) context;
            context = ((ContextWrapper) context).getBaseContext();
        }
        return null;
    }

    // =========================================================
    // CÓMO SE AJUSTA UNA PANTALLA
    // =========================================================

    /**
     * Busca el contenido y lo centra, dejando el fondo de lado a lado:
     *  - ScrollView → se centra lo que tiene adentro.
     *  - Lista (RecyclerView, ListView) → se centran sus elementos.
     *  - Si hay fondos o cenefas (imágenes a todo lo ancho) → se saltan
     *    y se sigue buscando en lo demás.
     *  - Si no, se centra el contenedor completo.
     */
    private static void adaptar(View vista, boolean centrarVertical) {

        if (vista == null) return;

        if (vista instanceof ScrollView || vista instanceof NestedScrollView) {
            ViewGroup scroll = (ViewGroup) vista;
            if (scroll.getChildCount() > 0) {
                View contenido = scroll.getChildAt(0);
                ponerColumna(contenido);
                if (centrarVertical && esTablet(vista.getContext())) {
                    centrarDeArribaAAbajo(scroll, contenido);
                }
            }
            return;
        }

        if (esLista(vista)) {
            ((ViewGroup) vista).setClipToPadding(false);
            ponerColumna(vista);
            return;
        }

        if (vista instanceof ViewGroup && tieneFondo((ViewGroup) vista)) {
            ViewGroup grupo = (ViewGroup) vista;
            for (int i = 0; i < grupo.getChildCount(); i++) {
                View hijo = grupo.getChildAt(i);
                if (esFondo(hijo)) continue;
                if (hijo instanceof ViewGroup) {
                    adaptar(hijo, centrarVertical);
                } else {
                    ponerColumna(hijo);
                }
            }
            return;
        }

        ponerColumna(vista);
    }

    private static boolean esLista(View v) {
        return v instanceof AbsListView
                || v.getClass().getName().contains("RecyclerView");
    }

    /** ¿Tiene adentro alguna imagen de fondo o cenefa a todo lo ancho? */
    private static boolean tieneFondo(ViewGroup grupo) {
        for (int i = 0; i < grupo.getChildCount(); i++) {
            if (esFondo(grupo.getChildAt(i))) return true;
        }
        return false;
    }

    /** Imagen (o capa) decorativa que ocupa todo el ancho: fondo, velo o cenefa. */
    private static boolean esFondo(View v) {
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (lp == null) return false;

        if (lp.width == ViewGroup.LayoutParams.MATCH_PARENT) {
            if (v instanceof ImageView) return true;
            return v.getClass() == View.class;   // capa de color (velo)
        }

        // En ConstraintLayout el "todo lo ancho" se escribe 0dp: solo cuenta
        // si es una imagen recortada/estirada (fondos y cenefas).
        if (lp.width == 0 && v instanceof ImageView
                && v.getParent() != null
                && v.getParent().getClass().getName().contains("ConstraintLayout")) {
            ImageView.ScaleType tipo = ((ImageView) v).getScaleType();
            return tipo == ImageView.ScaleType.CENTER_CROP || tipo == ImageView.ScaleType.FIT_XY;
        }

        return false;
    }

    /** En tablet: si el contenido es más corto que la pantalla, queda en medio. */
    private static void centrarDeArribaAAbajo(ViewGroup scroll, View contenido) {

        if (scroll instanceof ScrollView) ((ScrollView) scroll).setFillViewport(true);
        if (scroll instanceof NestedScrollView) ((NestedScrollView) scroll).setFillViewport(true);

        if (contenido instanceof LinearLayout) {
            LinearLayout columna = (LinearLayout) contenido;
            int horizontal = columna.getGravity() & Gravity.HORIZONTAL_GRAVITY_MASK;
            if (horizontal == 0) horizontal = Gravity.START;
            columna.setGravity(horizontal | Gravity.CENTER_VERTICAL);
        }
    }

    /**
     * Márgenes a los lados para que el contenido mida máximo 680 dp.
     * Respeta el padding que ya tenía y se recalcula si cambia el tamaño
     * (por ejemplo, al girar la tablet).
     */
    private static void ponerColumna(View vista) {

        if (vista == null || ajustadas.contains(vista)) return;
        ajustadas.add(vista);

        final int izquierdaOriginal = vista.getPaddingLeft();
        final int derechaOriginal = vista.getPaddingRight();

        vista.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) ->
                v.post(() -> aplicar(v, v.getWidth(), izquierdaOriginal, derechaOriginal)));

        if (vista.getWidth() > 0) aplicar(vista, vista.getWidth(), izquierdaOriginal, derechaOriginal);
    }

    private static void aplicar(View v, int ancho, int izqOriginal, int derOriginal) {

        int maximo = dp(v.getContext(), ANCHO_CONTENIDO_DP);
        int extra = ancho > maximo ? (ancho - maximo) / 2 : 0;

        int izquierda = izqOriginal + extra;
        int derecha = derOriginal + extra;

        // Solo cambia si hace falta, así que no se repite sin fin.
        if (v.getPaddingLeft() != izquierda || v.getPaddingRight() != derecha) {
            v.setPadding(izquierda, v.getPaddingTop(), derecha, v.getPaddingBottom());
        }
    }

    // =========================================================
    // DIÁLOGOS
    // =========================================================

    /**
     * Ancho para Window.setLayout de un diálogo:
     * en celular ocupa todo el ancho; en pantallas anchas, máximo 560 dp.
     */
    public static int anchoDialogo(Context context) {
        int pantalla = context.getResources().getDisplayMetrics().widthPixels;
        int maximo = dp(context, ANCHO_DIALOGO_DP);
        return pantalla > maximo ? maximo : ViewGroup.LayoutParams.MATCH_PARENT;
    }

    /** Igual, pero en celular usa una fracción del ancho (por ejemplo 0.88). */
    public static int anchoDialogo(Context context, float fraccion) {
        int pantalla = context.getResources().getDisplayMetrics().widthPixels;
        return Math.min((int) (pantalla * fraccion), dp(context, ANCHO_DIALOGO_DP));
    }

    private static int dp(Context context, int valor) {
        return (int) (valor * context.getResources().getDisplayMetrics().density);
    }
}