package com.lovenish.frameiodrive.model

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata

enum class TrackSource {
    FRAME_IO,
    LOCAL
}

data class AudioTrack(
    val id: String,
    val title: String,
    val artist: String,
    val folderName: String,
    val uri: String,
    val source: TrackSource,
    val artworkUri: String? = null,
    val durationMs: Long = 0L,
    val isPinnedOffline: Boolean = false
) {
    fun toMediaItem(): MediaItem = MediaItem.Builder()
        .setMediaId(id)
        .setUri(Uri.parse(uri))
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(folderName)
                .setArtworkUri(artworkUri?.let(Uri::parse))
                .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                .setIsPlayable(true)
                .build()
        )
        .build()
}
