package com.mochi.music

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

data class PlayerUi(
    val current: Track? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val sampleRateHz: Int = 0
)

class PlayerViewModel(private val app: Application) : AndroidViewModel(app) {

    private val _tracks = MutableStateFlow<List<Track>>(emptyList())
    val tracks: StateFlow<List<Track>> = _tracks.asStateFlow()

    private val _ui = MutableStateFlow(PlayerUi())
    val ui: StateFlow<PlayerUi> = _ui.asStateFlow()

    private var controller: MediaController? = null
    private var byId: Map<Long, Track> = emptyMap()
    private var lastTrackId: Long? = null

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = refresh()
    }

    init {
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener({
            try {
                controller = future.get().also { it.addListener(listener) }
                refresh()
            } catch (_: Exception) {
            }
        }, ContextCompat.getMainExecutor(app))

        viewModelScope.launch {
            while (true) {
                delay(400)
                if (controller?.isPlaying == true) refresh()
            }
        }
    }

    fun loadTracks() {
        viewModelScope.launch(Dispatchers.IO) {
            val list = MusicRepository.load(app)
            byId = list.associateBy { it.id }
            _tracks.value = list
            withContext(Dispatchers.Main) { refresh() }
        }
    }

    private fun Track.toMediaItem(): MediaItem = MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri(Uri.parse("content://media/external/audio/albumart/$albumId"))
                .build()
        )
        .build()

    fun play(list: List<Track>, index: Int) {
        val c = controller ?: return
        c.shuffleModeEnabled = false
        c.setMediaItems(list.map { it.toMediaItem() }, index, 0L)
        c.prepare()
        c.play()
    }

    fun playShuffled(list: List<Track>) {
        val c = controller ?: return
        if (list.isEmpty()) return
        c.setMediaItems(list.map { it.toMediaItem() }, Random.nextInt(list.size), 0L)
        c.shuffleModeEnabled = true
        c.prepare()
        c.play()
    }

    /** Añade la canción justo después de la que suena. */
    fun playNext(t: Track) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) play(listOf(t), 0)
        else c.addMediaItem(c.currentMediaItemIndex + 1, t.toMediaItem())
    }

    /** Añade la canción al final de la cola. */
    fun enqueue(t: Track) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) play(listOf(t), 0) else c.addMediaItem(t.toMediaItem())
    }

    fun pause() { controller?.pause() }

    fun togglePlay() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }

    fun next() { controller?.seekToNextMediaItem() }

    fun previous() {
        val c = controller ?: return
        if (c.currentPosition > 3000) c.seekTo(0) else c.seekToPreviousMediaItem()
    }

    fun seek(ms: Long) { controller?.seekTo(ms) }

    fun toggleShuffle() {
        val c = controller ?: return
        c.shuffleModeEnabled = !c.shuffleModeEnabled
    }

    fun cycleRepeat() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    private fun refresh() {
        val c = controller ?: return
        val id = c.currentMediaItem?.mediaId?.toLongOrNull()
        val cur = id?.let { byId[it] }
        if (cur != null && cur.id != lastTrackId) {
            lastTrackId = cur.id
            HistoryStore.record(cur.id)
            ModuleRegistry.dispatchTrackChanged(app, cur)
        }
        val rate = runCatching {
            c.currentTracks.groups
                .firstOrNull { it.type == C.TRACK_TYPE_AUDIO && it.length > 0 }
                ?.getTrackFormat(0)?.sampleRate ?: 0
        }.getOrDefault(0).coerceAtLeast(0)
        _ui.value = PlayerUi(
            current = cur,
            isPlaying = c.isPlaying,
            positionMs = c.currentPosition.coerceAtLeast(0L),
            durationMs = c.duration.takeIf { it != C.TIME_UNSET } ?: 0L,
            shuffle = c.shuffleModeEnabled,
            repeatMode = c.repeatMode,
            sampleRateHz = rate
        )
    }

    override fun onCleared() {
        controller?.removeListener(listener)
        controller?.release()
        super.onCleared()
    }
}
