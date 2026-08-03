package io.github.some_juego;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.utils.Array;

/**
 * WordBattleScreen — Minijuego de batalla de palabras.
 * UI simplificada sin Skin (evita dependencia de ui/uiskin.json).
 *
 * NUEVO:
 *  - Límite de tiempo por pregunta (barra de tiempo arriba a la derecha).
 *    Si se acaba el tiempo, se pasa automáticamente a la siguiente pregunta
 *    (cuenta como respuesta incorrecta, pero el puntaje (score) acumulado
 *    se conserva).
 *  - Pequeña pausa de "feedback" (correcto / incorrecto / tiempo agotado)
 *    antes de avanzar a la siguiente pregunta.
 */
public class WordBattleScreen implements Screen {

    public static class Question {
        public final String text;
        public final String[] options;
        public final int correctIndex;
        public Question(String t, String[] o, int c) { text=t; options=o; correctIndex=c; }
    }

    // ── Paleta "Embajador Elegante" ──────────────────────────────────────────
    private static final Color BG_COLOR      = new Color(0.08f, 0.10f, 0.16f, 1f);
    private static final Color BTN_NORMAL    = new Color(0.20f, 0.16f, 0.42f, 1f);
    private static final Color BTN_CORRECT   = new Color(0.12f, 0.48f, 0.22f, 1f);
    private static final Color BTN_WRONG     = new Color(0.55f, 0.10f, 0.10f, 1f);
    private static final Color BTN_HIGHLIGHT = new Color(0.30f, 0.22f, 0.55f, 1f);
    private static final Color YELLOW        = new Color(0.88f, 0.73f, 0.32f, 1f);
    private static final Color WHITE         = new Color(0.93f, 0.91f, 0.86f, 1f);
    private static final Color CYAN          = new Color(0.58f, 0.76f, 0.90f, 1f);
    private static final Color GRAY          = new Color(0.45f, 0.47f, 0.55f, 1f);

    // ── Configuración de tiempo ─────────────────────────────────────────────
    private static final float TIME_LIMIT     = 12f;  // segundos para responder
    private static final float FEEDBACK_DELAY = 1f;   // pausa tras responder

    private final EnglishAdventureGame game;
    private final String worldId;
    private BitmapFont font;
    private int playerHP = 100, guardianHP = 120, streak = 0, score = 0;
    private Array<Question> questions;
    private int qIndex = 0;
    private Question currentQuestion;
    private boolean answered = false;
    private boolean timedOut = false;
    private int chosenIndex = -1;

    private float timeLeft = TIME_LIMIT;
    private float feedbackTimer = 0f;

    // Textura blanca 1x1 para dibujar barras / fondos de botón
    private Texture pixel;

    public WordBattleScreen(EnglishAdventureGame game, String worldId) {
        this.game = game;
        this.worldId = worldId;
        this.font = new BitmapFont();
        this.font.getData().setScale(3.5f); // Letra 2.5x más grande

        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE);
        pm.fill();
        pixel = new Texture(pm);
        pm.dispose();

        loadQuestions();
        nextQuestion();
    }

    private void loadQuestions() {
        questions = new Array<>();
        questions.add(new Question("What is this room?",
            new String[]{"Kitchen","Bedroom","Garden","Garage"}, 0));
        questions.add(new Question("Complete: 'The sofa is in the ___'",
            new String[]{"bathroom","bedroom","living room","kitchen"}, 2));
        questions.add(new Question("'Mother' in a family is your:",
            new String[]{"sister","parent","friend","teacher"}, 1));
        questions.add(new Question("Which word means 'puerta'?",
            new String[]{"Window","Roof","Door","Floor"}, 2));
        questions.add(new Question("Plural of 'child' is:",
            new String[]{"childs","childen","children","childre"}, 2));
        // Nuevas preguntas: Book / Table / Chair
        questions.add(new Question("Which word means 'libro'?",
            new String[]{"Window","Book","Door","Floor"}, 1));
        questions.add(new Question("Complete: 'We eat dinner at the ___'",
            new String[]{"Bed","Table","Window","Roof"}, 1));
        questions.add(new Question("'Silla' in English is:",
            new String[]{"Chair","Sofa","Table","Bed"}, 0));
        questions.add(new Question("You sit on a ___ to read a book.",
            new String[]{"Chair","Window","Door","Roof"}, 0));
    }

    private void nextQuestion() {
        if (qIndex >= questions.size) {
            endBattle();
            return;
        }
        currentQuestion = questions.get(qIndex++);
        answered = false;
        timedOut = false;
        chosenIndex = -1;
        timeLeft = TIME_LIMIT;
        feedbackTimer = 0f;
    }

    @Override
    public void render(float delta) {
        BgRenderer.clear();

        int w = Gdx.graphics.getWidth();
        int h = Gdx.graphics.getHeight();

        // ── Lógica del temporizador ─────────────────────────────────────────
        if (!answered) {
            timeLeft -= delta;
            if (timeLeft <= 0f) {
                timeLeft = 0f;
                answered = true;
                timedOut = true;
                chosenIndex = -1;
                feedbackTimer = FEEDBACK_DELAY;
                onAnswer(false); // tiempo agotado = respuesta incorrecta
            }
        } else {
            feedbackTimer -= delta;
            if (feedbackTimer <= 0f) {
                if (guardianHP <= 0 || playerHP <= 0) {
                    endBattle();
                } else {
                    nextQuestion();
                }
            }
        }

        game.batch.begin();
        BgRenderer.draw(game.batch);

        float topY = h - 24f * font.getScaleY();

        // Encabezados (alineados a la izquierda)
        font.setColor(WHITE);
        font.draw(game.batch, "Guardian HP: " + guardianHP, 20, topY);
        font.draw(game.batch, "Your HP: " + playerHP, 20, topY - 40f * font.getScaleY());
        font.draw(game.batch, "Score: " + score + " | Streak: " + streak, 20, topY - 80f * font.getScaleY());

        // ── Barra de tiempo (arriba a la derecha) ───────────────────────────
        float barW = w * 0.32f;
        float barH = 22f;
        float barX = w - barW - 20f;
        float barY = h - barH - 16f;
        float pct = Math.max(0f, timeLeft / TIME_LIMIT);

        // Fondo de la barra
        game.batch.setColor(0.25f, 0.12f, 0.50f, 1f);
        game.batch.draw(pixel, barX, barY, barW, barH);

        // Relleno según tiempo restante (verde -> amarillo -> rojo)
        Color timeColor = pct > 0.5f ? new Color(0.15f, 0.75f, 0.25f, 1f)
                          : pct > 0.25f ? YELLOW
                          : BTN_WRONG;
        game.batch.setColor(timeColor);
        game.batch.draw(pixel, barX, barY, barW * pct, barH);
        game.batch.setColor(WHITE);

        // Texto del tiempo restante
        GlyphLayout layout = new GlyphLayout();
        font.getData().setScale(2.2f);
        font.setColor(CYAN);
        String timeLabel = "Time: " + (int) Math.ceil(timeLeft) + "s";
        layout.setText(font, timeLabel);
        font.draw(game.batch, timeLabel, barX + (barW - layout.width) / 2f, barY - 12f);
        font.getData().setScale(3.5f);
        font.setColor(WHITE);

        // Pregunta y opciones
        if (currentQuestion != null) {
            layout.setText(font, currentQuestion.text);
            float questionX = (w - layout.width) / 2f;
            float questionY = h / 2f + 120f * font.getScaleY();
            font.setColor(WHITE);
            font.draw(game.batch, currentQuestion.text, questionX + 1.5f, questionY);
            font.draw(game.batch, currentQuestion.text, questionX, questionY);

            // Opciones — más espacio vertical
            float optionStartY = questionY - 40f * font.getScaleY();
            float spacing = 72f * font.getScaleY(); // aumentar espacio entre respuestas
            for (int i = 0; i < currentQuestion.options.length; i++) {
                String opt = (i + 1) + ". " + currentQuestion.options[i];
                layout.setText(font, opt);
                float x = (w - layout.width) / 2f;
                float y = optionStartY - i * spacing;

                // Resaltar la opción correcta / la elegida cuando ya se respondió
                if (answered) {
                    if (i == currentQuestion.correctIndex) {
                        font.setColor(BTN_CORRECT.r + 0.4f, BTN_CORRECT.g + 0.4f, BTN_CORRECT.b, 1f);
                    } else if (i == chosenIndex) {
                        font.setColor(BTN_WRONG.r + 0.3f, BTN_WRONG.g, BTN_WRONG.b, 1f);
                    } else {
                        font.setColor(GRAY);
                    }
                } else {
                    font.setColor(WHITE);
                }
                font.draw(game.batch, opt, x, y);
            }
            font.setColor(WHITE);

            // Mensaje de feedback / instrucciones
            String msg;
            if (answered && timedOut) {
                msg = "¡Se acabó el tiempo! Pasando a la siguiente pregunta...";
                font.setColor(BTN_WRONG.r + 0.3f, BTN_WRONG.g, BTN_WRONG.b, 1f);
            } else if (answered) {
                boolean correct = chosenIndex == currentQuestion.correctIndex;
                msg = correct ? "¡Correcto!" : "Incorrecto. La respuesta era: " + currentQuestion.options[currentQuestion.correctIndex];
                font.setColor(correct ? new Color(0.4f, 1f, 0.5f, 1f) : new Color(1f, 0.4f, 0.3f, 1f));
            } else {
                msg = "Toca una de las 4 áreas horizontales para responder";
                font.setColor(GRAY);
            }
            layout.setText(font, msg);
            font.draw(game.batch, msg, (w - layout.width) / 2f, 50f);
            font.setColor(WHITE);
        }

        game.batch.end();

        // Detectar toque (solo si todavía no se respondió esta pregunta)
        if (!answered && Gdx.input.justTouched()) {
            answered = true;
            timedOut = false;
            feedbackTimer = FEEDBACK_DELAY;
            int answerIdx = (int)(Gdx.input.getX() / (Gdx.graphics.getWidth() / 4.0f));
            answerIdx = Math.min(3, Math.max(0, answerIdx));
            chosenIndex = answerIdx;
            onAnswer(answerIdx == currentQuestion.correctIndex);
        }
    }

    private void onAnswer(boolean correct) {
        if (correct) {
            streak++;
            int dmg = 15 + (streak >= 3 ? 15 : 0);
            guardianHP = Math.max(0, guardianHP - dmg);
            score += 10 + (streak >= 3 ? 10 : 0);
            game.playerData.addXP(XPSystem.XP_CORRECT);
            game.playerData.addCoins(2);
        } else {
            streak = 0;
            playerHP = Math.max(0, playerHP - 12);
        }
        SaveManager.savePlayer(game.playerData);
        if (guardianHP <= 0 || playerHP <= 0) {
            feedbackTimer = FEEDBACK_DELAY;
        }
    }

    private void endBattle() {
        boolean won = guardianHP <= 0;
        if (won) {
            game.playerData.addXP(XPSystem.XP_BATTLE);
            game.playerData.addCoins(XPSystem.COINS_3STARS);
            int stars = playerHP > 70 ? 3 : playerHP > 40 ? 2 : 1;
            SaveManager.saveWorldProgress(worldId, 99, stars, score);
            SaveManager.savePlayer(game.playerData);
            XPSystem.checkAchievements(game.playerData);
            Gdx.app.log("WordBattle","Victoria! Stars:" + stars + " Score:" + score);
        }
        // Volver a MainMenuScreen
        game.setScreen(new MainMenuScreen(game));
    }

    @Override public void resize(int w, int h) {}
    @Override public void show() {}
    @Override public void hide() {}
    @Override public void pause() {}
    @Override public void resume() {}
    @Override
    public void dispose() {
        font.dispose();
        if (pixel != null) pixel.dispose();
    }
}
