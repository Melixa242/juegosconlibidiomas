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
 * ConversationScreen — Duelos de idioma con NPCs.
 *
 * El NPC habla en su idioma y el jugador debe elegir la respuesta correcta.
 * En vez de espadas, los "enemigos" son malentendidos culturales.
 *
 * Mecánicas:
 *   - 4 opciones de respuesta, toca una zona horizontal de la pantalla
 *   - Barra de tiempo (12s por pregunta)
 *   - Barra del "traductor roto" — sube con cada respuesta correcta
 *   - Barra de "malentendido" (vida del oponente) — baja con respuestas correctas
 *   - Streak bonus: 3+ seguidas = daño doble al malentendido
 *   - Al finalizar → estrellas + vuelta al mapa mundial
 */
public class ConversationScreen implements Screen {

    // ── Paleta "Embajador Elegante" ──────────────────────────────────────────
    private static final Color WHITE      = new Color(0.93f, 0.91f, 0.86f, 1f); // crema cálido
    private static final Color YELLOW     = new Color(0.88f, 0.73f, 0.32f, 1f); // dorado antiguo
    private static final Color CYAN       = new Color(0.58f, 0.76f, 0.90f, 1f); // azul acero suave
    private static final Color GRAY       = new Color(0.45f, 0.47f, 0.55f, 1f); // gris pizarra
    private static final Color GREEN      = new Color(0.22f, 0.72f, 0.35f, 1f); // verde esmeralda
    private static final Color RED        = new Color(0.75f, 0.12f, 0.12f, 1f); // rojo oscuro
    private static final Color DARK_GRAY  = new Color(0.12f, 0.14f, 0.22f, 1f); // azul noche

    private static final float TIME_LIMIT     = 14f;
    private static final float FEEDBACK_DELAY = 1.2f;

    // ── Estado del juego ─────────────────────────────────────────────────────
    private final EnglishAdventureGame game;
    private final LanguageData.World world;
    private final Array<LanguageData.NpcDialogue> dialogues;

    private int   dIndex      = 0;     // índice del diálogo actual
    private int   score       = 0;
    private int   correct     = 0;
    private int   streak      = 0;
    private int   misunder    = 100;   // "vida" del malentendido cultural (baja con aciertos)

    private boolean answered    = false;
    private boolean timedOut    = false;
    private int     chosenIndex = -1;
    private float   timeLeft    = TIME_LIMIT;
    private float   feedTimer   = 0f;

    // ── Gráficos ─────────────────────────────────────────────────────────────
    private BitmapFont fontTitle, fontMed, fontSmall;
    private GlyphLayout layout;
    private Texture pixel;
    private Texture worldThumb;

    // Zonas táctiles de las 4 opciones
    private float[] optX = new float[4];
    private float[] optY = new float[4];
    private float   optW, optH;

    public ConversationScreen(EnglishAdventureGame game, LanguageData.World world) {
        this.game      = game;
        this.world     = world;
        this.dialogues = LanguageData.getDialogues(world);

        fontTitle = new BitmapFont(); fontTitle.getData().setScale(3.8f);
        fontMed   = new BitmapFont(); fontMed  .getData().setScale(2.9f);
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
        } catch (Exception e) {
            worldThumb = null;
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private LanguageData.NpcDialogue current() {
        return dialogues.get(dIndex);
    }

    private void nextDialogue() {
        dIndex++;
        if (dIndex >= dialogues.size) { endConversation(); return; }
        answered    = false;
        timedOut    = false;
        chosenIndex = -1;
        timeLeft    = TIME_LIMIT;
        feedTimer   = 0f;
    }

    private void onAnswer(boolean isCorrect) {
        if (isCorrect) {
            AudioManager.playCorrect();
            streak++;
            int dmg = 20 + (streak >= 3 ? 20 : 0);
            misunder = Math.max(0, misunder - dmg);
            score   += 10 + (streak >= 3 ? 10 : 0);
            correct++;
            game.playerData.translatorRepair =
                    Math.min(100, game.playerData.translatorRepair + 5);
        } else {
            AudioManager.playWrong();
            streak = 0;
            misunder = Math.min(100, misunder + 8);
        }
    }

    private void endConversation() {
        int total   = dialogues.size;
        int stars   = XPSystem.calcStars(correct, total);
        stars       = Math.max(1, stars);

        int xpGained    = XPSystem.XP_BATTLE + stars * 5;
        int coinsGained = stars == 3 ? XPSystem.COINS_3STARS
                        : stars == 2 ? XPSystem.COINS_2STARS
                        : XPSystem.COINS_1STAR;

        game.playerData.setWorldStars(world.index, stars);
        game.playerData.addXP(xpGained);
        game.playerData.addCoins(coinsGained);
        // Reparación extra del traductor al completar conversación
        game.playerData.translatorRepair =
                Math.min(100, game.playerData.translatorRepair + stars * 3);
        SaveManager.savePlayer(game.playerData);
        SaveManager.saveWorldProgress(world.id, 1, stars, score);
        XPSystem.checkAchievements(game.playerData);

        game.setScreen(new ResultScreen(game, world, stars, score,
                correct, total, xpGained, coinsGained));
    }

    // ── Screen ────────────────────────────────────────────────────────────────

    @Override
    public void render(float delta) {
        int sw = Gdx.graphics.getWidth();
        int sh = Gdx.graphics.getHeight();

        BgRenderer.clear();

        // ── Timer ────────────────────────────────────────────────────────
        if (!answered) {
            timeLeft -= delta;
            if (timeLeft <= 0f) {
                timeLeft = 0f; answered = true; timedOut = true; chosenIndex = -1;
                feedTimer = FEEDBACK_DELAY;
                AudioManager.playTimeout();
                onAnswer(false);
            }
        } else {
            feedTimer -= delta;
            if (feedTimer <= 0f) {
                if (misunder <= 0) { endConversation(); return; }
                nextDialogue();
            }
        }

        if (dIndex >= dialogues.size) return;
        LanguageData.NpcDialogue dlg = current();

        game.batch.begin();
        BgRenderer.draw(game.batch);

        // ── Barra superior: nombre del mundo + pregunta X/Y ─────────────
        fontTitle.setColor(world.accentColor);
        String worldLabel = world.displayName + " (" + world.language + ")";
        layout.setText(fontTitle, worldLabel);
        fontTitle.draw(game.batch, worldLabel, (sw - layout.width) / 2f + 1.5f, sh - 20f);
        fontTitle.draw(game.batch, worldLabel, (sw - layout.width) / 2f, sh - 20f);

        fontSmall.setColor(WHITE);
        String prog = "Dialogo " + (dIndex + 1) + "/" + dialogues.size
                + "  |  Aciertos: " + correct + "  |  Streak: " + streak;
        layout.setText(fontSmall, prog);
        fontSmall.draw(game.batch, prog, (sw - layout.width) / 2f, sh - 62f);

        // ── Barra del malentendido (rojo, baja con aciertos) ─────────────
        float barW = sw * 0.7f, barH = 18f;
        float barX = (sw - barW) / 2f;
        float barY = sh - 96f;
        float misunderPct = misunder / 100f;
        game.batch.setColor(DARK_GRAY); game.batch.draw(pixel, barX, barY, barW, barH);
        game.batch.setColor(RED);       game.batch.draw(pixel, barX, barY, barW * misunderPct, barH);
        game.batch.setColor(WHITE);
        fontSmall.setColor(new Color(1f, 0.6f, 0.6f, 1f));
        String misLabel = "Malentendido: " + misunder + "%";
        layout.setText(fontSmall, misLabel);
        fontSmall.draw(game.batch, misLabel, (sw - layout.width) / 2f, barY - 4f);

        // ── Barra del traductor (verde, sube con el progreso) ─────────────
        float tBarY = barY - 36f;
        float tPct  = game.playerData.translatorRepair / 100f;
        game.batch.setColor(DARK_GRAY); game.batch.draw(pixel, barX, tBarY, barW, barH);
        Color tColor = tPct < 0.4f ? RED : tPct < 0.7f ? YELLOW : GREEN;
        game.batch.setColor(tColor); game.batch.draw(pixel, barX, tBarY, barW * tPct, barH);
        game.batch.setColor(WHITE);
        fontSmall.setColor(CYAN);
        String tLabel = "Traductor: " + game.playerData.translatorRepair + "% — "
                + game.playerData.getTranslatorTitle();
        layout.setText(fontSmall, tLabel);
        fontSmall.draw(game.batch, tLabel, (sw - layout.width) / 2f, tBarY - 4f);

        // ── Barra de tiempo ───────────────────────────────────────────────
        float tBarTimeW = sw * 0.35f, tBarTimeH = 16f;
        float tBarTimeX = sw - tBarTimeW - 16f, tBarTimeY = sh - 64f;
        float tPctTime  = Math.max(0f, timeLeft / TIME_LIMIT);
        Color timeColor = tPctTime > 0.5f ? GREEN : tPctTime > 0.25f ? YELLOW : RED;
        game.batch.setColor(DARK_GRAY); game.batch.draw(pixel, tBarTimeX, tBarTimeY, tBarTimeW, tBarTimeH);
        game.batch.setColor(timeColor); game.batch.draw(pixel, tBarTimeX, tBarTimeY, tBarTimeW * tPctTime, tBarTimeH);
        game.batch.setColor(WHITE);
        fontSmall.setColor(CYAN);
        String timeStr = (int) Math.ceil(timeLeft) + "s";
        layout.setText(fontSmall, timeStr);
        fontSmall.draw(game.batch, timeStr, tBarTimeX + (tBarTimeW - layout.width) / 2f, tBarTimeY - 6f);

        // ── Cuadro NPC ────────────────────────────────────────────────────
        float boxW = sw * 0.90f, boxH = sh * 0.22f;
        float boxX = (sw - boxW) / 2f, boxY = sh * 0.52f;
        game.batch.setColor(new Color(world.bgColor.r + 0.08f,
                                      world.bgColor.g + 0.08f,
                                      world.bgColor.b + 0.08f, 0.9f));
        game.batch.draw(pixel, boxX, boxY, boxW, boxH);
        // Borde
        game.batch.setColor(world.accentColor);
        float b = 2.5f;
        game.batch.draw(pixel, boxX - b, boxY - b, boxW + b*2, b);
        game.batch.draw(pixel, boxX - b, boxY + boxH, boxW + b*2, b);
        game.batch.draw(pixel, boxX - b, boxY, b, boxH);
        game.batch.draw(pixel, boxX + boxW, boxY, b, boxH);
        game.batch.setColor(WHITE);

        // Avatar del mundo (esquina derecha del cuadro NPC)
        if (worldThumb != null) {
            float avSize = boxH * 0.72f;
            game.batch.setColor(1f, 1f, 1f, 0.80f);
            game.batch.draw(worldThumb,
                    boxX + boxW - avSize - 6f, boxY + (boxH - avSize) / 2f,
                    avSize, avSize);
            game.batch.setColor(WHITE);
        }

        // Nombre del NPC
        fontSmall.setColor(world.accentColor);
        fontSmall.draw(game.batch, dlg.npcName + ":", boxX + 10f, boxY + boxH - 10f);

        // Mensaje del NPC
        fontMed.setColor(YELLOW);
        String npcMsg = dlg.npcMessage;
        layout.setText(fontMed, npcMsg);
        // Escalar si no cabe
        float msgScale = 1f;
        if (layout.width > boxW - 20f) {
            msgScale = (boxW - 20f) / layout.width;
            fontMed.getData().setScale(2.9f * msgScale);
            layout.setText(fontMed, npcMsg);
        }
        fontMed.draw(game.batch, npcMsg, boxX + (boxW - layout.width) / 2f,
                     boxY + boxH - 42f);
        fontMed.getData().setScale(2.9f);

        // Pista (hint) en gris pequeño
        fontSmall.setColor(new Color(0.75f, 0.75f, 0.75f, 1f));
        layout.setText(fontSmall, dlg.hint);
        fontSmall.draw(game.batch, dlg.hint, boxX + (boxW - layout.width) / 2f,
                       boxY + 18f);

        // ── Opciones (4 filas horizontales) ──────────────────────────────
        optW = sw * 0.88f;
        optH = sh * 0.095f;
        float optStartX = (sw - optW) / 2f;
        float optStartY = boxY - 18f - optH;
        float optPad    = 10f;

        for (int i = 0; i < dlg.options.length; i++) {
            optX[i] = optStartX;
            optY[i] = optStartY - i * (optH + optPad);

            // Color del botón según estado
            Color btnColor;
            if (answered) {
                if (i == dlg.correctIndex)  btnColor = new Color(0.10f, 0.55f, 0.15f, 1f);
                else if (i == chosenIndex)  btnColor = new Color(0.60f, 0.10f, 0.10f, 1f);
                else                        btnColor = new Color(0.20f, 0.20f, 0.20f, 1f);
            } else {
                btnColor = new Color(0.18f, 0.14f, 0.40f, 1f); // índigo oscuro
            }

            game.batch.setColor(btnColor);
            game.batch.draw(pixel, optX[i], optY[i], optW, optH);
            game.batch.setColor(WHITE);

            // Texto de la opción
            String optText = (i + 1) + ". " + dlg.options[i];
            if (answered) {
                if (i == dlg.correctIndex) fontMed.setColor(GREEN);
                else if (i == chosenIndex) fontMed.setColor(RED);
                else                       fontMed.setColor(GRAY);
            } else {
                fontMed.setColor(WHITE);
            }
            layout.setText(fontMed, optText);
            float optTextScale = 1f;
            if (layout.width > optW - 16f) {
                optTextScale = (optW - 16f) / layout.width;
                fontMed.getData().setScale(2.9f * optTextScale);
                layout.setText(fontMed, optText);
            }
            fontMed.draw(game.batch, optText,
                         optX[i] + (optW - layout.width) / 2f,
                         optY[i] + optH * 0.65f);
            fontMed.getData().setScale(2.9f);
        }
        fontMed.setColor(WHITE);

        // ── Feedback ─────────────────────────────────────────────────────
        if (answered) {
            String msg;
            Color  msgColor;
            if (timedOut) {
                msg = "¡Tiempo agotado! Respuesta: " + dlg.options[dlg.correctIndex];
                msgColor = RED;
            } else {
                boolean ok = chosenIndex == dlg.correctIndex;
                msg      = ok ? dlg.feedbackCorrect : dlg.feedbackWrong;
                msgColor = ok ? GREEN : RED;
            }
            fontSmall.setColor(msgColor);
            layout.setText(fontSmall, msg);
            if (layout.width > sw - 20f) {
                fontSmall.getData().setScale(2.2f * (sw - 20f) / layout.width);
                layout.setText(fontSmall, msg);
            }
            fontSmall.draw(game.batch, msg, (sw - layout.width) / 2f,
                           optY[3] - 18f);
            fontSmall.getData().setScale(2.2f);
        } else {
            fontSmall.setColor(GRAY);
            String inst = "Toca una opcion para responder";
            layout.setText(fontSmall, inst);
            fontSmall.draw(game.batch, inst, (sw - layout.width) / 2f,
                           optY[3] - 18f);
        }

        game.batch.end();

        // ── Input ─────────────────────────────────────────────────────────
        if (!answered && Gdx.input.justTouched()) {
            float tx = Gdx.input.getX();
            float ty = sh - Gdx.input.getY();

            for (int i = 0; i < dlg.options.length; i++) {
                if (tx >= optX[i] && tx <= optX[i] + optW
                 && ty >= optY[i] && ty <= optY[i] + optH) {
                    answered    = true;
                    timedOut    = false;
                    chosenIndex = i;
                    feedTimer   = FEEDBACK_DELAY;
                    onAnswer(i == dlg.correctIndex);
                    break;
                }
            }
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)
         || Gdx.input.isKeyJustPressed(Input.Keys.BACK)) {
            game.setScreen(new WorldMapScreen(game));
        }
    }

    @Override public void show()   { AudioManager.playWorldMusic(world); }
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
