import express from 'express';
import { getCatalog } from '../catalogService.js';

const router = express.Router();
router.get('/', async (req, res, next) => {
  try { res.json(await getCatalog()); } catch (error) { next(error); }
});
router.get('/:id', async (req, res, next) => {
  const id = Number(req.params.id);
  if (!Number.isSafeInteger(id) || id < 1) {
    return res.status(400).json({ error: 'ID de fruta inválido' });
  }
  try {
    const fruits = await getCatalog(id);
    if (!fruits.length) return res.status(404).json({ error: 'Fruta no encontrada' });
    res.json(fruits[0]);
  } catch (error) { next(error); }
});
export default router;
