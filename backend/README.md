# Backend FruitExplorer

Integración del ZIP del equipo. Se corrigieron las consultas que utilizaban `fruits/regions` para usar `frutas/regiones` y su relación muchos a muchos. Las rutas son la única implementación HTTP; se quitaron los controladores duplicados sin uso.

## Configuración local

`../iniciar-backend.ps1` inicia la instancia MySQL aislada y la API. Dependencias: Node.js y MariaDB de XAMPP en esta computadora. `.env.example` documenta los puertos; `.env` y `.local` se excluyen de Git. La instancia local usa root sin contraseña y solo escucha en loopback; configurar un usuario restringido y contraseña para otros entornos.

Alternativa con un MySQL propio: copiar `.env.example` a `.env`, ajustar host, puerto y credenciales, ejecutar `npm ci`, `npm run setup` y `npm start`.

`database.sql` es el esquema corregido. `catalog.json` contiene el mismo catálogo y las etiquetas de Android. `npm run setup` crea tablas y carga las semillas sin eliminar el historial. Está pensado para una base nueva; no migra automáticamente instalaciones de esquemas incompatibles del ZIP original.

## API

- `GET /health`: verifica también la conexión a MySQL.
- `GET /api/fruits`: array con `id`, `nombre`, `etiqueta_modelo`, `descripcion`, `sabor`, `apariencia` y `regiones` (texto separado por comas). Otros campos nutricionales pueden ser null.
- `GET /api/fruits/:id`: una ficha, 400 para ID inválido y 404 si no existe.
- `POST /api/logs`: requiere `event_id` UUID, `fruit_id` entero, `detection_method` (`manual` o `camera`), `used_tts` booleano y `consent: true`. No recoge ubicación. Reintentar el mismo UUID no crea otro registro.

El servidor escucha por defecto en `127.0.0.1:3100`. Los errores no exponen SQL ni credenciales. No es una API pública autenticada ni está publicada en nube.

## Pruebas

Con MySQL preparado: `npm test`. Las pruebas levantan una API en un puerto temporal y verifican salud, catálogo, detalle, validación y registro idempotente. Crean un evento con UUID de prueba y eliminan solo ese evento al terminar.
