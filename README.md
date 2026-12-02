# FruitExplorer

Aplicación Android nativa en Java y XML, con API REST Express y MySQL local. El catálogo tiene 17 frutas, ocho con foto, búsqueda con SearchView, tarjetas RecyclerView, filtros por región, detalle, lectura de voz y escáner CameraX con modelo local TFLite.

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

La cámara CameraX y el flujo hacia el detalle están implementados. El modelo recibido (`converted_tflite_quantized.zip`) tiene 12 clases: ciruela, plátano, piña, naranja, zarzamora, lúcuma, maracuyá, papaya, coco, aguaymanto, guanábana y mamey. Las doce tienen ficha. La app no reconoce todas las frutas del Perú; mango, chirimoya, aguaje, cocona y camu camu están en el catálogo pero no en este modelo.

El modelo y sus etiquetas originales están en `app/src/main/assets`. Entrada comprobada: uint8 `[1,224,224,3]`, escala 0.0078431377, punto cero 127. Salida: uint8 `[1,12]`, escala 0.00390625, punto cero 0. El clasificador lee estos parámetros desde los tensores, cuantiza la entrada y descuantiza la salida. También admite modelos float32. `model_config.json` contiene normalización de Teachable Machine (media 127.5 y desviación 127.5) y umbrales. No cambiar el orden de labels.txt: se elimina el prefijo numérico y se convierte `maraculla` a la etiqueta de catálogo `maracuya` al buscar la ficha.

El reconocimiento se ejecuta al tocar Identificar. Rechaza confianza menor a 0.85, margen entre las dos clases principales menor a 0.15 y la clase `desconocida` si un modelo futuro la incluye. El modelo recibido no tiene esa clase negativa, por lo que puede dar resultados incorrectos con objetos o frutas no entrenadas. No se ha validado una precisión global.

Prueba de inferencia en emulador, con tres fotos del catálogo: plátano → plátano (0.9961), piña → piña (0.9961), lúcuma → lúcuma (0.7852, rechazada por el umbral). Son comprobaciones de integración, no un conjunto de evaluación independiente. Ejecutar con `gradlew :app:assembleDebugAndroidTest` e `adb shell am instrument -w com.fruitexplorer.test/com.fruitexplorer.camera.ModelSmokeTest` tras instalar ambos APK de debug.

Las etiquetas deben corresponder a `etiqueta_modelo` del catálogo (por ejemplo `mango`, `camu_camu`). Si una clase no tiene ficha, se informa al usuario. El teléfono debe probarse con frutas reales y fotografías de evaluación distintas del entrenamiento. Las fotos no se guardan ni se envían al servidor. El permiso de cámara se solicita solo desde el escáner.

Las nueve fichas nuevas son descripciones generales iniciales y sus regiones no son una distribución exhaustiva. La denominación mamey puede referirse a especies diferentes; confirmar qué especie aparece en el entrenamiento antes de ampliar su ficha. Faltan fotos de esas nueve frutas.

El servidor implementa `/api/logs` y exige consentimiento, pero la app todavía no envía consultas automáticamente ni tiene historial visible. No recoge ubicación. La base remota reserva campos nutricionales, pero no se inventan datos: las fichas actuales muestran descripción, sabor y apariencia. El backend no tiene autenticación y está limitado al equipo local; requiere autenticación y configuración de producción antes de publicarlo.
