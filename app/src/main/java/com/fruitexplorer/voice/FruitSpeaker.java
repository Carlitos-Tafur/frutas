package com.fruitexplorer.voice;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.widget.Toast;

import com.fruitexplorer.R;
import com.fruitexplorer.model.Fruit;

import java.util.Locale;

/** Encapsula la inicialización, lectura y liberación del motor de voz. */
public final class FruitSpeaker {
    private final Context context;
    private final TextToSpeech engine;
    private boolean ready;
    private boolean closed;

    public FruitSpeaker(Context context) {
        this.context = context.getApplicationContext();
        Handler mainHandler = new Handler(Looper.getMainLooper());
        // Publicar el callback garantiza que engine esté asignado antes de usarlo.
        engine = new TextToSpeech(this.context,
                status -> mainHandler.post(() -> configureLanguage(status)));
    }

    private void configureLanguage(int status) {
        if (closed || status != TextToSpeech.SUCCESS) {
            return;
        }
        int result = engine.setLanguage(new Locale("es", "PE"));
        if (result < 0) {
            result = engine.setLanguage(new Locale("es"));
        }
        ready = result >= 0;
    }

    public void speak(Fruit fruit) {
        if (closed || !ready) {
            Toast.makeText(context, R.string.voice_unavailable, Toast.LENGTH_LONG).show();
            return;
        }
        String description = context.getString(R.string.spoken_fruit,
                fruit.name, fruit.description, fruit.taste, fruit.appearance);
        int result = engine.speak(description, TextToSpeech.QUEUE_FLUSH, null, "fruit");
        if (result == TextToSpeech.ERROR) {
            Toast.makeText(context, R.string.voice_error, Toast.LENGTH_SHORT).show();
        }
    }

    public void stop() {
        if (!closed) {
            engine.stop();
        }
    }

    public void close() {
        closed = true;
        ready = false;
        engine.stop();
        engine.shutdown();
    }
}
