package com.fruitexplorer.camera;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import org.json.JSONObject;
import org.tensorflow.lite.DataType;
import org.tensorflow.lite.Interpreter;
import org.tensorflow.lite.Tensor;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

/** Clasificador local TFLite. Modelo, etiquetas y normalización deben exportarse juntos. */
public final class FruitClassifier implements AutoCloseable {
    public static final String MODEL_FILE = "fruit_model.tflite";
    private final Interpreter interpreter;
    private final List<String> labels;
    private final int width;
    private final int height;
    private final float mean;
    private final float standardDeviation;
    private final float threshold;
    private final float margin;
    private final ByteBuffer input;
    private final ByteBuffer output;
    private final DataType inputType;
    private final DataType outputType;
    private final float inputScale;
    private final int inputZero;
    private final float outputScale;
    private final int outputZero;

    public static final class Prediction {
        public final String label;
        public final float confidence;
        public final boolean accepted;

        Prediction(String label, float confidence, boolean accepted) {
            this.label = label;
            this.confidence = confidence;
            this.accepted = accepted;
        }
    }

    public FruitClassifier(AssetManager assets) throws Exception {
        labels = readLabels(assets);
        JSONObject config = new JSONObject(readText(assets, "model_config.json"));
        mean = (float) config.getDouble("mean");
        standardDeviation = (float) config.getDouble("std");
        threshold = (float) config.getDouble("confidence_threshold");
        margin = (float) config.getDouble("minimum_margin");
        if (standardDeviation <= 0 || threshold <= 0 || threshold > 1 || margin < 0 || margin > 1) {
            throw new IllegalArgumentException("Configuración de modelo inválida");
        }
        byte[] model;
        try (InputStream stream = assets.open(MODEL_FILE)) {
            model = readBytes(stream);
        }
        ByteBuffer modelBuffer = ByteBuffer.allocateDirect(model.length).order(ByteOrder.nativeOrder());
        modelBuffer.put(model).rewind();
        interpreter = new Interpreter(modelBuffer, new Interpreter.Options().setNumThreads(2));
        try {
            Tensor inputTensor = interpreter.getInputTensor(0);
            Tensor outputTensor = interpreter.getOutputTensor(0);
            int[] shape = inputTensor.shape();
            if (shape.length != 4 || shape[0] != 1 || shape[3] != 3
                    || !supportedType(inputTensor.dataType())
                    || !supportedType(outputTensor.dataType())
                    || outputTensor.numElements() != labels.size()) {
                throw new IllegalArgumentException("Se requiere clasificador RGB float32 o uint8 [1,H,W,3]");
            }
            width = shape[2];
            height = shape[1];
            inputType = inputTensor.dataType();
            outputType = outputTensor.dataType();
            inputScale = inputTensor.quantizationParams().getScale();
            inputZero = inputTensor.quantizationParams().getZeroPoint();
            outputScale = outputTensor.quantizationParams().getScale();
            outputZero = outputTensor.quantizationParams().getZeroPoint();
            if ((inputType == DataType.UINT8 && inputScale <= 0)
                    || (outputType == DataType.UINT8 && outputScale <= 0)) {
                throw new IllegalArgumentException("Faltan parámetros de cuantización");
            }
            input = ByteBuffer.allocateDirect(inputTensor.numBytes()).order(ByteOrder.nativeOrder());
            output = ByteBuffer.allocateDirect(outputTensor.numBytes()).order(ByteOrder.nativeOrder());
        } catch (Exception exception) {
            interpreter.close();
            throw exception;
        }
    }

    public Prediction classify(Bitmap image) {
        int side = Math.min(image.getWidth(), image.getHeight());
        Bitmap crop = Bitmap.createBitmap(image, (image.getWidth() - side) / 2,
                (image.getHeight() - side) / 2, side, side);
        Bitmap resized = Bitmap.createScaledBitmap(crop, width, height, true);
        try {
            int[] pixels = new int[width * height];
            resized.getPixels(pixels, 0, width, 0, 0, width, height);
            input.rewind();
            for (int pixel : pixels) {
                putChannel((pixel >> 16) & 255);
                putChannel((pixel >> 8) & 255);
                putChannel(pixel & 255);
            }
            input.rewind();
            output.rewind();
            interpreter.run(input, output);
            output.rewind();
            int bestIndex = -1;
            float best = -1;
            float second = -1;
            for (int index = 0; index < labels.size(); index++) {
                float score = outputType == DataType.FLOAT32 ? output.getFloat()
                        : ((output.get() & 255) - outputZero) * outputScale;
                if (!Float.isFinite(score) || score < 0 || score > 1) {
                    throw new IllegalStateException("El modelo no devuelve probabilidades válidas");
                }
                if (score > best) {
                    second = best;
                    best = score;
                    bestIndex = index;
                } else if (score > second) {
                    second = score;
                }
            }
            String label = labels.get(bestIndex);
            boolean accepted = best >= threshold && best - second >= margin
                    && !label.equals("desconocida");
            return new Prediction(label, best, accepted);
        } finally {
            if (resized != crop && resized != image) resized.recycle();
            if (crop != image) crop.recycle();
        }
    }

    private boolean supportedType(DataType type) {
        return type == DataType.FLOAT32 || type == DataType.UINT8;
    }

    private void putChannel(int value) {
        float normalized = (value - mean) / standardDeviation;
        if (inputType == DataType.FLOAT32) {
            input.putFloat(normalized);
        } else {
            int quantized = Math.round(normalized / inputScale) + inputZero;
            input.put((byte) Math.max(0, Math.min(255, quantized)));
        }
    }

    private List<String> readLabels(AssetManager assets) throws Exception {
        List<String> result = new ArrayList<>();
        for (String line : readText(assets, "labels.txt").split("\\R")) {
            String label = line.trim().replaceFirst("^\\d+\\s+", "");
            if (!label.isEmpty()) result.add(label);
        }
        if (result.size() < 2) throw new IllegalArgumentException("Faltan clases en labels.txt");
        return result;
    }

    private String readText(AssetManager assets, String name) throws Exception {
        StringBuilder result = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(assets.open(name), "UTF-8"))) {
            String line;
            while ((line = reader.readLine()) != null) result.append(line).append('\n');
        }
        return result.toString();
    }

    private byte[] readBytes(InputStream stream) throws Exception {
        java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int count;
        while ((count = stream.read(buffer)) != -1) output.write(buffer, 0, count);
        return output.toByteArray();
    }

    @Override
    public void close() {
        interpreter.close();
    }
}
