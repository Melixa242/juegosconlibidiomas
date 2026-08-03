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
 * BossScreen — Batalla contra el Jefe de cada mundo.
 *
 * El Jefe es enviado por "El Caos Cultural" y solo se derrota respondiendo
 * correctamente preguntas difíciles en el idioma del mundo.
 *
 * Flujo:
 *   1. Intro  (3 s) — texto dramático del villano.
 *   2. Batalla — 4 preguntas duras, barra de HP del Jefe (0-100).
 *   3. Victoria — otorga la Gema del Idioma; va a ResultScreen.
 *   4. Derrota  — vuelve al WorldMapScreen para reintentar.
 */
public class BossScreen implements Screen {

    // ── Fases ────────────────────────────────────────────────────────────────
    private enum Phase { INTRO, BATTLE, WIN, LOSE }

    // ── Paleta "Embajador Elegante" ──────────────────────────────────────────
    private static final Color WHITE     = new Color(0.93f, 0.91f, 0.86f, 1f);
    private static final Color YELLOW    = new Color(0.88f, 0.73f, 0.32f, 1f);
    private static final Color RED       = new Color(0.75f, 0.12f, 0.12f, 1f);
    private static final Color GREEN     = new Color(0.22f, 0.72f, 0.35f, 1f);
    private static final Color GOLD      = new Color(0.88f, 0.73f, 0.32f, 1f);
    private static final Color DARK_GRAY = new Color(0.12f, 0.14f, 0.22f, 1f);
    private static final Color GRAY      = new Color(0.45f, 0.47f, 0.55f, 1f);

    private static final float TIME_LIMIT     = 16f;
    private static final float FEEDBACK_DELAY = 1.4f;
    private static final float INTRO_DURATION = 3.5f;

    // ── Estado ───────────────────────────────────────────────────────────────
    private final EnglishAdventureGame game;
    private final LanguageData.World   world;
    private final Array<LanguageData.NpcDialogue> dialogues;

    private Phase phase       = Phase.INTRO;
    private float phaseTimer  = 0f;
    private int   dIndex      = 0;
    private int   correct     = 0;
    private int   score       = 0;
    private int   bossHP      = 100;

    private boolean answered    = false;
    private boolean timedOut    = false;
    private int     chosenIndex = -1;
    private float   timeLeft    = TIME_LIMIT;
    private float   feedTimer   = 0f;

    // ── Gráficos ─────────────────────────────────────────────────────────────
    private BitmapFont fontTitle, fontMed, fontSmall;
    private GlyphLayout layout;
    private Texture pixel;

    private float[] optX = new float[4];
    private float[] optY = new float[4];
    private float   optW, optH;

    public BossScreen(EnglishAdventureGame game, LanguageData.World world) {
        this.game      = game;
        this.world     = world;
        this.dialogues = LanguageData.getBossDialogues(world);

        fontTitle = new BitmapFont(); fontTitle.getData().setScale(3.5f);
        fontMed   = new BitmapFont(); fontMed  .getData().setScale(2.8f);
        fontSmall = new BitmapFont(); fontSmall.getData().setScale(2.2f);
        layout    = new GlyphLayout();

        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE); pm.fill();
        pixel = new Texture(pm);
        pm.dispose();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private LanguageData.NpcDialogue current() { return dialogues.get(dIndex); }

    private void onAnswer(boolean ok) {
        if (ok) {
            AudioManager.playCorrect();
            bossHP  = Math.max(0, bossHP - 25);
            score  += 15;
            correct++;
            game.playerData.translatorRepair =
                    Math.min(100, game.playerData.translatorRepair + 4);
        } else {
            AudioManager.playWrong();
            bossHP = Math.min(100, bossHP + 10);
        }
    }

    private void nextDialogue() {
        dIndex++;
        if (dIndex >= dialogues.size || bossHP <= 0) {
            endBattle();
            return;
        }
        answered    = false;
        timedOut    = false;
        chosenIndex = -1;
        timeLeft    = TIME_LIMIT;
        feedTimer   = 0f;
    }

    private void endBattle() {
        if (bossHP <= 0) {
            // VICTORIA — otorgar gema
            game.playerData.gemsCollected[world.index] = true;
            int xpGained    = 80 + correct * 10;
            int coinsGained = 60;
            game.playerData.addXP(xpGained);
            game.playerData.addCoins(coinsGained);
            game.playerData.setWorldStars(world.index, 3); // boss = 3 estrellas
            game.playerData.translatorRepair =
                    Math.min(100, game.playerData.translatorRepair + 10);
            SaveManager.savePlayer(game.playerData);
            SaveManager.saveWorldProgress(world.id, 2, 3, score);
            XPSystem.checkAchievements(game.playerData);
            AudioManager.playGem();
            phase = Phase.WIN;
        } else {
            phase = Phase.LOSE;
        }
        phaseTimer = 0f;
    }

    // ── Screen ────────────────────────────────────────────────────────────────

    @Override
    public void render(float delta) {
        int sw = Gdx.graphics.getWidth();
        int sh = Gdx.graphics.getHeight();

        BgRenderer.clear();

        phaseTimer += delta;

        switch (phase) {
            case INTRO:  renderIntro(sw, sh, delta); break;
            case BATTLE: renderBattle(sw, sh, delta); break;
            case WIN:    renderWin(sw, sh); break;
            case LOSE:   renderLose(sw, sh); break;
        }
    }

    // ── Intro ─────────────────────────────────────────────────────────────────

    private void renderIntro(int sw, int sh, float delta) {
        game.batch.begin();
        BgRenderer.draw(game.batch);

        float cx = sw / 2f;

        // Título dramático
        fontTitle.setColor(RED);
        String warning = "EL CAOS CULTURAL ATACA!";
        layout.setText(fontTitle, warning);
        float ws = 1f;
        if (layout.width > sw - 40f) { ws = (sw - 40f) / layout.width; fontTitle.getData().setScale(3.5f * ws); layout.setText(fontTitle, warning); }
        fontTitle.draw(game.batch, warning, cx - layout.width / 2f + 1.5f, sh * 0.88f);
        fontTitle.draw(game.batch, warning, cx - layout.width / 2f, sh * 0.88f);
        fontTitle.getData().setScale(3.5f);

        // Nombre del boss
        fontMed.setColor(world.accentColor);
        String bossLabel = LanguageData.getBossName(world);
        layout.setText(fontMed, bossLabel);
        fontMed.draw(game.batch, bossLabel, cx - layout.width / 2f, sh * 0.72f);

        // Texto de intro (multi-línea manual)
        fontSmall.setColor(YELLOW);
        String[] lines = LanguageData.getBossIntro(world).split("\n");
        float ly = sh * 0.58f;
        for (String line : lines) {
            layout.setText(fontSmall, line);
            fontSmall.draw(game.batch, line, cx - layout.width / 2f, ly);
            ly -= sh * 0.065f;
        }

        // Cuenta regresiva pulsante
        float alpha = 0.6f + (float) Math.sin(phaseTimer * 4) * 0.4f;
        fontMed.setColor(1f, 0.9f, 0.2f, Math.max(0f, alpha));
        String countdown = phaseTimer < INTRO_DURATION - 0.5f ? "Preparate..." : "COMIENZA!";
        layout.setText(fontMed, countdown);
        fontMed.draw(game.batch, countdown, cx - layout.width / 2f, sh * 0.18f);
        fontMed.setColor(WHITE);

        game.batch.end();

        if (phaseTimer >= INTRO_DURATION) {
            phase      = Phase.BATTLE;
            phaseTimer = 0f;
        }
    }

    // ── Batalla ───────────────────────────────────────────────────────────────

    private void renderBattle(int sw, int sh, float delta) {
        // Timer
        if (!answered) {
            timeLeft -= delta;
            if (timeLeft <= 0f) {
                timeLeft = 0f; answered = true; timedOut = true;
                feedTimer = FEEDBACK_DELAY;
                onAnswer(false);
            }
        } else {
            feedTimer -= delta;
            if (feedTimer <= 0f) {
                if (bossHP <= 0) { endBattle(); return; }
                nextDialogue();
            }
        }
        if (dIndex >= dialogues.size) return;

        LanguageData.NpcDialogue dlg = current();
        float cx     = sw / 2f;
        float margin = sw * 0.04f;
        float barW   = sw * 0.72f;

        game.batch.begin();
        BgRenderer.draw(game.batch);

        // ── Encabezado: Nombre del mundo y Jefe ──────────────────────────
        fontTitle.setColor(RED);
        String bossLabel = "JEFE: " + LanguageData.getBossName(world);
        layout.setText(fontTitle, bossLabel);
        float bs = 1f;
        if (layout.width > sw - margin * 2) { bs = (sw - margin * 2) / layout.width; fontTitle.getData().setScale(3.5f * bs); layout.setText(fontTitle, bossLabel); }
        fontTitle.draw(game.batch, bossLabel, cx - layout.width / 2f + 1.5f, sh - 20f);
        fontTitle.draw(game.batch, bossLabel, cx - layout.width / 2f, sh - 20f);
        fontTitle.getData().setScale(3.5f);

        // Pregunta X/Y
        fontSmall.setColor(WHITE);
        String prog = "Pregunta " + (dIndex + 1) + "/" + dialogues.size
                + "  Aciertos: " + correct;
        layout.setText(fontSmall, prog);
        fontSmall.draw(game.batch, prog, cx - layout.width / 2f, sh - 64f);

        // ── HP del Jefe (barra roja) ──────────────────────────────────────
        float barX  = (sw - barW) / 2f;
        float barY  = sh - 92f;
        float barH  = 20f;
        float hpPct = bossHP / 100f;

        game.batch.setColor(DARK_GRAY); game.batch.draw(pixel, barX, barY, barW, barH);
        // Color de HP según estado
        Color hpColor = hpPct > 0.6f ? RED : hpPct > 0.3f ? YELLOW : GREEN;
        game.batch.setColor(hpColor);   game.batch.draw(pixel, barX, barY, barW * hpPct, barH);
        game.batch.setColor(WHITE);
        fontSmall.setColor(RED);
        String hpLabel = "HP del Jefe: " + bossHP + "%";
        layout.setText(fontSmall, hpLabel);
        fontSmall.draw(game.batch, hpLabel, cx - layout.width / 2f, barY - 4f);

        // ── Barra de tiempo ───────────────────────────────────────────────
        float tW = sw * 0.32f, tH = 14f;
        float tX = sw - tW - margin, tY = sh - margin - 50f;
        float tPct = Math.max(0f, timeLeft / TIME_LIMIT);
        Color tColor = tPct > 0.5f ? GREEN : tPct > 0.25f ? YELLOW : RED;
        game.batch.setColor(DARK_GRAY); game.batch.draw(pixel, tX, tY, tW, tH);
        game.batch.setColor(tColor);   game.batch.draw(pixel, tX, tY, tW * tPct, tH);
        game.batch.setColor(WHITE);
        fontSmall.setColor(new Color(0.58f, 0.76f, 0.90f, 1f));
        String timeStr = (int) Math.ceil(timeLeft) + "s";
        layout.setText(fontSmall, timeStr);
        fontSmall.draw(game.batch, timeStr, tX + (tW - layout.width) / 2f, tY - 6f);

        // ── Cuadro del diálogo del Jefe ───────────────────────────────────
        float boxW = sw * 0.90f, boxH = sh * 0.21f;
        float boxX = (sw - boxW) / 2f, boxY = sh * 0.52f;
        game.batch.setColor(new Color(0.30f, 0.04f, 0.04f, 0.92f));
        game.batch.draw(pixel, boxX, boxY, boxW, boxH);
        game.batch.setColor(RED);
        float b = 2.5f;
        game.batch.draw(pixel, boxX - b, boxY - b, boxW + b*2, b);
        game.batch.draw(pixel, boxX - b, boxY + boxH, boxW + b*2, b);
        game.batch.draw(pixel, boxX - b, boxY, b, boxH);
        game.batch.draw(pixel, boxX + boxW, boxY, b, boxH);
        game.batch.setColor(WHITE);

        fontSmall.setColor(RED);
        fontSmall.draw(game.batch, dlg.npcName + ":", boxX + 10f, boxY + boxH - 10f);

        fontMed.setColor(YELLOW);
        layout.setText(fontMed, dlg.npcMessage);
        if (layout.width > boxW - 20f) {
            fontMed.getData().setScale(2.8f * (boxW - 20f) / layout.width);
            layout.setText(fontMed, dlg.npcMessage);
        }
        fontMed.draw(game.batch, dlg.npcMessage,
                boxX + (boxW - layout.width) / 2f, boxY + boxH - 40f);
        fontMed.getData().setScale(2.8f);

        fontSmall.setColor(new Color(0.75f, 0.75f, 0.75f, 1f));
        layout.setText(fontSmall, dlg.hint);
        fontSmall.draw(game.batch, dlg.hint, boxX + (boxW - layout.width) / 2f, boxY + 16f);

        // ── Opciones ─────────────────────────────────────────────────────
        optW = sw * 0.88f;
        optH = sh * 0.092f;
        float oX = (sw - optW) / 2f;
        float oY = boxY - 16f - optH;
        float oPad = 9f;

        for (int i = 0; i < dlg.options.length; i++) {
            optX[i] = oX;
            optY[i] = oY - i * (optH + oPad);

            Color btnCol;
            if (answered) {
                if (i == dlg.correctIndex)  btnCol = new Color(0.10f, 0.55f, 0.15f, 1f);
                else if (i == chosenIndex)  btnCol = new Color(0.65f, 0.08f, 0.08f, 1f);
                else                        btnCol = new Color(0.20f, 0.20f, 0.20f, 1f);
            } else {
                btnCol = new Color(0.30f, 0.06f, 0.06f, 1f); // rojo oscuro de boss
            }
            game.batch.setColor(btnCol);
            game.batch.draw(pixel, optX[i], optY[i], optW, optH);
            game.batch.setColor(WHITE);

            String optTxt = (i + 1) + ". " + dlg.options[i];
            if (answered) {
                if (i == dlg.correctIndex) fontMed.setColor(GREEN);
                else if (i == chosenIndex) fontMed.setColor(RED);
                else                       fontMed.setColor(GRAY);
            } else {
                fontMed.setColor(WHITE);
            }
            layout.setText(fontMed, optTxt);
            if (layout.width > optW - 16f) {
                fontMed.getData().setScale(2.8f * (optW - 16f) / layout.width);
                layout.setText(fontMed, optTxt);
            }
            fontMed.draw(game.batch, optTxt,
                    optX[i] + (optW - layout.width) / 2f,
                    optY[i] + optH * 0.65f);
            fontMed.getData().setScale(2.8f);
        }
        fontMed.setColor(WHITE);

        // ── Feedback ─────────────────────────────────────────────────────
        if (answered) {
            String feedMsg = timedOut ? "Tiempo agotado! " + dlg.options[dlg.correctIndex]
                    : chosenIndex == dlg.correctIndex ? dlg.feedbackCorrect : dlg.feedbackWrong;
            Color feedColor = timedOut ? RED
                    : chosenIndex == dlg.correctIndex ? GREEN : RED;
            fontSmall.setColor(feedColor);
            layout.setText(fontSmall, feedMsg);
            if (layout.width > sw - 20f) {
                fontSmall.getData().setScale(2.2f * (sw - 20f) / layout.width);
                layout.setText(fontSmall, feedMsg);
            }
            fontSmall.draw(game.batch, feedMsg, cx - layout.width / 2f, optY[3] - 16f);
            fontSmall.getData().setScale(2.2f);
        }

        game.batch.end();

        // ── Input ─────────────────────────────────────────────────────────
        if (!answered && Gdx.input.justTouched()) {
            float tx = Gdx.input.getX(), ty = sh - Gdx.input.getY();
            for (int i = 0; i < dlg.options.length; i++) {
                if (tx >= optX[i] && tx <= optX[i] + optW
                 && ty >= optY[i] && ty <= optY[i] + optH) {
                    answered = true; timedOut = false;
                    chosenIndex = i; feedTimer = FEEDBACK_DELAY;
                    onAnswer(i == dlg.correctIndex);
                    break;
                }
            }
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE) || Gdx.input.isKeyJustPressed(Input.Keys.BACK)) {
            game.setScreen(new WorldMapScreen(game));
        }
    }

    // ── Victoria ─────────────────────────────────────────────────────────────

    private void renderWin(int sw, int sh) {
        float cx = sw / 2f;
        game.batch.begin();
        BgRenderer.draw(game.batch);

        // Pulso de color dorado
        float pulse = 0.7f + (float) Math.sin(phaseTimer * 3) * 0.3f;
        fontTitle.setColor(GOLD.r, GOLD.g, GOLD.b, pulse);
        String win1 = "JEFE DERROTADO!";
        layout.setText(fontTitle, win1);
        fontTitle.draw(game.batch, win1, cx - layout.width / 2f, sh * 0.80f);
        fontTitle.setColor(WHITE);

        fontMed.setColor(GOLD);
        String gemStr = "Has obtenido la " + LanguageData.getGemName(world) + "!";
        layout.setText(fontMed, gemStr);
        float gs = 1f;
        if (layout.width > sw - 40f) { gs = (sw - 40f) / layout.width; fontMed.getData().setScale(2.8f * gs); layout.setText(fontMed, gemStr); }
        fontMed.draw(game.batch, gemStr, cx - layout.width / 2f, sh * 0.64f);
        fontMed.getData().setScale(2.8f);

        fontMed.setColor(new Color(0.58f, 0.76f, 0.90f, 1f));
        String gemCount = "Gemas: " + game.playerData.totalGems() + "/5";
        layout.setText(fontMed, gemCount);
        fontMed.draw(game.batch, gemCount, cx - layout.width / 2f, sh * 0.50f);

        fontSmall.setColor(WHITE);
        String tap = "Toca para volver al Mapa Mundial";
        layout.setText(fontSmall, tap);
        fontSmall.draw(game.batch, tap, cx - layout.width / 2f, sh * 0.18f);

        game.batch.end();

        if (Gdx.input.justTouched() && phaseTimer > 1.0f) {
            game.setScreen(new WorldMapScreen(game));
        }
    }

    // ── Derrota ───────────────────────────────────────────────────────────────

    private void renderLose(int sw, int sh) {
        float cx = sw / 2f;
        game.batch.begin();
        BgRenderer.draw(game.batch);

        fontTitle.setColor(RED);
        String lose1 = "El Caos Cultural te venció...";
        layout.setText(fontTitle, lose1);
        float ls = 1f;
        if (layout.width > sw - 40f) { ls = (sw - 40f) / layout.width; fontTitle.getData().setScale(3.5f * ls); layout.setText(fontTitle, lose1); }
        fontTitle.draw(game.batch, lose1, cx - layout.width / 2f, sh * 0.72f);
        fontTitle.getData().setScale(3.5f);

        fontMed.setColor(YELLOW);
        String lose2 = "El jefe sigue en " + world.displayName + ".";
        layout.setText(fontMed, lose2);
        fontMed.draw(game.batch, lose2, cx - layout.width / 2f, sh * 0.55f);

        fontSmall.setColor(new Color(0.7f, 0.7f, 0.7f, 1f));
        String hint = "Repasa el vocabulario y vuelve a intentarlo.";
        layout.setText(fontSmall, hint);
        fontSmall.draw(game.batch, hint, cx - layout.width / 2f, sh * 0.40f);

        fontSmall.setColor(WHITE);
        String tap = "Toca para volver al Mapa";
        layout.setText(fontSmall, tap);
        fontSmall.draw(game.batch, tap, cx - layout.width / 2f, sh * 0.18f);

        game.batch.end();

        if (Gdx.input.justTouched() && phaseTimer > 1.0f) {
            game.setScreen(new WorldMapScreen(game));
        }
    }

    @Override public void show()   { phase = Phase.INTRO; phaseTimer = 0f; AudioManager.playMusic("boss"); }
    @Override public void resize(int w, int h) {}
    @Override public void hide()   {}
    @Override public void pause()  { AudioManager.pauseMusic(); }
    @Override public void resume() { AudioManager.resumeMusic(); }

    @Override
    public void dispose() {
        fontTitle.dispose(); fontMed.dispose(); fontSmall.dispose();
        if (pixel != null) pixel.dispose();
    }
}