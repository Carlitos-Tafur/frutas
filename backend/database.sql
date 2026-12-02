CREATE TABLE IF NOT EXISTS regiones (
 id INT PRIMARY KEY, nombre VARCHAR(100) NOT NULL UNIQUE, descripcion TEXT
);
CREATE TABLE IF NOT EXISTS frutas (
 id INT PRIMARY KEY, nombre VARCHAR(100) NOT NULL, etiqueta_modelo VARCHAR(100) NOT NULL UNIQUE,
 descripcion TEXT NOT NULL, sabor TEXT NOT NULL, apariencia TEXT NOT NULL,
 nombre_cientifico VARCHAR(150), aroma TEXT, forma TEXT, cascara TEXT, interior TEXT,
 calorias DECIMAL(6,2), carbohidratos DECIMAL(6,2), proteinas DECIMAL(6,2),
 grasas DECIMAL(6,2), fibra DECIMAL(6,2)
);
CREATE TABLE IF NOT EXISTS fruta_regiones (
 fruta_id INT NOT NULL, region_id INT NOT NULL, PRIMARY KEY(fruta_id, region_id),
 FOREIGN KEY(fruta_id) REFERENCES frutas(id), FOREIGN KEY(region_id) REFERENCES regiones(id)
);
CREATE TABLE IF NOT EXISTS query_logs (
 id INT AUTO_INCREMENT PRIMARY KEY, evento_id CHAR(36) NOT NULL UNIQUE,
 fruit_id INT NOT NULL, metodo_deteccion VARCHAR(50) NOT NULL,
 tts_usado BOOLEAN NOT NULL DEFAULT FALSE, ubicacion_zona VARCHAR(100) NOT NULL DEFAULT 'Desconocida',
 timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP, FOREIGN KEY(fruit_id) REFERENCES frutas(id)
);
