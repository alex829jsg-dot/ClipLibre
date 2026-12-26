# ClipLibre (Android APK)

Descargador de videos real para Android basado en `youtubedl-android` (`yt-dlp` + `FFmpeg` dentro del propio teléfono), compatible con **TikTok, YouTube, Instagram y Pinterest**.

## Características incluidas
- Descarga real en `Download/ClipLibre` (visible en tu Galería mediante `MediaScanner`).
- Selector de calidad: **4K / Máxima**, **1080p**, **720p** y **MP3 Audio**.
- Servicio en primer plano (`DownloadService`) con notificación de progreso real para que no se corte al minimizar o bloquear la pantalla.
- Recibir enlaces directamente desde **Compartir → ClipLibre** (`ACTION_SEND`).
- Botón para **actualizar el motor `yt-dlp`** dentro de **Ajustes**.
- Aviso de **Actualización de software** con diseño translúcido oscuro que **solo aparece cuando publicas una nueva versión real en GitHub Releases**.

## Cómo compilar tu APK solo desde GitHub (en el celular)
1. Crea un repositorio **Public** en [github.com](https://github.com) llamado `ClipLibre`.
2. Descomprime este `.zip` y sube todo su contenido al repositorio (rama `main`).
   - Asegúrate de incluir la carpeta oculta `.github/workflows/build.yml`.
3. Ve a la pestaña **Actions** y espera a que **Build APK** termine en verde.
4. Entra a esa ejecución, baja a **Artifacts**, descarga `ClipLibre-APK`, descomprímelo e instala el `.apk` en tu Android (`arm64-v8a`).

## Cómo activar los avisos reales de actualización
1. Abre `app/build.gradle.kts` en GitHub y cambia:
   ```kotlin
   buildConfigField("String", "GITHUB_REPO", "\"\"")
   ```
   por tu usuario y repositorio, por ejemplo:
   ```kotlin
   buildConfigField("String", "GITHUB_REPO", "\"tu-usuario/ClipLibre\"")
   ```
2. Cuando saques una nueva versión, sube `versionCode` y `versionName` en `app/build.gradle.kts`.
3. En tu repositorio de GitHub ve a **Releases → Create a new release**, pon el tag `v1.1.0`, escribe el resumen y la lista de cambios con guiones `-`, y adjunta el `.apk`.
4. Si una actualización es obligatoria, escribe `[OBLIGATORIA]` en la descripción del Release.
