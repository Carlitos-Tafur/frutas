import express from 'express';
import cors from 'cors';
import fruitRoutes from './routes/fruitRoutes.js';
import logRoutes from './routes/logRoutes.js';
import pool from './config/database.js';

export const app = express();
app.disable('x-powered-by');
app.use(cors());
app.use(express.json({ limit: '32kb' }));
app.get('/health', async (req, res, next) => {
  try { await pool.query('SELECT 1'); res.json({ status: 'ok', database: 'connected' }); }
  catch (error) { next(error); }
});
app.use('/api/fruits', fruitRoutes);
app.use('/api/logs', logRoutes);
app.use((req, res) => res.status(404).json({ error: 'Ruta no encontrada' }));
app.use((error, req, res, next) => {
  console.error('Error API:', error.code || error.message);
  res.status(error.status === 400 ? 400 : 500).json({ error: 'No se pudo completar la solicitud' });
});
