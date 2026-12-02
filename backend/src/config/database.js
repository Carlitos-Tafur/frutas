import mysql from 'mysql2/promise';
import 'dotenv/config';
const pool = mysql.createPool({
  host: process.env.DB_HOST || '127.0.0.1',
  user: process.env.DB_USER || 'root',
  password: process.env.DB_PASSWORD || '',
  database: process.env.DB_NAME || 'fruit_explorer',
  port: Number(process.env.DB_PORT || 3307),
  connectionLimit: 5,
  connectTimeout: 5000,
  charset: 'utf8mb4'
});
export default pool;
