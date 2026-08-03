package io.github.some_juego;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;

/**
 * ResultScreen — Pantalla de resultados tras completar una conversación/mundo.
 *
 * Muestra estrellas animadas, puntuación, aciertos, XP y monedas ganados.
 * Desde aquí el jugador vuelve al Mapa Mundial.
 */
public class ResultScreen implements Screen {

    // ── Paleta "Embajador Elegante" ──────────────────────────────────────────
    private static final Color BG    = new Color(0.08f, 0.10f, 0.16f, 1f);
    private static final Color WHITE = new Color(0.93f, 0.91f, 0.86f, 1f); // crema cálido
    private static final Color GOLD  = new Color(0.88f, 0.73f, 0.32f, 1f); // dorado antiguo
    private static final Color CYAN  = new Color(0.58f, 0.76f, 0.90f, 1f); // azul acero suave
    private static final Color GREEN = new Color(0.22f, 0.72f, 0.35f, 1f); // verde esmeralda

    private final EnglishAdventureGame game;
    private final LanguageData.World world;
    private final int stars;
    private final int score;
    private final int correct;
    private final int total;
    private final int xpGained;
    private final int coinsGained;

    private BitmapFont fontTitle, fontMed, fontSmall;
    private GlyphLayout layout;
    private Texture pixel;

    private float backBtnX, backBtnY, backBtnW, backBtnH;
    private float exitBtnX, exitBtnY, exitBtnW, exitBtnH;
    private float touchCooldown = 1.2f;
    private float starAnim = 0f;
    private Texture worldThumb;

    public ResultScreen(EnglishAdventureGame game, LanguageData.World world,
                        int stars, int score, int correct, int total,
                        int xpGained, int coinsGained) {
        this.game        = game;
        this.world       = world;
        this.stars       = stars;
        this.score       = score;
        this.correct     = correct;
        this.total       = total;
        this.xpGained    = xpGained;
        this.coinsGained = coinsGained;

        fontTitle = new BitmapFont(); fontTitle.getData().setScale(4.8f);
        fontMed   = new BitmapFont(); fontMed  .getData().setScale(3.6f);
        fontSmall = new BitmapFont(); fontSmall.getData().setScale(2.2f);
        layout    = new GlyphLayout();

        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE); pm.fill();
        pixel = new Texture(pm);
        pm.dispose();
        loadWorldThumb();
    }

    private void loadWorldThumb() {
        com.badlogic.gdx.utils.Array<LanguageData.VocabCard> vocab = LanguageData.getVocab(world);
        if (vocab.size == 0) return;
        String key = world.id + "_"
                + vocab.get(0).word.toLowerCase().replaceAll("[^a-z0-9]", "_");
        String path = "images/vocab/" + key + ".png";
        try {
            if (Gdx.files.internal(path).exists()) {
                worldThumb = new Texture(Gdx.files.internal(path));
                worldThumb.setFilter(
                        Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            }
        } catch (Exception e) { worldThumb = null; }
    }

    @Override
    public void show() { touchCooldown = 1.2f; starAnim = 0f; }

    @Override
    public void render(float delta) {
        if (touchCooldown > 0) touchCooldown -= delta;
        starAnim += delta;

        int sw = Gdx.graphics.getWidth();
        int sh = Gdx.graphics.getHeight();

        BgRenderer.clear();

        float cx     = sw / 2f;
        float margin = sw * 0.06f;

        game.batch.begin();
        BgRenderer.draw(game.batch);

        // ── Mensaje principal ─────────────────────────────────────────────
        String resultMsg = stars >= 3 ? "Dominio total!"
                         : stars == 2 ? "Bien hecho!"
                         : "Completado!";
        fontTitle.setColor(stars >= 3 ? GOLD : stars == 2 ? CYAN : WHITE);
        layout.setText(fontTitle, resultMsg);
        float rScale = 1f;
        if (layout.width > sw - margin * 2) rScale = (sw - margin * 2) / layout.width;
        fontTitle.getData().setScale(3.2f * rScale);
        layout.setText(fontTitle, resultMsg);
        float rMsgX = cx - layout.width / 2f;
        float rMsgY = sh * 0.90f;
        fontTitle.draw(game.batch, resultMsg, rMsgX + 1.5f, rMsgY); // negrita
        fontTitle.draw(game.batch, resultMsg, rMsgX, rMsgY);
        fontTitle.getData().setScale(4.2f);

        // ── Nombre del mundo ─────────────────────────────────────────────
        fontMed.setColor(world.accentColor);
        String worldStr = world.displayName + " - " + world.language;
        layout.setText(fontMed, worldStr);
        float wScale = 1f;
        if (layout.width > sw - margin * 2) wScale = (sw - margin * 2) / layout.width;
        fontMed.getData().setScale(3.0f * wScale);
        layout.setText(fontMed, worldStr);
        fontMed.draw(game.batch, worldStr, cx - layout.width / 2f, sh * 0.80f);
        fontMed.getData().setScale(3.0f);

        // ── Imagen del mundo ─────────────────────────────────────────────
        if (worldThumb != null) {
            float imgSize = sh * 0.12f;
            float imgX    = cx - imgSize / 2f;
            float imgY    = sh * 0.825f - imgSize / 2f;
            float pulse   = 1f + (float) Math.sin(starAnim * 1.8f) * 0.04f;
            float pSize   = imgSize * pulse;
            game.batch.setColor(1f, 1f, 1f, 0.92f);
            game.batch.draw(worldThumb,
                    cx - pSize / 2f, imgY - (pSize - imgSize) / 2f, pSize, pSize);
            game.batch.setColor(WHITE);
        }

        // ── Estrellas animadas ────────────────────────────────────────────
        float starY = sh * 0.69f;
        float starSpacing = sw * 0.22f;
        fontTitle.getData().setScale(6.0f);
        for (int i = 0; i < 3; i++) {
            boolean earned = i < stars;
            float delay = i * 0.35f;
            float progress = starAnim - delay;
            float alpha = earned ? Math.min(1f, progress * 2.5f) : 0.22f;
            if (alpha < 0f) alpha = 0f;
            float pulse = earned && progress > 0.4f
                    ? 1f + (float) Math.sin(starAnim * 3.0 + i * 1.2) * 0.07f
                    : 1f;
            fontTitle.getData().setScale(5.0f * pulse);
            Color sc = earned ? GOLD : new Color(0.35f, 0.35f, 0.35f, 1f);
            fontTitle.setColor(sc.r, sc.g, sc.b, alpha);
            String starCh = earned ? "*" : ".";
            layout.setText(fontTitle, starCh);
            float sx = cx + (i - 1) * starSpacing - layout.width / 2f;
            fontTitle.draw(game.batch, starCh, sx, starY);
        }
        fontTitle.getData().setScale(4.2f);
        fontTitle.setColor(WHITE);

        // ── Leyenda de estrellas ──────────────────────────────────────────
        fontSmall.setColor(new Color(0.6f, 0.6f, 0.6f, 1f));
        String legend = "* Vocab   ** Conversacion   *** Dominio";
        layout.setText(fontSmall, legend);
        float legScale = 1f;
        if (layout.width > sw - margin * 2) {
            legScale = (sw - margin * 2) / layout.width;
            fontSmall.getData().setScale(2.3f * legScale);
            layout.setText(fontSmall, legend);
        }
        fontSmall.draw(game.batch, legend, cx - layout.width / 2f, sh * 0.55f);
        fontSmall.getData().setScale(2.3f);

        // ── Estadísticas ──────────────────────────────────────────────────
        float statY  = sh * 0.46f;
        float lineH  = sh * 0.068f;

        fontMed.setColor(WHITE);
        String scoreStr = "Puntuacion: " + score;
        layout.setText(fontMed, scoreStr);
        fontMed.draw(game.batch, scoreStr, cx - layout.width / 2f, statY);

        fontMed.setColor(CYAN);
        String accStr = "Aciertos: " + correct + " / " + total;
        layout.setText(fontMed, accStr);
        fontMed.draw(game.batch, accStr, cx - layout.width / 2f, statY - lineH);

        fontMed.setColor(GREEN);
        String xpStr = "+" + xpGained + " XP   +" + coinsGained + " monedas";
        layout.setText(fontMed, xpStr);
        fontMed.draw(game.batch, xpStr, cx - layout.width / 2f, statY - lineH * 2f);

        // ── Estado del traductor ──────────────────────────────────────────
        fontSmall.setColor(new Color(0.70f, 0.70f, 0.70f, 1f));
        String transStr = "Traductor: " + game.playerData.translatorRepair
                + "% - " + game.playerData.getTranslatorTitle();
        layout.setText(fontSmall, transStr);
        float tScale = 1f;
        if (layout.width > sw - margin * 2) {
            tScale = (sw - margin * 2) / layout.width;
            fontSmall.getData().setScale(2.3f * tScale);
            layout.setText(fontSmall, transStr);
        }
        fontSmall.draw(game.batch, transStr, cx - layout.width / 2f, statY - lineH * 3.2f);
        fontSmall.getData().setScale(2.3f);

        // ── Botón Salir ───────────────────────────────────────────────────
        exitBtnW = sw * 0.34f; exitBtnH = sh * 0.065f;
        exitBtnX = margin;
        exitBtnY = sh * 0.005f;
        game.batch.setColor(new Color(0.45f, 0.05f, 0.05f, 1f));
        game.batch.draw(pixel, exitBtnX, exitBtnY, exitBtnW, exitBtnH);
        game.batch.setColor(WHITE);
        fontSmall.setColor(WHITE);
        String exitLabel = "Salir del Juego";
        layout.setText(fontSmall, exitLabel);
        float exS = 1f;
        if (layout.width > exitBtnW - 8f) { exS = (exitBtnW - 8f) / layout.width; fontSmall.getData().setScale(2.3f * exS); layout.setText(fontSmall, exitLabel); }
        fontSmall.draw(game.batch, exitLabel,
                exitBtnX + (exitBtnW - layout.width) / 2f, exitBtnY + exitBtnH * 0.65f);
        fontSmall.getData().setScale(2.3f);

        // ── Botón Volver al Mapa ──────────────────────────────────────────
        backBtnW = sw * 0.52f; backBtnH = sh * 0.082f;
        backBtnX = sw - margin - backBtnW;
        backBtnY = sh * 0.07f;

        float bgR = Math.min(1f, world.bgColor.r + 0.12f);
        float bgG = Math.min(1f, world.bgColor.g + 0.12f);
        float bgB = Math.min(1f, world.bgColor.b + 0.12f);
        game.batch.setColor(bgR, bgG, bgB, 1f);
        game.batch.draw(pixel, backBtnX, backBtnY, backBtnW, backBtnH);

        // Borde de acento
        float b = 2.5f;
        game.batch.setColor(world.accentColor);
        game.batch.draw(pixel, backBtnX - b, backBtnY - b,     backBtnW + b * 2, b);
        game.batch.draw(pixel, backBtnX - b, backBtnY + backBtnH, backBtnW + b * 2, b);
        game.batch.draw(pixel, backBtnX - b, backBtnY,          b, backBtnH);
        game.batch.draw(pixel, backBtnX + backBtnW, backBtnY,   b, backBtnH);
        game.batch.setColor(WHITE);

        fontMed.setColor(WHITE);
        String backLabel = "Volver al Mapa Mundial";
        layout.setText(fontMed, backLabel);
        float btnScale = 1f;
        if (layout.width > backBtnW - 20f) {
            btnScale = (backBtnW - 20f) / layout.width;
            fontMed.getData().setScale(3.0f * btnScale);
            layout.setText(fontMed, backLabel);
        }
        fontMed.draw(game.batch, backLabel,
                backBtnX + (backBtnW - layout.width) / 2f,
                backBtnY + backBtnH * 0.65f);
        fontMed.getData().setScale(3.0f);

        // ── Pista para continuar ──────────────────────────────────────────
        if (touchCooldown <= 0) {
            fontSmall.setColor(new Color(0.45f, 0.45f, 0.55f, 1f));
            String hint = "Toca el boton para continuar";
            layout.setText(fontSmall, hint);
            fontSmall.draw(game.batch, hint, cx - layout.width / 2f, sh * 0.025f);
        }

        game.batch.end();

        // ── Input ─────────────────────────────────────────────────────────
        if (touchCooldown > 0) return;

        if (Gdx.input.justTouched()) {
            float tx = Gdx.input.getX();
            float ty = sh - Gdx.input.getY();
            if (tx >= backBtnX && tx <= backBtnX + backBtnW
             && ty >= backBtnY && ty <= backBtnY + backBtnH) {
                game.setScreen(new WorldMapScreen(game));
                return;
            }
            if (tx >= exitBtnX && tx <= exitBtnX + exitBtnW
             && ty >= exitBtnY && ty <= exitBtnY + exitBtnH) {
                Gdx.app.exit();
                return;
            }
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)
         || Gdx.input.isKeyJustPressed(Input.Keys.BACK)) {
            game.setScreen(new WorldMapScreen(game));
        }
    }

    @Override public void resize(int w, int h) {}
    @Override public void hide()   {}
    @Override public void pause()  {}
    @Override public void resume() {}

    @Override
    public void dispose() {
        fontTitle.dispose();
        fontMed.dispose();
        fontSmall.dispose();
        if (pixel != null) pixel.dispose();
        if (worldThumb != null) worldThumb.dispose();
    }
}
