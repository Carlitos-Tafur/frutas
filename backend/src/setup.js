import mysql from 'mysql2/promise';
import { readFile } from 'node:fs/promises';
import 'dotenv/config';

const database = process.env.DB_NAME || 'fruit_explorer';
if (!/^[a-zA-Z0-9_]+$/.test(database)) throw new Error('Nombre de base inválido');
const connection = await mysql.createConnection({
 host: process.env.DB_HOST || '127.0.0.1', port: Number(process.env.DB_PORT || 3307),
 user: process.env.DB_USER || 'root', password: process.env.DB_PASSWORD || '',
 multipleStatements: true, charset: 'utf8mb4'
});
try {
 await connection.query(`CREATE DATABASE IF NOT EXISTS \`${database}\` CHARACTER SET utf8mb4`);
 await connection.query(`USE \`${database}\``);
 await connection.query(await readFile(new URL('../database.sql', import.meta.url), 'utf8'));
 const catalog = JSON.parse(await readFile(new URL('../catalog.json', import.meta.url), 'utf8'));
 await connection.beginTransaction();
 const regions = ['Costa', 'Sierra', 'Selva'];
 for (const [index, name] of regions.entries()) {
  await connection.execute('INSERT INTO regiones(id,nombre) VALUES (?,?) ON DUPLICATE KEY UPDATE nombre=VALUES(nombre)', [index + 1, name]);
 }
 for (const fruit of catalog) {
  await connection.execute(`INSERT INTO frutas(id,nombre,etiqueta_modelo,descripcion,sabor,apariencia)
   VALUES (?,?,?,?,?,?) ON DUPLICATE KEY UPDATE nombre=VALUES(nombre),descripcion=VALUES(descripcion),sabor=VALUES(sabor),apariencia=VALUES(apariencia)`,
   [fruit.id, fruit.nombre, fruit.etiqueta_modelo, fruit.descripcion, fruit.sabor, fruit.apariencia]);
  for (const region of fruit.regiones) {
   await connection.execute('INSERT IGNORE INTO fruta_regiones(fruta_id,region_id) VALUES (?,?)', [fruit.id, regions.indexOf(region) + 1]);
  }
 }
 await connection.commit();
 console.log(`Base ${database} lista: ${catalog.length} frutas. Sin eliminar datos existentes.`);
} catch (error) { await connection.rollback(); throw error; }
finally { await connection.end(); }
