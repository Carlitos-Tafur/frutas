-- Datos de demostración: revisar las fichas antes de publicar el catálogo.
BEGIN;
INSERT OR IGNORE INTO regiones (id, nombre, descripcion) VALUES
 (1, 'Costa', 'Franja costera del Perú.'),
 (2, 'Sierra', 'Región andina del Perú.'),
 (3, 'Selva', 'Región amazónica del Perú.');

INSERT OR IGNORE INTO frutas (id, nombre, etiqueta_modelo, descripcion, sabor, apariencia) VALUES
 (1, 'Mango', 'mango', 'Fruta de pulpa carnosa que puede consumirse fresca.', 'Dulce al madurar.', 'Cáscara verde, amarilla o rojiza según variedad y madurez.'),
 (2, 'Plátano', 'platano', 'Fruta alargada con distintas variedades de consumo.', 'Dulce en variedades de postre maduras.', 'Forma alargada y cáscara generalmente verde o amarilla.'),
 (3, 'Chirimoya', 'chirimoya', 'Fruta de pulpa blanca con semillas oscuras.', 'Dulce y de textura cremosa.', 'Cáscara verde con relieves.'),
 (4, 'Lúcuma', 'lucuma', 'Fruta usada en postres y helados.', 'Dulce, con pulpa de textura harinosa.', 'Pulpa amarilla o anaranjada y cáscara verde a parda.'),
 (5, 'Aguaje', 'aguaje', 'Fruto de una palmera amazónica.', 'Característico, variable según madurez y preparación.', 'Cáscara de escamas marrón rojizas y pulpa amarilla o anaranjada.'),
 (6, 'Cocona', 'cocona', 'Fruta amazónica utilizada en bebidas y preparaciones culinarias.', 'Ácido.', 'Fruto redondeado u ovalado, amarillo a rojizo.'),
 (7, 'Camu camu', 'camu_camu', 'Fruto amazónico utilizado en bebidas y pulpas.', 'Muy ácido.', 'Fruto pequeño y redondo de color rojizo a violáceo.'),
 (8, 'Piña', 'pina', 'Fruta de pulpa jugosa que se consume fresca o en preparaciones.', 'Dulce y ácido.', 'Cáscara con relieves y corona de hojas.');

INSERT OR IGNORE INTO fruta_region (fruta_id, region_id) VALUES
 (1, 1), (2, 1), (2, 3), (3, 2), (4, 2), (5, 3), (6, 3), (7, 3), (8, 3);
COMMIT;
