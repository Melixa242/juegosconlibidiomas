package io.github.some_juego;

import static com.badlogic.gdx.graphics.Color.BLACK;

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
 * LoginScreen — Selección y creación de perfiles de jugador.
 *
 * Muestra hasta 6 perfiles guardados en tarjetas con:
 *   nombre, nivel, título, estrellas, palabras aprendidas y estado del traductor.
 *
 * Toca una tarjeta  → entra al juego con ese perfil.
 * [X] en la tarjeta → elimina ese perfil (pide confirmación con segundo toque).
 * "+ Nuevo jugador" → abre teclado nativo para escribir el nombre.
 */
public class LoginScreen implements Screen {

    // ── Paleta "Embajador Elegante" ──────────────────────────────────────────
    private static final Color BG     = new Color(0.08f, 0.10f, 0.16f, 1f);
    private static final Color WHITE  = new Color(0.93f, 0.91f, 0.86f, 1f);
    private static final Color YELLOW = new Color(0.88f, 0.73f, 0.32f, 1f);
    private static final Color CYAN   = new Color(0.58f, 0.76f, 0.90f, 1f);
    private static final Color GOLD   = new Color(0.88f, 0.73f, 0.32f, 1f);
    private static final Color GREEN  = new Color(0.22f, 0.72f, 0.35f, 1f);

    private final EnglishAdventureGame game;
    private BitmapFont fontTitle, fontMed, fontSmall;
    private GlyphLayout layout;
    private Texture pixel;

    // Perfiles cargados en show()
    private Array<String>     profileNames = new Array<>();
    private Array<PlayerData> profileData  = new Array<>();

    // Índice del perfil que tiene el [X] activo (doble toque para confirmar)
    private int pendingDeleteIndex = -1;

    private float touchCooldown   = 0.5f;
    private boolean waitingInput  = false;

    public LoginScreen(EnglishAdventureGame game) {
        this.game = game;
        fontTitle = new BitmapFont(); fontTitle.getData().setScale(4.0f);
        fontMed   = new BitmapFont(); fontMed  .getData().setScale(2.8f);
        fontSmall = new BitmapFont(); fontSmall.getData().setScale(2.2f);
        layout    = new GlyphLayout();

        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE); pm.fill();
        pixel = new Texture(pm);
        pm.dispose();
    }

    @Override
    public void show() {
        touchCooldown      = 0.5f;
        waitingInput       = false;
        pendingDeleteIndex = -1;
        reloadProfiles();
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private void reloadProfiles() {
        profileNames = SaveManager.getProfileNames();
        profileData.clear();
        for (int i = 0; i < profileNames.size; i++) {
            String name = profileNames.get(i);
            SaveManager.setCurrentPlayer(name);
            PlayerData pd = SaveManager.loadPlayer();
            pd.name = name; // asegurar nombre correcto
            profileData.add(pd);
        }
        // Restaurar PREF al jugador activo si lo hay
        if (SaveManager.getCurrentPlayerName() != null) {
            SaveManager.setCurrentPlayer(SaveManager.getCurrentPlayerName());
        }
    }

    private void enterProfile(String name) {
        SaveManager.addProfile(name); // idempotente
        SaveManager.setCurrentPlayer(name);
        game.playerData = SaveManager.loadPlayer();
        game.playerData.name = name;
        updateStreak(game.playerData);
        SaveManager.savePlayer(game.playerData);
        game.setScreen(new MainMenuScreen(game));
    }

    /** Actualiza la racha diaria comparando la fecha de hoy con la última sesión. */
    private void updateStreak(PlayerData p) {
        java.util.Calendar today = java.util.Calendar.getInstance();
        String todayStr = today.get(java.util.Calendar.YEAR) + "-"
                + today.get(java.util.Calendar.MONTH) + "-"
                + today.get(java.util.Calendar.DAY_OF_MONTH);

        if (todayStr.equals(p.lastLogin)) return; // ya jugó hoy, no cambia racha

        if (!p.lastLogin.isEmpty()) {
            // Calcular diferencia de días
            java.util.Calendar last = java.util.Calendar.getInstance();
            String[] parts = p.lastLogin.split("-");
            if (parts.length == 3) {
                try {
                    last.set(Integer.parseInt(parts[0]),
                             Integer.parseInt(parts[1]),
                             Integer.parseInt(parts[2]));
                    long diffMs   = today.getTimeInMillis() - last.getTimeInMillis();
                    long diffDays = diffMs / (1000L * 60 * 60 * 24);
                    if (diffDays == 1) {
                        p.streakDays++; // día consecutivo
                    } else if (diffDays > 1) {
                        p.streakDays = 1; // racha rota, reinicia
                    }
                    // diffDays == 0 no debería llegar aquí por el check arriba
                } catch (NumberFormatException e) {
                    p.streakDays = 1;
                }
            }
        } else {
            p.streakDays = 1; // primera vez
        }
        p.lastLogin = todayStr;
    }

    private void promptNewPlayer() {
        if (waitingInput) return;
        waitingInput = true;
        Gdx.input.getTextInput(new Input.TextInputListener() {
            @Override
            public void input(String text) {
                waitingInput = false;
                String name = text == null ? "" : text.trim();
                if (name.isEmpty()) return;
                if (name.length() > 15) name = name.substring(0, 15);
                enterProfile(name);
            }
            @Override
            public void canceled() { waitingInput = false; }
        }, "Nuevo Jugador", "", "QUE COMIENZE EL RETO)");
    }

    // ── Screen ────────────────────────────────────────────────────────────────

    @Override
    public void render(float delta) {
        if (touchCooldown > 0) touchCooldown -= delta;

        int sw = Gdx.graphics.getWidth();
        int sh = Gdx.graphics.getHeight();

        BgRenderer.clear();

        float cx     = sw / 2f;
        float margin = sw * 0.05f;

        // ── Layout dinámico de tarjetas ───────────────────────────────────
        int   count      = profileNames.size;
        float cardW      = sw - margin * 2f;
        float cardH      = sh * 0.18f;
        float cardPad    = sh * 0.022f;
        float topBar     = sh * 0.18f;
        float botBar     = sh * 0.15f;
        float delBtnW    = sw * 0.11f;
        float delBtnH    = cardH * 0.42f;

        float[] cX  = new float[count];
        float[] cY  = new float[count];
        float[] dX  = new float[count];
        float[] dY  = new float[count];

        float startY = sh - topBar;
        for (int i = 0; i < count; i++) {
            cX[i] = margin;
            cY[i] = startY - (i + 1) * (cardH + cardPad) + cardPad;
            dX[i] = cX[i] + cardW - delBtnW - 8f;
            dY[i] = cY[i] + (cardH - delBtnH) / 2f;
        }

        // Botón nuevo jugador
        float newBtnW = sw * 0.72f;
        float newBtnH = sh * 0.082f;
        float newBtnX = (sw - newBtnW) / 2f;
        float newBtnY = margin;

        game.batch.begin();
        BgRenderer.draw(game.batch);

        // ── Título ────────────────────────────────────────────────────────
        fontTitle.setColor(BLACK);
        String titleStr = "Embajador del Mundo";
        layout.setText(fontTitle, titleStr);
        float ts = 1f;
        if (layout.width > sw - margin * 2) {
            ts = (sw - margin * 2) / layout.width;
            fontTitle.getData().setScale(4.0f * ts);
            layout.setText(fontTitle, titleStr);
        }
        fontTitle.draw(game.batch, titleStr, cx - layout.width / 2f + 1.5f, sh - 70f);
        fontTitle.draw(game.batch, titleStr, cx - layout.width / 2f, sh - 70f);
        fontTitle.getData().setScale(4.0f);

        // Subtítulo
        fontSmall.setColor(CYAN);
        String sub = count == 0 ? "Crea tu primer perfil de embajador"
                                 : "Selecciona tu perfil de jugador";
        layout.setText(fontSmall, sub);
        fontSmall.draw(game.batch, sub, cx - layout.width / 2f, sh * 0.84f);

        // ── Tarjetas de perfil ────────────────────────────────────────────
        for (int i = 0; i < count; i++) {
            PlayerData pd = profileData.get(i);
            boolean pendingDel = (i == pendingDeleteIndex);

            // Color de borde según nivel
            Color accentColor = pd.level >= 15 ? GOLD
                              : pd.level >= 8  ? new Color(0.58f, 0.76f, 0.90f, 1f)
                              : new Color(0.4f, 0.6f, 1f, 1f);

            // Fondo
            game.batch.setColor(pendingDel
                    ? new Color(0.30f, 0.06f, 0.06f, 1f)
                    : new Color(0.13f, 0.07f, 0.32f, 1f));
            game.batch.draw(pixel, cX[i], cY[i], cardW, cardH);

            // Franja de acento izquierda
            game.batch.setColor(accentColor);
            game.batch.draw(pixel, cX[i], cY[i], 6f, cardH);
            game.batch.setColor(WHITE);

            float textX = cX[i] + 16f;
            float maxTextW = cardW - delBtnW - 30f;

            // Nombre del jugador
            fontMed.setColor(WHITE);
            String nameTxt = pd.name.length() > 14 ? pd.name.substring(0, 14) + "." : pd.name;
            layout.setText(fontMed, nameTxt);
            fontMed.draw(game.batch, nameTxt, textX, cY[i] + cardH * 0.82f);

            // Nivel y título
            fontSmall.setColor(accentColor);
            String lvlStr = "Nivel " + pd.level + "  " + pd.getLevelTitle();
            layout.setText(fontSmall, lvlStr);
            fontSmall.draw(game.batch, lvlStr, textX, cY[i] + cardH * 0.56f);

            // Estrellas y palabras
            fontSmall.setColor(GOLD);
            String starStr = "Estrellas: " + pd.totalStars() + "/15   Palabras: "
                    + pd.totalWordsLearned();
            layout.setText(fontSmall, starStr);
            float ssScale = 1f;
            if (layout.width > maxTextW) {
                ssScale = maxTextW / layout.width;
                fontSmall.getData().setScale(2.2f * ssScale);
                layout.setText(fontSmall, starStr);
            }
            fontSmall.draw(game.batch, starStr, textX, cY[i] + cardH * 0.32f);
            fontSmall.getData().setScale(2.2f);

            // Traductor
            fontSmall.setColor(new Color(0.6f, 0.6f, 0.6f, 1f));
            String transStr = "Traductor: " + pd.translatorRepair + "% — "
                    + pd.getTranslatorTitle();
            layout.setText(fontSmall, transStr);
            float trScale = 1f;
            if (layout.width > maxTextW) {
                trScale = maxTextW / layout.width;
                fontSmall.getData().setScale(2.2f * trScale);
                layout.setText(fontSmall, transStr);
            }
            fontSmall.draw(game.batch, transStr, textX, cY[i] + 10f);
            fontSmall.getData().setScale(2.2f);

            // Botón [X] / [OK?]
            game.batch.setColor(pendingDel
                    ? new Color(0.80f, 0.08f, 0.08f, 1f)
                    : new Color(0.45f, 0.08f, 0.08f, 1f));
            game.batch.draw(pixel, dX[i], dY[i], delBtnW, delBtnH);
            game.batch.setColor(WHITE);

            fontSmall.setColor(new Color(1f, 0.55f, 0.55f, 1f));
            String delLabel = pendingDel ? "OK?" : "[X]";
            layout.setText(fontSmall, delLabel);
            fontSmall.draw(game.batch, delLabel,
                    dX[i] + (delBtnW - layout.width) / 2f,
                    dY[i] + delBtnH * 0.72f);
        }

        // Mensaje de confirmación de borrado
        if (pendingDeleteIndex >= 0) {
            fontSmall.setColor(new Color(1f, 0.4f, 0.4f, 1f));
            String warnStr = "Toca [OK?] otra vez para confirmar el borrado";
            layout.setText(fontSmall, warnStr);
            float ws = 1f;
            if (layout.width > sw - margin * 2) {
                ws = (sw - margin * 2) / layout.width;
                fontSmall.getData().setScale(2.2f * ws);
                layout.setText(fontSmall, warnStr);
            }
            fontSmall.draw(game.batch, warnStr, cx - layout.width / 2f, newBtnY + newBtnH + 10f);
            fontSmall.getData().setScale(2.2f);
        }

        // ── Botón Nuevo jugador ──────────────────────────────────────────
        game.batch.setColor(new Color(0.10f, 0.38f, 0.16f, 1f));
        game.batch.draw(pixel, newBtnX, newBtnY, newBtnW, newBtnH);
        // Borde superior
        game.batch.setColor(GREEN);
        game.batch.draw(pixel, newBtnX, newBtnY + newBtnH, newBtnW, 2.5f);
        game.batch.setColor(WHITE);

        fontMed.setColor(WHITE);
        String newLabel = "+ Nuevo Jugador";
        layout.setText(fontMed, newLabel);
        fontMed.draw(game.batch, newLabel,
                newBtnX + (newBtnW - layout.width) / 2f,
                newBtnY + newBtnH * 0.65f);

        // Hint toca para continuar
        if (count == 0) {
            fontSmall.setColor(new Color(0.45f, 0.45f, 0.55f, 1f));
            String hint = "Toca el boton verde para comenzar";
            layout.setText(fontSmall, hint);
            fontSmall.draw(game.batch, hint, cx - layout.width / 2f, sh * 0.10f);
        }

        game.batch.end();

        // ── Input ─────────────────────────────────────────────────────────
        if (touchCooldown > 0 || waitingInput) return;

        if (Gdx.input.justTouched()) {
            float tx = Gdx.input.getX();
            float ty = sh - Gdx.input.getY();

            // ¿Tocó botón [X] de algún perfil?
            for (int i = 0; i < count; i++) {
                if (tx >= dX[i] && tx <= dX[i] + delBtnW
                 && ty >= dY[i] && ty <= dY[i] + delBtnH) {
                    if (i == pendingDeleteIndex) {
                        // Segunda toque: confirmar borrado
                        SaveManager.deleteProfile(profileNames.get(i));
                        pendingDeleteIndex = -1;
                        reloadProfiles();
                    } else {
                        // Primera toque: pedir confirmación
                        pendingDeleteIndex = i;
                    }
                    touchCooldown = 0.3f;
                    return;
                }
            }

            // Cualquier toque fuera de [X] cancela confirmación pendiente
            pendingDeleteIndex = -1;

            // ¿Tocó una tarjeta de perfil?
            for (int i = 0; i < count; i++) {
                if (tx >= cX[i] && tx <= cX[i] + cardW
                 && ty >= cY[i] && ty <= cY[i] + cardH) {
                    enterProfile(profileNames.get(i));
                    return;
                }
            }

            // ¿Tocó Nuevo jugador?
            if (tx >= newBtnX && tx <= newBtnX + newBtnW
             && ty >= newBtnY && ty <= newBtnY + newBtnH) {
                promptNewPlayer();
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
    }
}
