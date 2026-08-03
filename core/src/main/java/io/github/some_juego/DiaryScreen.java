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
 * DiaryScreen — Diario del Viajero.
 *
 * Muestra la frase cultural y la canción/poema de cada mundo.
 * Solo visible para mundos ya visitados (worldStars >= 1).
 * Los mundos sin visitar muestran "??? Aún no explorado".
 *
 * Navegación: botones < > para cambiar de mundo,
 * tabs "Frase" / "Canción" para cambiar de sección.
 */
public class DiaryScreen implements Screen {

    // ── Paleta "Embajador Elegante" ──────────────────────────────────────────
    private static final Color WHITE  = new Color(0.93f, 0.91f, 0.86f, 1f);
    private static final Color YELLOW = new Color(0.88f, 0.73f, 0.32f, 1f);
    private static final Color GRAY   = new Color(0.45f, 0.47f, 0.55f, 1f);
    private static final Color GREEN  = new Color(0.22f, 0.72f, 0.35f, 1f);

    // ── Estado ────────────────────────────────────────────────────────────────
    private int   worldIndex  = 0;
    private boolean showSong  = false; // false = frase cultural, true = canción

    // Botones de navegación
    private float prevBtnX, prevBtnY, prevBtnW, prevBtnH;
    private float nextBtnX, nextBtnY, nextBtnW, nextBtnH;
    private float phraseBtnX, phraseBtnY, phraseBtnW, phraseBtnH;
    private float songBtnX,   songBtnY,   songBtnW,   songBtnH;
    private float backBtnX,   backBtnY,   backBtnW,   backBtnH;

    // Scroll de contenido
    private float scrollY     = 0f;
    private float contentH    = 0f;
    private float lastTouchY  = -1f;

    // Thumbnail del mundo actual
    private Texture diaryThumb;
    private int loadedThumbWorld = -1;

    // ── Gráficos ──────────────────────────────────────────────────────────────
    private final EnglishAdventureGame game;
    private BitmapFont fontTitle, fontMed, fontSmall;
    private GlyphLayout layout;
    private Texture pixel;

    public DiaryScreen(EnglishAdventureGame game) {
        this.game = game;

        fontTitle = new BitmapFont(); fontTitle.getData().setScale(3.0f);
        fontMed   = new BitmapFont(); fontMed  .getData().setScale(2.5f);
        fontSmall = new BitmapFont(); fontSmall.getData().setScale(2.1f);
        layout    = new GlyphLayout();

        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE); pm.fill();
        pixel = new Texture(pm); pm.dispose();
    }

    // ── Screen ────────────────────────────────────────────────────────────────

    @Override
    public void render(float delta) {
        int sw = Gdx.graphics.getWidth();
        int sh = Gdx.graphics.getHeight();

        LanguageData.World world = LanguageData.World.values()[worldIndex];
        Color bg = world.bgColor;
        BgRenderer.clear();
        loadThumbForWorld(worldIndex);

        boolean visited = (game.playerData.worldStars[worldIndex] >= 1);
        float cx        = sw / 2f;
        float margin    = sw * 0.04f;

        // ── Layout dims ───────────────────────────────────────────────────────
        float headerH = sh * 0.13f;
        float tabsH   = sh * 0.08f;
        float navH    = sh * 0.09f;

        // Botones nav mundo < >
        prevBtnW = sw * 0.14f; prevBtnH = navH;
        nextBtnW = sw * 0.14f; nextBtnH = navH;
        prevBtnY = sh - headerH - navH;
        nextBtnY = prevBtnY;
        prevBtnX = margin;
        nextBtnX = sw - margin - nextBtnW;

        // Tabs
        float tabW = sw * 0.38f, tabH = tabsH;
        float tabY  = prevBtnY - tabH - 6f;
        phraseBtnX = margin;        phraseBtnY = tabY; phraseBtnW = tabW; phraseBtnH = tabH;
        songBtnX   = sw - margin - tabW; songBtnY = tabY; songBtnW = tabW; songBtnH = tabH;

        // Back button
        backBtnW = sw * 0.55f; backBtnH = sh * 0.08f;
        backBtnX = (sw - backBtnW) / 2f; backBtnY = margin;

        game.batch.begin();
        BgRenderer.draw(game.batch);

        // ── Encabezado ────────────────────────────────────────────────────────
        game.batch.setColor(world.bgColor.r * 0.4f, world.bgColor.g * 0.4f, world.bgColor.b * 0.4f, 1f);
        game.batch.draw(pixel, 0, sh - headerH, sw, headerH);
        game.batch.setColor(world.accentColor);
        game.batch.draw(pixel, 0, sh - headerH, sw, 3f);
        game.batch.setColor(WHITE);

        fontTitle.setColor(YELLOW);
        String titleTxt = "Diario del Viajero";
        layout.setText(fontTitle, titleTxt);
        float ts = 1f;
        if (layout.width > sw - 40f) { ts = (sw - 40f) / layout.width; fontTitle.getData().setScale(3.0f * ts); layout.setText(fontTitle, titleTxt); }
        fontTitle.draw(game.batch, titleTxt, cx - layout.width / 2f + 1.5f, sh - 20f);
        fontTitle.draw(game.batch, titleTxt, cx - layout.width / 2f, sh - 20f);
        fontTitle.getData().setScale(3.0f);

        // Nombre del mundo
        fontSmall.setColor(visited ? world.accentColor : GRAY);
        String worldName = world.displayName + " — " + world.language;
        layout.setText(fontSmall, worldName);
        fontSmall.draw(game.batch, worldName, cx - layout.width / 2f, sh - 62f);

        // ── Botones < > de mundo ──────────────────────────────────────────────
        game.batch.setColor(new Color(0.20f, 0.20f, 0.30f, 0.90f));
        game.batch.draw(pixel, prevBtnX, prevBtnY, prevBtnW, prevBtnH);
        game.batch.draw(pixel, nextBtnX, nextBtnY, nextBtnW, nextBtnH);
        game.batch.setColor(WHITE);
        fontMed.setColor(WHITE);
        layout.setText(fontMed, "<");
        fontMed.draw(game.batch, "<", prevBtnX + (prevBtnW - layout.width) / 2f, prevBtnY + prevBtnH * 0.65f);
        layout.setText(fontMed, ">");
        fontMed.draw(game.batch, ">", nextBtnX + (nextBtnW - layout.width) / 2f, nextBtnY + nextBtnH * 0.65f);

        // Imagen del mundo (centrada entre los botones < >)
        if (diaryThumb != null) {
            float imgSize = prevBtnH * 1.5f;
            float imgX    = cx - imgSize / 2f;
            float imgY    = prevBtnY + (prevBtnH - imgSize) / 2f;
            game.batch.setColor(1f, 1f, 1f, visited ? 0.92f : 0.30f);
            game.batch.draw(diaryThumb, imgX, imgY, imgSize, imgSize);
            game.batch.setColor(WHITE);
        }

        // Indicadores de mundo (5 puntos)
        float dotR = 7f, dotSpacing = dotR * 3f;
        float dotsStartX = cx - (LanguageData.World.values().length * dotSpacing) / 2f;
        float dotsY = prevBtnY + prevBtnH / 2f;
        for (int i = 0; i < LanguageData.World.values().length; i++) {
            Color dotColor = (i == worldIndex) ? YELLOW
                           : (game.playerData.worldStars[i] >= 1) ? GREEN : GRAY;
            game.batch.setColor(dotColor);
            game.batch.draw(pixel, dotsStartX + i * dotSpacing, dotsY - dotR, dotR * 2, dotR * 2);
        }
        game.batch.setColor(WHITE);

        // ── Tabs Frase / Canción ──────────────────────────────────────────────
        game.batch.setColor(!showSong ? world.accentColor : new Color(0.20f, 0.20f, 0.30f, 1f));
        game.batch.draw(pixel, phraseBtnX, phraseBtnY, phraseBtnW, phraseBtnH);
        game.batch.setColor(showSong ? world.accentColor : new Color(0.20f, 0.20f, 0.30f, 1f));
        game.batch.draw(pixel, songBtnX, songBtnY, songBtnW, songBtnH);
        game.batch.setColor(WHITE);

        fontSmall.setColor(!showSong ? WHITE : GRAY);
        String phraseLabel = "Frase Cultural";
        layout.setText(fontSmall, phraseLabel);
        fontSmall.draw(game.batch, phraseLabel,
                phraseBtnX + (phraseBtnW - layout.width) / 2f, phraseBtnY + phraseBtnH * 0.62f);

        fontSmall.setColor(showSong ? WHITE : GRAY);
        String songLabel = "Cancion/Poema";
        layout.setText(fontSmall, songLabel);
        fontSmall.draw(game.batch, songLabel,
                songBtnX + (songBtnW - layout.width) / 2f, songBtnY + songBtnH * 0.62f);

        // ── Contenido ─────────────────────────────────────────────────────────
        float contentTop  = tabY - 14f;
        float contentBot  = backBtnY + backBtnH + 14f;
        float contentZoneH = contentTop - contentBot;

        if (!visited) {
            // Mundo no visitado
            fontMed.setColor(GRAY);
            String locked = "??? Aun no explorado";
            layout.setText(fontMed, locked);
            float mly = contentBot + contentZoneH / 2f + 20f;
            fontMed.draw(game.batch, locked, cx - layout.width / 2f, mly);
            fontSmall.setColor(new Color(0.5f, 0.5f, 0.5f, 1f));
            String hint = "Visita " + world.displayName + " para desbloquear.";
            layout.setText(fontSmall, hint);
            fontSmall.draw(game.batch, hint, cx - layout.width / 2f, mly - 40f);
        } else {
            // Contenido desbloqueado
            String rawContent = showSong
                    ? LanguageData.getWorldSong(world)
                    : LanguageData.getCulturalPhrase(world);

            String[] lines = rawContent.split("\n");
            float lineH    = 54f;
            contentH       = lines.length * lineH + 20f;

            float drawY    = contentH < contentZoneH
                    ? (contentTop + contentBot) / 2f + contentH / 2f + scrollY
                    : contentTop + scrollY;

            for (String line : lines) {
                if (drawY < contentBot) { drawY -= lineH; continue; }
                if (drawY > contentTop + 20f) { drawY -= lineH; continue; }

                boolean isTitle   = line.startsWith("==") || line.startsWith("##");
                boolean isSection = line.startsWith("--");
                boolean isEmpty   = line.trim().isEmpty();

                if (isTitle) {
                    fontMed.setColor(world.accentColor);
                    String tl = line.replace("==", "").replace("##", "").trim();
                    layout.setText(fontMed, tl);
                    fontMed.draw(game.batch, tl, cx - layout.width / 2f, drawY);
                } else if (isSection) {
                    fontSmall.setColor(YELLOW);
                    String sl = line.replace("--", "").trim();
                    layout.setText(fontSmall, sl);
                    fontSmall.draw(game.batch, sl, cx - layout.width / 2f, drawY);
                } else if (!isEmpty) {
                    fontSmall.setColor(WHITE);
                    float lineScale = 1f;
                    layout.setText(fontSmall, line);
                    if (layout.width > sw - margin * 2) {
                        lineScale = (sw - margin * 2) / layout.width;
                        fontSmall.getData().setScale(2.1f * lineScale);
                        layout.setText(fontSmall, line);
                    }
                    fontSmall.draw(game.batch, line, margin, drawY);
                    fontSmall.getData().setScale(2.1f);
                }
                drawY -= lineH;
            }
        }

        // ── Botón volver ──────────────────────────────────────────────────────
        game.batch.setColor(new Color(0.30f, 0.10f, 0.50f, 1f));
        game.batch.draw(pixel, backBtnX, backBtnY, backBtnW, backBtnH);
        game.batch.setColor(WHITE);
        fontSmall.setColor(WHITE);
        layout.setText(fontSmall, "< Volver al Menú");
        fontSmall.draw(game.batch, "< Volver al Menú",
                backBtnX + (backBtnW - layout.width) / 2f, backBtnY + backBtnH * 0.62f);

        game.batch.end();

        // ── Input ─────────────────────────────────────────────────────────────
        handleInput(sh);
    }

    private void handleInput(int sh) {
        if (Gdx.input.justTouched()) {
            float tx = Gdx.input.getX();
            float ty = sh - Gdx.input.getY();
            lastTouchY = ty;

            // < mundo anterior
            if (tx >= prevBtnX && tx <= prevBtnX + prevBtnW
             && ty >= prevBtnY && ty <= prevBtnY + prevBtnH) {
                worldIndex = (worldIndex + LanguageData.World.values().length - 1)
                           % LanguageData.World.values().length;
                scrollY = 0f; return;
            }
            // > mundo siguiente
            if (tx >= nextBtnX && tx <= nextBtnX + nextBtnW
             && ty >= nextBtnY && ty <= nextBtnY + nextBtnH) {
                worldIndex = (worldIndex + 1) % LanguageData.World.values().length;
                scrollY = 0f; return;
            }
            // Tab Frase
            if (tx >= phraseBtnX && tx <= phraseBtnX + phraseBtnW
             && ty >= phraseBtnY && ty <= phraseBtnY + phraseBtnH) {
                showSong = false; scrollY = 0f; return;
            }
            // Tab Canción
            if (tx >= songBtnX && tx <= songBtnX + songBtnW
             && ty >= songBtnY && ty <= songBtnY + songBtnH) {
                showSong = true; scrollY = 0f; return;
            }
            // Volver
            if (tx >= backBtnX && tx <= backBtnX + backBtnW
             && ty >= backBtnY && ty <= backBtnY + backBtnH) {
                game.setScreen(new MainMenuScreen(game)); return;
            }
        }

        // Scroll táctil básico
        if (Gdx.input.isTouched()) {
            float ty = sh - Gdx.input.getY();
            if (lastTouchY >= 0f) {
                float dy = ty - lastTouchY;
                scrollY += dy;
                scrollY = Math.max(-(contentH - sh * 0.4f), Math.min(0f, scrollY));
            }
            lastTouchY = ty;
        } else {
            lastTouchY = -1f;
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.BACK)) {
            game.setScreen(new MainMenuScreen(game));
        }
    }

    @Override public void show()   { worldIndex = 0; showSong = false; scrollY = 0f; }
    @Override public void resize(int w, int h) {}
    @Override public void hide()   {}
    @Override public void pause()  {}
    @Override public void resume() {}

    private void loadThumbForWorld(int idx) {
        if (idx == loadedThumbWorld) return;
        if (diaryThumb != null) { diaryThumb.dispose(); diaryThumb = null; }
        LanguageData.World w = LanguageData.World.values()[idx];
        com.badlogic.gdx.utils.Array<LanguageData.VocabCard> vocab = LanguageData.getVocab(w);
        if (vocab.size == 0) { loadedThumbWorld = idx; return; }
        String key = w.id + "_"
                + vocab.get(0).word.toLowerCase().replaceAll("[^a-z0-9]", "_");
        String path = "images/vocab/" + key + ".png";
        try {
            if (Gdx.files.internal(path).exists()) {
                diaryThumb = new Texture(Gdx.files.internal(path));
                diaryThumb.setFilter(
                        Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            }
        } catch (Exception e) {
            diaryThumb = null;
        }
        loadedThumbWorld = idx;
    }

    @Override
    public void dispose() {
        fontTitle.dispose(); fontMed.dispose(); fontSmall.dispose();
        if (pixel != null) pixel.dispose();
        if (diaryThumb != null) diaryThumb.dispose();
    }
}