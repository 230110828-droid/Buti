package com.itsoeh.sbsc.buti.comunidad;

import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;
import com.itsoeh.sbsc.buti.ButiAviso;
import com.itsoeh.sbsc.buti.ButiDialogo;
import com.itsoeh.sbsc.buti.PantallaButi;
import com.itsoeh.sbsc.buti.R;
import com.itsoeh.sbsc.buti.TextosButi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Comunidad · B'ÜTI
 *
 * - Arriba: botón para compartir una foto (va a revisión).
 * - "Mis fotos": el estado de lo que subí (en revisión, publicada, no aprobada).
 * - "Fotos de la comunidad": las que ya aprobó un administrador (las 30 más nuevas).
 * - Tocar una foto la abre completa en pantalla (se puede acercar con los dedos).
 * - Cada quien puede calificar con 1 a 5 estrellas las fotos de los demás.
 */
public class ComunidadFragment extends Fragment {

    private static final int CUANTAS = 30;

    private TextView txtInfoMisFotos;
    private TextView txtEstadoFeed;
    private LinearLayout contenedorMisFotos;
    private LinearLayout contenedorFeed;

    private final ExecutorService trabajo = Executors.newSingleThreadExecutor();
    private final Handler principal = new Handler(Looper.getMainLooper());

    private Query consultaFeed;
    private ValueEventListener escuchaFeed;
    private DatabaseReference refMias;
    private ValueEventListener escuchaMias;

    // Calificaciones (estrellas) de todas las fotos, en vivo.
    private DatabaseReference refCalificaciones;
    private ValueEventListener escuchaCalificaciones;
    private DataSnapshot calificaciones;
    private final Map<String, List<FilaEstrellas>> filasEstrellas = new HashMap<>();
    private String miUid = "";

    private int misActivas = 0;      // en revisión + publicadas
    private String miNombre = "";

    private ActivityResultLauncher<String> selectorFoto;

    public ComunidadFragment() {
        super(R.layout.fragment_comunidad);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        selectorFoto = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> { if (uri != null) prepararFoto(uri); });
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        txtInfoMisFotos = view.findViewById(R.id.txtInfoMisFotos);
        txtEstadoFeed = view.findViewById(R.id.txtEstadoFeed);
        contenedorMisFotos = view.findViewById(R.id.contenedorMisFotos);
        contenedorFeed = view.findViewById(R.id.contenedorFeedComunidad);

        txtInfoMisFotos.setText(getString(R.string.com_mis_fotos_info, ComunidadButi.MAX_FOTOS));

        view.findViewById(R.id.btnCompartirFotoComunidad).setOnClickListener(v -> intentarCompartir());

        FirebaseUser usuario = FirebaseAuth.getInstance().getCurrentUser();
        if (usuario != null) {
            miUid = usuario.getUid();
            miNombre = usuario.getDisplayName() == null ? "" : usuario.getDisplayName();
            leerMiNombre(usuario.getUid());
            escucharMisFotos(usuario.getUid());
        }

        escucharFeed();
        escucharCalificaciones();
    }

    // =========================================================
    // DATOS
    // =========================================================

    private void leerMiNombre(String uid) {
        ComunidadButi.raiz().child("usuarios").child(uid).child("nombre")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot s) {
                        String n = s.getValue(String.class);
                        if (!TextUtils.isEmpty(n)) miNombre = n.trim();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError e) {
                    }
                });
    }

    private void escucharMisFotos(String uid) {

        refMias = ComunidadButi.raiz().child("usuarios").child(uid).child("publicaciones");

        escuchaMias = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded() || contenedorMisFotos == null) return;

                contenedorMisFotos.removeAllViews();
                misActivas = 0;

                List<DataSnapshot> lista = new ArrayList<>();
                for (DataSnapshot h : snapshot.getChildren()) lista.add(h);
                Collections.reverse(lista);   // las más nuevas primero

                for (DataSnapshot h : lista) {
                    String estado = h.child("estado").getValue(String.class);
                    if (!ComunidadButi.RECHAZADA.equals(estado)) misActivas++;
                    contenedorMisFotos.addView(filaMia(h));
                }

                if (lista.isEmpty()) {
                    TextView vacio = texto(getString(R.string.com_sin_mias), 14, false,
                            R.color.buti_texto_secundario);
                    vacio.setPadding(0, dp(4), 0, 0);
                    contenedorMisFotos.addView(vacio);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };

        refMias.addValueEventListener(escuchaMias);
    }

    private void escucharFeed() {

        consultaFeed = ComunidadButi.raiz().child("comunidad").child("aprobadas")
                .orderByChild("fecha").limitToLast(CUANTAS);

        escuchaFeed = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded() || contenedorFeed == null) return;

                contenedorFeed.removeAllViews();
                quitarFilasDelFeed();

                List<DataSnapshot> lista = new ArrayList<>();
                for (DataSnapshot h : snapshot.getChildren()) lista.add(h);
                Collections.reverse(lista);

                if (lista.isEmpty()) {
                    txtEstadoFeed.setText(getString(R.string.com_vacio));
                    txtEstadoFeed.setVisibility(View.VISIBLE);
                    return;
                }

                txtEstadoFeed.setVisibility(View.GONE);
                for (DataSnapshot h : lista) contenedorFeed.addView(tarjeta(h));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (!isAdded()) return;
                txtEstadoFeed.setText(getString(R.string.com_error_permiso));
            }
        };

        consultaFeed.addValueEventListener(escuchaFeed);
    }

    // =========================================================
    // TARJETAS
    // =========================================================

    private View tarjeta(DataSnapshot p) {

        String id = p.getKey();
        String lugar = p.child("lugar").getValue(String.class);
        String descripcion = p.child("descripcion").getValue(String.class);
        String nombre = p.child("nombre").getValue(String.class);
        String foto = p.child("foto").getValue(String.class);
        Long fecha = p.child("fecha").getValue(Long.class);

        MaterialCardView tarjeta = new MaterialCardView(requireContext());
        tarjeta.setCardBackgroundColor(color(R.color.buti_superficie));
        tarjeta.setRadius(dp(20));
        tarjeta.setCardElevation(dp(3));
        tarjeta.setStrokeColor(color(R.color.buti_borde));
        tarjeta.setStrokeWidth(dp(1));

        LinearLayout.LayoutParams lpTarjeta = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lpTarjeta.topMargin = dp(12);
        tarjeta.setLayoutParams(lpTarjeta);

        LinearLayout interior = new LinearLayout(requireContext());
        interior.setOrientation(LinearLayout.VERTICAL);
        tarjeta.addView(interior);

        // Foto (se decodifica fuera del hilo principal).
        // Se ve COMPLETA (sin recortar), con su forma original y un alto máximo.
        ImageView imagen = new ImageView(requireContext());
        imagen.setAdjustViewBounds(true);
        imagen.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imagen.setMinimumHeight(dp(180));
        imagen.setMaxHeight(dp(460));
        imagen.setBackgroundColor(color(R.color.buti_superficie_alt));
        imagen.setContentDescription(getString(R.string.com_foto_desc, nombreLugar(lugar))
                + ". " + getString(R.string.com_ver_completa));
        interior.addView(imagen, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        cargarFoto(imagen, foto);

        String uidAutor = p.child("uid").getValue(String.class);
        boolean propia = !TextUtils.isEmpty(miUid) && miUid.equals(uidAutor);

        imagen.setOnClickListener(v -> abrirVisor(id, foto, lugar, nombre, descripcion, propia));

        LinearLayout textos = new LinearLayout(requireContext());
        textos.setOrientation(LinearLayout.VERTICAL);
        textos.setPadding(dp(14), dp(12), dp(14), dp(12));
        interior.addView(textos);

        TextView etiqueta = texto(nombreLugar(lugar).toUpperCase(), 10, true, R.color.buti_resalte);
        etiqueta.setLetterSpacing(0.08f);
        etiqueta.setBackgroundResource(R.drawable.bg_practicar_etiqueta);
        etiqueta.setPadding(dp(9), dp(3), dp(9), dp(3));
        LinearLayout.LayoutParams lpEtiqueta = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        textos.addView(etiqueta, lpEtiqueta);

        if (!TextUtils.isEmpty(descripcion)) {
            TextView desc = texto(descripcion, 15, false, R.color.buti_titulo);
            desc.setPadding(0, dp(8), 0, 0);
            desc.setLineSpacing(dp(2), 1f);
            textos.addView(desc);
        }

        LinearLayout pie = new LinearLayout(requireContext());
        pie.setOrientation(LinearLayout.HORIZONTAL);
        pie.setGravity(Gravity.CENTER_VERTICAL);
        pie.setPadding(0, dp(8), 0, 0);
        textos.addView(pie);

        TextView autor = texto(getString(R.string.com_por,
                        TextUtils.isEmpty(nombre) ? getString(R.string.t_usuario) : nombre,
                        fecha == null ? "" : DateFormat.getMediumDateFormat(requireContext()).format(new Date(fecha))),
                12, false, R.color.buti_texto_secundario);
        pie.addView(autor, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView reportar = texto(getString(R.string.com_reportar), 12, true, R.color.nivel_rosa);
        reportar.setPadding(dp(10), dp(6), 0, dp(6));
        reportar.setOnClickListener(v -> confirmarReporte(id));
        pie.addView(reportar);

        // Estrellas
        FilaEstrellas estrellas = new FilaEstrellas(id, propia, false);
        LinearLayout.LayoutParams lpEstrellas = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lpEstrellas.topMargin = dp(8);
        textos.addView(estrellas.raiz, lpEstrellas);
        registrar(estrellas);

        return tarjeta;
    }

    private View filaMia(DataSnapshot p) {

        String lugar = p.child("lugar").getValue(String.class);
        String descripcion = p.child("descripcion").getValue(String.class);
        String estado = p.child("estado").getValue(String.class);
        String motivo = p.child("motivo").getValue(String.class);

        LinearLayout fila = new LinearLayout(requireContext());
        fila.setOrientation(LinearLayout.VERTICAL);
        fila.setBackgroundResource(R.drawable.bg_practicar_tarjeta);
        fila.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(6);
        fila.setLayoutParams(lp);

        LinearLayout arriba = new LinearLayout(requireContext());
        arriba.setOrientation(LinearLayout.HORIZONTAL);
        arriba.setGravity(Gravity.CENTER_VERTICAL);
        fila.addView(arriba);

        arriba.addView(texto(nombreLugar(lugar), 15, true, R.color.buti_titulo),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        int textoEstado;
        int colorEstado;
        if (ComunidadButi.APROBADA.equals(estado)) {
            textoEstado = R.string.com_estado_aprobada;
            colorEstado = R.color.buti_exito;
        } else if (ComunidadButi.RECHAZADA.equals(estado)) {
            textoEstado = R.string.com_estado_rechazada;
            colorEstado = R.color.nivel_rosa;
        } else {
            textoEstado = R.string.com_estado_pendiente;
            colorEstado = R.color.buti_dorado;
        }
        TextView chip = texto(getString(textoEstado), 12, true, colorEstado);
        arriba.addView(chip);

        if (!TextUtils.isEmpty(descripcion)) {
            TextView d = texto(descripcion, 13, false, R.color.buti_texto_secundario);
            d.setMaxLines(2);
            d.setEllipsize(TextUtils.TruncateAt.END);
            d.setPadding(0, dp(4), 0, 0);
            fila.addView(d);
        }

        if (ComunidadButi.RECHAZADA.equals(estado) && !TextUtils.isEmpty(motivo)) {
            TextView m = texto(getString(R.string.com_motivo, motivo), 12, false, R.color.nivel_rosa);
            m.setPadding(0, dp(4), 0, 0);
            fila.addView(m);
        }

        return fila;
    }

    // =========================================================
    // VER LA FOTO COMPLETA
    // =========================================================

    private void abrirVisor(@Nullable String id, @Nullable String foto, @Nullable String lugar,
                            @Nullable String nombre, @Nullable String descripcion, boolean propia) {

        Dialog visor = new Dialog(requireContext(), android.R.style.Theme_Black_NoTitleBar_Fullscreen);

        android.widget.FrameLayout raiz = new android.widget.FrameLayout(requireContext());
        raiz.setBackgroundColor(Color.BLACK);

        FotoZoomView zoom = new FotoZoomView(requireContext());
        zoom.setContentDescription(getString(R.string.com_foto_desc, nombreLugar(lugar)));
        raiz.addView(zoom, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        cargarFoto(zoom, foto);

        // Cerrar (arriba a la derecha)
        MaterialButton cerrar = new MaterialButton(requireContext());
        cerrar.setText(getString(R.string.com_cerrar_foto));
        cerrar.setAllCaps(false);
        cerrar.setTextColor(Color.WHITE);
        cerrar.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0x99000000));
        cerrar.setCornerRadius(dp(20));
        android.widget.FrameLayout.LayoutParams lpCerrar = new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.END);
        lpCerrar.setMargins(dp(12), dp(28), dp(12), dp(12));
        cerrar.setOnClickListener(v -> visor.dismiss());
        raiz.addView(cerrar, lpCerrar);

        // Datos y estrellas (abajo, sobre un velo oscuro)
        LinearLayout abajo = new LinearLayout(requireContext());
        abajo.setOrientation(LinearLayout.VERTICAL);
        abajo.setBackgroundColor(0xB3000000);
        abajo.setPadding(dp(18), dp(14), dp(18), dp(22));

        TextView tLugar = texto(nombreLugar(lugar), 18, true, R.color.buti_dorado);
        abajo.addView(tLugar);

        if (!TextUtils.isEmpty(descripcion)) {
            TextView tDesc = new TextView(requireContext());
            tDesc.setText(descripcion);
            tDesc.setTextSize(15);
            tDesc.setTextColor(Color.WHITE);
            tDesc.setPadding(0, dp(4), 0, 0);
            abajo.addView(tDesc);
        }

        TextView tAutor = new TextView(requireContext());
        tAutor.setText(getString(R.string.com_por,
                TextUtils.isEmpty(nombre) ? getString(R.string.t_usuario) : nombre, ""));
        tAutor.setTextSize(12);
        tAutor.setTextColor(0xCCFFFFFF);
        tAutor.setPadding(0, dp(4), 0, 0);
        abajo.addView(tAutor);

        TextView ayuda = new TextView(requireContext());
        ayuda.setText(getString(R.string.com_ayuda_zoom));
        ayuda.setTextSize(11);
        ayuda.setTextColor(0x99FFFFFF);
        ayuda.setPadding(0, dp(2), 0, 0);
        abajo.addView(ayuda);

        FilaEstrellas estrellas = null;
        if (id != null) {
            estrellas = new FilaEstrellas(id, propia, true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(10);
            abajo.addView(estrellas.raiz, lp);
            registrar(estrellas);
        }

        raiz.addView(abajo, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

        // Un toque en la foto muestra u oculta los datos.
        zoom.setOnClickListener(v -> abajo.setVisibility(
                abajo.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));

        final FilaEstrellas filaVisor = estrellas;
        visor.setOnDismissListener(d -> {
            if (filaVisor != null) quitar(filaVisor);
        });

        visor.setContentView(raiz);
        visor.show();
    }

    // =========================================================
    // ESTRELLAS
    // =========================================================

    private void escucharCalificaciones() {

        refCalificaciones = ComunidadButi.raiz().child("comunidad").child("calificaciones");

        escuchaCalificaciones = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                calificaciones = snapshot;
                for (List<FilaEstrellas> filas : filasEstrellas.values()) {
                    for (FilaEstrellas f : filas) f.pintar();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };

        refCalificaciones.addValueEventListener(escuchaCalificaciones);
    }

    private void registrar(FilaEstrellas fila) {
        List<FilaEstrellas> filas = filasEstrellas.get(fila.id);
        if (filas == null) {
            filas = new ArrayList<>();
            filasEstrellas.put(fila.id, filas);
        }
        filas.add(fila);
        fila.pintar();
    }

    private void quitar(FilaEstrellas fila) {
        List<FilaEstrellas> filas = filasEstrellas.get(fila.id);
        if (filas != null) filas.remove(fila);
    }

    /** Al redibujar el muro se olvidan sus filas (las del visor abierto se quedan). */
    private void quitarFilasDelFeed() {
        for (List<FilaEstrellas> filas : filasEstrellas.values()) {
            for (int i = filas.size() - 1; i >= 0; i--) {
                if (!filas.get(i).enVisor) filas.remove(i);
            }
        }
    }

    private void calificar(String id, int estrellas) {
        ComunidadButi.calificar(id, estrellas, error -> {
            if (!isAdded()) return;
            if (error == null) {
                ButiAviso.mostrar(this, getString(R.string.com_gracias_calificar, estrellas),
                        ButiAviso.Tipo.EXITO);
            } else {
                ButiAviso.mostrar(this, getString(R.string.com_error_calificar), ButiAviso.Tipo.ERROR);
            }
        });
    }

    /** Promedio, cuántas calificaciones y 5 estrellas para tocar. */
    private class FilaEstrellas {

        final String id;
        final boolean propia;
        final boolean enVisor;
        final LinearLayout raiz;
        final ImageView[] estrellas = new ImageView[5];
        final TextView resumen;

        FilaEstrellas(String id, boolean propia, boolean enVisor) {
            this.id = id;
            this.propia = propia;
            this.enVisor = enVisor;

            raiz = new LinearLayout(requireContext());
            raiz.setOrientation(LinearLayout.HORIZONTAL);
            raiz.setGravity(Gravity.CENTER_VERTICAL);

            int tam = dp(enVisor ? 34 : 26);

            for (int i = 0; i < 5; i++) {
                final int valor = i + 1;
                ImageView e = new ImageView(requireContext());
                e.setImageResource(R.drawable.ic_estrella_vacia);
                e.setPadding(dp(2), dp(2), dp(2), dp(2));
                e.setContentDescription(getString(R.string.com_estrella_desc, valor));
                if (!propia) {
                    e.setBackgroundResource(android.R.drawable.list_selector_background);
                    e.setOnClickListener(v -> calificar(id, valor));
                }
                raiz.addView(e, new LinearLayout.LayoutParams(tam, tam));
                estrellas[i] = e;
            }

            resumen = new TextView(requireContext());
            resumen.setTextSize(enVisor ? 13 : 12);
            resumen.setTextColor(enVisor ? 0xDDFFFFFF : color(R.color.buti_texto_secundario));
            resumen.setPadding(dp(8), 0, 0, 0);
            raiz.addView(resumen, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        }

        void pintar() {
            if (!isAdded()) return;

            int suma = 0, cuantas = 0, mia = 0;

            if (calificaciones != null) {
                for (DataSnapshot c : calificaciones.child(id).getChildren()) {
                    Long v = c.getValue(Long.class);
                    if (v == null || v < 1 || v > 5) continue;
                    suma += v;
                    cuantas++;
                    if (miUid.equals(c.getKey())) mia = v.intValue();
                }
            }

            double promedio = cuantas == 0 ? 0 : suma / (double) cuantas;

            // Las estrellas llenas: la calificación propia si ya calificó;
            // si no (o es su foto), el promedio redondeado.
            int llenas = mia > 0 ? mia : (int) Math.round(promedio);
            for (int i = 0; i < 5; i++) {
                estrellas[i].setImageResource(i < llenas ? R.drawable.ic_estrella_llena : R.drawable.ic_estrella_vacia);
            }

            String texto;
            if (cuantas == 0) {
                texto = getString(propia ? R.string.com_tu_foto_sin : R.string.com_califica_primero);
            } else {
                String prom = String.format(java.util.Locale.getDefault(), "%.1f", promedio);
                texto = cuantas == 1
                        ? getString(R.string.com_promedio_una, prom)
                        : getString(R.string.com_promedio, prom, cuantas);
                if (propia) texto = getString(R.string.com_tu_foto) + " · " + texto;
                else if (mia > 0) texto = texto + " · " + getString(R.string.com_tu_calificacion, mia);
            }
            resumen.setText(texto);

            raiz.setContentDescription(texto);
        }
    }

    private void cargarFoto(ImageView imagen, @Nullable String base64) {
        trabajo.execute(() -> {
            Bitmap b = ComunidadButi.decodificar(base64);
            principal.post(() -> { if (isAdded() && b != null) imagen.setImageBitmap(b); });
        });
    }

    // =========================================================
    // COMPARTIR
    // =========================================================

    private void intentarCompartir() {

        if (misActivas >= ComunidadButi.MAX_FOTOS) {
            new ButiDialogo(requireContext()).mostrarInfo(
                    getString(R.string.com_limite_titulo),
                    getString(R.string.com_limite_msg, misActivas),
                    null);
            return;
        }

        selectorFoto.launch("image/*");
    }

    private void prepararFoto(Uri uri) {

        if (!isAdded()) return;
        ButiAviso.mostrar(requireActivity(), getString(R.string.com_procesando), ButiAviso.Tipo.INFO);

        android.content.ContentResolver resolver = requireContext().getContentResolver();
        trabajo.execute(() -> {
            String base64 = ComunidadButi.comprimir(resolver, uri);
            principal.post(() -> {
                if (!isAdded()) return;
                if (base64 == null) {
                    new ButiDialogo(requireContext()).mostrarError(
                            getString(R.string.com_dialogo_titulo), getString(R.string.com_error_foto));
                    return;
                }
                mostrarDialogo(base64);
            });
        });
    }

    private void mostrarDialogo(String base64) {

        Dialog dialog = new Dialog(requireContext());
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_compartir_foto);

        ImageView vista = dialog.findViewById(R.id.imgVistaPreviaComunidad);
        ChipGroup grupo = dialog.findViewById(R.id.grupoLugarComunidad);
        EditText txtDescripcion = dialog.findViewById(R.id.txtDescripcionComunidad);
        CheckBox chkConfirmo = dialog.findViewById(R.id.chkConfirmoComunidad);
        TextView txtError = dialog.findViewById(R.id.txtErrorComunidad);
        MaterialButton btnEnviar = dialog.findViewById(R.id.btnEnviarComunidad);

        Bitmap b = ComunidadButi.decodificar(base64);
        if (b != null) vista.setImageBitmap(b);

        // Lugares (se guardan en español; se muestran en el idioma de la app).
        for (int i = 0; i < ComunidadButi.LUGARES.length; i++) {
            Chip chip = new Chip(requireContext());
            chip.setId(View.generateViewId());
            chip.setTag(ComunidadButi.LUGARES[i]);
            chip.setText(nombreLugar(ComunidadButi.LUGARES[i]));
            chip.setCheckable(true);
            chip.setCheckedIconVisible(true);
            grupo.addView(chip);
        }

        dialog.findViewById(R.id.btnCancelarComunidad).setOnClickListener(v -> dialog.dismiss());

        btnEnviar.setOnClickListener(v -> {

            int elegido = grupo.getCheckedChipId();
            String descripcion = txtDescripcion.getText() == null ? "" : txtDescripcion.getText().toString().trim();

            String error = null;
            if (elegido == View.NO_ID) error = getString(R.string.com_falta_lugar);
            else if (descripcion.length() < 3) error = getString(R.string.com_falta_descripcion);
            else if (!chkConfirmo.isChecked()) error = getString(R.string.com_falta_confirmar);

            if (error != null) {
                txtError.setText(error);
                txtError.setVisibility(View.VISIBLE);
                return;
            }

            String lugar = String.valueOf(grupo.findViewById(elegido).getTag());

            btnEnviar.setEnabled(false);
            btnEnviar.setText(getString(R.string.com_enviando));
            txtError.setVisibility(View.GONE);

            ComunidadButi.enviar(
                    TextUtils.isEmpty(miNombre) ? getString(R.string.t_usuario) : miNombre,
                    lugar, descripcion, base64, err -> {
                        if (!isAdded()) return;
                        if (err == null) {
                            dialog.dismiss();
                            new ButiDialogo(requireContext()).mostrarExito(
                                    getString(R.string.com_enviada_titulo),
                                    getString(R.string.com_enviada_msg), null);
                        } else {
                            btnEnviar.setEnabled(true);
                            btnEnviar.setText(getString(R.string.com_enviar));
                            txtError.setText(err.getCode() == DatabaseError.PERMISSION_DENIED
                                    ? getString(R.string.com_error_permiso)
                                    : getString(R.string.com_error_envio));
                            txtError.setVisibility(View.VISIBLE);
                        }
                    });
        });

        dialog.show();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setDimAmount(0.55f);
            dialog.getWindow().setLayout(PantallaButi.anchoDialogo(requireContext(), 0.92f),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    // =========================================================
    // REPORTAR
    // =========================================================

    private void confirmarReporte(@Nullable String id) {
        if (id == null) return;

        new ButiDialogo(requireContext()).mostrarConfirmacion(
                getString(R.string.com_reportar_titulo),
                getString(R.string.com_reportar_msg),
                getString(R.string.com_reportar),
                getString(R.string.t_cancelar),
                () -> ComunidadButi.reportar(id, err -> {
                    if (isAdded() && err == null) {
                        ButiAviso.mostrar(requireActivity(), getString(R.string.com_reportada), ButiAviso.Tipo.EXITO);
                    }
                }),
                null);
    }

    // =========================================================
    // AYUDAS
    // =========================================================

    /** "Otro lugar del Valle" se traduce; los nombres de pueblos se quedan igual. */
    private String nombreLugar(@Nullable String lugar) {
        if (lugar == null) return "";
        if ("Otro lugar del Valle".equals(lugar)) return getString(R.string.com_lugar_otro);
        return lugar;
    }

    private TextView texto(String t, int sp, boolean negrita, int colorRes) {
        TextView v = new TextView(requireContext());
        v.setText(t);
        v.setTextSize(sp);
        v.setTextColor(color(colorRes));
        if (negrita) v.setTypeface(null, Typeface.BOLD);
        return v;
    }

    private int color(int r) {
        return ContextCompat.getColor(requireContext(), r);
    }

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onDestroyView() {
        if (consultaFeed != null && escuchaFeed != null) consultaFeed.removeEventListener(escuchaFeed);
        if (refMias != null && escuchaMias != null) refMias.removeEventListener(escuchaMias);
        if (refCalificaciones != null && escuchaCalificaciones != null) {
            refCalificaciones.removeEventListener(escuchaCalificaciones);
        }
        filasEstrellas.clear();
        principal.removeCallbacksAndMessages(null);
        contenedorFeed = null;
        contenedorMisFotos = null;
        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        trabajo.shutdownNow();
        super.onDestroy();
    }
}