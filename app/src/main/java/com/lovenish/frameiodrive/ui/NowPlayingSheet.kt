package com.lovenish.frameiodrive.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lovenish.frameiodrive.model.AudioTrack

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingSheet(
    track: AudioTrack,
    isPlaying: Boolean,
    onTogglePlayPause: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(track.title, style = MaterialTheme.typography.headlineSmall)
            Text(track.artist, style = MaterialTheme.typography.bodyMedium)
            Text("${track.source.name} · ${track.folderName}", style = MaterialTheme.typography.labelMedium)
            Button(onClick = onTogglePlayPause) {
                Text(if (isPlaying) "Pause" else "Resume")
            }
        }
    }
}
