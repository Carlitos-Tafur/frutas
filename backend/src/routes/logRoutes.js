import express from 'express';
import pool from '../config/database.js';

const router = express.Router();
router.post('/', async (req, res, next) => {
  const { event_id, fruit_id, detection_method, used_tts = false, consent = false } = req.body;
  if (consent !== true || !Number.isSafeInteger(fruit_id) || fruit_id < 1 ||
      !['manual', 'camera'].includes(detection_method) || typeof used_tts !== 'boolean' ||
      typeof event_id !== 'string' || !/^[0-9a-f-]{36}$/i.test(event_id)) {
    return res.status(400).json({ error: 'Consulta inválida o sin consentimiento' });
  }
  try {
    const [fruits] = await pool.execute('SELECT id FROM frutas WHERE id = ?', [fruit_id]);
    if (!fruits.length) return res.status(404).json({ error: 'Fruta no encontrada' });
    await pool.execute(`INSERT INTO query_logs
      (evento_id, fruit_id, metodo_deteccion, tts_usado, ubicacion_zona)
      VALUES (?, ?, ?, ?, 'Desconocida')
      ON DUPLICATE KEY UPDATE evento_id = VALUES(evento_id)`,
      [event_id, fruit_id, detection_method, used_tts]);
    res.status(201).json({ message: 'Consulta registrada', event_id });
  } catch (error) { next(error); }
});
export default router;
