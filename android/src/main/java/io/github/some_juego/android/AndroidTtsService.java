package io.github.some_juego.android;

import android.content.Context;
import android.speech.tts.TextToSpeech;

import java.util.Locale;

import io.github.some_juego.TtsService;

/**
 * AndroidTtsService — Pronunciación usando el motor TextToSpeech nativo de Android.
 *
 * Funciona sin internet con las voces ya instaladas en el dispositivo. Si el
 * idioma pedido no tiene voz instalada, {@link #speak} simplemente no suena
 * (no lanza error) para no interrumpir el juego.
 */
public class AndroidTtsService implements TtsService, TextToSpeech.OnInitListener {

    private TextToSpeech tts;
    private boolean ready = false;

    public AndroidTtsService(Context context) {
        tts = new TextToSpeech(context.getApplicationContext(), this);
    }

    @Override
    public void onInit(int status) {
        ready = (status == TextToSpeech.SUCCESS);
        if (ready) {
            tts.setSpeechRate(0.9f);
        }
    }

    @Override
    public void speak(String text, String languageTag) {
        if (!ready || tts == null || text == null || text.isEmpty()) return;
        Locale locale = Locale.forLanguageTag(languageTag);
        int result = tts.setLanguage(locale);
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            // El dispositivo no tiene voz instalada para este idioma: no reproducir
            // en vez de sonar con un idioma equivocado.
            return;
        }
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "vocab_" + Math.abs(text.hashCode()));
    }

    @Override
    public boolean isReady() {
        return ready;
    }

    public void shutdown() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
    }
}