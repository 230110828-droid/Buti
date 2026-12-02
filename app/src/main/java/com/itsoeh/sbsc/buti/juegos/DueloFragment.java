package com.itsoeh.sbsc.buti.juegos;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatButton;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Transaction;
import com.google.firebase.database.ValueEventListener;
import com.itsoeh.sbsc.buti.ButiDialogo;
import com.itsoeh.sbsc.buti.R;
import com.itsoeh.sbsc.buti.ResultadoButi;
import com.itsoeh.sbsc.buti.SonidosJuego;
import com.itsoeh.sbsc.buti.TextoConIconos;
import com.itsoeh.sbsc.buti.TextosButi;
import com.itsoeh.sbsc.buti.vocabulario.VocabularioNube;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Duelo (PvP) con código de sala · B'ÜTI
 *
 * 1. Un jugador crea la sala y recibe un código de 4 dígitos.
 * 2. El otro escribe ese código y entra.
 * 3. Los dos responden las MISMAS 10 preguntas (10 s cada una).
 *    Acierto = 10 puntos + bono por rapidez (hasta 5).
 * 4. Gana quien tenga más puntos. El ganador recibe +20 puntos extra.
 *
 * Firebase: salas/{codigo}
 *   creador, invitado, estado (esperando | jugando | terminada), creada,
 *   nombres/{uid}, preguntas[], puntos/{uid}, avance/{uid}, salio/{uid}
 *
 * Si alguien cierra la app, onDisconnect marca salio/{uid} = true
 * y el otro gana automáticamente.
 */
public class DueloFragment extends Fragment {

    // ---------- Reglas ----------
    private static final int PREGUNTAS = 10;
    private static final int SEGUNDOS_POR_PREGUNTA = 10;
    private static final int PUNTOS_ACIERTO = 10;
    private static final int BONO_RAPIDEZ_MAX = 5;
    private static final int BONO_GANADOR = 20;
    private static final long SALA_VENCIDA_MS = 2L * 60 * 60 * 1000; // 2 horas

    // ---------- Vistas ----------
    private View layoutMenu, layoutEspera, layoutPartida;
    private EditText txtCodigoUnirse;
    private TextView txtErrorUnirse, txtCodigoSala, txtEstadoEspera;
    private TextView txtNombreYo, txtNombreRival, txtPuntosYo, txtPuntosRival, txtAvanceRival;
    private TextView txtNumeroPregunta, txtTiempo, txtPregunta, txtPalabra, txtMensaje, txtEsperandoFin;
    private ProgressBar barraTiempo;
    private LinearLayout contenedorOpciones;
    private ImageView imgPersonaje, imgEspera;
    private Button btnCrear, btnUnirse;

    // ---------- Estado ----------
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random azar = new Random();

    private String miUid;
    private String miNombre = "Jugador";
    private String codigo;
    private boolean soyCreador;

    private DatabaseReference refSala;
    private ValueEventListener escuchaSala;

    private final List<Map<String, Object>> preguntas = new ArrayList<>();
    private int indice = 0;
    private int misPuntos = 0;
    private int misAciertos = 0;
    private int restanteMs;
    private boolean esperandoRespuesta = false;
    private boolean partidaIniciada = false;
    private boolean yoTermine = false;
    private boolean resultadoMostrado = false;

    private String rivalUid;
    private String rivalNombre = "Rival";
    private int rivalPuntos = 0;
    private int rivalAvance = 0;
    private boolean rivalSalio = false;

    private Runnable temporizador;

    public DueloFragment() {
        super(R.layout.fragment_duelo);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        SonidosJuego.preparar(requireContext());

        layoutMenu = view.findViewById(R.id.layoutMenuDuelo);
        layoutEspera = view.findViewById(R.id.layoutEsperaDuelo);
        layoutPartida = view.findViewById(R.id.layoutPartidaDuelo);
        txtCodigoUnirse = view.findViewById(R.id.txtCodigoUnirseDuelo);
        txtErrorUnirse = view.findViewById(R.id.txtErrorUnirseDuelo);
        txtCodigoSala = view.findViewById(R.id.txtCodigoSalaDuelo);
        txtEstadoEspera = view.findViewById(R.id.txtEstadoEsperaDuelo);
        txtNombreYo = view.findViewById(R.id.txtNombreYoDuelo);
        txtNombreRival = view.findViewById(R.id.txtNombreRivalDuelo);
        txtPuntosYo = view.findViewById(R.id.txtPuntosYoDuelo);
        txtPuntosRival = view.findViewById(R.id.txtPuntosRivalDuelo);
        txtAvanceRival = view.findViewById(R.id.txtAvanceRivalDuelo);
        txtNumeroPregunta = view.findViewById(R.id.txtNumeroPreguntaDuelo);
        txtTiempo = view.findViewById(R.id.txtTiempoDuelo);
        txtPregunta = view.findViewById(R.id.txtPreguntaDuelo);
        txtPalabra = view.findViewById(R.id.txtPalabraDuelo);
        txtMensaje = view.findViewById(R.id.txtMensajeDuelo);
        txtEsperandoFin = view.findViewById(R.id.txtEsperandoFinDuelo);
        barraTiempo = view.findViewById(R.id.barraTiempoDuelo);
        contenedorOpciones = view.findViewById(R.id.contenedorOpcionesDuelo);
        imgPersonaje = view.findViewById(R.id.imgPersonajeDuelo);
        imgEspera = view.findViewById(R.id.imgEsperaDuelo);
        btnCrear = view.findViewById(R.id.btnCrearSalaDuelo);
        btnUnirse = view.findViewById(R.id.btnUnirseDuelo);

        int icono = TextoConIconos.recurso(requireContext(), "ic_juego_duelo");
        if (icono != 0) ((ImageView) view.findViewById(R.id.imgBannerDuelo)).setImageResource(icono);

        FirebaseUser usuario = FirebaseAuth.getInstance().getCurrentUser();
        if (usuario == null) {
            NavHostFragment.findNavController(this).navigateUp();
            return;
        }
        miUid = usuario.getUid();
        miNombre = getString(R.string.jue_jugador);
        rivalNombre = getString(R.string.jue_rival);
        leerMiNombre();

        view.findViewById(R.id.btnVolverDuelo).setOnClickListener(v -> intentarSalir());

        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        intentarSalir();
                    }
                });

        btnCrear.setOnClickListener(v -> conInternet(this::crearSala));
        btnUnirse.setOnClickListener(v -> {
            String c = txtCodigoUnirse.getText() == null ? "" : txtCodigoUnirse.getText().toString().trim();
            if (!c.matches("\\d{4}")) {
                mostrarErrorUnirse(getString(R.string.t_escribe_los_4_numeros_del_codigo));
                return;
            }
            ocultarTeclado();
            conInternet(() -> unirse(c));
        });

        view.findViewById(R.id.btnCancelarSalaDuelo).setOnClickListener(v -> cancelarSala());
        view.findViewById(R.id.btnCompartirSalaDuelo).setOnClickListener(v -> compartirCodigo());

        mostrar(layoutMenu);
    }

    // =========================================================
    // PANTALLAS
    // =========================================================

    private void mostrar(View pantalla) {
        layoutMenu.setVisibility(pantalla == layoutMenu ? View.VISIBLE : View.GONE);
        layoutEspera.setVisibility(pantalla == layoutEspera ? View.VISIBLE : View.GONE);
        layoutPartida.setVisibility(pantalla == layoutPartida ? View.VISIBLE : View.GONE);
    }

    private void mostrarErrorUnirse(String texto) {
        txtErrorUnirse.setText(texto);
        txtErrorUnirse.setVisibility(View.VISIBLE);
        SonidosJuego.tocar(requireContext(), SonidosJuego.Efecto.ERROR);
    }

    private void bloquearBotones(boolean bloquear) {
        btnCrear.setEnabled(!bloquear);
        btnUnirse.setEnabled(!bloquear);
        btnCrear.setAlpha(bloquear ? 0.6f : 1f);
        btnUnirse.setAlpha(bloquear ? 0.6f : 1f);
    }

    // =========================================================
    // CONEXIÓN Y NOMBRE
    // =========================================================

    /** El duelo necesita internet: si no hay, avisa con un diálogo B'ÜTI. */
    private void conInternet(Runnable accion) {
        FirebaseDatabase.getInstance().getReference(".info/connected")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (!isAdded()) return;
                        if (Boolean.TRUE.equals(snapshot.getValue(Boolean.class))) {
                            accion.run();
                        } else {
                            new ButiDialogo(requireContext()).mostrarError(
                                    getString(R.string.t_sin_conexion),
                                    getString(R.string.t_para_jugar_un_duelo_necesitas_internet_r));
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                    }
                });
    }

    private void leerMiNombre() {
        FirebaseDatabase.getInstance().getReference("usuarios").child(miUid).child("nombre")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        String n = snapshot.getValue(String.class);
                        if (!TextUtils.isEmpty(n)) miNombre = n.trim();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                    }
                });
    }

    // =========================================================
    // CREAR SALA
    // =========================================================

    private void crearSala() {
        bloquearBotones(true);
        intentarCodigo(0);
    }

    /** Prueba códigos al azar hasta encontrar uno libre (o vencido). */
    private void intentarCodigo(int intento) {

        if (!isAdded()) return;

        if (intento >= 8) {
            bloquearBotones(false);
            new ButiDialogo(requireContext()).mostrarError(
                    getString(R.string.t_no_se_pudo_crear_la_sala),
                    getString(R.string.t_intentalo_de_nuevo_en_un_momento));
            return;
        }

        String nuevo = String.format(Locale.ROOT, "%04d", 1000 + azar.nextInt(9000));
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("salas").child(nuevo);

        List<Map<String, Object>> nuevasPreguntas = generarPreguntas();
        if (nuevasPreguntas.size() < PREGUNTAS) {
            bloquearBotones(false);
            new ButiDialogo(requireContext()).mostrarError(
                    getString(R.string.t_aun_no_hay_palabras),
                    getString(R.string.t_todavia_no_se_carga_el_vocabulario_esper));
            return;
        }

        ref.runTransaction(new Transaction.Handler() {
            @NonNull
            @Override
            public Transaction.Result doTransaction(@NonNull MutableData actual) {

                if (actual.getValue() != null) {
                    Long creada = actual.child("creada").getValue(Long.class);
                    boolean vencida = creada == null
                            || System.currentTimeMillis() - creada > SALA_VENCIDA_MS;
                    if (!vencida) return Transaction.abort();
                }

                Map<String, Object> sala = new HashMap<>();
                sala.put("creador", miUid);
                sala.put("estado", "esperando");
                sala.put("creada", System.currentTimeMillis());
                Map<String, Object> nombres = new HashMap<>();
                nombres.put(miUid, miNombre);
                sala.put("nombres", nombres);
                sala.put("preguntas", nuevasPreguntas);

                actual.setValue(sala);
                return Transaction.success(actual);
            }

            @Override
            public void onComplete(@Nullable DatabaseError error, boolean confirmado,
                                   @Nullable DataSnapshot datos) {
                if (!isAdded()) return;

                if (error != null) {
                    bloquearBotones(false);
                    new ButiDialogo(requireContext()).mostrarError(
                            getString(R.string.t_no_se_pudo_crear_la_sala), explicarError(error));
                    return;
                }

                if (!confirmado) {
                    intentarCodigo(intento + 1);   // ese código estaba ocupado
                    return;
                }

                codigo = nuevo;
                soyCreador = true;
                entrarASala();

                txtCodigoSala.setText(codigo);
                txtEstadoEspera.setText(getString(R.string.t_esperando_a_tu_rival));
                mostrar(layoutEspera);
                animarEspera();
                bloquearBotones(false);
            }
        });
    }

    /** 10 preguntas: palabra en hñähñu → 4 opciones en español. */
    private List<Map<String, Object>> generarPreguntas() {

        List<String[]> todas = new ArrayList<>(); // {categoria, español, hñähñu}

        for (int i = 0; i < VocabularioNube.CATEGORIAS.length; i++) {
            String[][] datos = VocabularioNube.arreglo(VocabularioNube.CATEGORIAS[i]);
            if (datos == null) continue;
            for (String[] d : datos) {
                if (d == null || d.length < 2 || TextUtils.isEmpty(d[0]) || TextUtils.isEmpty(d[1])) continue;
                todas.add(new String[]{VocabularioNube.NOMBRES[i], d[0].trim(), d[1].trim()});
            }
        }

        List<Map<String, Object>> lista = new ArrayList<>();
        if (todas.size() < 4) return lista;

        Collections.shuffle(todas, azar);

        for (int i = 0; i < todas.size() && lista.size() < PREGUNTAS; i++) {

            String[] p = todas.get(i);

            // Distractores: primero de la misma categoría.
            List<String> opciones = new ArrayList<>();
            opciones.add(p[1]);

            List<String[]> candidatas = new ArrayList<>(todas);
            Collections.shuffle(candidatas, azar);
            candidatas.sort((a, b) -> (b[0].equals(p[0]) ? 1 : 0) - (a[0].equals(p[0]) ? 1 : 0));

            for (String[] c : candidatas) {
                if (opciones.size() >= 4) break;
                if (!contiene(opciones, c[1])) opciones.add(c[1]);
            }
            if (opciones.size() < 4) continue;

            Collections.shuffle(opciones, azar);

            Map<String, Object> pregunta = new HashMap<>();
            pregunta.put("cat", p[0]);
            pregunta.put("es", p[1]);
            pregunta.put("hn", p[2]);
            pregunta.put("op", opciones);
            pregunta.put("ok", opciones.indexOf(p[1]));
            lista.add(pregunta);
        }

        return lista;
    }

    private void cancelarSala() {
        if (refSala != null && soyCreador && !partidaIniciada) {
            dejarDeEscuchar();
            refSala.onDisconnect().cancel();
            refSala.removeValue();
        }
        refSala = null;
        codigo = null;
        mostrar(layoutMenu);
    }

    private void compartirCodigo() {
        if (codigo == null) return;
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT,
                getString(R.string.jue_reto_compartir, codigo));
        startActivity(Intent.createChooser(intent, getString(R.string.t_compartir_codigo)));
    }

    // =========================================================
    // UNIRSE
    // =========================================================

    private enum Union { LISTO, NO_EXISTE, OCUPADA, ES_TUYA }

    private void unirse(String codigoSala) {

        txtErrorUnirse.setVisibility(View.GONE);
        bloquearBotones(true);

        final Union[] resultado = {Union.NO_EXISTE};
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("salas").child(codigoSala);

        ref.runTransaction(new Transaction.Handler() {
            @NonNull
            @Override
            public Transaction.Result doTransaction(@NonNull MutableData actual) {

                // La primera vuelta puede venir vacía (sin caché): se deja pasar
                // para que Firebase la repita con el dato real del servidor.
                if (actual.getValue() == null) {
                    resultado[0] = Union.NO_EXISTE;
                    return Transaction.success(actual);
                }

                String creador = actual.child("creador").getValue(String.class);
                String estado = actual.child("estado").getValue(String.class);
                Object invitado = actual.child("invitado").getValue();
                Long creada = actual.child("creada").getValue(Long.class);

                if (miUid.equals(creador)) {
                    resultado[0] = Union.ES_TUYA;
                    return Transaction.abort();
                }
                boolean creadorSalio = actual.child("salio").hasChildren();

                if (!"esperando".equals(estado) || invitado != null || creadorSalio
                        || creada == null || System.currentTimeMillis() - creada > SALA_VENCIDA_MS) {
                    resultado[0] = Union.OCUPADA;
                    return Transaction.abort();
                }

                actual.child("invitado").setValue(miUid);
                actual.child("nombres").child(miUid).setValue(miNombre);
                actual.child("estado").setValue("jugando");
                resultado[0] = Union.LISTO;
                return Transaction.success(actual);
            }

            @Override
            public void onComplete(@Nullable DatabaseError error, boolean confirmado,
                                   @Nullable DataSnapshot datos) {
                if (!isAdded()) return;
                bloquearBotones(false);

                if (error != null) {
                    mostrarErrorUnirse(explicarError(error));
                    return;
                }
                if (!confirmado || resultado[0] != Union.LISTO) {
                    switch (resultado[0]) {
                        case ES_TUYA:
                            mostrarErrorUnirse(getString(R.string.t_ese_es_tu_propio_codigo_compartelo_con_t));
                            break;
                        case OCUPADA:
                            mostrarErrorUnirse(getString(R.string.t_esa_sala_ya_esta_jugando_o_ya_termino));
                            break;
                        default:
                            mostrarErrorUnirse(getString(R.string.t_no_existe_una_sala_con_ese_codigo));
                    }
                    return;
                }

                codigo = codigoSala;
                soyCreador = false;
                entrarASala();
            }
        });
    }

    // =========================================================
    // ESCUCHAR LA SALA
    // =========================================================

    private void entrarASala() {

        refSala = FirebaseDatabase.getInstance().getReference("salas").child(codigo);

        // Si cierro la app o pierdo conexión, el rival se entera.
        refSala.child("salio").child(miUid).onDisconnect().setValue(true);

        escuchaSala = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot sala) {
                if (!isAdded()) return;

                if (!sala.exists()) {
                    if (!partidaIniciada && !soyCreador) {
                        mostrar(layoutMenu);
                        mostrarErrorUnirse(getString(R.string.t_la_sala_se_cerro));
                    }
                    return;
                }

                String estado = sala.child("estado").getValue(String.class);
                String creador = sala.child("creador").getValue(String.class);
                String invitado = sala.child("invitado").getValue(String.class);

                rivalUid = soyCreador ? invitado : creador;

                if (rivalUid != null) {
                    String n = sala.child("nombres").child(rivalUid).getValue(String.class);
                    if (!TextUtils.isEmpty(n)) rivalNombre = n;

                    Long p = sala.child("puntos").child(rivalUid).getValue(Long.class);
                    Long a = sala.child("avance").child(rivalUid).getValue(Long.class);
                    rivalPuntos = p == null ? 0 : p.intValue();
                    rivalAvance = a == null ? 0 : a.intValue();
                    rivalSalio = Boolean.TRUE.equals(sala.child("salio").child(rivalUid).getValue(Boolean.class));
                }

                // Empezar la partida (los dos la empiezan al ver "jugando").
                if (!partidaIniciada && "jugando".equals(estado) && rivalUid != null) {
                    preguntas.clear();
                    for (DataSnapshot hijo : sala.child("preguntas").getChildren()) {
                        Object valor = hijo.getValue();
                        if (valor instanceof Map) {
                            //noinspection unchecked
                            preguntas.add((Map<String, Object>) valor);
                        }
                    }
                    if (!preguntas.isEmpty()) iniciarPartida();
                }

                if (partidaIniciada) {
                    actualizarMarcador();
                    revisarFin();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (!isAdded()) return;
                new ButiDialogo(requireContext()).mostrarError(
                        getString(R.string.t_no_se_pudo_conectar),
                        getString(R.string.t_revisa_que_las_reglas_de_firebase_permit));
            }
        };

        refSala.addValueEventListener(escuchaSala);
    }

    private void dejarDeEscuchar() {
        if (refSala != null && escuchaSala != null) refSala.removeEventListener(escuchaSala);
        escuchaSala = null;
    }

    // =========================================================
    // PARTIDA
    // =========================================================

    private void iniciarPartida() {

        partidaIniciada = true;
        indice = 0;
        misPuntos = 0;
        misAciertos = 0;
        yoTermine = false;

        txtNombreYo.setText(miNombre);
        txtNombreRival.setText(rivalNombre);
        txtEsperandoFin.setVisibility(View.GONE);
        contenedorOpciones.setVisibility(View.VISIBLE);

        mostrar(layoutPartida);
        actualizarMarcador();

        // Cuenta regresiva corta antes de empezar.
        txtNumeroPregunta.setText(getString(R.string.t_preparate));
        txtPregunta.setText(getString(R.string.jue_contra, rivalNombre));
        txtPalabra.setText("3");
        txtMensaje.setText("");
        contenedorOpciones.removeAllViews();
        SonidosJuego.tocar(requireContext(), SonidosJuego.Efecto.TIC);

        handler.postDelayed(() -> { if (isAdded()) { txtPalabra.setText("2"); SonidosJuego.tocar(requireContext(), SonidosJuego.Efecto.TIC); } }, 1000);
        handler.postDelayed(() -> { if (isAdded()) { txtPalabra.setText("1"); SonidosJuego.tocar(requireContext(), SonidosJuego.Efecto.TIC); } }, 2000);
        handler.postDelayed(() -> { if (isAdded()) mostrarPregunta(); }, 3000);
    }

    private void mostrarPregunta() {

        if (!isAdded() || yoTermine) return;

        if (indice >= preguntas.size()) {
            terminarMiParte();
            return;
        }

        Map<String, Object> p = preguntas.get(indice);

        txtNumeroPregunta.setText(getString(R.string.jue_pregunta_de, indice + 1, preguntas.size()));
        txtPregunta.setText(getString(R.string.jue_que_significa_cat,
                TextosButi.categoria(requireContext(), texto(p.get("cat")))));
        txtPalabra.setText(texto(p.get("hn")));
        txtMensaje.setText("");
        imgPersonaje.setImageResource(R.drawable.ic_colibri_volando);

        List<String> opciones = new ArrayList<>();
        Object op = p.get("op");
        if (op instanceof List) {
            for (Object o : (List<?>) op) opciones.add(texto(o));
        }
        int correcta = numero(p.get("ok"));

        contenedorOpciones.removeAllViews();
        for (int i = 0; i < opciones.size(); i++) {
            final int elegido = i;

            AppCompatButton boton = new AppCompatButton(requireContext());
            boton.setText(opciones.get(i));
            boton.setAllCaps(false);
            boton.setTextSize(17);
            boton.setTypeface(null, Typeface.BOLD);
            boton.setTextColor(color(R.color.buti_texto));
            boton.setGravity(Gravity.CENTER);
            boton.setBackgroundResource(R.drawable.bg_practicar_opcion);
            boton.setStateListAnimator(null);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(54));
            lp.topMargin = dp(8);

            boton.setOnClickListener(v -> responder(elegido, correcta));
            contenedorOpciones.addView(boton, lp);
        }

        esperandoRespuesta = true;
        arrancarTemporizador(correcta);
    }

    private void arrancarTemporizador(int correcta) {

        detenerTemporizador();
        restanteMs = SEGUNDOS_POR_PREGUNTA * 1000;
        pintarTiempo();

        temporizador = new Runnable() {
            @Override
            public void run() {
                if (!isAdded() || !esperandoRespuesta) return;
                restanteMs -= 100;
                pintarTiempo();
                if (restanteMs <= 0) {
                    responder(-1, correcta);   // se acabó el tiempo
                } else {
                    handler.postDelayed(this, 100);
                }
            }
        };
        handler.postDelayed(temporizador, 100);
    }

    private void detenerTemporizador() {
        if (temporizador != null) handler.removeCallbacks(temporizador);
        temporizador = null;
    }

    private void pintarTiempo() {
        int seg = (int) Math.ceil(Math.max(0, restanteMs) / 1000.0);
        txtTiempo.setText(seg + " s");
        txtTiempo.setTextColor(color(seg <= 3 ? R.color.nivel_rosa : R.color.buti_titulo));
        barraTiempo.setProgress(Math.max(0, restanteMs * 100 / (SEGUNDOS_POR_PREGUNTA * 1000)));
    }

    private void responder(int elegido, int correcta) {

        if (!esperandoRespuesta) return;
        esperandoRespuesta = false;
        detenerTemporizador();

        boolean acierto = elegido == correcta;

        // Pintar opciones
        for (int i = 0; i < contenedorOpciones.getChildCount(); i++) {
            View b = contenedorOpciones.getChildAt(i);
            b.setEnabled(false);
            if (i == correcta) {
                b.setBackgroundTintList(ColorStateList.valueOf(color(R.color.buti_verde)));
                ((Button) b).setTextColor(color(R.color.buti_crema));
            } else if (i == elegido) {
                b.setBackgroundTintList(ColorStateList.valueOf(color(R.color.buti_naranja)));
                ((Button) b).setTextColor(color(R.color.buti_crema));
            }
        }

        Map<String, Object> p = preguntas.get(indice);

        if (acierto) {
            int bono = Math.round(BONO_RAPIDEZ_MAX * (restanteMs / (float) (SEGUNDOS_POR_PREGUNTA * 1000)));
            int ganados = PUNTOS_ACIERTO + Math.max(0, bono);
            misPuntos += ganados;
            misAciertos++;
            txtMensaje.setTextColor(color(R.color.buti_exito));
            txtMensaje.setText(getString(R.string.jue_correcto_puntos, ganados));
            imgPersonaje.setImageResource(R.drawable.ic_colibri_feliz);
            SonidosJuego.tocar(requireContext(), SonidosJuego.Efecto.ACIERTO);
            SonidosJuego.decirPalabra(requireContext(), texto(p.get("cat")), texto(p.get("es")), 200);
        } else {
            txtMensaje.setTextColor(color(R.color.nivel_rosa));
            txtMensaje.setText(elegido < 0 ? getString(R.string.jue_se_acabo_era, texto(p.get("es")))
                    : getString(R.string.jue_era, texto(p.get("es"))));
            imgPersonaje.setImageResource(R.drawable.ic_colibri_normal);
            SonidosJuego.tocar(requireContext(), SonidosJuego.Efecto.ERROR);
        }

        indice++;

        // Subir mi avance para que el rival lo vea.
        if (refSala != null) {
            Map<String, Object> cambios = new HashMap<>();
            cambios.put("puntos/" + miUid, misPuntos);
            cambios.put("avance/" + miUid, indice);
            refSala.updateChildren(cambios);
        }

        actualizarMarcador();
        handler.postDelayed(this::mostrarPregunta, acierto ? 900 : 1300);
    }

    private void terminarMiParte() {
        yoTermine = true;
        detenerTemporizador();
        contenedorOpciones.removeAllViews();
        contenedorOpciones.setVisibility(View.GONE);
        txtNumeroPregunta.setText(getString(R.string.t_listo));
        txtTiempo.setText("");
        barraTiempo.setProgress(0);
        txtPregunta.setText(getString(R.string.t_tus_puntos));
        txtPalabra.setText(String.valueOf(misPuntos));
        txtMensaje.setText(misAciertos + " de " + preguntas.size() + " correctas");
        txtEsperandoFin.setVisibility(View.VISIBLE);
        revisarFin();
    }

    private void actualizarMarcador() {
        txtPuntosYo.setText(String.valueOf(misPuntos));
        txtPuntosRival.setText(String.valueOf(rivalPuntos));
        txtNombreRival.setText(rivalNombre);
        txtAvanceRival.setText(rivalSalio ? getString(R.string.t_salio) : rivalAvance + "/" + preguntas.size());
    }

    /** Se acaba cuando los dos terminaron, o cuando el rival se salió. */
    private void revisarFin() {

        if (resultadoMostrado || !partidaIniciada) return;

        boolean rivalTermino = rivalAvance >= preguntas.size();

        if (rivalSalio && !rivalTermino) {
            mostrarResultado(true);
            return;
        }
        if (yoTermine && rivalTermino) {
            mostrarResultado(false);
        }
    }

    private void mostrarResultado(boolean rivalAbandono) {

        resultadoMostrado = true;
        esperandoRespuesta = false;
        detenerTemporizador();
        handler.removeCallbacksAndMessages(null);
        dejarDeEscuchar();

        if (refSala != null) {
            refSala.child("salio").child(miUid).onDisconnect().cancel();
            if (soyCreador) refSala.child("estado").setValue("terminada");
        }

        boolean gane = rivalAbandono || misPuntos > rivalPuntos;
        boolean empate = !rivalAbandono && misPuntos == rivalPuntos;
        int puntosGanados = misPuntos + (gane ? BONO_GANADOR : 0);

        ResultadoButi.Datos datos = new ResultadoButi.Datos();
        datos.etiqueta = getString(R.string.jue_duelo_etiqueta, codigo);
        if (rivalAbandono) {
            datos.titulo = getString(R.string.t_ganaste);
            datos.mensaje = getString(R.string.jue_rival_salio, rivalNombre, BONO_GANADOR);
        } else if (empate) {
            datos.titulo = getString(R.string.t_empate);
            datos.mensaje = getString(R.string.jue_empate_msg, misPuntos);
        } else if (gane) {
            datos.titulo = getString(R.string.t_ganaste_el_duelo);
            datos.mensaje = getString(R.string.jue_ganaste_msg, misPuntos, rivalNombre, rivalPuntos, BONO_GANADOR);
        } else {
            datos.titulo = getString(R.string.t_buen_duelo);
            datos.mensaje = getString(R.string.jue_perdiste_msg, misPuntos, rivalNombre, rivalPuntos);
        }
        datos.correctas = misAciertos;
        datos.total = preguntas.size();
        datos.puntos = puntosGanados;
        datos.exito = gane || empate;

        SonidosJuego.tocar(requireContext(), gane ? SonidosJuego.Efecto.VICTORIA : SonidosJuego.Efecto.ACIERTO);

        ResultadoButi.mostrarYGuardar(
                requireContext(),
                datos,
                getString(R.string.t_otro_duelo),
                () -> { if (isAdded()) reiniciar(); },
                getString(R.string.t_salir),
                () -> { if (isAdded()) NavHostFragment.findNavController(this).navigateUp(); }
        );
    }

    private void reiniciar() {
        // El creador borra la sala al terminar (ya nadie la necesita).
        if (refSala != null && soyCreador) refSala.removeValue();

        refSala = null;
        codigo = null;
        partidaIniciada = false;
        resultadoMostrado = false;
        yoTermine = false;
        rivalUid = null;
        rivalNombre = getString(R.string.jue_rival);
        rivalPuntos = 0;
        rivalAvance = 0;
        rivalSalio = false;
        preguntas.clear();
        txtCodigoUnirse.setText("");
        txtErrorUnirse.setVisibility(View.GONE);
        imgPersonaje.setImageResource(R.drawable.ic_colibri_feliz);
        mostrar(layoutMenu);
    }

    // =========================================================
    // SALIR
    // =========================================================

    private void intentarSalir() {

        if (partidaIniciada && !resultadoMostrado) {
            new ButiDialogo(requireContext()).mostrarConfirmacion(
                    getString(R.string.t_salir_del_duelo),
                    getString(R.string.jue_salir_duelo_msg, rivalNombre),
                    getString(R.string.t_salir),
                    getString(R.string.t_seguir_jugando),
                    this::abandonar,
                    null);
            return;
        }

        if (layoutEspera.getVisibility() == View.VISIBLE) cancelarSala();
        NavHostFragment.findNavController(this).navigateUp();
    }

    private void abandonar() {
        if (refSala != null) refSala.child("salio").child(miUid).setValue(true);
        resultadoMostrado = true;
        dejarDeEscuchar();
        NavHostFragment.findNavController(this).navigateUp();
    }

    @Override
    public void onDestroyView() {
        detenerTemporizador();
        handler.removeCallbacksAndMessages(null);
        SonidosJuego.detener();

        if (refSala != null) {
            if (!partidaIniciada && soyCreador) {
                refSala.removeValue();          // nadie llegó: se borra la sala
            } else if (partidaIniciada && !resultadoMostrado) {
                refSala.child("salio").child(miUid).setValue(true);
            } else if (resultadoMostrado && soyCreador) {
                refSala.removeValue();
            }
        }
        dejarDeEscuchar();
        super.onDestroyView();
    }

    // =========================================================
    // AYUDAS
    // =========================================================

    private void animarEspera() {
        imgEspera.animate().cancel();
        imgEspera.setTranslationY(0f);
        imgEspera.animate().translationY(-dp(12)).setDuration(700)
                .withEndAction(() -> {
                    if (isAdded() && layoutEspera.getVisibility() == View.VISIBLE) {
                        imgEspera.animate().translationY(0f).setDuration(700)
                                .withEndAction(this::animarEspera).start();
                    }
                }).start();
    }

    private void ocultarTeclado() {
        InputMethodManager imm = (InputMethodManager) requireContext()
                .getSystemService(android.content.Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(txtCodigoUnirse.getWindowToken(), 0);
    }

    /** Explica el error real de Firebase (permisos, red u otro). */
    private String explicarError(DatabaseError error) {
        if (error.getCode() == DatabaseError.PERMISSION_DENIED) {
            return getString(R.string.t_firebase_no_dio_permiso_para_usar_las_sa);
        }
        if (error.getCode() == DatabaseError.NETWORK_ERROR
                || error.getCode() == DatabaseError.DISCONNECTED) {
            return getString(R.string.t_se_perdio_la_conexion_con_el_servidor_in);
        }
        return getString(R.string.jue_error_firebase, error.getMessage());
    }

    private static String texto(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    private static int numero(Object o) {
        if (o instanceof Number) return ((Number) o).intValue();
        try {
            return Integer.parseInt(String.valueOf(o));
        } catch (Exception e) {
            return -1;
        }
    }

    private static boolean contiene(List<String> lista, String t) {
        for (String s : lista) if (s.equalsIgnoreCase(t)) return true;
        return false;
    }

    private int color(int recurso) {
        return ContextCompat.getColor(requireContext(), recurso);
    }

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }
}