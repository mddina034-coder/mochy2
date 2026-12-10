# Mochi Music
Reproductor local de música (FLAC, MP3, etc.) para Android 10+. Estilo "Apple Music" en negro AMOLED.

## Obtener el APK (sin Android Studio)
1. Sube TODO el contenido de esta carpeta a tu repositorio de GitHub (incluida la carpeta oculta `.github`).
2. Pestaña **Actions** → "Build APK" (corre solo al subir; si no, "Run workflow").
3. Descarga **MochiMusic-apk** cuando termine (5-8 min) e instala el .apk.
   Si ya tenías Mochi Music instalada, desinstálala primero (cada compilación se firma con una clave de depuración distinta).

## Estilo
- **Negro AMOLED** por defecto (Ajustes → Apariencia: Negro AMOLED / Oscuro / Claro).
- Inicio con "Escuchado recientemente", "Más escuchadas" e "Historial" (se llenan solos al escuchar).
- Barra de navegación y mini reproductor flotantes; reproductor completo con carátula a pantalla completa y fondo difuminado.
- Icono: fondo negro con la "R" (`res/drawable-nodpi/ic_launcher_foreground.png`).

## Personalizar
- **Ajustes** (botón de perfil arriba a la derecha en Inicio): modo de apariencia, color de acento y módulos.
- **Módulos**: funciones opcionales. Mira `MODULOS.md`.
