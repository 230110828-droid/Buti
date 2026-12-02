package com.itsoeh.sbsc.buti.vocabulario;

import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;

import com.google.android.material.card.MaterialCardView;
import com.itsoeh.sbsc.buti.R;
import com.itsoeh.sbsc.buti.TextosButi;

import java.util.List;

public class VocabularioFragment extends Fragment {

    private boolean masCategoriasVisibles = false;

    /** Categorías nuevas creadas desde el Admin (debajo de las de fábrica). */
    private LinearLayout contenedorNuevas;
    private final VocabularioNube.AlCambiar alCambiar = this::mostrarNuevas;

    public VocabularioFragment() {
        super(R.layout.fragment_vocabulario);
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState
    ) {
        super.onViewCreated(view, savedInstanceState);

        TextView btnVerMas =
                view.findViewById(R.id.btnVerMasCategorias);

        TextView tituloGrupo2 =
                view.findViewById(R.id.txtTituloGrupo2);

        GridLayout gridGrupo2 =
                view.findViewById(R.id.gridGrupo2);

        // Mostrar u ocultar las categorías adicionales.
        if (btnVerMas != null
                && tituloGrupo2 != null
                && gridGrupo2 != null) {

            btnVerMas.setOnClickListener(v -> {

                masCategoriasVisibles = !masCategoriasVisibles;

                int visibilidad = masCategoriasVisibles
                        ? View.VISIBLE
                        : View.GONE;

                tituloGrupo2.setVisibility(visibilidad);
                gridGrupo2.setVisibility(visibilidad);

                // Texto sin flechas: la flecha ahora es un icono real.
                btnVerMas.setText(
                        masCategoriasVisibles
                                ? getString(R.string.t_ver_menos_categorias)
                                : getString(R.string.t_ver_mas_categorias)
                );

                btnVerMas.setCompoundDrawablesRelativeWithIntrinsicBounds(
                        0,
                        0,
                        masCategoriasVisibles
                                ? R.drawable.ic_contraer
                                : R.drawable.ic_expandir,
                        0
                );
            });
        }

        // Categorías principales.
        configurarTarjeta(view, R.id.cardCatColores, "Colores");
        configurarTarjeta(view, R.id.cardCatNumeros, "Números");
        configurarTarjeta(view, R.id.cardCatSaludos, "Saludos");
        configurarTarjeta(view, R.id.cardCatTiempo, "Tiempo");

        // Categorías adicionales.
        configurarTarjeta(view, R.id.cardCatPlantas, "Plantas");
        configurarTarjeta(view, R.id.cardCatAnimales, "Animales");
        configurarTarjeta(view, R.id.cardCatObjetos, "Objetos");
        configurarTarjeta(view, R.id.cardCatCuerpo, "Cuerpo");
        configurarTarjeta(view, R.id.cardCatComida, "Comida");
        configurarTarjeta(view, R.id.cardCatNaturaleza, "Naturaleza");
        configurarTarjeta(view, R.id.cardCatLugares, "Lugares");

        // Categorías nuevas: van justo después de la segunda cuadrícula.
        if (gridGrupo2 != null && gridGrupo2.getParent() instanceof ViewGroup) {
            ViewGroup padre = (ViewGroup) gridGrupo2.getParent();
            contenedorNuevas = new LinearLayout(requireContext());
            contenedorNuevas.setOrientation(LinearLayout.VERTICAL);
            padre.addView(contenedorNuevas, padre.indexOfChild(gridGrupo2) + 1,
                    new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT));
            VocabularioNube.escuchar(alCambiar);
            mostrarNuevas();
        }
    }

    @Override
    public void onDestroyView() {
        VocabularioNube.dejarDeEscuchar(alCambiar);
        contenedorNuevas = null;
        super.onDestroyView();
    }

    private void mostrarNuevas() {

        if (contenedorNuevas == null || !isAdded()) return;

        contenedorNuevas.removeAllViews();

        List<VocabularioNube.CategoriaExtra> nuevas = VocabularioNube.extras();
        if (nuevas.isEmpty()) return;

        TextView titulo = new TextView(requireContext());
        titulo.setText(getString(R.string.voc_nuevas_categorias));
        titulo.setTextSize(18);
        titulo.setTypeface(null, Typeface.BOLD);
        titulo.setTextColor(ContextCompat.getColor(requireContext(), R.color.buti_titulo));
        titulo.setPadding(dp(4), dp(18), 0, dp(8));
        contenedorNuevas.addView(titulo);

        for (VocabularioNube.CategoriaExtra c : nuevas) contenedorNuevas.addView(tarjetaNueva(c));
    }

    private View tarjetaNueva(VocabularioNube.CategoriaExtra c) {

        MaterialCardView card = new MaterialCardView(requireContext());
        card.setRadius(dp(20));
        card.setCardElevation(dp(2));
        card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.buti_superficie));
        card.setStrokeColor(ContextCompat.getColor(requireContext(), R.color.buti_borde));
        card.setStrokeWidth(dp(1));
        card.setClickable(true);
        card.setFocusable(true);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        card.setLayoutParams(lp);

        LinearLayout fila = new LinearLayout(requireContext());
        fila.setGravity(Gravity.CENTER_VERTICAL);
        fila.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.addView(fila);

        ImageView img = new ImageView(requireContext());
        img.setScaleType(ImageView.ScaleType.FIT_CENTER);
        img.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        Bitmap b = VocabularioNube.imagenCategoria(c.clave);
        if (b != null) img.setImageBitmap(b);
        else img.setImageResource(R.drawable.ic_libro2);
        fila.addView(img, new LinearLayout.LayoutParams(dp(56), dp(56)));

        LinearLayout textos = new LinearLayout(requireContext());
        textos.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lpT = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lpT.setMarginStart(dp(14));
        fila.addView(textos, lpT);

        String nombre = TextosButi.categoria(requireContext(), c.nombre);

        TextView tNombre = new TextView(requireContext());
        tNombre.setText(nombre);
        tNombre.setTextSize(17);
        tNombre.setTypeface(null, Typeface.BOLD);
        tNombre.setTextColor(ContextCompat.getColor(requireContext(), R.color.buti_titulo));
        textos.addView(tNombre);

        int cuantas = VocabularioNube.palabras(c.clave).size();
        TextView tCuantas = new TextView(requireContext());
        tCuantas.setText(getString(R.string.voc_extra_palabras, cuantas));
        tCuantas.setTextSize(13);
        tCuantas.setTextColor(ContextCompat.getColor(requireContext(), R.color.buti_texto_secundario));
        textos.addView(tCuantas);

        card.setContentDescription(nombre);
        card.setOnClickListener(v -> abrir(v, c.nombre));
        return card;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void abrir(View v, String categoria) {

        Bundle argumentos = new Bundle();
        argumentos.putString("temaSeleccionado", categoria);
        argumentos.putString("categoriaSeleccionada", categoria);

        NavController navController = Navigation.findNavController(v);

        if (navController.getCurrentDestination() != null
                && navController.getCurrentDestination().getId() == R.id.vocabularioFragment) {
            navController.navigate(R.id.palabrasVocabularioFragment, argumentos);
        }
    }

    /**
     * Abre la pantalla de palabras de la categoría seleccionada.
     */
    private void configurarTarjeta(
            View view,
            int idTarjeta,
            String categoria
    ) {

        MaterialCardView tarjeta =
                view.findViewById(idTarjeta);

        if (tarjeta == null) {
            return;
        }

        tarjeta.setOnClickListener(v -> {

            Bundle argumentos = new Bundle();

            argumentos.putString("temaSeleccionado", categoria);
            argumentos.putString("categoriaSeleccionada", categoria);

            NavController navController =
                    Navigation.findNavController(v);

            if (navController.getCurrentDestination() != null
                    && navController.getCurrentDestination().getId()
                    == R.id.vocabularioFragment) {

                navController.navigate(
                        R.id.palabrasVocabularioFragment,
                        argumentos
                );
            }
        });
    }
}