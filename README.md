# FruitExplorer

Aplicación Android nativa en Java y XML, con API REST Express y MySQL local. El catálogo tiene ocho frutas con fotos, búsqueda con SearchView, tarjetas RecyclerView, filtros por región, detalle y lectura de voz.

## Iniciar en esta computadora

1. Desde PowerShell, en `C:\frutas`, ejecutar `.\iniciar-backend.ps1`.
2. Abrir `C:\frutas` en Android Studio y sincronizar Gradle.
3. Elegir `app` y el emulador Medium Phone; pulsar Run.

El script usa Node.js y MariaDB de `C:\xampp\mysql\bin`. Crea una instancia separada en `backend/.local/mysql`, puerto 3307, sin modificar las bases existentes de XAMPP. La API escucha solo en `127.0.0.1:3100`; es una instalación local de desarrollo, no un despliegue en nube.

La app conecta al host del emulador con `http://10.0.2.2:3100`. Al iniciar carga SQLite inmediatamente, pide el catálogo a la API en un hilo de trabajo y guarda una caché transaccional para futuras aperturas. El encabezado muestra `Actualizado` o `Sin conexión`. Los nuevos datos recibidos se muestran al navegar a otra pantalla, para no interrumpir una búsqueda en curso.

## Estructura

- `app/src/main/java/com/fruitexplorer/model`: datos.
- `data`: SQLite y cliente HTTP; sin dependencias de red externas.
- `ui`: navegación, SearchView, RecyclerView, Adapter y ViewHolder.
- `voice`: TextToSpeech.
- `app/src/main/res/layout`: pantallas XML.
- `app/src/main/res/drawable`: fotos y fondos.
- `backend`: servidor, SQL y pruebas.
- `database`: esquema y semillas del catálogo local original.

## Verificar

```powershell
.\tests\run-tests.ps1
.\gradlew.bat :app:assembleDebug :app:lintDebug
cd backend
npm.cmd test
```

El APK se genera en `app/build/outputs/apk/debug/app-debug.apk`. La copia de entrega está en `dist/FruitExplorer.apk`.

## Teléfono físico

Con USB y depuración autorizada, ejecutar `adb -s SERIAL reverse tcp:3100 tcp:3100` y compilar con `-PapiBaseUrl=http://127.0.0.1:3100`. La configuración HTTP está limitada a direcciones locales y solo existe en debug. Para distribuir usar una API HTTPS y configurar `apiBaseUrl` con su URL.

## Alcance pendiente

La cámara y el modelo TFLite no están implementados; la pantalla lo informa. El servidor implementa `/api/logs` y exige consentimiento, pero la app todavía no envía consultas automáticamente ni tiene historial visible. No recoge ubicación. La base remota reserva campos nutricionales, pero no se inventan datos: las fichas actuales muestran descripción, sabor y apariencia. El backend no tiene autenticación y está limitado al equipo local; requiere autenticación y configuración de producción antes de publicarlo.
