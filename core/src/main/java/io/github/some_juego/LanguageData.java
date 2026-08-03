package io.github.some_juego;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.Array;

/**
 * LanguageData — Datos de los 5 mundos del Embajador del Mundo.
 *
 * Cada mundo tiene:
 *   - Metadatos (id, nombre, idioma, color de tema)
 *   - Vocabulario (palabra → traducción + ejemplo)
 *   - Diálogos NPC con opciones múltiples (duelos de idioma)
 */
public class LanguageData {

    // ═══════════════════════════════════════════════════════════════════════
    // ENUM: MUNDOS
    // ═══════════════════════════════════════════════════════════════════════

    public enum World {
        // NOTA: "andean" usa "es-PE" como aproximación — los motores TTS de Android
        // no traen voces en quechua/aymara. La pronunciación del español peruano es
        // la más cercana disponible, aunque no es exacta para sonidos como p'unchay/q'ero.
        ANDEAN (0, "andean",  "Reino Andino",      "Quechua/Aymara", "es-PE",
                new Color(0.55f, 0.35f, 0.08f, 1f), new Color(0.85f, 0.65f, 0.20f, 1f)),
        BRITISH(1, "british", "Isla Britanica",    "English",        "en-GB",
                new Color(0.08f, 0.12f, 0.48f, 1f), new Color(0.85f, 0.20f, 0.20f, 1f)),
        AMAZON (2, "amazon",  "Selva Amazonica",   "Portugues",      "pt-BR",
                new Color(0.07f, 0.38f, 0.10f, 1f), new Color(0.20f, 0.85f, 0.30f, 1f)),
        PARIS  (3, "paris",   "Ciudad de la Luz",  "Francais",       "fr-FR",
                new Color(0.35f, 0.08f, 0.42f, 1f), new Color(0.90f, 0.55f, 0.90f, 1f)),
        NINJA  (4, "ninja",   "Mundo Ninja",       "Japones basico", "ja-JP",
                new Color(0.42f, 0.06f, 0.06f, 1f), new Color(0.95f, 0.75f, 0.75f, 1f));

        /** Índice ordinal (0-4) para arrays en PlayerData. */
        public final int index;
        /** ID corto para SaveManager. */
        public final String id;
        /** Nombre mostrado en pantalla. */
        public final String displayName;
        /** Idioma del mundo. */
        public final String language;
        /** Código BCP-47 para el motor de texto-a-voz (ver TtsService). */
        public final String ttsLanguageTag;
        /** Color de fondo principal del mundo. */
        public final Color bgColor;
        /** Color de acento del mundo. */
        public final Color accentColor;

        World(int index, String id, String displayName, String language, String ttsLanguageTag,
              Color bgColor, Color accentColor) {
            this.index          = index;
            this.id             = id;
            this.displayName    = displayName;
            this.language       = language;
            this.ttsLanguageTag = ttsLanguageTag;
            this.bgColor        = bgColor;
            this.accentColor    = accentColor;
        }

        public static World byId(String id) {
            for (World w : values()) if (w.id.equals(id)) return w;
            return BRITISH;
        }
    }

    // ═══════════════════════════════════════════════════════════════════════
    // MODELO: TARJETA DE VOCABULARIO
    // ═══════════════════════════════════════════════════════════════════════

    public static class VocabCard {
        public enum Rarity { COMMON, RARE, LEGENDARY }

        public final String word;
        public final String translation;
        public final String example;

        public VocabCard(String word, String translation, String example) {
            this.word        = word;
            this.translation = translation;
            this.example     = example;
        }
    }


    /** Rareza de una carta según su índice (alineado a los 4 niveles de 15 palabras). */
    public static VocabCard.Rarity getCardRarity(int wordIndex) {
        if (wordIndex >= 30) return VocabCard.Rarity.LEGENDARY; // Nivel 3-4 (palabras 31-60)
        if (wordIndex >= 15)  return VocabCard.Rarity.RARE;      // Nivel 2 (palabras 16-30)
        return VocabCard.Rarity.COMMON;                          // Nivel 1 (palabras 1-15)
    }

    // ═══════════════════════════════════════════════════════════════════════
    // MAPA DE ISLAS — NIVELES INTERNOS Y DIFICULTAD (Embajador del Mundo)
    // ═══════════════════════════════════════════════════════════════════════

    /** Niveles internos por isla y palabras de vocabulario por nivel. */
    public static final int LEVELS_PER_ISLAND = 4;
    public static final int WORDS_PER_LEVEL   = 15;

    /**
     * Subconjunto de 15 palabras de vocabulario para un nivel interno de la isla.
     * @param level 1-4 (coincide con los comentarios NIVEL 1..4 dentro de getVocab)
     */
    public static Array<VocabCard> getVocabLevel(World world, int level) {
        Array<VocabCard> full = getVocab(world);
        Array<VocabCard> slice = new Array<>();
        int from = (level - 1) * WORDS_PER_LEVEL;
        int to   = Math.min(full.size, from + WORDS_PER_LEVEL);
        for (int i = from; i < to; i++) slice.add(full.get(i));
        return slice;
    }

    /**
     * Fórmula de dificultad reutilizable entre los 5 idiomas.
     * dificultad = BASE + posición_en_cadena * ISLAND_STEP + nivel * LEVEL_STEP
     *
     * La posición en la cadena (0-4) es el orden de desbloqueo de islas (= World.index),
     * NO el idioma en sí — así el nivel 1 de cualquier isla usa vocabulario básico
     * (rareza COMMON, ver getCardRarity) y el nivel 10 de la última isla es el más difícil.
     */
    public static int getDifficulty(int islandPosition, int levelNumber) {
        final int BASE = 1, ISLAND_STEP = 5, LEVEL_STEP = 2;
        return BASE + islandPosition * ISLAND_STEP + levelNumber * LEVEL_STEP;
    }

    /** Imagen compuesta con las 6 islas flotantes, usada como fondo ambiental del mapa. */
    public static final String ISLAND_MAP_IMAGE = "images/vocab/reino_para nivel.png";

    /**
     * Ilustración de la isla de cada mundo ya recortada con fondo transparente
     * (assets/images/vocab/gema_*.png). Mapeo estético: NINJA=volcán,
     * BRITISH=cristal azul/púrpura, ANDEAN=glaciar, PARIS=cristal rosa,
     * AMAZON=pantano venenoso. gema_dorada (pirámide/desierto) queda reservada.
     */
    public static String getIslandImagePath(World world) {
        switch (world) {
            case NINJA:   return "images/vocab/gema_cafe.png";    // volcán
            case BRITISH: return "images/vocab/gema_purpura.png"; // cristal azul/púrpura
            case ANDEAN:  return "images/vocab/gema_celeste.png"; // glaciar
            case PARIS:   return "images/vocab/gema_rosa.png";    // cristal rosa/flores
            case AMAZON:  return "images/vocab/gema_violeta.png"; // pantano venenoso
            default:      return "images/vocab/gema_dorada.png";  // pirámide (reservada)
        }
    }

    // ═══════════════════════════════════════════════════════════════════════
    // MODELO: DIÁLOGO NPC
    // ═══════════════════════════════════════════════════════════════════════

    public static class NpcDialogue {
        public final String npcName;
        /** Lo que dice el NPC (en su idioma). */
        public final String npcMessage;
        /** Pista en español de lo que significa el mensaje. */
        public final String hint;
        public final String[] options;
        public final int correctIndex;
        public final String feedbackCorrect;
        public final String feedbackWrong;

        public NpcDialogue(String npcName, String npcMessage, String hint,
                           String[] options, int correctIndex,
                           String feedbackCorrect, String feedbackWrong) {
            this.npcName         = npcName;
            this.npcMessage      = npcMessage;
            this.hint            = hint;
            this.options         = options;
            this.correctIndex    = correctIndex;
            this.feedbackCorrect = feedbackCorrect;
            this.feedbackWrong   = feedbackWrong;
        }
    }

    // ═══════════════════════════════════════════════════════════════════════
    // VOCABULARIO POR MUNDO
    // ═══════════════════════════════════════════════════════════════════════

    public static Array<VocabCard> getVocab(World world) {
        Array<VocabCard> list = new Array<>();
        switch (world) {

            // ── QUECHUA/AYMARA ───────────────────────────────────────────
            case ANDEAN:
                // NIVEL 1 (palabras 1-15)
                list.add(new VocabCard("Allin p'unchay",  "Buen día",
                    "Allin p'unchay, mamá!"));
                list.add(new VocabCard("Pachamama",        "Madre Tierra",
                    "Respetamos a la Pachamama con ofrendas."));
                list.add(new VocabCard("Sunqu",            "Corazón",
                    "Mi sunqu late con fuerza."));
                list.add(new VocabCard("Wayna",            "Joven",
                    "El wayna sube la montaña."));
                list.add(new VocabCard("Llaqta",           "Pueblo / Ciudad",
                    "Mi llaqta está en los Andes."));
                list.add(new VocabCard("Wasi",             "Casa",
                    "Kaymi wasi — esta es mi casa."));
                list.add(new VocabCard("Yawar",            "Sangre / Vida",
                    "El yawar fluye por nuestra historia."));
                list.add(new VocabCard("Inti",             "Sol",
                    "Inti nos da luz y calor."));
                list.add(new VocabCard("Yaku",   "Agua",
                    "El yaku del rio Vilcanota es sagrado."));
                list.add(new VocabCard("Munay",  "Amor / Belleza",
                    "Munay pacha: mundo lleno de amor."));
                list.add(new VocabCard("Rumi",   "Piedra / Roca",
                    "Machu Picchu esta hecho de rumi."));
                list.add(new VocabCard("Qhari",   "Hombre / Valiente",
                    "El qhari sube la montana sin miedo."));
                list.add(new VocabCard("K'ancha", "Luz / Claridad",
                    "La k'ancha del inti ilumina el llaqta."));
                list.add(new VocabCard("Sami",    "Suerte / Bendicion",
                    "Sami para tu camino, viajero andino."));
                list.add(new VocabCard("Ch'aska", "Estrella / Venus",
                    "La ch'aska guia a los viajeros en la noche."));
                list.add(new VocabCard("Allqu",   "Perro / Fiel",
                    "El allqu es el companero fiel del pastor."));
                // NIVEL 2 (palabras 16-30)
                list.add(new VocabCard("Apacheta", "Montículo sagrado",
                    "Dejamos piedras en la apacheta como ofrenda andina."));
                list.add(new VocabCard("Kunka", "Garganta / Cuello",
                    "El kunka del chamán vibra en oración."));
                list.add(new VocabCard("Ama suwa", "No robes",
                    "Ama suwa es la primera ley andina sagrada."));
                list.add(new VocabCard("Ama llulla", "No mientas",
                    "Ama llulla: honra la verdad en todo tiempo."));
                list.add(new VocabCard("Ama qhilla", "No seas perezoso",
                    "Ama qhilla: trabaja con dedicación andina."));
                list.add(new VocabCard("Q'ero", "Vaso de madera",
                    "El q'ero de oro brinda en celebración andina."));
                list.add(new VocabCard("Tika", "Flor",
                    "Las tikas silvestres adornan la puna."));
                list.add(new VocabCard("Kunturniki", "Mi halcón",
                    "El kunturniki vuela alto sobre los Andes."));
                list.add(new VocabCard("Tawantinsuyu", "Los Cuatro Cuartos",
                    "Tawantinsuyu fue el imperio inca más grande."));
                list.add(new VocabCard("Quipu", "Cuerda de nudos",
                    "El quipu guardaba historias con nudos de lana."));
                list.add(new VocabCard("Kuntur", "Cóndor",
                    "El kuntur vuela sobre las montañas sagradas."));
                list.add(new VocabCard("Puma", "Puma / Fuerza",
                    "El puma representa la fuerza en la cosmovisión andina."));
                list.add(new VocabCard("Yachay", "Saber / Conocimiento",
                    "Yachay es la sabiduría que guía al pueblo andino."));
                list.add(new VocabCard("Kausay", "Vida",
                    "El kausay fluye en armonía con la Pachamama."));
                // NIVEL 3 (palabras 31-45)
                list.add(new VocabCard("Rimay", "Hablar",
                    "Rimay con respeto es la costumbre andina."));
                list.add(new VocabCard("Mikhuy", "Comer / Comida",
                    "Compartimos el mikhuy en la fiesta del pueblo."));
                list.add(new VocabCard("Puñuy", "Dormir",
                    "Bajo las estrellas, el puñuy es tranquilo."));
                list.add(new VocabCard("Ayllu", "Comunidad / Familia extendida",
                    "El ayllu trabaja unido en la cosecha."));
                list.add(new VocabCard("Chakra", "Terreno de cultivo",
                    "La chakra da papas y maíz cada año."));
                list.add(new VocabCard("Illa", "Amuleto de luz sagrada",
                    "La illa protege el hogar del pastor."));
                list.add(new VocabCard("Wiphala", "Bandera de los pueblos andinos",
                    "La wiphala representa la diversidad andina."));
                list.add(new VocabCard("Ch'unchu", "Habitante de la selva",
                    "El ch'unchu conoce los secretos de la selva."));
                list.add(new VocabCard("Sara", "Maíz",
                    "La sara madura bajo el sol de Inti."));
                list.add(new VocabCard("Papa", "Papa (alimento)",
                    "La papa es el alimento sagrado de los Andes."));
                list.add(new VocabCard("Kancha", "Corral / Patio",
                    "Las llamas descansan en la kancha."));
                list.add(new VocabCard("Willka", "Sagrado",
                    "El nevado willka protege al pueblo."));
                list.add(new VocabCard("Amaru", "Serpiente sagrada",
                    "El amaru simboliza la sabiduría ancestral."));
                list.add(new VocabCard("Qulqi", "Plata / Dinero",
                    "El qulqi brillaba en las manos del orfebre inca."));
                list.add(new VocabCard("Tarpuy", "Sembrar",
                    "El tarpuy comienza cuando llega la lluvia."));
                // NIVEL 4 (palabras 46-60)
                list.add(new VocabCard("Yupay", "Contar",
                    "El yupay se hacía con nudos en el quipu."));
                list.add(new VocabCard("Riqsiy", "Conocer",
                    "Riqsiy tu historia es riqsiy tu sunqu."));
                list.add(new VocabCard("Sumaq", "Hermoso",
                    "El valle sagrado es sumaq al amanecer."));
                list.add(new VocabCard("Kallpa", "Fuerza / Energía",
                    "La kallpa del wayna no tiene límites."));
                list.add(new VocabCard("Phuyu", "Nube",
                    "El phuyu cubre las montañas antes de la lluvia."));
                list.add(new VocabCard("Killa", "Luna",
                    "La killa ilumina el camino del viajero nocturno."));
                list.add(new VocabCard("Wayra", "Viento",
                    "El wayra sopla frío en la puna."));
                list.add(new VocabCard("Urqu", "Montaña / Cerro",
                    "El urqu guarda los secretos de los apus."));
                list.add(new VocabCard("Mallki", "Árbol / Antepasado",
                    "El mallki crece donde descansan los ancestros."));
                list.add(new VocabCard("Wiraqucha", "Dios creador",
                    "Wiraqucha creó el mundo según la leyenda inca."));
                list.add(new VocabCard("Q'uya", "Mina / Tesoro",
                    "La q'uya escondía oro en las montañas."));
                list.add(new VocabCard("Michiq", "Pastor",
                    "El michiq cuida las llamas en la puna."));
                list.add(new VocabCard("Warmi", "Mujer",
                    "La warmi teje con hilos de colores vivos."));
                list.add(new VocabCard("Wawa", "Bebé / Niño",
                    "La wawa duerme en la espalda de su madre."));
                list.add(new VocabCard("Kuyay", "Querer / Amar",
                    "Kuyay a la Pachamama es kuyay la vida."));
                break;

            // ── INGLÉS BRITÁNICO ─────────────────────────────────────────
            case BRITISH:
                // NIVEL 1 (palabras 1-15)
                list.add(new VocabCard("Cheers",     "Gracias / Salud",
                    "Cheers, mate! See you later."));
                list.add(new VocabCard("Brilliant",  "Excelente / Genial",
                    "That's absolutely brilliant!"));
                list.add(new VocabCard("Queue",      "Fila / Cola",
                    "Please join the queue."));
                list.add(new VocabCard("Bloke",      "Tipo / Hombre",
                    "That bloke is quite funny."));
                list.add(new VocabCard("Fancy",      "Querer / Elegante",
                    "Do you fancy a cup of tea?"));
                list.add(new VocabCard("Fortnight",  "Dos semanas",
                    "I'll be back in a fortnight."));
                list.add(new VocabCard("Brolly",     "Paraguas",
                    "Don't forget your brolly — it's raining!"));
                list.add(new VocabCard("Gutted",     "Decepcionado",
                    "I was gutted when they lost the match."));
                list.add(new VocabCard("Chuffed",    "Muy contento",
                    "I'm dead chuffed about my results!"));
                list.add(new VocabCard("Dodgy",      "Sospechoso",
                    "That bloke looks a bit dodgy to me."));
                list.add(new VocabCard("Peckish",    "Con poca hambre",
                    "I'm feeling peckish, fancy a snack?"));
                list.add(new VocabCard("Knackered",  "Agotado",
                    "After the match I was absolutely knackered."));
                list.add(new VocabCard("Miffed",   "Molesto / Contrariado",
                    "I was a bit miffed about the delay."));
                list.add(new VocabCard("Wonky",    "Torcido / Defectuoso",
                    "The table is a bit wonky, isn't it?"));
                list.add(new VocabCard("Cheeky",   "Atrevido / Descarado",
                    "That was a cheeky thing to say!"));
                list.add(new VocabCard("Blimey",   "Caramba / Vaya",
                    "Blimey, that's a lot of rain today!"));
                // NIVEL 2 (palabras 16-30)
                list.add(new VocabCard("Sozzled", "Borracho / Ebrio",
                    "He was absolutely sozzled after the pub night."));
                list.add(new VocabCard("Mate", "Amigo / Colega",
                    "Thanks, mate! You're a real pal."));
                list.add(new VocabCard("Posh", "Elegante / De clase alta",
                    "That's a posh restaurant in Mayfair."));
                list.add(new VocabCard("Telly", "Televisión",
                    "I watched the football match on the telly."));
                list.add(new VocabCard("Quid", "Libra esterlina",
                    "That costs twenty quid, not more."));
                list.add(new VocabCard("Spot on", "Exacto / Correcto",
                    "Your answer is spot on, well done!"));
                list.add(new VocabCard("Bob's your uncle", "Listo / Hecho",
                    "Fix it this way and Bob's your uncle!"));
                list.add(new VocabCard("Naff", "Cursi / Pasado de moda",
                    "That jumper is a bit naff, isn't it?"));
                list.add(new VocabCard("Loo", "Baño / Inodoro",
                    "Where is the loo, please?"));
                list.add(new VocabCard("Barney", "Pelea / Discusión",
                    "We had a barney about the football."));
                list.add(new VocabCard("Gobsmacked", "Asombrado",
                    "I was gobsmacked when I saw the results!"));
                list.add(new VocabCard("Snog", "Beso (informal)",
                    "They had a snog at the party."));
                list.add(new VocabCard("Chinwag", "Charla / Plática",
                    "Let's have a chinwag over tea."));
                list.add(new VocabCard("Skint", "Sin dinero",
                    "I'm totally skint until payday."));
                // NIVEL 3 (palabras 31-45)
                list.add(new VocabCard("Proper", "Muy / De verdad (énfasis)",
                    "That's a proper good film, mate!"));
                list.add(new VocabCard("Innit", "¿Verdad? / ¿No es así?",
                    "It's cold today, innit?"));
                list.add(new VocabCard("Gobby", "Hablador / Bocazas",
                    "He's a bit gobby when he's nervous."));
                list.add(new VocabCard("Cuppa", "Taza de té",
                    "Fancy a cuppa before we go?"));
                list.add(new VocabCard("Natter", "Charla informal",
                    "We had a natter about the weekend."));
                list.add(new VocabCard("Chap", "Tipo / Caballero",
                    "He's a decent chap, that one."));
                list.add(new VocabCard("Trainers", "Zapatillas deportivas",
                    "I bought new trainers for football."));
                list.add(new VocabCard("Jumper", "Suéter",
                    "Put on a jumper, it's chilly."));
                list.add(new VocabCard("Bin", "Basurero / Tirar",
                    "Put it in the bin, please."));
                list.add(new VocabCard("Fizzy", "Con gas / Gaseoso",
                    "I love fizzy drinks in summer."));
                list.add(new VocabCard("Cracking", "Estupendo / Genial",
                    "That was a cracking match!"));
                list.add(new VocabCard("Dosh", "Dinero (informal)",
                    "He's got plenty of dosh saved up."));
                list.add(new VocabCard("Gaffer", "Jefe / Encargado",
                    "The gaffer told us to finish early."));
                list.add(new VocabCard("Nosh", "Comida (informal)",
                    "Fancy some nosh after the match?"));
                list.add(new VocabCard("Wicked", "Genial / Increíble",
                    "That trick was absolutely wicked!"));
                // NIVEL 4 (palabras 46-60)
                list.add(new VocabCard("Ta", "Gracias (informal)",
                    "Ta very much for the lift!"));
                list.add(new VocabCard("Bonkers", "Loco / Descabellado",
                    "This weather is absolutely bonkers."));
                list.add(new VocabCard("Shattered", "Muy cansado",
                    "After the run, I was shattered."));
                list.add(new VocabCard("Squash", "Bebida de frutas concentrada",
                    "Can I have some orange squash, please?"));
                list.add(new VocabCard("Kip", "Dormir / Siesta",
                    "I need a quick kip before dinner."));
                list.add(new VocabCard("Nutter", "Persona un poco loca (cariñoso)",
                    "He's a bit of a nutter, that one."));
                list.add(new VocabCard("Scran", "Comida (informal, norteño)",
                    "Let's grab some scran before the film."));
                list.add(new VocabCard("Ropey", "Dudoso / de mala calidad",
                    "That kebab looked a bit ropey."));
                list.add(new VocabCard("Faff", "Perder el tiempo / complicarse",
                    "Stop faffing about and get ready!"));
                list.add(new VocabCard("Manky", "Sucio / desagradable",
                    "That old jumper is manky, throw it out."));
                list.add(new VocabCard("Muppet", "Torpe / despistado (cariñoso)",
                    "Don't be a muppet, listen carefully!"));
                list.add(new VocabCard("Ace", "Genial / Excelente",
                    "That goal was ace!"));
                list.add(new VocabCard("Bung", "Meter / Poner rápido",
                    "Just bung it in the oven for ten minutes."));
                list.add(new VocabCard("Waffle", "Divagar / hablar sin sentido",
                    "Stop waffling and get to the point."));
                list.add(new VocabCard("Cracker", "Algo excelente / una broma",
                    "That joke was an absolute cracker!"));
                break;

            // ── PORTUGUÉS ────────────────────────────────────────────────
            case AMAZON:
                // NIVEL 1 (palabras 1-15)
                list.add(new VocabCard("Obrigado",    "Gracias",
                    "Obrigado pela ajuda, amigo!"));
                list.add(new VocabCard("Floresta",    "Selva / Bosque",
                    "A floresta amazônica é enorme."));
                list.add(new VocabCard("Rio",         "Río",
                    "O rio Amazonas é o maior do mundo."));
                list.add(new VocabCard("Borboleta",   "Mariposa",
                    "A borboleta azul é linda!"));
                list.add(new VocabCard("Saudade",     "Nostalgia / Añoranza",
                    "Tenho saudade da minha família."));
                list.add(new VocabCard("Chuva",       "Lluvia",
                    "A chuva alimenta a floresta."));
                list.add(new VocabCard("Jabuti",      "Tortuga de tierra",
                    "O jabuti vive na floresta."));
                list.add(new VocabCard("Amanhecer",   "Amanecer",
                    "O amanhecer é bonito na selva."));
                list.add(new VocabCard("Macaco",   "Mono",
                    "O macaco balanca nas arvores da floresta."));
                list.add(new VocabCard("Igarape",  "Canal fluvial",
                    "O igarape e o caminho dos rios pequenos."));
                list.add(new VocabCard("Tucano",   "Tucan",
                    "O tucano tem o bico colorido e lindo!"));
                list.add(new VocabCard("Mandioca",    "Yuca / Mandioca",
                    "A mandioca e o alimento basico da Amazonia."));
                list.add(new VocabCard("Piranha",     "Piranba",
                    "A piranha e um peixe feroz do rio Amazonas."));
                list.add(new VocabCard("Boto",        "Delfin rosado",
                    "O boto rosa e o delfim magico da Amazonia."));
                list.add(new VocabCard("Arara",       "Guacamayo / Papagayo",
                    "A arara azul e o simbolo da Amazonia."));
                list.add(new VocabCard("Vitoria-regia", "Victoria regia",
                    "A vitoria-regia e a flor gigante do Amazonas."));
                // NIVEL 2 (palabras 16-30)
                list.add(new VocabCard("Mãe da Floresta", "Madre de la Selva",
                    "A mãe da floresta protege todos os seres."));
                list.add(new VocabCard("Abelha", "Abeja",
                    "A abelha faz mel delicioso na floresta."));
                list.add(new VocabCard("Árvore", "Árbol",
                    "As árvores da Amazônia têm raízes profundas."));
                list.add(new VocabCard("Xamã", "Chamán / Sabio",
                    "O xamã conhece os segredos da floresta."));
                list.add(new VocabCard("Cachoeira", "Cascada / Salto",
                    "A cachoeira canta ao cair do rio."));
                list.add(new VocabCard("Onça", "Jaguar / Puma",
                    "A onça pinta caça na noite amazônica."));
                list.add(new VocabCard("Canoa", "Canoa",
                    "Navego na canoa pelo rio."));
                list.add(new VocabCard("Iguana", "Iguana",
                    "A iguana descansa na árvore ao sol."));
                list.add(new VocabCard("Amor", "Amor",
                    "Tenho amor pela floresta e seus mistérios."));
                list.add(new VocabCard("Lenda", "Leyenda / Mito",
                    "A lenda da cobra grande assusta os viajantes."));
                list.add(new VocabCard("Coração", "Corazón",
                    "Meu coração bate forte pela natureza."));
                list.add(new VocabCard("Sol", "Sol",
                    "O sol ilumina a floresta amazônica."));
                list.add(new VocabCard("Lua", "Luna",
                    "A lua brilha sobre o rio à noite."));
                list.add(new VocabCard("Estrela", "Estrella",
                    "As estrelas guiam os pescadores no rio."));
                // NIVEL 3 (palabras 31-45)
                list.add(new VocabCard("Papagaio", "Loro / Papagayo",
                    "O papagaio fala palavras engraçadas."));
                list.add(new VocabCard("Peixe", "Pez",
                    "O peixe nada rápido no rio Amazonas."));
                list.add(new VocabCard("Cobra", "Serpiente",
                    "A cobra se esconde entre as folhas."));
                list.add(new VocabCard("Selva", "Selva",
                    "A selva amazônica guarda muitos segredos."));
                list.add(new VocabCard("Amigo", "Amigo",
                    "Você é um bom amigo para mim."));
                list.add(new VocabCard("Família", "Familia",
                    "A família se reúne para o jantar."));
                list.add(new VocabCard("Coragem", "Valentía",
                    "É preciso coragem para navegar o rio."));
                list.add(new VocabCard("Sabedoria", "Sabiduría",
                    "A sabedoria dos anciãos guia a tribo."));
                list.add(new VocabCard("Terra", "Tierra",
                    "A terra fértil alimenta toda a floresta."));
                list.add(new VocabCard("Vento", "Viento",
                    "O vento move as folhas da floresta."));
                list.add(new VocabCard("Fogo", "Fuego",
                    "O fogo aquece a noite na aldeia."));
                list.add(new VocabCard("Lago", "Lago",
                    "O lago reflete as estrelas da noite."));
                list.add(new VocabCard("Pássaro", "Pájaro",
                    "O pássaro canta ao amanhecer."));
                list.add(new VocabCard("Aldeia", "Aldea / Poblado",
                    "A aldeia vive em harmonia com a floresta."));
                list.add(new VocabCard("Colheita", "Cosecha",
                    "A colheita de mandioca é em setembro."));
                // NIVEL 4 (palabras 46-60)
                list.add(new VocabCard("Guerreiro", "Guerrero",
                    "O guerreiro protege sua aldeia com honra."));
                list.add(new VocabCard("Espírito", "Espíritu",
                    "O espírito da floresta protege os animais."));
                list.add(new VocabCard("Caminho", "Camino",
                    "O caminho pela selva é longo e verde."));
                list.add(new VocabCard("Beleza", "Belleza",
                    "A beleza da Amazônia não tem fim."));
                list.add(new VocabCard("Alegria", "Alegría",
                    "A alegria da festa contagia toda a aldeia."));
                list.add(new VocabCard("Liberdade", "Libertad",
                    "A liberdade dos rios corre sem fronteiras."));
                list.add(new VocabCard("Esperança", "Esperanza",
                    "A esperança floresce como as árvores da mata."));
                list.add(new VocabCard("Semente", "Semilla",
                    "A semente cresce com a chuva e o sol."));
                list.add(new VocabCard("Raiz", "Raíz",
                    "As raízes das árvores são profundas e fortes."));
                list.add(new VocabCard("Folha", "Hoja",
                    "Cada folha guarda o segredo da floresta."));
                list.add(new VocabCard("Trovão", "Trueno",
                    "O trovão anuncia a tempestade na selva."));
                list.add(new VocabCard("Neblina", "Neblina",
                    "A neblina cobre o rio pela manhã."));
                list.add(new VocabCard("Caçador", "Cazador",
                    "O caçador respeita os animais da floresta."));
                list.add(new VocabCard("Tribo", "Tribu",
                    "A tribo vive em harmonia com a natureza."));
                list.add(new VocabCard("Natureza", "Naturaleza",
                    "A natureza é sagrada para o povo amazônico."));
                break;

            // ── FRANCÉS ──────────────────────────────────────────────────
            case PARIS:
                // NIVEL 1 (palabras 1-15)
                list.add(new VocabCard("Bonjour",        "Hola / Buenos días",
                    "Bonjour, comment ça va?"));
                list.add(new VocabCard("Merci",           "Gracias",
                    "Merci beaucoup!"));
                list.add(new VocabCard("S'il vous plaît", "Por favor",
                    "S'il vous plaît, une baguette."));
                list.add(new VocabCard("Magnifique",      "Magnífico",
                    "C'est magnifique!"));
                list.add(new VocabCard("Amour",           "Amor",
                    "L'amour est beau."));
                list.add(new VocabCard("Boulangerie",     "Panadería",
                    "La boulangerie ouvre à 7h."));
                list.add(new VocabCard("Enchanté",        "Encantado",
                    "Enchanté de vous rencontrer."));
                list.add(new VocabCard("Parapluie",       "Paraguas",
                    "J'ai oublié mon parapluie."));
                list.add(new VocabCard("Joie de vivre", "Alegria de vivir",
                    "La joie de vivre est l'esprit francais!"));
                list.add(new VocabCard("Crepe",         "Panqueque frances",
                    "Une crepe au chocolat, s'il vous plait!"));
                list.add(new VocabCard("Chateau",       "Castillo / Mansion",
                    "Le chateau de Versailles est magnifique."));
                list.add(new VocabCard("Café",         "Cafe / Cafeteria",
                    "Un cafe au lait, s'il vous plait!"));
                list.add(new VocabCard("Liberte",      "Libertad",
                    "Liberte, egalite, fraternite!"));
                list.add(new VocabCard("Rendez-vous",  "Cita / Encuentro",
                    "On a un rendez-vous a Paris demain."));
                list.add(new VocabCard("Croissant",    "Cruasán",
                    "Un croissant chaud pour le petit-dejeuner!"));
                list.add(new VocabCard("Lumiere",      "Luz",
                    "Paris est la ville de la lumiere."));
                // NIVEL 2 (palabras 16-30)
                list.add(new VocabCard("Vin", "Vino",
                    "Un verre de vin rouge, s'il vous plaît."));
                list.add(new VocabCard("Fromage", "Queso",
                    "Le fromage français est délicieux!"));
                list.add(new VocabCard("Tour Eiffel", "Torre Eiffel",
                    "La Tour Eiffel est le symbole de Paris."));
                list.add(new VocabCard("Musée", "Museo",
                    "Le musée du Louvre est magnifique."));
                list.add(new VocabCard("Artiste", "Artista",
                    "L'artiste peint son chef-d'œuvre avec passion."));
                list.add(new VocabCard("Fleur", "Flor",
                    "Les fleurs des jardins de Paris sont belles."));
                list.add(new VocabCard("Coeur", "Corazón",
                    "Mon coeur bat pour Paris et l'amour."));
                list.add(new VocabCard("Ruelle", "Callejón / Calle pequeña",
                    "Les ruelles de Montmartre sont charmantes."));
                list.add(new VocabCard("Noir", "Negro",
                    "Un café noir, c'est classique à Paris."));
                list.add(new VocabCard("Rêve", "Sueño",
                    "Paris est le rêve de tous les amoureux."));
                list.add(new VocabCard("Soleil", "Sol",
                    "Le soleil brille sur Paris ce matin."));
                list.add(new VocabCard("Lune", "Luna",
                    "La lune illumine la Seine la nuit."));
                list.add(new VocabCard("Étoile", "Estrella",
                    "Chaque étoile brille au-dessus de la tour."));
                list.add(new VocabCard("Ciel", "Cielo",
                    "Le ciel de Paris est magnifique au coucher du soleil."));
                // NIVEL 3 (palabras 31-45)
                list.add(new VocabCard("Ami", "Amigo",
                    "Tu es un bon ami pour moi."));
                list.add(new VocabCard("Famille", "Familia",
                    "Ma famille aime dîner ensemble le dimanche."));
                list.add(new VocabCard("Beauté", "Belleza",
                    "La beauté de Paris est éternelle."));
                list.add(new VocabCard("Sourire", "Sonrisa",
                    "Ton sourire illumine la journée."));
                list.add(new VocabCard("Rêver", "Soñar",
                    "J'aime rêver en marchant dans les rues de Paris."));
                list.add(new VocabCard("Danser", "Bailar",
                    "Ils aiment danser sous les lumières de la ville."));
                list.add(new VocabCard("Chanter", "Cantar",
                    "Elle aime chanter dans les cafés parisiens."));
                list.add(new VocabCard("Jardin", "Jardín",
                    "Le jardin du Luxembourg est très populaire."));
                list.add(new VocabCard("Rivière", "Río",
                    "La Seine est la rivière qui traverse Paris."));
                list.add(new VocabCard("Pont", "Puente",
                    "Le pont Alexandre III est magnifique la nuit."));
                list.add(new VocabCard("Voyage", "Viaje",
                    "Notre voyage à Paris fut inoubliable."));
                list.add(new VocabCard("Bibliothèque", "Biblioteca",
                    "La bibliothèque nationale garde des livres anciens."));
                list.add(new VocabCard("Peinture", "Pintura",
                    "Cette peinture est exposée au musée du Louvre."));
                list.add(new VocabCard("Poème", "Poema",
                    "Il a écrit un poème d'amour pour Paris."));
                list.add(new VocabCard("Élégance", "Elegancia",
                    "L'élégance parisienne se voit dans chaque détail."));
                // NIVEL 4 (palabras 46-60)
                list.add(new VocabCard("Bisou", "Beso",
                    "Un bisou d'adieu avant le voyage."));
                list.add(new VocabCard("Cadeau", "Regalo",
                    "J'ai un cadeau spécial pour toi."));
                list.add(new VocabCard("Aventure", "Aventura",
                    "Chaque rue de Paris cache une aventure."));
                list.add(new VocabCard("Mystère", "Misterio",
                    "Paris garde toujours un peu de mystère."));
                list.add(new VocabCard("Étincelle", "Chispa",
                    "Ses yeux ont une étincelle de joie."));
                list.add(new VocabCard("Douceur", "Dulzura",
                    "La douceur de vivre à Paris est unique."));
                list.add(new VocabCard("Harmonie", "Armonía",
                    "La musique crée une harmonie parfaite."));
                list.add(new VocabCard("Passion", "Pasión",
                    "L'artiste peint avec passion et amour."));
                list.add(new VocabCard("Splendeur", "Esplendor",
                    "La splendeur du château est impressionnante."));
                list.add(new VocabCard("Charme", "Encanto",
                    "Montmartre a un charme unique à Paris."));
                list.add(new VocabCard("Trésor", "Tesoro",
                    "Ce vieux livre est un vrai trésor."));
                list.add(new VocabCard("Étoile filante", "Estrella fugaz",
                    "Fais un vœu en voyant une étoile filante."));
                list.add(new VocabCard("Horizon", "Horizonte",
                    "L'horizon parisien est plein de lumières."));
                list.add(new VocabCard("Souvenir", "Recuerdo",
                    "Ce voyage restera un doux souvenir."));
                list.add(new VocabCard("Éternité", "Eternidad",
                    "Leur amour semble durer une éternité."));
                break;

            // ── JAPONÉS ──────────────────────────────────────────────────
            case NINJA:
                // NIVEL 1 (palabras 1-15)
                list.add(new VocabCard("Konnichiwa",  "Hola",
                    "Konnichiwa! Ogenki desuka?"));
                list.add(new VocabCard("Arigatou",    "Gracias",
                    "Arigatou gozaimasu, sensei!"));
                list.add(new VocabCard("Sakura",      "Flor de cerezo",
                    "Las sakura florecen en primavera."));
                list.add(new VocabCard("Sugoi",       "¡Increíble! / ¡Genial!",
                    "Sugoi! That was amazing!"));
                list.add(new VocabCard("Hai",         "Sí",
                    "Hai, wakarimasita. — Sí, entendí."));
                list.add(new VocabCard("Sayonara",    "Adiós",
                    "Sayonara, mata ne!"));
                list.add(new VocabCard("Ninjutsu",    "Arte del ninja",
                    "El ninjutsu requiere mucha práctica."));
                list.add(new VocabCard("Katana",      "Espada samurai",
                    "La katana es el alma del samurai."));
                list.add(new VocabCard("Sensei",  "Maestro / Profesor",
                    "El sensei ensena con paciencia y sabiduria."));
                list.add(new VocabCard("Dojo",    "Sala de entrenamiento",
                    "Practicamos ninjutsu en el dojo sagrado."));
                list.add(new VocabCard("Ikebana", "Arte floral japones",
                    "El ikebana es meditacion con flores."));
                list.add(new VocabCard("Bushido",  "Codigo del samurai",
                    "El bushido guia el honor del samurai."));
                list.add(new VocabCard("Origami",  "Arte del papel plegado",
                    "El origami transforma el papel en arte."));
                list.add(new VocabCard("Manga",    "Comic japones",
                    "El manga es leido por millones en Japon."));
                list.add(new VocabCard("Torii",    "Arco sagrado",
                    "El torii marca la entrada al santuario shinto."));
                list.add(new VocabCard("Bento",    "Caja de comida",
                    "El bento contiene arroz, pescado y verduras."));
                // NIVEL 2 (palabras 16-30)
                list.add(new VocabCard("Shuriken", "Estrella ninja",
                    "El shuriken es el arma clásica del ninja."));
                list.add(new VocabCard("Kunai", "Daga / Puñal",
                    "El kunai es versátil en combate."));
                list.add(new VocabCard("Karate", "Arte marcial",
                    "El karate enseña disciplina y defensa."));
                list.add(new VocabCard("Tsunami", "Ola gigante",
                    "Un tsunami devastó la costa japonesa."));
                list.add(new VocabCard("Kawaii", "Bonito / Adorable",
                    "Los caracteres kawaii son muy populares en Japón."));
                list.add(new VocabCard("Sushi", "Comida de arroz y pescado",
                    "El sushi es la comida más famosa de Japón."));
                list.add(new VocabCard("Templo", "Santuario / Templo",
                    "El templo budista está lleno de paz."));
                list.add(new VocabCard("Samurai", "Guerrero feudal",
                    "El samurai vivía por el código del honor."));
                list.add(new VocabCard("Geisha", "Artista / Entretenedora",
                    "La geisha entretiene con danza y música."));
                list.add(new VocabCard("Fuego", "Fuego",
                    "El fuego del ninja quema en la noche."));
                list.add(new VocabCard("Taiyō", "Sol",
                    "El taiyō brilla sobre el templo sagrado."));
                list.add(new VocabCard("Tsuki", "Luna",
                    "La tsuki ilumina el jardín zen de noche."));
                list.add(new VocabCard("Hoshi", "Estrella",
                    "Las hoshi brillan sobre el monte Fuji."));
                list.add(new VocabCard("Sora", "Cielo",
                    "El sora rojo anuncia el atardecer."));
                // NIVEL 3 (palabras 31-45)
                list.add(new VocabCard("Tomodachi", "Amigo",
                    "Tomodachi significa amigo verdadero en japonés."));
                list.add(new VocabCard("Kazoku", "Familia",
                    "Mi kazoku cena junta cada noche."));
                list.add(new VocabCard("Ai", "Amor",
                    "El ai verdadero no conoce fronteras."));
                list.add(new VocabCard("Yume", "Sueño",
                    "Mi yume es viajar por todo Japón."));
                list.add(new VocabCard("Chikara", "Fuerza / Poder",
                    "El samurai entrena su chikara cada día."));
                list.add(new VocabCard("Kokoro", "Corazón / Espíritu",
                    "El kokoro del ninja es puro y fuerte."));
                list.add(new VocabCard("Michi", "Camino",
                    "El michi del guerrero exige disciplina."));
                list.add(new VocabCard("Yuki", "Nieve",
                    "La yuki cubre el monte Fuji en invierno."));
                list.add(new VocabCard("Kaze", "Viento",
                    "El kaze susurra entre los árboles del bosque."));
                list.add(new VocabCard("Mizu", "Agua",
                    "El mizu del río fluye con calma."));
                list.add(new VocabCard("Yama", "Montaña",
                    "El yama sagrado guarda antiguos secretos."));
                list.add(new VocabCard("Umi", "Mar",
                    "El umi rodea las islas de Japón."));
                list.add(new VocabCard("Hana", "Flor",
                    "Cada hana representa una estación del año."));
                list.add(new VocabCard("Tori", "Pájaro",
                    "El tori vuela libre sobre el templo."));
                list.add(new VocabCard("Neko", "Gato",
                    "El neko es venerado como símbolo de suerte."));
                // NIVEL 4 (palabras 46-60)
                list.add(new VocabCard("Inochi", "Vida",
                    "El bushido honra la inochi de cada guerrero."));
                list.add(new VocabCard("Heiwa", "Paz",
                    "El dojo busca la heiwa interior."));
                list.add(new VocabCard("Chie", "Sabiduría",
                    "El sensei comparte su chie con los alumnos."));
                list.add(new VocabCard("Yuuki", "Valentía",
                    "Se necesita yuuki para enfrentar al enemigo."));
                list.add(new VocabCard("Shinrai", "Confianza",
                    "El shinrai entre ninjas salva vidas."));
                list.add(new VocabCard("Kansha", "Gratitud",
                    "El kansha se expresa con una reverencia."));
                list.add(new VocabCard("Ganbaru", "Esforzarse",
                    "Ganbaru es la clave del espíritu japonés."));
                list.add(new VocabCard("Wa", "Armonía",
                    "El wa mantiene la paz en la comunidad."));
                list.add(new VocabCard("Tsuyoi", "Fuerte",
                    "El guerrero tsuyoi nunca se rinde."));
                list.add(new VocabCard("Utsukushii", "Hermoso",
                    "El jardín es utsukushii en primavera."));
                list.add(new VocabCard("Shizuka", "Tranquilo / Silencioso",
                    "El templo permanece shizuka al amanecer."));
                list.add(new VocabCard("Hikari", "Luz",
                    "La hikari del sol entra por el shoji."));
                list.add(new VocabCard("Kage", "Sombra",
                    "El ninja se mueve entre las kage de la noche."));
                list.add(new VocabCard("Tamashii", "Alma",
                    "El tamashii del samurai vive en su katana."));
                list.add(new VocabCard("Michibiku", "Guiar",
                    "El sensei sabe michibiku a sus estudiantes."));
                break;
        }
        return list;
    }

    // ═══════════════════════════════════════════════════════════════════════
    // DIÁLOGOS NPC POR MUNDO
    // ═══════════════════════════════════════════════════════════════════════

    public static Array<NpcDialogue> getDialogues(World world) {
        Array<NpcDialogue> list = new Array<>();
        switch (world) {

            // ── REINO ANDINO ─────────────────────────────────────────────
            case ANDEAN:
                list.add(new NpcDialogue(
                    "Mamá Killa",
                    "Allin p'unchay! Imataq sutiyki?",
                    "(El saludo del día + pregunta por tu nombre)",
                    new String[]{
                        "Allin p'unchay! Sutiy Explorador.",
                        "No hablo quechua.",
                        "Buenos días en inglés.",
                        "Hola, me llamo... ¿qué?"
                    }, 0,
                    "¡Perfecto! Respondiste el saludo andino con tu nombre.",
                    "Debías responder el saludo en quechua: 'Allin p'unchay!'"));

                list.add(new NpcDialogue(
                    "Apu Qhapaq",
                    "¿Qué significa 'Pachamama'?",
                    "(Pregunta de vocabulario)",
                    new String[]{
                        "Padre Cielo",
                        "Madre Tierra",
                        "Dios del Sol",
                        "Espíritu del Agua"
                    }, 1,
                    "¡Correcto! Pachamama es la Madre Tierra en la cosmovisión andina.",
                    "Pachamama significa Madre Tierra. ¡Sigue aprendiendo!"));

                list.add(new NpcDialogue(
                    "Wayra",
                    "Mi sunqu late con amor. ¿Qué es 'sunqu'?",
                    "(Pregunta de vocabulario quechua)",
                    new String[]{"Cabeza", "Mano", "Corazón", "Pie"},
                    2,
                    "¡Así es! 'Sunqu' es corazón. Lo llevas en ti.",
                    "'Sunqu' significa corazón en quechua."));

                list.add(new NpcDialogue(
                    "Mama Ocllo",
                    "Inti nos da la luz. ¿Qué es 'Inti'?",
                    "(Mitología andina)",
                    new String[]{"La Luna", "El Sol", "La Lluvia", "El Viento"},
                    1,
                    "¡Exacto! Inti es el dios Sol de los Andes.",
                    "Inti es el Sol sagrado en la cultura andina."));

                list.add(new NpcDialogue(
                    "Apacheta Guardián",
                    "Dejamos piedras en la apacheta. ¿Qué es una apacheta?",
                    "(Costumbre andina de ofrenda)",
                    new String[]{"Un templo grande", "Un montículo sagrado de piedras", "Una bebida ritual", "Una montaña nevada"},
                    1,
                    "¡Correcto! La apacheta es un lugar sagrado de ofrendas.",
                    "La apacheta es un montículo de piedras donde se hacen ofrendas."));

                list.add(new NpcDialogue(
                    "Tejedor del Desierto",
                    "Nuestros quipus guardaban historias. ¿Qué es un quipu?",
                    "(Tecnología inca de registro)",
                    new String[]{"Un tejido decorativo", "Un instrumento musical", "Una cuerda con nudos para registrar historias", "Un arma de guerra"},
                    2,
                    "¡Exacto! Los quipus eran la escritura de los Incas con nudos.",
                    "El quipu era un sistema de cuerdas con nudos para guardar información."));
                break;

            // ── ISLA BRITÁNICA ───────────────────────────────────────────
            case BRITISH:
                list.add(new NpcDialogue(
                    "Lord Edward",
                    "Fancy a spot of tea, old chap?",
                    "(¿Le apetece un té, amigo?)",
                    new String[]{
                        "Yes please, cheers!",
                        "Non merci",
                        "Arigatou",
                        "No gracias"
                    }, 0,
                    "Brilliant! Perfect British manners, old bean!",
                    "In Britain you always say 'Yes please, cheers!' for tea."));

                list.add(new NpcDialogue(
                    "Lady Margaret",
                    "It's raining cats and dogs! What does that mean?",
                    "(Modismo británico sobre el clima)",
                    new String[]{
                        "Animals are falling from the sky",
                        "It's raining very heavily",
                        "Cats and dogs are fighting",
                        "The weather is perfect"
                    }, 1,
                    "Spot on! 'Raining cats and dogs' means very heavy rain.",
                    "This British idiom means it's raining very heavily."));

                list.add(new NpcDialogue(
                    "Bobby the Guard",
                    "I'm absolutely gutted we lost the match.",
                    "('Gutted' es un modismo del inglés brit.)",
                    new String[]{
                        "The speaker is very happy",
                        "The speaker is very disappointed",
                        "The speaker is hungry",
                        "The speaker is confused"
                    }, 1,
                    "Brilliant! 'Gutted' means very disappointed.",
                    "'Gutted' is British slang for being very disappointed."));

                list.add(new NpcDialogue(
                    "Chef Harold",
                    "I'll pop round in a fortnight. 'Fortnight' means...",
                    "(Vocabulario temporal británico)",
                    new String[]{"One week", "Two weeks", "One month", "One day"},
                    1,
                    "Quite right! A fortnight is exactly two weeks.",
                    "A 'fortnight' is a British word for two weeks."));

                list.add(new NpcDialogue(
                    "Princess Charlotte",
                    "The Queen had a posh banquet. What does 'posh' mean?",
                    "(Vocabulario de clase social)",
                    new String[]{"Pequeño", "Elegante / De clase alta", "Ruidoso", "Oscuro"},
                    1,
                    "Brilliant! 'Posh' means elegant and upper-class.",
                    "'Posh' describes something elegant and fancy."));

                list.add(new NpcDialogue(
                    "Cockney Jack",
                    "After work, I'm absolutely knackered! What am I?",
                    "(Expresión británica de fatiga)",
                    new String[]{"Muy hambriento", "Muy enojado", "Muy cansado / Agotado", "Muy confundido"},
                    2,
                    "Spot on! 'Knackered' means completely exhausted.",
                    "'Knackered' is British slang for being totally tired."));
                break;

            // ── SELVA AMAZÓNICA ──────────────────────────────────────────
            case AMAZON:
                list.add(new NpcDialogue(
                    "Guaraní",
                    "Bom dia! Como você está?",
                    "(Buenos días, ¿cómo estás?)",
                    new String[]{
                        "Estou bem, obrigado!",
                        "Très bien, merci",
                        "I'm fine, thanks",
                        "No sé portugués"
                    }, 0,
                    "Perfeito! Você responde muito bem em português!",
                    "Debes responder el saludo en portugués."));

                list.add(new NpcDialogue(
                    "Iara",
                    "O rio Amazonas é o mais _____ do mundo.",
                    "(Completa la frase en portugués)",
                    new String[]{"comprido (largo)", "curto (corto)", "frio (frío)", "raso (poco profundo)"},
                    0,
                    "Correto! O Amazonas é o mais comprido do mundo.",
                    "O Amazonas é o mais comprido (largo) do mundo."));

                list.add(new NpcDialogue(
                    "Curupira",
                    "Tenho saudade da floresta. 'Saudade' significa...",
                    "(Palabra intraducible del portugués)",
                    new String[]{"Alegría intensa", "Nostalgia / Añoranza", "Miedo", "Sorpresa"},
                    1,
                    "Exato! 'Saudade' é uma emoção única: nostalgia com amor.",
                    "'Saudade' es nostalgia/añoranza, una emoción única del portugués."));

                list.add(new NpcDialogue(
                    "Boto",
                    "A borboleta azul voa sobre o rio. 'Borboleta' é...",
                    "(Vocabulario de la selva)",
                    new String[]{"Pájaro", "Mariposa", "Serpiente", "Rana"},
                    1,
                    "Muito bem! Borboleta é mariposa em português.",
                    "'Borboleta' significa mariposa en portugués."));

                list.add(new NpcDialogue(
                    "Xamã da Floresta",
                    "O xamã conhece os segredos da natureza. ¿Qué es un xamã?",
                    "(Figura cultural amazónica)",
                    new String[]{"Un guerrero feroz", "Un chamán / Sabio espiritual", "Un animal mitológico", "Un tipo de árbol"},
                    1,
                    "Exato! O xamã é o guardião espiritual da floresta.",
                    "El xamã es el chamán sabio y guía espiritual de la tribu."));

                list.add(new NpcDialogue(
                    "Protetor da Selva",
                    "A onça pinta caça na noite. ¿Qué es la 'onça'?",
                    "(Fauna amazónica)",
                    new String[]{"Una serpiente peligrosa", "Un jaguar / felino grande", "Un tipo de loro", "Un insecto gigante"},
                    1,
                    "Correto! A onça é o jaguar, rei da floresta amazônica!",
                    "La onça es el jaguar, el depredador más poderoso de la selva."));
                break;

            // ── CIUDAD DE LA LUZ ─────────────────────────────────────────
            case PARIS:
                list.add(new NpcDialogue(
                    "Pierre",
                    "Bonjour! Comment vous appelez-vous?",
                    "(¿Cómo se llama usted?)",
                    new String[]{
                        "Je m'appelle Explorateur.",
                        "Mi llamo Explorador.",
                        "My name is Explorer.",
                        "Watashi wa Explorador."
                    }, 0,
                    "Magnifique! Votre français est fantastique!",
                    "Debes presentarte en francés: 'Je m'appelle...'"));

                list.add(new NpcDialogue(
                    "Marie",
                    "S'il vous plaît, une baguette! ¿Qué pidió Marie?",
                    "(Vocabulario de panadería francesa)",
                    new String[]{
                        "Por favor, una baguette",
                        "Gracias por el pan",
                        "¿Dónde está la panadería?",
                        "El pan está delicioso"
                    }, 0,
                    "Très bien! 'S'il vous plaît' es por favor.",
                    "'S'il vous plaît' significa por favor en francés."));

                list.add(new NpcDialogue(
                    "Chef Gaston",
                    "C'est magnifique! 'Magnifique' significa...",
                    "(Vocabulario de admiración)",
                    new String[]{"Ridículo", "Magnífico / Maravilloso", "Terrible", "Aburrido"},
                    1,
                    "Parfait! 'Magnifique' es algo maravilloso.",
                    "'Magnifique' significa magnífico o maravilloso."));

                list.add(new NpcDialogue(
                    "Colette",
                    "Enchanté de vous rencontrer! Esto significa...",
                    "(Saludo formal en francés)",
                    new String[]{
                        "Encantado de conocerle",
                        "Adiós para siempre",
                        "No te entiendo",
                        "¿Hablas español?"
                    }, 0,
                    "Bravo! 'Enchanté' es la forma de decir 'encantado'.",
                    "'Enchanté de vous rencontrer' = Encantado de conocerle."));

                list.add(new NpcDialogue(
                    "Artiste Jean-Luc",
                    "La Tour Eiffel est le symbole de Paris. ¿Qué es 'symbole'?",
                    "(Símbolos culturales de París)",
                    new String[]{"Un sueño", "Un símbolo / Representación", "Un tipo de edificio", "Una comida francesa"},
                    1,
                    "Exactement! 'Symbole' es un símbolo o representación importante.",
                    "'Symbole' significa símbolo, algo que representa algo más."));

                list.add(new NpcDialogue(
                    "Wine Connoisseur",
                    "Un verre de vin rouge avec du fromage, c'est...?",
                    "(Gastronomía parisina)",
                    new String[]{"Asqueroso", "Magnifique / Perfecto", "Demasiado caro", "Para turistas"},
                    1,
                    "Parfait! Vin et fromage: la combinación francesa perfecta.",
                    "Vino rojo y queso es una combinación clásica francesa."));
                break;

            // ── MUNDO NINJA ──────────────────────────────────────────────
            case NINJA:
                list.add(new NpcDialogue(
                    "Sensei Tanaka",
                    "Konnichiwa! Dōzo yoroshiku onegaishimasu.",
                    "(Saludo formal japonés al conocer a alguien)",
                    new String[]{
                        "Encantado de conocerle",
                        "Buenos días",
                        "Muchas gracias",
                        "Hasta luego"
                    }, 0,
                    "Sugoi! Correcto, joven embajador. Yoroshiku!",
                    "'Dōzo yoroshiku' = Encantado de conocerle."));

                list.add(new NpcDialogue(
                    "Kunoichi",
                    "Arigatou gozaimasu, sensei! ¿Qué expresa esta frase?",
                    "(Fórmula de cortesía japonesa)",
                    new String[]{
                        "Muchísimas gracias",
                        "Perdón, me equivoqué",
                        "Hasta mañana",
                        "No comprendo"
                    }, 0,
                    "Hai! Arigatou gozaimasu es la forma muy formal de gracias.",
                    "'Arigatou gozaimasu' = Muchas gracias (forma muy formal)."));

                list.add(new NpcDialogue(
                    "Shogun",
                    "Hai, wakarimasita. ¿Qué afirma el Shogun?",
                    "('Hai' = Sí, 'wakarimasita' = entendí)",
                    new String[]{
                        "Sí, entendí",
                        "No, no entiendo",
                        "Tal vez lo intente",
                        "¿Puedes repetir?"
                    }, 0,
                    "Hai! Correcto. El Shogun dice 'Sí, entendí'.",
                    "'Hai, wakarimasita' = Sí, entendí."));

                list.add(new NpcDialogue(
                    "Ninja Ryu",
                    "Las sakura florecen en primavera. ¿Qué son 'sakura'?",
                    "(Símbolo cultural del Japón)",
                    new String[]{
                        "Espadas samurái",
                        "Flores de cerezo",
                        "Templos sagrados",
                        "Guerreros ninja"
                    }, 1,
                    "Sugoi! Las sakura son las flores de cerezo, símbolo de Japón.",
                    "'Sakura' son las flores de cerezo, muy importantes en Japón."));

                list.add(new NpcDialogue(
                    "Samurai Master",
                    "La katana representa el honor del samurai. ¿Qué es 'katana'?",
                    "(Arma sagrada del samurái)",
                    new String[]{"Un escudo de metal", "Una espada samurai", "Un tipo de armadura", "Un instrumento musical"},
                    1,
                    "Hai! La katana es la espada sagrada del samurai.",
                    "La katana es la espada samurai que representa su honor."));

                list.add(new NpcDialogue(
                    "Dojo Sensei",
                    "Nuestro dojo es un lugar sagrado. ¿Qué es un 'dojo'?",
                    "(Lugar de entrenamiento)",
                    new String[]{"Un templo budista", "Una sala de entrenamiento marcial", "Una tienda de comida", "Un parque de diversiones"},
                    1,
                    "Sugoi! El dojo es la sala sagrada de práctica y disciplina.",
                    "El dojo es el lugar donde se entrena en artes marciales."));
                break;
        }
        return list;
    }

    // ═══════════════════════════════════════════════════════════════════════
    // UTILIDADES
    // ═══════════════════════════════════════════════════════════════════════

    /** Texto descriptivo corto del paisaje de cada mundo, para la UI del mapa. */
    public static String getWorldDescription(World world) {
        switch (world) {
            case ANDEAN:  return "Montañas, llamas y cultura originaria";
            case BRITISH: return "Castillos, niebla y tazas de te";
            case AMAZON:  return "Animales, tribus y el rio Amazonas";
            case PARIS:   return "Arte, gastronomia y la Torre Eiffel";
            case NINJA:   return "Templos, samuráis y flores de cerezo";
            default:      return "";
        }
    }

    /** Emoji del mundo (para decoración en UI sin textura). */
    public static String getWorldEmoji(World world) {
        switch (world) {
            case ANDEAN:  return "🏔";
            case BRITISH: return "🏰";
            case AMAZON:  return "🌿";
            case PARIS:   return "🗼";
            case NINJA:   return "⛩";
            default:      return "?";
        }
    }

    /** Total de palabras de vocabulario por mundo. */
    public static int totalVocabWords(World world) {
        return getVocab(world).size;
    }

    /** Total de diálogos NPC por mundo. */
    public static int totalDialogues(World world) {
        return getDialogues(world).size;
    }

    // ═══════════════════════════════════════════════════════════════════════
    // NARRATIVA — GEMAS DEL IDIOMA
    // ═══════════════════════════════════════════════════════════════════════

    public static String getGemName(World world) {
        switch (world) {
            case ANDEAN:  return "Gema de la Tierra";
            case BRITISH: return "Gema de la Bruma";
            case AMAZON:  return "Gema de la Selva";
            case PARIS:   return "Gema del Amor";
            case NINJA:   return "Gema del Honor";
            default:      return "Gema";
        }
    }

    public static String getBossName(World world) {
        switch (world) {
            case ANDEAN:  return "Mallku del Caos";
            case BRITISH: return "Lord Caos";
            case AMAZON:  return "Curupira del Caos";
            case PARIS:   return "Le Chaos";
            case NINJA:   return "Shogun del Caos";
            default:      return "El Caos Cultural";
        }
    }

    public static String getBossIntro(World world) {
        switch (world) {
            case ANDEAN:
                return "El Caos Cultural ha mezclado el quechua!\nDerrota al Mallku del Caos\npara recuperar la Gema de la Tierra.";
            case BRITISH:
                return "Lord Caos ha revuelto el idioma ingles!\nVencelo con tus conocimientos\npara ganar la Gema de la Bruma.";
            case AMAZON:
                return "El Curupira del Caos invadio la selva!\nUsa el portugues para derrotarlo\ny obtener la Gema de la Selva.";
            case PARIS:
                return "Le Chaos ha confundido el frances!\nDemuestralo incorrecto\ny gana la Gema del Amor.";
            case NINJA:
                return "El Shogun del Caos ataca el dojo!\nVencelo con tu honor linguistico\npara obtener la Gema del Honor.";
            default: return "El Caos Cultural ataca!";
        }
    }

    // ═══════════════════════════════════════════════════════════════════════
    // DIÁLOGOS DEL JEFE (preguntas más difíciles)
    // ═══════════════════════════════════════════════════════════════════════

    public static Array<NpcDialogue> getBossDialogues(World world) {
        Array<NpcDialogue> list = new Array<>();
        switch (world) {

            case ANDEAN:
                list.add(new NpcDialogue(
                    "Mallku del Caos",
                    "Ama suwa! Que prohibe esta ley andina?",
                    "(Primera ley de los tres principios quechua)",
                    new String[]{"No robes","No camines de noche","No cantes en quechua","No toques la llama"},
                    0, "Ama suwa = No robes. Correcto, embajador!",
                    "Ama suwa significa No robes. Es la primera ley andina."));
                list.add(new NpcDialogue(
                    "Mallku del Caos",
                    "Inti da luz, Pachamama da vida. Juntos son...",
                    "(Dualidad sagrada andina)",
                    new String[]{"El Sol y la Madre Tierra","La luna y las estrellas","El rio y la montana","El fuego y el agua"},
                    0, "Correcto! Inti=Sol, Pachamama=Madre Tierra.", "Inti es el Sol. Pachamama es la Madre Tierra."));
                list.add(new NpcDialogue(
                    "Mallku del Caos",
                    "Yawar, Sunqu, Inti: que tienen en comun?",
                    "(Vocabulario quechua aprendido)",
                    new String[]{"Son palabras quechua","Son ciudades andinas","Son dioses europeos","Son animales de los Andes"},
                    0, "Exacto! Las tres son palabras sagradas quechua.",
                    "Yawar, Sunqu e Inti son palabras del idioma quechua."));
                list.add(new NpcDialogue(
                    "Mallku del Caos",
                    "El wayna sube a Machu Picchu. Que es un wayna?",
                    "(Vocabulario de edad)",
                    new String[]{"Un anciano sabio","Un guerrero adulto","Un joven","Una llama veloz"},
                    2, "Sugoi— digo, Allin! Un wayna es un joven.",
                    "Wayna significa joven en quechua."));
                break;

            case BRITISH:
                list.add(new NpcDialogue(
                    "Lord Caos",
                    "It's raining cats and dogs! This idiom means...",
                    "(Expresion idiomatica britanica del clima)",
                    new String[]{"It's raining very heavily","Animals fell from the sky","It's a lovely sunny day","Pets are escaping"},
                    0, "Brilliant! It means raining very heavily.",
                    "This British idiom means it's raining extremely heavily."));
                list.add(new NpcDialogue(
                    "Lord Caos",
                    "Gutted + brilliant describe opposite what?",
                    "(Emociones del ingles britanico)",
                    new String[]{"Emotions or feelings","Weather conditions","Foods and drinks","Sports results only"},
                    0, "Spot on! Gutted=very sad, Brilliant=very happy.",
                    "Gutted means disappointed, Brilliant means excellent."));
                list.add(new NpcDialogue(
                    "Lord Caos",
                    "A fortnight plus seven days equals...",
                    "(Matematica del vocabulario temporal britnico)",
                    new String[]{"Three weeks","Two weeks","One month","Ten days"},
                    0, "Brilliant! Fortnight(2wks) + 7 days = 3 weeks.",
                    "A fortnight is 2 weeks. Plus 7 days = 3 weeks total."));
                list.add(new NpcDialogue(
                    "Lord Caos",
                    "You forgot your brolly and it's raining cats and dogs. You need...",
                    "(Vocabulario climatico britanico)",
                    new String[]{"An umbrella urgently","A cup of tea only","A queue number","A brilliant excuse"},
                    0, "Cheers! Brolly = umbrella. You needed one!",
                    "Brolly is the British word for umbrella."));
                break;

            case AMAZON:
                list.add(new NpcDialogue(
                    "Curupira del Caos",
                    "Saudade combina nostalgia con...?",
                    "(La emocion unica del portugues)",
                    new String[]{"Amor y anhelo","Miedo y confusion","Alegria y risa","Rabia y tristeza"},
                    0, "Exato! Saudade = nostalgia + amor. Unica em portugues.",
                    "Saudade combina nostalgia con amor. Es intraducible."));
                list.add(new NpcDialogue(
                    "Curupira del Caos",
                    "O jabuti e famoso na Amazonia por ser...",
                    "(Caracter del jabuti en la cultura brasilena)",
                    new String[]{"Lento pero astuto e sabio","Muy rapido y agresivo","Un pajaro tropical colorido","Un pez del rio Amazonas"},
                    0, "Correto! O jabuti e lento mas muito sabio.",
                    "O jabuti (tortuga) es famoso por ser lento pero sabio."));
                list.add(new NpcDialogue(
                    "Curupira del Caos",
                    "A chuva, o rio, a floresta: que alimentam juntos?",
                    "(Ecosistema amazonico)",
                    new String[]{"Toda a vida da Amazonia","Solo las ciudades brasilenas","Los turistas internacionales","Las fabricas del norte"},
                    0, "Perfeito! Chuva+rio+floresta = vida amazonica.",
                    "La chuva(lluvia) + rio + floresta alimentan toda la Amazonia."));
                list.add(new NpcDialogue(
                    "Curupira del Caos",
                    "O amanhecer na floresta e o momento en que...",
                    "(Vocabulario del amanecer amazonico)",
                    new String[]{"El dia comienza con nueva luz","La noche se hace mas oscura","Los animales duermen todos","La lluvia siempre comienza"},
                    0, "Muito bem! Amanhecer = amanecer, inicio del dia.",
                    "Amanhecer significa amanecer, el inicio del nuevo dia."));
                break;

            case PARIS:
                list.add(new NpcDialogue(
                    "Le Chaos",
                    "Enchanté de vous rencontrer! Cuando se dice esto?",
                    "(Saludo formal frances al conocer a alguien)",
                    new String[]{"Al conocer a alguien nuevo","Al despedirse para siempre","Al pedir la cuenta en un cafe","Al quejarse del clima"},
                    0, "Magnifique! Enchante = encantado de conocerle.",
                    "Enchante de vous rencontrer se dice al conocer a alguien."));
                list.add(new NpcDialogue(
                    "Le Chaos",
                    "Boulangerie + baguette + Bonjour = ?",
                    "(Escena tipica francesa de la manana)",
                    new String[]{"Panaderia francesa en la manana","Museum de arte en Paris","Cena elegante con amour","Torre Eiffel al atardecer"},
                    0, "Parfait! La escena clasica de Paris cada manana.",
                    "Boulangerie=panaderia, baguette=pan, Bonjour=buenos dias."));
                list.add(new NpcDialogue(
                    "Le Chaos",
                    "Pourquoi Paris s'appelle 'la Ville Lumiere'?",
                    "(Historia cultural de Paris)",
                    new String[]{"Por sus luces y su cultura brillante","Por el clima muy soleado","Por las lamparas de sus cafes","Por el color dorado de la Torre"},
                    0, "Tres bien! Paris es luz por su cultura y arte.",
                    "Paris es la Ciudad de la Luz por su cultura, arte e ilustracion."));
                list.add(new NpcDialogue(
                    "Le Chaos",
                    "Magnifique, amour, enchanté: estas palabras expresan...",
                    "(El espiritu de la lengua francesa)",
                    new String[]{"Belleza, amor y encanto","Ciencia y tecnologia","Comida y bebida unicamente","Historia medieval francesa"},
                    0, "Bravo! El frances es el idioma del amor y la belleza.",
                    "El frances expresa belleza, amor y encanto de forma unica."));
                break;

            case NINJA:
                list.add(new NpcDialogue(
                    "Shogun del Caos",
                    "Nana korobi ya oki — el proverbio japones significa...",
                    "(El proverbio mas famoso de Japon)",
                    new String[]{"Cae 7 veces, levantate 8","Trabaja duro sin descanso","Respeta siempre a tus mayores","Sé honesto en todo momento"},
                    0, "Sugoi! Nana korobi ya oki = perseverancia total.",
                    "Nana korobi ya oki = cae 7 veces, levantate 8. Persevera!"));
                list.add(new NpcDialogue(
                    "Shogun del Caos",
                    "Sakura + Ninjutsu + Katana: que tienen en comun?",
                    "(Cultura japonesa aprendida)",
                    new String[]{"Son simbolos centrales de la cultura japonesa","Son ingredientes de ramen","Son nombres de ninjas famosos","Son tipos de origami"},
                    0, "Hai! Los tres son iconos esenciales de Japon.",
                    "Sakura, ninjutsu y katana son simbolos centrales del Japon."));
                list.add(new NpcDialogue(
                    "Shogun del Caos",
                    "Arigatou gozaimasu vs Arigatou: cual es MAS formal?",
                    "(Niveles de formalidad japones)",
                    new String[]{"Arigatou gozaimasu","Arigatou simple","Son identicas","Ninguna es formal"},
                    0, "Hai! Gozaimasu agrega respeto y formalidad.",
                    "Arigatou gozaimasu es la forma muy formal. Arigatou es casual."));
                list.add(new NpcDialogue(
                    "Shogun del Caos",
                    "Un samurai lleva la katana como simbolo de su...",
                    "(El codigo del samurai — Bushido)",
                    new String[]{"Honor y alma del guerrero","Riqueza y poder economico","Edad y experiencia unicamente","Clan y familia solamente"},
                    0, "Sugoi! La katana representa el honor del samurai.",
                    "La katana es el alma y honor del samurai segun el Bushido."));
                break;
        }
        return list;
    }

    // ═══════════════════════════════════════════════════════════════════════
    // DIARIO DEL VIAJERO — FRASES CULTURALES
    // ═══════════════════════════════════════════════════════════════════════

    public static String getCulturalPhrase(World world) {
        switch (world) {
            case ANDEAN:
                return "Ama suwa, ama llulla, ama qhilla\n" +
                       "No robes, no mientas, no seas flojo\n\n" +
                       "Los tres principios sagrados\n" +
                       "del pueblo andino.";
            case BRITISH:
                return "Keep calm and carry on.\n\n" +
                       "Mantén la calma y sigue adelante.\n\n" +
                       "El espíritu británico\n" +
                       "ante cualquier dificultad.";
            case AMAZON:
                return "A natureza é nossa mãe.\n\n" +
                       "La naturaleza es nuestra madre.\n\n" +
                       "La sabiduría amazónica\n" +
                       "sobre la Tierra.";
            case PARIS:
                return "Vive la différence!\n\n" +
                       "¡Viva la diferencia!\n\n" +
                       "El espíritu francés\n" +
                       "que celebra la diversidad.";
            case NINJA:
                return "Nana korobi ya oki.\n\n" +
                       "Cae siete veces,\n" +
                       "levántate ocho.\n\n" +
                       "La perseverancia\n" +
                       "del espíritu ninja.";
            default: return "";
        }
    }

    // ═══════════════════════════════════════════════════════════════════════
    // CANCIONES Y RIMAS DEL MUNDO
    // ═══════════════════════════════════════════════════════════════════════

    public static String getWorldSong(World world) {
        switch (world) {
            case ANDEAN:
                return "~ Huayno Andino ~\n\n" +
                       "Inti, Inti, padre Sol\n" +
                       "ilumina nuestro llaqta.\n\n" +
                       "Pachamama, madre Tierra,\n" +
                       "abriga nuestro wasi.\n\n" +
                       "Mi sunqu late con yawar\n" +
                       "de los Andes para siempre.";
            case BRITISH:
                return "~ British Rhyme ~\n\n" +
                       "Rain, rain, go away,\n" +
                       "grab your brolly for the day!\n\n" +
                       "Join the queue, be a bloke,\n" +
                       "fancy tea? That's no joke!\n\n" +
                       "Cheers, mate! Brilliant day!\n" +
                       "British ways are here to stay.";
            case AMAZON:
                return "~ Cancao da Floresta ~\n\n" +
                       "A floresta canta, o rio danca,\n" +
                       "a borboleta voa sem parar.\n\n" +
                       "O jabuti avanca devagar,\n" +
                       "a chuva faz tudo florescer.\n\n" +
                       "Tenho saudade do amanhecer\n" +
                       "na floresta que e meu lar.";
            case PARIS:
                return "~ Chanson de Paris ~\n\n" +
                       "Bonjour, bonjour, Paris!\n" +
                       "L'amour est dans l'air ici.\n\n" +
                       "Merci pour la boulangerie,\n" +
                       "magnifique vie, magnifique vie!\n\n" +
                       "S'il vous plait, enchanté,\n" +
                       "Paris est la belle cité!";
            case NINJA:
                return "~ Haiku del Ninja ~\n\n" +
                       "Sakura chiru\n" +
                       "Las flores de cerezo caen...\n\n" +
                       "Ninja no kokoro\n" +
                       "El corazon del ninja late...\n\n" +
                       "Katana hikaru\n" +
                       "La espada brilla en la noche.\n\n" +
                       "Arigatou, sensei,\n" +
                       "sayonara, mata ne!";
            default: return "";
        }
    }
}
