package io.github.some_juego;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.utils.Array;

/**
 * WordInventoryScreen — Mochila de palabras del Embajador.
 * Toca una tarjeta para ver el detalle de esa palabra.
 */
public class WordInventoryScreen implements Screen {

    // ── Paleta "Embajador Elegante" ──────────────────────────────────────────
    private static final Color GOLD    = new Color(0.88f, 0.73f, 0.32f, 1f); // dorado antiguo
    private static final Color STEEL   = new Color(0.58f, 0.76f, 0.90f, 1f); // azul acero suave
    private static final Color WHITE   = new Color(0.93f, 0.91f, 0.86f, 1f); // crema cálido
    private static final Color EMERALD = new Color(0.32f, 0.75f, 0.45f, 1f); // verde esmeralda
    private static final Color SLATE   = new Color(0.45f, 0.47f, 0.55f, 1f); // gris pizarra

    private final EnglishAdventureGame game;
    private final LanguageData.World[] worlds = LanguageData.World.values();

    private BitmapFont fontTitle, fontMed, fontSmall;
    private GlyphLayout layout;
    private Texture pixel;

    // Imágenes de palabras del tab activo
    private Texture[] wordImages;
    private int loadedTab = -1;

    // Pestaña activa
    private int activeTab = 0;

    // Scroll
    private float scrollY    = 0f;
    private float maxScrollY = 0f;
    private float lastTouchY = -1f;
    private boolean dragging = false;

    // Cooldown al entrar para evitar taps fantasma
    private float touchCooldown = 0f;

    // Overlay de detalle (al tocar una tarjeta)
    private boolean showDetail      = false;
    private int     detailCardIndex = -1;

    // Layout de tarjetas
    private float cardW, cardH;
    private float[] tabX, tabY, tabW, tabH;
    private float backBtnX, backBtnY, backBtnW, backBtnH;

    // Cache para handleInput
    private Array<LanguageData.VocabCard> cachedVocab;
    private float cachedListTop;

    public WordInventoryScreen(EnglishAdventureGame game) {
        this.game = game;

        fontTitle = new BitmapFont(); fontTitle.getData().setScale(3.8f);
        fontMed   = new BitmapFont(); fontMed  .getData().setScale(1.9f);
        fontSmall = new BitmapFont(); fontSmall.getData().setScale(2.1f);
        layout    = new GlyphLayout();

        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE); pm.fill();
        pixel = new Texture(pm);
        pm.dispose();
    }

    @Override
    public void show() {
        scrollY      = 0f;
        touchCooldown = 0.4f;
        showDetail   = false;
    }

    @Override
    public void render(float delta) {
        if (touchCooldown > 0) touchCooldown -= delta;

        int sw = Gdx.graphics.getWidth();
        int sh = Gdx.graphics.getHeight();

        BgRenderer.clear();

        float margin   = sw * 0.04f;
        float topBar   = sh * 0.10f;
        float tabAreaH = sh * 0.10f;
        float botAreaH = sh * 0.10f;
        float listAreaY = botAreaH;
        float listAreaH = sh - topBar - tabAreaH - botAreaH;

        // ── Tabs ─────────────────────────────────────────────────────────
        if (tabX == null) {
            tabX = new float[5]; tabY = new float[5];
            tabW = new float[5]; tabH = new float[5];
        }
        float tW = (sw - margin * 2f) / 5f - 4f;
        float tH = tabAreaH * 0.70f;
        float tY = sh - topBar - tH;
        for (int i = 0; i < 5; i++) {
            tabX[i] = margin + i * (tW + 4f);
            tabY[i] = tY;
            tabW[i] = tW;
            tabH[i] = tH;
        }

        // ── Botón atrás ───────────────────────────────────────────────────
        backBtnW = sw * 0.40f; backBtnH = sh * 0.065f;
        backBtnX = (sw - backBtnW) / 2f;
        backBtnY = margin;

        // ── Cargar vocab del mundo activo ─────────────────────────────────
        LanguageData.World activeWorld = worlds[activeTab];
        Array<LanguageData.VocabCard> vocab = LanguageData.getVocab(activeWorld);
        cachedVocab = vocab;

        cardW = sw - margin * 2f;
        cardH = sh * 0.20f;
        float cardPad = 18f;
        float totalH  = vocab.size * (cardH + cardPad);
        maxScrollY    = Math.max(0f, totalH - listAreaH);

        float listTop = sh - topBar - tabAreaH;
        cachedListTop = listTop;

        // ── Input ─────────────────────────────────────────────────────────
        handleInput(sh, sw, vocab, cardH, cardPad, listAreaY, listAreaH, listTop);

        // Clamp scroll
        scrollY = Math.max(0f, Math.min(scrollY, maxScrollY));

        loadImagesForTab(activeTab);

        // ── Dibujar ───────────────────────────────────────────────────────
        game.batch.begin();
        BgRenderer.draw(game.batch);

        // ── Título (negrita simulada) ──────────────────────────────────────
        fontTitle.setColor(GOLD);
        String titleStr = "Mochila de Palabras";
        layout.setText(fontTitle, titleStr);
        float titleX = (sw - layout.width) / 2f;
        float titleY = sh - 20f;
        fontTitle.draw(game.batch, titleStr, titleX + 1.5f, titleY); // capa negrita
        fontTitle.draw(game.batch, titleStr, titleX, titleY);

        // ── Subtítulo (negrita simulada) ───────────────────────────────────
        fontSmall.setColor(STEEL);
        int totalLearned = game.playerData.totalWordsLearned();
        String sub = "Total aprendidas: " + totalLearned + " palabras";
        layout.setText(fontSmall, sub);
        float subX = (sw - layout.width) / 2f;
        float subY = sh - 58f;
        fontSmall.draw(game.batch, sub, subX + 1f, subY); // capa negrita
        fontSmall.draw(game.batch, sub, subX, subY);

        // ── Tabs ──────────────────────────────────────────────────────────
        for (int i = 0; i < worlds.length; i++) {
            LanguageData.World w = worlds[i];
            boolean active = (i == activeTab);
            game.batch.setColor(active
                    ? new Color(w.bgColor.r + 0.12f, w.bgColor.g + 0.12f, w.bgColor.b + 0.12f, 1f)
                    : new Color(w.bgColor.r * 0.45f, w.bgColor.g * 0.45f, w.bgColor.b * 0.45f, 1f));
            game.batch.draw(pixel, tabX[i], tabY[i], tabW[i], tabH[i]);
            // Línea dorada inferior si activo
            if (active) {
                game.batch.setColor(GOLD);
                game.batch.draw(pixel, tabX[i], tabY[i] - 3f, tabW[i], 3f);
            }
            game.batch.setColor(WHITE);

            fontSmall.setColor(active ? WHITE : SLATE);
            String tabLabel = w.displayName.length() > 8
                    ? w.displayName.substring(0, 8) + "."
                    : w.displayName;
            layout.setText(fontSmall, tabLabel);
            float tScale = 1f;
            if (layout.width > tabW[i] - 4f) {
                tScale = (tabW[i] - 4f) / layout.width;
                fontSmall.getData().setScale(2.1f * tScale);
                layout.setText(fontSmall, tabLabel);
            }
            fontSmall.draw(game.batch, tabLabel,
                    tabX[i] + (tabW[i] - layout.width) / 2f,
                    tabY[i] + tabH[i] * 0.68f);
            fontSmall.getData().setScale(2.1f);

            fontSmall.setColor(active ? GOLD : SLATE);
            String cnt = game.playerData.worldWordsLearned[i] + "/" + LanguageData.totalVocabWords(w);
            layout.setText(fontSmall, cnt);
            fontSmall.draw(game.batch, cnt,
                    tabX[i] + (tabW[i] - layout.width) / 2f,
                    tabY[i] + tabH[i] * 0.28f);
        }

        // ── Tarjetas de vocabulario ──────────────────────────────────────
        float imgSize = cardH - 8f;
        float textX0  = margin + imgSize + 14f;
        float textW   = cardW - imgSize - 22f;

        for (int i = 0; i < vocab.size; i++) {
            LanguageData.VocabCard vc = vocab.get(i);
            float cx  = margin;
            float cy  = listTop - (i + 1) * (cardH + cardPad) + scrollY;

            if (cy + cardH < listAreaY || cy > listTop) continue;

            boolean learned = SaveManager.isWordLearned(activeWorld.id, i);

            // Fondo de tarjeta
            float br = learned ? 0.16f : 0.04f;
            game.batch.setColor(
                    Math.min(1f, activeWorld.bgColor.r + br),
                    Math.min(1f, activeWorld.bgColor.g + br),
                    Math.min(1f, activeWorld.bgColor.b + br), 1f);
            game.batch.draw(pixel, cx, cy, cardW, cardH);

            // Franja lateral
            game.batch.setColor(learned ? activeWorld.accentColor : SLATE);
            game.batch.draw(pixel, cx, cy, 5f, cardH);
            game.batch.setColor(WHITE);

            // Imagen a la izquierda
            Texture img = (wordImages != null && i < wordImages.length) ? wordImages[i] : null;
            if (img != null) {
                game.batch.setColor(learned ? WHITE : new Color(1f, 1f, 1f, 0.40f));
                game.batch.draw(img, cx + 6f, cy + 4f, imgSize, imgSize);
                game.batch.setColor(WHITE);
            } else {
                game.batch.setColor(activeWorld.bgColor.r * 0.55f,
                                    activeWorld.bgColor.g * 0.55f,
                                    activeWorld.bgColor.b * 0.55f, 1f);
                game.batch.draw(pixel, cx + 6f, cy + 4f, imgSize, imgSize);
                game.batch.setColor(WHITE);
                fontMed.setColor(new Color(0.9f, 0.9f, 0.9f, 0.5f));
                fontMed.draw(game.batch, "?", cx + 6f + imgSize * 0.38f, cy + 4f + imgSize * 0.65f);
            }

            // Palabra principal
            fontMed.setColor(learned ? GOLD : SLATE);
            String word = vc.word;
            layout.setText(fontMed, word);
            float ws = 1f;
            if (layout.width > textW - 8f) {
                ws = (textW - 8f) / layout.width;
                fontMed.getData().setScale(2.7f * ws);
                layout.setText(fontMed, word);
            }
            fontMed.draw(game.batch, word, textX0, cy + cardH - 12f);
            fontMed.getData().setScale(2.7f);

            // ── Badge [OK] / [?] con fondo ───────────────────────────────
            float badgeW = sw * 0.14f;
            float badgeH = cardH * 0.30f;
            float badgeX = cx + cardW - badgeW - 4f;
            float badgeY = cy + cardH - badgeH - 4f;

            if (learned) {
                game.batch.setColor(new Color(0.14f, 0.40f, 0.22f, 1f)); // fondo verde oscuro
                game.batch.draw(pixel, badgeX, badgeY, badgeW, badgeH);
                game.batch.setColor(EMERALD);
                game.batch.draw(pixel, badgeX, badgeY + badgeH - 2f, badgeW, 2f); // borde top
                game.batch.setColor(WHITE);
                fontSmall.setColor(EMERALD);
                String okLabel = "OK";
                layout.setText(fontSmall, okLabel);
                fontSmall.draw(game.batch, okLabel,
                        badgeX + (badgeW - layout.width) / 2f,
                        badgeY + badgeH * 0.72f);
            } else {
                game.batch.setColor(new Color(0.20f, 0.20f, 0.28f, 1f)); // fondo gris oscuro
                game.batch.draw(pixel, badgeX, badgeY, badgeW, badgeH);
                game.batch.setColor(WHITE);
                fontSmall.setColor(SLATE);
                String pendLabel = "?";
                layout.setText(fontSmall, pendLabel);
                fontSmall.draw(game.batch, pendLabel,
                        badgeX + (badgeW - layout.width) / 2f,
                        badgeY + badgeH * 0.72f);
            }

            // Traducción
            fontMed.setColor(learned ? WHITE : SLATE);
            String trans = "= " + vc.translation;
            layout.setText(fontMed, trans);
            float ts = 1f;
            if (layout.width > textW - 8f) {
                ts = (textW - 8f) / layout.width;
                fontMed.getData().setScale(2.7f * ts);
                layout.setText(fontMed, trans);
            }
            fontMed.draw(game.batch, trans, textX0, cy + cardH - 46f);
            fontMed.getData().setScale(2.7f);

            // Ejemplo
            fontSmall.setColor(learned
                    ? new Color(0.70f, 0.72f, 0.78f, 1f)
                    : new Color(0.38f, 0.40f, 0.46f, 1f));
            String ex = vc.example;
            layout.setText(fontSmall, ex);
            float exScale = 1f;
            if (layout.width > textW - 8f) {
                exScale = (textW - 8f) / layout.width;
                fontSmall.getData().setScale(2.1f * exScale);
                layout.setText(fontSmall, ex);
            }
            fontSmall.draw(game.batch, ex, textX0, cy + 22f);
            fontSmall.getData().setScale(2.1f);
        }

        // Mensaje si no hay palabras aún
        if (vocab.isEmpty()) {
            fontMed.setColor(STEEL);
            String noWords = "Visita " + activeWorld.displayName + " para aprender!";
            layout.setText(fontMed, noWords);
            fontMed.draw(game.batch, noWords, (sw - layout.width) / 2f, sh / 2f);
        }

        // ── Botón atrás ───────────────────────────────────────────────────
        game.batch.setColor(new Color(0.22f, 0.17f, 0.40f, 1f));
        game.batch.draw(pixel, backBtnX, backBtnY, backBtnW, backBtnH);
        // Borde superior dorado
        game.batch.setColor(GOLD);
        game.batch.draw(pixel, backBtnX, backBtnY + backBtnH - 2f, backBtnW, 2f);
        game.batch.setColor(WHITE);
        fontSmall.setColor(WHITE);
        String backLabel = "< Volver al Mapa";
        layout.setText(fontSmall, backLabel);
        fontSmall.draw(game.batch, backLabel,
                backBtnX + (backBtnW - layout.width) / 2f,
                backBtnY + backBtnH * 0.65f);

        // ── Overlay de detalle al tocar tarjeta ───────────────────────────
        if (showDetail && detailCardIndex >= 0 && detailCardIndex < vocab.size) {
            LanguageData.VocabCard dvc = vocab.get(detailCardIndex);
            boolean dLearned = SaveManager.isWordLearned(activeWorld.id, detailCardIndex);

            // Fondo semitransparente oscuro
            game.batch.setColor(0f, 0f, 0f, 0.80f);
            game.batch.draw(pixel, 0, 0, sw, sh);

            // Panel central
            float panW = sw * 0.86f;
            float panH = sh * 0.52f;
            float panX = (sw - panW) / 2f;
            float panY = (sh - panH) / 2f;
            game.batch.setColor(new Color(0.10f, 0.13f, 0.22f, 1f));
            game.batch.draw(pixel, panX, panY, panW, panH);

            // Bordes dorados
            game.batch.setColor(GOLD);
            game.batch.draw(pixel, panX, panY + panH - 3f, panW, 3f);
            game.batch.draw(pixel, panX, panY, panW, 3f);
            game.batch.draw(pixel, panX, panY, 3f, panH);
            game.batch.draw(pixel, panX + panW - 3f, panY, 3f, panH);
            game.batch.setColor(WHITE);

            // Palabra grande (negrita)
            fontTitle.setColor(GOLD);
            layout.setText(fontTitle, dvc.word);
            float dWordScale = 1f;
            if (layout.width > panW - 20f) {
                dWordScale = (panW - 20f) / layout.width;
                fontTitle.getData().setScale(3.8f * dWordScale);
                layout.setText(fontTitle, dvc.word);
            }
            float dWordX = panX + (panW - layout.width) / 2f;
            float dWordY = panY + panH - 22f;
            fontTitle.draw(game.batch, dvc.word, dWordX + 1.5f, dWordY);
            fontTitle.draw(game.batch, dvc.word, dWordX, dWordY);
            fontTitle.getData().setScale(3.8f);

            // Traducción
            fontMed.setColor(WHITE);
            String dTrans = "= " + dvc.translation;
            layout.setText(fontMed, dTrans);
            fontMed.draw(game.batch, dTrans,
                    panX + (panW - layout.width) / 2f, panY + panH - 68f);

            // Divider
            game.batch.setColor(new Color(0.30f, 0.32f, 0.42f, 1f));
            game.batch.draw(pixel, panX + 16f, panY + panH - 88f, panW - 32f, 1f);
            game.batch.setColor(WHITE);

            // Ejemplo
            fontSmall.setColor(new Color(0.68f, 0.70f, 0.78f, 1f));
            String dEx = dvc.example;
            layout.setText(fontSmall, dEx);
            float dExScale = 1f;
            if (layout.width > panW - 24f) {
                dExScale = (panW - 24f) / layout.width;
                fontSmall.getData().setScale(2.1f * dExScale);
                layout.setText(fontSmall, dEx);
            }
            fontSmall.draw(game.batch, dEx,
                    panX + (panW - layout.width) / 2f, panY + panH - 110f);
            fontSmall.getData().setScale(2.1f);

            // Estado
            fontSmall.setColor(dLearned ? EMERALD : SLATE);
            String dStatus = dLearned ? "Palabra aprendida" : "Pendiente de aprender";
            layout.setText(fontSmall, dStatus);
            fontSmall.draw(game.batch, dStatus,
                    panX + (panW - layout.width) / 2f, panY + 52f);

            // Imagen si existe
            Texture dImg = (wordImages != null && detailCardIndex < wordImages.length)
                    ? wordImages[detailCardIndex] : null;
            if (dImg != null) {
                float dImgSize = panH * 0.28f;
                game.batch.setColor(WHITE);
                game.batch.draw(dImg, panX + panW - dImgSize - 12f, panY + 30f, dImgSize, dImgSize);
            }

            // Pista de cierre
            fontSmall.setColor(SLATE);
            layout.setText(fontSmall, "Toca para cerrar");
            fontSmall.draw(game.batch, "Toca para cerrar",
                    panX + (panW - layout.width) / 2f, panY + 22f);
        }

        game.batch.end();
    }

    private void loadImagesForTab(int tab) {
        if (tab == loadedTab) return;
        if (wordImages != null) {
            for (Texture t : wordImages) { if (t != null) t.dispose(); }
        }
        LanguageData.World w = worlds[tab];
        Array<LanguageData.VocabCard> vocab = LanguageData.getVocab(w);
        wordImages = new Texture[vocab.size];
        for (int i = 0; i < vocab.size; i++) {
            String key = w.id + "_"
                    + vocab.get(i).word.toLowerCase().replaceAll("[^a-z0-9]", "_");
            String path = "images/vocab/" + key + ".png";
            try {
                if (Gdx.files.internal(path).exists()) {
                    wordImages[i] = new Texture(Gdx.files.internal(path));
                    wordImages[i].setFilter(
                            Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
                }
            } catch (Exception e) {
                wordImages[i] = null;
            }
        }
        loadedTab = tab;
    }

    private void handleInput(int sh, int sw,
                             Array<LanguageData.VocabCard> vocab,
                             float cH, float cardPad,
                             float listAreaY, float listAreaH, float listTop) {

        // Si hay overlay abierto, solo cerrar al tocar
        if (showDetail) {
            if (Gdx.input.justTouched()) {
                showDetail = false;
            }
            return;
        }

        // Scroll con arrastre (solo si cooldown pasó)
        if (touchCooldown <= 0 && Gdx.input.isTouched()) {
            float ty = Gdx.input.getY();
            if (!dragging) {
                dragging   = true;
                lastTouchY = ty;
            } else {
                float dy = ty - lastTouchY;
                scrollY    -= dy;
                lastTouchY = ty;
            }
        } else {
            if (dragging) dragging = false;
        }

        // Toques simples
        if (touchCooldown <= 0 && Gdx.input.justTouched()) {
            float tx = Gdx.input.getX();
            float ty = sh - Gdx.input.getY(); // LibGDX Y bottom-up

            // Tabs
            for (int i = 0; i < tabX.length; i++) {
                if (tx >= tabX[i] && tx <= tabX[i] + tabW[i]
                 && ty >= tabY[i] && ty <= tabY[i] + tabH[i]) {
                    activeTab = i;
                    scrollY   = 0f;
                    return;
                }
            }

            // Botón atrás
            if (tx >= backBtnX && tx <= backBtnX + backBtnW
             && ty >= backBtnY && ty <= backBtnY + backBtnH) {
                game.setScreen(new WorldMapScreen(game));
                return;
            }

            // Toque en tarjeta → abrir overlay de detalle
            float margin = sw * 0.04f;
            for (int i = 0; i < vocab.size; i++) {
                float cardX = margin;
                float cardY = listTop - (i + 1) * (cH + cardPad) + scrollY;
                if (cardY + cH < listAreaY || cardY > listTop) continue;
                if (tx >= cardX && tx <= cardX + cardW
                 && ty >= cardY && ty <= cardY + cH) {
                    detailCardIndex = i;
                    showDetail      = true;
                    return;
                }
            }
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)
         || Gdx.input.isKeyJustPressed(Input.Keys.BACK)) {
            if (showDetail) {
                showDetail = false;
            } else {
                game.setScreen(new WorldMapScreen(game));
            }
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
        if (wordImages != null) {
            for (Texture t : wordImages) { if (t != null) t.dispose(); }
        }
    }
}
