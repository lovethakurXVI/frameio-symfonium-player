package com.lovenish.frameiodrive.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lovenish.frameiodrive.model.AudioTrack

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(vm: PlaybackViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showNowPlayingSheet by remember { mutableStateOf(false) }

    val localTracks by vm.localTracks.collectAsState()
    val frameIoNodes by vm.frameIoNodes.collectAsState()
    val frameIoTracks by vm.frameIoTracks.collectAsState()
    val queue by vm.queue.collectAsState()
    val currentTrack by vm.currentTrack.collectAsState()
    val isPlaying by vm.isPlaying.collectAsState()
    val creds by vm.credentials.collectAsState()

    var accountId by remember { mutableStateOf("") }
    var folderId by remember { mutableStateOf("") }
    var clientId by remember(creds.clientId) { mutableStateOf(creds.clientId) }
    var accessToken by remember(creds.accessToken) { mutableStateOf(creds.accessToken) }
    var refreshToken by remember(creds.refreshToken) { mutableStateOf(creds.refreshToken) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("FrameAudio") },
                actions = {
                    TextButton(onClick = { vm.refreshLocal() }) { Text("Rescan") }
                }
            )
        },
        bottomBar = {
            Column {
                currentTrack?.let { track ->
                    Surface(
                        tonalElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showNowPlayingSheet = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                                Text("${track.artist} · ${track.source.name}", style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { vm.togglePlayPause() }) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Play or pause"
                                )
                            }
                        }
                    }
                }
                NavigationBar {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.LibraryMusic, null) },
                        label = { Text("Local") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.Cloud, null) },
                        label = { Text("Frame.io") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.QueueMusic, null) },
                        label = { Text("Queue") }
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (selectedTab) {
                0 -> TrackList(
                    tracks = localTracks,
                    onPlay = { index -> vm.playQueue(localTracks, index) }
                )
                1 -> Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(clientId, { clientId = it }, label = { Text("IMS Client ID") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(accessToken, { accessToken = it }, label = { Text("IMS Access Token") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(refreshToken, { refreshToken = it }, label = { Text("IMS Refresh Token") }, modifier = Modifier.fillMaxWidth())
                    Button(onClick = { vm.saveCredentials(clientId, accessToken, refreshToken) }) {
                        Text("Save IMS Auth")
                    }
                    HorizontalDivider()
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(accountId, { accountId = it }, label = { Text("Account ID") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(folderId, { folderId = it }, label = { Text("Folder ID") }, modifier = Modifier.weight(1f))
                    }
                    Button(onClick = { vm.browseFrameIo(accountId, folderId) }) {
                        Text("Load Frame.io Folder")
                    }
                    LazyColumn {
                        items(frameIoNodes.filter { it.isFolder }) { folder ->
                            ListItem(
                                headlineContent = { Text(folder.name) },
                                leadingContent = { Icon(Icons.Default.Folder, null) },
                                modifier = Modifier.clickable {
                                    folderId = folder.id
                                    vm.browseFrameIo(accountId, folder.id, folder.name)
                                }
                            )
                        }
                        itemsIndexed(frameIoTracks) { index, track ->
                            TrackRow(track = track, onClick = { vm.playQueue(frameIoTracks, index) })
                        }
                    }
                }
                else -> TrackList(
                    tracks = queue,
                    onPlay = { index -> vm.playQueue(queue, index) }
                )
            }
        }
    }

    if (showNowPlayingSheet && currentTrack != null) {
        NowPlayingSheet(
            track = currentTrack!!,
            isPlaying = isPlaying,
            onTogglePlayPause = { vm.togglePlayPause() },
            onDismiss = { showNowPlayingSheet = false }
        )
    }
}

@Composable
private fun TrackList(tracks: List<AudioTrack>, onPlay: (Int) -> Unit) {
    LazyColumn {
        itemsIndexed(tracks) { index, track ->
            TrackRow(track = track, onClick = { onPlay(index) })
        }
    }
}

@Composable
private fun TrackRow(track: AudioTrack, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(track.title, maxLines = 1) },
        supportingContent = { Text("${track.artist} · ${track.folderName}", maxLines = 1) },
        trailingContent = { Text(track.source.name, style = MaterialTheme.typography.labelSmall) },
        modifier = Modifier.clickable(onClick = onClick)
    )
}
