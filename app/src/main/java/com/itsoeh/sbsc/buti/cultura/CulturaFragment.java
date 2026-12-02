package com.itsoeh.sbsc.buti.cultura;

import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.button.MaterialButton;
import com.itsoeh.sbsc.buti.PantallaButi;
import com.itsoeh.sbsc.buti.R;
import com.itsoeh.sbsc.buti.TextosButi;

public class CulturaFragment extends Fragment {

    public CulturaFragment() {
        super(R.layout.fragment_cultura);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // ANIMACIONES DE ENTRADA
        animarEntrada(view.findViewById(R.id.cardExploraIxmiquilpan), 60);
        animarEntrada(view.findViewById(R.id.cardPuebloDexthi), 150);
        animarEntrada(view.findViewById(R.id.cardPuebloNith), 280);
        animarEntrada(view.findViewById(R.id.cardPuebloPanales), 410);

        animarEntrada(view.findViewById(R.id.cardTemaMaguey), 540);
        animarEntrada(view.findViewById(R.id.cardTemaBordados), 650);
        animarEntrada(view.findViewById(R.id.cardTemaGastronomia), 760);
        animarEntrada(view.findViewById(R.id.cardTemaSanMiguel), 870);

        // PUEBLO: EL DEXTHI
        view.findViewById(R.id.cardPuebloDexthi).setOnClickListener(v -> {
            animarToque(v);

            mostrarDetalle(
                    "El Dexthi",
                    "Tradición artesanal",
                    "El Dexthi San Juanico es una comunidad de Ixmiquilpan que conserva conocimientos artesanales relacionados con el aprovechamiento del maguey y la elaboración de productos de ixtle.",
                    R.drawable.milpa_atardecer_nube
            );
        });

        // PUEBLO: EL NITH
        view.findViewById(R.id.cardPuebloNith).setOnClickListener(v -> {
            animarToque(v);

            mostrarDetalle(
                    "El Nith",
                    "Artesanía en madera",
                    "El Nith destaca por su trabajo artesanal con madera de enebro y concha de abulón. Sus artesanos elaboran piezas decorativas mediante técnicas de tallado e incrustación.",
                    R.drawable.nith_casas_ladera
            );
        });

        // PUEBLO: PANALES
        view.findViewById(R.id.cardPuebloPanales).setOnClickListener(v -> {
            animarToque(v);

            mostrarDetalle(
                    "Panales",
                    "Organización comunitaria",
                    "Panales es una comunidad de Ixmiquilpan donde las celebraciones religiosas y la participación de sus habitantes forman parte de su identidad. Destaca su fiesta patronal en honor a San Miguel Arcángel durante septiembre.",
                    R.drawable.panales_valle_agricola
            );
        });

        // TEMA: MAGUEY
        view.findViewById(R.id.cardTemaMaguey).setOnClickListener(v -> {
            animarToque(v);

            mostrarDetalle(
                    "El maguey",
                    "Aprovechamiento tradicional",
                    "El maguey acompaña la vida en el Valle del Mezquital. De esta planta se obtiene el aguamiel, con el que se prepara el pulque, y la fibra de ixtle, que se utiliza para elaborar artesanías y tejidos.",
                    R.drawable.cerro_sendero_maguey
            );
        });

        // TEMA: BORDADOS
        view.findViewById(R.id.cardTemaBordados).setOnClickListener(v -> {
            animarToque(v);

            mostrarDetalle(
                    "Bordados hñähñu",
                    "Arte e identidad",
                    "Los bordados hñähñu son una expresión artesanal realizada a mano. Sus diseños incluyen aves, flores, figuras geométricas y elementos de la naturaleza que representan parte de la identidad cultural de la región.",
                    R.drawable.cielo_atardecer_naranja
            );
        });

        // TEMA: GASTRONOMÍA
        view.findViewById(R.id.cardTemaGastronomia).setOnClickListener(v -> {
            animarToque(v);

            mostrarDetalle(
                    "Gastronomía",
                    "Sabores del Valle",
                    "La cocina de Ixmiquilpan refleja los ingredientes y conocimientos tradicionales de la región. Entre sus preparaciones destacan la barbacoa, los mixiotes, las gorditas de quelites, los escamoles y los gusanos de maguey.",
                    R.drawable.ixmiquilpan_tianguis_lonas
            );
        });

        // TEMA: SAN MIGUEL
        view.findViewById(R.id.cardTemaSanMiguel).setOnClickListener(v -> {
            animarToque(v);

            mostrarDetalle(
                    "San Miguel Arcángel",
                    "Patrimonio histórico",
                    "El templo y exconvento de San Miguel Arcángel es uno de los monumentos históricos más representativos de Ixmiquilpan. Su construcción data del siglo XVI y conserva murales de gran valor histórico y artístico.",
                    R.drawable.ixmiquilpan_templo_fachada
            );
        });

        // UBICACIÓN: EXPLORA IXMIQUILPAN
        view.findViewById(R.id.cardExploraIxmiquilpan).setOnClickListener(v -> {
            animarToque(v);

            mostrarDetalle(
                    "Ixmiquilpan",
                    "Corazón del Valle del Mezquital",
                    "Ixmiquilpan es un municipio del estado de Hidalgo y uno de los centros más importantes del Valle del Mezquital. Es hogar de comunidades hñähñu que conservan su lengua, sus artesanías y sus tradiciones, como El Dexthi, El Nith y Panales.",
                    R.drawable.ixmiquilpan_templo_fachada
            );
        });


        // ================= CULTURA AMPLIADA (fase 4) =================

        // EL ALBERTO
        animarEntrada(view.findViewById(R.id.cardComunidadAlberto), 980);
        view.findViewById(R.id.cardComunidadAlberto).setOnClickListener(v -> {
            animarToque(v);
            mostrarDetalle(
                    "El Alberto",
                    "Trabajo comunitario",
                    "El Alberto es una comunidad hñähñu de Ixmiquilpan, en el límite con Chilcuautla y a la orilla del río Tula. Ahí el hñähñu sigue vivo y el trabajo comunitario es muy fuerte.",
                    R.drawable.alberto_canon_rio_tula
            );
        });

        // EL DADHÓ Y EL BETÍ
        animarEntrada(view.findViewById(R.id.cardComunidadesHermanas), 1040);
        view.findViewById(R.id.cardComunidadesHermanas).setOnClickListener(v -> {
            animarToque(v);
            mostrarDetalle(
                    "El Dadhó y El Betí",
                    "Comunidades hermanas",
                    "El Alberto, El Dadhó y El Betí están una junto a la otra, a la orilla del río Tula, y en las tres se habla hñähñu. Hablar la misma lengua y ser vecinas les da una identidad compartida.",
                    R.drawable.comunidades_rio_tula
            );
        });

        // DÍA DE MUERTOS
        animarEntrada(view.findViewById(R.id.cardTradicionMuertos), 1100);
        view.findViewById(R.id.cardTradicionMuertos).setOnClickListener(v -> {
            animarToque(v);
            mostrarDetalle(
                    "Día de Muertos",
                    "La tradición que nos identifica",
                    "Es una de las tradiciones que más identifican a la región y se ha mantenido a pesar de los cambios. Es un tiempo para recordar a los seres queridos que ya se fueron.",
                    R.drawable.tradicion_dia_muertos
            );
        });

        // LA FAENA
        animarEntrada(view.findViewById(R.id.cardTradicionFaena), 1160);
        view.findViewById(R.id.cardTradicionFaena).setOnClickListener(v -> {
            animarToque(v);
            mostrarDetalle(
                    "La faena",
                    "Trabajo comunitario",
                    "La faena (también llamada faina) es trabajo comunitario sin pago, en beneficio de todo el pueblo: por ejemplo, limpiar el panteón o una carretera.",
                    R.drawable.tradicion_faena
            );
        });

        // FIESTA PATRONAL
        animarEntrada(view.findViewById(R.id.cardTradicionFiesta), 1220);
        view.findViewById(R.id.cardTradicionFiesta).setOnClickListener(v -> {
            animarToque(v);
            mostrarDetalle(
                    "Fiesta patronal",
                    "Fe y cooperación",
                    "Muchas tradiciones de la región se relacionan con las fiestas patronales, que se celebran en honor al santo de cada pueblo y se organizan entre todos.",
                    R.drawable.tradicion_fiesta_patronal
            );
        });

        // EL IXTLE
        animarEntrada(view.findViewById(R.id.cardTradicionIxtle), 1280);
        view.findViewById(R.id.cardTradicionIxtle).setOnClickListener(v -> {
            animarToque(v);
            mostrarDetalle(
                    "El ixtle",
                    "Fibra de maguey",
                    "El ixtle es la fibra que se obtiene de las pencas del maguey. Con ella se elaboran estropajos, ayates y otras artesanías.",
                    R.drawable.alberto_artesanias_ixtle
            );
        });

        // MUSEO HÑÄHÑU
        animarEntrada(view.findViewById(R.id.cardMuseoHnahnu), 1340);
        view.findViewById(R.id.cardMuseoHnahnu).setOnClickListener(v -> {
            animarToque(v);
            mostrarDetalle(
                    "Museo Hñähñu",
                    "Historia y vida cotidiana",
                    "En el centro de Ixmiquilpan está el Museo Regional de la Cultura Hñähñu, donde se conservan objetos de la vida cotidiana y de la historia de la región.",
                    R.drawable.museo_hnahnu
            );
        });

        // RELATO: EL COYOTE Y EL ZOPILOTE
        animarEntrada(view.findViewById(R.id.cardRelatoCoyote), 1400);
        view.findViewById(R.id.cardRelatoCoyote).setOnClickListener(v -> {
            animarToque(v);
            mostrarRelato();
        });

        // PIN: ABRIR EL MAPA DENTRO DE LA APP
        view.findViewById(R.id.btnMapaIxmiquilpan).setOnClickListener(v -> {
            animarToque(v);
            NavHostFragment.findNavController(this)
                    .navigate(R.id.mapaFragment);
        });
    }

    // ANIMACIÓN DE ENTRADA
    private void animarEntrada(View vista, long retraso) {
        if (vista == null) return;

        vista.setAlpha(0f);
        vista.setTranslationY(35f);

        vista.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(retraso)
                .setDuration(550)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    // ANIMACIÓN AL TOCAR UNA TARJETA
    private void animarToque(View vista) {
        if (vista == null) return;

        vista.animate()
                .scaleX(0.96f)
                .scaleY(0.96f)
                .setDuration(100)
                .withEndAction(() ->
                        vista.animate()
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(120)
                                .start()
                )
                .start();
    }

    // MOSTRAR DETALLE DE CADA COMUNIDAD O TEMA
    private void mostrarDetalle(
            String titulo,
            String categoria,
            String descripcion,
            @DrawableRes int foto
    ) {

        if (!isAdded()) return;

        Dialog dialog = new Dialog(requireContext());

        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_detalle_cultura);
        dialog.setCancelable(true);

        // REFERENCIAS DE LOS ELEMENTOS
        TextView txtTitulo = dialog.findViewById(R.id.txtTituloDetalleCultura);
        TextView txtCategoria = dialog.findViewById(R.id.txtCategoriaDetalleCultura);
        TextView txtDescripcion = dialog.findViewById(R.id.txtDescripcionDetalleCultura);

        ImageView imgFoto = dialog.findViewById(R.id.imgDetalleCultura);
        ImageView btnCerrar = dialog.findViewById(R.id.btnCerrarDetalleCultura);

        // COLOCAR INFORMACIÓN
        if (txtTitulo != null) txtTitulo.setText(TextosButi.texto(requireContext(), titulo));
        if (txtCategoria != null) txtCategoria.setText(TextosButi.texto(requireContext(), categoria));
        if (txtDescripcion != null) txtDescripcion.setText(TextosButi.texto(requireContext(), descripcion));
        if (imgFoto != null) imgFoto.setImageResource(foto);

        // CERRAR DETALLES
        if (btnCerrar != null) {
            btnCerrar.setOnClickListener(v -> dialog.dismiss());
        }

        // REFERENCIAS DE LOS BOTONES INFORMATIVOS
        TextView tagCultura = dialog.findViewById(R.id.tagCultura);
        TextView tagTradiciones = dialog.findViewById(R.id.tagTradiciones);
        TextView tagUbicacion = dialog.findViewById(R.id.tagUbicacion);

        // INFORMACIÓN DE CULTURA
        if (tagCultura != null) {
            tagCultura.setOnClickListener(v -> {
                animarToque(v);

                mostrarInfoFlotante(
                        getString(R.string.cul_cultura_de, TextosButi.texto(requireContext(), titulo)),
                        R.drawable.ic_tema_cultura_grande,
                        R.drawable.bg_tag_naranja,
                        TextosButi.texto(requireContext(), obtenerInformacion(titulo, "cultura"))
                );
            });
        }

        // INFORMACIÓN DE TRADICIONES
        if (tagTradiciones != null) {
            tagTradiciones.setOnClickListener(v -> {
                animarToque(v);

                mostrarInfoFlotante(
                        getString(R.string.cul_tradiciones_de, TextosButi.texto(requireContext(), titulo)),
                        R.drawable.ic_tema_tradiciones_grande,
                        R.drawable.bg_tag_verde,
                        TextosButi.texto(requireContext(), obtenerInformacion(titulo, "tradiciones"))
                );
            });
        }

        // INFORMACIÓN DE UBICACIÓN
        if (tagUbicacion != null) {
            tagUbicacion.setOnClickListener(v -> {
                animarToque(v);

                mostrarInfoFlotante(
                        getString(R.string.cul_ubicacion_de, TextosButi.texto(requireContext(), titulo)),
                        R.drawable.ic_tema_ubicacion_grande,
                        R.drawable.bg_tag_siena,
                        TextosButi.texto(requireContext(), obtenerInformacion(titulo, "ubicacion"))
                );
            });
        }

        // MOSTRAR VENTANA DE DETALLES
        dialog.show();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(
                    new ColorDrawable(Color.TRANSPARENT)
            );

            dialog.getWindow().setDimAmount(0.55f);

            dialog.getWindow().setLayout(
                    PantallaButi.anchoDialogo(requireContext()),
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
        }
    }

    // INFORMACIÓN DIFERENTE SEGÚN LA COMUNIDAD O EL TEMA
    private String obtenerInformacion(String titulo, String tipo) {

        switch (titulo) {

            case "El Dexthi":

                switch (tipo) {
                    case "cultura":
                        return "El Dexthi San Juanico conserva una tradición artesanal relacionada con el aprovechamiento del maguey y la elaboración de productos de ixtle. Estas actividades forman parte de los conocimientos tradicionales de sus habitantes.";

                    case "tradiciones":
                        return "El trabajo del ixtle se transmite mediante la práctica artesanal. Con esta fibra se elaboran ayates, bolsas, monederos y otros accesorios. Su elaboración requiere paciencia y trabajo manual.";

                    case "ubicacion":
                        return "El Dexthi San Juanico pertenece al municipio de Ixmiquilpan, Hidalgo, en la región del Valle del Mezquital.";
                }
                break;

            case "El Nith":

                switch (tipo) {
                    case "cultura":
                        return "El Nith es reconocido por su trabajo artesanal con madera de enebro y concha de abulón. Esta actividad representa una expresión importante de la creatividad y los conocimientos de sus artesanos.";

                    case "tradiciones":
                        return "Los artesanos trabajan la madera mediante técnicas de tallado e incrustación de concha. Elaboran piezas decorativas, miniaturas, accesorios y otros objetos artesanales.";

                    case "ubicacion":
                        return "El Nith se localiza en el municipio de Ixmiquilpan, Hidalgo, dentro de la región del Valle del Mezquital.";
                }
                break;

            case "Panales":

                switch (tipo) {
                    case "cultura":
                        return "Panales es una comunidad de Ixmiquilpan donde la organización comunitaria y las celebraciones religiosas forman parte importante de su identidad.";

                    case "tradiciones":
                        return "La comunidad celebra su fiesta patronal en honor a San Miguel Arcángel durante septiembre. En 2024, sus habitantes decidieron no utilizar pirotecnia y destinar esos recursos a la restauración de su templo.";

                    case "ubicacion":
                        return "Panales pertenece al municipio de Ixmiquilpan, Hidalgo, en la región del Valle del Mezquital.";
                }
                break;

            case "El maguey":

                switch (tipo) {
                    case "cultura":
                        return "El maguey es una planta representativa del Valle del Mezquital. Durante generaciones ha sido aprovechado por las comunidades como parte de sus actividades y conocimientos tradicionales.";

                    case "tradiciones":
                        return "De esta planta se obtiene el aguamiel para elaborar pulque. También se aprovecha su fibra, conocida como ixtle, que se utiliza para crear tejidos, ayates y artesanías.";

                    case "ubicacion":
                        return "El maguey forma parte del paisaje del Valle del Mezquital, una región del estado de Hidalgo donde sus habitantes aprovechan sus recursos naturales.";
                }
                break;

            case "Bordados hñähñu":

                switch (tipo) {
                    case "cultura":
                        return "Los bordados hñähñu son una expresión artística de las comunidades del Valle del Mezquital. Sus figuras representan elementos de la naturaleza y expresiones de la identidad cultural.";

                    case "tradiciones":
                        return "Mediante técnicas de bordado como el hilván se crean figuras de aves, flores, caminos y formas geométricas. Los diseños conservan conocimientos que se transmiten entre generaciones.";

                    case "ubicacion":
                        return "Esta tradición artesanal está presente en las comunidades hñähñu del Valle del Mezquital, especialmente en Ixmiquilpan y otras localidades de Hidalgo.";
                }
                break;

            case "Gastronomía":

                switch (tipo) {
                    case "cultura":
                        return "La gastronomía de Ixmiquilpan refleja la relación de sus habitantes con la tierra, los cultivos y los ingredientes naturales de la región.";

                    case "tradiciones":
                        return "Entre los alimentos tradicionales destacan las gorditas de quelites, los escamoles, los chinicuiles, los xamues, los gualumbos y la barbacoa. Estos ingredientes forman parte de la cocina regional.";

                    case "ubicacion":
                        return "Estos sabores forman parte de la gastronomía de Ixmiquilpan y de otras comunidades del Valle del Mezquital, en el estado de Hidalgo.";
                }
                break;

            case "San Miguel Arcángel":

                switch (tipo) {
                    case "cultura":
                        return "El templo y exconvento de San Miguel Arcángel es uno de los monumentos históricos más representativos de Ixmiquilpan. Su arquitectura y sus murales forman parte del patrimonio cultural de la región.";

                    case "tradiciones":
                        return "Las celebraciones religiosas en honor a San Miguel Arcángel forman parte de las tradiciones de la comunidad. Estas fiestas reúnen actividades religiosas y de convivencia comunitaria.";

                    case "ubicacion":
                        return "El templo de San Miguel Arcángel se encuentra en el centro de Ixmiquilpan, Hidalgo, dentro de la región del Valle del Mezquital.";
                }
                break;

            case "Ixmiquilpan":

                switch (tipo) {
                    case "cultura":
                        return "Ixmiquilpan es uno de los principales centros de la cultura hñähñu. En sus comunidades se conservan la lengua, la artesanía de ixtle, los bordados y el trabajo en madera con concha de abulón.";

                    case "tradiciones":
                        return "Entre sus tradiciones destacan las fiestas en honor a San Miguel Arcángel, el tianguis, la gastronomía regional como la barbacoa y el pulque, y los oficios artesanales que se transmiten de generación en generación.";

                    case "ubicacion":
                        return "Ixmiquilpan se encuentra en el estado de Hidalgo, en la región del Valle del Mezquital. Desde aquí se llega a comunidades como El Dexthi, El Nith y Panales.";
                }
                break;

            case "El Alberto":

                switch (tipo) {
                    case "cultura":
                        return "En El Alberto se combinan el turismo acuático, el ecológico y el cultural. En este último están las artesanías de fibra de maguey y productos del campo como la granada y la nuez. Así la comunidad se da a conocer y, de paso, ayuda a difundir su lengua y su cultura.";

                    case "tradiciones":
                        return "La comunidad se organiza por usos y costumbres. Con el trabajo comunitario se da mantenimiento, se restaura y se cuida el territorio. En El Alberto conviven varias religiones, pero el trabajo en equipo une a todos.";

                    case "ubicacion":
                        return "Se encuentra en el municipio de Ixmiquilpan, Hidalgo, en el límite con Chilcuautla, a la orilla del río Tula. Ahí está el parque ecoturístico de la comunidad, con su cañón y su puente colgante.";
                }
                break;

            case "El Dadhó y El Betí":

                switch (tipo) {
                    case "cultura":
                        return "El Dadhó colinda con El Alberto, aunque pertenece al municipio de Chilcuautla. Entre ambas comunidades la lengua sigue viva y se sienten comunidades hermanadas por el hñähñu.";

                    case "tradiciones":
                        return "En El Betí también es muy fuerte el trabajo en equipo, la faena. Además destaca la artesanía de ixtle: de la fibra del maguey se hacen estropajos y ayates. Gracias al agua, ahí se han desarrollado pequeños proyectos de turismo.";

                    case "ubicacion":
                        return "Las tres comunidades, El Alberto, El Dadhó y El Betí, están seguidas a la orilla del río Tula, entre Ixmiquilpan y Chilcuautla, en el Valle del Mezquital.";
                }
                break;

            case "Día de Muertos":

                switch (tipo) {
                    case "cultura":
                        return "Las familias preparan tamales, atole y calabaza, y ponen ofrendas con flores, pan, velas y la comida que le gustaba a quien se recuerda. Cada familia arma su ofrenda a su manera.";

                    case "tradiciones":
                        return "Con flores de cempasúchil se adornan los panteones y las ofrendas. Es una ocasión para reunirse en familia, recordar y compartir.";

                    case "ubicacion":
                        return "Se celebra en las comunidades hñähñu de Ixmiquilpan y de todo el Valle del Mezquital, a finales de octubre y principios de noviembre.";
                }
                break;

            case "La faena":

                switch (tipo) {
                    case "cultura":
                        return "Es una norma que establece cada comunidad y que las autoridades locales toman en cuenta. Al terminar el trabajo, muchas veces se hace un convivio.";

                    case "tradiciones":
                        return "En la faena trabajan juntos niños, mujeres y hombres. Por eso también es una oportunidad para escuchar y practicar el hñähñu.";

                    case "ubicacion":
                        return "Se practica en muchas comunidades del Valle del Mezquital, como El Alberto y El Betí.";
                }
                break;

            case "Fiesta patronal":

                switch (tipo) {
                    case "cultura":
                        return "Para organizar la fiesta se trabaja en equipo: hay trabajo comunitario y cooperación económica de las familias, motivados por la fe.";

                    case "tradiciones":
                        return "Destacan la concentración de los santos y la procesión, una costumbre que une a la gente. Las bodas también suelen organizarse con la cooperación de la familia y de la comunidad.";

                    case "ubicacion":
                        return "Cada comunidad celebra a su santo patrón en su propia fecha. En Ixmiquilpan, la fiesta de San Miguel Arcángel es a finales de septiembre.";
                }
                break;

            case "El ixtle":

                switch (tipo) {
                    case "cultura":
                        return "Trabajar el ixtle requiere paciencia y mucho trabajo manual: se obtiene la fibra de la penca del maguey y después se tuerce y se teje.";

                    case "tradiciones":
                        return "Es un conocimiento que se transmite en las familias. En comunidades como El Betí y El Alberto, las artesanías de fibra de maguey son parte importante de su trabajo.";

                    case "ubicacion":
                        return "Se elabora en comunidades del Valle del Mezquital, como El Betí y El Alberto, a la orilla del río Tula.";
                }
                break;

            case "Museo Hñähñu":

                switch (tipo) {
                    case "cultura":
                        return "El museo muestra piezas relacionadas con la tradición oral, la vestimenta, los telares, los utensilios y las artes populares de la región.";

                    case "tradiciones":
                        return "Visitarlo ayuda a conocer la historia de la región, pero la cultura hñähñu también vive en las comunidades: en la lengua que se habla en casa, en la faena, en la comida y en las fiestas.";

                    case "ubicacion":
                        return "Se encuentra en el centro de Ixmiquilpan, Hidalgo, en el Valle del Mezquital.";
                }
                break;
        }

        return "Esta expresión forma parte de la riqueza cultural de Ixmiquilpan y del Valle del Mezquital, Hidalgo.";
    }

    // MOSTRAR VENTANA FLOTANTE DE INFORMACIÓN
    private void mostrarInfoFlotante(
            String titulo,
            @DrawableRes int icono,
            @DrawableRes int fondoIcono,
            String descripcion
    ) {

        if (!isAdded()) return;

        Dialog ventana = new Dialog(requireContext());

        ventana.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ventana.setContentView(R.layout.dialog_info_cultura);
        ventana.setCancelable(true);

        // REFERENCIAS DE LOS ELEMENTOS
        TextView txtTitulo = ventana.findViewById(R.id.txtTituloInfo);
        TextView txtIcono = ventana.findViewById(R.id.txtIconoInfo);
        TextView txtDescripcion = ventana.findViewById(R.id.txtDescripcionInfo);

        Button btnCerrar = ventana.findViewById(R.id.btnCerrarInfo);

        // COLOCAR INFORMACIÓN
        if (txtTitulo != null) txtTitulo.setText(titulo);
        // Icono real (en lugar de símbolos de texto) sobre el color de la etiqueta.
        if (txtIcono != null) {
            txtIcono.setText("");
            txtIcono.setBackgroundResource(fondoIcono);
            txtIcono.setCompoundDrawablesRelativeWithIntrinsicBounds(0, icono, 0, 0);
        }
        if (txtDescripcion != null) txtDescripcion.setText(descripcion);

        // CERRAR VENTANA
        if (btnCerrar != null) {
            btnCerrar.setOnClickListener(v -> ventana.dismiss());
        }

        // MOSTRAR VENTANA
        ventana.show();

        if (ventana.getWindow() != null) {

            ventana.getWindow().setBackgroundDrawable(
                    new ColorDrawable(Color.TRANSPARENT)
            );

            ventana.getWindow().setDimAmount(0.55f);

            int ancho = PantallaButi.anchoDialogo(requireContext(), 0.88f);

            ventana.getWindow().setLayout(
                    ancho,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
        }
    }

    // =========================================================
    // RELATO DE TRADICIÓN ORAL: EL COYOTE Y EL ZOPILOTE
    // =========================================================

    private static final String[] TEXTOS_RELATO = {
            "Hace mucho tiempo, en una época de sequía, el coyote y el zopilote eran compadres. No llovía y los dos tenían mucha hambre.\n\nUn día, el zopilote le propuso al coyote un plan: robarle un borrego a un pastor y comérselo juntos.",
            "—Sígueme y no me pierdas de vista —le dijo el zopilote, y levantó el vuelo.\n\nEl coyote corrió detrás de él, mirando siempre hacia el cielo para no perderlo… y no se dio cuenta de que el zopilote lo iba guiando hacia un despeñadero.",
            "Por no quitarle la vista de encima, el coyote cayó por el precipicio. Entonces el zopilote bajó para comérselo.\n\n—¡Pero si somos compadres! —le reclamó el coyote.\n\n—El hambre es el hambre, compadre —le respondió el zopilote.",
            "Como muchos relatos hñähñu, esta historia tiene varios mensajes, y cada quien puede encontrar el suyo.\n\n¿Tú qué crees que nos enseña? ¿En quién confiaba el coyote y por qué no vio el peligro?\n\nPlatícalo con tu familia: tal vez ellos conozcan otras historias de animales que se cuentan en tu comunidad."
    };

    private static final String[] TITULOS_RELATO = {
            "El coyote y el zopilote",
            "Sígueme sin perderme de vista",
            "El hambre es el hambre",
            "¿Qué nos enseña?"
    };

    private static final String[] IMAGENES_RELATO = {
            "cuento_coyote_zopilote_1",
            "cuento_coyote_zopilote_2",
            "cuento_coyote_zopilote_3",
            "cuento_coyote_zopilote_1"
    };

    private void mostrarRelato() {

        if (!isAdded()) return;

        Dialog dialog = new Dialog(requireContext());
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_relato_cultura);
        dialog.setCancelable(true);

        ImageView img = dialog.findViewById(R.id.imgRelato);
        TextView txtPaso = dialog.findViewById(R.id.txtPasoRelato);
        TextView txtTitulo = dialog.findViewById(R.id.txtTituloRelato);
        TextView txtTexto = dialog.findViewById(R.id.txtTextoRelato);
        LinearLayout puntos = dialog.findViewById(R.id.contenedorPuntosRelato);
        MaterialButton btnAnterior = dialog.findViewById(R.id.btnAnteriorRelato);
        MaterialButton btnSiguiente = dialog.findViewById(R.id.btnSiguienteRelato);

        dialog.findViewById(R.id.btnCerrarRelato).setOnClickListener(v -> dialog.dismiss());

        final int[] paso = {0};
        final int total = TEXTOS_RELATO.length;

        Runnable pintar = new Runnable() {
            @Override
            public void run() {
                int i = paso[0];

                int recurso = getResources().getIdentifier(
                        IMAGENES_RELATO[i], "drawable", requireContext().getPackageName());
                if (recurso != 0) img.setImageResource(recurso);

                txtPaso.setText(i < total - 1 ? (i + 1) + " / " + (total - 1) : getString(R.string.t_para_pensar));
                txtTitulo.setText(TextosButi.texto(requireContext(), TITULOS_RELATO[i]));
                txtTexto.setText(TextosButi.texto(requireContext(), TEXTOS_RELATO[i]));

                btnAnterior.setVisibility(i == 0 ? View.INVISIBLE : View.VISIBLE);
                btnSiguiente.setText(i == total - 1 ? getString(R.string.t_terminar) : getString(R.string.t_siguiente));

                // Puntos de avance
                puntos.removeAllViews();
                int tam = (int) (8 * getResources().getDisplayMetrics().density);
                for (int k = 0; k < total; k++) {
                    View punto = new View(requireContext());
                    punto.setBackgroundResource(R.drawable.bg_practicar_etiqueta);
                    punto.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(
                            requireContext(), k == i ? R.color.buti_resalte : R.color.buti_borde)));
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(k == i ? tam * 3 : tam, tam);
                    lp.setMargins(tam / 2, 0, tam / 2, 0);
                    puntos.addView(punto, lp);
                }

                // Pequeña animación al cambiar de paso
                img.setAlpha(0f);
                img.animate().alpha(1f).setDuration(300).start();
                txtTexto.setAlpha(0f);
                txtTexto.animate().alpha(1f).setDuration(350).start();
            }
        };

        btnAnterior.setOnClickListener(v -> {
            if (paso[0] > 0) {
                paso[0]--;
                pintar.run();
            }
        });

        btnSiguiente.setOnClickListener(v -> {
            if (paso[0] < total - 1) {
                paso[0]++;
                pintar.run();
            } else {
                dialog.dismiss();
            }
        });

        pintar.run();
        dialog.show();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setDimAmount(0.55f);
            int ancho = PantallaButi.anchoDialogo(requireContext(), 0.92f);
            dialog.getWindow().setLayout(ancho, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }
}