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
 * VocabScreen — Muestra tarjetas de vocabulario con imagen antes de la conversación.
 *
 * Imágenes esperadas en:  assets/images/vocab/<palabra>.png
 *
 * Flujo: VocabCard 1 → VocabCard 2 → ... → onVocabComplete()
 *
 * Subclases o instancias anónimas pueden sobrescribir {@link #onVocabComplete()}
 * para controlar a qué pantalla navegar al terminar.
 * Por defecto navega a {@link WordBattleScreen}.
 */
public class VocabScreen implements Screen {

    // ── Modelo de tarjeta ────────────────────────────────────────────────────
    public static class VocabCard {
        public final String wordEn;    // Palabra (en el idioma del mundo)
        public final String wordEs;    // Traducción en español
        public final String imagePath; // Ruta relativa a assets/
        public final String example;   // Oración de ejemplo (puede ser "")

        public VocabCard(String en, String es, String img) {
            this(en, es, img, "");
        }

        public VocabCard(String en, String es, String img, String example) {
            wordEn = en; wordEs = es; imagePath = img; this.example = example;
        }
    }

    // ── Tarjetas de vocabulario HOME (inglés — compatibilidad hacia atrás) ────
    public static final VocabCard[] HOME_VOCAB = {
        new VocabCard("Kitchen",     "Cocina",         "images/vocab/kitchen.png"),
        new VocabCard("Bedroom",     "Habitación",     "images/vocab/bedroom.png"),
        new VocabCard("Living Room", "Sala de estar",  "images/vocab/living_room.png"),
        new VocabCard("Door",        "Puerta",         "images/vocab/door.png"),
        new VocabCard("Window",      "Ventana",        "images/vocab/window.png"),
        new VocabCard("Sofa",        "Sofá",           "images/vocab/sofa.png"),
        new VocabCard("Book",        "Libro",          "images/vocab/book.jpg"),
        new VocabCard("Table",       "Mesa",           "images/vocab/table.jpg"),
        new VocabCard("Chair",       "Silla",          "images/vocab/chair.jpg"),
    };

    // ────────────────────────────────────────────────────────────────────────
    protected final EnglishAdventureGame game;
    protected final String worldId;
    private final VocabCard[] cards;
    private final String ttsTag;

    private BitmapFont fontBig;
    private BitmapFont fontMed;
    private BitmapFont fontSmall;
    private GlyphLayout layout;

    private int cardIndex = 0;
    private Texture cardImage;
    private Texture pixel;
    private float touchCooldown = 0f;

    // Botón "[Oir]" — pronuncia la palabra de la tarjeta actual
    private float speakBtnX, speakBtnY, speakBtnW, speakBtnH;

    // ── Paleta "Embajador Elegante" ──────────────────────────────────────────
    private static final Color BG      = new Color(0.08f, 0.10f, 0.16f, 1f);
    private static final Color YELLOW  = new Color(0.88f, 0.73f, 0.32f, 1f); // dorado antiguo
    private static final Color WHITE   = new Color(0.93f, 0.91f, 0.86f, 1f); // crema cálido
    private static final Color CYAN    = new Color(0.58f, 0.76f, 0.90f, 1f); // azul acero suave

    public VocabScreen(EnglishAdventureGame game, String worldId, VocabCard[] cards) {
        this.game    = game;
        this.worldId = worldId;
        this.cards   = cards;
        this.ttsTag  = LanguageData.World.byId(worldId).ttsLanguageTag;

        fontBig = new BitmapFont();
        fontBig.getData().setScale(4.5f);

        fontMed = new BitmapFont();
        fontMed.getData().setScale(3.0f);

        fontSmall = new BitmapFont();
        fontSmall.getData().setScale(2.1f);

        layout = new GlyphLayout();
        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE); pm.fill();
        pixel = new Texture(pm);
        pm.dispose();
        loadCardImage();
        speakCurrentCard();
    }

    // ── Hook de finalización ──────────────────────────────────────────────────
    /**
    code * Llamado cuando el jugador termina de ver todas las tarjetas.
     * Sobrescribir para controlar la navegación posterior.
     * Por defecto va a WordBattleScreen (compatibilidad con el juego original).
     */
    protected void onVocabComplete() {
        game.setScreen(new WordBattleScreen(game, worldId));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void loadCardImage() {
        if (cardImage != null) { cardImage.dispose(); cardImage = null; }
        if (cardIndex >= cards.length) return;
        String path = cards[cardIndex].imagePath;
        try {
            if (Gdx.files.internal(path).exists()) {
                cardImage = new Texture(Gdx.files.internal(path));
            }
        } catch (Exception e) {
            Gdx.app.log("VocabScreen", "No se pudo cargar imagen: " + path);
        }
    }

    private void advance() {
        cardIndex++;
        if (cardIndex >= cards.length) {
            onVocabComplete();
        } else {
            loadCardImage();
            speakCurrentCard();
            touchCooldown = 0.35f;
        }
    }

    /** Pronuncia la palabra de la tarjeta actual con el motor TTS de la plataforma. */
    private void speakCurrentCard() {
        if (cardIndex < cards.length) {
            game.tts.speak(cards[cardIndex].wordEn, ttsTag);
        }
    }

    // ── Screen lifecycle ──────────────────────────────────────────────────────

    @Override
    public void render(float delta) {
        if (touchCooldown > 0) touchCooldown -= delta;

        BgRenderer.clear();

        int sw = Gdx.graphics.getWidth();
        int sh = Gdx.graphics.getHeight();

        game.batch.begin();
        BgRenderer.draw(game.batch);

        // ── Encabezado ───────────────────────────────────────────────────
        fontMed.setColor(CYAN);
        String header = "Vocabulario  " + (cardIndex + 1) + " / " + cards.length;
        layout.setText(fontMed, header);
        fontMed.draw(game.batch, header, (sw - layout.width) / 2f, sh - 170f);

        // ── Imagen (si existe) ────────────────────────────────────────────
        float imgSize = Math.min(sw * 0.55f, sh * 0.38f);
        float imgX    = (sw - imgSize) / 2f;
        float imgY    = sh * 0.44f;

        // Contenedor de imagen centrado
        float cPad = 14f;
        game.batch.setColor(0.10f, 0.12f, 0.22f, 0.90f);
        game.batch.draw(pixel, imgX - cPad, imgY - cPad, imgSize + cPad * 2f, imgSize + cPad * 2f);
        game.batch.setColor(YELLOW);
        game.batch.draw(pixel, imgX - cPad, imgY + imgSize, imgSize + cPad * 2f, 3f);
        game.batch.draw(pixel, imgX - cPad, imgY - cPad, imgSize + cPad * 2f, 3f);
        game.batch.draw(pixel, imgX - cPad, imgY - cPad, 3f, imgSize + cPad * 2f + 3f);
        game.batch.draw(pixel, imgX + imgSize, imgY - cPad, 3f, imgSize + cPad * 2f + 3f);
        game.batch.setColor(WHITE);

        if (cardImage != null) {
            game.batch.draw(cardImage, imgX, imgY, imgSize, imgSize);
        } else {
            fontMed.setColor(0.5f, 0.5f, 0.5f, 1f);
            String placeholder = "[sin imagen]";
            layout.setText(fontMed, placeholder);
            fontMed.draw(game.batch, placeholder, (sw - layout.width) / 2f, imgY + imgSize / 2f);
        }

        // ── Botón "[Oir]" — repite la pronunciación ────────────────────────
        speakBtnW = 120f; speakBtnH = 48f;
        speakBtnX = imgX + imgSize - speakBtnW - 4f;
        speakBtnY = imgY + imgSize - speakBtnH - 4f;
        game.batch.setColor(0.10f, 0.12f, 0.22f, 0.92f);
        game.batch.draw(pixel, speakBtnX, speakBtnY, speakBtnW, speakBtnH);
        game.batch.setColor(YELLOW);
        game.batch.draw(pixel, speakBtnX, speakBtnY, speakBtnW, 2f);
        game.batch.draw(pixel, speakBtnX, speakBtnY + speakBtnH - 2f, speakBtnW, 2f);
        game.batch.draw(pixel, speakBtnX, speakBtnY, 2f, speakBtnH);
        game.batch.draw(pixel, speakBtnX + speakBtnW - 2f, speakBtnY, 2f, speakBtnH);
        game.batch.setColor(WHITE);
        fontSmall.setColor(YELLOW);
        String speakLbl = "[Oir]";
        layout.setText(fontSmall, speakLbl);
        fontSmall.draw(game.batch, speakLbl,
                speakBtnX + (speakBtnW - layout.width) / 2f, speakBtnY + speakBtnH * 0.68f);

        // ── Palabra y traducción ─────────────────────────────────────────
        if (cardIndex < cards.length) {
            VocabCard card = cards[cardIndex];

            fontBig.setColor(YELLOW);
            layout.setText(fontBig, card.wordEn);
            float wordX = (sw - layout.width) / 2f;
            float wordY = imgY - 20f;
            fontBig.draw(game.batch, card.wordEn, wordX + 2f, wordY); // capa negrita
            fontBig.draw(game.batch, card.wordEn, wordX, wordY);

            fontMed.setColor(WHITE);
            layout.setText(fontMed, card.wordEs);
            fontMed.draw(game.batch, card.wordEs, (sw - layout.width) / 2f, imgY - 80f);

            // ── Oración de ejemplo ────────────────────────────────────────
            if (card.example != null && !card.example.isEmpty()) {
                String example = "\"" + card.example + "\"";
                fontSmall.setColor(CYAN);
                float maxW = sw * 0.86f;
                layout.setText(fontSmall, example);
                float exScale = 1f;
                if (layout.width > maxW) exScale = maxW / layout.width;
                fontSmall.getData().setScale(2.1f * exScale);
                layout.setText(fontSmall, example);
                fontSmall.draw(game.batch, example, (sw - layout.width) / 2f, imgY - 128f);
                fontSmall.getData().setScale(2.1f);
            }

            // ── Botón Siguiente / A Conversar ────────────────────────────
            boolean isLast  = cardIndex == cards.length - 1;
            String btnLabel = isLast ? "A Conversar! >" : "Siguiente  >";

            fontMed.setColor(isLast ? new Color(1f, 0.4f, 0.2f, 1f)
                                    : new Color(0.4f, 1f, 0.5f, 1f));
            layout.setText(fontMed, btnLabel);
            fontMed.draw(game.batch, btnLabel, (sw - layout.width) / 2f, sh * 0.13f);

            fontMed.setColor(0.6f, 0.6f, 0.6f, 1f);
            String hint = "Toca la pantalla para continuar";
            layout.setText(fontMed, hint);
            fontMed.draw(game.batch, hint, (sw - layout.width) / 2f, sh * 0.06f);
        }

        game.batch.end();

        // ── Detectar toque ───────────────────────────────────────────────
        if (touchCooldown <= 0 && Gdx.input.justTouched()) {
            float tx = Gdx.input.getX();
            float ty = sh - Gdx.input.getY();
            if (tx >= speakBtnX && tx <= speakBtnX + speakBtnW
             && ty >= speakBtnY && ty <= speakBtnY + speakBtnH) {
                speakCurrentCard();
            } else {
                advance();
            }
        } else if (touchCooldown <= 0 &&
            (Gdx.input.isKeyJustPressed(Input.Keys.SPACE)
             || Gdx.input.isKeyJustPressed(Input.Keys.ENTER))) {
            advance();
        }
    }

    @Override public void show()   { touchCooldown = 0.4f; speakCurrentCard(); }
    @Override public void resize(int w, int h) {}
    @Override public void hide()   {}
    @Override public void pause()  {}
    @Override public void resume() {}

    @Override
    public void dispose() {
        fontBig.dispose();
        fontMed.dispose();
        fontSmall.dispose();
        if (cardImage != null) cardImage.dispose();
        pixel.dispose();
    }
}
