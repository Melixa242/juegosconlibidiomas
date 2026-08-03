package io.github.some_juego;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;

public class MainMenuScreen implements Screen {

    protected final EnglishAdventureGame game;

    // ── Paleta "Embajador Elegante" ──────────────────────────────────────────
    private static final Color WHITE  = new Color(0.93f, 0.91f, 0.86f, 1f); // crema cálido
    private static final Color BLACK  = new Color(0.08f, 0.08f, 0.08f, 1f);
    private static final Color YELLOW = new Color(0.88f, 0.73f, 0.32f, 1f); // dorado antiguo
    private static final Color CYAN   = new Color(0.58f, 0.76f, 0.90f, 1f); // azul acero suave
    private static final Color GOLD   = new Color(0.88f, 0.73f, 0.32f, 1f); // dorado (gemas)
    private static final Color RED    = new Color(0.65f, 0.12f, 0.12f, 1f);

    // Botón mute
    private float muteBtnX, muteBtnY, muteBtnW, muteBtnH;
    // Botón salir
    private float exitBtnX, exitBtnY, exitBtnW, exitBtnH;

    private BitmapFont fontTitle, fontMed, fontSmall;
    private GlyphLayout layout;
    private Texture pixel;

    // 6 botones en rejilla 2x3
    private static final int BTN_COUNT = 6;
    private float[] btnX = new float[BTN_COUNT];
    private float[] btnY = new float[BTN_COUNT];
    private float   btnW, btnH;

    private float touchCooldown = 0.4f;

    private static final String[] BTN_LABELS = {
        "Mapa Mundial",
        "Mochila de Palabras",
        "Mi Perfil",
        "Modo Desafio",
        "Duelo 2 Jugadores",
        "Diario del Viajero"
    };
    private static final Color[] BTN_COLORS = {
        new Color(0.18f, 0.28f, 0.50f, 1f), // azul índigo
        new Color(0.10f, 0.35f, 0.22f, 1f), // verde bosque
        new Color(0.35f, 0.12f, 0.48f, 1f), // violeta profundo
        new Color(0.45f, 0.28f, 0.08f, 1f), // marrón dorado
        new Color(0.50f, 0.10f, 0.10f, 1f), // rojo oscuro
        new Color(0.10f, 0.30f, 0.42f, 1f)  // teal oscuro
    };

    public MainMenuScreen(EnglishAdventureGame game) {
        this.game = game;

        fontTitle = new BitmapFont(); fontTitle.getData().setScale(4.2f);
        fontMed   = new BitmapFont(); fontMed  .getData().setScale(3.0f);
        fontSmall = new BitmapFont(); fontSmall.getData().setScale(2.3f);
        layout    = new GlyphLayout();

        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE); pm.fill();
        pixel = new Texture(pm);
        pm.dispose();
    }

    @Override
    public void render(float delta) {
        if (touchCooldown > 0) touchCooldown -= delta;

        int sw = Gdx.graphics.getWidth();
        int sh = Gdx.graphics.getHeight();

        BgRenderer.clear();

        float cx     = sw / 2f;
        float margin = sw * 0.04f;

        // ── Layout rejilla 2x3 ────────────────────────────────────────────
        float colGap  = margin;
        float rowGap  = sh * 0.025f;
        btnW = (sw - margin * 2f - colGap) / 2f;
        btnH = sh * 0.12f;

        float gridTop = sh * 0.46f;
        for (int i = 0; i < BTN_COUNT; i++) {
            int row = i / 2;
            int col = i % 2;
            btnX[i] = margin + col * (btnW + colGap);
            btnY[i] = gridTop - row * (btnH + rowGap);
        }

        // Botón mute — esquina superior derecha
        muteBtnW = sw * 0.13f; muteBtnH = sh * 0.06f;
        muteBtnX = sw - margin - muteBtnW; muteBtnY = sh - margin - muteBtnH;

        // Botón salir — esquina superior izquierda
        exitBtnW = sw * 0.13f; exitBtnH = sh * 0.06f;
        exitBtnX = margin; exitBtnY = sh - margin - exitBtnH;

        game.batch.begin();
        BgRenderer.draw(game.batch);

        // ── Título (negrita simulada) ─────────────────────────────────────
        fontTitle.setColor(YELLOW);
        String title = "Embajador del Mundo";
        layout.setText(fontTitle, title);
        float tScale = 1f;
        if (layout.width > sw - margin * 2) {
            tScale = (sw - margin * 2) / layout.width;
            fontTitle.getData().setScale(4.2f * tScale);
            layout.setText(fontTitle, title);
        }
        float titleX = cx - layout.width / 2f;
        float titleY = sh - 120f;
        fontTitle.draw(game.batch, title, titleX + 1.5f, titleY); // capa negrita
        fontTitle.draw(game.batch, title, titleX, titleY);
        fontTitle.getData().setScale(4.2f);

        // ── Subtítulo (negrita simulada) ──────────────────────────────────
        fontSmall.setColor(CYAN);
        String sub = "Aprende idiomas viajando por el mundo";
        layout.setText(fontSmall, sub);
        if (layout.width > sw - margin * 2) {
            fontSmall.getData().setScale(2.3f * (sw - margin * 2) / layout.width);
            layout.setText(fontSmall, sub);
        }
        float subX = cx - layout.width / 2f;
        float subY = sh * 0.88f;
        fontSmall.draw(game.batch, sub, subX + 1f, subY); // capa negrita
        fontSmall.draw(game.batch, sub, subX, subY);
        fontSmall.getData().setScale(2.3f);

        // ── Info del jugador ──────────────────────────────────────────────
        PlayerData p = game.playerData;
        fontSmall.setColor(BLACK);
        String info = p.name + "  Nv." + p.level + " " + p.getLevelTitle()
                + "  |  Traductor: " + p.translatorRepair + "%";
        layout.setText(fontSmall, info);
        float infoScale = 1f;
        if (layout.width > sw - margin * 2) {
            infoScale = (sw - margin * 2) / layout.width;
            fontSmall.getData().setScale(2.3f * infoScale);
            layout.setText(fontSmall, info);
        }
        fontSmall.draw(game.batch, info, cx - layout.width / 2f, sh * 0.82f);
        fontSmall.getData().setScale(2.3f);

        // ── Narrativa: Gemas del Idioma ───────────────────────────────────
        int gems = p.totalGems();
        Color gemColor = gems == 5 ? GOLD : gems >= 3 ? CYAN : new Color(0.75f, 0.50f, 1f, 1f);
        fontSmall.setColor(gemColor);
        String gemLine = "Gemas: " + gems + "/5"
                + (gems == 5 ? "  El portal esta restaurado!" : "  El Caos Cultural acecha...");
        layout.setText(fontSmall, gemLine);
        if (layout.width > sw - margin * 2) {
            fontSmall.getData().setScale(2.3f * (sw - margin * 2) / layout.width);
            layout.setText(fontSmall, gemLine);
        }
        fontSmall.draw(game.batch, gemLine, cx - layout.width / 2f, sh * 0.75f);
        fontSmall.getData().setScale(2.3f);

        // Barra de gemas (5 segmentos)
        float gemBarW  = sw * 0.70f, gemBarH = 10f;
        float gemBarX  = (sw - gemBarW) / 2f, gemBarY = sh * 0.70f;
        float segW     = (gemBarW - 4f * 2) / 5f;
        for (int g = 0; g < 5; g++) {
            game.batch.setColor(p.hasGem(g) ? gemColor : new Color(0.35f, 0.35f, 0.40f, 1f));
            game.batch.draw(pixel, gemBarX + g * (segW + 2f), gemBarY, segW, gemBarH);
        }
        game.batch.setColor(WHITE);

        // ── Botones en rejilla 2x3 ────────────────────────────────────────
        for (int i = 0; i < BTN_COUNT; i++) {
            game.batch.setColor(BTN_COLORS[i]);
            game.batch.draw(pixel, btnX[i], btnY[i], btnW, btnH);
            // Borde superior dorado en botón activo
            game.batch.setColor(new Color(0.88f, 0.73f, 0.32f, 0.40f));
            game.batch.draw(pixel, btnX[i], btnY[i] + btnH - 2f, btnW, 2f);
            game.batch.setColor(WHITE);

            fontSmall.setColor(WHITE);
            layout.setText(fontSmall, BTN_LABELS[i]);
            float ls = 1f;
            if (layout.width > btnW - 8f) {
                ls = (btnW - 8f) / layout.width;
                fontSmall.getData().setScale(2.3f * ls);
                layout.setText(fontSmall, BTN_LABELS[i]);
            }
            fontSmall.draw(game.batch, BTN_LABELS[i],
                    btnX[i] + (btnW - layout.width) / 2f,
                    btnY[i] + btnH * 0.62f);
            fontSmall.getData().setScale(2.3f);
        }

        // ── Racha diaria ──────────────────────────────────────────────────
        fontSmall.setColor(new Color(0.50f, 0.52f, 0.58f, 1f));
        String foot = "Racha: " + p.streakDays + " dias  |  Estrellas: " + p.totalStars() + "/15";
        layout.setText(fontSmall, foot);
        fontSmall.draw(game.batch, foot, cx - layout.width / 2f, sh * 0.04f);

        // ── Botón SALIR ───────────────────────────────────────────────────
        game.batch.setColor(new Color(0.50f, 0.08f, 0.08f, 1f));
        game.batch.draw(pixel, exitBtnX, exitBtnY, exitBtnW, exitBtnH);
        game.batch.setColor(WHITE);
        fontSmall.setColor(WHITE);
        layout.setText(fontSmall, "SALIR");
        float exSc = 1f;
        if (layout.width > exitBtnW - 4f) {
            exSc = (exitBtnW - 4f) / layout.width;
            fontSmall.getData().setScale(2.3f * exSc);
            layout.setText(fontSmall, "SALIR");
        }
        fontSmall.draw(game.batch, "SALIR",
                exitBtnX + (exitBtnW - layout.width) / 2f, exitBtnY + exitBtnH * 0.65f);
        fontSmall.getData().setScale(2.3f);

        // ── Botón MUTE ────────────────────────────────────────────────────
        boolean muted = AudioManager.isMuted();
        game.batch.setColor(muted ? new Color(0.65f, 0.12f, 0.12f, 1f)
                                  : new Color(0.12f, 0.45f, 0.22f, 1f));
        game.batch.draw(pixel, muteBtnX, muteBtnY, muteBtnW, muteBtnH);
        game.batch.setColor(WHITE);
        fontSmall.setColor(WHITE);
        String muteLabel = muted ? "SIN SND" : "SND ON";
        layout.setText(fontSmall, muteLabel);
        float ms = 1f;
        if (layout.width > muteBtnW - 4f) {
            ms = (muteBtnW - 4f) / layout.width;
            fontSmall.getData().setScale(2.3f * ms);
            layout.setText(fontSmall, muteLabel);
        }
        fontSmall.draw(game.batch, muteLabel,
                muteBtnX + (muteBtnW - layout.width) / 2f,
                muteBtnY + muteBtnH * 0.65f);
        fontSmall.getData().setScale(2.3f);

        game.batch.end();

        // ── Input ─────────────────────────────────────────────────────────
        if (touchCooldown > 0) return;
        if (Gdx.input.justTouched()) {
            float tx = Gdx.input.getX();
            float ty = sh - Gdx.input.getY();

            // Botón salir
            if (tx >= exitBtnX && tx <= exitBtnX + exitBtnW
             && ty >= exitBtnY && ty <= exitBtnY + exitBtnH) {
                Gdx.app.exit();
                return;
            }
            // Botón mute
            if (tx >= muteBtnX && tx <= muteBtnX + muteBtnW
             && ty >= muteBtnY && ty <= muteBtnY + muteBtnH) {
                AudioManager.toggleMute();
                return;
            }

            for (int i = 0; i < BTN_COUNT; i++) {
                if (tx >= btnX[i] && tx <= btnX[i] + btnW
                 && ty >= btnY[i] && ty <= btnY[i] + btnH) {
                    switch (i) {
                        case 0: game.setScreen(new WorldMapScreen(game));      break;
                        case 1: game.setScreen(new WordInventoryScreen(game)); break;
                        case 2: game.setScreen(new ProfileScreen(game));       break;
                        case 3: game.setScreen(new ChallengeScreen(game));     break;
                        case 4: game.setScreen(new DuelScreen(game));          break;
                        case 5: game.setScreen(new DiaryScreen(game));         break;
                    }
                    return;
                }
            }
        }
    }

    @Override public void show()   { touchCooldown = 0.4f; AudioManager.playMusic("menu"); }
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
    }
}
