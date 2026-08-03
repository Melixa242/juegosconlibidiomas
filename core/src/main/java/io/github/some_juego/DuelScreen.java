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
 * DuelScreen — Modo 2 Jugadores Local: Duelo de Traducciones.
 *
 * Dos jugadores comparten el mismo dispositivo (uno sostiene el extremo superior).
 * 60 segundos en total, 10 preguntas, se alternan turnos.
 * Al terminar muestra el ganador con diferencia de puntos.
 */
public class DuelScreen implements Screen {

    // ── Fases ─────────────────────────────────────────────────────────────────
    private enum Phase { INTRO, TURN_ANNOUNCE, BATTLE, RESULT }

    // ── Paleta "Embajador Elegante" ──────────────────────────────────────────
    private static final Color WHITE  = new Color(0.93f, 0.91f, 0.86f, 1f);
    private static final Color YELLOW = new Color(0.88f, 0.73f, 0.32f, 1f);
    private static final Color RED    = new Color(0.75f, 0.12f, 0.12f, 1f);
    private static final Color GREEN  = new Color(0.22f, 0.72f, 0.35f, 1f);
    private static final Color BLUE   = new Color(0.18f, 0.38f, 0.78f, 1f); // azul índigo
    private static final Color ORANGE = new Color(0.85f, 0.55f, 0.15f, 1f); // naranja dorado
    private static final Color DARK   = new Color(0.12f, 0.14f, 0.22f, 1f);
    private static final Color GRAY   = new Color(0.45f, 0.47f, 0.55f, 1f);

    private static final float TOTAL_TIME    = 60f;
    private static final float FEEDBACK_WAIT = 1.0f;
    private static final float ANNOUNCE_TIME = 2.0f;

    // ── Estado ────────────────────────────────────────────────────────────────
    private Phase  phase       = Phase.INTRO;
    private float  phaseTimer  = 0f;
    private int    currentPlayer = 0; // 0 o 1
    private int[]  scores      = {0, 0};
    private float  timeLeft    = TOTAL_TIME;
    private int    qIndex      = 0;
    private boolean answered   = false;
    private boolean timedOut   = false;
    private int     chosen     = -1;
    private float   feedTimer  = 0f;

    private static final int MAX_QUESTIONS = 10;
    private Array<LanguageData.VocabCard> questions = new Array<>();
    private Array<Color>                  worldColors = new Array<>();

    // ── Gráficos ──────────────────────────────────────────────────────────────
    private final EnglishAdventureGame game;
    private BitmapFont fontTitle, fontMed, fontSmall;
    private GlyphLayout layout;
    private Texture pixel;

    private float[] optX = new float[4];
    private float[] optY = new float[4];
    private float   optW, optH;

    // ── Distractor pool ───────────────────────────────────────────────────────
    private Array<String> translationPool = new Array<>();

    public DuelScreen(EnglishAdventureGame game) {
        this.game = game;

        fontTitle = new BitmapFont(); fontTitle.getData().setScale(3.2f);
        fontMed   = new BitmapFont(); fontMed  .getData().setScale(1.9f);
        fontSmall = new BitmapFont(); fontSmall.getData().setScale(2.1f);
        layout    = new GlyphLayout();

        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE); pm.fill();
        pixel = new Texture(pm); pm.dispose();

        buildPool();
    }

    // ── Preparación ───────────────────────────────────────────────────────────

    private void buildPool() {
        for (LanguageData.World w : LanguageData.World.values()) {
            for (LanguageData.VocabCard vc : LanguageData.getVocab(w)) {
                translationPool.add(vc.translation);
            }
        }

        // Seleccionar 10 preguntas de todos los mundos (mezcla)
        Array<LanguageData.VocabCard> all = new Array<>();
        Array<Color> allColors = new Array<>();
        for (LanguageData.World w : LanguageData.World.values()) {
            for (LanguageData.VocabCard vc : LanguageData.getVocab(w)) {
                all.add(vc);
                allColors.add(w.accentColor);
            }
        }
        // Mezcla determinística
        for (int i = all.size - 1; i > 0; i--) {
            int j = (i * 31337) % (i + 1);
            if (j < 0) j = -j;
            LanguageData.VocabCard tv = all.get(i); all.set(i, all.get(j)); all.set(j, tv);
            Color tc = allColors.get(i); allColors.set(i, allColors.get(j)); allColors.set(j, tc);
        }
        int take = Math.min(MAX_QUESTIONS, all.size);
        for (int i = 0; i < take; i++) {
            questions.add(all.get(i));
            worldColors.add(allColors.get(i));
        }
    }

    // ── Screen ────────────────────────────────────────────────────────────────

    @Override
    public void render(float delta) {
        int sw = Gdx.graphics.getWidth();
        int sh = Gdx.graphics.getHeight();

        BgRenderer.clear();

        phaseTimer += delta;

        switch (phase) {
            case INTRO:         renderIntro(sw, sh); break;
            case TURN_ANNOUNCE: renderTurnAnnounce(sw, sh); break;
            case BATTLE:        renderBattle(sw, sh, delta); break;
            case RESULT:        renderResult(sw, sh); break;
        }
    }

    // ── Intro ──────────────────────────────────────────────────────────────────

    private void renderIntro(int sw, int sh) {
        float cx = sw / 2f;
        game.batch.begin();
        BgRenderer.draw(game.batch);

        fontTitle.setColor(YELLOW);
        String t = "DUELO DE TRADUCCIONES";
        layout.setText(fontTitle, t);
        float ts = 1f;
        if (layout.width > sw - 40f) { ts = (sw - 40f) / layout.width; fontTitle.getData().setScale(3.2f * ts); layout.setText(fontTitle, t); }
        fontTitle.draw(game.batch, t, cx - layout.width / 2f + 1.5f, sh * 0.82f);
        fontTitle.draw(game.batch, t, cx - layout.width / 2f, sh * 0.82f);
        fontTitle.getData().setScale(3.2f);

        fontMed.setColor(ORANGE);
        String sub = "2 Jugadores — Local";
        layout.setText(fontMed, sub);
        fontMed.draw(game.batch, sub, cx - layout.width / 2f, sh * 0.68f);

        fontSmall.setColor(WHITE);
        String[] rules = {
            "60 segundos totales.",
            "Se alternan preguntas por turno.",
            "Responde rapido para sumar mas puntos.",
            "El que tenga mas puntos al final, gana!"
        };
        float ly = sh * 0.54f;
        for (String rule : rules) {
            layout.setText(fontSmall, rule);
            fontSmall.draw(game.batch, rule, cx - layout.width / 2f, ly);
            ly -= sh * 0.07f;
        }

        // Botón COMENZAR
        float btnW = sw * 0.55f, btnH = sh * 0.09f;
        float btnX = (sw - btnW) / 2f, btnY = sh * 0.10f;
        game.batch.setColor(new Color(0.15f, 0.60f, 0.20f, 1f));
        game.batch.draw(pixel, btnX, btnY, btnW, btnH);
        game.batch.setColor(WHITE);
        fontMed.setColor(WHITE);
        String btnTxt = "COMENZAR!";
        layout.setText(fontMed, btnTxt);
        fontMed.draw(game.batch, btnTxt, btnX + (btnW - layout.width) / 2f, btnY + btnH * 0.65f);

        game.batch.end();

        if (Gdx.input.justTouched()) {
            float tx = Gdx.input.getX(), ty = sh - Gdx.input.getY();
            if (tx >= btnX && tx <= btnX + btnW && ty >= btnY && ty <= btnY + btnH) {
                phase = Phase.TURN_ANNOUNCE; phaseTimer = 0f;
            }
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.BACK)) game.setScreen(new MainMenuScreen(game));
    }

    // ── Anuncio de turno ───────────────────────────────────────────────────────

    private void renderTurnAnnounce(int sw, int sh) {
        float cx = sw / 2f;
        boolean flip = (currentPlayer == 1); // P2 ve la pantalla rotada

        game.batch.begin();
        BgRenderer.draw(game.batch);

        // Panel del jugador actual
        Color playerColor = (currentPlayer == 0) ? BLUE : ORANGE;
        String playerLabel = (currentPlayer == 0) ? "JUGADOR 1" : "JUGADOR 2";
        String hint = flip ? "(Sostén el dispositivo boca arriba)" : "";

        if (flip) {
            // Para P2, dibuja texto en la mitad superior con rotación manual no disponible;
            // se usa espacio superior de la pantalla
            fontTitle.setColor(playerColor);
            layout.setText(fontTitle, playerLabel);
            float ts = 1f;
            if (layout.width > sw - 40f) { ts = (sw - 40f) / layout.width; fontTitle.getData().setScale(3.2f * ts); layout.setText(fontTitle, playerLabel); }
            fontTitle.draw(game.batch, playerLabel, cx - layout.width / 2f, sh * 0.80f);
            fontTitle.getData().setScale(3.2f);

            fontMed.setColor(YELLOW);
            String readyTxt = "TU TURNO!";
            layout.setText(fontMed, readyTxt);
            fontMed.draw(game.batch, readyTxt, cx - layout.width / 2f, sh * 0.64f);

            fontSmall.setColor(WHITE);
            layout.setText(fontSmall, hint);
            fontSmall.draw(game.batch, hint, cx - layout.width / 2f, sh * 0.52f);
        } else {
            fontTitle.setColor(playerColor);
            layout.setText(fontTitle, playerLabel);
            float ts = 1f;
            if (layout.width > sw - 40f) { ts = (sw - 40f) / layout.width; fontTitle.getData().setScale(3.2f * ts); layout.setText(fontTitle, playerLabel); }
            fontTitle.draw(game.batch, playerLabel, cx - layout.width / 2f, sh * 0.70f);
            fontTitle.getData().setScale(3.2f);

            fontMed.setColor(YELLOW);
            String readyTxt = "TU TURNO!";
            layout.setText(fontMed, readyTxt);
            fontMed.draw(game.batch, readyTxt, cx - layout.width / 2f, sh * 0.53f);
        }

        // Marcador actual
        fontSmall.setColor(WHITE);
        String sc = "J1: " + scores[0] + "   J2: " + scores[1];
        layout.setText(fontSmall, sc);
        fontSmall.draw(game.batch, sc, cx - layout.width / 2f, sh * 0.30f);

        // Tiempo restante
        fontSmall.setColor(timeLeft < 15f ? RED : GREEN);
        String ts2 = "Tiempo: " + (int) Math.ceil(timeLeft) + "s";
        layout.setText(fontSmall, ts2);
        fontSmall.draw(game.batch, ts2, cx - layout.width / 2f, sh * 0.20f);

        game.batch.end();

        if (phaseTimer >= ANNOUNCE_TIME) {
            phase = Phase.BATTLE; phaseTimer = 0f;
            answered = false; timedOut = false; chosen = -1; feedTimer = 0f;
        }
    }

    // ── Batalla ────────────────────────────────────────────────────────────────

    private void renderBattle(int sw, int sh, float delta) {
        if (!answered) {
            timeLeft -= delta;
            if (timeLeft <= 0f) {
                timeLeft = 0f; answered = true; timedOut = true;
                feedTimer = FEEDBACK_WAIT;
            }
        } else {
            feedTimer -= delta;
            if (feedTimer <= 0f) {
                advanceTurn();
                return;
            }
        }
        if (qIndex >= questions.size) { endDuel(); return; }

        LanguageData.VocabCard card = questions.get(qIndex);
        Color accent  = worldColors.get(qIndex);
        Color pColor  = (currentPlayer == 0) ? BLUE : ORANGE;
        float cx      = sw / 2f;
        float margin  = sw * 0.04f;

        // Distractores (3 del pool)
        String[] opts = buildOptions(qIndex);
        int correctIdx = findCorrectIndex(opts, card.translation);

        game.batch.begin();
        BgRenderer.draw(game.batch);

        // ── Banda de color del jugador ───────────────────────────────────
        game.batch.setColor(pColor.r, pColor.g, pColor.b, 0.25f);
        game.batch.draw(pixel, 0, sh * 0.92f, sw, sh * 0.08f);
        game.batch.setColor(WHITE);

        fontSmall.setColor(pColor);
        String pLabel = (currentPlayer == 0) ? "JUGADOR 1" : "JUGADOR 2";
        layout.setText(fontSmall, pLabel);
        fontSmall.draw(game.batch, pLabel, cx - layout.width / 2f, sh * 0.97f);

        // Marcador
        fontSmall.setColor(WHITE);
        String sc = "J1: " + scores[0] + "  |  J2: " + scores[1];
        layout.setText(fontSmall, sc);
        fontSmall.draw(game.batch, sc, cx - layout.width / 2f, sh - margin - 5f);

        // Barra de tiempo global
        float barW = sw * 0.80f, barH = 14f;
        float barX = (sw - barW) / 2f, barY = sh * 0.88f - barH - 2f;
        float tPct = Math.max(0f, timeLeft / TOTAL_TIME);
        Color tColor = tPct > 0.5f ? GREEN : tPct > 0.25f ? YELLOW : RED;
        game.batch.setColor(new Color(0.20f, 0.20f, 0.20f, 1f));
        game.batch.draw(pixel, barX, barY, barW, barH);
        game.batch.setColor(tColor);
        game.batch.draw(pixel, barX, barY, barW * tPct, barH);
        game.batch.setColor(WHITE);
        fontSmall.setColor(tColor);
        String timeStr = (int) Math.ceil(timeLeft) + "s";
        layout.setText(fontSmall, timeStr);
        fontSmall.draw(game.batch, timeStr, barX + barW + 8f, barY + barH);

        // ── Cuadro de pregunta ───────────────────────────────────────────
        float boxW = sw * 0.86f, boxH = sh * 0.22f;
        float boxX = (sw - boxW) / 2f, boxY = sh * 0.50f;
        game.batch.setColor(new Color(0.12f, 0.12f, 0.22f, 1f));
        game.batch.draw(pixel, boxX, boxY, boxW, boxH);
        game.batch.setColor(accent);
        float b = 3f;
        game.batch.draw(pixel, boxX - b, boxY - b, boxW + b*2, b);
        game.batch.draw(pixel, boxX - b, boxY + boxH, boxW + b*2, b);
        game.batch.draw(pixel, boxX - b, boxY, b, boxH);
        game.batch.draw(pixel, boxX + boxW, boxY, b, boxH);
        game.batch.setColor(WHITE);

        fontSmall.setColor(GRAY);
        fontSmall.draw(game.batch, "Traduce:", boxX + 10f, boxY + boxH - 10f);

        fontTitle.setColor(YELLOW);
        layout.setText(fontTitle, card.word);
        float ps = 1f;
        if (layout.width > boxW - 20f) { ps = (boxW - 20f) / layout.width; fontTitle.getData().setScale(3.2f * ps); layout.setText(fontTitle, card.word); }
        fontTitle.draw(game.batch, card.word, boxX + (boxW - layout.width) / 2f, boxY + boxH * 0.58f);
        fontTitle.getData().setScale(3.2f);

        fontSmall.setColor(GRAY);
        layout.setText(fontSmall, card.example);
        fontSmall.draw(game.batch, card.example, boxX + (boxW - layout.width) / 2f, boxY + 14f);

        // ── Opciones ────────────────────────────────────────────────────
        optW = sw * 0.84f;
        optH = sh * 0.11f;
        float oX  = (sw - optW) / 2f;
        float oY  = boxY - 20f - optH;
        float oPad = 14f;

        for (int i = 0; i < 4; i++) {
            optX[i] = oX;
            optY[i] = oY - i * (optH + oPad);

            Color bgC;
            if (answered) {
                if (i == correctIdx)   bgC = new Color(0.10f, 0.50f, 0.15f, 1f);
                else if (i == chosen)  bgC = new Color(0.60f, 0.08f, 0.08f, 1f);
                else                   bgC = new Color(0.15f, 0.15f, 0.22f, 1f);
            } else {
                bgC = new Color(0.15f, 0.15f, 0.22f, 1f);
            }
            game.batch.setColor(bgC);
            game.batch.draw(pixel, optX[i], optY[i], optW, optH);
            game.batch.setColor(pColor.r, pColor.g, pColor.b, 0.6f);
            game.batch.draw(pixel, optX[i], optY[i], 4f, optH);
            game.batch.setColor(WHITE);

            String optTxt = (i + 1) + ". " + opts[i];
            if (answered) {
                if (i == correctIdx)       fontMed.setColor(GREEN);
                else if (i == chosen)      fontMed.setColor(RED);
                else                       fontMed.setColor(GRAY);
            } else {
                fontMed.setColor(WHITE);
            }
            layout.setText(fontMed, optTxt);
            if (layout.width > optW - 16f) {
                fontMed.getData().setScale(2.7f * (optW - 16f) / layout.width);
                layout.setText(fontMed, optTxt);
            }
            fontMed.draw(game.batch, optTxt,
                    optX[i] + (optW - layout.width) / 2f,
                    optY[i] + optH * 0.65f);
            fontMed.getData().setScale(2.7f);
        }
        fontMed.setColor(WHITE);

        // ── Feedback ─────────────────────────────────────────────────────
        if (answered) {
            String fb;
            Color fc;
            if (timedOut) { fb = "Tiempo!"; fc = RED; }
            else if (chosen == correctIdx) { fb = "+15 puntos!"; fc = GREEN; }
            else { fb = "Incorrecto. Era: " + card.translation; fc = RED; }
            fontSmall.setColor(fc);
            layout.setText(fontSmall, fb);
            if (layout.width > sw - 20f) {
                fontSmall.getData().setScale(2.1f * (sw - 20f) / layout.width);
                layout.setText(fontSmall, fb);
            }
            fontSmall.draw(game.batch, fb, cx - layout.width / 2f, optY[3] - 16f);
            fontSmall.getData().setScale(2.1f);
        }

        // Pregunta X/total
        fontSmall.setColor(GRAY);
        String q = "Pregunta " + (qIndex + 1) + "/" + questions.size;
        layout.setText(fontSmall, q);
        fontSmall.draw(game.batch, q, cx - layout.width / 2f, sh * 0.04f);

        game.batch.end();

        // ── Input ─────────────────────────────────────────────────────────
        if (!answered && Gdx.input.justTouched()) {
            float tx = Gdx.input.getX(), ty = sh - Gdx.input.getY();
            for (int i = 0; i < 4; i++) {
                if (tx >= optX[i] && tx <= optX[i] + optW
                 && ty >= optY[i] && ty <= optY[i] + optH) {
                    answered  = true; timedOut = false;
                    chosen    = i; feedTimer = FEEDBACK_WAIT;
                    if (i == correctIdx) scores[currentPlayer] += 15;
                    break;
                }
            }
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.BACK)) game.setScreen(new MainMenuScreen(game));
    }

    private void advanceTurn() {
        qIndex++;
        if (qIndex >= questions.size || timeLeft <= 0f) { endDuel(); return; }
        currentPlayer = 1 - currentPlayer; // alterna
        phase = Phase.TURN_ANNOUNCE;
        phaseTimer = 0f;
    }

    private void endDuel() {
        // Pequeña recompensa de XP para ambos
        game.playerData.addXP(Math.max(scores[0], scores[1]) / 3);
        game.playerData.addCoins(5);
        SaveManager.savePlayer(game.playerData);
        phase = Phase.RESULT; phaseTimer = 0f;
    }

    // ── Resultado ─────────────────────────────────────────────────────────────

    private void renderResult(int sw, int sh) {
        float cx = sw / 2f;
        game.batch.begin();
        BgRenderer.draw(game.batch);

        int winner = scores[0] > scores[1] ? 0 : scores[1] > scores[0] ? 1 : -1;
        String winTxt = winner == -1 ? "EMPATE!" : "GANA JUGADOR " + (winner + 1) + "!";
        Color  winColor = winner == 0 ? BLUE : winner == 1 ? ORANGE : YELLOW;

        fontTitle.setColor(winColor);
        layout.setText(fontTitle, winTxt);
        float ws = 1f;
        if (layout.width > sw - 40f) { ws = (sw - 40f) / layout.width; fontTitle.getData().setScale(3.2f * ws); layout.setText(fontTitle, winTxt); }
        fontTitle.draw(game.batch, winTxt, cx - layout.width / 2f, sh * 0.80f);
        fontTitle.getData().setScale(3.2f);

        fontMed.setColor(BLUE);
        String s1 = "Jugador 1: " + scores[0] + " pts";
        layout.setText(fontMed, s1);
        fontMed.draw(game.batch, s1, cx - layout.width / 2f, sh * 0.62f);

        fontMed.setColor(ORANGE);
        String s2 = "Jugador 2: " + scores[1] + " pts";
        layout.setText(fontMed, s2);
        fontMed.draw(game.batch, s2, cx - layout.width / 2f, sh * 0.50f);

        if (winner >= 0) {
            fontSmall.setColor(winColor);
            int diff = Math.abs(scores[0] - scores[1]);
            String detail = "Ganó por " + diff + " puntos!";
            layout.setText(fontSmall, detail);
            fontSmall.draw(game.batch, detail, cx - layout.width / 2f, sh * 0.38f);
        }

        fontSmall.setColor(WHITE);
        String tap = "Toca para volver al menú";
        layout.setText(fontSmall, tap);
        fontSmall.draw(game.batch, tap, cx - layout.width / 2f, sh * 0.18f);

        game.batch.end();

        if (Gdx.input.justTouched() && phaseTimer > 1.0f) {
            game.setScreen(new MainMenuScreen(game));
        }
    }

    // ── Utiles ─────────────────────────────────────────────────────────────────

    private String[] buildOptions(int qi) {
        LanguageData.VocabCard card = questions.get(qi);
        String correct = card.translation;

        Array<String> distractors = new Array<>();
        for (int k = 0; k < translationPool.size && distractors.size < 3; k++) {
            String t = translationPool.get(k);
            if (!t.equals(correct) && !distractors.contains(t, false)) distractors.add(t);
        }
        while (distractors.size < 3) distractors.add("?");

        int pos = qi % 4;
        String[] opts = new String[4];
        int d = 0;
        for (int o = 0; o < 4; o++) {
            opts[o] = (o == pos) ? correct : distractors.get(d++);
        }
        return opts;
    }

    private int findCorrectIndex(String[] opts, String correct) {
        for (int i = 0; i < opts.length; i++) if (opts[i].equals(correct)) return i;
        return 0;
    }

    @Override public void show() {
        phase = Phase.INTRO; phaseTimer = 0f;
        scores[0] = 0; scores[1] = 0;
        qIndex = 0; timeLeft = TOTAL_TIME;
        currentPlayer = 0; answered = false;
    }
    @Override public void resize(int w, int h) {}
    @Override public void hide()   {}
    @Override public void pause()  {}
    @Override public void resume() {}

    @Override
    public void dispose() {
        fontTitle.dispose(); fontMed.dispose(); fontSmall.dispose();
        if (pixel != null) pixel.dispose();
    }
}