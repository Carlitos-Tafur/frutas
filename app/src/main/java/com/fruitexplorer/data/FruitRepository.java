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
            String query = android.database.DatabaseUtils.queryNumEntries(database, "catalogo_api") > 0
                    ? "SELECT * FROM catalogo_api ORDER BY id" : CATALOG_QUERY;
            try (Cursor cursor = database.rawQuery(query, null)) {
            while (cursor.moveToNext()) {
                fruits.add(readFruit(cursor));
            }
            }
        }

        return fruits;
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
