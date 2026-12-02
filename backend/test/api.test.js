import { after, before, test } from 'node:test';
import assert from 'node:assert/strict';
import { randomUUID } from 'node:crypto';
import { readFileSync } from 'node:fs';
import { app } from '../src/app.js';
import pool from '../src/config/database.js';

let server;
let baseUrl;
const eventId = randomUUID();
before(async () => {
  server = app.listen(0, '127.0.0.1');
  await new Promise(resolve => server.once('listening', resolve));
  baseUrl = `http://127.0.0.1:${server.address().port}`;
});
after(async () => {
  await pool.execute('DELETE FROM query_logs WHERE evento_id = ?', [eventId]);
  await pool.end();
  await new Promise(resolve => server.close(resolve));
});

test('health comprueba MySQL', async () => {
  const response = await fetch(baseUrl + '/health');
  assert.equal(response.status, 200);
  assert.equal((await response.json()).database, 'connected');
});
test('catálogo tiene etiquetas compatibles con Android y regiones múltiples', async () => {
  const response = await fetch(baseUrl + '/api/fruits');
  assert.equal(response.status, 200);
  const fruits = await response.json();
  const catalog = JSON.parse(readFileSync(new URL('../catalog.json', import.meta.url), 'utf8'));
  assert.equal(fruits.length, catalog.length);
  assert.equal(fruits.find(fruit => fruit.etiqueta_modelo === 'mango').nombre, 'Mango');
  assert.match(fruits.find(fruit => fruit.etiqueta_modelo === 'platano').regiones, /Costa/);
  assert.match(fruits.find(fruit => fruit.etiqueta_modelo === 'platano').regiones, /Selva/);
});
test('detalle e IDs inválidos', async () => {
  assert.equal((await fetch(baseUrl + '/api/fruits/1')).status, 200);
  assert.equal((await fetch(baseUrl + '/api/fruits/999999')).status, 404);
  assert.equal((await fetch(baseUrl + '/api/fruits/invalid')).status, 400);
});
test('consulta exige consentimiento y evita duplicados al reintentar', async () => {
  const body = { event_id: eventId, fruit_id: 1, detection_method: 'manual', used_tts: false };
  const post = data => fetch(baseUrl + '/api/logs', {
    method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(data)
  });
  assert.equal((await post(body)).status, 400);
  assert.equal((await post({ ...body, consent: true })).status, 201);
  assert.equal((await post({ ...body, consent: true })).status, 201);
  const [rows] = await pool.execute('SELECT COUNT(*) AS count FROM query_logs WHERE evento_id = ?', [eventId]);
  assert.equal(rows[0].count, 1);
});
