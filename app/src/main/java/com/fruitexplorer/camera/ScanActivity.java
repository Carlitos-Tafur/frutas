package com.fruitexplorer.camera;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import com.fruitexplorer.R;
import com.google.common.util.concurrent.ListenableFuture;
import java.nio.ByteBuffer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Cámara local: las imágenes no se guardan ni se envían al servidor. */
public final class ScanActivity extends ComponentActivity {
    public static final String RESULT_LABEL = "fruit_label";
    public static final String RESULT_MANUAL = "manual_search";
    private final ExecutorService analyzer = Executors.newSingleThreadExecutor();
    private final java.util.concurrent.atomic.AtomicBoolean captureRequested =
            new java.util.concurrent.atomic.AtomicBoolean(false);
    private TextView status;
    private Button identify;
    private Button permissionButton;
    private PreviewView preview;
    private FruitClassifier classifier;
    private ProcessCameraProvider cameraProvider;
    private boolean cameraReady;
    private boolean modelReady;
    private volatile boolean destroyed;

    private final ActivityResultLauncher<String> cameraPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) startCamera();
                else showPermissionRequired();
            });

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_scan);
        status = findViewById(R.id.camera_status);
        preview = findViewById(R.id.camera_preview);
        identify = findViewById(R.id.camera_identify);
        permissionButton = findViewById(R.id.camera_permission);
        findViewById(R.id.scan_back).setOnClickListener(view -> finish());
        findViewById(R.id.camera_manual).setOnClickListener(view -> {
            setResult(RESULT_OK, new Intent().putExtra(RESULT_MANUAL, true));
            finish();
        });
        permissionButton.setOnClickListener(view -> cameraPermission.launch(Manifest.permission.CAMERA));
        identify.setOnClickListener(view -> {
            identify.setEnabled(false);
            status.setText(R.string.camera_analyzing);
            captureRequested.set(true);
        });
        loadModel();
        if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            showPermissionRequired();
        }
    }

    private void loadModel() {
        analyzer.execute(() -> {
            try {
                classifier = new FruitClassifier(getAssets());
                runOnUiThread(() -> {
                    if (destroyed) return;
                    modelReady = true;
                    if (cameraReady) updateReadyState();
                });
            } catch (Exception exception) {
                android.util.Log.w("FruitExplorer", "Modelo ausente o incompatible", exception);
                runOnUiThread(() -> {
                    if (!destroyed) status.setText(R.string.camera_model_missing);
                });
            }
        });
    }

    private void showPermissionRequired() {
        status.setText(R.string.camera_permission_required);
        permissionButton.setVisibility(View.VISIBLE);
        identify.setEnabled(false);
    }

    private void startCamera() {
        permissionButton.setVisibility(View.GONE);
        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);
        future.addListener(() -> {
            if (destroyed) return;
            try {
                cameraProvider = future.get();
                Preview cameraPreview = new Preview.Builder().build();
                cameraPreview.setSurfaceProvider(preview.getSurfaceProvider());
                ImageAnalysis analysis = new ImageAnalysis.Builder()
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();
                analysis.setAnalyzer(analyzer, this::analyzeImage);
                cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA,
                        cameraPreview, analysis);
                cameraReady = true;
                updateReadyState();
            } catch (Exception exception) {
                status.setText(R.string.camera_unavailable);
                identify.setEnabled(false);
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void updateReadyState() {
        identify.setEnabled(cameraReady && modelReady);
        status.setText(modelReady ? R.string.camera_ready : R.string.camera_model_missing);
    }

    private void analyzeImage(ImageProxy frame) {
        Bitmap bitmap = null;
        try {
            if (!captureRequested.compareAndSet(true, false) || classifier == null || destroyed) return;
            bitmap = toBitmap(frame);
            FruitClassifier.Prediction prediction = classifier.classify(bitmap);
            runOnUiThread(() -> {
                if (destroyed || isFinishing()) return;
                if (prediction.accepted) {
                    setResult(RESULT_OK, new Intent().putExtra(RESULT_LABEL, prediction.label));
                    finish();
                } else {
                    status.setText(R.string.camera_uncertain);
                    identify.setEnabled(true);
                }
            });
        } catch (Exception exception) {
            runOnUiThread(() -> {
                if (destroyed) return;
                status.setText(R.string.camera_analysis_error);
                identify.setEnabled(cameraReady && modelReady);
            });
        } finally {
            if (bitmap != null) bitmap.recycle();
            frame.close();
        }
    }

    private Bitmap toBitmap(ImageProxy frame) {
        ImageProxy.PlaneProxy plane = frame.getPlanes()[0];
        ByteBuffer buffer = plane.getBuffer();
        int offset = buffer.position();
        int width = frame.getWidth();
        int height = frame.getHeight();
        int[] pixels = new int[width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int position = offset + y * plane.getRowStride() + x * plane.getPixelStride();
                int red = buffer.get(position) & 255;
                int green = buffer.get(position + 1) & 255;
                int blue = buffer.get(position + 2) & 255;
                pixels[y * width + x] = 0xff000000 | red << 16 | green << 8 | blue;
            }
        }
        Bitmap original = Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888);
        Matrix rotation = new Matrix();
        rotation.postRotate(frame.getImageInfo().getRotationDegrees());
        Bitmap rotated = Bitmap.createBitmap(original, 0, 0, width, height, rotation, true);
        if (rotated != original) original.recycle();
        return rotated;
    }

    @Override
    protected void onStop() {
        captureRequested.set(false);
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        destroyed = true;
        if (cameraProvider != null) cameraProvider.unbindAll();
        // El cierre se encola detrás del último análisis para no cerrar el intérprete en uso.
        analyzer.execute(() -> {
            if (classifier != null) classifier.close();
        });
        analyzer.shutdown();
        super.onDestroy();
    }
}
