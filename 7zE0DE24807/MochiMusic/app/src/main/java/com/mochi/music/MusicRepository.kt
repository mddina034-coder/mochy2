package com.mochi.music

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore

data class Track(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val isFlac: Boolean,
    val uri: Uri,
    val trackNo: Int = 0
)

object MusicRepository {
    fun load(ctx: Context): List<Track> {
        val result = mutableListOf<Track>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.TRACK
        )
        val selection = "(${MediaStore.Audio.Media.IS_MUSIC} != 0 OR " +
                "${MediaStore.Audio.Media.MIME_TYPE} = 'audio/flac') AND " +
                "${MediaStore.Audio.Media.DURATION} > 0"
        val order = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        ctx.contentResolver.query(collection, projection, selection, null, order)?.use { c ->
            val iId = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val iTitle = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val iArtist = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val iAlbum = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val iAlbumId = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val iDur = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val iMime = c.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val iName = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val iTrack = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            while (c.moveToNext()) {
                val id = c.getLong(iId)
                val artist = c.getString(iArtist)?.takeIf { it.isNotBlank() && it != "<unknown>" }
                    ?: "Artista desconocido"
                val album = c.getString(iAlbum)?.takeIf { it.isNotBlank() } ?: "Álbum desconocido"
                val mime = c.getString(iMime) ?: ""
                val name = c.getString(iName) ?: ""
                result += Track(
                    id = id,
                    title = c.getString(iTitle) ?: name,
                    artist = artist,
                    album = album,
                    albumId = c.getLong(iAlbumId),
                    durationMs = c.getLong(iDur),
                    isFlac = mime.contains("flac", true) || name.endsWith(".flac", true),
                    uri = ContentUris.withAppendedId(collection, id),
                    trackNo = c.getInt(iTrack) % 1000
                )
            }
        }
        return result
    }
}
