package com.mochi.music

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Un módulo es una pieza independiente que añade una función a la app.
 * Para crear uno nuevo: implementa esta interfaz y regístralo en [ModuleRegistry.all].
 * Mira MODULOS.md para una guía paso a paso.
 */
interface MochiModule {
    val id: String                      // único y estable, ej. "sleep_timer"
    val name: String                    // nombre visible
    val description: String             // una línea explicando qué hace
    val icon: ImageVector
    val defaultEnabled: Boolean get() = true

    /** Se llama cada vez que empieza una canción (solo si el módulo está activado). */
    fun onTrackChanged(ctx: Context, track: Track) {}

    /** Pantalla del módulo. Se muestra al abrirlo desde la pestaña "Módulos". */
    @Composable
    fun Content(vm: PlayerViewModel)
}

object ModuleRegistry {
    // >>> AÑADE AQUÍ TUS MÓDULOS NUEVOS <<<
    val all: List<MochiModule> = listOf(
        SleepTimerModule,
        StatsModule
    )

    fun enabled(): List<MochiModule> = all.filter { AppSettings.isModuleEnabled(it) }

    fun dispatchTrackChanged(ctx: Context, track: Track) {
        // runCatching: un módulo con errores no puede tumbar la app
        enabled().forEach { m -> runCatching { m.onTrackChanged(ctx, track) } }
    }
}

@Composable
fun ModulesHome(onModule: (MochiModule) -> Unit) {
    val mods = ModuleRegistry.enabled()
    if (mods.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text(
                "No hay módulos activados.\nActívalos en Ajustes.",
                textAlign = TextAlign.Center, color = CocoaSoft
            )
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = BOTTOM_PAD.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(mods, key = { it.id }) { m ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CardColor)
                    .tap { onModule(m) }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(Pink),
                    contentAlignment = Alignment.Center
                ) { Icon(m.icon, null, tint = PinkDeep) }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(m.name, fontWeight = FontWeight.SemiBold, color = Cocoa, fontSize = 16.sp)
                    Text(m.description, fontSize = 12.sp, color = CocoaSoft)
                }
                Icon(Icons.Rounded.ChevronRight, null, tint = CocoaSoft)
            }
        }
    }
}

@Composable
fun ModuleScreen(m: MochiModule, vm: PlayerViewModel, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(Surface2).tap(onClick = onBack),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.ChevronLeft, "Volver", tint = PinkDeep, modifier = Modifier.size(28.dp)) }
            Spacer(Modifier.height(12.dp))
            ScreenTitle(m.name)
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(bottom = 90.dp)) { m.Content(vm) }
    }
}

// ───────────────────────── Módulo: temporizador de sueño ─────────────────────────

object SleepTimerModule : MochiModule {
    override val id = "sleep_timer"
    override val name = "Temporizador de sueño"
    override val description = "Pausa la música sola después de un tiempo."
    override val icon: ImageVector = Icons.Rounded.Bedtime

    var endAtMs by mutableLongStateOf(0L)
        private set
    private var job: Job? = null

    private fun start(minutes: Int, vm: PlayerViewModel) {
        job?.cancel()
        val ms = minutes * 60_000L
        endAtMs = System.currentTimeMillis() + ms
        job = vm.viewModelScope.launch {
            delay(ms)
            vm.pause()
            endAtMs = 0L
        }
    }

    private fun cancel() {
        job?.cancel()
        endAtMs = 0L
    }

    @Composable
    override fun Content(vm: PlayerViewModel) {
        var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
        LaunchedEffect(Unit) {
            while (true) { now = System.currentTimeMillis(); delay(1000) }
        }
        val remaining = endAtMs - now
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(16.dp))
            if (endAtMs > 0 && remaining > 0) {
                Text("La música se pausará en", color = CocoaSoft)
                Text(fmt(remaining), fontSize = 56.sp, fontWeight = FontWeight.Bold, color = PinkDeep)
                Spacer(Modifier.height(12.dp))
                Pill("Cancelar", false) { cancel() }
            } else {
                Text("¿En cuánto tiempo quieres que pare?", color = Cocoa, fontSize = 16.sp)
            }
            Spacer(Modifier.height(24.dp))
            listOf(listOf(15, 30, 45), listOf(60, 90, 120)).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { min -> Pill("$min min", false) { start(min, vm) } }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

// ───────────────────────── Módulo: estadísticas ─────────────────────────

object StatsModule : MochiModule {
    override val id = "stats"
    override val name = "Estadísticas"
    override val description = "Tus canciones más escuchadas."
    override val icon: ImageVector = Icons.Rounded.BarChart
    override val defaultEnabled = true

    // Las reproducciones las cuenta HistoryStore (siempre, para "Más escuchadas" en Inicio).

    @Composable
    override fun Content(vm: PlayerViewModel) {
        val tracks by vm.tracks.collectAsState()
        val plays = HistoryStore.plays
        val byId = remember(tracks) { tracks.associateBy { it.id } }
        val top = remember(plays) { plays.entries.sortedByDescending { it.value }.take(15) }
        if (top.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text("Aún no hay datos.\nEscucha algo y vuelve.", textAlign = TextAlign.Center, color = CocoaSoft)
            }
            return
        }
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(top.withIndex().toList()) { (i, entry) ->
                val t = byId[entry.key]
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CardColor).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${i + 1}", fontWeight = FontWeight.Bold, color = PinkDeep, fontSize = 18.sp, modifier = Modifier.width(32.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t?.title ?: "Canción eliminada", color = Cocoa, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text(t?.artist ?: "", color = CocoaSoft, fontSize = 12.sp, maxLines = 1)
                    }
                    Text("${entry.value}×", color = CocoaSoft)
                }
            }
        }
    }
}
