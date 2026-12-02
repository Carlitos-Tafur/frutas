package com.fruitexplorer.camera;

import android.app.Instrumentation;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import com.fruitexplorer.R;

/** Comprueba la inferencia real del modelo en Android, sin abrir la cámara. */
public final class ModelSmokeTest extends Instrumentation {
    @Override
    public void onCreate(Bundle arguments) {
        super.onCreate(arguments);
        start();
    }

    @Override
    public void onStart() {
        Bundle results = new Bundle();
        StringBuilder report = new StringBuilder();
        try (FruitClassifier classifier = new FruitClassifier(getTargetContext().getAssets())) {
            // Cada clase debe tener ficha aun cuando la API no esté disponible.
            java.util.List<com.fruitexplorer.model.Fruit> catalog =
                    new com.fruitexplorer.data.FruitRepository(getTargetContext()).loadCatalog();
            java.util.Set<String> availableLabels = new java.util.HashSet<>();
            for (com.fruitexplorer.model.Fruit fruit : catalog) availableLabels.add(fruit.modelLabel);
            for (String label : new String[]{"ciruela", "platano", "pina", "naranja", "zarzamora",
                    "lucuma", "maracuya", "papaya", "coco", "aguaymanto", "guanabana", "mamey"}) {
                if (!availableLabels.contains(label)) throw new AssertionError("Falta ficha: " + label);
            }
            int[] photos = {R.drawable.platano, R.drawable.pina, R.drawable.lucuma};
            String[] names = {"platano", "pina", "lucuma"};
            for (int index = 0; index < photos.length; index++) {
                BitmapFactory.Options options = new BitmapFactory.Options();
                options.inScaled = false;
                options.inSampleSize = 2;
                Bitmap bitmap = BitmapFactory.decodeResource(
                        getTargetContext().getResources(), photos[index], options);
                try {
                    FruitClassifier.Prediction prediction = classifier.classify(bitmap);
                    if (prediction.confidence < 0 || prediction.confidence > 1) {
                        throw new AssertionError("Confianza fuera de rango");
                    }
                    report.append(names[index]).append(" -> ").append(prediction.label)
                            .append(" confianza=").append(prediction.confidence)
                            .append(" aceptada=").append(prediction.accepted).append('\n');
                } finally {
                    bitmap.recycle();
                }
            }
            results.putString("stream", "Inferencia uint8 ejecutada correctamente.\n" + report);
            finish(-1, results);
        } catch (Throwable exception) {
            results.putString("stream", "ERROR: " + exception);
            finish(0, results);
        }
    }
}
