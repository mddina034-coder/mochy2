# Cómo crear un módulo para Mochi Music 🍡

Un módulo es un archivo Kotlin que añade una función a la app (temporizador, estadísticas, letras, ecualizador...).
Aparece solo en **Ajustes → Módulos** (con interruptor) y, si está activado, en la pestaña **Módulos** de la biblioteca.

## 3 pasos
1. Crea un archivo nuevo en `app/src/main/java/com/mochi/music/`, por ejemplo `HolaModule.kt`.
2. Implementa `MochiModule` (plantilla abajo).
3. Añádelo a la lista en `Modules.kt`:
   ```kotlin
   val all: List<MochiModule> = listOf(SleepTimerModule, StatsModule, HolaModule)
   ```
Sube los cambios a GitHub y el APK se compila solo.

## Plantilla
```kotlin
package com.mochi.music

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

object HolaModule : MochiModule {
    override val id = "hola"                       // único y estable
    override val name = "Hola mundo"
    override val description = "Mi primer módulo."
    override val icon: ImageVector = Icons.Rounded.Favorite
    override val defaultEnabled = true

    // Opcional: reacciona cuando cambia la canción
    override fun onTrackChanged(ctx: Context, track: Track) {
        // ej. guardar algo, registrar, etc.
    }

    // Pantalla del módulo. Tienes el reproductor en `vm`.
    @Composable
    override fun Content(vm: PlayerViewModel) {
        Text("¡Hola desde un módulo!", color = Cocoa)
    }
}
```

## Qué puedes usar
- **Reproductor** (`vm`): `vm.tracks`, `vm.ui` (canción actual, posición...), `vm.play(lista, indice)`, `vm.pause()`, `vm.togglePlay()`, `vm.next()`, `vm.previous()`, `vm.seek(ms)`.
- **Colores del tema** (se adaptan al acento y al modo AMOLED/Oscuro/Claro): `PinkDeep` (acento), `Pink` (acento suave), `Cocoa` (texto), `CocoaSoft` (texto secundario), `CardColor` (superficie), `Surface2` (superficie elevada), más `Mint`, `Lavender`, `Peach`, `Sky`.
- **Componentes**: `Pill(...)`, `Art(track, modifier, shape)`, `TrackRow(...)`, `IosSwitch(...)`, `Modifier.tap { }` (click sin ripple), `fmt(ms)`.
- **Historial**: `HistoryStore.recent` (ids recientes) y `HistoryStore.plays` (reproducciones por id).
- Un módulo que falle no tumba la app (los eventos van protegidos).

## Módulos incluidos como ejemplo
- `SleepTimerModule`: pantalla + tarea en segundo plano.
- `StatsModule`: muestra las reproducciones guardadas en `HistoryStore`.

## Ideas
Letras sincronizadas, ecualizador, listas de reproducción, widget, Last.fm, importar carátulas, modo coche...
