package io.github.some_juego;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;

/**
 * WorldMapScreen — Mapa de Islas Flotantes del Embajador.
 *
 * 5 islas-idioma conectadas por puentes de cuerda, dispuestas en zigzag
 * vertical con scroll y zoom (pellizco). Cada isla tiene 4 niveles internos
 * de 15 palabras (ver {@link LanguageData#getVocabLevel}). El puente hacia
 * la siguiente isla se desbloquea al aprender el 80% del vocabulario de la
 * isla anterior ({@link PlayerData#isWorldUnlocked}).
 *
 * Toca una isla desbloqueada → overlay de selección de nivel (1-4).
 * Toca un nivel jugable      → VocabScreen con las 15 palabras de ese nivel.
 * Al completar el nivel 4    → ConversationScreen (igual que el flujo original).
 */
public class WorldMapScreen implements Screen {

    // ── Paleta "Embajador Elegante" ──────────────────────────────────────────
    private static final Color WHITE     = new Color(0.93f, 0.91f, 0.86f, 1f);
    private static final Color YELLOW    = new Color(0.88f, 0.73f, 0.32f, 1f);
    private static final Color GOLD      = YELLOW;
    private static final Color CYAN      = new Color(0.58f, 0.76f, 0.90f, 1f);
    private static final Color EMERALD   = new Color(0.32f, 0.75f, 0.45f, 1f);
    private static final Color SLATE     = new Color(0.45f, 0.47f, 0.55f, 1f);
    private static final Color DARK_GRAY = new Color(0.15f, 0.15f, 0.22f, 1f);

    private final EnglishAdventureGame game;
    private final LanguageData.World[] worlds = LanguageData.World.values();

    private BitmapFont fontTitle, fontMed, fontSmall;
    private GlyphLayout layout;
    private Texture pixel;

    private Texture islandMapTex;
    private Texture[] islandArt;

    // Layout de nodos (isla) en espacio de mapa (bottom-left origin)
    private float[] nodeX, nodeY;
    private float nodeW, nodeH;
    private float mapContentHeight;
    private OrthographicCamera mapCamera;

    // Imagen de fondo ampliada (cubre todo mapContentHeight, ver ensureLayout)
    private float bgImgX, bgImgW, bgImgH;

    // Gesto táctil (pan + pinch-zoom)
    private float touchStartX, touchStartY;
    private boolean wasTouched0 = false;
    private boolean gestureMoved = false;
    private boolean pinching = false;
    private float lastPinchDist = -1f;

    // Overlay de selección de nivel (-1 = cerrado)
    private int selectedWorld = -1;
    private float[] levelBtnX, levelBtnY, levelBtnW, levelBtnH; // 4 niveles
    private float bossBtnXSel, bossBtnYSel, bossBtnWSel, bossBtnHSel;
    private boolean bossBtnVisible = false;
    private float closeBtnX, closeBtnY, closeBtnSize;

    // Botones inferiores (HUD)
    private float bagBtnX, bagBtnY, bagBtnW, bagBtnH;
    private float profBtnX, profBtnY, profBtnW, profBtnH;

    private float touchCooldown = 0.4f;

    public WorldMapScreen(EnglishAdventureGame game) {
        this.game = game;

        fontTitle = new BitmapFont();
        fontTitle.getData().setScale(4.0f);

        fontMed = new BitmapFont();
        fontMed.getData().setScale(2.6f);

        fontSmall = new BitmapFont();
        fontSmall.getData().setScale(2.0f);

        layout = new GlyphLayout();

        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE);
        pm.fill();
        pixel = new Texture(pm);
        pm.dispose();
    }

    @Override
    public void show() {
        touchCooldown = 0.4f;
        loadIslandTextures();
    }

    private void loadIslandTextures() {
        if (islandArt != null) return;
        try {
            islandMapTex = new Texture(Gdx.files.internal(LanguageData.ISLAND_MAP_IMAGE));
            islandMapTex.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        } catch (Exception e) {
            islandMapTex = null;
        }
        islandArt = new Texture[worlds.length];
        for (int i = 0; i < worlds.length; i++) {
            try {
                String path = LanguageData.getIslandImagePath(worlds[i]);
                if (Gdx.files.internal(path).exists()) {
                    Texture t = new Texture(Gdx.files.internal(path));
                    t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
                    islandArt[i] = t;
                }
            } catch (Exception e) {
                islandArt[i] = null;
            }
        }
    }

    // ── Layout de islas (zigzag vertical, índice 0 abajo → índice 4 arriba) ──

    private void ensureLayout(int sw, int sh) {
        if (nodeX != null) return;
        nodeX = new float[5];
        nodeY = new float[5];
        nodeW = sw * 0.58f;
        nodeH = sh * 0.26f;
        float vSpacing    = sh * 0.36f;
        float bottomMargin = sh * 0.18f;
        for (int i = 0; i < 5; i++) {
            float cx = (i % 2 == 0) ? sw * 0.32f : sw * 0.68f;
            float cy = bottomMargin + nodeH / 2f + i * vSpacing;
            nodeX[i] = cx - nodeW / 2f;
            nodeY[i] = cy - nodeH / 2f;
        }
        mapContentHeight = nodeY[4] + nodeH + sh * 0.22f;

        // Imagen de fondo ampliada: cubre TODA la altura de scroll (cover vertical)
        // manteniendo su proporción, en vez de quedar chica y centrada con cielo
        // plano vacío alrededor — así el scroll recorre la ilustración completa
        // de forma proporcional a los 5 reinos.
        if (islandMapTex != null) {
            float aspect = (float) islandMapTex.getHeight() / islandMapTex.getWidth();
            bgImgH = mapContentHeight;
            bgImgW = bgImgH / aspect;
            bgImgX = (sw - bgImgW) / 2f;
        }

        mapCamera = new OrthographicCamera();
        mapCamera.setToOrtho(false, sw, sh);
        mapCamera.position.set(sw / 2f, sh / 2f, 0);
        mapCamera.update();
    }

    @Override
    public void render(float delta) {
        int sw = Gdx.graphics.getWidth();
        int sh = Gdx.graphics.getHeight();
        ensureLayout(sw, sh);

        if (touchCooldown > 0) touchCooldown -= delta;

        BgRenderer.clear();

        // Botones inferiores (posición fija en pantalla)
        float margin = sw * 0.04f;
        float btnW = sw * 0.44f;
        float btnH = sh * 0.07f;
        bagBtnX  = margin;            bagBtnY  = margin * 0.6f;
        bagBtnW  = btnW;              bagBtnH  = btnH;
        profBtnX = sw - margin - btnW; profBtnY = margin * 0.6f;
        profBtnW = btnW;               profBtnH = btnH;

        handleInput(sw, sh);

        Matrix4 defaultProj = game.batch.getProjectionMatrix().cpy();

        game.batch.begin();

        // ── Capa de fondo genérico (espacio de pantalla) ────────────────────
        game.batch.setProjectionMatrix(defaultProj);
        BgRenderer.draw(game.batch);

        // ── Capa de mapa (con scroll/zoom) ──────────────────────────────────
        game.batch.setProjectionMatrix(mapCamera.combined);

        game.batch.setColor(0.55f, 0.80f, 0.88f, 1f);
        game.batch.draw(pixel, 0, 0, sw, mapContentHeight);
        game.batch.setColor(WHITE);

        if (islandMapTex != null) {
            game.batch.setColor(1f, 1f, 1f, 0.9f);
            game.batch.draw(islandMapTex, bgImgX, 0, bgImgW, bgImgH);
            game.batch.setColor(WHITE);
        }
        game.batch.setColor(0.08f, 0.10f, 0.16f, 0.35f);
        game.batch.draw(pixel, 0, 0, sw, mapContentHeight);
        game.batch.setColor(WHITE);

        for (int i = 0; i < 4; i++) {
            boolean unlocked = game.playerData.isWorldUnlocked(i + 1);
            drawBridge(nodeX[i] + nodeW / 2f, nodeY[i] + nodeH / 2f,
                       nodeX[i + 1] + nodeW / 2f, nodeY[i + 1] + nodeH / 2f, unlocked);
        }
        for (int i = 0; i < 5; i++) {
            drawIslandNode(i);
        }

        // ── Capa HUD (fija, sin scroll/zoom) ────────────────────────────────
        game.batch.setProjectionMatrix(defaultProj);
        drawHud(sw, sh);

        if (selectedWorld >= 0) {
            drawLevelOverlay(sw, sh);
        }

        game.batch.end();

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)
         || Gdx.input.isKeyJustPressed(Input.Keys.BACK)) {
            if (selectedWorld >= 0) selectedWorld = -1;
            else game.setScreen(new MainMenuScreen(game));
        }
    }

    // ── HUD (encabezado + botones inferiores) ────────────────────────────────

    private void drawHud(int sw, int sh) {
        fontTitle.setColor(YELLOW);
        String title = "Mapa de Islas";
        layout.setText(fontTitle, title);
        float titleX = (sw - layout.width) / 2f;
        float titleY = sh - 90f;
        fontTitle.draw(game.batch, title, titleX + 1.5f, titleY);
        fontTitle.draw(game.batch, title, titleX, titleY);

        fontSmall.setColor(CYAN);
        String sub = "Embajador Nv." + game.playerData.level
                + "  |  Palabras: " + game.playerData.totalWordsLearned()
                + "  |  Estrellas: " + game.playerData.totalStars();
        layout.setText(fontSmall, sub);
        fontSmall.draw(game.batch, sub, (sw - layout.width) / 2f, sh - 130f);

        drawButton(bagBtnX, bagBtnY, bagBtnW, bagBtnH,
                   new Color(0.10f, 0.35f, 0.22f, 1f), "Mochila de Palabras");
        drawButton(profBtnX, profBtnY, profBtnW, profBtnH,
                   new Color(0.35f, 0.12f, 0.48f, 1f), "Mi Perfil");
    }

    private void drawButton(float x, float y, float w, float h, Color color, String label) {
        game.batch.setColor(color);
        game.batch.draw(pixel, x, y, w, h);
        game.batch.setColor(WHITE);
        fontSmall.setColor(WHITE);
        layout.setText(fontSmall, label);
        fontSmall.draw(game.batch, label, x + (w - layout.width) / 2f, y + h * 0.65f);
    }

    // ── Puente de cuerda entre dos islas ──────────────────────────────────────

    private void drawBridge(float x1, float y1, float x2, float y2, boolean unlocked) {
        float dx = x2 - x1, dy = y2 - y1;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);
        if (dist < 1f) return;
        float angle = (float) Math.toDegrees(Math.atan2(dy, dx));
        float thickness = 16f;

        if (unlocked) {
            game.batch.setColor(0.62f, 0.46f, 0.24f, 1f);
            game.batch.draw(pixel, x1, y1 - thickness / 2f, 0, thickness / 2f,
                    dist, thickness, 1f, 1f, angle, 0, 0, 1, 1, false, false);
            game.batch.setColor(WHITE);
        } else {
            int segments = 6;
            float segLen = dist / (segments * 2f);
            game.batch.setColor(0.35f, 0.35f, 0.38f, 0.65f);
            for (int s = 0; s < segments; s++) {
                float t = s * 2f * segLen;
                float sx = x1 + dx / dist * t;
                float sy = y1 + dy / dist * t;
                game.batch.draw(pixel, sx, sy - thickness * 0.3f, 0, thickness * 0.3f,
                        segLen, thickness * 0.6f, 1f, 1f, angle, 0, 0, 1, 1, false, false);
            }
            game.batch.setColor(WHITE);
        }
    }

    // ── Nodo de isla ───────────────────────────────────────────────────────────

    private void drawIslandNode(int i) {
        LanguageData.World w = worlds[i];
        boolean unlocked = game.playerData.isWorldUnlocked(i);
        int levelsDone   = game.playerData.levelsCompletedCount(i);
        boolean gem      = game.playerData.hasGem(i);

        float x = nodeX[i], y = nodeY[i];
        float topBandH = 52f, botBandH = nodeH * 0.30f;

        // Fondo de tarjeta (tenue, solo da contraste detrás del arte)
        Color bg = w.bgColor;
        game.batch.setColor(bg.r * 0.22f, bg.g * 0.22f, bg.b * 0.22f, unlocked ? 0.55f : 0.85f);
        game.batch.draw(pixel, x, y, nodeW, nodeH);

        // Arte de la isla (gema_*.png, ya recortada con fondo transparente),
        // grande y centrada entre la franja superior e inferior.
        if (islandArt != null && islandArt[i] != null) {
            Texture art = islandArt[i];
            float artAspect = (float) art.getHeight() / art.getWidth();
            float artMaxW = nodeW * 0.86f;
            float artMaxH = nodeH - topBandH - botBandH - 8f;
            float artW = artMaxW, artH = artW * artAspect;
            if (artH > artMaxH) { artH = artMaxH; artW = artH / artAspect; }
            float artX = x + (nodeW - artW) / 2f;
            float artY = y + botBandH + 4f + (artMaxH - artH) / 2f;

            game.batch.setColor(unlocked ? 1f : 0.55f, unlocked ? 1f : 0.55f, unlocked ? 1f : 0.6f,
                    unlocked ? 1f : 0.55f);
            game.batch.draw(art, artX, artY, artW, artH);
            game.batch.setColor(WHITE);
        }

        // Borde
        float brd = 3f;
        Color border = gem ? GOLD : w.accentColor;
        game.batch.setColor(unlocked ? border : new Color(0.3f, 0.3f, 0.3f, 1f));
        game.batch.draw(pixel, x - brd, y - brd, nodeW + brd * 2, brd);
        game.batch.draw(pixel, x - brd, y + nodeH, nodeW + brd * 2, brd);
        game.batch.draw(pixel, x - brd, y, brd, nodeH);
        game.batch.draw(pixel, x + nodeW, y, brd, nodeH);
        game.batch.setColor(WHITE);

        float cx = x + nodeW / 2f;

        // Franja superior: nombre + idioma (fondo propio para legibilidad sobre el arte)
        game.batch.setColor(0.05f, 0.06f, 0.10f, 0.60f);
        game.batch.draw(pixel, x, y + nodeH - topBandH, nodeW, topBandH);
        game.batch.setColor(WHITE);

        fontMed.setColor(unlocked ? WHITE : SLATE);
        layout.setText(fontMed, w.displayName);
        fontMed.draw(game.batch, w.displayName, cx - layout.width / 2f, y + nodeH - 12f);

        fontSmall.setColor(unlocked ? w.accentColor : SLATE);
        layout.setText(fontSmall, w.language);
        fontSmall.draw(game.batch, w.language, cx - layout.width / 2f, y + nodeH - 40f);

        if (gem) {
            fontSmall.setColor(GOLD);
            String g = "GEM";
            layout.setText(fontSmall, g);
            fontSmall.draw(game.batch, g, x + nodeW - layout.width - 8f, y + nodeH - 12f);
        }

        // Franja inferior: bloqueado, o progreso + estrellas (fondo propio)
        game.batch.setColor(0.05f, 0.06f, 0.10f, 0.60f);
        game.batch.draw(pixel, x, y, nodeW, botBandH);
        game.batch.setColor(WHITE);

        if (!unlocked) {
            fontSmall.setColor(SLATE);
            String lock = "[Bloqueado]";
            layout.setText(fontSmall, lock);
            fontSmall.draw(game.batch, lock, cx - layout.width / 2f, y + botBandH / 2f + 6f);
        } else {
            fontSmall.setColor(CYAN);
            String prog = "Niveles: " + levelsDone + "/" + LanguageData.LEVELS_PER_ISLAND;
            layout.setText(fontSmall, prog);
            fontSmall.draw(game.batch, prog, cx - layout.width / 2f, y + botBandH - 10f);

            float barW = nodeW * 0.7f, barH = 8f;
            float barX = cx - barW / 2f, barY = y + botBandH * 0.42f;
            game.batch.setColor(DARK_GRAY);
            game.batch.draw(pixel, barX, barY, barW, barH);
            float pct = levelsDone / (float) LanguageData.LEVELS_PER_ISLAND;
            game.batch.setColor(EMERALD);
            game.batch.draw(pixel, barX, barY, barW * pct, barH);
            game.batch.setColor(WHITE);

            int stars = game.playerData.worldStars[i];
            fontSmall.setColor(GOLD);
            StringBuilder sb = new StringBuilder();
            for (int s = 0; s < 3; s++) sb.append(s < stars ? "*" : ".");
            String starLbl = "[" + sb + "]";
            layout.setText(fontSmall, starLbl);
            fontSmall.draw(game.batch, starLbl, cx - layout.width / 2f, y + botBandH * 0.30f);
        }
    }

    // ── Overlay de selección de nivel ───────────────────────────────────────────

    private void drawLevelOverlay(int sw, int sh) {
        LanguageData.World w = worlds[selectedWorld];

        game.batch.setColor(0f, 0f, 0f, 0.72f);
        game.batch.draw(pixel, 0, 0, sw, sh);
        game.batch.setColor(WHITE);

        float panelW = sw * 0.82f, panelH = sh * 0.66f;
        float panelX = (sw - panelW) / 2f, panelY = (sh - panelH) / 2f;
        game.batch.setColor(new Color(0.10f, 0.12f, 0.18f, 1f));
        game.batch.draw(pixel, panelX, panelY, panelW, panelH);
        game.batch.setColor(w.accentColor);
        game.batch.draw(pixel, panelX, panelY + panelH, panelW, 4f);
        game.batch.setColor(WHITE);

        fontMed.setColor(YELLOW);
        layout.setText(fontMed, w.displayName);
        fontMed.draw(game.batch, w.displayName, panelX + (panelW - layout.width) / 2f, panelY + panelH - 24f);

        float btnW = panelW * 0.8f, btnH = panelH * 0.13f, gap = panelH * 0.035f;
        float startYBtn = panelY + panelH - 90f;
        if (levelBtnX == null) {
            levelBtnX = new float[4]; levelBtnY = new float[4];
            levelBtnW = new float[4]; levelBtnH = new float[4];
        }
        for (int L = 0; L < 4; L++) {
            float bx = panelX + (panelW - btnW) / 2f;
            float by = startYBtn - L * (btnH + gap) - btnH;
            levelBtnX[L] = bx; levelBtnY[L] = by;
            levelBtnW[L] = btnW; levelBtnH[L] = btnH;

            boolean done     = game.playerData.isLevelDone(selectedWorld, L);
            boolean playable = game.playerData.isLevelPlayable(selectedWorld, L);
            Color fill = done ? EMERALD
                       : playable ? new Color(0.20f, 0.30f, 0.50f, 1f)
                       : new Color(0.2f, 0.2f, 0.24f, 1f);
            game.batch.setColor(fill);
            game.batch.draw(pixel, bx, by, btnW, btnH);
            game.batch.setColor(WHITE);

            String label = "Nivel " + (L + 1) + (done ? "  [OK]" : playable ? "" : "  [Bloqueado]");
            fontSmall.setColor(playable || done ? WHITE : SLATE);
            layout.setText(fontSmall, label);
            fontSmall.draw(game.batch, label, bx + (btnW - layout.width) / 2f, by + btnH * 0.62f);
        }

        bossBtnVisible = game.playerData.worldStars[selectedWorld] >= 1
                       && !game.playerData.hasGem(selectedWorld);
        if (bossBtnVisible) {
            bossBtnWSel = panelW * 0.6f; bossBtnHSel = panelH * 0.11f;
            bossBtnXSel = panelX + (panelW - bossBtnWSel) / 2f;
            bossBtnYSel = panelY + 16f;
            game.batch.setColor(new Color(0.55f, 0.05f, 0.05f, 0.92f));
            game.batch.draw(pixel, bossBtnXSel, bossBtnYSel, bossBtnWSel, bossBtnHSel);
            game.batch.setColor(WHITE);
            fontSmall.setColor(YELLOW);
            String lbl = "Retar al Jefe";
            layout.setText(fontSmall, lbl);
            fontSmall.draw(game.batch, lbl,
                    bossBtnXSel + (bossBtnWSel - layout.width) / 2f, bossBtnYSel + bossBtnHSel * 0.65f);
        }

        closeBtnSize = 44f;
        closeBtnX = panelX + panelW - closeBtnSize - 10f;
        closeBtnY = panelY + panelH - closeBtnSize - 6f;
        game.batch.setColor(new Color(0.4f, 0.1f, 0.1f, 1f));
        game.batch.draw(pixel, closeBtnX, closeBtnY, closeBtnSize, closeBtnSize);
        game.batch.setColor(WHITE);
        fontMed.setColor(WHITE);
        String xLbl = "X";
        layout.setText(fontMed, xLbl);
        fontMed.draw(game.batch, xLbl, closeBtnX + (closeBtnSize - layout.width) / 2f, closeBtnY + closeBtnSize * 0.72f);
    }

    // ── Entrada táctil: pan, pinch-zoom y tap ───────────────────────────────────

    private void handleInput(int sw, int sh) {
        if (touchCooldown > 0) return;

        boolean touched0 = Gdx.input.isTouched(0);
        boolean touched1 = Gdx.input.isTouched(1);

        if (Gdx.input.justTouched()) {
            touchStartX = Gdx.input.getX();
            touchStartY = Gdx.input.getY();
            gestureMoved = false;
            pinching = false;
            lastPinchDist = -1f;
        }

        if (touched0 && touched1) {
            pinching = true;
            gestureMoved = true;
            float ddx = Gdx.input.getX(0) - Gdx.input.getX(1);
            float ddy = Gdx.input.getY(0) - Gdx.input.getY(1);
            float dist = (float) Math.sqrt(ddx * ddx + ddy * ddy);
            if (lastPinchDist > 0f) {
                float ratio = dist / lastPinchDist;
                mapCamera.zoom = clamp(mapCamera.zoom / ratio, 0.6f, 1.6f);
            }
            lastPinchDist = dist;
        } else if (touched0 && !pinching) {
            float dx = Gdx.input.getDeltaX();
            float dy = Gdx.input.getDeltaY();
            if (Math.abs(dx) + Math.abs(dy) > 2f) {
                gestureMoved = true;
                mapCamera.position.y += dy * mapCamera.zoom;
                clampCamera(sh);
            }
        }

        if (!touched0 && wasTouched0 && !gestureMoved) {
            onTap((int) touchStartX, (int) touchStartY, sw, sh);
        }
        if (!touched0) { pinching = false; lastPinchDist = -1f; }
        wasTouched0 = touched0;

        mapCamera.update();
    }

    private void clampCamera(int sh) {
        float minY = sh / 2f;
        float maxY = Math.max(minY, mapContentHeight - sh / 2f);
        if (mapCamera.position.y < minY) mapCamera.position.y = minY;
        if (mapCamera.position.y > maxY) mapCamera.position.y = maxY;
    }

    private void onTap(int sx, int sy, int sw, int sh) {
        float ty = sh - sy; // HUD: origen abajo-izquierda

        if (selectedWorld >= 0) {
            if (within(sx, ty, closeBtnX, closeBtnY, closeBtnSize, closeBtnSize)) {
                selectedWorld = -1;
                return;
            }
            for (int L = 0; L < 4; L++) {
                if (within(sx, ty, levelBtnX[L], levelBtnY[L], levelBtnW[L], levelBtnH[L])) {
                    if (game.playerData.isLevelPlayable(selectedWorld, L)) {
                        LanguageData.World w = worlds[selectedWorld];
                        selectedWorld = -1;
                        enterLevel(w, L);
                    }
                    return;
                }
            }
            if (bossBtnVisible && within(sx, ty, bossBtnXSel, bossBtnYSel, bossBtnWSel, bossBtnHSel)) {
                LanguageData.World w = worlds[selectedWorld];
                game.setScreen(new BossScreen(game, w));
                return;
            }
            return;
        }

        if (within(sx, ty, bagBtnX, bagBtnY, bagBtnW, bagBtnH)) {
            game.setScreen(new WordInventoryScreen(game));
            return;
        }
        if (within(sx, ty, profBtnX, profBtnY, profBtnW, profBtnH)) {
            game.setScreen(new ProfileScreen(game));
            return;
        }

        Vector3 worldPt = mapCamera.unproject(new Vector3(sx, sy, 0));
        for (int i = 0; i < 5; i++) {
            if (within(worldPt.x, worldPt.y, nodeX[i], nodeY[i], nodeW, nodeH)) {
                if (game.playerData.isWorldUnlocked(i)) selectedWorld = i;
                return;
            }
        }
    }

    private boolean within(float px, float py, float x, float y, float w, float h) {
        return px >= x && px <= x + w && py >= y && py <= y + h;
    }

    private float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    // ── Navegar a un nivel interno de una isla ──────────────────────────────────

    private void enterLevel(LanguageData.World world, int levelIndex) {
        int levelNumber = levelIndex + 1; // getVocabLevel usa 1-4
        int baseIndex   = levelIndex * LanguageData.WORDS_PER_LEVEL;
        com.badlogic.gdx.utils.Array<LanguageData.VocabCard> vocabLevel =
                LanguageData.getVocabLevel(world, levelNumber);

        com.badlogic.gdx.utils.Array<VocabScreen.VocabCard> vocabCards = new com.badlogic.gdx.utils.Array<>();
        for (LanguageData.VocabCard vc : vocabLevel) {
            vocabCards.add(new VocabScreen.VocabCard(vc.word, vc.translation,
                    "images/vocab/" + world.id + "_" + vc.word.toLowerCase()
                            .replaceAll("[^a-z0-9]", "_") + ".png",
                    vc.example));
        }
        VocabScreen.VocabCard[] arr = vocabCards.toArray(VocabScreen.VocabCard.class);

        game.setScreen(new VocabScreen(game, world.id, arr) {
            @Override
            protected void onVocabComplete() {
                for (int j = 0; j < vocabLevel.size; j++) {
                    int globalIndex = baseIndex + j;
                    if (!SaveManager.isWordLearned(world.id, globalIndex)) {
                        game.playerData.learnWord(world.index);
                        SaveManager.saveLearnedWord(world.id, globalIndex);
                    }
                }
                game.playerData.markLevelDone(world.index, levelIndex);
                game.playerData.setWorldStars(world.index,
                        Math.max(1, game.playerData.worldStars[world.index]));
                SaveManager.savePlayer(game.playerData);

                if (levelIndex == LanguageData.LEVELS_PER_ISLAND - 1) {
                    game.setScreen(new ConversationScreen(game, world));
                } else {
                    game.setScreen(new WorldMapScreen(game));
                }
            }
        });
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
        if (islandMapTex != null) islandMapTex.dispose();
        if (islandArt != null) {
            for (Texture t : islandArt) { if (t != null) t.dispose(); }
        }
    }
}