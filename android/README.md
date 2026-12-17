# Seraphim Vision para Android (MVP)

App nativa en Kotlin + Jetpack Compose que usa el backend actual del repo (`server.js`). No hay backend nuevo: la app solo llama a los endpoints que ya existen.

## Pantallas

| Pantalla | Qué hace | Backend |
|---|---|---|
| **Inicio** | Logo, buscador, pestañas Todo / Libros / Papers / Web, filtro de idioma de los textos y búsquedas recientes. El menú de tres puntos cambia el idioma de la app (Español / English). | – |
| **Resultados** | Lista de PDFs verificados con fuente, autores/año, extracto, dominio y tamaño. "Cargar más", aviso de motores caídos, guardar con el marcador. | `GET /api/search?q=&page=&type=&lang=` |
| **Visor PDF** | Descarga el PDF por el proxy del backend y lo muestra con `PdfRenderer` (página a página). Botones **Descargar** (copia a la carpeta Descargas) y **Audiolibro**. | `GET /api/download?url=` |
| **Reproductor de audiolibro** | Extrae el texto del PDF (PdfBox-Android) y lo lee con el texto a voz del sistema: reproducir/pausa, anterior/siguiente, barra de progreso por fragmentos y velocidad 0.75x–2x. | – |
| **Guardados** | PDFs marcados, guardados en el dispositivo. | – |
| **Historial** | Búsquedas recientes (tocar repite la búsqueda) y PDFs abiertos; botón Borrar. | – |

Guardados e Historial se guardan en el teléfono (SharedPreferences), no en el servidor.

## Compilar

Requisitos: JDK 17+ y Android SDK 35 (Android Studio lo instala solo).

```bash
cd android
./gradlew assembleDebug
```

El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

### URL del backend

Por defecto la app usa `http://10.0.2.2:3000`, que es el `localhost` del PC visto desde el emulador (arranca el servidor con `npm start` en la raíz del repo). Para un teléfono real o para producción, pasa la URL de Render:

```bash
./gradlew assembleDebug -PseraphimBaseUrl=https://tu-servicio.onrender.com
```

o cámbiala en `gradle.properties`. Solo se permite HTTP (sin TLS) hacia `10.0.2.2` y `localhost`.

## Pruebas

```bash
./gradlew testDebugUnitTest      # tests unitarios
./gradlew lintDebug
```

## Estructura

```
app/src/main/java/app/seraphimvision/
  MainActivity.kt          AppCompatActivity + Compose (necesaria para el cambio de idioma)
  SeraphimApp.kt           Contenedor de dependencias
  data/                    Cliente HTTP del backend, modelos, Guardados/Historial, caché y texto de PDFs
  ui/SeraphimNavHost.kt    Navegación y barra inferior (Inicio, Guardados, Historial)
  ui/ViewModels.kt         Búsqueda, visor PDF y reproductor
  ui/screens/              Las seis pantallas
  ui/components/           Marco pixel en escalón, botones, chips, tarjeta de resultado
  ui/theme/                Paleta AXM y fuente BitPap (las mismas de la web)
```

## Límites del MVP

- El audiolibro usa el texto a voz del dispositivo y suena solo con la pantalla abierta (sin servicio en segundo plano ni controles en la notificación).
- Los PDFs escaneados (solo imagen) no tienen texto para el audiolibro.
- El backend limita las descargas a 50 MB y a 10 por minuto por IP; el visor depende de ese límite.
- Los resultados no muestran miniatura de la primera página (la web sí).
