package io.github.some_juego;

/**
 * PlayerData — Modelo del jugador. Persistido via SaveManager.
 *
 * NUEVO (Embajador del Mundo):
 *   worldStars[5]       — estrellas ganadas por mundo (0-3)
 *   worldWordsLearned[5]— palabras aprendidas por mundo
 *   translatorRepair    — porcentaje de reparación del traductor (0-100)
 */
public class PlayerData {

    // ── Datos base ───────────────────────────────────────────────────────────
    public String name       = "Embajador";
    public int    level      = 1;
    public int    xp         = 0;
    public int    coins      = 50;
    public int    streakDays = 0;
    public String lastLogin  = "";

    // ── Progreso por mundo (índices: 0=Andean, 1=British, 2=Amazon, 3=Paris, 4=Ninja) ──
    /** Estrellas ganadas en cada mundo (0 = no visitado, 1-3 = progreso). */
    public int[] worldStars       = new int[5];
    /** Palabras de vocabulario aprendidas en cada mundo. */
    public int[] worldWordsLearned = new int[5];

    // ── Traductor roto (se repara conforme aprendes palabras) ───────────────
    /**
     * 0   = traductor completamente roto (inicio del juego)
     * 100 = traductor totalmente reparado (maestro de idiomas)
     * Sube ~3 puntos por cada palabra nueva aprendida en cualquier idioma.
     */
    public int translatorRepair = 0;

    // ── XP y nivel ──────────────────────────────────────────────────────────

    public int getXpForNextLevel() { return level * 100; }

    /** @return true si subió de nivel */
    public boolean addXP(int amount) {
        xp += amount;
        if (xp >= getXpForNextLevel() && level < 25) {
            xp -= getXpForNextLevel();
            level++;
            return true;
        }
        return false;
    }

    public void addCoins(int a) { coins += a; }

    public boolean spendCoins(int a) {
        if (coins >= a) { coins -= a; return true; }
        return false;
    }

    // ── Título del jugador ───────────────────────────────────────────────────

    public String getLevelTitle() {
        if (level <= 4)  return "Novato";
        if (level <= 9)  return "Aprendiz";
        if (level <= 14) return "Explorador";
        if (level <= 19) return "Erudito";
        if (level <= 24) return "Maestro";
        return "Leyenda";
    }

    // ── Título del traductor ─────────────────────────────────────────────────

    public String getTranslatorTitle() {
        if (translatorRepair < 10)  return "Roto";
        if (translatorRepair < 30)  return "Dañado";
        if (translatorRepair < 55)  return "Parcial";
        if (translatorRepair < 80)  return "Casi listo";
        if (translatorRepair < 100) return "Casi perfecto";
        return "Reparado";
    }

    // ── Progreso de palabras ─────────────────────────────────────────────────

    /**
     * Registra una nueva palabra aprendida en el mundo dado.
     * Actualiza el contador del mundo y repara levemente el traductor.
     */
    public void learnWord(int worldIndex) {
        if (worldIndex < 0 || worldIndex >= 5) return;
        worldWordsLearned[worldIndex]++;
        translatorRepair = Math.min(100, translatorRepair + 3);
    }

    /** Total de palabras aprendidas en todos los mundos. */
    public int totalWordsLearned() {
        int total = 0;
        for (int n : worldWordsLearned) total += n;
        return total;
    }

    /** Total de estrellas en todos los mundos (máximo 15). */
    public int totalStars() {
        int total = 0;
        for (int s : worldStars) total += s;
        return total;
    }

    // ── Gemas del Idioma (se obtienen al vencer al Jefe de cada mundo) ──────
    /** true = gema obtenida en ese mundo (0=Andean … 4=Ninja). */
    public boolean[] gemsCollected = new boolean[5];

    public int totalGems() {
        int n = 0;
        for (boolean g : gemsCollected) if (g) n++;
        return n;
    }

    public boolean hasGem(int worldIndex) {
        return worldIndex >= 0 && worldIndex < 5 && gemsCollected[worldIndex];
    }

    // ── Estrellas por mundo ──────────────────────────────────────────────────

    /**
     * Actualiza las estrellas de un mundo solo si la nueva puntuación es mayor.
     * También actualiza automáticamente el nivel de estrella basado en la actividad:
     *   - Si tienen palabras aprendidas  → al menos 1 estrella
     *   - Si completaron conversaciones  → 2 estrellas
     *   - Si dominan vocabulario y conv. → 3 estrellas
     */
    public void setWorldStars(int worldIndex, int stars) {
        if (worldIndex < 0 || worldIndex >= 5) return;
        if (stars > worldStars[worldIndex]) {
            worldStars[worldIndex] = Math.min(3, stars);
        }
    }

    // ── Mapa de islas: niveles internos (4 por isla, bitmask) ───────────────
    /** Bit n = nivel (n+1) completado. Índices 0-3 (Nivel 1 a 4). */
    public int[] worldLevelsMask = new int[5];

    public boolean isLevelDone(int worldIndex, int levelIndex) {
        if (worldIndex < 0 || worldIndex >= 5) return false;
        return (worldLevelsMask[worldIndex] & (1 << levelIndex)) != 0;
    }

    public void markLevelDone(int worldIndex, int levelIndex) {
        if (worldIndex < 0 || worldIndex >= 5) return;
        worldLevelsMask[worldIndex] |= (1 << levelIndex);
    }

    public int levelsCompletedCount(int worldIndex) {
        if (worldIndex < 0 || worldIndex >= 5) return 0;
        return Integer.bitCount(worldLevelsMask[worldIndex]);
    }

    /**
     * Un nivel interno k (0-based) se puede jugar si es el nivel 0 de la isla
     * o si el nivel anterior ya está completado (progresión lineal dentro de la isla).
     */
    public boolean isLevelPlayable(int worldIndex, int levelIndex) {
        if (levelIndex <= 0) return true;
        return isLevelDone(worldIndex, levelIndex - 1);
    }

    /**
     * El puente hacia la isla siguiente se desbloquea al aprender el 80% de las
     * palabras de la isla anterior (48 de 60). La primera isla (índice 0) siempre
     * está desbloqueada.
     */
    public boolean isWorldUnlocked(int worldIndex) {
        if (worldIndex <= 0) return true;
        int prev = worldIndex - 1;
        return worldWordsLearned[prev] >= (int) (0.8f * LanguageData.WORDS_PER_LEVEL
                * LanguageData.LEVELS_PER_ISLAND);
    }
}
