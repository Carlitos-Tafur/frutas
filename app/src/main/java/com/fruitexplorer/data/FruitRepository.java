package com.fruitexplorer.data;

import android.content.Context;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.fruitexplorer.model.Fruit;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import org.json.JSONArray;
import org.json.JSONObject;

/** Acceso a SQLite. Ejecutar sus operaciones fuera del hilo de la interfaz. */
public final class FruitRepository {
    private static final String DATABASE_NAME = "fruitexplorer.db";
    private static final int COPY_BUFFER_SIZE = 8192;
    private static final String CATALOG_QUERY =
            "SELECT f.id, f.nombre, f.etiqueta_modelo, f.descripcion, "
                    + "f.sabor, f.apariencia, group_concat(r.nombre, ', ') AS regiones "
                    + "FROM frutas f "
                    + "JOIN fruta_region fr ON fr.fruta_id = f.id "
                    + "JOIN regiones r ON r.id = fr.region_id "
                    + "GROUP BY f.id ORDER BY f.id";

    private final Context context;

    public FruitRepository(Context context) {
        this.context = context.getApplicationContext();
    }

    public List<Fruit> loadCatalog() throws IOException {
        File databaseFile = prepareDatabase();
        List<Fruit> fruits = new ArrayList<>();

        try (SQLiteDatabase database = SQLiteDatabase.openDatabase(
                databaseFile.getPath(), null, SQLiteDatabase.OPEN_READWRITE)) {
            createRemoteCache(database);
            addBundledFruits(database);
            LinkedHashMap<String, Fruit> catalog = new LinkedHashMap<>();
            for (String query : new String[]{CATALOG_QUERY, "SELECT * FROM catalogo_api ORDER BY id"}) {
                try (Cursor cursor = database.rawQuery(query, null)) {
                    while (cursor.moveToNext()) {
                        Fruit fruit = readFruit(cursor);
                        catalog.put(fruit.modelLabel, fruit);
                    }
                }
            }
            fruits.addAll(catalog.values());
        }

        return fruits;
    }

    private void addBundledFruits(SQLiteDatabase database) throws IOException {
        try (InputStream stream = context.getAssets().open("catalog.json")) {
            java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int count;
            while ((count = stream.read(buffer)) != -1) bytes.write(buffer, 0, count);
            JSONArray catalog = new JSONArray(bytes.toString("UTF-8"));
            database.beginTransaction();
            try {
                for (int index = 0; index < catalog.length(); index++) {
                    JSONObject fruit = catalog.getJSONObject(index);
                    ContentValues values = new ContentValues();
                    values.put("id", fruit.getLong("id"));
                    for (String field : new String[]{"nombre", "etiqueta_modelo", "descripcion", "sabor", "apariencia"}) {
                        values.put(field, fruit.getString(field));
                    }
                    database.insertWithOnConflict("frutas", null, values, SQLiteDatabase.CONFLICT_IGNORE);
                    JSONArray regions = fruit.getJSONArray("regiones");
                    for (int regionIndex = 0; regionIndex < regions.length(); regionIndex++) {
                        try (Cursor region = database.rawQuery("SELECT id FROM regiones WHERE nombre = ?",
                                new String[]{regions.getString(regionIndex)})) {
                            if (region.moveToFirst()) {
                                ContentValues relation = new ContentValues();
                                relation.put("fruta_id", fruit.getLong("id"));
                                relation.put("region_id", region.getLong(0));
                                database.insertWithOnConflict("fruta_region", null, relation, SQLiteDatabase.CONFLICT_IGNORE);
                            }
                        }
                    }
                }
                database.setTransactionSuccessful();
            } finally {
                database.endTransaction();
            }
        } catch (org.json.JSONException exception) {
            throw new IOException("Catálogo incluido inválido", exception);
        }
    }

    /** Actualiza solo la caché remota; no borra frutas originales ni historial. */
    public void saveRemoteCatalog(List<Fruit> fruits) throws IOException {
        try (SQLiteDatabase database = SQLiteDatabase.openDatabase(
                prepareDatabase().getPath(), null, SQLiteDatabase.OPEN_READWRITE)) {
            createRemoteCache(database);
            database.beginTransaction();
            try {
                database.delete("catalogo_api", null, null);
                for (Fruit fruit : fruits) {
                    ContentValues values = new ContentValues();
                    values.put("id", fruit.id);
                    values.put("nombre", fruit.name);
                    values.put("etiqueta_modelo", fruit.modelLabel);
                    values.put("descripcion", fruit.description);
                    values.put("sabor", fruit.taste);
                    values.put("apariencia", fruit.appearance);
                    values.put("regiones", fruit.regions);
                    database.insertOrThrow("catalogo_api", null, values);
                }
                database.setTransactionSuccessful();
            } finally {
                database.endTransaction();
            }
        }
    }

    private void createRemoteCache(SQLiteDatabase database) {
        database.execSQL("CREATE TABLE IF NOT EXISTS catalogo_api ("
                + "id INTEGER PRIMARY KEY, nombre TEXT NOT NULL, etiqueta_modelo TEXT NOT NULL, "
                + "descripcion TEXT NOT NULL, sabor TEXT NOT NULL, apariencia TEXT NOT NULL, "
                + "regiones TEXT NOT NULL)");
    }

    private File prepareDatabase() throws IOException {
        File databaseFile = context.getDatabasePath(DATABASE_NAME);
        // No reemplazar la base existente: puede contener historial del usuario.
        if (databaseFile.exists()) {
            return databaseFile;
        }

        File directory = databaseFile.getParentFile();
        if (directory == null || (!directory.exists() && !directory.mkdirs())) {
            throw new IOException("No se pudo crear el directorio de SQLite");
        }

        File temporaryFile = new File(directory, "catalog.tmp");
        try (InputStream input = context.getAssets().open(DATABASE_NAME);
             OutputStream output = new FileOutputStream(temporaryFile)) {
            byte[] buffer = new byte[COPY_BUFFER_SIZE];
            int bytesRead;
            while ((bytesRead = input.read(buffer)) != -1) {
                output.write(buffer, 0, bytesRead);
            }
        }

        // Renombrar al terminar evita abrir una copia incompleta.
        if (!temporaryFile.renameTo(databaseFile)) {
            throw new IOException("No se pudo instalar el catálogo SQLite");
        }
        return databaseFile;
    }

    private Fruit readFruit(Cursor cursor) {
        return new Fruit(
                cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                cursor.getString(cursor.getColumnIndexOrThrow("nombre")),
                cursor.getString(cursor.getColumnIndexOrThrow("etiqueta_modelo")),
                cursor.getString(cursor.getColumnIndexOrThrow("descripcion")),
                cursor.getString(cursor.getColumnIndexOrThrow("sabor")),
                cursor.getString(cursor.getColumnIndexOrThrow("apariencia")),
                cursor.getString(cursor.getColumnIndexOrThrow("regiones"))
        );
    }
}
