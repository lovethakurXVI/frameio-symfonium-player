package com.lovenish.frameiodrive.auth

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class ImsCredentials(
    val clientId: String,
    val accessToken: String,
    val refreshToken: String = "",
    val expiresAtEpochMs: Long = 0L
)

class ImsTokenStore(context: Context) {
    private val prefs = context.getSharedPreferences("ims_auth_store", Context.MODE_PRIVATE)

    fun save(credentials: ImsCredentials) {
        prefs.edit()
            .putString("client_id", credentials.clientId)
            .putString("access_token", credentials.accessToken)
            .putString("refresh_token", credentials.refreshToken)
            .putLong("expires_at", credentials.expiresAtEpochMs)
            .apply()
    }

    fun load(): ImsCredentials = ImsCredentials(
        clientId = prefs.getString("client_id", "").orEmpty(),
        accessToken = prefs.getString("access_token", "").orEmpty(),
        refreshToken = prefs.getString("refresh_token", "").orEmpty(),
        expiresAtEpochMs = prefs.getLong("expires_at", 0L)
    )

    fun clear() {
        prefs.edit().clear().apply()
    }

    suspend fun getValidAccessToken(forceRefresh: Boolean = false): String? =
        withContext(Dispatchers.IO) {
            val current = load()
            val now = System.currentTimeMillis()
            val needsRefresh = forceRefresh ||
                (current.expiresAtEpochMs > 0L && now >= current.expiresAtEpochMs - 60_000L)

            if (!needsRefresh && current.accessToken.isNotBlank()) {
                return@withContext current.accessToken
            }
            if (current.clientId.isBlank() || current.refreshToken.isBlank()) {
                return@withContext current.accessToken.takeIf { it.isNotBlank() }
            }

            runCatching {
                val form = listOf(
                    "grant_type" to "refresh_token",
                    "client_id" to current.clientId,
                    "refresh_token" to current.refreshToken
                ).joinToString("&") { (k, v) ->
                    "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
                }

                val conn = (URL("https://ims-na1.adobelogin.com/ims/token/v3").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                }
                OutputStreamWriter(conn.outputStream).use { it.write(form) }

                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val newAccess = json.optString("access_token", current.accessToken)
                val newRefresh = json.optString("refresh_token", current.refreshToken)
                val expiresInSec = json.optLong("expires_in", 3600L)
                val updated = current.copy(
                    accessToken = newAccess,
                    refreshToken = newRefresh,
                    expiresAtEpochMs = System.currentTimeMillis() + expiresInSec * 1000L
                )
                save(updated)
                newAccess
            }.getOrNull()
        }
}
