package io.github.some_juego;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;

/**
 * AudioManager — Gestión centralizada de sonidos y música.
 *
 * Los archivos están en:
 *   assets/images/sounds/  → efectos de sonido (.ogg)
 *   assets/images/music/   → música de fondo (.ogg)
 *
 * Uso:
 *   AudioManager.playCorrect();
 *   AudioManager.playMusic("andean");
 *   AudioManager.stopMusic();
 *   AudioManager.dispose();  // en EnglishAdventureGame.dispose()
 */
public class AudioManager {

    // ── Rutas base (donde están los archivos reales) ──────────────────────────
    private static final String SFX_PATH   = "images/sounds/";
    private static final String MUSIC_PATH = "images/music/";

    // ── Efectos de sonido (carga lazy) ────────────────────────────────────────
    private static Sound sCorrect;
    private static Sound sWrong;
    private static Sound sClick;
    private static Sound sGem;
    private static Sound sLevelUp;
    private static Sound sTimeout;

    // ── Música actual ─────────────────────────────────────────────────────────
    private static Music currentMusic;
    private static String currentMusicKey = "";

    // ── Volumen global ────────────────────────────────────────────────────────
    private static float sfxVolume   = 1.0f;
    private static float musicVolume = 0.60f;
    private static boolean muted     = false;

    // ═════════════════════════════════════════════════════════════════════════
    // EFECTOS DE SONIDO
    // ═════════════════════════════════════════════════════════════════════════

    public static void playCorrect() {
        if (muted) return;
        if (sCorrect == null) sCorrect = loadSound("correct.ogg");
        if (sCorrect != null) sCorrect.play(sfxVolume);
    }

    public static void playWrong() {
        if (muted) return;
        if (sWrong == null) sWrong = loadSound("wrong.ogg");
        if (sWrong != null) sWrong.play(sfxVolume);
    }

    public static void playClick() {
        if (muted) return;
        if (sClick == null) sClick = loadSound("click.ogg");
        if (sClick != null) sClick.play(sfxVolume * 0.7f);
    }

    public static void playGem() {
        if (muted) return;
        if (sGem == null) sGem = loadSound("gem.ogg");
        if (sGem != null) sGem.play(sfxVolume);
    }

    public static void playLevelUp() {
        if (muted) return;
        if (sLevelUp == null) sLevelUp = loadSound("levelup.ogg");
        if (sLevelUp != null) sLevelUp.play(sfxVolume);
    }

    public static void playTimeout() {
        if (muted) return;
        if (sTimeout == null) sTimeout = loadSound("timeout.ogg");
        if (sTimeout != null) sTimeout.play(sfxVolume);
    }

    // ═════════════════════════════════════════════════════════════════════════
    // MÚSICA
    // Claves válidas: "menu", "andean", "british", "amazon", "paris", "ninja", "boss"
    // ═════════════════════════════════════════════════════════════════════════

    public static void playMusic(String key) {
        if (key.equals(currentMusicKey) && currentMusic != null && currentMusic.isPlaying()) return;

        stopMusic();
        currentMusicKey = key;
        String file = MUSIC_PATH + key + "_theme.ogg";
        try {
            if (Gdx.files.internal(file).exists()) {
                currentMusic = Gdx.audio.newMusic(Gdx.files.internal(file));
                currentMusic.setLooping(true);
                currentMusic.setVolume(muted ? 0f : musicVolume);
                currentMusic.play();
            }
        } catch (Exception e) {
            Gdx.app.error("AudioManager", "No se pudo cargar música: " + file, e);
            currentMusic = null;
        }
    }


    /** Reproduce la música del mundo según el World enum. */
    public static void playWorldMusic(LanguageData.World world) {
        playMusic(world.id);
    }

    public static void stopMusic() {
        if (currentMusic != null) {
            currentMusic.stop();
            currentMusic.dispose();
            currentMusic = null;
        }
        currentMusicKey = "";
    }

    public static void pauseMusic() {
        if (currentMusic != null && currentMusic.isPlaying()) currentMusic.pause();
    }

    public static void resumeMusic() {
        if (currentMusic != null && !currentMusic.isPlaying() && !muted) currentMusic.play();
    }

    // ═════════════════════════════════════════════════════════════════════════
    // VOLUMEN Y MUTE
    // ═════════════════════════════════════════════════════════════════════════

    public static void setMusicVolume(float v) {
        musicVolume = Math.max(0f, Math.min(1f, v));
        if (currentMusic != null) currentMusic.setVolume(muted ? 0f : musicVolume);
    }

    public static void setSfxVolume(float v) {
        sfxVolume = Math.max(0f, Math.min(1f, v));
    }

    public static void toggleMute() {
        muted = !muted;
        if (currentMusic != null) currentMusic.setVolume(muted ? 0f : musicVolume);
    }

    public static boolean isMuted() { return muted; }

    // ═════════════════════════════════════════════════════════════════════════
    // CICLO DE VIDA
    // ═════════════════════════════════════════════════════════════════════════

    /** Llamar desde EnglishAdventureGame.dispose() */
    public static void dispose() {
        stopMusic();
        if (sCorrect  != null) { sCorrect.dispose();  sCorrect  = null; }
        if (sWrong    != null) { sWrong.dispose();     sWrong    = null; }
        if (sClick    != null) { sClick.dispose();     sClick    = null; }
        if (sGem      != null) { sGem.dispose();       sGem      = null; }
        if (sLevelUp  != null) { sLevelUp.dispose();   sLevelUp  = null; }
        if (sTimeout  != null) { sTimeout.dispose();   sTimeout  = null; }
    }

    // ─────────────────────────────────────────────────────────────────────────

    private static Sound loadSound(String filename) {
        String path = SFX_PATH + filename;
        try {
            if (Gdx.files.internal(path).exists()) {
                return Gdx.audio.newSound(Gdx.files.internal(path));
            } else {
                Gdx.app.log("AudioManager", "Sonido no encontrado: " + path);
            }
        } catch (Exception e) {
            Gdx.app.error("AudioManager", "Error al cargar sonido: " + path, e);
        }
        return null;
    }
}
