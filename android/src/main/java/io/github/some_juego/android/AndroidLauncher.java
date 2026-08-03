package io.github.some_juego.android;

import android.os.Bundle;

import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import io.github.some_juego.Main;

/** Launches the Android application. */
public class AndroidLauncher extends AndroidApplication {
    private AndroidTtsService ttsService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AndroidApplicationConfiguration configuration = new AndroidApplicationConfiguration();
        configuration.useImmersiveMode = true; // Recommended, but not required.

        Main game = new Main();
        ttsService = new AndroidTtsService(this);
        game.tts = ttsService;

        initialize(game, configuration);
    }

    @Override
    protected void onDestroy() {
        if (ttsService != null) ttsService.shutdown();
        super.onDestroy();
    }
}