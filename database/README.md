# Base de datos FruitExplorer

SQLite local, versión 1. País asumido: Perú. Costa, Sierra y Selva son regiones naturales, no departamentos.

## Abrir o reconstruir

La base incluida en la app está en `app/src/main/assets/fruitexplorer.db`. Se puede abrir con DB Browser for SQLite para inspeccionar las tablas. Esta carpeta conserva únicamente el esquema SQL, los datos iniciales y su documentación.

Para reconstruirla en una base nueva, ejecutar primero `schema.sql` y después `seed.sql` con una herramienta SQLite. La app utiliza las APIs SQLite de Android, sin Python. Los cambios de estructura futuros requieren migraciones; `FruitRepository` conserva la base del dispositivo y no la reemplaza al actualizar el APK.

## Relaciones

- `frutas` y `regiones` se relacionan mediante `fruta_region` (muchos a muchos).
- `consultas` guarda el resultado, confianza de 0 a 1, fecha UTC, lectura de voz y ubicación opcional.
- `informacion_api` reserva una caché por fruta y proveedor para respuestas REST. La integración aún no está implementada.
- `reporte_frutas_populares` y `reporte_consultas_region` resumen únicamente los datos de este dispositivo.

`etiqueta_modelo` debe coincidir exactamente con las etiquetas del modelo entrenado. Las fichas y asociaciones regionales iniciales son datos de demostración pendientes de revisión; no representan una distribución exhaustiva.

## Uso desde la app

Activar `PRAGMA foreign_keys = ON` en cada conexión. Usar parámetros SQL para los valores del usuario. La fecha se guarda en UTC y se convierte a hora local al mostrarla.

Generar un UUID en la app para `evento_id` una vez por consulta confirmada: permite evitar duplicados al reintentar. Guardar `nombre_detectado` como copia histórica del nombre. Una identificación incierta usa `resultado = 'no_identificada'` sin fruta ni nombre.

No guardar consultas sin consentimiento. No recoger ubicación sin autorización del usuario y permiso Android. Los CHECK impiden ubicación sin consentimiento declarado, pero la app debe gestionar el consentimiento real y permitir borrar el historial. No se guardan fotografías, nombres de personas ni correos. SQLite no cifra estos datos automáticamente.

La región del historial describe dónde ocurrió la consulta; no se debe deducir de las regiones de cultivo de la fruta.

## Ejemplos

```sql
-- Catálogo por región
SELECT f.* FROM frutas f
JOIN fruta_region fr ON fr.fruta_id = f.id
WHERE fr.region_id = 3 ORDER BY f.nombre;

-- Buscar (en la app, enlazar el parámetro ? con el texto buscado)
SELECT * FROM frutas WHERE nombre LIKE '%' || ? || '%' ORDER BY nombre;

-- Estadísticas locales
SELECT * FROM reporte_frutas_populares ORDER BY total_consultas DESC;

-- Borrar todo el historial por solicitud del usuario
DELETE FROM consultas;
```

La búsqueda LIKE básica no normaliza tildes. La sincronización en nube y el consumo de API REST siguen pendientes para completar el enunciado original.
