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

## Compilar en GitHub Actions (sin Android SDK local)

El workflow `.github/workflows/android.yml` corre en cada push a la rama `android` que toque `android/` (o a mano desde la pestaña **Actions > Android APK > Run workflow**). Ejecuta los tests, compila el APK debug, lo sube como artifact (`seraphim-vision-debug-N`, dura 30 días) y lo publica en el Release `android-latest`. Desde el celular, este link descarga siempre el último APK, sin zip ni sesión de GitHub:

https://github.com/xHellish/seraphim/releases/download/android-latest/seraphim-vision.apk
 Todo cabe en los minutos gratis de GitHub Actions.

Cada APK lleva `versionCode` = número de ejecución, así que instala encima del anterior.

### Configuración opcional

En **Settings > Secrets and variables > Actions** del repo:

| Nombre | Tipo | Para qué |
|---|---|---|
| `SERAPHIM_BASE_URL` | Variable | Otra URL de backend. Sin ella el APK de Actions usa `https://seraphim-vision.onrender.com`. |
| `ANDROID_DEBUG_KEYSTORE_BASE64` | Secret | Firma fija para el APK. Sin ella cada compilación usa una clave nueva y Android no deja actualizar: hay que desinstalar antes. Se genera una vez con `keytool -genkeypair -v -keystore debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"` y se guarda `base64 -w0 debug.keystore`. |

### Firebase App Distribution (notificación en el celular)

El paso está en el workflow pero no se ejecuta hasta que existan los dos secrets de abajo. Firebase App Distribution es gratis (plan Spark, sin tarjeta). El proyecto de Firebase lo creas tú:

1. En [console.firebase.google.com](https://console.firebase.google.com) crea un proyecto (sin Google Analytics si no lo quieres).
2. Agrega una app **Android** con el paquete `app.seraphimvision`. No hace falta descargar `google-services.json`: la app no usa el SDK de Firebase.
3. En **App Distribution**, acepta los términos. En **Testers & Groups** agrega tu correo.
4. Copia el **App ID** (Configuración del proyecto > General, tiene la forma `1:123…:android:abc…`).
5. En [Google Cloud Console](https://console.cloud.google.com/iam-admin/serviceaccounts) del mismo proyecto crea una cuenta de servicio con el rol **Firebase App Distribution Admin** y descarga una clave JSON.
6. En GitHub agrega:

| Nombre | Tipo | Valor |
|---|---|---|
| `FIREBASE_APP_ID` | Secret | El App ID del paso 4 |
| `FIREBASE_SERVICE_ACCOUNT` | Secret | El contenido completo del JSON del paso 5 |
| `FIREBASE_TESTERS` | Variable (opcional) | Correos separados por comas que reciben cada versión, p. ej. el tuyo |

7. En el celular instala **Firebase App Tester** (llega por la invitación de correo de App Distribution) e inicia sesión con ese correo. Cada push a `android` te enviará una notificación con la versión nueva.

Conviene configurar también `ANDROID_DEBUG_KEYSTORE_BASE64`; si no, App Tester no puede instalar una versión encima de otra.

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
