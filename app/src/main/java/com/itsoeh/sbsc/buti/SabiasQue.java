package com.itsoeh.sbsc.buti;

import java.util.Calendar;

/**
 * «¿Sabías que?»: un dato distinto cada día sobre el hñähñu
 * y el Valle del Mezquital. El mismo día muestra el mismo dato.
 */
public final class SabiasQue {

    private SabiasQue() {
    }

    private static final String[] DATOS = {
            "El hñähñu es la variante del otomí que se habla en el Valle del Mezquital, en Hidalgo.",
            "El otomí es una lengua tonal: el tono con que se dice una palabra puede cambiar su significado.",
            "Además de Hidalgo, el otomí se habla en Querétaro, el Estado de México, Veracruz, Puebla y Guanajuato.",
            "El Valle del Mezquital debe su nombre al mezquite, un árbol que crece en la región.",
            "Del maguey se obtiene el aguamiel, con el que se prepara el pulque, y el ixtle, una fibra para tejer.",
            "En El Nith se elaboran artesanías de madera con incrustaciones de concha de abulón.",
            "Los bordados hñähñu muestran aves, flores y figuras geométricas hechas a mano.",
            "El alfabeto hñähñu usa vocales como ä, ë y ö, que no existen en el español.",
            "En el exconvento de San Miguel Arcángel, en Ixmiquilpan, hay pinturas murales del siglo XVI.",
            "Los xamúes, unos insectos que viven en el mezquite, forman parte de la gastronomía del Valle.",
            "Los escamoles y los chinicuiles (gusanos rojos del maguey) son alimentos tradicionales de la región.",
            "El 21 de febrero es el Día Internacional de la Lengua Materna.",
            "Cada palabra que aprendes en hñähñu ayuda a que la lengua siga viva.",
            "Practicar un poco todos los días ayuda más que estudiar mucho una sola vez. ¡Por eso existe tu racha!",
            "El otomí pertenece a la familia de lenguas otomangues, una de las familias de lenguas más grandes de Mesoamérica.",
            "Si escuchas el audio de cada palabra y la repites en voz alta, la recordarás mejor."
    };

    /** El dato de hoy. */
    public static String deHoy() {
        int dia = Calendar.getInstance().get(Calendar.DAY_OF_YEAR);
        return DATOS[dia % DATOS.length];
    }

    /** Otro dato distinto al que se está mostrando (al tocar la tarjeta). */
    public static String siguiente(String actual) {
        for (int i = 0; i < DATOS.length; i++) {
            if (DATOS[i].equals(actual)) return DATOS[(i + 1) % DATOS.length];
        }
        return deHoy();
    }
}
