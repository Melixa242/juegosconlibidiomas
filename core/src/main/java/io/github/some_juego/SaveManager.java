package io.github.some_juego;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.utils.Array;

/**
 * SaveManager — Guarda y carga progreso con soporte de múltiples perfiles.
 *
 * Cada jugador tiene su propio espacio de preferencias:
 *   "ambassador_save_<nombre_normalizado>"
 *
 * Uso:
 *   SaveManager.setCurrentPlayer("Juan");   // activar perfil
 *   SaveManager.loadPlayer();               // carga datos de Juan
 *   SaveManager.savePlayer(data);           // guarda datos de Juan
 */
public class SaveManager {

    // Espacio global donde se guardan los nombres de perfil
    private static final String GLOBAL_PREF = "ambassador_global";

    // Espacio del jugador activo (cambia con setCurrentPlayer)
    private static String PREF = "ambassador_save_default";

    // Nombre del jugador activo
    private static String currentPlayerName = null;

    // ═══════════════════════════════════════════════════════════════════════
    // GESTIÓN DE PERFILES
    // ═══════════════════════════════════════════════════════════════════════

    /** Activa el perfil del jugador con ese nombre. Todas las operaciones
     *  de save/load usarán su espacio de preferencias a partir de aquí. */
    public static void setCurrentPlayer(String name) {
        currentPlayerName = name;
        PREF = "ambassador_save_" + safeName(name);
    }

    public static String getCurrentPlayerName() { return currentPlayerName; }

    /** Lista de todos los nombres de perfil registrados. */
    public static Array<String> getProfileNames() {
        Preferences p = Gdx.app.getPreferences(GLOBAL_PREF);
        String raw = p.getString("profiles", "");
        Array<String> names = new Array<>();
        if (!raw.isEmpty()) {
            for (String n : raw.split("\\|")) {
                if (!n.trim().isEmpty()) names.add(n.trim());
            }
        }
        return names;
    }

    /** Registra un nuevo perfil en la lista global (no duplica). */
    public static void addProfile(String name) {
        if (name == null || name.trim().isEmpty()) return;
        Preferences p = Gdx.app.getPreferences(GLOBAL_PREF);
        String raw = p.getString("profiles", "");
        for (String n : raw.split("\\|")) {
            if (n.trim().equalsIgnoreCase(name.trim())) return; // ya existe
        }
        raw = raw.isEmpty() ? name.trim() : raw + "|" + name.trim();
        p.putString("profiles", raw);
        p.flush();
    }

    /** Elimina un perfil de la lista global y borra todos sus datos guardados. */
    public static void deleteProfile(String name) {
        Preferences global = Gdx.app.getPreferences(GLOBAL_PREF);
        String raw = global.getString("profiles", "");
        StringBuilder sb = new StringBuilder();
        for (String n : raw.split("\\|")) {
            if (!n.trim().isEmpty() && !n.trim().equalsIgnoreCase(name.trim())) {
                if (sb.length() > 0) sb.append("|");
                sb.append(n.trim());
            }
        }
        global.putString("profiles", sb.toString());
        global.flush();

        // Borrar los datos del perfil eliminado
        Preferences profilePrefs = Gdx.app.getPreferences("ambassador_save_" + safeName(name));
        profilePrefs.clear();
        profilePrefs.flush();
    }

    // ═══════════════════════════════════════════════════════════════════════
    // PLAYER SAVE / LOAD
    // ═══════════════════════════════════════════════════════════════════════

    public static void savePlayer(PlayerData d) {
        Preferences p = Gdx.app.getPreferences(PREF);
        p.putString ("name",             d.name);
        p.putInteger("level",            d.level);
        p.putInteger("xp",               d.xp);
        p.putInteger("coins",            d.coins);
        p.putInteger("streakDays",       d.streakDays);
        p.putString ("lastLogin",        d.lastLogin);
        p.putInteger("translatorRepair", d.translatorRepair);
        for (int i = 0; i < 5; i++) {
            p.putInteger("worldStars_"        + i, d.worldStars[i]);
            p.putInteger("worldWordsLearned_" + i, d.worldWordsLearned[i]);
            p.putBoolean("gem_"               + i, d.gemsCollected[i]);
            p.putInteger("worldLevelsMask_"   + i, d.worldLevelsMask[i]);
        }
        p.flush();
    }

    public static PlayerData loadPlayer() {
        Preferences p = Gdx.app.getPreferences(PREF);
        PlayerData d  = new PlayerData();
        d.name             = p.getString ("name",            currentPlayerName != null ? currentPlayerName : "Embajador");
        d.level            = p.getInteger("level",           1);
        d.xp               = p.getInteger("xp",             0);
        d.coins            = p.getInteger("coins",           50);
        d.streakDays       = p.getInteger("streakDays",      0);
        d.lastLogin        = p.getString ("lastLogin",       "");
        d.translatorRepair = p.getInteger("translatorRepair", 0);
        for (int i = 0; i < 5; i++) {
            d.worldStars[i]        = p.getInteger("worldStars_"        + i, 0);
            d.worldWordsLearned[i] = p.getInteger("worldWordsLearned_" + i, 0);
            d.gemsCollected[i]     = p.getBoolean("gem_"               + i, false);
            d.worldLevelsMask[i]   = p.getInteger("worldLevelsMask_"   + i, 0);
        }
        return d;
    }

    // ═══════════════════════════════════════════════════════════════════════
    // PROGRESO POR MUNDO
    // ═══════════════════════════════════════════════════════════════════════

    public static void saveWorldProgress(String worldId, int lvl, int stars, int score) {
        Preferences p = Gdx.app.getPreferences(PREF);
        String k = worldId + "_" + lvl;
        if (score > p.getInteger(k + "_score", 0)) {
            p.putInteger(k + "_score", score);
            p.putInteger(k + "_stars", stars);
            p.putBoolean(k + "_done",  true);
            p.flush();
        }
    }

    public static int getStars(String worldId, int lvl) {
        return Gdx.app.getPreferences(PREF)
                  .getInteger(worldId + "_" + lvl + "_stars", 0);
    }

    /** Mejor puntuación guardada para ese mundo. */
    public static int getBestScore(String worldId) {
        return Gdx.app.getPreferences(PREF)
                  .getInteger(worldId + "_1_score", 0);
    }

    // ═══════════════════════════════════════════════════════════════════════
    // PALABRAS APRENDIDAS
    // ═══════════════════════════════════════════════════════════════════════

    public static void saveLearnedWord(String worldId, int wordIndex) {
        Preferences p = Gdx.app.getPreferences(PREF);
        p.putBoolean("word_" + worldId + "_" + wordIndex, true);
        p.flush();
    }

    public static boolean isWordLearned(String worldId, int wordIndex) {
        return Gdx.app.getPreferences(PREF)
                  .getBoolean("word_" + worldId + "_" + wordIndex, false);
    }

    public static int countLearnedWords(String worldId, int totalWords) {
        Preferences p = Gdx.app.getPreferences(PREF);
        int count = 0;
        for (int i = 0; i < totalWords; i++) {
            if (p.getBoolean("word_" + worldId + "_" + i, false)) count++;
        }
        return count;
    }

    // ═══════════════════════════════════════════════════════════════════════
    // LOGROS
    // ═══════════════════════════════════════════════════════════════════════

    public static void saveAchievement(String key) {
        Preferences p = Gdx.app.getPreferences(PREF);
        p.putBoolean("ach_" + key, true);
        p.flush();
    }

    public static boolean hasAchievement(String key) {
        return Gdx.app.getPreferences(PREF).getBoolean("ach_" + key, false);
    }

    // ═══════════════════════════════════════════════════════════════════════
    // UTILIDAD
    // ═══════════════════════════════════════════════════════════════════════

    private static String safeName(String name) {
        return name.toLowerCase().replaceAll("[^a-z0-9]", "_");
    }
}