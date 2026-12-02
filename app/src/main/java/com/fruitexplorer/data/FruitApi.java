package com.fruitexplorer.data;

import com.fruitexplorer.BuildConfig;
import com.fruitexplorer.model.Fruit;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Cliente REST. Ejecutar desde un hilo de trabajo, nunca desde la pantalla. */
public final class FruitApi {
    public List<Fruit> loadCatalog() throws Exception {
        HttpURLConnection connection = (HttpURLConnection)
                new URL(BuildConfig.API_BASE_URL + "/api/fruits").openConnection();
        connection.setConnectTimeout(3000);
        connection.setReadTimeout(5000);
        connection.setRequestProperty("Accept", "application/json");
        try {
            if (connection.getResponseCode() != 200) {
                throw new IOException("El servidor no pudo entregar el catálogo");
            }
            JSONArray rows = new JSONArray(readBody(connection.getInputStream()));
            List<Fruit> fruits = new ArrayList<>();
            for (int index = 0; index < rows.length(); index++) {
                JSONObject row = rows.getJSONObject(index);
                fruits.add(new Fruit(row.getLong("id"), row.getString("nombre"),
                        row.getString("etiqueta_modelo"), row.getString("descripcion"),
                        row.getString("sabor"), row.getString("apariencia"),
                        row.optString("regiones", "")));
            }
            if (fruits.isEmpty()) throw new IOException("Catálogo vacío");
            return fruits;
        } finally {
            connection.disconnect();
        }
    }

    private String readBody(InputStream input) throws IOException {
        try (InputStream stream = input;
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int count;
            while ((count = stream.read(buffer)) != -1) {
                if (output.size() + count > 2 * 1024 * 1024) {
                    throw new IOException("Respuesta de catálogo demasiado grande");
                }
                output.write(buffer, 0, count);
            }
            return output.toString(StandardCharsets.UTF_8.name());
        }
    }
}
