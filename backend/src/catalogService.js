import pool from './config/database.js';

const catalogQuery = `
  SELECT f.*, GROUP_CONCAT(r.nombre ORDER BY r.nombre SEPARATOR ', ') AS regiones
  FROM frutas f
  LEFT JOIN fruta_regiones fr ON fr.fruta_id = f.id
  LEFT JOIN regiones r ON r.id = fr.region_id
`;

export async function getCatalog(id) {
  const condition = id === undefined ? '' : ' WHERE f.id = ?';
  const [rows] = await pool.execute(
    catalogQuery + condition + ' GROUP BY f.id ORDER BY f.id',
    id === undefined ? [] : [id]
  );
  return rows;
}
