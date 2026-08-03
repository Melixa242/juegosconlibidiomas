package io.github.some_juego;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;

/** SplashScreen — Pantalla de bienvenida con imagen splash. Toca para continuar. */
public class SplashScreen implements Screen {
    protected final EnglishAdventureGame game;
    private Texture splashTexture;

    public SplashScreen(EnglishAdventureGame game) {
        this.game = game;
    }

    @Override
    public void render(float delta) {
        // Color de fondo gris
        Gdx.gl.glClearColor(0.22f, 0.22f, 0.22f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        // Dibujar la imagen del splash si existe
        if (splashTexture != null) {
            float vw = Gdx.graphics.getWidth();
            float vh = Gdx.graphics.getHeight();
            float iw = splashTexture.getWidth();
            float ih = splashTexture.getHeight();
            float scale = Math.min(vw / iw, vh / ih);
            float drawW = iw * scale;
            float drawH = ih * scale;
            float x = (vw - drawW) / 2f;
            float y = (vh - drawH) / 2f;

            game.batch.begin();
            game.batch.draw(splashTexture, x, y, drawW, drawH);
            game.batch.end();
        }

        // Detectar toque o clic para ir a la selección de jugadores
        if (Gdx.input.isTouched() || Gdx.input.isKeyJustPressed(Input.Keys.ANY_KEY)) {
            AudioManager.playClick();
            game.setScreen(new LoginScreen(game));
        }
    }

    @Override public void resize(int w, int h) {}
    @Override
    public void show() {
        // Buscar splash en todas las ubicaciones posibles
        String[] candidates = new String[] {
            "images/splash.jpg",
            "images/splash.png",
            "images/vocab/splash.jpg",
            "images/vocab/splash.png",
            "splash.jpg",
            "splash.png"
        };
        splashTexture = null;
        for (String p : candidates) {
            try {
                if (Gdx.files.internal(p).exists()) {
                    splashTexture = new Texture(Gdx.files.internal(p));
                    Gdx.app.log("SplashScreen", "Splash cargado: " + p);
                    break;
                }
            } catch (Exception e) {
                Gdx.app.error("SplashScreen", "Error al cargar: " + p, e);
            }
        }
        if (splashTexture == null) {
            Gdx.app.log("SplashScreen", "No se encontró imagen splash.");
        }
        AudioManager.playMusic("menu");
    }

    @Override public void hide() {}
    @Override public void pause() {}
    @Override public void resume() {}
    @Override
    public void dispose() {
        if (splashTexture != null) splashTexture.dispose();
    }
}

