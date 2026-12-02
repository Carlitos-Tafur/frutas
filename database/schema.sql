PRAGMA foreign_keys = ON;

BEGIN;

CREATE TABLE IF NOT EXISTS regiones (
    id INTEGER PRIMARY KEY,
    nombre TEXT NOT NULL UNIQUE,
    descripcion TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS frutas (
    id INTEGER PRIMARY KEY,
    nombre TEXT NOT NULL COLLATE NOCASE UNIQUE,
    etiqueta_modelo TEXT NOT NULL UNIQUE,
    descripcion TEXT NOT NULL,
    sabor TEXT NOT NULL,
    apariencia TEXT NOT NULL,
    imagen_uri TEXT,
    actualizado_en TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%fZ', 'now'))
);

-- Una fruta puede encontrarse en varias regiones.
CREATE TABLE IF NOT EXISTS fruta_region (
    fruta_id INTEGER NOT NULL REFERENCES frutas(id) ON DELETE CASCADE,
    region_id INTEGER NOT NULL REFERENCES regiones(id) ON DELETE CASCADE,
    PRIMARY KEY (fruta_id, region_id)
);

-- Caché de información obtenida posteriormente desde una API REST.
CREATE TABLE IF NOT EXISTS informacion_api (
    fruta_id INTEGER NOT NULL REFERENCES frutas(id) ON DELETE CASCADE,
    fuente TEXT NOT NULL,
    respuesta_json TEXT NOT NULL,
    obtenido_en TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
    PRIMARY KEY (fruta_id, fuente)
);

-- Guardar una consulta confirmada, nunca cada fotograma de la cámara.
-- Sin consentimiento para el historial, la app no debe insertar el registro.
CREATE TABLE IF NOT EXISTS consultas (
    id INTEGER PRIMARY KEY,
    evento_id TEXT NOT NULL UNIQUE,
    fruta_id INTEGER REFERENCES frutas(id) ON DELETE SET NULL,
    nombre_detectado TEXT,
    resultado TEXT NOT NULL CHECK (resultado IN ('identificada', 'no_identificada')),
    confianza REAL CHECK (confianza BETWEEN 0 AND 1),
    version_modelo TEXT,
    fecha_hora TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
    lectura_activada INTEGER NOT NULL DEFAULT 0 CHECK (lectura_activada IN (0, 1)),
    consentimiento_historial INTEGER NOT NULL CHECK (consentimiento_historial = 1),
    consentimiento_ubicacion INTEGER NOT NULL DEFAULT 0 CHECK (consentimiento_ubicacion IN (0, 1)),
    region_usuario_id INTEGER REFERENCES regiones(id) ON DELETE SET NULL,
    latitud REAL CHECK (latitud BETWEEN -90 AND 90),
    longitud REAL CHECK (longitud BETWEEN -180 AND 180),
    CHECK ((latitud IS NULL) = (longitud IS NULL)),
    CHECK (consentimiento_ubicacion = 1 OR
           (latitud IS NULL AND longitud IS NULL AND region_usuario_id IS NULL)),
    CHECK ((resultado = 'identificada' AND nombre_detectado IS NOT NULL)
        OR (resultado = 'no_identificada' AND fruta_id IS NULL AND nombre_detectado IS NULL))
);

CREATE INDEX IF NOT EXISTS idx_fruta_region_region ON fruta_region(region_id);
CREATE INDEX IF NOT EXISTS idx_consultas_fecha ON consultas(fecha_hora);
CREATE INDEX IF NOT EXISTS idx_consultas_fruta ON consultas(fruta_id);
CREATE INDEX IF NOT EXISTS idx_consultas_region ON consultas(region_usuario_id);

CREATE VIEW IF NOT EXISTS reporte_frutas_populares AS
SELECT nombre_detectado AS fruta, COUNT(*) AS total_consultas,
       SUM(lectura_activada) AS consultas_con_lectura
FROM consultas
WHERE resultado = 'identificada'
GROUP BY nombre_detectado;

CREATE VIEW IF NOT EXISTS reporte_consultas_region AS
SELECT r.nombre AS region, COUNT(*) AS total_consultas
FROM consultas c JOIN regiones r ON r.id = c.region_usuario_id
GROUP BY r.id, r.nombre;

PRAGMA user_version = 1;
COMMIT;
