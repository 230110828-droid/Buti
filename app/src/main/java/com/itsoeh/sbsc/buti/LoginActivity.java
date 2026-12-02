package com.itsoeh.sbsc.buti;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.NoCredentialException;

import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;


public class LoginActivity extends AppCompatActivity {

    // Campos
    private EditText edtCorreoLogin;
    private EditText edtContrasenaLogin;

    // Controles
    private ImageView txtMostrarContrasena;
    private TextView txtOlvideContrasena;
    private TextView txtRegistrate;

    private Button btnIniciarSesion;
    private Button btnGoogleLogin;

    // Firebase
    private FirebaseAuth mAuth;

    // Google (selector de cuentas del celular)
    private CredentialManager credentialManager;

    // Estado de contraseña
    private boolean contrasenaVisible = false;

    // Animaciones
    private LoginAnimador loginAnimador;

    // Mensajes personalizados
    private ButiDialogo butiDialogo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        PantallaButi.centrarActividad(this);   // tablets

        // Inicializar Firebase
        mAuth = FirebaseAuth.getInstance();

        // Inicializar selector de cuentas de Google
        credentialManager = CredentialManager.create(this);

        // Inicializar animadores
        loginAnimador = new LoginAnimador();

        // Inicializar mensajes personalizados
        butiDialogo = new ButiDialogo(this);

        // Relacionar campos
        edtCorreoLogin = findViewById(R.id.edtCorreoLogin);
        edtContrasenaLogin = findViewById(R.id.edtContrasenaLogin);

        // Relacionar controles
        txtMostrarContrasena = findViewById(
                R.id.txtMostrarContrasena
        );

        txtOlvideContrasena = findViewById(
                R.id.txtOlvideContrasena
        );

        txtRegistrate = findViewById(
                R.id.txtRegistrate
        );

        btnIniciarSesion = findViewById(
                R.id.btnIniciarSesion
        );

        btnGoogleLogin = findViewById(
                R.id.btnGoogleLogin
        );

        // Reproducir animaciones de entrada
        reproducirAnimaciones();

        // Iniciar sesión
        btnIniciarSesion.setOnClickListener(v -> {

            LoginAnimador.animarPresion(v);
            iniciarSesion();
        });

        // Mostrar u ocultar contraseña
        txtMostrarContrasena.setOnClickListener(v -> {

            LoginAnimador.animarPresion(v);
            cambiarVisibilidadContrasena();
        });

        // Recuperar contraseña
        txtOlvideContrasena.setOnClickListener(v ->
                recuperarContrasena()
        );

        // Continuar con Google
        btnGoogleLogin.setOnClickListener(v -> {

            LoginAnimador.animarPresion(v);
            iniciarSesionConGoogle();
        });

        // Ir al registro
        txtRegistrate.setOnClickListener(v -> {

            LoginAnimador.animarPresion(v);

            Intent intent = new Intent(
                    LoginActivity.this,
                    RegistroActivity.class
            );

            startActivity(intent);
        });
    }

    // =========================================
    // ANIMACIONES DE ENTRADA
    // =========================================

    private void reproducirAnimaciones() {

        loginAnimador.reproducir(

                findViewById(R.id.imgLogoLogin),
                findViewById(R.id.tvNombreLogin),
                findViewById(R.id.tvBienvenidaLogin),

                findViewById(R.id.cardLogin),
                findViewById(R.id.tvTituloLogin),
                findViewById(R.id.tvDescripcionLogin),

                findViewById(R.id.contenedorCorreoLogin),
                findViewById(R.id.contenedorContrasenaLogin),

                findViewById(R.id.txtOlvideContrasena),
                findViewById(R.id.btnIniciarSesion),

                findViewById(R.id.separadorLogin),
                findViewById(R.id.btnGoogleLogin),
                findViewById(R.id.contenedorRegistroLogin)
        );
    }

    // =========================================
    // INICIAR SESIÓN CON FIREBASE
    // =========================================

    private void iniciarSesion() {

        String correo = edtCorreoLogin.getText()
                .toString()
                .trim();

        String contrasena = edtContrasenaLogin.getText()
                .toString();

        // Validar correo vacío
        if (TextUtils.isEmpty(correo)) {

            edtCorreoLogin.setError(
                    getString(R.string.login_err_correo_vacio)
            );

            edtCorreoLogin.requestFocus();
            return;
        }

        // Validar formato de correo
        if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {

            edtCorreoLogin.setError(
                    getString(R.string.login_err_correo_invalido)
            );

            edtCorreoLogin.requestFocus();
            return;
        }

        // Validar contraseña vacía
        if (TextUtils.isEmpty(contrasena)) {

            edtContrasenaLogin.setError(
                    getString(R.string.login_hint_contrasena)
            );

            edtContrasenaLogin.requestFocus();
            return;
        }

        // Evitar pulsaciones repetidas
        btnIniciarSesion.setEnabled(false);

        // Mostrar mensaje de carga personalizado
        butiDialogo.mostrarCargando(
                getString(R.string.comun_un_momento),
                getString(R.string.login_verificando)
        );

        // Verificar cuenta con Firebase
        mAuth.signInWithEmailAndPassword(correo, contrasena)
                .addOnCompleteListener(this, task -> {

                    btnIniciarSesion.setEnabled(true);

                    if (isFinishing() || isDestroyed()) {
                        butiDialogo.cerrar();
                        return;
                    }

                    if (task.isSuccessful()) {

                        // Mantener el correo actualizado en la base de datos
                        // (por si lo cambió desde Editar perfil).
                        FirebaseUser usuarioActual = mAuth.getCurrentUser();

                        // Primero debe verificar su correo.
                        if (!CuentaButi.puedeEntrar(usuarioActual)) {
                            butiDialogo.cerrar();
                            pedirVerificacion(usuarioActual);
                            return;
                        }

                        if (usuarioActual != null && usuarioActual.getEmail() != null) {
                            FirebaseDatabase.getInstance()
                                    .getReference("usuarios")
                                    .child(usuarioActual.getUid())
                                    .child("correo")
                                    .setValue(usuarioActual.getEmail());
                        }

                        // Mensaje personalizado de bienvenida
                        butiDialogo.mostrarExito(
                                getString(R.string.login_bienvenida_titulo),
                                getString(R.string.login_bienvenida_msg),
                                this::abrirPantallaPrincipal
                        );

                    } else {

                        String mensaje = obtenerMensajeError(
                                task.getException()
                        );

                        butiDialogo.mostrarError(
                                getString(R.string.login_error_titulo),
                                mensaje
                        );
                    }
                });
    }

    // =========================================
    // INICIAR SESIÓN CON GOOGLE
    // =========================================

    private void iniciarSesionConGoogle() {

        btnGoogleLogin.setEnabled(false);

        // Opción "Iniciar sesión con Google": siempre muestra
        // el selector con las cuentas Google del celular.
        GetSignInWithGoogleOption opcionGoogle =
                new GetSignInWithGoogleOption.Builder(
                        getString(R.string.default_web_client_id)
                ).build();

        GetCredentialRequest solicitud =
                new GetCredentialRequest.Builder()
                        .addCredentialOption(opcionGoogle)
                        .build();

        credentialManager.getCredentialAsync(
                this,
                solicitud,
                null,
                ContextCompat.getMainExecutor(this),
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {

                    @Override
                    public void onResult(GetCredentialResponse respuesta) {
                        try {
                            procesarCuentaGoogle(respuesta.getCredential());
                        } catch (Exception e) {
                            errorGoogle(getString(R.string.google_momento_leer), e);
                        }
                    }

                    @Override
                    public void onError(@NonNull GetCredentialException error) {

                        btnGoogleLogin.setEnabled(true);

                        // La persona cerró el selector: no mostramos error.
                        if (error instanceof GetCredentialCancellationException) {
                            return;
                        }

                        android.util.Log.e(
                                "LoginActivity",
                                "Error con Google: " + error.getMessage(),
                                error
                        );

                        if (error instanceof NoCredentialException) {

                            butiDialogo.mostrarError(
                                    getString(R.string.google_sin_cuentas_titulo),
                                    getString(R.string.google_sin_cuentas_msg)
                            );
                            return;
                        }

                        butiDialogo.mostrarError(
                                getString(R.string.google_error_titulo),
                                getString(R.string.google_error_conexion)
                        );
                    }
                }
        );
    }

    // Recibe la cuenta elegida y entra a Firebase con ella.
    private void procesarCuentaGoogle(Credential credencial) {

        if (!(credencial instanceof CustomCredential)
                || !GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                .equals(credencial.getType())) {

            btnGoogleLogin.setEnabled(true);

            butiDialogo.mostrarError(
                    getString(R.string.google_error_titulo),
                    getString(R.string.google_cuenta_invalida)
            );
            return;
        }

        GoogleIdTokenCredential cuentaGoogle =
                GoogleIdTokenCredential.createFrom(
                        ((CustomCredential) credencial).getData()
                );

        AuthCredential credencialFirebase =
                GoogleAuthProvider.getCredential(
                        cuentaGoogle.getIdToken(),
                        null
                );

        butiDialogo.mostrarCargando(
                getString(R.string.comun_un_momento),
                getString(R.string.google_conectando)
        );

        mAuth.signInWithCredential(credencialFirebase)
                .addOnCompleteListener(this, task -> {
                    try {

                        if (isFinishing() || isDestroyed()) {
                            butiDialogo.cerrar();
                            return;
                        }

                        if (!task.isSuccessful() || mAuth.getCurrentUser() == null) {

                            btnGoogleLogin.setEnabled(true);

                            android.util.Log.e(
                                    "LoginActivity",
                                    "Error al entrar a Firebase con Google",
                                    task.getException()
                            );

                            butiDialogo.mostrarError(
                                    getString(R.string.login_error_titulo),
                                    obtenerMensajeError(task.getException())
                            );
                            return;
                        }

                        revisarSiEsNuevo(mAuth.getCurrentUser());
                    } catch (Exception e) {
                        errorGoogle(getString(R.string.google_momento_firebase), e);
                    }
                });
    }

    /**
     * En lugar de que la app se cierre, muestra qué falló con Google.
     * (El detalle técnico también queda en Logcat con la etiqueta "LoginActivity".)
     */
    private void errorGoogle(String momento, Exception e) {
        android.util.Log.e("LoginActivity", "Fallo con Google " + momento, e);

        if (isFinishing() || isDestroyed()) return;

        btnGoogleLogin.setEnabled(true);
        butiDialogo.mostrarError(
                getString(R.string.google_error_titulo),
                getString(R.string.google_error_detalle, momento,
                        e.getClass().getSimpleName()
                                + (e.getMessage() != null ? " — " + e.getMessage() : ""))
        );
    }

    // Si ya tiene datos en la base de datos entra directo;
    // si es nuevo, pasa a las preguntas de bienvenida.
    private void revisarSiEsNuevo(FirebaseUser usuario) {

        FirebaseDatabase.getInstance()
                .getReference("usuarios")
                .child(usuario.getUid())
                .get()
                .addOnCompleteListener(task -> {
                    try {

                        btnGoogleLogin.setEnabled(true);

                        if (isFinishing() || isDestroyed()) {
                            butiDialogo.cerrar();
                            return;
                        }

                        DataSnapshot datos = task.isSuccessful()
                                ? task.getResult()
                                : null;

                        boolean yaRegistrado = datos != null
                                && datos.child("nombre").exists();

                        if (yaRegistrado) {

                            butiDialogo.mostrarExito(
                                    getString(R.string.login_bienvenida_titulo),
                                    getString(R.string.google_bienvenida_msg),
                                    this::abrirPantallaPrincipal
                            );

                        } else {

                            butiDialogo.cerrar();

                            Intent intent = new Intent(
                                    LoginActivity.this,
                                    GoogleOnboardingActivity.class
                            );

                            startActivity(intent);
                        }
                    } catch (Exception e) {
                        errorGoogle(getString(R.string.google_momento_revisar), e);
                    }
                });
    }

    // =========================================
    // MENSAJES DE ERROR
    // =========================================

    private String obtenerMensajeError(Exception error) {

        if (error == null) {

            return getString(R.string.err_inesperado);
        }

        String codigo = error.getMessage() == null
                ? ""
                : error.getMessage().toLowerCase();

        if (codigo.contains("network")) {

            return getString(R.string.err_red);
        }

        if (codigo.contains("user-not-found")
                || codigo.contains("invalid-credential")
                || codigo.contains("wrong-password")
                || codigo.contains("invalid-login-credentials")) {

            return getString(R.string.err_credenciales);
        }

        if (codigo.contains("too-many-requests")) {

            return getString(R.string.err_intentos);
        }

        if (codigo.contains("user-disabled")) {

            return getString(R.string.err_deshabilitada);
        }

        return getString(R.string.err_verificar);
    }

    // =========================================
    // ABRIR PANTALLA PRINCIPAL
    // =========================================

    // ------------------------------------------------
    // VERIFICACIÓN DE CORREO
    // ------------------------------------------------

    private void pedirVerificacion(FirebaseUser usuario) {

        String correo = usuario != null && usuario.getEmail() != null ? usuario.getEmail() : getString(R.string.verif_tu_correo);

        butiDialogo.mostrarConfirmacion(
                getString(R.string.verif_titulo),
                getString(R.string.verif_msg, correo),
                getString(R.string.verif_reenviar),
                getString(R.string.comun_entendido),
                () -> reenviarVerificacion(usuario),
                () -> mAuth.signOut()
        );
    }

    private void reenviarVerificacion(FirebaseUser usuario) {

        if (usuario == null) return;

        usuario.sendEmailVerification().addOnCompleteListener(envio -> {

            mAuth.signOut();

            if (isFinishing() || isDestroyed()) return;

            if (envio.isSuccessful()) {
                butiDialogo.mostrarExito(
                        getString(R.string.verif_enviado_titulo),
                        getString(R.string.verif_enviado_msg),
                        null
                );
            } else {
                butiDialogo.mostrarError(
                        getString(R.string.verif_no_enviado_titulo),
                        getString(R.string.verif_no_enviado_msg)
                );
            }
        });
    }

    private void abrirPantallaPrincipal() {
        verificarMantenimientoYNavegar();
    }

    private void verificarMantenimientoYNavegar() {

        boolean mantenimientoLocal = getSharedPreferences("buti_prefs", MODE_PRIVATE)
                .getBoolean("modo_mantenimiento", false);

        if (mantenimientoLocal) {
            navegarAMantenimiento();
            return;
        }

        FirebaseDatabase.getInstance().getReference("config/mantenimiento")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Boolean enMantenimiento = snapshot.getValue(Boolean.class);
                        if (enMantenimiento != null && enMantenimiento) {
                            getSharedPreferences("buti_prefs", MODE_PRIVATE)
                                    .edit().putBoolean("modo_mantenimiento", true).apply();
                            navegarAMantenimiento();
                        } else {
                            navegarAMainNormal();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        navegarAMainNormal();
                    }
                });
    }

    private void navegarAMantenimiento() {
        Intent intent = new Intent(LoginActivity.this, MantenimientoActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void navegarAMainNormal() {
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    // =========================================
    // MOSTRAR U OCULTAR CONTRASEÑA
    // =========================================

    private void cambiarVisibilidadContrasena() {

        int posicion = edtContrasenaLogin.getSelectionStart();

        if (contrasenaVisible) {

            // Ocultar contraseña
            edtContrasenaLogin.setTransformationMethod(
                    PasswordTransformationMethod.getInstance()
            );

            txtMostrarContrasena.setImageResource(
                    R.drawable.ic_ojocerrado
            );

            contrasenaVisible = false;

        } else {

            // Mostrar contraseña
            edtContrasenaLogin.setTransformationMethod(
                    HideReturnsTransformationMethod.getInstance()
            );

            txtMostrarContrasena.setImageResource(
                    R.drawable.ic_ojoabierto
            );

            contrasenaVisible = true;
        }

        // Mantener posición del cursor
        if (posicion >= 0) {

            edtContrasenaLogin.setSelection(
                    Math.min(
                            posicion,
                            edtContrasenaLogin.length()
                    )
            );
        }
    }

    // =========================================
    // RECUPERAR CONTRASEÑA
    // =========================================

    private void recuperarContrasena() {

        String correo = edtCorreoLogin.getText()
                .toString()
                .trim();

        Intent intent = new Intent(
                LoginActivity.this,
                RecuperarContrasenaActivity.class
        );

        if (!correo.isEmpty()) {
            intent.putExtra("correo", correo);
        }

        startActivity(intent);
    }

    // =========================================
    // DETENER ANIMACIONES
    // =========================================

    @Override
    protected void onDestroy() {

        if (loginAnimador != null) {
            loginAnimador.detener();
        }

        if (butiDialogo != null) {
            butiDialogo.cerrar();
        }

        super.onDestroy();
    }
}