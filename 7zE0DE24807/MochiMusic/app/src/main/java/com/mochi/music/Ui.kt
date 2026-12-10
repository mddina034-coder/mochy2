package com.mochi.music

import android.graphics.Bitmap
import android.util.LruCache
import android.util.Size
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun fmt(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}

/** Click sin "ripple" de Material: al tocar solo se atenúa un poco, como en iOS. */
fun Modifier.tap(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    this
        .alpha(if (pressed) 0.55f else 1f)
        .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
}

/** Botón de texto plano, rectángulo de esquinas suaves (no cápsula de Material). */
@Composable
fun Pill(text: String, selected: Boolean, selectedColor: Color = PinkDeep, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) selectedColor else Surface2)
            .tap(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text,
            color = if (selected) Color.White else Cocoa,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp
        )
    }
}

@Composable
fun FlacBadge() {
    Text(
        "FLAC",
        Modifier
            .border(1.dp, CocoaSoft.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp, vertical = 1.dp),
        fontSize = 9.sp, fontWeight = FontWeight.Bold, color = CocoaSoft, maxLines = 1
    )
}

/** Interruptor estilo iOS. */
@Composable
fun IosSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val knobX by animateDpAsState(if (checked) 20.dp else 0.dp, label = "knob")
    val track by animateColorAsState(if (checked) PinkDeep else Surface2, label = "track")
    Box(
        Modifier.width(51.dp).height(31.dp).clip(CircleShape).background(track)
            .tap { onChange(!checked) }.padding(2.dp)
    ) {
        Box(Modifier.offset(x = knobX).size(27.dp).clip(CircleShape).background(Color.White))
    }
}

/** Botón circular con "⋯" que ofrece añadir a la cola. */
@Composable
fun MoreButton(t: Track, vm: PlayerViewModel) {
    var open by remember { mutableStateOf(false) }
    Box {
        Box(
            Modifier.size(34.dp).clip(CircleShape).background(Surface2).tap { open = true },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.MoreHoriz, "Más", tint = Cocoa, modifier = Modifier.size(20.dp))
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            modifier = Modifier.background(Surface2)
        ) {
            DropdownMenuItem(
                text = { Text("Reproducir siguiente", color = Cocoa) },
                onClick = { vm.playNext(t); open = false }
            )
            DropdownMenuItem(
                text = { Text("Añadir a la cola", color = Cocoa) },
                onClick = { vm.enqueue(t); open = false }
            )
        }
    }
}

private val artCache = object : LruCache<String, Bitmap>(48 * 1024 * 1024) {
    override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
}

@Composable
fun rememberArt(track: Track?, px: Int = 512): State<Bitmap?> {
    val ctx = LocalContext.current
    return produceState<Bitmap?>(null, track?.albumId, track?.id, px) {
        value = if (track == null) null else withContext(Dispatchers.IO) {
            val key = "${track.albumId}_$px"
            artCache.get(key) ?: try {
                ctx.contentResolver.loadThumbnail(track.uri, Size(px, px), null)
                    .also { artCache.put(key, it) }
            } catch (e: Exception) {
                null
            }
        }
    }
}

@Composable
fun Art(track: Track?, modifier: Modifier, shape: Shape, px: Int = 512) {
    val bmp by rememberArt(track, px)
    Box(modifier.clip(shape).background(CardColor), contentAlignment = Alignment.Center) {
        val b = bmp
        if (b != null) {
            Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Icon(
                Icons.Rounded.MusicNote, null,
                tint = CocoaSoft.copy(alpha = 0.6f), modifier = Modifier.fillMaxSize(0.4f)
            )
        }
    }
}

/** Barra de progreso fina (arrastrable y tocable), como en Apple Music. */
@Composable
fun SeekBar(
    frac: Float,
    active: Color,
    track: Color,
    onChange: (Float) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val change by rememberUpdatedState(onChange)
    val done by rememberUpdatedState(onDone)
    Box(
        modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(Unit) {
                detectTapGestures { change((it.x / size.width).coerceIn(0f, 1f)); done() }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { change((it.x / size.width).coerceIn(0f, 1f)) },
                    onDragEnd = { done() },
                    onDragCancel = { done() }
                ) { c, _ ->
                    c.consume()
                    change((c.position.x / size.width).coerceIn(0f, 1f))
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(track))
        Box(Modifier.fillMaxWidth(frac.coerceIn(0f, 1f)).height(6.dp).clip(CircleShape).background(active))
    }
}
