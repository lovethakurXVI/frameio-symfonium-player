package com.lovenish.frameiodrive.ui

import android.app.Application
import android.content.ComponentName
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.lovenish.frameiodrive.auth.ImsCredentials
import com.lovenish.frameiodrive.model.AudioTrack
import com.lovenish.frameiodrive.repository.UnifiedLibraryRepository
import com.lovenish.frameiodrive.service.PlaybackLibraryService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PlaybackViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = UnifiedLibraryRepository(app)
    private var controller: MediaController? = null

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlaying.value = isPlaying
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val id = mediaItem?.mediaId ?: return
            _currentTrack.value = _queue.value.firstOrNull { it.id == id }
        }
    }

    val localTracks = repository.localTracks
    val frameIoNodes = repository.frameIoNodes
    val frameIoTracks = repository.frameIoTracks

    private val _queue = MutableStateFlow<List<AudioTrack>>(emptyList())
    val queue: StateFlow<List<AudioTrack>> = _queue.asStateFlow()

    private val _currentTrack = MutableStateFlow<AudioTrack?>(null)
    val currentTrack: StateFlow<AudioTrack?> = _currentTrack.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _credentials = MutableStateFlow(repository.tokenStore.load())
    val credentials: StateFlow<ImsCredentials> = _credentials.asStateFlow()

    init {
        connectController()
        refreshLocal()
    }

    private fun connectController() {
        val ctx = getApplication<Application>()
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackLibraryService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        future.addListener({
            val ctrl = runCatching { future.get() }.getOrNull() ?: return@addListener
            controller = ctrl
            ctrl.addListener(playerListener)
            _isPlaying.value = ctrl.isPlaying
            ctrl.currentMediaItem?.mediaId?.let { activeId ->
                _currentTrack.value = _queue.value.firstOrNull { it.id == activeId }
            }
        }, ContextCompat.getMainExecutor(ctx))
    }

    fun refreshLocal() {
        viewModelScope.launch { repository.refreshLocal() }
    }

    fun saveCredentials(clientId: String, accessToken: String, refreshToken: String) {
        val creds = ImsCredentials(clientId.trim(), accessToken.trim(), refreshToken.trim())
        repository.tokenStore.save(creds)
        _credentials.value = creds
    }

    fun browseFrameIo(accountId: String, folderId: String, folderName: String = "Frame.io Folder") {
        viewModelScope.launch {
            repository.browseFrameIoFolder(accountId.trim(), folderId.trim(), folderName)
        }
    }

    fun playQueue(tracks: List<AudioTrack>, startIndex: Int) {
        if (startIndex !in tracks.indices) return
        _queue.value = tracks
        val track = tracks[startIndex]
        _currentTrack.value = track
        controller?.apply {
            setMediaItems(tracks.map { it.toMediaItem() }, startIndex, 0L)
            prepare()
            play()
        }
    }

    fun togglePlayPause() {
        controller?.let { ctrl ->
            if (ctrl.isPlaying) {
                ctrl.pause()
            } else {
                ctrl.play()
            }
        }
    }

    override fun onCleared() {
        controller?.removeListener(playerListener)
        controller?.release()
        controller = null
        super.onCleared()
    }
}
