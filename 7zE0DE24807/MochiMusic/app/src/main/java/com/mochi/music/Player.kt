package com.mochi.music

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player

@Composable
fun MiniPlayer(ui: PlayerUi, vm: PlayerViewModel, modifier: Modifier, onOpen: () -> Unit) {
    val t = ui.current ?: return
    val shape = RoundedCornerShape(26.dp)
    Row(
        modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(shape)
            .background(CardColor.copy(alpha = 0.97f))
            .border(0.5.dp, Cocoa.copy(alpha = 0.10f), shape)
            .tap(onClick = onOpen)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Art(t, Modifier.size(48.dp), RoundedCornerShape(8.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                t.title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Cocoa,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                "${t.artist} — ${t.album}", fontSize = 14.sp, color = CocoaSoft,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Box(Modifier.size(46.dp).tap { vm.togglePlay() }, contentAlignment = Alignment.Center) {
            Icon(
                if (ui.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                if (ui.isPlaying) "Pausa" else "Reproducir",
                tint = Cocoa, modifier = Modifier.size(36.dp)
            )
        }
        Box(Modifier.size(46.dp).tap { vm.next() }, contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.FastForward, "Siguiente", tint = Cocoa, modifier = Modifier.size(36.dp))
        }
    }
}

@Composable
private fun GlassCircleButton(active: Boolean, icon: ImageVector, desc: String, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape)
            .background(if (active) Color.White.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.2f))
            .tap(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, desc, tint = if (active) Color.Black else Color.White, modifier = Modifier.size(22.dp))
    }
}

@Composable
fun FullPlayer(
    ui: PlayerUi,
    vm: PlayerViewModel,
    tracks: List<Track>,
    onClose: () -> Unit,
    onNavigate: (String, List<Track>) -> Unit
) {
    val t = ui.current
    val bmp by rememberArt(t, 1024)
    var drag by remember { mutableStateOf<Float?>(null) }
    var menu by remember { mutableStateOf(false) }
    val frac = if (ui.durationMs > 0) (ui.positionMs.toFloat() / ui.durationMs).coerceIn(0f, 1f) else 0f
    val canBlur = Build.VERSION.SDK_INT >= 31

    Box(
        Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) {
            var total = 0f
            detectVerticalDragGestures(
                onDragStart = { total = 0f },
                onDragEnd = { if (total > 220f) onClose() },
                onDragCancel = { }
            ) { _, dy -> total += dy }
        }
    ) {
        // Fondo: la propia carátula, muy desenfocada, para que los colores "sangren" hacia abajo.
        bmp?.let { b ->
            Image(
                b.asImageBitmap(), null,
                Modifier.fillMaxSize().then(if (canBlur) Modifier.blur(70.dp) else Modifier),
                contentScale = ContentScale.Crop,
                alpha = if (canBlur) 1f else 0.35f
            )
        }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.30f)))

        BoxWithConstraints(Modifier.fillMaxSize()) {
            val artH = minOf(maxWidth, maxHeight * 0.52f)
            Column(Modifier.fillMaxSize()) {
                // Carátula a todo el ancho; su parte baja se funde con el fondo.
                Box(Modifier.fillMaxWidth().height(artH)) {
                    Box(
                        Modifier.fillMaxSize()
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            .drawWithContent {
                                drawContent()
                                drawRect(
                                    Brush.verticalGradient(0.72f to Color.Black, 1f to Color.Transparent),
                                    blendMode = BlendMode.DstIn
                                )
                            }
                    ) {
                        Art(t, Modifier.fillMaxSize(), RoundedCornerShape(0.dp), px = 1024)
                    }
                    Box(
                        Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 8.dp)
                            .width(44.dp).height(5.dp).clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.55f))
                            .tap(onClick = onClose)
                    )
                }

                Column(
                    Modifier.weight(1f).fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    // Título + artista + botones
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                t?.title ?: "", fontSize = 26.sp, fontWeight = FontWeight.Bold,
                                color = Color.White, letterSpacing = (-0.5).sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                t?.artist ?: "", fontSize = 21.sp, fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.7f),
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        GlassCircleButton(ui.shuffle, Icons.Rounded.Shuffle, "Aleatorio") { vm.toggleShuffle() }
                        Spacer(Modifier.width(10.dp))
                        Box {
                            GlassCircleButton(false, Icons.Rounded.MoreHoriz, "Más") { menu = true }
                            DropdownMenu(
                                expanded = menu, onDismissRequest = { menu = false },
                                modifier = Modifier.background(Surface2)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Ver álbum", color = Cocoa) },
                                    onClick = {
                                        menu = false
                                        t?.let { cur -> onNavigate(cur.album, tracks.filter { it.albumId == cur.albumId }) }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Ver artista", color = Cocoa) },
                                    onClick = {
                                        menu = false
                                        t?.let { cur -> onNavigate(cur.artist, tracks.filter { it.artist == cur.artist }) }
                                    }
                                )
                            }
                        }
                    }

                    // Barra de progreso + tiempos + calidad
                    Column {
                        SeekBar(
                            frac = drag ?: frac,
                            active = Color.White.copy(alpha = 0.92f),
                            track = Color.White.copy(alpha = 0.25f),
                            onChange = { drag = it },
                            onDone = {
                                drag?.let { vm.seek((it * ui.durationMs).toLong()) }
                                drag = null
                            }
                        )
                        Box(Modifier.fillMaxWidth()) {
                            Text(
                                fmt(drag?.let { (it * ui.durationMs).toLong() } ?: ui.positionMs),
                                Modifier.align(Alignment.CenterStart),
                                fontSize = 13.sp, color = Color.White.copy(alpha = 0.6f)
                            )
                            if (t?.isFlac == true) {
                                val khz = if (ui.sampleRateHz > 0)
                                    " · " + "%.1f".format(ui.sampleRateHz / 1000f).removeSuffix(".0").removeSuffix(",0") + "kHz"
                                else ""
                                Text(
                                    "LOSSLESS$khz",
                                    Modifier.align(Alignment.Center),
                                    fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp, color = Color.White.copy(alpha = 0.6f)
                                )
                            }
                            Text(
                                fmt(ui.durationMs),
                                Modifier.align(Alignment.CenterEnd),
                                fontSize = 13.sp, color = Color.White.copy(alpha = 0.6f)
                            )
                        }
                    }

                    // Controles
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(72.dp).tap { vm.previous() }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.FastRewind, "Anterior", tint = Color.White, modifier = Modifier.size(52.dp))
                        }
                        Box(Modifier.size(88.dp).tap { vm.togglePlay() }, contentAlignment = Alignment.Center) {
                            Icon(
                                if (ui.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                if (ui.isPlaying) "Pausa" else "Reproducir",
                                tint = Color.White, modifier = Modifier.size(80.dp)
                            )
                        }
                        Box(Modifier.size(72.dp).tap { vm.next() }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.FastForward, "Siguiente", tint = Color.White, modifier = Modifier.size(52.dp))
                        }
                    }

                    // Repetir
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        Box(Modifier.size(48.dp).tap { vm.cycleRepeat() }, contentAlignment = Alignment.Center) {
                            Icon(
                                if (ui.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                "Repetir",
                                tint = if (ui.repeatMode == Player.REPEAT_MODE_OFF) Color.White.copy(alpha = 0.5f) else Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
