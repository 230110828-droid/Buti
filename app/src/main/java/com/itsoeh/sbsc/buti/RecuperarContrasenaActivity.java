package com.itsoeh.sbsc.buti;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

/**
 * Recuperar contraseña con Firebase Authentication.
 *
 * Firebase envía un ENLACE (no un código) al correo.
 * La persona abre el enlace, escribe su nueva contraseña
 * en la página de Firebase y regresa a la app a iniciar sesión.
 */
public class RecuperarContrasenaActivity extends AppCompatActivity {

    private static final int SEGUNDOS_ESPERA_REENVIO = 60;

    private LinearLayout layoutPaso1, layoutPaso2, layoutPaso4;

    // Paso 1
    private EditText edtCorreoRecuperar;
    private Button btnObtenerCodigo;

    // Paso 2
    private TextView txtMensajeCodigoEnviado, txtReenviarCodigo;
    private Button btnVerificarCodigo;

    // Paso 4
    private Button btnIrIniciarSesion;

    private TextView txtRegresarLogin;

    private FirebaseAuth mAuth;
    private String correoUsuario = "";
    private CountDownTimer temporizadorReenvio;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_recuperar_contrasena);
        PantallaButi.centrarActividad(this);   // tablets

        mAuth = FirebaseAuth.getInstance();

        // El correo de Firebase llegará en español.
        mAuth.setLanguageCode("es");

        layoutPaso1 = findViewById(R.id.layoutPaso1);
        layoutPaso2 = findViewById(R.id.layoutPaso2);
        layoutPaso4 = findViewById(R.id.layoutPaso4);

        edtCorreoRecuperar = findViewById(R.id.edtCorreoRecuperar);
        btnObtenerCodigo = findViewById(R.id.btnObtenerCodigo);

        txtMensajeCodigoEnviado = findViewById(R.id.txtMensajeCodigoEnviado);
        txtReenviarCodigo = findViewById(R.id.txtReenviarCodigo);
        btnVerificarCodigo = findViewById(R.id.btnVerificarCodigo);

        btnIrIniciarSesion = findViewById(R.id.btnIrIniciarSesion);
        txtRegresarLogin = findViewById(R.id.txtRegresarLogin);

        // Pre-cargar correo si vino de LoginActivity
        String correoExtra = getIntent().getStringExtra("correo");
        if (!TextUtils.isEmpty(correoExtra)) {
            edtCorreoRecuperar.setText(correoExtra);
        }

        configurarPasos();
    }

    private void configurarPasos() {

        // Paso 1 -> Enviar enlace
        btnObtenerCodigo.setOnClickListener(v -> {

            correoUsuario = edtCorreoRecuperar.getText().toString().trim();

            if (TextUtils.isEmpty(correoUsuario)) {
                edtCorreoRecuperar.setError(getString(R.string.login_err_correo_vacio));
                edtCorreoRecuperar.requestFocus();
                return;
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(correoUsuario).matches()) {
                edtCorreoRecuperar.setError(getString(R.string.login_err_correo_invalido));
                edtCorreoRecuperar.requestFocus();
                return;
            }

            enviarEnlace(true);
        });

        // Paso 2 -> Reenviar enlace
        txtReenviarCodigo.setOnClickListener(v -> {
            if (!correoUsuario.isEmpty()) {
                enviarEnlace(false);
            }
        });

        // Paso 2 -> Ya cambió su contraseña en la página de Firebase
        btnVerificarCodigo.setOnClickListener(v -> {
            layoutPaso2.setVisibility(View.GONE);
            layoutPaso4.setVisibility(View.VISIBLE);
        });

        // Paso 4 -> Volver a iniciar sesión
        btnIrIniciarSesion.setOnClickListener(v -> finish());
        txtRegresarLogin.setOnClickListener(v -> finish());
    }

    private void enviarEnlace(boolean primeraVez) {

        btnObtenerCodigo.setEnabled(false);
        txtReenviarCodigo.setEnabled(false);

        mAuth.sendPasswordResetEmail(correoUsuario)
                .addOnCompleteListener(task -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    btnObtenerCodigo.setEnabled(true);

                    if (!task.isSuccessful()) {

                        txtReenviarCodigo.setEnabled(true);

                        ButiAviso.mostrar(
                                this,
                                obtenerMensajeError(task.getException()),
                                ButiAviso.Tipo.ERROR
                        );
                        return;
                    }

                    // Por seguridad, Firebase no dice si el correo existe,
                    // así que el mensaje es el mismo en ambos casos.
                    txtMensajeCodigoEnviado.setText(
                            getString(R.string.rec_si_registrado, correoUsuario)
                    );

                    if (primeraVez) {
                        layoutPaso1.setVisibility(View.GONE);
                        layoutPaso2.setVisibility(View.VISIBLE);
                    } else {
                        ButiAviso.mostrar(this, getString(R.string.t_te_enviamos_el_enlace_otra_vez), ButiAviso.Tipo.EXITO);
                    }

                    iniciarEsperaReenvio();
                });
    }

    // Evita que se envíen muchos correos seguidos.
    private void iniciarEsperaReenvio() {

        if (temporizadorReenvio != null) {
            temporizadorReenvio.cancel();
        }

        txtReenviarCodigo.setEnabled(false);

        temporizadorReenvio = new CountDownTimer(
                SEGUNDOS_ESPERA_REENVIO * 1000L, 1000) {

            @Override
            public void onTick(long restante) {
                txtReenviarCodigo.setText(
                        getString(R.string.rec_reenviar_en, (int) (restante / 1000)));
            }

            @Override
            public void onFinish() {
                txtReenviarCodigo.setText(getString(R.string.t_reenviar_enlace));
                txtReenviarCodigo.setEnabled(true);
            }
        }.start();
    }

    private String obtenerMensajeError(Exception error) {

        String detalle = error == null || error.getMessage() == null
                ? ""
                : error.getMessage().toLowerCase();

        if (detalle.contains("network")) {
            return getString(R.string.t_revisa_tu_conexion_a_internet_e_intental_2);
        }

        if (detalle.contains("too-many-requests") || detalle.contains("blocked")) {
            return getString(R.string.t_se_hicieron_demasiados_intentos_espera_u);
        }

        if (detalle.contains("invalid-email") || detalle.contains("badly formatted")) {
            return getString(R.string.t_el_correo_no_es_valido);
        }

        return getString(R.string.t_no_pudimos_enviar_el_enlace_intentalo_de);
    }

    @Override
    protected void onDestroy() {
        if (temporizadorReenvio != null) {
            temporizadorReenvio.cancel();
        }
        super.onDestroy();
    }
}