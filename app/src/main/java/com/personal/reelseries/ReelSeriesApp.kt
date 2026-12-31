package com.personal.reelseries

import android.app.Application
import android.webkit.WebSettings
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.personal.reelseries.instagram.IgSessionManager
import okhttp3.OkHttpClient

/**
 * Configures a shared Coil ImageLoader that sends standard Chrome User-Agent and
 * Instagram Referer headers so cdninstagram.com thumbnails load reliably.
 */
class ReelSeriesApp : Application(), ImageLoaderFactory {

    override fun newImageLoader(): ImageLoader {
        val rawUa = runCatching { WebSettings.getDefaultUserAgent(this) }
            .getOrDefault("Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36")
        val chromeUa = IgSessionManager.buildUserAgent(rawUa, desktop = false)

        val okHttp = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", chromeUa)
                    .header("Referer", "https://www.instagram.com/")
                    .build()
                chain.proceed(req)
            }
            .build()

        return ImageLoader.Builder(this)
            .okHttpClient(okHttp)
            .crossfade(180)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("reel_thumbs"))
                    .maxSizeBytes(32L * 1024 * 1024)
                    .build()
            }
            .build()
    }
}
