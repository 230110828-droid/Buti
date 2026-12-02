package com.itsoeh.sbsc.buti;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Transaction;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Lugar ÚNICO donde B'ÜTI guarda puntos y racha.
 *
 * Estructura en Firebase (usuarios/{uid}):
 *   progresoLecciones/nivelN/etapaM  -> completada, puntos (mejor), intentos, fecha
 *   puntosActividades                -> puntos de práctica y juegos
 *   puntosPorDia/{yyyy-MM-dd}         -> puntos ganados ese día (gráfica semanal)
 *   racha/diasActuales, ultimaFecha, mejorRacha
 *
 * Racha con 1 día de gracia (maguey congelado):
 *   0 días sin actividad  → ACTIVA     (ya practicó hoy)
 *   1 día                 → PENDIENTE  (practicó ayer, hoy aún no)
 *   2 días                → CONGELADA  (faltó ayer: la racha se pausa)
 *   3 o más               → PERDIDA    (la racha vuelve a 0)
 * Si practica con la racha CONGELADA, se descongela y sigue (+1).
 *
 * Puntos totales = suma del mejor puntaje de cada etapa + puntosActividades.
 * Repetir una etapa solo suma si mejoras tu puntaje (no se pueden "inflar").
 */
public final class ProgresoButi {

    // Puntos por respuesta
    public static final int PUNTOS_ACIERTO = 10;   // respuesta correcta
    public static final int PUNTOS_REPASO = 5;     // acierto en la ronda de repaso

    // Práctica libre: vale menos que las lecciones
    public static final int PUNTOS_PRACTICA = 5;
    public static final int PUNTOS_PRACTICA_REPASO = 2;

    // Puntos de los juegos (al terminar una partida)
    public static final int PUNTOS_MEMORAMA = 15;
    public static final int PUNTOS_DIFERENCIAS = 15;
    public static final int PUNTOS_ROMPECABEZAS_POR_NIVEL = 10; // 3x3=10, 4x4=20, 5x5=30
    public static final int PUNTOS_ATRAPA_POR_ACIERTO = 5;

    // Diamantes (moneda para gastar en la tienda).
    public static final int DIAMANTES_ETAPA = 2;    // primera vez que se aprueba una etapa
    public static final int DIAMANTES_NIVEL = 10;   // primera vez que se completa un nivel (5 etapas)
    public static final int DIAMANTES_TRES_ESTRELLAS = 5; // primera vez que un nivel llega a 3 estrellas
    public static final int DIAMANTES_RACHA_7 = 20;  // cada 7 días seguidos de racha

    public static final int TOTAL_NIVELES = 11;
    public static final int ETAPAS_POR_NIVEL = 5;

    // Diamantes ganados en el último guardado (para avisar en pantalla).
    private static volatile int ultimosDiamantes = 0;

    /** Diamantes que se ganaron en el último guardado. Solo los devuelve una vez. */
    public static int tomarDiamantesGanados() {
        int d = ultimosDiamantes;
        ultimosDiamantes = 0;
        return d;
    }

    /** Respuesta de Firebase: cuántos puntos se sumaron y la racha actual. */
    public interface AlGuardar {
        void listo(int puntosSumados, int racha);
    }

    private ProgresoButi() {
    }

    // =========================================
    // FECHAS
    // =========================================

    private static final String FORMATO_DIA = "yyyy-MM-dd";

    public static String hoy() {
        return new SimpleDateFormat(FORMATO_DIA, Locale.US).format(new Date());
    }

    public static String ayer() {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_YEAR, -1);
        return new SimpleDateFormat(FORMATO_DIA, Locale.US).format(c.getTime());
    }

    /** Días completos entre una fecha yyyy-MM-dd y hoy (-1 si no se puede leer). */
    public static int diasDesde(@Nullable String fecha) {

        if (fecha == null) return -1;

        try {
            SimpleDateFormat formato = new SimpleDateFormat(FORMATO_DIA, Locale.US);
            Date dia = formato.parse(fecha);
            Date hoy = formato.parse(hoy());
            if (dia == null || hoy == null) return -1;
            long diferencia = hoy.getTime() - dia.getTime();
            // Se redondea por si un día tuvo 23 o 25 horas (horario de verano).
            return (int) Math.round(diferencia / 86_400_000d);
        } catch (Exception e) {
            return -1;
        }
    }

    public static String diaDe(Calendar calendario) {
        return new SimpleDateFormat(FORMATO_DIA, Locale.US).format(calendario.getTime());
    }

    @Nullable
    private static DatabaseReference usuario() {
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        if (u == null) return null;
        return FirebaseDatabase.getInstance().getReference("usuarios").child(u.getUid());
    }

    // =========================================
    // GUARDAR: LECCIONES
    // =========================================

    /**
     * Guarda el resultado de una etapa.
     * - "puntos" guarda tu MEJOR puntaje de esa etapa.
     * - Solo se suma a tu total la mejora (si repites y sacas menos, no resta ni suma).
     * - La etapa queda completada si la aprobaste alguna vez.
     * - Siempre cuenta para la racha del día.
     */
    public static void guardarEtapa(
            int nivel,
            int etapa,
            int puntos,
            boolean aprobada,
            @Nullable AlGuardar alGuardar) {
        guardarEtapa(nivel, etapa, puntos, aprobada, 0, -1, alGuardar);
    }

    /**
     * Guarda una etapa con su tiempo (segundos) y su porcentaje de aciertos (0-100, -1 si no aplica).
     * La primera vez que se aprueba da diamantes; si con ella se completa el nivel, da más.
     */
    public static void guardarEtapa(
            int nivel,
            int etapa,
            int puntos,
            boolean aprobada,
            int segundos,
            int porcentaje,
            @Nullable AlGuardar alGuardar) {

        DatabaseReference ref = usuario();

        if (ref == null) {
            if (alGuardar != null) alGuardar.listo(0, 0);
            return;
        }

        final int[] mejora = {0};
        // 1 si es la primera vez que se aprueba esta etapa.
        final int[] primeraVez = {0};

        ref.child("progresoLecciones")
                .child("nivel" + nivel)
                .child("etapa" + etapa)
                .runTransaction(new Transaction.Handler() {

                    @NonNull
                    @Override
                    public Transaction.Result doTransaction(@NonNull MutableData datos) {

                        Boolean completada = datos.child("completada").getValue(Boolean.class);
                        Integer anterior = datos.child("puntos").getValue(Integer.class);
                        Integer intentos = datos.child("intentos").getValue(Integer.class);

                        int mejorAnterior = anterior == null ? 0 : anterior;
                        int mejorNuevo = Math.max(mejorAnterior, puntos);

                        mejora[0] = mejorNuevo - mejorAnterior;

                        datos.child("puntos").setValue(mejorNuevo);
                        datos.child("mejorPuntuacion").setValue(mejorNuevo);
                        datos.child("intentos").setValue(intentos == null ? 1 : intentos + 1);
                        datos.child("completada").setValue(Boolean.TRUE.equals(completada) || aprobada);

                        primeraVez[0] = (aprobada && !Boolean.TRUE.equals(completada)) ? 1 : 0;

                        // Tiempo: el total jugado y el mejor tiempo al aprobar.
                        if (segundos > 0) {
                            Integer totalTiempo = datos.child("tiempoTotal").getValue(Integer.class);
                            datos.child("tiempoTotal").setValue((totalTiempo == null ? 0 : totalTiempo) + segundos);
                            datos.child("ultimoTiempo").setValue(segundos);

                            if (aprobada) {
                                Integer mejorTiempo = datos.child("mejorTiempo").getValue(Integer.class);
                                if (mejorTiempo == null || mejorTiempo <= 0 || segundos < mejorTiempo) {
                                    datos.child("mejorTiempo").setValue(segundos);
                                }
                            }
                        }

                        // Mejor porcentaje de aciertos (sirve para las estrellas).
                        if (porcentaje >= 0) {
                            Integer mejorPorcentaje = datos.child("mejorPorcentaje").getValue(Integer.class);
                            if (mejorPorcentaje == null || porcentaje > mejorPorcentaje) {
                                datos.child("mejorPorcentaje").setValue(Math.min(100, porcentaje));
                            }
                        }

                        if (aprobada) {
                            datos.child("fecha").setValue(
                                    new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
                                            .format(new Date()));
                        }

                        return Transaction.success(datos);
                    }

                    @Override
                    public void onComplete(@Nullable DatabaseError error,
                                           boolean confirmado,
                                           @Nullable DataSnapshot snapshot) {

                        int sumados = (error == null && confirmado) ? mejora[0] : 0;
                        boolean nueva = error == null && confirmado && primeraVez[0] == 1;

                        sumarAlDia(ref, sumados);

                        Runnable seguir = () -> registrarRacha(ref, racha -> {
                            actualizarRanking(nivel);
                            if (alGuardar != null) alGuardar.listo(sumados, racha);
                        });

                        // Revisar el nivel: diamantes de la primera vez y de las 3 estrellas.
                        ref.child("progresoLecciones").child("nivel" + nivel)
                                .addListenerForSingleValueEvent(new ValueEventListener() {
                                    @Override
                                    public void onDataChange(@NonNull DataSnapshot nivelSnap) {

                                        int completas = completasDe(nivelSnap);
                                        int ganados = 0;

                                        if (nueva) {
                                            ganados += DIAMANTES_ETAPA;
                                            if (completas >= ETAPAS_POR_NIVEL) ganados += DIAMANTES_NIVEL;
                                        }

                                        boolean yaPremiado = Boolean.TRUE.equals(
                                                nivelSnap.child("premioTresEstrellas").getValue(Boolean.class));

                                        if (!yaPremiado && estrellasDe(nivelSnap) == 3) {
                                            ganados += DIAMANTES_TRES_ESTRELLAS;
                                            ref.child("progresoLecciones").child("nivel" + nivel)
                                                    .child("premioTresEstrellas").setValue(true);
                                        }

                                        sumarDiamantes(ref, ganados, seguir);
                                    }

                                    @Override
                                    public void onCancelled(@NonNull DatabaseError e) {
                                        sumarDiamantes(ref, nueva ? DIAMANTES_ETAPA : 0, seguir);
                                    }
                                });
                    }
                });
    }

    // =========================================
    // GUARDAR: PRÁCTICA Y JUEGOS
    // =========================================

    /** Suma puntos de práctica o de un juego y cuenta para la racha. */
    public static void sumarPuntosActividad(int puntos, @Nullable AlGuardar alGuardar) {

        DatabaseReference ref = usuario();

        if (ref == null) {
            if (alGuardar != null) alGuardar.listo(0, 0);
            return;
        }

        final int suma = Math.max(0, puntos);

        ref.child("puntosActividades").runTransaction(new Transaction.Handler() {

            @NonNull
            @Override
            public Transaction.Result doTransaction(@NonNull MutableData datos) {
                Integer actual = datos.getValue(Integer.class);
                datos.setValue((actual == null ? 0 : actual) + suma);
                return Transaction.success(datos);
            }

            @Override
            public void onComplete(@Nullable DatabaseError error,
                                   boolean confirmado,
                                   @Nullable DataSnapshot snapshot) {

                int sumados = (error == null && confirmado) ? suma : 0;

                sumarAlDia(ref, sumados);
                registrarRacha(ref, racha -> {
                    actualizarRanking(0);
                    if (alGuardar != null) alGuardar.listo(sumados, racha);
                });
            }
        });
    }

    // =========================================
    // PUNTOS DEL DÍA (gráfica semanal)
    // =========================================

    private static void sumarAlDia(DatabaseReference ref, int puntos) {

        if (puntos <= 0) return;

        ref.child("puntosPorDia").child(hoy()).runTransaction(new Transaction.Handler() {

            @NonNull
            @Override
            public Transaction.Result doTransaction(@NonNull MutableData datos) {
                Integer actual = datos.getValue(Integer.class);
                datos.setValue((actual == null ? 0 : actual) + puntos);
                return Transaction.success(datos);
            }

            @Override
            public void onComplete(@Nullable DatabaseError error, boolean c,
                                   @Nullable DataSnapshot s) {
            }
        });
    }

    // =========================================
    // RACHA: sube una vez por día
    // =========================================

    private interface AlRacha {
        void listo(int racha);
    }

    // true cuando la racha se acaba de registrar por primera vez hoy.
    private static volatile boolean rachaNuevaHoy = false;

    // true cuando la actividad de hoy descongeló el maguey.
    private static volatile boolean rachaDescongeladaHoy = false;

    /** ¿La actividad de hoy salvó una racha congelada? Solo devuelve true una vez. */
    public static boolean tomarDescongelada() {
        boolean descongelada = rachaDescongeladaHoy;
        rachaDescongeladaHoy = false;
        return descongelada;
    }

    /**
     * ¿La última actividad fue la primera del día? (para mostrar la
     * pantalla de racha). Se "consume": solo devuelve true una vez.
     */
    public static boolean tomarRachaNueva() {
        boolean nueva = rachaNuevaHoy;
        rachaNuevaHoy = false;
        return nueva;
    }

    private static void registrarRacha(DatabaseReference ref, AlRacha alRacha) {

        final String hoy = hoy();
        // {racha, 1 si es la primera actividad de hoy, 1 si se descongeló}
        final int[] resultado = {0, 0, 0};

        ref.child("racha").runTransaction(new Transaction.Handler() {

            @NonNull
            @Override
            public Transaction.Result doTransaction(@NonNull MutableData datos) {

                String ultima = datos.child("ultimaFecha").getValue(String.class);
                Integer dias = datos.child("diasActuales").getValue(Integer.class);
                Integer mejor = datos.child("mejorRacha").getValue(Integer.class);

                int actuales = dias == null ? 0 : dias;

                // Ya contaba hoy: no sube otra vez.
                if (hoy.equals(ultima)) {
                    resultado[0] = Math.max(1, actuales);
                    resultado[1] = 0;
                    return Transaction.success(datos);
                }

                int sinPracticar = diasDesde(ultima);

                // Practicó ayer → sigue la racha.
                // Faltó solo ayer (maguey congelado) → se descongela y sigue.
                // Faltó más días → empieza de nuevo.
                int nueva;

                if (sinPracticar == 1) {
                    nueva = actuales + 1;
                } else if (sinPracticar == 2 && actuales > 0) {
                    nueva = actuales + 1;
                    resultado[2] = 1;
                } else {
                    nueva = 1;
                }

                datos.child("diasActuales").setValue(nueva);
                datos.child("ultimaFecha").setValue(hoy);
                datos.child("mejorRacha").setValue(Math.max(mejor == null ? 0 : mejor, nueva));

                resultado[0] = nueva;
                resultado[1] = 1;
                return Transaction.success(datos);
            }

            @Override
            public void onComplete(@Nullable DatabaseError error,
                                   boolean confirmado,
                                   @Nullable DataSnapshot snapshot) {
                // Para el recordatorio diario: hoy ya hubo actividad.
                if (error == null && confirmado && ButiApp.contexto() != null) {
                    NotificacionesButi.registrarActividad(ButiApp.contexto(), hoy, resultado[0]);
                }

                if (error == null && confirmado && resultado[1] == 1) {
                    rachaNuevaHoy = true;
                    rachaDescongeladaHoy = resultado[2] == 1;

                    // Premio: cada 7 días seguidos de racha.
                    if (resultado[0] > 0 && resultado[0] % 7 == 0) {
                        sumarDiamantes(ref, DIAMANTES_RACHA_7, () -> alRacha.listo(resultado[0]));
                        return;
                    }
                }
                alRacha.listo(resultado[0]);
            }
        });
    }

    // =========================================
    // DIAMANTES
    // =========================================

    private static void sumarDiamantes(DatabaseReference ref, int cantidad, Runnable alTerminar) {

        if (cantidad <= 0) {
            alTerminar.run();
            return;
        }

        ref.child("diamantes").runTransaction(new Transaction.Handler() {
            @NonNull
            @Override
            public Transaction.Result doTransaction(@NonNull MutableData datos) {
                Integer actual = datos.getValue(Integer.class);
                datos.setValue((actual == null ? 0 : actual) + cantidad);
                return Transaction.success(datos);
            }

            @Override
            public void onComplete(@Nullable DatabaseError error, boolean confirmado,
                                   @Nullable DataSnapshot snapshot) {
                if (error == null && confirmado) ultimosDiamantes += cantidad;
                alTerminar.run();
            }
        });
    }

    public static int diamantes(DataSnapshot usuario) {
        Long d = usuario.child("diamantes").getValue(Long.class);
        return d == null ? 0 : d.intValue();
    }

    // =========================================
    // ESTRELLAS (1 a 3 por nivel)
    // =========================================

    private static int completasDe(DataSnapshot nivelSnap) {
        int completas = 0;
        for (int e = 1; e <= ETAPAS_POR_NIVEL; e++) {
            if (Boolean.TRUE.equals(nivelSnap.child("etapa" + e).child("completada").getValue(Boolean.class))) {
                completas++;
            }
        }
        return completas;
    }

    /**
     * Estrellas de un nivel: 0 si no está completo; si lo está, según el promedio
     * del mejor porcentaje de aciertos de sus 5 etapas:
     * 1 estrella al completarlo, 2 con 70 % o más, 3 con 90 % o más.
     */
    private static int estrellasDe(DataSnapshot nivelSnap) {

        if (completasDe(nivelSnap) < ETAPAS_POR_NIVEL) return 0;

        int suma = 0;
        int conDato = 0;

        for (int e = 1; e <= ETAPAS_POR_NIVEL; e++) {
            Long p = nivelSnap.child("etapa" + e).child("mejorPorcentaje").getValue(Long.class);
            if (p != null) {
                suma += p.intValue();
                conDato++;
            }
        }

        // Niveles terminados antes de que se guardara el porcentaje: 1 estrella.
        if (conDato == 0) return 1;

        int promedio = suma / conDato;
        if (promedio >= 90) return 3;
        if (promedio >= 70) return 2;
        return 1;
    }

    /** Estrellas a partir del nodo de un nivel (progresoLecciones/nivelN). */
    public static int estrellasDeNivel(DataSnapshot nivelSnap) {
        return estrellasDe(nivelSnap);
    }

    public static int estrellasNivel(DataSnapshot usuario, int nivel) {
        return estrellasDe(usuario.child("progresoLecciones").child("nivel" + nivel));
    }

    /** Mejor tiempo total del nivel (suma de los mejores tiempos de sus etapas). */
    private static int tiempoDe(DataSnapshot nivelSnap) {
        int total = 0;
        for (int e = 1; e <= ETAPAS_POR_NIVEL; e++) {
            Long t = nivelSnap.child("etapa" + e).child("mejorTiempo").getValue(Long.class);
            if (t != null && t > 0) total += t.intValue();
        }
        return total;
    }

    private static int puntosDe(DataSnapshot nivelSnap) {
        int total = 0;
        for (DataSnapshot etapa : nivelSnap.getChildren()) {
            Long p = etapa.child("puntos").getValue(Long.class);
            if (p != null && p > 0) total += p.intValue();
        }
        return total;
    }

    // =========================================
    // RANKING (podio general y Top 3 por nivel)
    //   ranking/general/{uid}         = {nombre, avatar, xp}
    //   ranking/niveles/nivelN/{uid}  = {nombre, avatar, xp, tiempo, estrellas}
    // =========================================

    /** Actualiza mi lugar en el podio y, si nivel > 0, en el Top de ese nivel. */
    public static void actualizarRanking(int nivel) {

        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        DatabaseReference ref = usuario();
        if (u == null || ref == null) return;

        String uid = u.getUid();
        DatabaseReference ranking = FirebaseDatabase.getInstance().getReference("ranking");

        ref.child("nombre").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot nombreSnap) {

                String nombre = nombreSnap.getValue(String.class);
                if (nombre == null || nombre.trim().isEmpty()) {
                    nombre = u.getDisplayName() != null ? u.getDisplayName() : "Estudiante";
                }
                final String nombreFinal = nombre;

                ref.child("avatar").addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot avatarSnap) {

                        String avatar = avatarSnap.getValue(String.class);

                        ref.child("progresoLecciones").addListenerForSingleValueEvent(new ValueEventListener() {
                            @Override
                            public void onDataChange(@NonNull DataSnapshot lecciones) {

                                ref.child("puntosActividades").addListenerForSingleValueEvent(new ValueEventListener() {
                                    @Override
                                    public void onDataChange(@NonNull DataSnapshot actividades) {

                                        int xp = 0;
                                        for (DataSnapshot n : lecciones.getChildren()) xp += puntosDe(n);
                                        Long extra = actividades.getValue(Long.class);
                                        if (extra != null && extra > 0) xp += extra.intValue();

                                        java.util.Map<String, Object> general = new java.util.HashMap<>();
                                        general.put("nombre", nombreFinal);
                                        general.put("avatar", avatar);
                                        general.put("xp", xp);
                                        ranking.child("general").child(uid).setValue(general);

                                        if (nivel > 0) {
                                            DataSnapshot n = lecciones.child("nivel" + nivel);
                                            java.util.Map<String, Object> deNivel = new java.util.HashMap<>();
                                            deNivel.put("nombre", nombreFinal);
                                            deNivel.put("avatar", avatar);
                                            deNivel.put("xp", puntosDe(n));
                                            deNivel.put("tiempo", tiempoDe(n));
                                            deNivel.put("estrellas", estrellasDe(n));
                                            ranking.child("niveles").child("nivel" + nivel).child(uid).setValue(deNivel);
                                        }
                                    }

                                    @Override public void onCancelled(@NonNull DatabaseError e) { }
                                });
                            }

                            @Override public void onCancelled(@NonNull DatabaseError e) { }
                        });
                    }

                    @Override public void onCancelled(@NonNull DatabaseError e) { }
                });
            }

            @Override public void onCancelled(@NonNull DatabaseError e) { }
        });
    }

    /** Un lugar en el ranking. */
    public static final class Lugar {
        public String uid;
        public String nombre;
        @Nullable public String avatar;
        public int xp;
        public int tiempo;
        public int estrellas;
    }

    public interface AlLeerRanking {
        void listo(java.util.List<Lugar> lugares);
    }

    /** Top de un nivel (nivel > 0) o podio general (nivel = 0), ordenado de mayor a menor. */
    public static void leerRanking(int nivel, int cuantos, AlLeerRanking alLeer) {

        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("ranking");
        ref = nivel > 0 ? ref.child("niveles").child("nivel" + nivel) : ref.child("general");

        ref.orderByChild("xp").limitToLast(Math.max(cuantos, 10))
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {

                        java.util.List<Lugar> lista = new java.util.ArrayList<>();

                        for (DataSnapshot hijo : snapshot.getChildren()) {
                            Lugar l = new Lugar();
                            l.uid = hijo.getKey();
                            l.nombre = hijo.child("nombre").getValue(String.class);
                            if (l.nombre == null) l.nombre = "Estudiante";
                            l.avatar = hijo.child("avatar").getValue(String.class);
                            Long xp = hijo.child("xp").getValue(Long.class);
                            Long tiempo = hijo.child("tiempo").getValue(Long.class);
                            Long estrellas = hijo.child("estrellas").getValue(Long.class);
                            l.xp = xp == null ? 0 : xp.intValue();
                            l.tiempo = tiempo == null ? 0 : tiempo.intValue();
                            l.estrellas = estrellas == null ? 0 : estrellas.intValue();
                            if (l.xp > 0) lista.add(l);
                        }

                        // Más XP primero; si empatan, menos tiempo.
                        java.util.Collections.sort(lista, (a, b) -> {
                            if (a.xp != b.xp) return Integer.compare(b.xp, a.xp);
                            int ta = a.tiempo <= 0 ? Integer.MAX_VALUE : a.tiempo;
                            int tb = b.tiempo <= 0 ? Integer.MAX_VALUE : b.tiempo;
                            return Integer.compare(ta, tb);
                        });

                        alLeer.listo(lista.size() > cuantos ? lista.subList(0, cuantos) : lista);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        alLeer.listo(new java.util.ArrayList<>());
                    }
                });
    }

    // =========================================
    // PORCENTAJES
    // =========================================

    /** Etapas completadas de un nivel (0 a 5). */
    public static int etapasCompletadas(DataSnapshot usuario, int nivel) {
        DataSnapshot n = usuario.child("progresoLecciones").child("nivel" + nivel);
        int completas = 0;
        for (int e = 1; e <= ETAPAS_POR_NIVEL; e++) {
            if (Boolean.TRUE.equals(n.child("etapa" + e).child("completada").getValue(Boolean.class))) {
                completas++;
            }
        }
        return completas;
    }

    /** Porcentaje completado de un nivel (0-100). */
    public static int porcentajeNivel(DataSnapshot usuario, int nivel) {
        return Math.round(etapasCompletadas(usuario, nivel) * 100f / ETAPAS_POR_NIVEL);
    }

    /** Porcentaje completado de todo el camino (0-100). */
    public static int porcentajeGeneral(DataSnapshot usuario) {
        int completas = 0;
        for (int n = 1; n <= TOTAL_NIVELES; n++) completas += etapasCompletadas(usuario, n);
        return Math.round(completas * 100f / (TOTAL_NIVELES * ETAPAS_POR_NIVEL));
    }

    /** Segundos como «2 min 35 s». */
    public static String formatoTiempo(int segundos) {
        if (segundos <= 0) return "—";
        int m = segundos / 60;
        int s = segundos % 60;
        return m > 0 ? m + " min " + s + " s" : s + " s";
    }

    // =========================================
    // LEER (Inicio, Lecciones, Progreso, Perfil)
    // =========================================

    /** Puntos totales: mejor puntaje de cada etapa + práctica y juegos. */
    public static int puntosTotales(DataSnapshot usuario) {

        int total = 0;

        for (DataSnapshot nivel : usuario.child("progresoLecciones").getChildren()) {

            String clave = nivel.getKey();
            if (clave == null || !clave.startsWith("nivel")) continue;

            for (DataSnapshot etapa : nivel.getChildren()) {
                Long puntos = etapa.child("puntos").getValue(Long.class);
                if (puntos != null && puntos > 0) total += puntos.intValue();
            }
        }

        Long actividades = usuario.child("puntosActividades").getValue(Long.class);
        if (actividades != null && actividades > 0) total += actividades.intValue();

        return total;
    }

    // =========================================
    // ESTADO DE LA RACHA (maguey activo, congelado o seco)
    // =========================================

    public enum Estado { SIN_RACHA, ACTIVA, PENDIENTE, CONGELADA, PERDIDA }

    /** Cómo está la racha hoy. */
    public static final class EstadoRacha {
        public final Estado estado;
        /** Días que se muestran (0 si se perdió). */
        public final int dias;
        /** Días que tenía antes de perderse (solo en PERDIDA). */
        public final int diasPerdidos;
        public final int mejor;
        @Nullable public final String ultimaFecha;

        EstadoRacha(Estado estado, int dias, int diasPerdidos, int mejor, @Nullable String ultimaFecha) {
            this.estado = estado;
            this.dias = dias;
            this.diasPerdidos = diasPerdidos;
            this.mejor = mejor;
            this.ultimaFecha = ultimaFecha;
        }
    }

    public static EstadoRacha estadoRacha(DataSnapshot usuario) {

        DataSnapshot racha = usuario.child("racha");

        String ultima = racha.child("ultimaFecha").getValue(String.class);
        Long diasLeidos = racha.child("diasActuales").getValue(Long.class);
        Long mejorLeida = racha.child("mejorRacha").getValue(Long.class);

        int dias = diasLeidos == null ? 0 : diasLeidos.intValue();
        int mejor = Math.max(dias, mejorLeida == null ? 0 : mejorLeida.intValue());

        if (dias <= 0 || ultima == null) {
            return new EstadoRacha(Estado.SIN_RACHA, 0, 0, mejor, ultima);
        }

        int sinPracticar = diasDesde(ultima);

        if (sinPracticar == 0) return new EstadoRacha(Estado.ACTIVA, dias, 0, mejor, ultima);
        if (sinPracticar == 1) return new EstadoRacha(Estado.PENDIENTE, dias, 0, mejor, ultima);
        if (sinPracticar == 2) return new EstadoRacha(Estado.CONGELADA, dias, 0, mejor, ultima);

        return new EstadoRacha(Estado.PERDIDA, 0, dias, mejor, ultima);
    }

    /**
     * Racha que se debe mostrar. Congelada sigue contando (está en pausa);
     * solo se muestra 0 cuando ya se perdió.
     */
    public static int rachaVigente(DataSnapshot usuario) {
        return estadoRacha(usuario).dias;
    }

    /** Puntos ganados en un día (yyyy-MM-dd). */
    public static int puntosDelDia(DataSnapshot usuario, String dia) {
        Long puntos = usuario.child("puntosPorDia").child(dia).getValue(Long.class);
        return puntos == null ? 0 : puntos.intValue();
    }
}