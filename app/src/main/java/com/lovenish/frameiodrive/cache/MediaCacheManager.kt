package com.lovenish.frameiodrive.cache

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import com.lovenish.frameiodrive.auth.ImsTokenStore
import java.io.File

object MediaCacheManager {
    @Volatile
    private var cache: SimpleCache? = null

    @OptIn(UnstableApi::class)
    fun getCache(context: Context, maxBytes: Long = 1024L * 1024L * 1024L): SimpleCache {
        return cache ?: synchronized(this) {
            cache ?: run {
                val appContext = context.applicationContext
                val cacheDir = File(appContext.cacheDir, "media3_audio_cache")
                val evictor = LeastRecentlyUsedCacheEvictor(maxBytes)
                val dbProvider = StandaloneDatabaseProvider(appContext)
                SimpleCache(cacheDir, evictor, dbProvider).also { cache = it }
            }
        }
    }

    @OptIn(UnstableApi::class)
    fun buildCacheDataSourceFactory(
        context: Context,
        tokenStore: ImsTokenStore
    ): CacheDataSource.Factory {
        val upstream = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)

        val currentToken = tokenStore.load().accessToken
        if (currentToken.isNotBlank()) {
            upstream.setDefaultRequestProperties(mapOf("Authorization" to "Bearer $currentToken"))
        }

        return CacheDataSource.Factory()
            .setCache(getCache(context))
            .setUpstreamDataSourceFactory(upstream)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    @OptIn(UnstableApi::class)
    fun releaseCache() {
        synchronized(this) {
            runCatching { cache?.release() }
            cache = null
        }
    }
}
