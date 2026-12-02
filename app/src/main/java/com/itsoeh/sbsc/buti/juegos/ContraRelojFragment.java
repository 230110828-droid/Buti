package com.itsoeh.sbsc.buti.juegos;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ImageSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatButton;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.itsoeh.sbsc.buti.R;
import com.itsoeh.sbsc.buti.ResultadoButi;
import com.itsoeh.sbsc.buti.SonidosJuego;
import com.itsoeh.sbsc.buti.TextoConIconos;
import com.itsoeh.sbsc.buti.TextosButi;
import com.itsoeh.sbsc.buti.vocabulario.VocabularioNube;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Contra reloj · B'ÜTI
 *
 * 60 segundos y 3 vidas. Cada pregunta muestra una palabra y 4 opciones.
 * 3 aciertos seguidos = puntos ×2, 6 aciertos seguidos = puntos ×3.
 * Los puntos se guardan con ResultadoButi.mostrarYGuardar, así que
 * jugar también cuenta como actividad del día (salva la racha congelada).
 */
public class ContraRelojFragment extends Fragment {

    // ---------- Reglas del juego ----------
    private static final int DURACION_MS = 60_000;
    private static final int PASO_MS = 100;
    private static final int VIDAS_INICIALES = 3;
    private static final int PUNTOS_BASE = 5;
    private static final int COMBO_X2 = 3;
    private static final int COMBO_X3 = 6;

    private static final String PREFS = "buti_juegos";
    private static final String CLAVE_RECORD = "record_contra_reloj";

    // ---------- Vistas ----------
    private View layoutInicio;
    private View layoutPartida;
    private ImageView imgPersonaje;
    private TextView txtRecord;
    private TextView txtTiempo;
    private TextView txtPuntos;
    private TextView txtCombo;
    private TextView txtVidas;
    private TextView txtPregunta;
    private TextView txtPalabra;
    private TextView txtMensaje;
    private ProgressBar barraTiempo;
    private LinearLayout contenedorOpciones;

    // ---------- Estado ----------
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random azar = new Random();
    private final List<Pregunta> todas = new ArrayList<>();

    private Runnable temporizador;
    private Runnable siguienteRunnable;

    private int restanteMs;
    private int vidas;
    private int puntos;
    private int combo;
    private int mejorCombo;
    private int aciertos;
    private int errores;
    private int ultimoSegundo;

    private boolean jugando = false;
    private boolean esperandoRespuesta = false;
    private Pregunta actual;
    private Pregunta anterior;

    /** Una palabra del vocabulario y su categoría. */
    private static class Pregunta {
        final String categoria;   // nombre para mostrar (Animales, Números…)
        final String espanol;
        final String hnahnu;

        Pregunta(String categoria, String espanol, String hnahnu) {
            this.categoria = categoria;
            this.espanol = espanol;
            this.hnahnu = hnahnu;
        }
    }

    public ContraRelojFragment() {
        super(R.layout.fragment_contra_reloj);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        SonidosJuego.preparar(requireContext());

        layoutInicio = view.findViewById(R.id.layoutInicioContraReloj);
        layoutPartida = view.findViewById(R.id.layoutPartidaContraReloj);
        imgPersonaje = view.findViewById(R.id.imgPersonajeContraReloj);
        txtRecord = view.findViewById(R.id.txtRecordContraReloj);
        txtTiempo = view.findViewById(R.id.txtTiempoContraReloj);
        txtPuntos = view.findViewById(R.id.txtPuntosContraReloj);
        txtCombo = view.findViewById(R.id.txtComboContraReloj);
        txtVidas = view.findViewById(R.id.txtVidasContraReloj);
        txtPregunta = view.findViewById(R.id.txtPreguntaContraReloj);
        txtPalabra = view.findViewById(R.id.txtPalabraContraReloj);
        txtMensaje = view.findViewById(R.id.txtMensajeContraReloj);
        barraTiempo = view.findViewById(R.id.barraTiempoContraReloj);
        contenedorOpciones = view.findViewById(R.id.contenedorOpcionesContraReloj);

        // Si ya pusiste tu icono de punto de cruz, se usa en la portada.
        int icono = TextoConIconos.recurso(requireContext(), "ic_juego_contrarreloj");
        if (icono != 0) {
            ImageView imgIcono = view.findViewById(R.id.imgIconoContraReloj);
            imgIcono.setImageResource(icono);
        }

        view.findViewById(R.id.btnVolverContraReloj).setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());

        view.findViewById(R.id.btnEmpezarContraReloj).setOnClickListener(v -> iniciarPartida());

        mostrarInicio();
    }

    // ------------------------------------------------
    // PANTALLAS
    // ------------------------------------------------

    private void mostrarInicio() {
        detenerTodo();
        jugando = false;

        txtRecord.setText(getString(R.string.jue_record, leerRecord()));
        imgPersonaje.setImageResource(R.drawable.ic_colibri_feliz);

        layoutInicio.setVisibility(View.VISIBLE);
        layoutPartida.setVisibility(View.GONE);
    }

    private void iniciarPartida() {

        cargarPreguntas();

        if (todas.size() < 4) {
            txtRecord.setText(getString(R.string.t_aun_no_hay_suficientes_palabras_intenta));
            return;
        }

        detenerTodo();

        restanteMs = DURACION_MS;
        vidas = VIDAS_INICIALES;
        puntos = 0;
        combo = 0;
        mejorCombo = 0;
        aciertos = 0;
        errores = 0;
        ultimoSegundo = DURACION_MS / 1000;
        anterior = null;
        jugando = true;

        layoutInicio.setVisibility(View.GONE);
        layoutPartida.setVisibility(View.VISIBLE);

        actualizarPuntos();
        actualizarCombo();
        actualizarVidas();
        actualizarTiempo();

        siguientePregunta();
        arrancarTemporizador();
    }

    // ------------------------------------------------
    // PREGUNTAS
    // ------------------------------------------------

    private void cargarPreguntas() {

        todas.clear();

        for (int i = 0; i < VocabularioNube.CATEGORIAS.length; i++) {

            String nombre = VocabularioNube.NOMBRES[i];
            String[][] palabras = VocabularioNube.arreglo(VocabularioNube.CATEGORIAS[i]);

            if (palabras == null) continue;

            for (String[] p : palabras) {
                if (p == null || p.length < 2) continue;
                if (vacio(p[0]) || vacio(p[1])) continue;
                todas.add(new Pregunta(nombre, p[0].trim(), p[1].trim()));
            }
        }
    }

    private void siguientePregunta() {

        if (!jugando || !isAdded()) return;

        // Evita repetir la misma palabra dos veces seguidas.
        Pregunta elegida;
        int intentos = 0;
        do {
            elegida = todas.get(azar.nextInt(todas.size()));
            intentos++;
        } while (elegida == anterior && intentos < 10);

        actual = elegida;
        anterior = elegida;

        // La mitad de las veces se pregunta al revés (español → hñähñu).
        boolean alReves = azar.nextBoolean();

        txtPregunta.setText(alReves
                ? getString(R.string.t_como_se_dice_en_hnahnu)
                : getString(R.string.jue_que_significa_cat, TextosButi.categoria(requireContext(), actual.categoria)));
        txtPalabra.setText(alReves ? actual.espanol : actual.hnahnu);
        txtMensaje.setText("");

        imgPersonaje.setImageResource(R.drawable.ic_colibri_volando);

        String correcta = alReves ? actual.hnahnu : actual.espanol;
        List<String> opciones = crearOpciones(correcta, alReves);

        pintarOpciones(opciones, correcta);

        esperandoRespuesta = true;
    }

    /** La correcta y 3 distractores, primero de la misma categoría. */
    private List<String> crearOpciones(String correcta, boolean alReves) {

        List<String> opciones = new ArrayList<>();
        opciones.add(correcta);

        List<Pregunta> mismas = new ArrayList<>();
        List<Pregunta> otras = new ArrayList<>();

        for (Pregunta p : todas) {
            if (p.categoria.equals(actual.categoria)) mismas.add(p);
            else otras.add(p);
        }

        Collections.shuffle(mismas, azar);
        Collections.shuffle(otras, azar);

        List<Pregunta> candidatas = new ArrayList<>(mismas);
        candidatas.addAll(otras);

        for (Pregunta p : candidatas) {
            if (opciones.size() >= 4) break;
            String texto = alReves ? p.hnahnu : p.espanol;
            if (!contiene(opciones, texto)) opciones.add(texto);
        }

        Collections.shuffle(opciones, azar);
        return opciones;
    }

    private void pintarOpciones(List<String> opciones, String correcta) {

        contenedorOpciones.removeAllViews();

        for (String texto : opciones) {

            AppCompatButton boton = new AppCompatButton(requireContext());
            boton.setText(texto);
            boton.setAllCaps(false);
            boton.setTextSize(17);
            boton.setTypeface(null, Typeface.BOLD);
            boton.setTextColor(color(R.color.buti_texto));
            boton.setGravity(Gravity.CENTER);
            boton.setBackgroundResource(R.drawable.bg_practicar_opcion);
            boton.setStateListAnimator(null);
            boton.setPadding(dp(12), 0, dp(12), 0);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(56));
            params.topMargin = dp(8);

            boton.setOnClickListener(v -> responder(boton, texto, correcta));

            contenedorOpciones.addView(boton, params);
        }
    }

    // ------------------------------------------------
    // RESPONDER
    // ------------------------------------------------

    private void responder(Button boton, String elegida, String correcta) {

        if (!jugando || !esperandoRespuesta) return;
        esperandoRespuesta = false;

        bloquearOpciones(correcta, boton);

        boolean acierto = iguales(elegida, correcta);

        if (acierto) {

            combo++;
            aciertos++;
            if (combo > mejorCombo) mejorCombo = combo;

            int multiplicador = multiplicador();
            int ganados = PUNTOS_BASE * multiplicador;
            puntos += ganados;

            boton.setBackgroundTintList(ColorStateList.valueOf(color(R.color.buti_verde)));
            boton.setTextColor(color(R.color.buti_crema));

            txtMensaje.setTextColor(color(R.color.buti_exito));
            txtMensaje.setText(multiplicador > 1
                    ? getString(R.string.jue_combo_puntos, multiplicador, ganados)
                    : getString(R.string.jue_correcto_puntos, ganados));

            imgPersonaje.setImageResource(R.drawable.ic_colibri_feliz);
            animarSalto(txtPuntos);
            if (combo == COMBO_X2 || combo == COMBO_X3) animarSalto(txtCombo);

            SonidosJuego.tocar(requireContext(), SonidosJuego.Efecto.ACIERTO);
            SonidosJuego.decirPalabra(requireContext(), actual.categoria, actual.espanol, 250);

            actualizarPuntos();
            actualizarCombo();

            programarSiguiente(750);

        } else {

            combo = 0;
            errores++;
            vidas--;

            boton.setBackgroundTintList(ColorStateList.valueOf(color(R.color.buti_naranja)));
            boton.setTextColor(color(R.color.buti_crema));

            txtMensaje.setTextColor(color(R.color.nivel_rosa));
            txtMensaje.setText(getString(R.string.jue_era, correcta));

            imgPersonaje.setImageResource(R.drawable.ic_colibri_normal);
            animarSacudida(txtVidas);

            SonidosJuego.tocar(requireContext(), SonidosJuego.Efecto.ERROR);

            actualizarCombo();
            actualizarVidas();

            if (vidas <= 0) {
                siguienteRunnable = this::terminarPartida;
                handler.postDelayed(siguienteRunnable, 900);
            } else {
                programarSiguiente(1100);
            }
        }
    }

    private void bloquearOpciones(String correcta, Button elegido) {

        for (int i = 0; i < contenedorOpciones.getChildCount(); i++) {

            View hijo = contenedorOpciones.getChildAt(i);
            hijo.setEnabled(false);

            // Siempre se marca la correcta en verde.
            if (hijo instanceof Button && hijo != elegido
                    && iguales(((Button) hijo).getText().toString(), correcta)) {
                Button b = (Button) hijo;
                b.setBackgroundTintList(ColorStateList.valueOf(color(R.color.buti_verde)));
                b.setTextColor(color(R.color.buti_crema));
            }
        }
    }

    private void programarSiguiente(long retraso) {
        if (siguienteRunnable != null) handler.removeCallbacks(siguienteRunnable);
        siguienteRunnable = this::siguientePregunta;
        handler.postDelayed(siguienteRunnable, retraso);
    }

    private int multiplicador() {
        if (combo >= COMBO_X3) return 3;
        if (combo >= COMBO_X2) return 2;
        return 1;
    }

    // ------------------------------------------------
    // TEMPORIZADOR
    // ------------------------------------------------

    private void arrancarTemporizador() {

        if (temporizador != null) handler.removeCallbacks(temporizador);

        temporizador = new Runnable() {
            @Override
            public void run() {

                if (!jugando || !isAdded()) return;

                restanteMs -= PASO_MS;
                actualizarTiempo();

                if (restanteMs <= 0) {
                    terminarPartida();
                } else {
                    handler.postDelayed(this, PASO_MS);
                }
            }
        };

        handler.postDelayed(temporizador, PASO_MS);
    }

    private void actualizarTiempo() {

        int segundos = (int) Math.ceil(Math.max(0, restanteMs) / 1000.0);

        txtTiempo.setText(segundos + " s");
        barraTiempo.setProgress(Math.max(0, restanteMs / PASO_MS));

        boolean urgente = segundos <= 10;
        txtTiempo.setTextColor(color(urgente ? R.color.nivel_rosa : R.color.buti_titulo));

        // Tic-tac en los últimos 5 segundos.
        if (segundos != ultimoSegundo) {
            ultimoSegundo = segundos;
            if (segundos > 0 && segundos <= 5 && isAdded()) {
                SonidosJuego.tocar(requireContext(), SonidosJuego.Efecto.TIC);
            }
        }
    }

    // ------------------------------------------------
    // MARCADORES
    // ------------------------------------------------

    private void actualizarPuntos() {
        txtPuntos.setText(String.valueOf(puntos));
    }

    private void actualizarCombo() {

        int m = multiplicador();
        txtCombo.setText(getString(R.string.jue_combo, m));

        if (m == 3) txtCombo.setTextColor(color(R.color.buti_dorado));
        else if (m == 2) txtCombo.setTextColor(color(R.color.buti_exito));
        else txtCombo.setTextColor(color(R.color.buti_titulo));
    }

    private void actualizarVidas() {

        SpannableStringBuilder corazones = new SpannableStringBuilder();
        int tamano = dp(26);

        for (int i = 0; i < VIDAS_INICIALES; i++) {

            Drawable corazon = ContextCompat.getDrawable(requireContext(),
                    i < vidas ? R.drawable.ic_corazon : R.drawable.ic_corazon_vacio);
            if (corazon == null) continue;

            corazon.setBounds(0, 0, tamano, tamano);

            int inicio = corazones.length();
            corazones.append("♥");
            corazones.setSpan(new ImageSpan(corazon, ImageSpan.ALIGN_BOTTOM),
                    inicio, inicio + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

            if (i < VIDAS_INICIALES - 1) corazones.append("   ");
        }

        txtVidas.setText(corazones);
        txtVidas.setContentDescription(vidas + " vidas");
    }

    // ------------------------------------------------
    // FIN
    // ------------------------------------------------

    private void terminarPartida() {

        if (!jugando || !isAdded()) return;

        jugando = false;
        esperandoRespuesta = false;
        detenerTodo();

        for (int i = 0; i < contenedorOpciones.getChildCount(); i++) {
            contenedorOpciones.getChildAt(i).setEnabled(false);
        }

        int recordAnterior = leerRecord();
        boolean nuevoRecord = puntos > recordAnterior;
        if (nuevoRecord) guardarRecord(puntos);

        boolean sinTiempo = restanteMs <= 0;
        int total = aciertos + errores;

        ResultadoButi.Datos datos = new ResultadoButi.Datos();
        datos.etiqueta = getString(R.string.t_contra_reloj_2);
        datos.titulo = nuevoRecord && puntos > 0
                ? getString(R.string.t_nuevo_record)
                : aciertos >= 10 ? getString(R.string.t_que_velocidad) : aciertos >= 5 ? getString(R.string.t_muy_bien) : getString(R.string.t_sigue_practicando);
        datos.mensaje = getString(sinTiempo ? R.string.jue_cr_tiempo : R.string.jue_cr_vidas)
                + getString(R.string.jue_cr_mejor_combo, mejorCombo)
                + (nuevoRecord && puntos > 0 ? "" : getString(R.string.jue_cr_tu_record, Math.max(recordAnterior, puntos)));
        datos.correctas = aciertos;
        datos.total = total;
        datos.puntos = puntos;
        datos.exito = aciertos >= 5;

        if (datos.exito) SonidosJuego.tocar(requireContext(), SonidosJuego.Efecto.VICTORIA);

        ResultadoButi.mostrarYGuardar(
                requireContext(),
                datos,
                getString(R.string.t_jugar_otra_vez),
                () -> { if (isAdded()) iniciarPartida(); },
                getString(R.string.t_salir),
                () -> { if (isAdded()) mostrarInicio(); }
        );
    }

    private void detenerTodo() {
        if (temporizador != null) handler.removeCallbacks(temporizador);
        if (siguienteRunnable != null) handler.removeCallbacks(siguienteRunnable);
        temporizador = null;
        siguienteRunnable = null;
        SonidosJuego.detener();
    }

    // ------------------------------------------------
    // RÉCORD (se guarda en el teléfono)
    // ------------------------------------------------

    private int leerRecord() {
        return requireContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getInt(CLAVE_RECORD, 0);
    }

    private void guardarRecord(int valor) {
        SharedPreferences.Editor e = requireContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit();
        e.putInt(CLAVE_RECORD, valor);
        e.apply();
    }

    // ------------------------------------------------
    // PAUSA: si sales de la app, el reloj se detiene
    // ------------------------------------------------

    @Override
    public void onPause() {
        super.onPause();
        if (jugando && temporizador != null) {
            handler.removeCallbacks(temporizador);
            temporizador = null;
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (jugando && temporizador == null) arrancarTemporizador();
    }

    @Override
    public void onDestroyView() {
        jugando = false;
        detenerTodo();
        handler.removeCallbacksAndMessages(null);
        super.onDestroyView();
    }

    // ------------------------------------------------
    // ANIMACIONES Y AYUDAS
    // ------------------------------------------------

    private void animarSalto(View v) {
        v.animate().cancel();
        v.setScaleX(1f);
        v.setScaleY(1f);
        v.animate().scaleX(1.18f).scaleY(1.18f).setDuration(120)
                .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(140).start())
                .start();
    }

    private void animarSacudida(View v) {
        v.animate().cancel();
        v.setTranslationX(0f);
        v.animate().translationX(dp(10)).setDuration(60)
                .withEndAction(() -> v.animate().translationX(-dp(10)).setDuration(60)
                        .withEndAction(() -> v.animate().translationX(0f).setDuration(60).start())
                        .start())
                .start();
    }

    private static boolean vacio(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static boolean iguales(String a, String b) {
        return a != null && b != null && a.trim().equalsIgnoreCase(b.trim());
    }

    private static boolean contiene(List<String> lista, String texto) {
        for (String s : lista) if (iguales(s, texto)) return true;
        return false;
    }

    private int color(int recurso) {
        return ContextCompat.getColor(requireContext(), recurso);
    }

    private int dp(float valor) {
        return (int) (valor * getResources().getDisplayMetrics().density);
    }
}