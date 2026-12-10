package com.mochi.music

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Espacio inferior para que el contenido no quede tapado por el mini reproductor y la barra. */
const val BOTTOM_PAD = 190

@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text, modifier,
        fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = Cocoa, letterSpacing = (-1).sp
    )
}

@Composable
fun SectionHeader(title: String, onClick: (() -> Unit)? = null) {
    Row(
        Modifier
            .padding(horizontal = 20.dp)
            .then(if (onClick != null) Modifier.tap(onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title, fontSize = 21.sp, fontWeight = FontWeight.Bold,
            color = Cocoa.copy(alpha = 0.92f), letterSpacing = (-0.4).sp
        )
        if (onClick != null) {
            Icon(Icons.Rounded.ChevronRight, null, tint = CocoaSoft, modifier = Modifier.size(26.dp))
        }
    }
}

@Composable
fun TrackRow(t: Track, playing: Boolean, vm: PlayerViewModel, rank: Int? = null, onClick: () -> Unit) {
    val rowColor by animateColorAsState(
        targetValue = if (playing) PinkDeep.copy(alpha = 0.105f) else Surface2.copy(alpha = 0.42f),
        label = "track-row-color"
    )
    val titleColor by animateColorAsState(
        targetValue = if (playing) PinkDeep else Cocoa,
        label = "track-title-color"
    )
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.985f else 1f, label = "track-press-scale")

    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .scale(scale)
            .clip(RoundedCornerShape(17.dp))
            .background(rowColor)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (rank != null) {
            Text("$rank", Modifier.width(28.dp), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = CocoaSoft)
        }
        Box {
            Art(t, Modifier.size(54.dp), RoundedCornerShape(12.dp))
            if (playing) {
                Box(Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)).background(PinkDeep.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Equalizer, null, tint = PinkDeep, modifier = Modifier.size(25.dp))
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    t.title, Modifier.weight(1f, fill = false),
                    fontSize = 15.sp, fontWeight = if (playing) FontWeight.Bold else FontWeight.SemiBold,
                    color = titleColor, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                if (t.isFlac) {
                    Spacer(Modifier.width(6.dp))
                    FlacBadge()
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(t.artist, fontSize = 13.sp, color = CocoaSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Text(fmt(t.durationMs), fontSize = 12.sp, color = CocoaSoft)
        MoreButton(t, vm)
    }
}

/** Lista en columnas de 3 filas que se desliza en horizontal (como "Más escuchadas"). */
@Composable
fun TrackColumns(items: List<Track>, ui: PlayerUi, vm: PlayerViewModel, showRank: Boolean, onPlay: (Int) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        itemsIndexed(items.chunked(3)) { ci, chunk ->
            Column(Modifier.fillParentMaxWidth(0.92f)) {
                chunk.forEachIndexed { ri, t ->
                    val idx = ci * 3 + ri
                    TrackRow(t, ui.current?.id == t.id, vm, if (showRank) idx + 1 else null) { onPlay(idx) }
                }
            }
        }
    }
}

@Composable
fun CoverCard(art: Track, title: String, subtitle: String, onClick: () -> Unit) {
    Column(Modifier.width(150.dp).tap(onClick = onClick)) {
        Art(art, Modifier.size(150.dp), RoundedCornerShape(22.dp))
        Spacer(Modifier.height(8.dp))
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Cocoa, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, fontSize = 15.sp, color = CocoaSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun PlayShuffleButtons(onPlay: () -> Unit, onShuffle: () -> Unit) {
    @Composable
    fun Btn(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit, mod: Modifier) {
        Row(
            mod.clip(RoundedCornerShape(12.dp)).background(Surface2).tap(onClick = onClick).padding(vertical = 13.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = PinkDeep, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, color = PinkDeep, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
        }
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Btn("Reproducir", Icons.Rounded.PlayArrow, onPlay, Modifier.weight(1f))
        Btn("Aleatorio", Icons.Rounded.Shuffle, onShuffle, Modifier.weight(1f))
    }
}

// ───────────────────────────── Inicio ─────────────────────────────

@Composable
fun HomeScreen(
    tracks: List<Track>,
    ui: PlayerUi,
    vm: PlayerViewModel,
    onSettings: () -> Unit,
    openDetail: (String, List<Track>) -> Unit
) {
    val byId = remember(tracks) { tracks.associateBy { it.id } }
    val recent = HistoryStore.recent
    val plays = HistoryStore.plays
    val recentTracks = remember(byId, recent) { recent.mapNotNull { byId[it] } }
    val top = remember(byId, plays) {
        plays.entries.sortedByDescending { it.value }.mapNotNull { byId[it.key] }.take(12)
    }
    val albums = remember(tracks) {
        tracks.groupBy { it.albumId }.values.sortedBy { it.first().album.lowercase() }
    }

    LazyColumn(contentPadding = PaddingValues(bottom = BOTTOM_PAD.dp)) {
        item { Column {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScreenTitle("Inicio", Modifier.weight(1f))
                Box(
                    Modifier.size(42.dp).clip(CircleShape).background(Surface2).tap(onClick = onSettings),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.Person, "Ajustes", tint = Cocoa) }
            }
        }}

        if (tracks.isEmpty()) {
            item { Column {
                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                    Text("No encontré canciones en este teléfono.", color = CocoaSoft, textAlign = TextAlign.Center)
                }
            }}
        }

        if (recentTracks.isNotEmpty()) {
            item { Column {
                Spacer(Modifier.height(24.dp))
                SectionHeader("Escuchado recientemente") { openDetail("Escuchado recientemente", recentTracks) }
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val shownRecent = recentTracks.take(15)
                    itemsIndexed(shownRecent) { i, t ->
                        CoverCard(t, t.title, t.artist) { vm.play(shownRecent, i) }
                    }
                }
            }}
        } else if (albums.isNotEmpty()) {
            item { Column {
                Spacer(Modifier.height(24.dp))
                SectionHeader("Tu biblioteca")
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(albums.take(15)) { list ->
                        val f = list.first()
                        CoverCard(f, f.album, f.artist) { openDetail(f.album, list) }
                    }
                }
            }}
        }

        if (top.isNotEmpty()) {
            item { Column {
                Spacer(Modifier.height(28.dp))
                SectionHeader("Más escuchadas") { openDetail("Más escuchadas", top) }
                Spacer(Modifier.height(6.dp))
                TrackColumns(top, ui, vm, showRank = true) { vm.play(top, it) }
            }}
        }

        if (recentTracks.isNotEmpty()) {
            item { Column {
                Spacer(Modifier.height(24.dp))
                SectionHeader("Historial") { openDetail("Historial", recentTracks) }
                Spacer(Modifier.height(6.dp))
                val hist = recentTracks.take(9)
                TrackColumns(hist, ui, vm, showRank = false) { vm.play(hist, it) }
            }}
        }
    }
}

// ───────────────────────────── Buscar ─────────────────────────────

@Composable
fun SearchScreen(tracks: List<Track>, ui: PlayerUi, vm: PlayerViewModel) {
    var q by remember { mutableStateOf("") }
    val results = remember(tracks, q) {
        val s = q.trim().lowercase()
        if (s.isEmpty()) emptyList()
        else tracks.filter {
            it.title.lowercase().contains(s) || it.artist.lowercase().contains(s) ||
                    it.album.lowercase().contains(s)
        }.take(200)
    }

    Column(Modifier.fillMaxSize()) {
        ScreenTitle("Buscar", Modifier.padding(start = 20.dp, top = 14.dp, bottom = 12.dp))
        Row(
            Modifier.padding(horizontal = 20.dp).fillMaxWidth()
                .clip(RoundedCornerShape(12.dp)).background(Surface2)
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Search, null, tint = CocoaSoft, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                if (q.isEmpty()) Text("Canciones, artistas, álbumes", color = CocoaSoft, fontSize = 17.sp)
                BasicTextField(
                    value = q, onValueChange = { q = it }, singleLine = true,
                    textStyle = TextStyle(color = Cocoa, fontSize = 17.sp),
                    cursorBrush = SolidColor(PinkDeep),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (q.isNotEmpty()) {
                Icon(
                    Icons.Rounded.Close, "Borrar", tint = CocoaSoft,
                    modifier = Modifier.size(20.dp).tap { q = "" }
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        if (results.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(bottom = 120.dp), contentAlignment = Alignment.Center) {
                Text(
                    if (q.isBlank()) "Busca en tu música" else "Sin resultados para “${q.trim()}”",
                    color = CocoaSoft, fontSize = 16.sp
                )
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = BOTTOM_PAD.dp)) {
                itemsIndexed(results, key = { _, t -> t.id }) { i, t ->
                    TrackRow(t, ui.current?.id == t.id, vm) { vm.play(results, i) }
                }
            }
        }
    }
}

// ───────────────────────────── Biblioteca ─────────────────────────────

@Composable
fun LibraryScreen(
    tracks: List<Track>,
    ui: PlayerUi,
    vm: PlayerViewModel,
    openDetail: (String, List<Track>) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    var onlyFlac by remember { mutableStateOf(false) }
    val shown = remember(tracks, onlyFlac) { if (onlyFlac) tracks.filter { it.isFlac } else tracks }
    val albums = remember(shown) { shown.groupBy { it.albumId }.values.sortedBy { it.first().album.lowercase() } }
    val artists = remember(shown) { shown.groupBy { it.artist }.toSortedMap(String.CASE_INSENSITIVE_ORDER) }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp)) {
            ScreenTitle("Biblioteca")
            Text("${shown.size} canciones", color = CocoaSoft, fontSize = 14.sp)
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Pill("Canciones", tab == 0) { tab = 0 }
            Pill("Álbumes", tab == 1) { tab = 1 }
            Pill("Artistas", tab == 2) { tab = 2 }
            Spacer(Modifier.width(8.dp))
            Pill("Solo FLAC", onlyFlac) { onlyFlac = !onlyFlac }
        }
        Spacer(Modifier.height(8.dp))

        if (shown.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(bottom = 120.dp), contentAlignment = Alignment.Center) {
                Text("No encontré canciones por aquí", color = CocoaSoft)
            }
        } else when (tab) {
            0 -> LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = BOTTOM_PAD.dp)) {
                item { PlayShuffleButtons({ vm.play(shown, 0) }, { vm.playShuffled(shown) }) }
                itemsIndexed(shown, key = { _, t -> t.id }) { i, t ->
                    TrackRow(t, ui.current?.id == t.id, vm) { vm.play(shown, i) }
                }
            }

            1 -> LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = BOTTOM_PAD.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                items(albums) { list ->
                    val first = list.first()
                    Column(Modifier.tap { openDetail(first.album, list) }) {
                        Art(first, Modifier.fillMaxWidth().aspectRatio(1f), RoundedCornerShape(12.dp))
                        Spacer(Modifier.height(6.dp))
                        Text(first.album, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Cocoa)
                        Text(first.artist, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = CocoaSoft)
                    }
                }
            }

            else -> LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = BOTTOM_PAD.dp)) {
                items(artists.entries.toList()) { (name, list) ->
                    Row(
                        Modifier.fillMaxWidth().tap { openDetail(name, list) }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Art(list.first(), Modifier.size(60.dp), CircleShape)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(name, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Cocoa, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${list.size} canciones", fontSize = 14.sp, color = CocoaSoft)
                        }
                        Icon(Icons.Rounded.ChevronRight, null, tint = CocoaSoft)
                    }
                }
            }
        }
    }
}

// ───────────────────────────── Detalle (álbum / artista / listas) ─────────────────────────────

@Composable
fun DetailView(title: String, list: List<Track>, ui: PlayerUi, vm: PlayerViewModel, onBack: () -> Unit) {
    val isAlbum = list.isNotEmpty() && list.all { it.albumId == list.first().albumId }
    val ordered = remember(list, isAlbum) {
        if (isAlbum) list.sortedWith(compareBy<Track>({ it.trackNo }, { it.title.lowercase() })) else list
    }

    LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = BOTTOM_PAD.dp)) {
        item { Column {
            Box(
                Modifier.padding(top = 12.dp).size(40.dp).clip(CircleShape).background(Surface2).tap(onClick = onBack),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.ChevronLeft, "Volver", tint = PinkDeep, modifier = Modifier.size(28.dp)) }
            Spacer(Modifier.height(12.dp))
        }}
        item { Column {
            if (isAlbum) {
                val first = list.first()
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Art(first, Modifier.size(240.dp), RoundedCornerShape(14.dp), px = 1024)
                    Spacer(Modifier.height(16.dp))
                    Text(title, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Cocoa, textAlign = TextAlign.Center, letterSpacing = (-0.5).sp)
                    Text(first.artist, fontSize = 20.sp, color = PinkDeep, textAlign = TextAlign.Center)
                    Text(
                        "${list.size} canciones" + if (list.all { it.isFlac }) " · FLAC" else "",
                        fontSize = 13.sp, color = CocoaSoft, modifier = Modifier.padding(top = 4.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                }
            } else {
                Text(title, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = Cocoa, letterSpacing = (-1).sp)
                Text("${list.size} canciones", fontSize = 14.sp, color = CocoaSoft)
                Spacer(Modifier.height(8.dp))
            }
        }}
        item { Column { PlayShuffleButtons({ vm.play(ordered, 0) }, { vm.playShuffled(ordered) }) }}
        itemsIndexed(ordered, key = { _, t -> t.id }) { i, t ->
            TrackRow(t, ui.current?.id == t.id, vm) { vm.play(ordered, i) }
        }
    }
}
