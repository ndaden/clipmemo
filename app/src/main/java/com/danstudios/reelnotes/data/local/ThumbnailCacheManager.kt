package com.danstudios.reelnotes.data.local

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Downloads and caches Reel thumbnails locally on device storage so that
 * expiring Instagram CDN signatures never break note cards offline or days later.
 */
object ThumbnailCacheManager {
    private const val TAG = "ThumbnailCache"
    private const val DIR_NAME = "thumbnails"
    private const val MAX_THUMB_BYTES = 2 * 1024 * 1024 // 2 MB cap

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun cacheThumbnailIfPossible(
        context: Context?,
        shortcode: String,
        remoteUrl: String?
    ): String? = withContext(Dispatchers.IO) {
        if (remoteUrl.isNullOrBlank()) return@withContext null
        if (remoteUrl.startsWith("file://")) return@withContext remoteUrl
        if (context == null || shortcode.isBlank()) return@withContext remoteUrl

        try {
            val safeName = shortcode.replace(Regex("""[^A-Za-z0-9_-]"""), "_")
            val dir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
            val targetFile = File(dir, "$safeName.jpg")

            val req = Request.Builder()
                .url(remoteUrl.trim())
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36")
                .header("Referer", "https://www.instagram.com/")
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext remoteUrl
                val bytes = resp.body?.bytes() ?: return@withContext remoteUrl
                if (bytes.isEmpty() || bytes.size > MAX_THUMB_BYTES) return@withContext remoteUrl
                targetFile.writeBytes(bytes)
                return@withContext "file://${targetFile.absolutePath}"
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to cache thumbnail locally, keeping remote URL: ${e.message}")
            return@withContext remoteUrl
        }
    }
}
