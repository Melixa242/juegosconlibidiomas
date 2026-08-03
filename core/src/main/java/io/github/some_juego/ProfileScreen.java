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
 * ProfileScreen — Perfil del Embajador del Mundo.
 *
 * Muestra:
 *   - Nombre, nivel y título del jugador
 *   - Estado del traductor roto (barra de reparación)
 *   - Progreso por idioma: estrellas (1-3) + palabras aprendidas
 *     ★ = vocabulario, ★★ = conversación, ★★★ = dominio total
 *   - Total de palabras aprendidas y monedas
 *   - XP actual y barra de progreso al siguiente nivel
 */
public class ProfileScreen implements Screen {

    // ── Paleta "Embajador Elegante" ──────────────────────────────────────────
    private static final Color BG     = new Color(0.08f, 0.10f, 0.16f, 1f);
    private static final Color WHITE  = new Color(0.93f, 0.91f, 0.86f, 1f); // crema cálido
    private static final Color YELLOW = new Color(0.88f, 0.73f, 0.32f, 1f); // dorado antiguo
    private static final Color GOLD   = new Color(0.88f, 0.73f, 0.32f, 1f); // dorado (mismo)
    private static final Color CYAN   = new Color(0.58f, 0.76f, 0.90f, 1f); // azul acero suave
    private static final Color GREEN  = new Color(0.22f, 0.72f, 0.35f, 1f); // verde esmeralda
    private static final Color RED    = new Color(0.75f, 0.12f, 0.12f, 1f); // rojo oscuro

    private final EnglishAdventureGame game;
    private final LanguageData.World[] worlds = LanguageData.World.values();

    private BitmapFont fontTitle, fontMed, fontSmall;
    private GlyphLayout layout;
    private Texture pixel;

    private float backBtnX, backBtnY, backBtnW, backBtnH;
    private float switchBtnX, switchBtnY, switchBtnW, switchBtnH;

    private Texture[] worldThumbs;

    public ProfileScreen(EnglishAdventureGame game) {
        this.game = game;

        fontTitle = new BitmapFont(); fontTitle.getData().setScale(3.8f);
        fontMed   = new BitmapFont(); fontMed  .getData().setScale(2.8f);
        fontSmall = new BitmapFont(); fontSmall.getData().setScale(2.2f);
        layout    = new GlyphLayout();

        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE); pm.fill();
        pixel = new Texture(pm);
        pm.dispose();
    }

    @Override public void show() { loadWorldThumbs(); }

    private void loadWorldThumbs() {
        if (worldThumbs != null) return;
        worldThumbs = new Texture[worlds.length];
        for (int i = 0; i < worlds.length; i++) {
            LanguageData.World w = worlds[i];
            com.badlogic.gdx.utils.Array<LanguageData.VocabCard> vocab = LanguageData.getVocab(w);
            if (vocab.size == 0) continue;
            String key = w.id + "_"
                    + vocab.get(0).word.toLowerCase().replaceAll("[^a-z0-9]", "_");
            String path = "images/vocab/" + key + ".png";
            try {
                if (Gdx.files.internal(path).exists()) {
                    worldThumbs[i] = new Texture(Gdx.files.internal(path));
                    worldThumbs[i].setFilter(
                            Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
                }
            } catch (Exception e) { worldThumbs[i] = null; }
        }
    }

    @Override
    public void render(float delta) {
        int sw = Gdx.graphics.getWidth();
        int sh = Gdx.graphics.getHeight();
        PlayerData p = game.playerData;

        BgRenderer.clear();

        float margin = sw * 0.05f;
        float cx     = sw / 2f;

        game.batch.begin();
        BgRenderer.draw(game.batch);

        // ── Título (negrita simulada) ─────────────────────────────────────
        fontTitle.setColor(YELLOW);
        String title = "Mi Perfil";
        layout.setText(fontTitle, title);
        float titleX = cx - layout.width / 2f;
        float titleY = sh - 75f;
        fontTitle.draw(game.batch, title, titleX + 1.5f, titleY); // negrita
        fontTitle.draw(game.batch, title, titleX, titleY);

        // ── Nombre y título ───────────────────────────────────────────────
        float curY = sh - 145f;
        fontMed.setColor(WHITE);
        String nameStr = p.name + "  —  " + p.getLevelTitle();
        layout.setText(fontMed, nameStr);
        fontMed.draw(game.batch, nameStr, cx - layout.width / 2f, curY);
        curY -= 50f;

        // ── Nivel + XP ────────────────────────────────────────────────────
        fontSmall.setColor(CYAN);
        String lvlStr = "Nivel " + p.level + "  |  " + p.xp + " / " + p.getXpForNextLevel() + " XP";
        layout.setText(fontSmall, lvlStr);
        fontSmall.draw(game.batch, lvlStr, cx - layout.width / 2f, curY);
        curY -= 36f;

        // Barra XP
        float barW = sw * 0.75f, barH = 20f;
        float barX = (sw - barW) / 2f;
        float xpPct = (float) p.xp / p.getXpForNextLevel();
        game.batch.setColor(new Color(0.18f, 0.18f, 0.18f, 1f));
        game.batch.draw(pixel, barX, curY - barH, barW, barH);
        game.batch.setColor(new Color(0.2f, 0.6f, 1f, 1f));
        game.batch.draw(pixel, barX, curY - barH, barW * xpPct, barH);
        game.batch.setColor(WHITE);
        curY -= barH + 26f;

        // ── Monedas y palabras ────────────────────────────────────────────
        fontSmall.setColor(GOLD);
        String statsStr = "Monedas: " + p.coins
                + "  |  Palabras totales: " + p.totalWordsLearned()
                + "  |  Estrellas: " + p.totalStars() + "/15";
        layout.setText(fontSmall, statsStr);
        float sScale = 1f;
        if (layout.width > sw - margin * 2) {
            sScale = (sw - margin * 2) / layout.width;
            fontSmall.getData().setScale(2.2f * sScale);
            layout.setText(fontSmall, statsStr);
        }
        fontSmall.draw(game.batch, statsStr, cx - layout.width / 2f, curY);
        fontSmall.getData().setScale(2.2f);
        curY -= 42f;

        // ── Separador ─────────────────────────────────────────────────────
        game.batch.setColor(new Color(0.3f, 0.3f, 0.5f, 1f));
        game.batch.draw(pixel, margin, curY - 2f, sw - margin * 2, 2f);
        game.batch.setColor(WHITE);
        curY -= 30f;

        // ── Traductor roto ────────────────────────────────────────────────
        fontMed.setColor(CYAN);
        String tTitle = "Traductor: " + p.getTranslatorTitle()
                + " (" + p.translatorRepair + "%)";
        layout.setText(fontMed, tTitle);
        fontMed.draw(game.batch, tTitle, cx - layout.width / 2f, curY);
        curY -= 40f;

        float tBarW = sw * 0.75f, tBarH = 24f;
        float tBarX = (sw - tBarW) / 2f;
        float tPct  = p.translatorRepair / 100f;
        Color tColor = tPct < 0.4f ? RED : tPct < 0.7f ? YELLOW : GREEN;
        game.batch.setColor(new Color(0.18f, 0.18f, 0.18f, 1f));
        game.batch.draw(pixel, tBarX, curY - tBarH, tBarW, tBarH);
        game.batch.setColor(tColor);
        game.batch.draw(pixel, tBarX, curY - tBarH, tBarW * tPct, tBarH);
        game.batch.setColor(WHITE);
        curY -= tBarH + 22f;

        fontSmall.setColor(new Color(0.7f, 0.7f, 0.7f, 1f));
        String tHint = "Aprende mas palabras para reparar el traductor";
        layout.setText(fontSmall, tHint);
        float tHintScale = 1f;
        if (layout.width > sw - margin * 2) {
            tHintScale = (sw - margin * 2) / layout.width;
            fontSmall.getData().setScale(3.6f * tHintScale);
            layout.setText(fontSmall, tHint);
        }
        fontSmall.draw(game.batch, tHint, cx - layout.width / 2f, curY);
        fontSmall.getData().setScale(2.2f);
        curY -= 40f;

        // ── Separador ─────────────────────────────────────────────────────
        game.batch.setColor(new Color(0.3f, 0.3f, 0.5f, 1f));
        game.batch.draw(pixel, margin, curY - 2f, sw - margin * 2, 2f);
        game.batch.setColor(WHITE);
        curY -= 28f;

        // ── Progreso por idioma ───────────────────────────────────────────
        fontMed.setColor(WHITE);
        String langTitle = "Progreso por Idioma";
        layout.setText(fontMed, langTitle);
        fontMed.draw(game.batch, langTitle, cx - layout.width / 2f, curY);
        curY -= 48f;

        // Leyenda de estrellas
        fontSmall.setColor(new Color(0.7f, 0.7f, 0.7f, 1f));
        String legend = "* Vocabulario  ** Conversacion  *** Dominio";
        layout.setText(fontSmall, legend);
        float legScale = 1f;
        if (layout.width > sw - margin * 2) {
            legScale = (sw - margin * 2) / layout.width;
            fontSmall.getData().setScale(2.2f * legScale);
            layout.setText(fontSmall, legend);
        }
        fontSmall.draw(game.batch, legend, cx - layout.width / 2f, curY);
        fontSmall.getData().setScale(2.2f);
        curY -= 36f;

        // Fila por mundo
        float rowH = sh * 0.105f;
        float rowPad = 14f;
        for (int i = 0; i < worlds.length; i++) {
            LanguageData.World w = worlds[i];
            int stars    = p.worldStars[i];
            int learned  = p.worldWordsLearned[i];
            int total    = LanguageData.totalVocabWords(w);
            float rowY   = curY - i * (rowH + rowPad);

            // ── Drop shadow (efecto 3D profundidad) ──────────────────────
            float shOff = 5f;
            game.batch.setColor(0f, 0f, 0f, 0.35f);
            game.batch.draw(pixel, margin + shOff, rowY - rowH - shOff, sw - margin * 2, rowH);

            // ── Fondo de tarjeta ──────────────────────────────────────────
            game.batch.setColor(
                    new Color(w.bgColor.r * 0.7f + 0.05f,
                              w.bgColor.g * 0.7f + 0.05f,
                              w.bgColor.b * 0.7f + 0.05f, 1f));
            game.batch.draw(pixel, margin, rowY - rowH, sw - margin * 2, rowH);

            // ── Franja superior de iluminación (simula luz desde arriba) ──
            game.batch.setColor(new Color(
                    Math.min(w.bgColor.r * 0.9f + 0.38f, 1f),
                    Math.min(w.bgColor.g * 0.9f + 0.38f, 1f),
                    Math.min(w.bgColor.b * 0.9f + 0.38f, 1f), 0.50f));
            game.batch.draw(pixel, margin, rowY - 5f, sw - margin * 2, 5f);

            // ── Franja inferior de sombra interna ─────────────────────────
            game.batch.setColor(0f, 0f, 0f, 0.30f);
            game.batch.draw(pixel, margin, rowY - rowH, sw - margin * 2, 5f);

            // ── Borde izquierdo metálico (3 capas) ───────────────────────
            game.batch.setColor(new Color(
                    w.accentColor.r * 0.4f, w.accentColor.g * 0.4f,
                    w.accentColor.b * 0.4f, 1f));
            game.batch.draw(pixel, margin, rowY - rowH, 2f, rowH);
            game.batch.setColor(new Color(
                    Math.min(w.accentColor.r * 1.4f, 1f),
                    Math.min(w.accentColor.g * 1.4f, 1f),
                    Math.min(w.accentColor.b * 1.4f, 1f), 1f));
            game.batch.draw(pixel, margin + 2f, rowY - rowH, 3f, rowH);
            game.batch.setColor(new Color(
                    w.accentColor.r, w.accentColor.g, w.accentColor.b, 0.40f));
            game.batch.draw(pixel, margin + 5f, rowY - rowH, 2f, rowH);

            game.batch.setColor(WHITE);

            // Thumbnail del mundo (izquierda, cuadrado)
            float thumbSize = rowH * 0.86f;
            float thumbX    = margin + 10f;
            float thumbY    = rowY - rowH + (rowH - thumbSize) / 2f;
            if (worldThumbs != null && worldThumbs[i] != null) {
                game.batch.setColor(1f, 1f, 1f, 0.88f);
                game.batch.draw(worldThumbs[i], thumbX, thumbY, thumbSize, thumbSize);
                game.batch.setColor(WHITE);
            }
            float textOffsetX = thumbSize + 18f;

            // Nombre del mundo
            fontSmall.setColor(WHITE);
            String worldName = w.displayName;
            layout.setText(fontSmall, worldName);
            float wnScale = 1f;
            float maxWnW  = (sw - margin * 2) * 0.38f;
            if (layout.width > maxWnW) {
                wnScale = maxWnW / layout.width;
                fontSmall.getData().setScale(2.2f * wnScale);
                layout.setText(fontSmall, worldName);
            }
            fontSmall.draw(game.batch, worldName, margin + textOffsetX, rowY - rowH * 0.28f);
            fontSmall.getData().setScale(2.2f);

            // Idioma
            fontSmall.setColor(w.accentColor);
            fontSmall.getData().setScale(1.8f);
            fontSmall.draw(game.batch, w.language, margin + textOffsetX, rowY - rowH * 0.65f);
            fontSmall.getData().setScale(2.2f);

            // Palabras (centrado horizontal y verticalmente en el cuadro)
            fontSmall.setColor(CYAN);
            String wLabel = learned + "/" + total + " palabras";
            layout.setText(fontSmall, wLabel);
            fontSmall.draw(game.batch, wLabel,
                    cx - layout.width / 2f, rowY - rowH * 0.50f);

            // Mini barra de palabras
            float pbW = sw * 0.28f, pbH = 8f;
            float pbX = cx - pbW / 2f;
            float pbY = rowY - rowH + 18f;
            float pbPct = total > 0 ? (float) learned / total : 0f;
            game.batch.setColor(new Color(0.15f, 0.15f, 0.15f, 1f));
            game.batch.draw(pixel, pbX, pbY, pbW, pbH);
            game.batch.setColor(CYAN);
            game.batch.draw(pixel, pbX, pbY, pbW * pbPct, pbH);
            game.batch.setColor(WHITE);

            // Mejor puntuación
            int best = SaveManager.getBestScore(w.id);
            if (best > 0) {
                fontSmall.setColor(new Color(1f, 0.8f, 0.4f, 1f));
                fontSmall.getData().setScale(1.8f);
                String bestStr = "Mejor: " + best + " pts";
                layout.setText(fontSmall, bestStr);
                fontSmall.draw(game.batch, bestStr,
                        cx - layout.width / 2f, rowY - rowH + 6f);
                fontSmall.getData().setScale(2.2f);
            }

            // Estrellas
            fontMed.setColor(GOLD);
            StringBuilder sb = new StringBuilder();
            for (int s = 0; s < 3; s++) sb.append(s < stars ? "*" : ".");
            String starStr = sb.toString();
            layout.setText(fontMed, starStr);
            fontMed.draw(game.batch, starStr,
                    sw - margin - layout.width - 8f,
                    rowY - rowH * 0.3f);
            fontMed.setColor(WHITE);
        }

        // ── Botones inferiores ────────────────────────────────────────────
        curY -= worlds.length * (rowH + rowPad) + 14f;
        float btnH   = sh * 0.07f;
        float btnW   = (sw - margin * 2f - 10f) / 2f;
        float btnY   = Math.max(margin, Math.min(curY - btnH, sh * 0.06f));

        // Botón "Cambiar jugador"
        switchBtnW = btnW; switchBtnH = btnH;
        switchBtnX = margin;
        switchBtnY = btnY;
        game.batch.setColor(new Color(0.12f, 0.35f, 0.18f, 1f));
        game.batch.draw(pixel, switchBtnX, switchBtnY, switchBtnW, switchBtnH);
        game.batch.setColor(WHITE);
        fontSmall.setColor(WHITE);
        String switchLabel = "Cambiar Jugador";
        layout.setText(fontSmall, switchLabel);
        float swScale = 1f;
        if (layout.width > switchBtnW - 10f) {
            swScale = (switchBtnW - 10f) / layout.width;
            fontSmall.getData().setScale(2.2f * swScale);
            layout.setText(fontSmall, switchLabel);
        }
        fontSmall.draw(game.batch, switchLabel,
                switchBtnX + (switchBtnW - layout.width) / 2f,
                switchBtnY + switchBtnH * 0.65f);
        fontSmall.getData().setScale(2.2f);

        // Botón "Volver al Mapa"
        backBtnW = btnW; backBtnH = btnH;
        backBtnX = margin + btnW + 10f;
        backBtnY = btnY;
        game.batch.setColor(new Color(0.25f, 0.12f, 0.45f, 1f));
        game.batch.draw(pixel, backBtnX, backBtnY, backBtnW, backBtnH);
        game.batch.setColor(WHITE);
        fontSmall.setColor(WHITE);
        String backLabel = "< Volver Mapa";
        layout.setText(fontSmall, backLabel);
        float bkScale = 1f;
        if (layout.width > backBtnW - 10f) {
            bkScale = (backBtnW - 10f) / layout.width;
            fontSmall.getData().setScale(2.2f * bkScale);
            layout.setText(fontSmall, backLabel);
        }
        fontSmall.draw(game.batch, backLabel,
                backBtnX + (backBtnW - layout.width) / 2f,
                backBtnY + backBtnH * 0.65f);
        fontSmall.getData().setScale(2.2f);

        game.batch.end();

        // ── Input ─────────────────────────────────────────────────────────
        if (Gdx.input.justTouched()) {
            float tx = Gdx.input.getX();
            float ty = sh - Gdx.input.getY();
            if (tx >= backBtnX && tx <= backBtnX + backBtnW
             && ty >= backBtnY && ty <= backBtnY + backBtnH) {
                game.setScreen(new WorldMapScreen(game));
                return;
            }
            if (tx >= switchBtnX && tx <= switchBtnX + switchBtnW
             && ty >= switchBtnY && ty <= switchBtnY + switchBtnH) {
                game.setScreen(new LoginScreen(game));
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
        if (worldThumbs != null) {
            for (Texture t : worldThumbs) { if (t != null) t.dispose(); }
        }
    }
}
