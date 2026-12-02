package com.itsoeh.sbsc.buti.juegos;

import android.content.res.ColorStateList;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.button.MaterialButton;
import com.itsoeh.sbsc.buti.R;
import com.itsoeh.sbsc.buti.ResultadoButi;
import com.itsoeh.sbsc.buti.SonidosJuego;
import com.itsoeh.sbsc.buti.TextoConIconos;
import com.itsoeh.sbsc.buti.TextosButi;
import com.itsoeh.sbsc.buti.vocabulario.VocabularioNube;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Sopa de letras · B'ÜTI
 *
 * Tablero de 10 × 10 con 6 palabras en hñähñu de una categoría.
 * Debajo se ve cada palabra con su significado en español.
 * 10 puntos por palabra y 20 extra al encontrarlas todas.
 * Los puntos se guardan con ResultadoButi (cuenta para la racha).
 */
public class SopaLetrasFragment extends Fragment {

    private static final int TAMANO = 10;
    private static final int PALABRAS_POR_SOPA = 6;
    private static final int MIN_PALABRAS = 3;
    private static final int PISTAS = 3;
    private static final int PUNTOS_POR_PALABRA = 10;
    private static final int BONO_COMPLETA = 20;

    /** Direcciones: derecha, abajo, diagonal abajo, diagonal arriba. */
    private static final int[][] DIRECCIONES = {{0, 1}, {1, 0}, {1, 1}, {-1, 1}};

    /** Letras de relleno del alfabeto hñähñu. */
    private static final String[] RELLENO = {
            "A", "Ä", "B", "D", "E", "Ë", "F", "G", "H", "I", "J", "K", "M",
            "N", "Ñ", "O", "Ö", "P", "R", "S", "T", "U", "Ü", "X", "Y", "Z"
    };

    // ---------- Vistas ----------
    private View layoutSeleccion;
    private View layoutPartida;
    private GridLayout gridCategorias;
    private GridLayout gridPalabras;
    private SopaLetrasView tablero;
    private TextView txtTiempo;
    private TextView txtPuntos;
    private TextView txtEncontradas;
    private TextView txtMensaje;
    private TextView txtEtiqueta;
    private ImageView imgPersonaje;
    private MaterialButton btnPista;

    // ---------- Estado ----------
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random azar = new Random();
    private final List<Palabra> palabras = new ArrayList<>();

    private Runnable reloj;
    private int segundos;
    private int puntos;
    private int encontradas;
    private int pistas;
    private boolean jugando = false;

    /** null = todas mezcladas. */
    @Nullable
    private String claveActual;

    private int[] coloresMarca;
    private String[][] tableroActual;

    /** Una palabra escondida en el tablero. */
    private static class Palabra {
        String categoria;      // nombre para mostrar (para el audio)
        String espanol;
        String hnahnu;
        List<String> letras;   // cada letra ya en mayúscula (puede traer diéresis/subrayado)
        int fila, col, df, dc; // dónde quedó
        boolean encontrada;
        View vista;
    }

    public SopaLetrasFragment() {
        super(R.layout.fragment_sopa_letras);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        SonidosJuego.preparar(requireContext());

        layoutSeleccion = view.findViewById(R.id.layoutSeleccionSopa);
        layoutPartida = view.findViewById(R.id.layoutPartidaSopa);
        gridCategorias = view.findViewById(R.id.gridCategoriasSopa);
        gridPalabras = view.findViewById(R.id.gridPalabrasSopa);
        tablero = view.findViewById(R.id.tableroSopa);
        txtTiempo = view.findViewById(R.id.txtTiempoSopa);
        txtPuntos = view.findViewById(R.id.txtPuntosSopa);
        txtEncontradas = view.findViewById(R.id.txtEncontradasSopa);
        txtMensaje = view.findViewById(R.id.txtMensajeSopa);
        txtEtiqueta = view.findViewById(R.id.txtEtiquetaSopa);
        imgPersonaje = view.findViewById(R.id.imgPersonajeSopa);
        btnPista = view.findViewById(R.id.btnPistaSopa);

        coloresMarca = new int[]{
                color(R.color.buti_verde),
                color(R.color.nivel_rosa),
                color(R.color.buti_dorado),
                color(R.color.nivel_verde),
                color(R.color.buti_naranja),
                color(R.color.buti_acento)
        };

        // Si ya pusiste tu icono de punto de cruz, se usa en el banner.
        int icono = TextoConIconos.recurso(requireContext(), "ic_juego_sopa");
        if (icono != 0) {
            ImageView banner = view.findViewById(R.id.imgBannerSopa);
            banner.setImageResource(icono);
        }

        view.findViewById(R.id.btnVolverSopa).setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());

        view.findViewById(R.id.btnMezclaSopa).setOnClickListener(v -> iniciarPartida(null));
        view.findViewById(R.id.btnNuevaSopa).setOnClickListener(v -> mostrarCategorias());
        btnPista.setOnClickListener(v -> darPista());

        tablero.setAlSeleccionar(this::revisarSeleccion);

        crearCategorias();
        mostrarCategorias();
    }

    // ------------------------------------------------
    // CATEGORÍAS
    // ------------------------------------------------

    private void crearCategorias() {

        gridCategorias.removeAllViews();

        for (int i = 0; i < VocabularioNube.CATEGORIAS.length; i++) {

            String clave = VocabularioNube.CATEGORIAS[i];
            String nombre = VocabularioNube.NOMBRES[i];

            if (candidatas(clave).size() < MIN_PALABRAS) continue;

            LinearLayout boton = new LinearLayout(requireContext());
            boton.setOrientation(LinearLayout.VERTICAL);
            boton.setGravity(Gravity.CENTER);
            boton.setBackgroundResource(R.drawable.bg_reto_tarjeta);
            boton.setElevation(dp(2));
            boton.setPadding(dp(8), dp(10), dp(8), dp(10));
            boton.setClickable(true);
            boton.setFocusable(true);

            ImageView imagen = new ImageView(requireContext());
            int recurso = TextoConIconos.recurso(requireContext(), "img_cat_" + clave);
            imagen.setImageResource(recurso != 0 ? recurso : R.drawable.ic_libro2);
            imagen.setScaleType(ImageView.ScaleType.FIT_CENTER);
            imagen.setBackgroundResource(R.drawable.bg_icono_reto);
            imagen.setPadding(dp(4), dp(4), dp(4), dp(4));
            boton.addView(imagen, new LinearLayout.LayoutParams(dp(56), dp(56)));

            TextView texto = new TextView(requireContext());
            texto.setText(TextosButi.categoria(requireContext(), nombre));
            texto.setTextColor(color(R.color.buti_titulo));
            texto.setTextSize(15);
            texto.setTypeface(null, Typeface.BOLD);
            texto.setGravity(Gravity.CENTER);
            texto.setPadding(0, dp(6), 0, 0);
            boton.addView(texto);

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = dp(112);
            params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            params.setMargins(dp(5), dp(5), dp(5), dp(5));

            boton.setOnClickListener(v -> iniciarPartida(clave));
            gridCategorias.addView(boton, params);
        }
    }

    private void mostrarCategorias() {
        detenerReloj();
        SonidosJuego.detener();
        jugando = false;

        txtEtiqueta.setText(getString(R.string.t_juego_de_palabras));
        imgPersonaje.setImageResource(R.drawable.ic_colibri_feliz);

        layoutSeleccion.setVisibility(View.VISIBLE);
        layoutPartida.setVisibility(View.GONE);
    }

    // ------------------------------------------------
    // PALABRAS QUE SÍ CABEN EN LA SOPA
    // ------------------------------------------------

    /** Palabras de una categoría (o de todas) que se pueden usar. */
    private List<Palabra> candidatas(@Nullable String clave) {

        List<Palabra> lista = new ArrayList<>();

        for (int i = 0; i < VocabularioNube.CATEGORIAS.length; i++) {

            String c = VocabularioNube.CATEGORIAS[i];
            if (clave != null && !clave.equals(c)) continue;

            String[][] datos = VocabularioNube.arreglo(c);
            if (datos == null) continue;

            for (String[] d : datos) {
                if (d == null || d.length < 2 || d[0] == null || d[1] == null) continue;

                List<String> letras = separarLetras(d[1]);
                if (letras == null) continue;
                if (letras.size() < 3 || letras.size() > TAMANO) continue;
                if (yaEsta(lista, letras)) continue;

                Palabra p = new Palabra();
                p.categoria = VocabularioNube.NOMBRES[i];
                p.espanol = d[0].trim();
                p.hnahnu = d[1].trim();
                p.letras = letras;
                lista.add(p);
            }
        }

        return lista;
    }

    /**
     * Separa la palabra en letras. Las marcas (diéresis, subrayado) se quedan
     * pegadas a su vocal. Si trae espacios, apóstrofos u otros signos, no se usa.
     */
    @Nullable
    private static List<String> separarLetras(String palabra) {

        String texto = Normalizer.normalize(palabra.trim(), Normalizer.Form.NFC)
                .toUpperCase(new Locale("es", "MX"));

        List<String> letras = new ArrayList<>();
        int i = 0;

        while (i < texto.length()) {

            int cp = texto.codePointAt(i);
            int tipo = Character.getType(cp);
            boolean marca = tipo == Character.NON_SPACING_MARK
                    || tipo == Character.COMBINING_SPACING_MARK
                    || tipo == Character.ENCLOSING_MARK;

            if (marca) {
                if (letras.isEmpty()) return null;
                int ultima = letras.size() - 1;
                letras.set(ultima, letras.get(ultima) + new String(Character.toChars(cp)));
            } else if (Character.isLetter(cp)) {
                letras.add(new String(Character.toChars(cp)));
            } else {
                return null;
            }

            i += Character.charCount(cp);
        }

        return letras;
    }

    private static boolean yaEsta(List<Palabra> lista, List<String> letras) {
        String unida = String.join("", letras);
        for (Palabra p : lista) if (String.join("", p.letras).equals(unida)) return true;
        return false;
    }

    // ------------------------------------------------
    // PARTIDA
    // ------------------------------------------------

    private void iniciarPartida(@Nullable String clave) {

        List<Palabra> lista = candidatas(clave);

        if (lista.size() < MIN_PALABRAS) {
            txtMensaje.setText("");
            return;
        }

        claveActual = clave;
        Collections.shuffle(lista, azar);

        // Primero las largas: así caben mejor.
        List<Palabra> elegidas = new ArrayList<>(lista.subList(0, Math.min(PALABRAS_POR_SOPA, lista.size())));
        Collections.sort(elegidas, (a, b) -> b.letras.size() - a.letras.size());

        String[][] letras = new String[TAMANO][TAMANO];
        palabras.clear();

        for (Palabra p : elegidas) {
            if (colocar(p, letras)) palabras.add(p);
        }

        // Si alguna no cupo, se intenta con las que sobraron.
        for (int i = elegidas.size(); i < lista.size() && palabras.size() < PALABRAS_POR_SOPA; i++) {
            Palabra p = lista.get(i);
            if (colocar(p, letras)) palabras.add(p);
        }

        if (palabras.size() < MIN_PALABRAS) {
            txtMensaje.setText("");
            return;
        }

        rellenar(letras);
        tableroActual = letras;

        segundos = 0;
        puntos = 0;
        encontradas = 0;
        pistas = PISTAS;
        jugando = true;

        txtEtiqueta.setText(clave == null
                ? getString(R.string.t_todas_las_categorias)
                : TextosButi.categoria(requireContext(), VocabularioNube.nombre(clave)).toUpperCase(Locale.ROOT));
        txtMensaje.setText(getString(R.string.t_desliza_el_dedo_sobre_una_palabra));
        txtMensaje.setTextColor(color(R.color.buti_texto_secundario));
        imgPersonaje.setImageResource(R.drawable.ic_colibri_volando);

        tablero.setEnabled(true);
        tablero.setTablero(letras);

        pintarListaPalabras();
        actualizarMarcadores();
        actualizarPista();

        layoutSeleccion.setVisibility(View.GONE);
        layoutPartida.setVisibility(View.VISIBLE);

        arrancarReloj();
    }

    private boolean colocar(Palabra p, String[][] letras) {

        int largo = p.letras.size();

        for (int intento = 0; intento < 250; intento++) {

            int[] d = DIRECCIONES[azar.nextInt(DIRECCIONES.length)];
            int fila = azar.nextInt(TAMANO);
            int col = azar.nextInt(TAMANO);

            int filaFin = fila + d[0] * (largo - 1);
            int colFin = col + d[1] * (largo - 1);
            if (filaFin < 0 || filaFin >= TAMANO || colFin < 0 || colFin >= TAMANO) continue;

            boolean cabe = true;
            for (int k = 0; k < largo; k++) {
                String actual = letras[fila + d[0] * k][col + d[1] * k];
                if (actual != null && !actual.equals(p.letras.get(k))) {
                    cabe = false;
                    break;
                }
            }
            if (!cabe) continue;

            for (int k = 0; k < largo; k++) {
                letras[fila + d[0] * k][col + d[1] * k] = p.letras.get(k);
            }

            p.fila = fila;
            p.col = col;
            p.df = d[0];
            p.dc = d[1];
            p.encontrada = false;
            return true;
        }

        return false;
    }

    /** Rellena las casillas vacías: mitad con letras de las palabras, mitad del alfabeto. */
    private void rellenar(String[][] letras) {

        List<String> deLasPalabras = new ArrayList<>();
        for (Palabra p : palabras) deLasPalabras.addAll(p.letras);

        for (int f = 0; f < TAMANO; f++) {
            for (int c = 0; c < TAMANO; c++) {
                if (letras[f][c] != null) continue;
                letras[f][c] = azar.nextBoolean() && !deLasPalabras.isEmpty()
                        ? deLasPalabras.get(azar.nextInt(deLasPalabras.size()))
                        : RELLENO[azar.nextInt(RELLENO.length)];
            }
        }
    }

    // ------------------------------------------------
    // LISTA DE PALABRAS (hñähñu + español)
    // ------------------------------------------------

    private void pintarListaPalabras() {

        gridPalabras.removeAllViews();

        for (Palabra p : palabras) {

            LinearLayout caja = new LinearLayout(requireContext());
            caja.setOrientation(LinearLayout.VERTICAL);
            caja.setGravity(Gravity.CENTER);
            caja.setBackgroundResource(R.drawable.bg_practicar_opcion);
            caja.setPadding(dp(8), dp(8), dp(8), dp(8));

            TextView hn = new TextView(requireContext());
            hn.setText(p.hnahnu);
            hn.setTextColor(color(R.color.buti_titulo));
            hn.setTextSize(16);
            hn.setTypeface(null, Typeface.BOLD);
            hn.setGravity(Gravity.CENTER);
            hn.setTag("hn");
            caja.addView(hn);

            TextView es = new TextView(requireContext());
            es.setText(p.espanol);
            es.setTextColor(color(R.color.buti_texto_secundario));
            es.setTextSize(13);
            es.setGravity(Gravity.CENTER);
            es.setTag("es");
            caja.addView(es);

            // Tocar la palabra la pronuncia.
            caja.setOnClickListener(v ->
                    SonidosJuego.decirPalabra(requireContext(), p.categoria, p.espanol, 0));

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = GridLayout.LayoutParams.WRAP_CONTENT;
            params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            params.setMargins(dp(4), dp(4), dp(4), dp(4));

            gridPalabras.addView(caja, params);
            p.vista = caja;
        }
    }

    private void marcarEnLista(Palabra p, int colorMarca) {
        if (p.vista == null) return;

        p.vista.setBackgroundTintList(ColorStateList.valueOf(colorMarca));

        TextView hn = p.vista.findViewWithTag("hn");
        TextView es = p.vista.findViewWithTag("es");

        if (hn != null) {
            hn.setTextColor(color(R.color.buti_crema));
            hn.setPaintFlags(hn.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        }
        if (es != null) es.setTextColor(color(R.color.buti_crema));

        p.vista.animate().scaleX(1.08f).scaleY(1.08f).setDuration(120)
                .withEndAction(() -> p.vista.animate().scaleX(1f).scaleY(1f).setDuration(140).start())
                .start();
    }

    // ------------------------------------------------
    // REVISAR LO QUE SELECCIONÓ
    // ------------------------------------------------

    private boolean revisarSeleccion(int f1, int c1, int f2, int c2) {

        if (!jugando) return false;

        // Lo seleccionado, letra por letra.
        int df = Integer.signum(f2 - f1);
        int dc = Integer.signum(c2 - c1);
        int largo = Math.max(Math.abs(f2 - f1), Math.abs(c2 - c1)) + 1;

        String[][] letras = tableroActual;
        if (letras == null) return false;

        StringBuilder adelante = new StringBuilder();
        for (int k = 0; k < largo; k++) adelante.append(letras[f1 + df * k][c1 + dc * k]);

        StringBuilder atras = new StringBuilder();
        for (int k = largo - 1; k >= 0; k--) atras.append(letras[f1 + df * k][c1 + dc * k]);

        for (int i = 0; i < palabras.size(); i++) {

            Palabra p = palabras.get(i);
            if (p.encontrada) continue;

            String buscada = String.join("", p.letras);

            if (buscada.contentEquals(adelante) || buscada.contentEquals(atras)) {
                palabraEncontrada(p, i, f1, c1, f2, c2);
                return true;
            }
        }

        // No era ninguna palabra.
        txtMensaje.setTextColor(color(R.color.buti_texto_secundario));
        txtMensaje.setText(getString(R.string.t_esa_no_es_sigue_buscando));
        SonidosJuego.tocar(requireContext(), SonidosJuego.Efecto.ERROR);
        return false;
    }

    private void palabraEncontrada(Palabra p, int indice, int f1, int c1, int f2, int c2) {

        p.encontrada = true;
        encontradas++;
        puntos += PUNTOS_POR_PALABRA;

        int colorMarca = coloresMarca[indice % coloresMarca.length];
        tablero.marcarEncontrada(f1, c1, f2, c2, colorMarca);
        marcarEnLista(p, colorMarca);

        txtMensaje.setTextColor(color(R.color.buti_exito));
        txtMensaje.setText(getString(R.string.jue_sopa_encontrada, p.hnahnu, p.espanol, PUNTOS_POR_PALABRA));
        imgPersonaje.setImageResource(R.drawable.ic_colibri_feliz);

        SonidosJuego.tocar(requireContext(), SonidosJuego.Efecto.ACIERTO);
        SonidosJuego.decirPalabra(requireContext(), p.categoria, p.espanol, 350);

        actualizarMarcadores();
        animarSalto(txtPuntos);

        if (encontradas >= palabras.size()) {
            puntos += BONO_COMPLETA;
            actualizarMarcadores();
            jugando = false;
            detenerReloj();
            tablero.setEnabled(false);
            handler.postDelayed(this::terminarPartida, 1400);
        }
    }

    // ------------------------------------------------
    // PISTA
    // ------------------------------------------------

    private void darPista() {

        if (!jugando || pistas <= 0) return;

        List<Palabra> faltan = new ArrayList<>();
        for (Palabra p : palabras) if (!p.encontrada) faltan.add(p);
        if (faltan.isEmpty()) return;

        Palabra p = faltan.get(azar.nextInt(faltan.size()));
        pistas--;

        tablero.mostrarPista(p.fila, p.col);

        txtMensaje.setTextColor(color(R.color.buti_dorado));
        txtMensaje.setText(getString(R.string.jue_sopa_pista_msg, p.espanol));

        actualizarPista();
    }

    private void actualizarPista() {
        btnPista.setText(getString(R.string.jue_sopa_pista, pistas));
        btnPista.setEnabled(pistas > 0);
        btnPista.setAlpha(pistas > 0 ? 1f : 0.5f);
    }

    // ------------------------------------------------
    // RELOJ (cuenta hacia arriba)
    // ------------------------------------------------

    private void arrancarReloj() {
        detenerReloj();
        reloj = new Runnable() {
            @Override
            public void run() {
                if (!jugando || !isAdded()) return;
                segundos++;
                actualizarMarcadores();
                handler.postDelayed(this, 1000);
            }
        };
        handler.postDelayed(reloj, 1000);
    }

    private void detenerReloj() {
        if (reloj != null) handler.removeCallbacks(reloj);
        reloj = null;
    }

    private void actualizarMarcadores() {
        txtTiempo.setText(String.format(Locale.ROOT, "%d:%02d", segundos / 60, segundos % 60));
        txtPuntos.setText(String.valueOf(puntos));
        txtEncontradas.setText(encontradas + "/" + palabras.size());
    }

    // ------------------------------------------------
    // FIN
    // ------------------------------------------------

    private void terminarPartida() {

        if (!isAdded()) return;

        int usadas = PISTAS - pistas;

        ResultadoButi.Datos datos = new ResultadoButi.Datos();
        datos.etiqueta = getString(R.string.jue_sopa_etiqueta, txtEtiqueta.getText());
        datos.titulo = usadas == 0 ? getString(R.string.t_ojo_de_colibri_2) : getString(R.string.t_las_encontraste_todas);
        datos.mensaje = getString(R.string.jue_sopa_tiempo, txtTiempo.getText())
                + (usadas == 0 ? getString(R.string.jue_sopa_sin_pistas)
                : usadas == 1 ? getString(R.string.jue_sopa_1_pista)
                  : getString(R.string.jue_sopa_n_pistas, usadas));
        datos.correctas = encontradas;
        datos.total = palabras.size();
        datos.puntos = puntos;
        datos.exito = true;

        SonidosJuego.tocar(requireContext(), SonidosJuego.Efecto.VICTORIA);

        ResultadoButi.mostrarYGuardar(
                requireContext(),
                datos,
                getString(R.string.t_jugar_otra_vez),
                () -> { if (isAdded()) iniciarPartida(claveActual); },
                getString(R.string.t_otra_categoria),
                () -> { if (isAdded()) mostrarCategorias(); }
        );
    }

    // ------------------------------------------------
    // CICLO DE VIDA
    // ------------------------------------------------

    @Override
    public void onPause() {
        super.onPause();
        detenerReloj();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (jugando && reloj == null) arrancarReloj();
    }

    @Override
    public void onDestroyView() {
        jugando = false;
        detenerReloj();
        SonidosJuego.detener();
        handler.removeCallbacksAndMessages(null);
        super.onDestroyView();
    }

    // ------------------------------------------------
    // AYUDAS
    // ------------------------------------------------

    private void animarSalto(View v) {
        v.animate().cancel();
        v.setScaleX(1f);
        v.setScaleY(1f);
        v.animate().scaleX(1.18f).scaleY(1.18f).setDuration(120)
                .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(140).start())
                .start();
    }

    private int color(int recurso) {
        return ContextCompat.getColor(requireContext(), recurso);
    }

    private int dp(float valor) {
        return (int) (valor * getResources().getDisplayMetrics().density);
    }
}