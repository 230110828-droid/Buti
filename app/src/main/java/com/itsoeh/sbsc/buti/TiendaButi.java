package com.itsoeh.sbsc.buti;

import android.content.Context;
import android.view.View;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Transaction;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Tienda de diamantes · B'ÜTI
 *
 * Se compran con diamantes:
 *   - MARCOS: adorno bordado alrededor del avatar o la foto (perfil y menú lateral).
 *   - AVATARES DE TEMPORADA: solo se pueden comprar en su temporada,
 *     pero una vez comprados se quedan para siempre.
 *
 * Firebase:
 *   usuarios/{uid}/tienda/{id} = true   → lo que ya compró
 *   usuarios/{uid}/marco       = "marco_maguey" (o null)
 *   usuarios/{uid}/diamantes   → se descuenta con una transacción
 *
 * Si la imagen de un artículo todavía no está en res/drawable, no aparece.
 *
 * Además, los MARCOS que sube el Admin (tienda/articulos/{id}) aparecen solos:
 *   {tipo:"marco", nombre, descripcion, nombreIngles, descripcionIngles,
 *    precio, imagenBase64, mesInicio, diaInicio, mesFin, diaFin, estado}
 */
public final class TiendaButi {

    private TiendaButi() {
    }

    // =========================================================
    // CATÁLOGO
    // =========================================================

    public enum Tipo { MARCO, AVATAR }

    public static class Articulo {
        public final String id;          // nombre del PNG en res/drawable
        public final String nombre;
        public final String descripcion;
        public final Tipo tipo;
        public final int precio;
        // Temporada (solo avatares). 0 = todo el año.
        final int mesInicio, diaInicio, mesFin, diaFin;

        Articulo(String id, String nombre, String descripcion, Tipo tipo, int precio) {
            this(id, nombre, descripcion, tipo, precio, 0, 0, 0, 0);
        }

        Articulo(String id, String nombre, String descripcion, Tipo tipo, int precio,
                 int mesInicio, int diaInicio, int mesFin, int diaFin) {
            this.id = id;
            this.nombre = nombre;
            this.descripcion = descripcion;
            this.tipo = tipo;
            this.precio = precio;
            this.mesInicio = mesInicio;
            this.diaInicio = diaInicio;
            this.mesFin = mesFin;
            this.diaFin = diaFin;
        }

        /** Imagen subida desde el Admin (vacía en los de la app). */
        public String imagenBase64 = "";

        public boolean tieneTemporada() {
            return mesInicio != 0;
        }

        /** ¿Se puede comprar hoy? (los marcos, siempre). */
        public boolean disponibleHoy() {
            if (!tieneTemporada()) return true;

            Calendar hoy = Calendar.getInstance();
            int valor = (hoy.get(Calendar.MONTH) + 1) * 100 + hoy.get(Calendar.DAY_OF_MONTH);
            int inicio = mesInicio * 100 + diaInicio;
            int fin = mesFin * 100 + diaFin;

            // Temporadas que cruzan el año (diciembre → enero).
            return inicio <= fin
                    ? valor >= inicio && valor <= fin
                    : valor >= inicio || valor <= fin;
        }

        /** "Del 20 oct. al 5 nov." / "From Oct 20 to Nov 5" según el idioma de la app. */
        public String textoTemporada(Context context) {
            java.util.Locale idioma = context.getResources().getConfiguration().getLocales().get(0);
            String[] meses = new java.text.DateFormatSymbols(idioma).getShortMonths();
            return context.getString(R.string.tie_temporada,
                    diaInicio, meses[mesInicio - 1], diaFin, meses[mesFin - 1]);
        }

        public String textoTemporadaMinusculas(Context context) {
            java.util.Locale idioma = context.getResources().getConfiguration().getLocales().get(0);
            String[] meses = new java.text.DateFormatSymbols(idioma).getShortMonths();
            return context.getString(R.string.tie_temporada_min,
                    diaInicio, meses[mesInicio - 1], diaFin, meses[mesFin - 1]);
        }

        /** "Del 20 oct al 5 nov". */
        public String textoTemporada() {
            return "Del " + diaInicio + " " + MESES[mesInicio - 1]
                    + " al " + diaFin + " " + MESES[mesFin - 1];
        }
    }

    private static final String[] MESES = {
            "ene", "feb", "mar", "abr", "may", "jun",
            "jul", "ago", "sep", "oct", "nov", "dic"
    };

    public static final Articulo[] CATALOGO = {

            // ---------------- MARCOS ----------------
            new Articulo("marco_maguey", "Maguey", "Pencas de maguey bordadas alrededor de tu foto.",
                    Tipo.MARCO, 30),
            new Articulo("marco_flores", "Flores bordadas", "Flores de colores como las de los bordados hñähñu.",
                    Tipo.MARCO, 40),
            new Articulo("marco_greca", "Greca otomí", "Rombos y grecas del Valle del Mezquital.",
                    Tipo.MARCO, 50),
            new Articulo("marco_colibri", "Colibríes", "Dos colibríes volando alrededor de tu foto.",
                    Tipo.MARCO, 70),
            new Articulo("marco_mezquite", "Mezquite", "Ramas de mezquite con sus vainas.",
                    Tipo.MARCO, 60),
            new Articulo("marco_dorado", "Dorado de campeón", "Para quienes ya dominan el hñähñu.",
                    Tipo.MARCO, 120),

            // --------- AVATARES DE TEMPORADA ---------
            new Articulo("avatar_temp_muertos", "Día de Muertos", "Con flor de cempasúchil y calaverita bordada.",
                    Tipo.AVATAR, 50, 10, 20, 11, 5),
            new Articulo("avatar_temp_navidad", "Navidad", "Con gorro, bufanda y una nochebuena.",
                    Tipo.AVATAR, 50, 12, 1, 1, 6),
            new Articulo("avatar_temp_patrio", "Fiestas patrias", "Con sombrero y moño tricolor.",
                    Tipo.AVATAR, 50, 9, 1, 9, 30),
            new Articulo("avatar_temp_primavera", "Primavera", "Con corona de flores y mariposas.",
                    Tipo.AVATAR, 50, 3, 15, 4, 30),
            new Articulo("avatar_temp_carnaval", "Carnaval", "Con máscara y listones de colores.",
                    Tipo.AVATAR, 50, 2, 1, 3, 5)
    };

    @Nullable
    public static Articulo buscar(@Nullable String id) {
        if (id == null) return null;
        for (Articulo a : CATALOGO) if (a.id.equals(id)) return a;
        synchronized (TiendaButi.class) {
            for (Articulo a : nube) if (a.id.equals(id)) return a;
        }
        return null;
    }

    /** Artículos de un tipo cuya imagen sí existe (en el proyecto o subida desde el Admin). */
    public static List<Articulo> disponibles(Context context, Tipo tipo) {
        List<Articulo> lista = new ArrayList<>();
        for (Articulo a : CATALOGO) {
            if (a.tipo == tipo && recurso(context, a.id) != 0) lista.add(a);
        }
        synchronized (TiendaButi.class) {
            for (Articulo a : nube) {
                if (a.tipo == tipo && !a.imagenBase64.isEmpty()) lista.add(a);
            }
        }
        return lista;
    }

    // =========================================================
    // ARTÍCULOS SUBIDOS DESDE EL ADMIN
    // =========================================================

    private static final List<Articulo> nube = new ArrayList<>();
    private static final java.util.Map<String, android.graphics.Bitmap> imagenesNube = new java.util.HashMap<>();
    private static ValueEventListener escuchaNube;

    private static synchronized void escucharNube() {

        if (escuchaNube != null) return;

        escuchaNube = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                synchronized (TiendaButi.class) {
                    nube.clear();
                    for (DataSnapshot d : snapshot.getChildren()) {
                        Articulo a = desdeNube(d);
                        if (a != null) nube.add(a);
                    }
                }
                avisar();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                synchronized (TiendaButi.class) {
                    escuchaNube = null;   // se reintenta al volver a iniciar sesión
                }
            }
        };

        FirebaseDatabase.getInstance().getReference("tienda").child("articulos")
                .addValueEventListener(escuchaNube);
    }

    @Nullable
    private static Articulo desdeNube(DataSnapshot d) {

        String id = d.getKey();
        String nombre = d.child("nombre").getValue(String.class);
        String imagen = d.child("imagenBase64").getValue(String.class);
        String estado = d.child("estado").getValue(String.class);
        Long precio = d.child("precio").getValue(Long.class);

        if (id == null || nombre == null || imagen == null || imagen.isEmpty()) return null;
        if ("edicion".equals(estado)) return null;   // todavía no publicado

        String descripcion = d.child("descripcion").getValue(String.class);
        if (descripcion == null) descripcion = "";

        int mi = entero(d, "mesInicio"), di = entero(d, "diaInicio");
        int mf = entero(d, "mesFin"), df = entero(d, "diaFin");
        boolean temporada = mi >= 1 && mi <= 12 && mf >= 1 && mf <= 12 && di >= 1 && df >= 1;

        Articulo a = temporada
                ? new Articulo(id, nombre, descripcion, Tipo.MARCO, precio == null ? 0 : precio.intValue(),
                mi, di, mf, df)
                : new Articulo(id, nombre, descripcion, Tipo.MARCO, precio == null ? 0 : precio.intValue());
        a.imagenBase64 = imagen;

        // Inglés (si el Admin lo escribió).
        TextosButi.registrar(nombre, d.child("nombreIngles").getValue(String.class));
        TextosButi.registrar(descripcion, d.child("descripcionIngles").getValue(String.class));

        return a;
    }

    private static int entero(DataSnapshot d, String campo) {
        Long v = d.child(campo).getValue(Long.class);
        return v == null ? 0 : v.intValue();
    }

    /**
     * Pone la imagen del artículo (la de la app o la subida desde el Admin).
     * Devuelve false si no tiene.
     */
    public static boolean ponerImagen(@NonNull ImageView vista, @Nullable String id) {

        int r = recurso(vista.getContext(), id);
        if (r != 0) {
            vista.setImageResource(r);
            return true;
        }

        Articulo a = buscar(id);
        if (a == null || a.imagenBase64.isEmpty()) return false;

        android.graphics.Bitmap b;
        synchronized (TiendaButi.class) {
            String llave = a.id + "_" + a.imagenBase64.hashCode();
            b = imagenesNube.get(llave);
            if (b == null) {
                try {
                    byte[] bytes = android.util.Base64.decode(a.imagenBase64, android.util.Base64.DEFAULT);
                    b = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                } catch (Exception | OutOfMemoryError e) {
                    b = null;
                }
                if (b != null) imagenesNube.put(llave, b);
            }
        }

        if (b == null) return false;
        vista.setImageBitmap(b);
        return true;
    }

    public static int recurso(Context context, @Nullable String id) {
        if (context == null || id == null || id.isEmpty()) return 0;
        return context.getResources().getIdentifier(id, "drawable", context.getPackageName());
    }

    // =========================================================
    // ESTADO EN VIVO (lo comprado y el marco puesto)
    // =========================================================

    public interface AlCambiar {
        void cambio();
    }

    private static final Set<String> comprados = new HashSet<>();
    private static String marcoActual = null;
    private static final List<AlCambiar> escuchas = new ArrayList<>();

    private static String uidEscuchado = null;
    private static DatabaseReference refTienda;
    private static DatabaseReference refMarco;
    private static ValueEventListener escuchaTienda;
    private static ValueEventListener escuchaMarco;

    /** Se llama al iniciar sesión (ButiApp). Con null deja de escuchar. */
    public static synchronized void iniciar(@Nullable String uid) {

        // Marcos subidos desde el Admin (los ve cualquiera con sesión).
        if (uid != null) escucharNube();

        if (uid != null && uid.equals(uidEscuchado)) return;

        // Quitar lo del usuario anterior.
        if (refTienda != null && escuchaTienda != null) refTienda.removeEventListener(escuchaTienda);
        if (refMarco != null && escuchaMarco != null) refMarco.removeEventListener(escuchaMarco);

        comprados.clear();
        marcoActual = null;
        uidEscuchado = uid;
        avisar();

        if (uid == null) return;

        DatabaseReference usuario = FirebaseDatabase.getInstance()
                .getReference("usuarios").child(uid);

        refTienda = usuario.child("tienda");
        refMarco = usuario.child("marco");

        escuchaTienda = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                comprados.clear();
                for (DataSnapshot hijo : snapshot.getChildren()) {
                    Boolean valor = hijo.getValue(Boolean.class);
                    if (Boolean.TRUE.equals(valor) && hijo.getKey() != null) comprados.add(hijo.getKey());
                }
                avisar();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };

        escuchaMarco = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                marcoActual = snapshot.getValue(String.class);
                avisar();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };

        refTienda.addValueEventListener(escuchaTienda);
        refMarco.addValueEventListener(escuchaMarco);
    }

    public static synchronized boolean comprado(String id) {
        return comprados.contains(id);
    }

    @Nullable
    public static synchronized String marcoActual() {
        // Solo cuenta si de verdad lo compró.
        return marcoActual != null && comprados.contains(marcoActual) ? marcoActual : null;
    }

    /** Avatares de temporada que ya compró (para la ventana de elegir avatar). */
    public static synchronized List<String[]> avataresComprados(Context context) {
        List<String[]> lista = new ArrayList<>();
        for (Articulo a : CATALOGO) {
            if (a.tipo == Tipo.AVATAR && comprados.contains(a.id) && recurso(context, a.id) != 0) {
                lista.add(new String[]{a.id, a.nombre});
            }
        }
        return lista;
    }

    public static synchronized void escuchar(AlCambiar escucha) {
        if (!escuchas.contains(escucha)) escuchas.add(escucha);
    }

    public static synchronized void dejarDeEscuchar(AlCambiar escucha) {
        escuchas.remove(escucha);
    }

    private static void avisar() {
        List<AlCambiar> copia;
        synchronized (TiendaButi.class) {
            copia = new ArrayList<>(escuchas);
        }
        for (AlCambiar e : copia) e.cambio();
    }

    /**
     * Pone el marco del usuario sobre una ImageView (perfil, menú lateral…)
     * y lo actualiza solo. Se limpia cuando la pantalla se destruye.
     */
    public static void mostrarMarco(@NonNull LifecycleOwner duenio, @Nullable ImageView vistaMarco) {

        if (vistaMarco == null) return;
        if (duenio.getLifecycle().getCurrentState() == Lifecycle.State.DESTROYED) return;

        AlCambiar escucha = () -> vistaMarco.post(() -> ponerMarco(vistaMarco, marcoActual()));

        escucha.cambio();
        escuchar(escucha);

        duenio.getLifecycle().addObserver(new DefaultLifecycleObserver() {
            @Override
            public void onDestroy(@NonNull LifecycleOwner owner) {
                dejarDeEscuchar(escucha);
            }
        });
    }

    public static void ponerMarco(@NonNull ImageView vistaMarco, @Nullable String id) {
        if (id != null && ponerImagen(vistaMarco, id)) {
            vistaMarco.setVisibility(View.VISIBLE);
        } else {
            vistaMarco.setImageDrawable(null);
            vistaMarco.setVisibility(View.GONE);
        }
    }

    // =========================================================
    // COMPRAR Y USAR
    // =========================================================

    public enum Resultado { LISTO, SIN_DIAMANTES, FUERA_DE_TEMPORADA, YA_LO_TIENES, ERROR }

    public interface AlTerminar {
        void listo(Resultado resultado);
    }

    /** Descuenta los diamantes (transacción) y guarda el artículo como comprado. */
    public static void comprar(@NonNull Articulo articulo, @NonNull AlTerminar alTerminar) {

        FirebaseUser usuario = FirebaseAuth.getInstance().getCurrentUser();
        if (usuario == null) {
            alTerminar.listo(Resultado.ERROR);
            return;
        }
        if (comprado(articulo.id)) {
            alTerminar.listo(Resultado.YA_LO_TIENES);
            return;
        }
        if (!articulo.disponibleHoy()) {
            alTerminar.listo(Resultado.FUERA_DE_TEMPORADA);
            return;
        }

        DatabaseReference ref = FirebaseDatabase.getInstance()
                .getReference("usuarios").child(usuario.getUid());

        final boolean[] alcanzo = {false};

        ref.child("diamantes").runTransaction(new Transaction.Handler() {
            @NonNull
            @Override
            public Transaction.Result doTransaction(@NonNull MutableData actual) {
                Long valor = actual.getValue(Long.class);

                // La primera vuelta puede venir vacía (sin caché): se deja pasar
                // sin cambios para que Firebase la repita con el dato real.
                if (valor == null) {
                    alcanzo[0] = false;
                    return Transaction.success(actual);
                }

                long tiene = valor;

                if (tiene < articulo.precio) {
                    alcanzo[0] = false;
                    return Transaction.abort();
                }

                alcanzo[0] = true;
                actual.setValue(tiene - articulo.precio);
                return Transaction.success(actual);
            }

            @Override
            public void onComplete(@Nullable DatabaseError error, boolean confirmado,
                                   @Nullable DataSnapshot datos) {

                if (error != null) {
                    alTerminar.listo(Resultado.ERROR);
                    return;
                }
                if (!confirmado || !alcanzo[0]) {
                    alTerminar.listo(Resultado.SIN_DIAMANTES);
                    return;
                }

                ref.child("tienda").child(articulo.id).setValue(true)
                        .addOnCompleteListener(t ->
                                alTerminar.listo(t.isSuccessful() ? Resultado.LISTO : Resultado.ERROR));
            }
        });
    }

    /** Pone (o quita con null) el marco. */
    public static void usarMarco(@Nullable String id, @Nullable AlTerminar alTerminar) {

        FirebaseUser usuario = FirebaseAuth.getInstance().getCurrentUser();
        if (usuario == null) {
            if (alTerminar != null) alTerminar.listo(Resultado.ERROR);
            return;
        }

        FirebaseDatabase.getInstance()
                .getReference("usuarios").child(usuario.getUid())
                .child("marco").setValue(id)
                .addOnCompleteListener(t -> {
                    if (alTerminar != null) {
                        alTerminar.listo(t.isSuccessful() ? Resultado.LISTO : Resultado.ERROR);
                    }
                });
    }
}