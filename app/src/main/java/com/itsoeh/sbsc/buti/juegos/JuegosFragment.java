package com.itsoeh.sbsc.buti.juegos;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.itsoeh.sbsc.buti.R;
import com.itsoeh.sbsc.buti.TextoConIconos;
import com.google.android.material.card.MaterialCardView;

public class JuegosFragment extends Fragment {

    private MaterialCardView cardMemorama;
    private MaterialCardView cardRompecabezas;
    private MaterialCardView cardAtrapaPalabras;
    private MaterialCardView cardDiferencias;
    private MaterialCardView cardContraReloj;
    private MaterialCardView cardSopaLetras;

    public JuegosFragment() {
        super(R.layout.fragment_juegos);
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        cardMemorama = view.findViewById(R.id.cardMemorama);
        cardRompecabezas = view.findViewById(R.id.cardRompecabezas);
        cardAtrapaPalabras = view.findViewById(R.id.cardAtrapaPalabras);
        cardDiferencias = view.findViewById(R.id.cardDiferencias);

        cardMemorama.setOnClickListener(v ->
                NavHostFragment.findNavController(this)
                        .navigate(R.id.memoramaFragment));

        cardRompecabezas.setOnClickListener(v ->
                NavHostFragment.findNavController(this)
                        .navigate(R.id.rompecabezasFragment));

        cardAtrapaPalabras.setOnClickListener(v ->
                NavHostFragment.findNavController(this)
                        .navigate(R.id.atrapaPalabraFragment));

        cardDiferencias.setOnClickListener(v ->
                NavHostFragment.findNavController(this)
                        .navigate(R.id.diferenciasFragment));

        // ---------- Juegos nuevos (fase 3) ----------
        cardContraReloj = view.findViewById(R.id.cardContraReloj);
        cardSopaLetras = view.findViewById(R.id.cardSopaLetras);

        cardContraReloj.setOnClickListener(v ->
                NavHostFragment.findNavController(this)
                        .navigate(R.id.contraRelojFragment));

        cardSopaLetras.setOnClickListener(v ->
                NavHostFragment.findNavController(this)
                        .navigate(R.id.sopaLetrasFragment));

        // Si ya agregaste tus iconos de punto de cruz, se usan;
        // si no, se quedan el reloj y el libro.
        ponerIcono(view, R.id.imgJuegoContraReloj, "ic_juego_contrarreloj");
        ponerIcono(view, R.id.imgJuegoSopa, "ic_juego_sopa");

        // ---------- Duelo con código (fase 5) ----------
        view.findViewById(R.id.cardDuelo).setOnClickListener(v ->
                NavHostFragment.findNavController(this)
                        .navigate(R.id.dueloFragment));
        ponerIcono(view, R.id.imgJuegoDuelo, "ic_juego_duelo");
    }

    private void ponerIcono(View raiz, int idImagen, String nombre) {
        int recurso = TextoConIconos.recurso(requireContext(), nombre);
        ImageView imagen = raiz.findViewById(idImagen);
        if (recurso != 0 && imagen != null) imagen.setImageResource(recurso);
    }
}