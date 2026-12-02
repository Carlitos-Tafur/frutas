package com.fruitexplorer.ui;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.fruitexplorer.R;

/** Fotos del catálogo incluidas en res/drawable, asociadas a la etiqueta del modelo. */
final class FruitPhotos {
    private static final int MAX_PHOTO_SIZE = 1024;

    private FruitPhotos() {
    }

    static void display(ImageView image, TextView placeholder, String modelLabel) {
        int photoResource = resourceForLabel(modelLabel);
        Bitmap photo = photoResource == 0 ? null : loadPhoto(image.getResources(), photoResource);
        boolean photoAvailable = photo != null;

        image.setImageBitmap(photo);
        image.setVisibility(photoAvailable ? View.VISIBLE : View.INVISIBLE);
        placeholder.setVisibility(photoAvailable ? View.GONE : View.VISIBLE);
    }

    private static Bitmap loadPhoto(Resources resources, int photoResource) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeResource(resources, photoResource, options);

        // Las fotos de drawable no necesitan ampliarse según la densidad del dispositivo.
        options.inScaled = false;
        options.inSampleSize = 1;
        while (options.outWidth / options.inSampleSize > MAX_PHOTO_SIZE
                || options.outHeight / options.inSampleSize > MAX_PHOTO_SIZE) {
            options.inSampleSize *= 2;
        }

        options.inJustDecodeBounds = false;
        return BitmapFactory.decodeResource(resources, photoResource, options);
    }

    private static int resourceForLabel(String modelLabel) {
        switch (modelLabel) {
            case "mango":
                return R.drawable.mango;
            case "platano":
                return R.drawable.platano;
            case "aguaje":
                return R.drawable.aguaje;
            case "camu_camu":
                return R.drawable.camu_camu;
            case "chirimoya":
                return R.drawable.chirimoya;
            case "cocona":
                return R.drawable.cocona;
            case "lucuma":
                return R.drawable.lucuma;
            case "pina":
                return R.drawable.pina;
            default:
                return 0;
        }
    }
}
