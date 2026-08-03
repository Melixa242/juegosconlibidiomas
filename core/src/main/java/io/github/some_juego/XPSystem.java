package io.github.some_juego;

import io.github.some_juego.PlayerData;

/** Lógica centralizada de XP, niveles, monedas y logros. */
public class XPSystem {
    public static final int XP_CORRECT   = 10;
    public static final int XP_LEVEL     = 25;
    public static final int XP_BATTLE    = 50;
    public static final int COINS_1STAR  = 15;
    public static final int COINS_2STARS = 25;
    public static final int COINS_3STARS = 50;
    public static final int COINS_STREAK = 100;

    public static int calcStars(int correct, int total) {
        float pct = (float) correct / total;
        if (pct >= 1f) return 3;
        if (pct >= 0.75f) return 2;
        if (pct >= 0.5f) return 1;
        return 0;
    }

    public static LevelResult grantReward(PlayerData p, int stars) {
        int xp    = XP_LEVEL + stars * 5;
        int coins = stars == 3 ? COINS_3STARS : stars == 2 ? COINS_2STARS : COINS_1STAR;
        boolean leveledUp = p.addXP(xp);
        p.addCoins(coins);
        io.github.some_juego.SaveManager.savePlayer(p);
        checkAchievements(p);
        return new LevelResult(xp, coins, leveledUp, stars);
    }

    public static void checkAchievements(PlayerData p) {
        if (p.level >= 1  && !io.github.some_juego.SaveManager.hasAchievement("first_word"))   io.github.some_juego.SaveManager.saveAchievement("first_word");
        if (p.level >= 5  && !io.github.some_juego.SaveManager.hasAchievement("apprentice"))   io.github.some_juego.SaveManager.saveAchievement("apprentice");
        if (p.level >= 25 && !io.github.some_juego.SaveManager.hasAchievement("lexia_legend")) io.github.some_juego.SaveManager.saveAchievement("lexia_legend");
    }

    public static class LevelResult {
        public final int xpGained, coinsGained, stars;
        public final boolean leveledUp;
        public LevelResult(int xp, int coins, boolean lvlUp, int stars) {
            xpGained = xp; coinsGained = coins; leveledUp = lvlUp; this.stars = stars;
        }
    }
}
