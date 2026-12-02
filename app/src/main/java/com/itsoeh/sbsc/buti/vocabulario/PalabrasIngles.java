package com.itsoeh.sbsc.buti.vocabulario;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import java.text.Normalizer;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Significado de las palabras en inglés · B'ÜTI
 *
 * El vocabulario de Firebase tiene {español, hñähñu}. Cuando la app está en
 * inglés, el SIGNIFICADO se muestra en inglés (hñähñu nunca se traduce).
 *
 * Por dentro, audios, imágenes y Firebase siguen usando el español:
 * aEspanol() regresa la palabra original para buscarla.
 * Las palabras nuevas del Admin traen su inglés en Firebase y se agregan
 * con registrar(). Si no lo traen, se muestran en español.
 */
public final class PalabrasIngles {

    private PalabrasIngles() {
    }

    private static final Map<String, String> AL_INGLES = new HashMap<>();
    private static final Map<String, String> AL_ESPANOL = new HashMap<>();

    private static void p(String espanol, String ingles) {
        AL_INGLES.put(comparable(espanol), ingles);
        AL_ESPANOL.put(comparable(ingles), espanol);
    }

    static {
        p("A noche", "Last night");
        p("Agua", "Water");
        p("Aguacate", "Avocado");
        p("Águila", "Eagle");
        p("Alacrán", "Scorpion");
        p("Amarillo", "Yellow");
        p("Anteayer", "The day before yesterday");
        p("Araña", "Spider");
        p("Ardilla", "Squirrel");
        p("Arena", "Sand");
        p("Armadillo", "Armadillo");
        p("Atole", "Atole (corn drink)");
        p("Avispa", "Wasp");
        p("Ayate", "Ayate (maguey cloth)");
        p("Ayer", "Yesterday");
        p("Ayúdame", "Help me");
        p("Azul", "Blue");
        p("Balneario", "Water park");
        p("Barbacoa", "Barbacoa");
        p("Barranca", "Ravine");
        p("Bienvenidos, as", "Welcome");
        p("Biznaga", "Barrel cactus");
        p("Blanco", "White");
        p("Boca", "Mouth");
        p("Borrego, oveja", "Sheep");
        p("Brazo", "Arm");
        p("Buenas tardes", "Good afternoon");
        p("Buenos días", "Good morning");
        p("Búho", "Owl");
        p("Burro", "Donkey");
        p("Cabello", "Hair");
        p("Cabeza", "Head");
        p("Calabaza", "Squash");
        p("Caldo", "Broth");
        p("Camino", "Path");
        p("Canasta", "Basket");
        p("Cara", "Face");
        p("Cárcel", "Jail");
        p("Carretera", "Road");
        p("Casa", "House");
        p("Cerro", "Hill");
        p("Cerveza", "Beer");
        p("Chayote", "Chayote");
        p("Chicle", "Chewing gum");
        p("Chiquiuite", "Tortilla basket (chiquihuite)");
        p("Chivo, cabra", "Goat");
        p("Cobija", "Blanket");
        p("Codo", "Elbow");
        p("Comal", "Griddle (comal)");
        p("Comida", "Meal");
        p("¿Cómo estás?", "How are you?");
        p("¿Cómo te llamas?", "What's your name?");
        p("Conejo", "Rabbit");
        p("Corazón", "Heart");
        p("Corre camino", "Roadrunner");
        p("Coyote", "Coyote");
        p("¿Cuántos años tienes?", "How old are you?");
        p("Cuchara", "Spoon");
        p("Cuchillo", "Knife");
        p("¿De dónde eres?", "Where are you from?");
        p("Dedo (mano)", "Finger");
        p("Dedo (pie)", "Toe");
        p("Delegación", "Community office");
        p("Diente", "Tooth");
        p("Dímelo otra vez", "Say it again");
        p("Dinero", "Money");
        p("¿Dónde estás? ¿Dónde andas?", "Where are you?");
        p("Dormitorio, recamara", "Bedroom");
        p("Elote", "Corn on the cob");
        p("En la mañana", "In the morning");
        p("Escuela", "School");
        p("Espalda", "Back");
        p("Espérame", "Wait for me");
        p("Estómago", "Stomach");
        p("Estoy triste, estoy preocupado", "I'm sad, I'm worried");
        p("Estrella", "Star");
        p("Flor", "Flower");
        p("Flor de maguey", "Maguey flower");
        p("Frijol", "Bean");
        p("Fuego", "Fire");
        p("Gallina", "Hen");
        p("Garambullo", "Garambullo (cactus fruit)");
        p("Gato", "Cat");
        p("Gluteo, nalga", "Buttocks");
        p("Gracias", "Thank you");
        p("Gris", "Gray");
        p("Guajolota", "Turkey hen");
        p("Guajolote", "Turkey");
        p("Guilos", "Mourning doves");
        p("Haba", "Fava bean");
        p("¿Hablas hñähñu?", "Do you speak Hñähñu?");
        p("Hace año", "Last year");
        p("Hasta luego, hasta pronto", "See you later");
        p("Hasta mañana", "Until tomorrow");
        p("Hoja", "Leaf");
        p("Hoy, ahora", "Today, now");
        p("Huitlacoche", "Corn smut (huitlacoche)");
        p("Huizache", "Huizache (acacia)");
        p("Iglesia", "Church");
        p("Jitomate", "Tomato");
        p("Lechuza", "Barn owl");
        p("Llave (puerta)", "Key (door)");
        p("Lluvia", "Rain");
        p("Luna", "Moon");
        p("Maguey", "Maguey");
        p("Maíz", "Corn");
        p("Mañana", "Tomorrow");
        p("Mañana por la mañana", "Tomorrow morning");
        p("Mañana por la noche", "Tomorrow night");
        p("Mañana temprano", "Early tomorrow");
        p("Manantial", "Spring (water)");
        p("Mano", "Hand");
        p("¿Me da permiso pasar?", "May I come in?");
        p("Me llamo", "My name is");
        p("Mecapal", "Tumpline (mecapal)");
        p("Mercado", "Market");
        p("Mesa", "Table");
        p("Metate", "Grinding stone (metate)");
        p("Mezquite", "Mesquite");
        p("Molcajete", "Stone mortar (molcajete)");
        p("Mundo", "World");
        p("Nariz", "Nose");
        p("Negro", "Black");
        p("No", "No");
        p("No sé", "I don't know");
        p("Nopal", "Nopal cactus");
        p("Nos vemos mañana", "See you tomorrow");
        p("Nube", "Cloud");
        p("Oído", "Ear");
        p("Ojos", "Eyes");
        p("Olla", "Pot");
        p("Órgano, cactus", "Organ cactus");
        p("Pan", "Bread");
        p("Pasado mañana", "The day after tomorrow");
        p("Pecho", "Chest");
        p("Peña", "Crag");
        p("Perro", "Dog");
        p("Petate", "Woven mat (petate)");
        p("Pie", "Foot");
        p("Piedra", "Stone");
        p("Pierna", "Leg");
        p("Plato", "Plate");
        p("Pollo", "Chicken");
        p("Pueblo, ciudad", "Town, city");
        p("Puente", "Bridge");
        p("Puerco", "Pig");
        p("Puerta", "Door");
        p("Quelite", "Wild greens (quelite)");
        p("Quiero una ayuda", "I need some help");
        p("Raíz", "Root");
        p("Ratón", "Mouse");
        p("Rebozo", "Shawl (rebozo)");
        p("Río", "River");
        p("Roca", "Rock");
        p("Rodilla", "Knee");
        p("Rojo", "Red");
        p("Semilla", "Seed");
        p("Servilleta (de tortillas)", "Tortilla cloth");
        p("Silla", "Chair");
        p("Sol", "Sun");
        p("Tamal", "Tamale");
        p("Tejón", "Badger");
        p("Tengo frío", "I'm cold");
        p("Tengo sed", "I'm thirsty");
        p("Tepetate", "Tepetate (hard soil)");
        p("Tequila", "Tequila");
        p("Tierra", "Earth");
        p("Tlacuache", "Opossum");
        p("Tortilla", "Tortilla");
        p("Tuna", "Prickly pear");
        p("Ve a comer", "Go eat");
        p("Ve a dormir", "Go to sleep");
        p("Ven a comer", "Come eat");
        p("Ven a tomar agua", "Come drink water");
        p("Verde", "Green");
        p("Víbora, culebra", "Snake");
        p("Viento", "Wind");
        p("Xoconostle", "Sour prickly pear (xoconostle)");
        p("Zopilote", "Vulture");
        p("Zorro", "Fox");
    }

    /** true si la app está en inglés (lo eligió en Configuración). */
    public static boolean enIngles() {
        LocaleListCompat lista = AppCompatDelegate.getApplicationLocales();
        return !lista.isEmpty() && lista.get(0) != null && "en".equals(lista.get(0).getLanguage());
    }

    /**
     * Agrega (o corrige) la traducción de una palabra que viene de Firebase,
     * escrita por el Admin. Así las palabras nuevas también salen en inglés
     * en Vocabulario, Lecciones, Práctica y juegos.
     */
    public static synchronized void registrar(@Nullable String espanol, @Nullable String ingles) {
        if (espanol == null || ingles == null) return;
        String es = espanol.trim();
        String en = ingles.trim();
        if (es.isEmpty() || en.isEmpty()) return;
        AL_INGLES.put(comparable(es), en);
        AL_ESPANOL.put(comparable(en), es);
    }

    /**
     * Traducción del diccionario sin importar el idioma de la app
     * (la usa el Admin para guardar el inglés en Firebase). null si no está.
     */
    @Nullable
    public static synchronized String sugerir(@Nullable String espanol) {
        if (espanol == null) return null;
        return AL_INGLES.get(comparable(espanol));
    }

    /** "Perro" → "Dog" si la app está en inglés; si no, se queda igual. */
    public static String traducir(@Nullable String espanol) {
        if (espanol == null) return "";
        if (!enIngles()) return espanol;
        String ingles = AL_INGLES.get(comparable(espanol));
        return ingles != null ? ingles : espanol;
    }

    /** "Dog" → "Perro" (para buscar audio, imagen o la palabra en Firebase). */
    public static String aEspanol(@Nullable String texto) {
        if (texto == null) return null;
        String espanol = AL_ESPANOL.get(comparable(texto));
        return espanol != null ? espanol : texto;
    }

    private static String comparable(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", " ")
                .trim();
    }
}