package com.lovenish.frameiodrive.repository

import android.content.Context
import com.lovenish.frameiodrive.auth.ImsTokenStore
import com.lovenish.frameiodrive.data.FrameIoApiClient
import com.lovenish.frameiodrive.data.FrameIoNode
import com.lovenish.frameiodrive.data.LocalMediaScanner
import com.lovenish.frameiodrive.model.AudioTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class UnifiedLibraryRepository(
    context: Context,
    val tokenStore: ImsTokenStore = ImsTokenStore(context)
) {
    private val frameIoClient = FrameIoApiClient(tokenStore)
    private val localScanner = LocalMediaScanner(context)

    private val _localTracks = MutableStateFlow<List<AudioTrack>>(emptyList())
    val localTracks: StateFlow<List<AudioTrack>> = _localTracks.asStateFlow()

    private val _frameIoNodes = MutableStateFlow<List<FrameIoNode>>(emptyList())
    val frameIoNodes: StateFlow<List<FrameIoNode>> = _frameIoNodes.asStateFlow()

    private val _frameIoTracks = MutableStateFlow<List<AudioTrack>>(emptyList())
    val frameIoTracks: StateFlow<List<AudioTrack>> = _frameIoTracks.asStateFlow()

    suspend fun refreshLocal() {
        _localTracks.value = localScanner.scanAudioTracks()
    }

    suspend fun browseFrameIoFolder(accountId: String, folderId: String, folderName: String) {
        val nodes = frameIoClient.listChildren(accountId, folderId)
        _frameIoNodes.value = nodes
        _frameIoTracks.value = nodes.filter { !it.isFolder }
            .mapNotNull { frameIoClient.toAudioTrack(it, folderName) }
    }
}
