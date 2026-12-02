package com.itsoeh.sbsc.buti.lecciones;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;

import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.itsoeh.sbsc.buti.ButiAviso;
import com.itsoeh.sbsc.buti.CertificadoButi;
import com.itsoeh.sbsc.buti.ProgresoButi;
import com.itsoeh.sbsc.buti.TextoConIconos;
import com.itsoeh.sbsc.buti.R;
import com.itsoeh.sbsc.buti.TextosButi;

public class EtapasLeccionFragment extends Fragment {

    private final MaterialCardView[] tarjetas = new MaterialCardView[5];
    private final TextView[] estados = new TextView[5];

    private TextView txtTituloNivel;
    private TextView txtPuntosEtapas;
    private TextView txtProgresoEtapas;
    private View btnCertificadoNivel;
    private View btnCertificadoFinal;
    private int estrellasDelNivel = 0;
    private ProgressBar barraProgreso;

    private int numeroNivel = 1;
    private String nombreNivel = "Saludos";
    private int etapaPendiente = 0;
    private boolean navegacionAutomaticaRealizada = false;

    private DatabaseReference referenciaProgreso;
    private ValueEventListener listenerProgreso;

    public EtapasLeccionFragment() {
        super(R.layout.fragment_etapas_leccion);
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState
    ) {
        super.onViewCreated(view, savedInstanceState);

        inicializarVistas(view);
        recibirDatos();
        configurarBotonVolver(view);
        configurarTarjetas();

        cargarProgreso();
    }

    private void inicializarVistas(View view) {

        txtTituloNivel = view.findViewById(R.id.txtTituloNivel);
        txtPuntosEtapas = view.findViewById(R.id.txtPuntosEtapas);
        txtProgresoEtapas = view.findViewById(R.id.txtProgresoEtapas);
        btnCertificadoNivel = view.findViewById(R.id.btnCertificadoNivel);
        btnCertificadoFinal = view.findViewById(R.id.btnCertificadoFinal);
        barraProgreso = view.findViewById(R.id.barraProgresoEtapas);

        tarjetas[0] = view.findViewById(R.id.cardEtapa1);
        tarjetas[1] = view.findViewById(R.id.cardEtapa2);
        tarjetas[2] = view.findViewById(R.id.cardEtapa3);
        tarjetas[3] = view.findViewById(R.id.cardEtapa4);
        tarjetas[4] = view.findViewById(R.id.cardEtapa5);

        estados[0] = view.findViewById(R.id.txtEstadoEtapa1);
        estados[1] = view.findViewById(R.id.txtEstadoEtapa2);
        estados[2] = view.findViewById(R.id.txtEstadoEtapa3);
        estados[3] = view.findViewById(R.id.txtEstadoEtapa4);
        estados[4] = view.findViewById(R.id.txtEstadoEtapa5);
    }

    private void recibirDatos() {

        Bundle argumentos = getArguments();

        if (argumentos != null) {

            String nombreRecibido =
                    argumentos.getString("nivelSeleccionado");

            if (nombreRecibido != null &&
                    !nombreRecibido.trim().isEmpty()) {
                nombreNivel = nombreRecibido;
            }

            numeroNivel = argumentos.getInt("numeroNivel", 1);
            etapaPendiente = argumentos.getInt("etapaPendiente", 0);
        }

        if (numeroNivel < 1 || numeroNivel > 11) {
            numeroNivel = 1;
        }

        txtTituloNivel.setText(
                getString(R.string.lec_etapas_titulo, numeroNivel,
                        TextosButi.categoria(requireContext(), nombreNivel))
        );
    }

    private void configurarBotonVolver(View view) {

        ImageButton btnVolver =
                view.findViewById(R.id.btnVolverEtapas);

        if (btnVolver != null) {
            btnVolver.setOnClickListener(v -> {
                Navigation.findNavController(v).popBackStack();
            });
        }
    }

    private void configurarTarjetas() {

        for (int i = 0; i < tarjetas.length; i++) {

            final int numeroEtapa = i + 1;

            if (tarjetas[i] == null) {
                continue;
            }

            tarjetas[i].setOnClickListener(v -> {

                if (!tarjetas[numeroEtapa - 1].isEnabled()) {
                    ButiAviso.mostrar(
                            this,
                            getString(R.string.t_primero_completa_la_etapa_anterior),
                            ButiAviso.Tipo.INFO
                    );
                    return;
                }

                abrirActividad(numeroEtapa, v);
            });
        }
    }

    private void cargarProgreso() {

        FirebaseUser usuario =
                FirebaseAuth.getInstance().getCurrentUser();

        if (usuario == null) {
            ButiAviso.mostrar(
                    this,
                    getString(R.string.t_inicia_sesion_para_guardar_tu_progreso),
                    ButiAviso.Tipo.INFO
            );

            actualizarEtapas(new boolean[5], 0);
            return;
        }

        referenciaProgreso = FirebaseDatabase.getInstance()
                .getReference("usuarios")
                .child(usuario.getUid())
                .child("progresoLecciones");

        referenciaProgreso.child("nivel" + numeroNivel)
                .addListenerForSingleValueEvent(
                        new ValueEventListener() {

                            @Override
                            public void onDataChange(
                                    @NonNull DataSnapshot nivelSnapshot
                            ) {

                                if (!isAdded()) {
                                    return;
                                }

                                boolean[] completadas = new boolean[5];
                                int puntos = 0;

                                for (int i = 0; i < 5; i++) {

                                    DataSnapshot etapaSnapshot =
                                            nivelSnapshot.child("etapa" + (i + 1));

                                    Boolean completada =
                                            etapaSnapshot.child("completada")
                                                    .getValue(Boolean.class);

                                    completadas[i] =
                                            completada != null && completada;

                                    Integer puntosEtapa =
                                            etapaSnapshot.child("puntos")
                                                    .getValue(Integer.class);

                                    if (puntosEtapa != null) {
                                        puntos += puntosEtapa;
                                    }
                                }

                                estrellasDelNivel = ProgresoButi.estrellasDeNivel(nivelSnapshot);

                                actualizarEtapas(completadas, puntos);
                            }

                            @Override
                            public void onCancelled(
                                    @NonNull DatabaseError error
                            ) {

                                if (isAdded()) {
                                    ButiAviso.mostrar(
                                            EtapasLeccionFragment.this,
                                            getString(R.string.t_no_se_pudo_cargar_tu_progreso),
                                            ButiAviso.Tipo.ERROR
                                    );
                                }
                            }
                        }
                );
    }

    // =========================================================
    // CERTIFICADOS
    // =========================================================

    private String textoEstrellas(int cuantas) {
        return TextoConIconos.estrellas(cuantas);
    }

    private void configurarCertificados(boolean nivelCompleto) {

        if (btnCertificadoNivel == null || btnCertificadoFinal == null) return;

        btnCertificadoNivel.setVisibility(nivelCompleto ? View.VISIBLE : View.GONE);
        btnCertificadoFinal.setVisibility(View.GONE);

        if (!nivelCompleto) return;

        btnCertificadoNivel.setOnClickListener(v ->
                generarCertificado(numeroNivel, nombreNivel, estrellasDelNivel));

        // El certificado final aparece cuando los 11 niveles están completos.
        if (referenciaProgreso == null) return;

        referenciaProgreso.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot todo) {

                if (!isAdded()) return;

                boolean todos = true;
                for (int n = 1; n <= ProgresoButi.TOTAL_NIVELES && todos; n++) {
                    for (int e = 1; e <= ProgresoButi.ETAPAS_POR_NIVEL; e++) {
                        if (!Boolean.TRUE.equals(todo.child("nivel" + n).child("etapa" + e)
                                .child("completada").getValue(Boolean.class))) {
                            todos = false;
                            break;
                        }
                    }
                }

                if (todos) {
                    btnCertificadoFinal.setVisibility(View.VISIBLE);
                    btnCertificadoFinal.setOnClickListener(v -> generarCertificado(0, null, 0));
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });
    }

    private void generarCertificado(int nivel, String titulo, int estrellas) {

        FirebaseUser usuario = FirebaseAuth.getInstance().getCurrentUser();

        if (usuario == null) {
            ButiAviso.mostrar(this, getString(R.string.t_inicia_sesion_para_obtener_tu_certificad), ButiAviso.Tipo.INFO);
            return;
        }

        ButiAviso.mostrar(this, getString(R.string.t_preparando_tu_certificado), ButiAviso.Tipo.INFO);

        FirebaseDatabase.getInstance().getReference("usuarios")
                .child(usuario.getUid()).child("nombre")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {

                        if (!isAdded()) return;

                        String nombre = snapshot.getValue(String.class);
                        if (nombre == null || nombre.trim().isEmpty()) {
                            nombre = usuario.getDisplayName();
                        }

                        boolean listo = CertificadoButi.compartir(
                                requireContext(), nombre, nivel, titulo, estrellas);

                        if (!listo) {
                            ButiAviso.mostrar(EtapasLeccionFragment.this,
                                    getString(R.string.t_no_se_pudo_crear_el_certificado_intental),
                                    ButiAviso.Tipo.ERROR);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        if (isAdded()) {
                            ButiAviso.mostrar(EtapasLeccionFragment.this,
                                    getString(R.string.t_revisa_tu_conexion_e_intentalo_de_nuevo),
                                    ButiAviso.Tipo.ERROR);
                        }
                    }
                });
    }

    private void actualizarEtapas(
            boolean[] completadas,
            int puntos
    ) {

        if (!isAdded()) {
            return;
        }

        int totalCompletadas = 0;

        for (int i = 0; i < 5; i++) {

            boolean completada = completadas[i];

            // La primera etapa siempre está disponible.
            // Las demás requieren completar la etapa anterior.
            boolean desbloqueada =
                    i == 0 || completadas[i - 1];

            if (completada) {
                totalCompletadas++;
            }

            if (tarjetas[i] == null || estados[i] == null) {
                continue;
            }

            tarjetas[i].setEnabled(desbloqueada);
            tarjetas[i].setAlpha(
                    desbloqueada ? 1.0f : 0.55f
            );

            // Iconos reales en lugar de símbolos de texto
            int icono;

            if (completada) {
                icono = R.drawable.ic_estado_completada;
            } else if (desbloqueada) {
                icono = R.drawable.ic_estado_jugar;
            } else {
                icono = R.drawable.ic_estado_bloqueada;
            }

            estados[i].setText("");
            estados[i].setCompoundDrawablesRelativeWithIntrinsicBounds(
                    0, 0, icono, 0
            );
        }

        txtProgresoEtapas.setText(TextoConIconos.aplicar(requireContext(),
                getString(R.string.lec_etapas_completadas, totalCompletadas)
                        + (estrellasDelNivel > 0 ? "  ·  " + textoEstrellas(estrellasDelNivel) : ""),
                txtProgresoEtapas.getTextSize()));

        configurarCertificados(totalCompletadas == 5);

        barraProgreso.setMax(5);
        barraProgreso.setProgress(totalCompletadas);

        txtPuntosEtapas.setText(String.valueOf(puntos));
        // Abrir automáticamente la primera etapa pendiente
// cuando se llega desde el botón Continuar lección.
        if (etapaPendiente >= 1
                && etapaPendiente <= 5
                && !navegacionAutomaticaRealizada
                && tarjetas[etapaPendiente - 1] != null
                && tarjetas[etapaPendiente - 1].isEnabled()
                && !completadas[etapaPendiente - 1]) {

            navegacionAutomaticaRealizada = true;

            View vista = getView();

            if (vista != null) {
                abrirActividad(etapaPendiente, vista);
            }
        }
    }

    private void abrirActividad(
            int numeroEtapa,
            View view
    ) {

        Bundle argumentos = new Bundle();

        argumentos.putInt("numeroNivel", numeroNivel);
        argumentos.putString("nivelSeleccionado", nombreNivel);
        argumentos.putInt("etapaSeleccionada", numeroEtapa);

        NavController navController =
                Navigation.findNavController(view);

        if (navController.getCurrentDestination() != null &&
                navController.getCurrentDestination().getId()
                        == R.id.etapasLeccionFragment) {

            navController.navigate(
                    R.id.actividadLeccionFragment,
                    argumentos
            );
        }
    }
}