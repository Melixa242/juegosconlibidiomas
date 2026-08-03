package io.github.some_juego;

/** Implementación sin voz, usada en plataformas sin TTS nativo (escritorio/web). */
public class NullTtsService implements TtsService {
    @Override public void speak(String text, String languageTag) { /* sin voz en esta plataforma */ }
    @Override public boolean isReady() { return false; }
}