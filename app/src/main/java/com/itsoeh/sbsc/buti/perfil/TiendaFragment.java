package com.itsoeh.sbsc.buti.perfil;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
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
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.itsoeh.sbsc.buti.ButiDialogo;
import com.itsoeh.sbsc.buti.FotoPerfil;
import com.itsoeh.sbsc.buti.ProgresoButi;
import com.itsoeh.sbsc.buti.R;
import com.itsoeh.sbsc.buti.SonidosJuego;
import com.itsoeh.sbsc.buti.TextoConIconos;
import com.itsoeh.sbsc.buti.TextosButi;
import com.itsoeh.sbsc.buti.TiendaButi;

import java.util.List;

/**
 * Tienda de diamantes · B'ÜTI
 *
 * Arriba se ve tu avatar con el marco que estás probando.
 * Marcos: se compran una vez y te los pones o quitas cuando quieras.
 * Avatares de temporada: solo se compran en su temporada, pero se quedan para siempre
 * y aparecen también en la ventana de "Elegir avatar".
 */
public class TiendaFragment extends Fragment {

    private TextView txtDiamantes;
    private TextView txtTituloVista;
    private TextView txtDetalleVista;
    private ImageView imgFoto;
    private TextView txtIniciales;
    private ImageView imgMarco;
    private MaterialButton btnQuitarMarco;
    private GridLayout gridMarcos;
    private GridLayout gridAvatares;
    private TextView txtSinMarcos;
    private TextView txtSinAvatares;

    private int diamantes = 0;
    private String avatarActual = null;
    private boolean tieneFoto = false;

    // Lo que el usuario se está probando (solo en la vista previa).
    @Nullable private String marcoProbando = null;
    @Nullable private String avatarProbando = null;

    private DatabaseReference refUsuario;
    private ValueEventListener escuchaDiamantes;
    private ValueEventListener escuchaAvatar;
    private ValueEventListener escuchaFoto;

    private final TiendaButi.AlCambiar alCambiarTienda = () -> {
        if (isAdded() && getView() != null) getView().post(this::pintarTodo);
    };

    public TiendaFragment() {
        super(R.layout.fragment_tienda);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        SonidosJuego.preparar(requireContext());

        txtDiamantes = view.findViewById(R.id.txtDiamantesTienda);
        txtTituloVista = view.findViewById(R.id.txtTituloVistaTienda);
        txtDetalleVista = view.findViewById(R.id.txtDetalleVistaTienda);
        imgFoto = view.findViewById(R.id.imgFotoTienda);
        txtIniciales = view.findViewById(R.id.txtInicialesTienda);
        imgMarco = view.findViewById(R.id.imgMarcoTienda);
        btnQuitarMarco = view.findViewById(R.id.btnQuitarMarcoTienda);
        gridMarcos = view.findViewById(R.id.gridMarcosTienda);
        gridAvatares = view.findViewById(R.id.gridAvataresTienda);
        txtSinMarcos = view.findViewById(R.id.txtSinMarcosTienda);
        txtSinAvatares = view.findViewById(R.id.txtSinAvataresTienda);

        view.findViewById(R.id.btnVolverTienda).setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());

        btnQuitarMarco.setOnClickListener(v -> quitarMarco());

        // Tu foto o avatar real, en vivo.
        FotoPerfil.mostrar(getViewLifecycleOwner(), imgFoto, txtIniciales, null);

        TextView txtComoGanar = view.findViewById(R.id.txtComoGanarTienda);
        String como = getString(R.string.tie_como_ganar, ProgresoButi.DIAMANTES_ETAPA,
                ProgresoButi.DIAMANTES_NIVEL, ProgresoButi.DIAMANTES_TRES_ESTRELLAS, ProgresoButi.DIAMANTES_RACHA_7);
        txtComoGanar.setText(TextoConIconos.aplicar(requireContext(), como, txtComoGanar.getTextSize()));

        escucharUsuario();
        TiendaButi.escuchar(alCambiarTienda);

        pintarTodo();
    }

    // ------------------------------------------------
    // DATOS DEL USUARIO
    // ------------------------------------------------

    private void escucharUsuario() {

        FirebaseUser usuario = FirebaseAuth.getInstance().getCurrentUser();
        if (usuario == null) return;

        refUsuario = FirebaseDatabase.getInstance().getReference("usuarios").child(usuario.getUid());

        escuchaDiamantes = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Long d = snapshot.getValue(Long.class);
                diamantes = d == null ? 0 : d.intValue();
                if (txtDiamantes != null) txtDiamantes.setText(String.valueOf(diamantes));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };

        escuchaAvatar = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                avatarActual = snapshot.getValue(String.class);
                if (isAdded()) pintarTodo();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };

        escuchaFoto = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                tieneFoto = !TextUtils.isEmpty(snapshot.getValue(String.class));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };

        refUsuario.child("diamantes").addValueEventListener(escuchaDiamantes);
        refUsuario.child("avatar").addValueEventListener(escuchaAvatar);
        refUsuario.child("fotoPerfilBase64").addValueEventListener(escuchaFoto);
    }

    // ------------------------------------------------
    // PINTAR
    // ------------------------------------------------

    private void pintarTodo() {
        if (!isAdded() || gridMarcos == null) return;
        pintarVistaPrevia();
        pintarGrid(gridMarcos, txtSinMarcos, TiendaButi.Tipo.MARCO);
        pintarGrid(gridAvatares, txtSinAvatares, TiendaButi.Tipo.AVATAR);
    }

    private void pintarVistaPrevia() {

        String marcoPuesto = TiendaButi.marcoActual();
        String marco = marcoProbando != null ? marcoProbando : marcoPuesto;

        TiendaButi.ponerMarco(imgMarco, marco);

        // Avatar que se está probando (encima de tu foto real).
        if (avatarProbando != null) {
            int r = TiendaButi.recurso(requireContext(), avatarProbando);
            if (r != 0) {
                imgFoto.setPadding(0, 0, 0, 0);
                imgFoto.setScaleType(ImageView.ScaleType.CENTER_CROP);
                imgFoto.setImageResource(r);
                imgFoto.setVisibility(View.VISIBLE);
                txtIniciales.setVisibility(View.GONE);
            }
        }

        boolean probando = marcoProbando != null || avatarProbando != null;

        if (probando) {
            TiendaButi.Articulo a = TiendaButi.buscar(avatarProbando != null ? avatarProbando : marcoProbando);
            txtTituloVista.setText(a == null ? getString(R.string.t_probando) : getString(R.string.tie_probando, nombreDe(a)));
            txtDetalleVista.setText(a == null ? "" : TextosButi.texto(requireContext(), a.descripcion));
        } else {
            TiendaButi.Articulo puesto = TiendaButi.buscar(marcoPuesto);
            txtTituloVista.setText(getString(R.string.t_asi_te_ves));
            txtDetalleVista.setText(puesto == null
                    ? getString(R.string.t_toca_un_marco_o_un_avatar_para_probartel)
                    : getString(R.string.tie_llevas_marco, nombreDe(puesto)));
        }

        btnQuitarMarco.setVisibility(marcoPuesto != null && !probando ? View.VISIBLE : View.GONE);
    }

    private void pintarGrid(GridLayout grid, TextView vacio, TiendaButi.Tipo tipo) {

        grid.removeAllViews();

        List<TiendaButi.Articulo> lista = TiendaButi.disponibles(requireContext(), tipo);
        vacio.setVisibility(lista.isEmpty() ? View.VISIBLE : View.GONE);

        for (TiendaButi.Articulo a : lista) {

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = GridLayout.LayoutParams.WRAP_CONTENT;
            params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            params.setMargins(dp(5), dp(5), dp(5), dp(5));

            grid.addView(crearTarjeta(a), params);
        }
    }

    private View crearTarjeta(TiendaButi.Articulo a) {

        Context c = requireContext();

        boolean comprado = TiendaButi.comprado(a.id);
        boolean puesto = a.tipo == TiendaButi.Tipo.MARCO
                ? a.id.equals(TiendaButi.marcoActual())
                : a.id.equals(avatarActual);
        boolean bloqueado = !comprado && !a.disponibleHoy();
        boolean probandoEste = a.id.equals(marcoProbando) || a.id.equals(avatarProbando);

        LinearLayout tarjeta = new LinearLayout(c);
        tarjeta.setOrientation(LinearLayout.VERTICAL);
        tarjeta.setGravity(Gravity.CENTER_HORIZONTAL);
        tarjeta.setBackgroundResource(R.drawable.bg_reto_tarjeta);
        tarjeta.setElevation(dp(probandoEste ? 6 : 2));
        tarjeta.setPadding(dp(10), dp(12), dp(10), dp(12));
        tarjeta.setClickable(true);
        tarjeta.setFocusable(true);

        // ---------- Vista del artículo ----------
        FrameLayout vista = new FrameLayout(c);

        FrameLayout circulo = new FrameLayout(c);
        circulo.setBackgroundResource(R.drawable.bg_avatar_crema);
        circulo.setClipToOutline(true);

        ImageView dibujo = new ImageView(c);
        if (a.tipo == TiendaButi.Tipo.MARCO) {
            dibujo.setImageResource(R.drawable.ic_colibri_feliz);
            dibujo.setScaleType(ImageView.ScaleType.FIT_CENTER);
            dibujo.setPadding(dp(12), dp(12), dp(12), dp(12));
        } else {
            TiendaButi.ponerImagen(dibujo, a.id);
            dibujo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        }
        circulo.addView(dibujo, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        FrameLayout.LayoutParams pc = new FrameLayout.LayoutParams(dp(76), dp(76), Gravity.CENTER);
        vista.addView(circulo, pc);

        if (a.tipo == TiendaButi.Tipo.MARCO) {
            ImageView marco = new ImageView(c);
            TiendaButi.ponerImagen(marco, a.id);
            marco.setScaleType(ImageView.ScaleType.FIT_CENTER);
            vista.addView(marco, new FrameLayout.LayoutParams(dp(88), dp(88), Gravity.CENTER));
        }

        tarjeta.addView(vista, new LinearLayout.LayoutParams(dp(88), dp(88)));

        // ---------- Nombre ----------
        TextView nombre = new TextView(c);
        nombre.setText(nombreDe(a));
        nombre.setTextColor(color(R.color.buti_titulo));
        nombre.setTextSize(15);
        nombre.setTypeface(null, Typeface.BOLD);
        nombre.setGravity(Gravity.CENTER);
        nombre.setPadding(0, dp(6), 0, 0);
        tarjeta.addView(nombre);

        // ---------- Detalle ----------
        TextView detalle = new TextView(c);
        detalle.setTextSize(12);
        detalle.setGravity(Gravity.CENTER);
        detalle.setMaxLines(2);

        if (a.tieneTemporada()) {
            detalle.setText(a.textoTemporada(requireContext()));
            detalle.setTextColor(color(a.disponibleHoy() ? R.color.buti_exito : R.color.buti_texto_secundario));
        } else {
            detalle.setText(TextosButi.texto(requireContext(), a.descripcion));
            detalle.setTextColor(color(R.color.buti_texto_secundario));
        }
        tarjeta.addView(detalle);

        // ---------- Botón ----------
        MaterialButton boton = new MaterialButton(c);
        boton.setAllCaps(false);
        boton.setTextSize(14);
        boton.setTypeface(null, Typeface.BOLD);
        boton.setCornerRadius(dp(14));
        boton.setInsetTop(0);
        boton.setInsetBottom(0);

        if (puesto && comprado) {
            boton.setText(getString(R.string.t_puesto));
            boton.setEnabled(false);
            boton.setBackgroundTintList(ContextCompat.getColorStateList(c, R.color.buti_verde));
            boton.setTextColor(color(R.color.buti_crema));
        } else if (comprado) {
            boton.setText(getString(R.string.t_ponermelo));
            boton.setBackgroundTintList(ContextCompat.getColorStateList(c, R.color.buti_acento));
            boton.setTextColor(color(R.color.buti_sobre_acento));
            boton.setOnClickListener(v -> ponerse(a));
        } else if (bloqueado) {
            boton.setText(getString(R.string.t_fuera_de_temporada));
            boton.setEnabled(false);
            boton.setBackgroundTintList(ContextCompat.getColorStateList(c, R.color.buti_borde));
            boton.setTextColor(color(R.color.buti_texto_secundario));
            tarjeta.setAlpha(0.6f);
        } else {
            boton.setText(TextoConIconos.aplicar(c, "[diamante] " + a.precio, boton.getTextSize()));
            boton.setBackgroundTintList(ContextCompat.getColorStateList(c, R.color.buti_dorado));
            boton.setTextColor(color(R.color.buti_vino));
            boton.setOnClickListener(v -> confirmarCompra(a));
        }

        LinearLayout.LayoutParams pb = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(44));
        pb.topMargin = dp(8);
        tarjeta.addView(boton, pb);

        // Tocar la tarjeta: probártelo arriba.
        tarjeta.setOnClickListener(v -> probar(a));

        return tarjeta;
    }

    // ------------------------------------------------
    // ACCIONES
    // ------------------------------------------------

    private void probar(TiendaButi.Articulo a) {

        if (a.tipo == TiendaButi.Tipo.MARCO) {
            marcoProbando = a.id.equals(marcoProbando) ? null : a.id;
        } else {
            avatarProbando = a.id.equals(avatarProbando) ? null : a.id;
            if (avatarProbando == null) {
                // Regresa a tu foto/avatar real.
                FotoPerfil.mostrar(getViewLifecycleOwner(), imgFoto, txtIniciales, null);
            }
        }

        SonidosJuego.tocar(requireContext(), SonidosJuego.Efecto.TIC);
        pintarTodo();
    }

    private void confirmarCompra(TiendaButi.Articulo a) {

        if (diamantes < a.precio) {
            int faltan = a.precio - diamantes;
            new ButiDialogo(requireContext()).mostrarInfo(
                    getString(R.string.t_te_faltan_diamantes),
                    getString(R.string.tie_faltan, faltan, nombreDe(a)),
                    null);
            return;
        }

        new ButiDialogo(requireContext()).mostrarConfirmacion(
                getString(R.string.tie_comprar_titulo, nombreDe(a)),
                getString(R.string.tie_comprar_msg, a.precio, diamantes - a.precio),
                getString(R.string.t_comprar),
                getString(R.string.t_ahora_no),
                () -> comprar(a),
                null);
    }

    private void comprar(TiendaButi.Articulo a) {

        TiendaButi.comprar(a, resultado -> {
            if (!isAdded()) return;

            switch (resultado) {
                case LISTO:
                    SonidosJuego.tocar(requireContext(), SonidosJuego.Efecto.VICTORIA);
                    new ButiDialogo(requireContext()).mostrarConfirmacion(
                            getString(R.string.t_es_tuyo),
                            a.tipo == TiendaButi.Tipo.MARCO
                                    ? getString(R.string.tie_compraste_marco, nombreDe(a))
                                    : getString(R.string.tie_compraste_avatar, nombreDe(a)),
                            getString(R.string.t_ponermelo),
                            getString(R.string.t_despues),
                            () -> ponerse(a),
                            null);
                    break;

                case SIN_DIAMANTES:
                    new ButiDialogo(requireContext()).mostrarInfo(
                            getString(R.string.t_te_faltan_diamantes),
                            getString(R.string.tie_no_alcanza, nombreDe(a)),
                            null);
                    break;

                case FUERA_DE_TEMPORADA:
                    new ButiDialogo(requireContext()).mostrarInfo(
                            getString(R.string.t_fuera_de_temporada),
                            getString(R.string.tie_solo_temporada, nombreDe(a), a.textoTemporadaMinusculas(requireContext())),
                            null);
                    break;

                case YA_LO_TIENES:
                    ponerse(a);
                    break;

                default:
                    new ButiDialogo(requireContext()).mostrarError(
                            getString(R.string.t_no_se_pudo_comprar),
                            getString(R.string.t_revisa_tu_conexion_a_internet_e_intental));
            }
        });
    }

    private void ponerse(TiendaButi.Articulo a) {

        if (a.tipo == TiendaButi.Tipo.MARCO) {
            marcoProbando = null;
            TiendaButi.usarMarco(a.id, r -> {
                if (!isAdded()) return;
                if (r != TiendaButi.Resultado.LISTO) errorConexion();
            });
            return;
        }

        Runnable guardar = () -> FotoPerfil.guardarAvatar(a.id, exito -> {
            if (!isAdded()) return;
            if (!exito) {
                errorConexion();
                return;
            }
            avatarProbando = null;
            new ButiDialogo(requireContext()).mostrarExito(
                    getString(R.string.t_nuevo_avatar),
                    getString(R.string.t_ya_se_ve_en_tu_perfil_en_el_menu_y_en_in),
                    null);
        });

        if (tieneFoto) {
            new ButiDialogo(requireContext()).mostrarConfirmacion(
                    getString(R.string.t_cambiar_tu_foto),
                    getString(R.string.tie_reemplaza_foto, nombreDe(a)),
                    getString(R.string.t_si_cambiar),
                    getString(R.string.t_cancelar),
                    guardar,
                    null);
        } else {
            guardar.run();
        }
    }

    private void quitarMarco() {
        TiendaButi.usarMarco(null, r -> {
            if (isAdded() && r != TiendaButi.Resultado.LISTO) errorConexion();
        });
    }

    private void errorConexion() {
        new ButiDialogo(requireContext()).mostrarError(
                getString(R.string.t_no_se_pudo_guardar),
                getString(R.string.t_revisa_tu_conexion_a_internet_e_intental_2));
    }

    // ------------------------------------------------
    // CICLO DE VIDA Y AYUDAS
    // ------------------------------------------------

    @Override
    public void onDestroyView() {
        TiendaButi.dejarDeEscuchar(alCambiarTienda);

        if (refUsuario != null) {
            if (escuchaDiamantes != null) refUsuario.child("diamantes").removeEventListener(escuchaDiamantes);
            if (escuchaAvatar != null) refUsuario.child("avatar").removeEventListener(escuchaAvatar);
            if (escuchaFoto != null) refUsuario.child("fotoPerfilBase64").removeEventListener(escuchaFoto);
        }

        gridMarcos = null;
        gridAvatares = null;
        super.onDestroyView();
    }

    private int color(int recurso) {
        return ContextCompat.getColor(requireContext(), recurso);
    }

    private int dp(float valor) {
        return (int) (valor * getResources().getDisplayMetrics().density);
    }

    /** Nombre del artículo en el idioma de la app. */
    private String nombreDe(TiendaButi.Articulo a) {
        return TextosButi.texto(requireContext(), a.nombre);
    }
}