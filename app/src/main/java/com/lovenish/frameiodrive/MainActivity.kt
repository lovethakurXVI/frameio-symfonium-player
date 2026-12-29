package com.lovenish.frameiodrive

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.lovenish.frameiodrive.ui.MainScreen
import com.lovenish.frameiodrive.ui.PlaybackViewModel
import com.lovenish.frameiodrive.ui.theme.FrameAudioTheme

class MainActivity : ComponentActivity() {
    private val viewModel: PlaybackViewModel by viewModels()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshLocal()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val permissions = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.READ_MEDIA_AUDIO)
                add(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }.toTypedArray()
        permissionLauncher.launch(permissions)

        setContent {
            FrameAudioTheme {
                MainScreen(viewModel)
            }
        }
    }
}
