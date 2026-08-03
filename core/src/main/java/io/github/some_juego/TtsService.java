package io.github.some_juego;

/**
 * TtsService — Pronunciación por voz (texto-a-voz), multiplataforma.
 *
 * En Android lo implementa {@code AndroidTtsService} usando el motor
 * TextToSpeech nativo del sistema (offline, sin generar audios). En
 * escritorio/web se usa {@link NullTtsService}: no reproduce nada, pero
 * el juego funciona igual.
 */
public interface TtsService {
    /**
     * Reproduce el texto en el idioma indicado.
     * @param text        palabra u oración a pronunciar
     * @param languageTag código BCP-47 (ej. "en-GB", "fr-FR", "ja-JP")
     */
    void speak(String text, String languageTag);

    /** true si el motor de voz terminó de inicializarse y puede hablar. */
    boolean isReady();
}