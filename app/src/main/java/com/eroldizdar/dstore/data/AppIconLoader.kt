package com.eroldizdar.dstore.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.util.LruCache
import com.caverock.androidsvg.SVG
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object AppIconLoader {
    private const val ICONS_DIR = "icons"
    private const val TARGET_SIZE_PX = 160
    private const val USER_AGENT = "DStore-Android"
    private const val MAX_ICON_BYTES = 2 * 1024 * 1024

    // Ordered by best visual quality across Erol Dizdar's repositories
    private val candidatePaths = listOf(
        "docs/logo.png",
        "assets/icon.png",
        "app/src/main/res/drawable/ic_launcher.png",
        "android/app/src/main/res/drawable/app_logo.png",
        "docs/logo.svg",
        "assets/playstore_icon_512.png",
        "app/src/main/res/mipmap-xxxhdpi/ic_launcher.png",
        "android/app/src/main/res/mipmap-xxxhdpi/ic_launcher.png",
        "docs/icon.png",
        "docs/icon.svg",
        "logo.png",
        "logo.svg",
        "icon.png",
        "icon.svg"
    )

    private val memoryCache = LruCache<String, Bitmap>(48)
    private val missingCache = mutableSetOf<String>()

    fun clearMissingCache() {
        synchronized(missingCache) {
            missingCache.clear()
        }
    }

    suspend fun loadIcon(
        context: Context,
        owner: String = GitHubStoreClient.DEFAULT_OWNER,
        repoName: String,
        defaultBranch: String
    ): Bitmap? = withContext(Dispatchers.IO) {
        val cacheKey = "$owner/$repoName@$defaultBranch"
        memoryCache.get(cacheKey)?.let { return@withContext it }
        synchronized(missingCache) {
            if (missingCache.contains(cacheKey)) return@withContext null
        }

        val dir = File(context.cacheDir, ICONS_DIR).apply { if (!exists()) mkdirs() }
        val safeName = repoName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val diskFile = File(dir, "$safeName.bin")

        // 1. Try disk cache first (instant & offline-friendly)
        if (diskFile.exists() && diskFile.length() > 0L) {
            val cachedBytes = try {
                diskFile.readBytes()
            } catch (_: Exception) {
                null
            }
            if (cachedBytes != null) {
                decodeIconBytes(cachedBytes)?.let { bmp ->
                    memoryCache.put(cacheKey, bmp)
                    return@withContext bmp
                }
            }
        }

        // 2. Probe raw.githubusercontent.com (does not consume REST API rate limit)
        val branch = defaultBranch.ifBlank { "main" }
        for (path in candidatePaths) {
            val rawUrl = "https://raw.githubusercontent.com/$owner/$repoName/$branch/$path"
            val bytes = try {
                fetchBytes(rawUrl)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            } ?: continue

            val isSvg = path.endsWith(".svg", ignoreCase = true) || looksLikeSvg(bytes)
            val bitmap = decodeIconBytes(bytes, forceSvg = isSvg) ?: continue

            try {
                diskFile.writeBytes(bytes)
            } catch (_: Exception) {
                // Ignore disk cache write errors
            }
            memoryCache.put(cacheKey, bitmap)
            return@withContext bitmap
        }

        synchronized(missingCache) {
            missingCache.add(cacheKey)
        }
        null
    }

    private fun fetchBytes(url: String): ByteArray? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 6000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", USER_AGENT)
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
            val bytes = conn.inputStream.use { it.readBytes() }
            if (bytes.isEmpty() || bytes.size > MAX_ICON_BYTES) null else bytes
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun looksLikeSvg(bytes: ByteArray): Boolean {
        val head = String(bytes, 0, minOf(bytes.size, 256), Charsets.UTF_8).lowercase()
        return head.contains("<svg")
    }

    private fun decodeIconBytes(bytes: ByteArray, forceSvg: Boolean = false): Bitmap? {
        return try {
            if (forceSvg || looksLikeSvg(bytes)) {
                val svgText = String(bytes, Charsets.UTF_8)
                val svg = SVG.getFromString(svgText)
                val docW = svg.documentWidth
                val docH = svg.documentHeight
                if (docW <= 0f || docH <= 0f) {
                    svg.setDocumentWidth(TARGET_SIZE_PX.toFloat())
                    svg.setDocumentHeight(TARGET_SIZE_PX.toFloat())
                }
                val bmp = Bitmap.createBitmap(TARGET_SIZE_PX, TARGET_SIZE_PX, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                svg.renderToCanvas(
                    canvas,
                    android.graphics.RectF(0f, 0f, TARGET_SIZE_PX.toFloat(), TARGET_SIZE_PX.toFloat())
                )
                bmp
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                while (maxDim / sample > TARGET_SIZE_PX * 2) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            }
        } catch (_: Exception) {
            null
        }
    }
}
