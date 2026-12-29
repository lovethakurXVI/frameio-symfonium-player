package com.lovenish.frameiodrive.data

import com.lovenish.frameiodrive.auth.ImsTokenStore
import com.lovenish.frameiodrive.model.AudioTrack
import com.lovenish.frameiodrive.model.TrackSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class FrameIoNode(
    val id: String,
    val name: String,
    val isFolder: Boolean,
    val mediaUrl: String? = null,
    val durationSec: Double = 0.0
)

class FrameIoApiClient(private val tokenStore: ImsTokenStore) {

    suspend fun listChildren(
        accountId: String,
        folderId: String
    ): List<FrameIoNode> = withContext(Dispatchers.IO) {
        val token = tokenStore.getValidAccessToken() ?: return@withContext emptyList()
        val endpoint = "https://api.frame.io/v4/accounts/$accountId/folders/$folderId/children"
        val jsonText = authorizedGet(endpoint, token) ?: return@withContext emptyList()
        val root = JSONObject(jsonText)
        val data = root.optJSONArray("data") ?: return@withContext emptyList()

        buildList {
            for (i in 0 until data.length()) {
                val item = data.optJSONObject(i) ?: continue
                val id = item.optString("id")
                val name = item.optString("name", "Untitled")
                val type = item.optString("type")
                val mediaUrl = item.optJSONObject("media_links")
                    ?.optJSONObject("original")
                    ?.optString("url")
                    ?.takeIf { it.isNotBlank() }

                val isAudioFile = name.endsWith(".mp3", true) ||
                    name.endsWith(".wav", true) ||
                    name.endsWith(".m4a", true) ||
                    name.endsWith(".aac", true) ||
                    name.endsWith(".flac", true)

                if (type == "folder") {
                    add(FrameIoNode(id = id, name = name, isFolder = true))
                } else if (mediaUrl != null && isAudioFile) {
                    add(
                        FrameIoNode(
                            id = id,
                            name = name,
                            isFolder = false,
                            mediaUrl = mediaUrl,
                            durationSec = item.optDouble("duration", 0.0)
                        )
                    )
                }
            }
        }
    }

    fun toAudioTrack(node: FrameIoNode, folderName: String): AudioTrack? {
        val url = node.mediaUrl ?: return null
        return AudioTrack(
            id = "frameio_${node.id}",
            title = node.name.substringBeforeLast('.'),
            artist = "Frame.io",
            folderName = folderName,
            uri = url,
            source = TrackSource.FRAME_IO,
            durationMs = (node.durationSec * 1000.0).toLong()
        )
    }

    private suspend fun authorizedGet(urlString: String, token: String): String? =
    withContext(Dispatchers.IO) {
        fun open(bearer: String): HttpURLConnection =
            (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Authorization", "Bearer $bearer")
                setRequestProperty("Accept", "application/json")
            }

        var conn = open(token)
        try {
            if (conn.responseCode == HttpURLConnection.HTTP_UNAUTHORIZED) {
                conn.disconnect()
                val refreshed = tokenStore.getValidAccessToken(forceRefresh = true) ?: return@withContext null
                conn = open(refreshed)
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }
            if (code in 200..299) body else null
        } finally {
            conn.disconnect()
        }
    }
}
