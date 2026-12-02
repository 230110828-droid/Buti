package com.itsoeh.sbsc.buti.progreso;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.itsoeh.sbsc.buti.FotoPerfil;
import com.itsoeh.sbsc.buti.ProgresoButi;
import com.itsoeh.sbsc.buti.R;
import com.itsoeh.sbsc.buti.TextoConIconos;

import java.util.List;

/**
 * Podio: los 3 primeros lugares por XP y la clasificación de todos.
 * Los datos salen de ranking/general (cada usuario escribe solo el suyo).
 */
public class PodioFragment extends Fragment {

    private static final int CUANTOS = 50;

    private LinearLayout lista;
    private TextView txtVacio;
    private TextView txtMiLugar;

    public PodioFragment() {
        super(R.layout.fragment_podio);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        lista = view.findViewById(R.id.listaPodio);
        txtVacio = view.findViewById(R.id.txtVacioPodio);
        txtMiLugar = view.findViewById(R.id.txtMiLugarPodio);

        // Escalones: el 1.º más alto, luego el 2.º y el 3.º.
        prepararEscalon(view.findViewById(R.id.lugar1), 1, 92);
        prepararEscalon(view.findViewById(R.id.lugar2), 2, 66);
        prepararEscalon(view.findViewById(R.id.lugar3), 3, 48);

        // Me aseguro de aparecer en el podio con mis puntos actuales.
        ProgresoButi.actualizarRanking(0);

        // Un momento después se lee (para incluir mi actualización).
        view.postDelayed(this::cargar, 600);
    }

    private void cargar() {

        if (!isAdded() || getView() == null) return;

        ProgresoButi.leerRanking(0, CUANTOS, lugares -> {

            if (!isAdded() || getView() == null) return;

            View v = getView();
            llenarLugar(v.findViewById(R.id.lugar1), lugares.size() > 0 ? lugares.get(0) : null);
            llenarLugar(v.findViewById(R.id.lugar2), lugares.size() > 1 ? lugares.get(1) : null);
            llenarLugar(v.findViewById(R.id.lugar3), lugares.size() > 2 ? lugares.get(2) : null);

            llenarLista(lugares);
            ponerMiLugar(lugares);
        });
    }

    // =========================================
    // PODIO (1.º, 2.º y 3.º)
    // =========================================

    private void prepararEscalon(View lugar, int posicion, int altoDp) {

        if (lugar == null) return;

        int[] medallas = {R.drawable.ic_medalla_oro, R.drawable.ic_medalla_plata, R.drawable.ic_medalla_bronce};
        ((ImageView) lugar.findViewById(R.id.imgMedallaLugar)).setImageResource(medallas[posicion - 1]);

        TextView escalon = lugar.findViewById(R.id.escalonLugar);
        escalon.setText(String.valueOf(posicion));
        escalon.getLayoutParams().height = dp(altoDp);
        escalon.requestLayout();

        // Animación: los escalones suben.
        escalon.setScaleY(0f);
        escalon.setPivotY(dp(altoDp));
        escalon.animate().scaleY(1f).setStartDelay(150L * (4 - posicion)).setDuration(450).start();
    }

    private void llenarLugar(View lugar, @Nullable ProgresoButi.Lugar datos) {

        if (lugar == null) return;

        TextView nombre = lugar.findViewById(R.id.txtNombreLugar);
        TextView xp = lugar.findViewById(R.id.txtXpLugar);

        if (datos == null) {
            nombre.setText("—");
            xp.setText("");
            ponerAvatar(lugar.findViewById(R.id.imgAvatarLugar),
                    lugar.findViewById(R.id.txtInicialesLugar), null, "?");
            return;
        }

        nombre.setText(primerNombre(datos.nombre));
        xp.setText(datos.xp + " XP");
        ponerAvatar(lugar.findViewById(R.id.imgAvatarLugar),
                lugar.findViewById(R.id.txtInicialesLugar), datos.avatar, datos.nombre);

        lugar.setContentDescription(datos.nombre + ", " + datos.xp + " XP");
    }

    // =========================================
    // CLASIFICACIÓN
    // =========================================

    private void llenarLista(List<ProgresoButi.Lugar> lugares) {

        lista.removeAllViews();

        if (lugares.isEmpty()) {
            txtVacio.setText(getString(R.string.t_todavia_no_hay_puntos_completa_una_lecci));
            txtVacio.setVisibility(View.VISIBLE);
            return;
        }

        txtVacio.setVisibility(View.GONE);

        String miUid = miUid();

        for (int i = 0; i < lugares.size(); i++) {

            ProgresoButi.Lugar l = lugares.get(i);
            boolean soyYo = l.uid != null && l.uid.equals(miUid);

            LinearLayout fila = new LinearLayout(requireContext());
            fila.setOrientation(LinearLayout.HORIZONTAL);
            fila.setGravity(Gravity.CENTER_VERTICAL);
            fila.setPadding(dp(14), dp(10), dp(14), dp(10));
            fila.setBackgroundResource(R.drawable.bg_practicar_tarjeta);

            if (soyYo) {
                fila.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                        ContextCompat.getColor(requireContext(), R.color.buti_dorado)));
            }

            LinearLayout.LayoutParams pf = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            pf.topMargin = dp(8);
            fila.setLayoutParams(pf);

            TextView posicion = new TextView(requireContext());
            posicion.setTextSize(16);
            posicion.setText(i < 3
                    ? TextoConIconos.aplicar(requireContext(),
                    new String[]{"[oro]", "[plata]", "[bronce]"}[i], posicion.getTextSize())
                    : String.valueOf(i + 1));
            posicion.setTypeface(Typeface.DEFAULT_BOLD);
            posicion.setGravity(Gravity.CENTER);
            posicion.setTextColor(color(soyYo ? R.color.buti_sobre_acento : R.color.buti_titulo));
            fila.addView(posicion, new LinearLayout.LayoutParams(dp(36), LinearLayout.LayoutParams.WRAP_CONTENT));

            TextView nombre = new TextView(requireContext());
            nombre.setText(soyYo ? l.nombre + getString(R.string.pod_tu) : l.nombre);
            nombre.setTextSize(15);
            nombre.setMaxLines(1);
            nombre.setEllipsize(android.text.TextUtils.TruncateAt.END);
            nombre.setTextColor(color(soyYo ? R.color.buti_sobre_acento : R.color.buti_titulo));
            LinearLayout.LayoutParams pn = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            pn.leftMargin = dp(8);
            fila.addView(nombre, pn);

            TextView xp = new TextView(requireContext());
            xp.setText(l.xp + " XP");
            xp.setTextSize(14);
            xp.setTypeface(Typeface.DEFAULT_BOLD);
            xp.setTextColor(color(soyYo ? R.color.buti_sobre_acento : R.color.buti_dorado));
            fila.addView(xp);

            fila.setContentDescription(getString(R.string.pod_desc, i + 1, l.nombre, l.xp));

            // Entran una tras otra.
            fila.setAlpha(0f);
            fila.setTranslationY(dp(10));
            fila.animate().alpha(1f).translationY(0f).setStartDelay(40L * Math.min(i, 15)).setDuration(250).start();

            lista.addView(fila);
        }
    }

    private void ponerMiLugar(List<ProgresoButi.Lugar> lugares) {

        String miUid = miUid();

        for (int i = 0; i < lugares.size(); i++) {
            if (lugares.get(i).uid != null && lugares.get(i).uid.equals(miUid)) {
                int lugar = i + 1;
                txtMiLugarPodio(lugar == 1
                        ? getString(R.string.pod_primero, lugares.get(i).xp)
                        : getString(R.string.pod_lugar_n, lugar, lugares.get(i).xp,
                        lugares.get(i - 1).xp - lugares.get(i).xp + 1));
                return;
            }
        }

        txtMiLugarPodio(lugares.size() >= CUANTOS
                ? getString(R.string.pod_fuera, CUANTOS)
                : getString(R.string.t_completa_una_leccion_practica_o_juego_pa));
    }

    private void txtMiLugarPodio(String texto) {
        txtMiLugar.setText(TextoConIconos.aplicar(requireContext(), texto, txtMiLugar.getTextSize()));
    }

    // =========================================
    // AYUDANTES
    // =========================================

    private void ponerAvatar(ImageView imagen, TextView iniciales,
                             @Nullable String avatar, @Nullable String nombre) {

        int recurso = avatar == null ? 0 : FotoPerfil.recursoAvatar(requireContext(), avatar);

        if (recurso != 0) {
            imagen.setImageResource(recurso);
            imagen.setVisibility(View.VISIBLE);
            iniciales.setVisibility(View.GONE);
        } else {
            imagen.setVisibility(View.GONE);
            iniciales.setVisibility(View.VISIBLE);
            iniciales.setText(nombre == null || "?".equals(nombre) ? "?" : FotoPerfil.iniciales(nombre));
        }
    }

    private String primerNombre(@Nullable String nombre) {
        if (nombre == null) return "—";
        String limpio = nombre.trim();
        int espacio = limpio.indexOf(' ');
        return espacio > 0 ? limpio.substring(0, espacio) : limpio;
    }

    @Nullable
    private String miUid() {
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        return u == null ? null : u.getUid();
    }

    private int color(int recurso) {
        return ContextCompat.getColor(requireContext(), recurso);
    }

    private int dp(int valor) {
        return Math.round(valor * getResources().getDisplayMetrics().density);
    }
}