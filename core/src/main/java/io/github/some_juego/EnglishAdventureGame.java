package io.github.some_juego;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import io.github.some_juego.SplashScreen;
// PlayerData and SaveManager are in the same package; no import required.

/** English Adventure — Clase principal. */
public class EnglishAdventureGame extends Game {
    public SpriteBatch batch;
    public AssetManager assets;
    public PlayerData playerData;
    /** Voz de pronunciación. Los launchers de cada plataforma pueden reemplazarla
     *  antes de llamar a initialize() (ver AndroidLauncher). Por defecto no habla. */
    public TtsService tts = new NullTtsService();

    @Override
    public void create() {
        batch = new SpriteBatch();
        assets = new AssetManager();
        playerData = new PlayerData();
        BgRenderer.load();
        setScreen(new SplashScreen(this));
    }

    @Override public void render() { super.render(); }

    @Override
    public void dispose() {
        batch.dispose();
        assets.dispose();
        AudioManager.dispose();
        BgRenderer.dispose();
    }
}
