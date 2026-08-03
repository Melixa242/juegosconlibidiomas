package io.github.some_juego;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/**
 * BgRenderer — Dibuja la imagen de fondo del juego en toda la pantalla.
 * Carga la textura una sola vez y la reutiliza en todas las vistas.
 *
 * Uso en cada Screen:
 *   BgRenderer.draw(game.batch);   // antes de dibujar la UI
 *   BgRenderer.dispose();          // en EnglishAdventureGame.dispose()
 */
public class BgRenderer {

    private static Texture bg = null;
    private static boolean tried = false;

    private static final String[] CANDIDATES = {
        "images/fondo_vista.png",
        "images/vocab/fondo_vista.png",
        "images/fondo_vist.png",
        "images/vocab/fondo_vist.png",
        "fondo_vista.png"
    };

    /** Carga la textura si aún no está cargada. */
    public static void load() {
        if (tried) return;
        tried = true;
        for (String path : CANDIDATES) {
            try {
                if (Gdx.files.internal(path).exists()) {
                    bg = new Texture(Gdx.files.internal(path));
                    bg.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
                    Gdx.app.log("BgRenderer", "Fondo cargado: " + path);
                    return;
                }
            } catch (Exception e) {
                Gdx.app.error("BgRenderer", "Error al cargar: " + path, e);
            }
        }
        Gdx.app.log("BgRenderer", "No se encontro fondo_vista.png");
    }

    /**
     * Limpia la pantalla con blanco y dibuja la imagen de fondo estirada.
     * Llama antes de game.batch.begin().
     */
    public static void clear() {
        Gdx.gl.glClearColor(1f, 1f, 1f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
    }

    /**
     * Dibuja la imagen de fondo ocupando toda la pantalla.
     * Debe llamarse dentro de batch.begin() / batch.end().
     */
    public static void draw(SpriteBatch batch) {
        if (!tried) load();
        if (bg == null) return;
        float w = Gdx.graphics.getWidth();
        float h = Gdx.graphics.getHeight();
        batch.setColor(1f, 1f, 1f, 1f);
        batch.draw(bg, 0, 0, w, h);
    }

    /** Liberar memoria. Llamar desde EnglishAdventureGame.dispose(). */
    public static void dispose() {
        if (bg != null) { bg.dispose(); bg = null; }
        tried = false;
    }
}