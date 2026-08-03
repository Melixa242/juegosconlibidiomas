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
 * ChallengeScreen — "Ruleta de Repaso" / Modo Desafío.
 *
 * Mezcla palabras de los 5 mundos aprendidos.
 * 60 segundos, respuesta múltiple, 3 distractores.
 * Premia XP y monedas por puntuación total.
 */
public class ChallengeScreen implements Screen {

    // ── Paleta "Embajador Elegante" ──────────────────────────────────────────
    private static final Color WHITE     = new Color(0.93f, 0.91f, 0.86f, 1f);
    private static final Color YELLOW    = new Color(0.88f, 0.73f, 0.32f, 1f);
    private static final Color RED       = new Color(0.75f, 0.12f, 0.12f, 1f);
    private static final Color GREEN     = new Color(0.22f, 0.72f, 0.35f, 1f);
    private static final Color DARK_BG   = new Color(0.12f, 0.14f, 0.22f, 1f);
    private static final Color DARK_CARD = new Color(0.18f, 0.20f, 0.32f, 1f);
    private static final Color CYAN      = new Color(0.58f, 0.76f, 0.90f, 1f);
    private static final Color GRAY      = new Color(0.45f, 0.47f, 0.55f, 1f);

    private static final float TOTAL_TIME    = 60f;
    private static final float FEEDBACK_WAIT = 1.1f;

    // ── Datos del reto ───────────────────────────────────────────────────────
    private static class Question {
        String prompt;        // "¿Qué significa X?"
        String correctAnswer;
        String[] options;     // 4 opciones
        int    correctIndex;
        Color  worldAccent;   // color del mundo de origen
    }

    private Array<Question> questions = new Array<>();
    private int   qIndex     = 0;
    private int   score      = 0;
    private int   correct    = 0;
    private float timeLeft   = TOTAL_TIME;
    private boolean answered  = false;
    private boolean timedOut  = false;
    private int     chosen    = -1;
    private float   feedTimer = 0f;
    private boolean gameOver  = false;
    private float   resultTimer = 0f;

    // ── Gráficos ─────────────────────────────────────────────────────────────
    private final EnglishAdventureGame game;
    private BitmapFont fontTitle, fontMed, fontSmall;
    private GlyphLayout layout;
    private Texture pixel;

    private float[] optX = new float[4];
    private float[] optY = new float[4];
    private float   optW, optH;

    // ── Rueda de colores para animación ──────────────────────────────────────
    private float rouletteAngle = 0f;

    public ChallengeScreen(EnglishAdventureGame game) {
        this.game = game;

        fontTitle = new BitmapFont(); fontTitle.getData().setScale(3.2f);
        fontMed   = new BitmapFont(); fontMed  .getData().setScale(1.9f);
        fontSmall = new BitmapFont(); fontSmall.getData().setScale(2.1f);
        layout    = new GlyphLayout();

        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE); pm.fill();
        pixel = new Texture(pm); pm.dispose();

        buildQuestions();
    }

    // ── Construcción de preguntas ────────────────────────────────────────────

    private void buildQuestions() {
        // Recolecta palabras de los 5 mundos
        Array<LanguageData.VocabCard> pool = new Array<>();
        Array<Color> colors = new Array<>();
        for (LanguageData.World w : LanguageData.World.values()) {
            for (LanguageData.VocabCard vc : LanguageData.getVocab(w)) {
                pool.add(vc);
                colors.add(w.accentColor);
            }
        }

        // Barajar con Fisher-Yates (semilla basada en puntaje guardado)
        for (int i = pool.size - 1; i > 0; i--) {
            int j = (int) (i * 0.6180339f) % (i + 1); // determinístico pero mezclado
            LanguageData.VocabCard tmp = pool.get(i); pool.set(i, pool.get(j)); pool.set(j, tmp);
            Color ct = colors.get(i); colors.set(i, colors.get(j)); colors.set(j, ct);
        }

        // Tomar hasta 15 cartas para el desafío
        int total = Math.min(15, pool.size);
        for (int i = 0; i < total; i++) {
            LanguageData.VocabCard card = pool.get(i);
            Question q = new Question();

            // La pregunta muestra la palabra nativa, el jugador elige la traducción
            q.prompt      = card.word;
            q.correctAnswer = card.translation;
            q.worldAccent   = colors.get(i);

            // Distractores: 3 traducciones distintas del pool
            Array<String> distractors = new Array<>();
            for (int k = 0; k < pool.size && distractors.size < 3; k++) {
                if (k == i) continue;
                String t = pool.get(k).translation;
                if (!t.equals(card.translation) && !distractors.contains(t, false)) {
                    distractors.add(t);
                }
            }
            while (distractors.size < 3) distractors.add("???");

            // Insertar respuesta correcta en posición 0-3 basada en índice
            int pos = i % 4;
            q.options = new String[4];
            int d = 0;
            for (int o = 0; o < 4; o++) {
                if (o == pos) q.options[o] = card.translation;
                else          q.options[o] = distractors.get(d++);
            }
            q.correctIndex = pos;
            questions.add(q);
        }
    }

    // ── Screen ────────────────────────────────────────────────────────────────

    @Override
    public void render(float delta) {
        int sw = Gdx.graphics.getWidth();
        int sh = Gdx.graphics.getHeight();

        BgRenderer.clear();

        rouletteAngle += delta * 40f;

        if (gameOver) {
            renderResult(sw, sh, delta);
            return;
        }
        if (qIndex >= questions.size) { endChallenge(); return; }

        // Timer y feedback
        if (!answered) {
            timeLeft -= delta;
            if (timeLeft <= 0f) {
                timeLeft  = 0f; answered = true; timedOut = true;
                feedTimer = FEEDBACK_WAIT;
                // no suma score
            }
        } else {
            feedTimer -= delta;
            if (feedTimer <= 0f) {
                qIndex++;
                if (qIndex >= questions.size || timeLeft <= 0f) { endChallenge(); return; }
                answered  = false; timedOut = false; chosen = -1; feedTimer = 0f;
            }
        }

        renderGame(sw, sh);
    }

    private void renderGame(int sw, int sh) {
        if (qIndex >= questions.size) return;
        Question q   = questions.get(qIndex);
        float cx     = sw / 2f;
        float margin = sw * 0.04f;

        game.batch.begin();
        BgRenderer.draw(game.batch);

        // ── Encabezado ──────────────────────────────────────────────────────
        fontTitle.setColor(new Color(0.55f, 0.30f, 1.00f, 1f));
        String title = "RULETA DE REPASO";
        layout.setText(fontTitle, title);
        fontTitle.draw(game.batch, title, cx - layout.width / 2f, sh - margin);

        // Pregunta X/Y
        fontSmall.setColor(CYAN);
        String prog = "Pregunta " + (qIndex + 1) + "/" + questions.size
                + "   Score: " + score + "   Aciertos: " + correct;
        layout.setText(fontSmall, prog);
        if (layout.width > sw - 20f) {
            fontSmall.getData().setScale(2.1f * (sw - 20f) / layout.width);
            layout.setText(fontSmall, prog);
        }
        fontSmall.draw(game.batch, prog, cx - layout.width / 2f, sh - margin - 42f);
        fontSmall.getData().setScale(2.1f);

        // Barra de tiempo global
        float barW = sw * 0.85f, barH = 16f;
        float barX = (sw - barW) / 2f, barY = sh - margin - 68f;
        float tPct = Math.max(0f, timeLeft / TOTAL_TIME);
        Color tColor = tPct > 0.5f ? GREEN : tPct > 0.25f ? YELLOW : RED;
        game.batch.setColor(new Color(0.20f, 0.10f, 0.35f, 1f));
        game.batch.draw(pixel, barX, barY, barW, barH);
        game.batch.setColor(tColor);
        game.batch.draw(pixel, barX, barY, barW * tPct, barH);
        game.batch.setColor(WHITE);
        fontSmall.setColor(WHITE);
        String timeStr = (int) Math.ceil(timeLeft) + "s";
        layout.setText(fontSmall, timeStr);
        fontSmall.draw(game.batch, timeStr, barX + barW + 8f, barY + barH);

        // ── Cuadro de la pregunta ────────────────────────────────────────────
        float boxW = sw * 0.88f, boxH = sh * 0.22f;
        float boxX = (sw - boxW) / 2f, boxY = sh * 0.51f;

        game.batch.setColor(DARK_CARD);
        game.batch.draw(pixel, boxX, boxY, boxW, boxH);
        game.batch.setColor(q.worldAccent);
        float b = 3f;
        game.batch.draw(pixel, boxX - b, boxY - b, boxW + b*2, b);
        game.batch.draw(pixel, boxX - b, boxY + boxH, boxW + b*2, b);
        game.batch.draw(pixel, boxX - b, boxY, b, boxH);
        game.batch.draw(pixel, boxX + boxW, boxY, b, boxH);
        game.batch.setColor(WHITE);

        fontSmall.setColor(GRAY);
        fontSmall.draw(game.batch, "¿Qué significa?", boxX + 10f, boxY + boxH - 10f);

        fontTitle.setColor(YELLOW);
        layout.setText(fontTitle, q.prompt);
        float ps = 1f;
        if (layout.width > boxW - 20f) {
            ps = (boxW - 20f) / layout.width;
            fontTitle.getData().setScale(3.2f * ps);
            layout.setText(fontTitle, q.prompt);
        }
        fontTitle.draw(game.batch, q.prompt,
                boxX + (boxW - layout.width) / 2f + 1.5f, boxY + boxH * 0.58f);
        fontTitle.draw(game.batch, q.prompt,
                boxX + (boxW - layout.width) / 2f, boxY + boxH * 0.58f);
        fontTitle.getData().setScale(3.2f);

        // Pista del mundo (mini color accent pill)
        game.batch.setColor(q.worldAccent.r, q.worldAccent.g, q.worldAccent.b, 0.35f);
        game.batch.draw(pixel, boxX + 10f, boxY + 8f, 80f, 14f);
        game.batch.setColor(WHITE);

        // ── Opciones ─────────────────────────────────────────────────────────
        optW = sw * 0.86f;
        optH = sh * 0.11f;
        float oX  = (sw - optW) / 2f;
        float oY  = boxY - 20f - optH;
        float oPad = 14f;

        for (int i = 0; i < 4; i++) {
            optX[i] = oX;
            optY[i] = oY - i * (optH + oPad);

            Color bg;
            if (answered) {
                if (i == q.correctIndex)  bg = new Color(0.10f, 0.50f, 0.15f, 1f);
                else if (i == chosen)     bg = new Color(0.60f, 0.08f, 0.08f, 1f);
                else                      bg = new Color(0.16f, 0.10f, 0.25f, 1f);
            } else {
                bg = DARK_CARD;
            }
            game.batch.setColor(bg);
            game.batch.draw(pixel, optX[i], optY[i], optW, optH);

            // Borde izquierdo de color
            game.batch.setColor(q.worldAccent.r, q.worldAccent.g, q.worldAccent.b, 0.6f);
            game.batch.draw(pixel, optX[i], optY[i], 4f, optH);
            game.batch.setColor(WHITE);

            String optTxt = (i + 1) + ". " + q.options[i];
            if (answered) {
                if (i == q.correctIndex)      fontMed.setColor(GREEN);
                else if (i == chosen)         fontMed.setColor(RED);
                else                          fontMed.setColor(GRAY);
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

        // ── Feedback ─────────────────────────────────────────────────────────
        if (answered) {
            String feedMsg;
            Color  feedCol;
            if (timedOut) {
                feedMsg = "Tiempo! La respuesta: " + q.correctAnswer;
                feedCol = RED;
            } else if (chosen == q.correctIndex) {
                feedMsg = "+10 puntos!";
                feedCol = GREEN;
            } else {
                feedMsg = "Incorrecto — era: " + q.correctAnswer;
                feedCol = RED;
            }
            fontSmall.setColor(feedCol);
            layout.setText(fontSmall, feedMsg);
            if (layout.width > sw - 20f) {
                fontSmall.getData().setScale(2.1f * (sw - 20f) / layout.width);
                layout.setText(fontSmall, feedMsg);
            }
            fontSmall.draw(game.batch, feedMsg, cx - layout.width / 2f, optY[3] - 16f);
            fontSmall.getData().setScale(2.1f);
        }

        game.batch.end();

        // ── Input ─────────────────────────────────────────────────────────────
        if (!answered && Gdx.input.justTouched()) {
            float tx = Gdx.input.getX(), ty = sh - Gdx.input.getY();
            for (int i = 0; i < 4; i++) {
                if (tx >= optX[i] && tx <= optX[i] + optW
                 && ty >= optY[i] && ty <= optY[i] + optH) {
                    answered  = true; timedOut = false;
                    chosen    = i; feedTimer = FEEDBACK_WAIT;
                    if (i == q.correctIndex) { score += 10; correct++; }
                    break;
                }
            }
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE) || Gdx.input.isKeyJustPressed(Input.Keys.BACK)) {
            game.setScreen(new MainMenuScreen(game));
        }
    }

    private void endChallenge() {
        int xp    = score + correct * 5;
        int coins = correct * 3;
        game.playerData.addXP(xp);
        game.playerData.addCoins(coins);
        game.playerData.translatorRepair = Math.min(100, game.playerData.translatorRepair + correct);
        SaveManager.savePlayer(game.playerData);
        gameOver    = true;
        resultTimer = 0f;
    }

    private void renderResult(int sw, int sh, float delta) {
        resultTimer += delta;
        float cx = sw / 2f;
        game.batch.begin();
        BgRenderer.draw(game.batch);

        String grade = correct >= 12 ? "MAESTRO DEL REPASO!"
                     : correct >= 8  ? "Muy bien!"
                     : correct >= 4  ? "Bien hecho!"
                     : "Sigue practicando!";
        Color gc = correct >= 12 ? YELLOW : correct >= 8 ? GREEN : WHITE;

        fontTitle.setColor(gc);
        layout.setText(fontTitle, grade);
        float gs = 1f;
        if (layout.width > sw - 40f) { gs = (sw - 40f) / layout.width; fontTitle.getData().setScale(3.2f * gs); layout.setText(fontTitle, grade); }
        fontTitle.draw(game.batch, grade, cx - layout.width / 2f, sh * 0.80f);
        fontTitle.getData().setScale(3.2f);

        fontMed.setColor(CYAN);
        String s1 = "Aciertos: " + correct + "/" + questions.size;
        layout.setText(fontMed, s1);
        fontMed.draw(game.batch, s1, cx - layout.width / 2f, sh * 0.63f);

        fontMed.setColor(YELLOW);
        String s2 = "Puntuación: " + score + " pts";
        layout.setText(fontMed, s2);
        fontMed.draw(game.batch, s2, cx - layout.width / 2f, sh * 0.53f);

        int xp = score + correct * 5, coins = correct * 3;
        fontSmall.setColor(GREEN);
        String s3 = "+  " + xp + " XP   +  " + coins + " monedas";
        layout.setText(fontSmall, s3);
        fontSmall.draw(game.batch, s3, cx - layout.width / 2f, sh * 0.42f);

        fontSmall.setColor(WHITE);
        String tap = "Toca para volver al menú";
        layout.setText(fontSmall, tap);
        fontSmall.draw(game.batch, tap, cx - layout.width / 2f, sh * 0.18f);

        game.batch.end();

        if (Gdx.input.justTouched() && resultTimer > 1.0f) {
            game.setScreen(new MainMenuScreen(game));
        }
    }

    @Override public void show() { timeLeft = TOTAL_TIME; qIndex = 0; score = 0; correct = 0; }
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