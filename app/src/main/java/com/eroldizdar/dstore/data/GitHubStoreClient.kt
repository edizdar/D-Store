package com.eroldizdar.dstore.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

internal data class RepoCandidate(
    val repoName: String,
    val displayName: String,
    val description: String,
    val htmlUrl: String,
    val defaultBranch: String = "main"
)

object GitHubStoreClient {
    const val DEFAULT_OWNER = "edizdar"
    const val SELF_UPDATE_REPO = "edizdar/D-Store"
    const val CATALOG_URL = "https://raw.githubusercontent.com/edizdar/D-Store/main/catalog.json"
    private const val USER_AGENT = "DStore-Android"
    private const val MAX_PARALLEL_REQUESTS = 6

    suspend fun fetchStoreApps(
        owner: String = DEFAULT_OWNER,
        isEnglish: Boolean,
        preferLiveApi: Boolean = false
    ): Result<List<StoreApp>> = withContext(Dispatchers.IO) {
        val cdnApps = if (owner.equals(DEFAULT_OWNER, ignoreCase = true)) {
            fetchCatalogFromCdn()
        } else {
            null
        }

        // 1. Default startup: Static CDN catalog.json (zero GitHub REST API rate limit, instant load)
        if (!preferLiveApi && !cdnApps.isNullOrEmpty()) {
            return@withContext Result.success(cdnApps)
        }

        // 2. Manual Refresh (or CDN unreachable): Try live GitHub REST API so brand-new releases appear immediately.
        //    If rate-limited (HTTP 403) or offline, fall back silently to CDN catalog.json.
        var listConn: HttpURLConnection? = null
        try {
            val reposUrl = "https://api.github.com/users/$owner/repos?per_page=100&sort=updated"
            listConn = openGetConnection(reposUrl, connectTimeoutMs = 8000, readTimeoutMs = 10000)
            val code = listConn.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                if (!cdnApps.isNullOrEmpty()) return@withContext Result.success(cdnApps)
                return@withContext Result.failure(IllegalStateException(httpErrorMessage(code, isEnglish)))
            }
            val body = listConn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val candidates = parseReposJson(body)

            val semaphore = Semaphore(MAX_PARALLEL_REQUESTS)
            val rateLimited = AtomicBoolean(false)
            val apps = coroutineScope {
                candidates.map { candidate ->
                    async(Dispatchers.IO) {
                        semaphore.withPermit {
                            if (rateLimited.get()) return@withPermit null
                            fetchLatestReleaseForCandidate(owner, candidate, rateLimited)
                        }
                    }
                }.awaitAll().filterNotNull()
            }.sortedWith(compareByDescending<StoreApp> { it.publishedAt }.thenBy { it.displayName.lowercase(Locale.ROOT) })

            if (rateLimited.get()) {
                if (!cdnApps.isNullOrEmpty()) return@withContext Result.success(cdnApps)
                return@withContext Result.failure(
                    IllegalStateException(httpErrorMessage(HttpURLConnection.HTTP_FORBIDDEN, isEnglish))
                )
            }
            Result.success(apps)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!cdnApps.isNullOrEmpty()) return@withContext Result.success(cdnApps)
            val msg = if (isEnglish) "Offline or GitHub unreachable." else "İnternet yok veya GitHub'a erişilemiyor."
            Result.failure(IllegalStateException(msg, e))
        } finally {
            listConn?.disconnect()
        }
    }

    private fun fetchCatalogFromCdn(): List<StoreApp>? {
        var conn: HttpURLConnection? = null
        return try {
            val cacheBustUrl = "$CATALOG_URL?t=${System.currentTimeMillis()}"
            conn = (URL(cacheBustUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 8000
                instanceFollowRedirects = true
                useCaches = false
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Cache-Control", "no-cache")
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            parseCatalogJson(body)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    internal fun parseCatalogJson(body: String): List<StoreApp> {
        val clean = body.removePrefix("\uFEFF").trim()
        val root = JSONObject(clean)
        val array = root.optJSONArray("apps") ?: return emptyList()
        val result = mutableListOf<StoreApp>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val repoName = obj.optString("repoName", "").trim()
            if (repoName.isBlank()) continue
            val assetsArray = obj.optJSONArray("apkAssets")
            val apkAssets = mutableListOf<ApkAsset>()
            if (assetsArray != null) {
                for (j in 0 until assetsArray.length()) {
                    val a = assetsArray.optJSONObject(j) ?: continue
                    val name = a.optString("name", "").trim()
                    val url = a.optString("url", "").trim()
                    val size = a.optLong("size", 0L).coerceAtLeast(0L)
                    if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("https://")) {
                        apkAssets.add(ApkAsset(name = name, downloadUrl = url, sizeBytes = size))
                    }
                }
            }
            val primaryObj = obj.optJSONObject("primaryApk")
            val primaryApk = if (primaryObj != null) {
                val pName = primaryObj.optString("name", "").trim()
                val pUrl = primaryObj.optString("url", "").trim()
                val pSize = primaryObj.optLong("size", 0L).coerceAtLeast(0L)
                if (pName.endsWith(".apk", ignoreCase = true) && pUrl.startsWith("https://")) {
                    ApkAsset(name = pName, downloadUrl = pUrl, sizeBytes = pSize)
                } else {
                    selectPrimaryApk(apkAssets)
                }
            } else {
                selectPrimaryApk(apkAssets)
            } ?: continue
            if (apkAssets.isEmpty()) apkAssets.add(primaryApk)

            result.add(
                StoreApp(
                    repoName = repoName,
                    displayName = obj.optString("displayName", repoName).trim(),
                    description = obj.optString("description", "").let { if (it == "null") "" else it.trim() },
                    versionTag = obj.optString("versionTag", "latest").let { if (it.isBlank() || it == "null") "latest" else it.trim() },
                    publishedAt = obj.optString("publishedAt", "").let { if (it == "null") "" else it.trim() },
                    releaseNotes = obj.optString("releaseNotes", "").let { if (it == "null") "" else it.trim() },
                    htmlUrl = obj.optString("htmlUrl", "https://github.com/$DEFAULT_OWNER/$repoName").trim(),
                    apkAssets = apkAssets,
                    primaryApk = primaryApk,
                    defaultBranch = obj.optString("defaultBranch", "main").let { if (it.isBlank() || it == "null") "main" else it.trim() }
                )
            )
        }
        return result.sortedWith(compareByDescending<StoreApp> { it.publishedAt }.thenBy { it.displayName.lowercase(Locale.ROOT) })
    }

    internal fun buildUpdateInfoFromCatalog(apps: List<StoreApp>, currentVersion: String): AppUpdateInfo? {
        val selfApp = apps.firstOrNull { it.repoName.equals("D-Store", ignoreCase = true) } ?: return null
        val remoteVersion = extractSemver(selfApp.versionTag).ifBlank { return null }
        val isNewer = compareVersions(remoteVersion, currentVersion) > 0
        return AppUpdateInfo(
            versionName = remoteVersion,
            releaseNotes = selfApp.releaseNotes,
            apkAsset = selfApp.primaryApk,
            htmlUrl = selfApp.htmlUrl,
            isUpdateAvailable = isNewer
        )
    }

    private fun fetchLatestReleaseForCandidate(
        owner: String,
        candidate: RepoCandidate,
        rateLimited: AtomicBoolean
    ): StoreApp? {
        var relConn: HttpURLConnection? = null
        return try {
            val relUrl = "https://api.github.com/repos/$owner/${candidate.repoName}/releases/latest"
            relConn = openGetConnection(relUrl, connectTimeoutMs = 6000, readTimeoutMs = 8000)
            val code = relConn.responseCode
            if (code == HttpURLConnection.HTTP_FORBIDDEN) {
                rateLimited.set(true)
                return null
            }
            if (code != HttpURLConnection.HTTP_OK) return null
            val relBody = relConn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            parseReleaseJson(relBody, candidate)
        } catch (_: Exception) {
            null
        } finally {
            relConn?.disconnect()
        }
    }

    suspend fun checkSelfUpdate(
        currentVersion: String,
        isEnglish: Boolean,
        repo: String = SELF_UPDATE_REPO
    ): Result<AppUpdateInfo> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val apiUrl = "https://api.github.com/repos/$repo/releases/latest"
            conn = openGetConnection(apiUrl, connectTimeoutMs = 8000, readTimeoutMs = 8000)
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                return@withContext Result.success(
                    AppUpdateInfo(
                        versionName = currentVersion,
                        releaseNotes = "",
                        apkAsset = null,
                        htmlUrl = "https://github.com/$repo/releases",
                        isUpdateAvailable = false
                    )
                )
            }
            if (code != HttpURLConnection.HTTP_OK) {
                return@withContext Result.failure(IllegalStateException(httpErrorMessage(code, isEnglish)))
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            val rawTag = json.optString("tag_name", "")
            val rawName = json.optString("name", "")
            val extracted = extractSemver(rawTag).ifBlank { extractSemver(rawName) }
            val remoteVersion = extracted.ifBlank { currentVersion }
            val notes = json.optString("body", "").let { if (it == "null") "" else it }.trim()
            val htmlUrl = json.optString("html_url", "https://github.com/$repo/releases")
            val apkAssets = extractApkAssets(json.optJSONArray("assets"))
            val primaryApk = selectPrimaryApk(apkAssets)
            val isNewer = compareVersions(remoteVersion, currentVersion) > 0

            Result.success(
                AppUpdateInfo(
                    versionName = remoteVersion,
                    releaseNotes = notes,
                    apkAsset = primaryApk,
                    htmlUrl = htmlUrl,
                    isUpdateAvailable = isNewer
                )
            )
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = if (isEnglish) "Offline or update server unreachable." else "İnternet yok veya güncelleme sunucusuna erişilemiyor."
            Result.failure(IllegalStateException(msg, e))
        } finally {
            conn?.disconnect()
        }
    }

    private fun openGetConnection(url: String, connectTimeoutMs: Int, readTimeoutMs: Int): HttpURLConnection {
        return (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", USER_AGENT)
        }
    }

    private fun httpErrorMessage(code: Int, isEnglish: Boolean): String {
        return when (code) {
            HttpURLConnection.HTTP_FORBIDDEN ->
                if (isEnglish) "GitHub API rate limit reached. Try again later."
                else "GitHub API istek sınırına ulaşıldı. Daha sonra tekrar deneyin."
            else ->
                if (isEnglish) "GitHub error (HTTP $code)." else "GitHub hatası (HTTP $code)."
        }
    }

    internal fun parseReposJson(body: String): List<RepoCandidate> {
        val array = JSONArray(body)
        val candidates = mutableListOf<RepoCandidate>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            if (obj.optBoolean("fork", false) || obj.optBoolean("archived", false)) continue
            val repoName = obj.optString("name", "").trim()
            if (repoName.isBlank()) continue
            val rawDesc = obj.optString("description", "")
            val description = if (rawDesc == "null") "" else rawDesc.trim()
            val htmlUrl = obj.optString("html_url", "https://github.com/$DEFAULT_OWNER/$repoName")
            val defaultBranch = obj.optString("default_branch", "main").let {
                if (it.isBlank() || it == "null") "main" else it
            }
            val displayName = repoName.replace("-", " ").replace("_", " ").trim()
            candidates.add(RepoCandidate(repoName, displayName, description, htmlUrl, defaultBranch))
        }
        return candidates
    }

    internal fun parseReleaseJson(body: String, candidate: RepoCandidate): StoreApp? {
        val json = JSONObject(body)
        val apkAssets = extractApkAssets(json.optJSONArray("assets"))
        val primaryApk = selectPrimaryApk(apkAssets) ?: return null
        val tag = json.optString("tag_name", "latest").let { if (it.isBlank() || it == "null") "latest" else it }
        val publishedAt = json.optString("published_at", "").let { if (it == "null") "" else it }
        val notes = json.optString("body", "").let { if (it == "null") "" else it }.trim()
        val releaseUrl = json.optString("html_url", "").let {
            if (it.isBlank() || it == "null") candidate.htmlUrl else it
        }
        return StoreApp(
            repoName = candidate.repoName,
            displayName = candidate.displayName,
            description = candidate.description,
            versionTag = tag,
            publishedAt = publishedAt,
            releaseNotes = notes,
            htmlUrl = releaseUrl,
            apkAssets = apkAssets,
            primaryApk = primaryApk,
            defaultBranch = candidate.defaultBranch
        )
    }

    internal fun extractApkAssets(assets: JSONArray?): List<ApkAsset> {
        if (assets == null) return emptyList()
        val list = mutableListOf<ApkAsset>()
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "").trim()
            val url = asset.optString("browser_download_url", "").trim()
            val size = asset.optLong("size", 0L).coerceAtLeast(0L)
            if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("https://")) {
                list.add(ApkAsset(name = name, downloadUrl = url, sizeBytes = size))
            }
        }
        return list
    }

    internal fun selectPrimaryApk(assets: List<ApkAsset>): ApkAsset? {
        if (assets.isEmpty()) return null
        val nonDebug = assets.filterNot { it.name.contains("debug", ignoreCase = true) }
        return nonDebug.firstOrNull() ?: assets.first()
    }

    internal fun extractSemver(raw: String): String {
        val match = Regex("""(\d+\.\d+(?:\.\d+)?)""").find(raw)
        return match?.groupValues?.getOrNull(1) ?: ""
    }

    internal fun compareVersions(remote: String, local: String): Int {
        val rParts = remote.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val lParts = local.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return 0
    }

    internal fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    internal fun formatIsoDate(iso: String): String {
        if (iso.length < 10) return ""
        val datePart = iso.substring(0, 10)
        val parts = datePart.split("-")
        return if (parts.size == 3 && parts.all { p -> p.all(Char::isDigit) }) {
            "${parts[2]}.${parts[1]}.${parts[0]}"
        } else {
            ""
        }
    }

    internal fun localizeBilingualDescription(raw: String, isEnglish: Boolean): String {
        val text = raw.trim()
        if (text.isEmpty()) return ""
        val separators = listOf(" | ", " / ")
        for (sep in separators) {
            if (text.contains(sep)) {
                val parts = text.split(sep, limit = 2).map { it.trim() }
                if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                    val firstIsTr = looksTurkish(parts[0])
                    val secondIsTr = looksTurkish(parts[1])
                    if (firstIsTr != secondIsTr) {
                        return if (isEnglish) {
                            if (firstIsTr) parts[1] else parts[0]
                        } else {
                            if (firstIsTr) parts[0] else parts[1]
                        }
                    }
                }
            }
        }
        return text
    }

    internal fun localizeReleaseNotes(raw: String, isEnglish: Boolean): String {
        val text = raw.trim()
        if (text.isEmpty()) return ""
        val trRegex = Regex("""(?im)^##\s*(türkçe|turkce|\btr\b).*$""")
        val enRegex = Regex("""(?im)^##\s*(english|\ben\b).*$""")
        val trMatch = trRegex.find(text)
        val enMatch = enRegex.find(text)
        if (trMatch != null && enMatch != null) {
            return if (isEnglish) {
                if (enMatch.range.first < trMatch.range.first) {
                    text.substring(enMatch.range.last + 1, trMatch.range.first).trim()
                } else {
                    text.substring(enMatch.range.last + 1).trim()
                }
            } else {
                if (trMatch.range.first < enMatch.range.first) {
                    text.substring(trMatch.range.last + 1, enMatch.range.first).trim()
                } else {
                    text.substring(trMatch.range.last + 1).trim()
                }
            }.ifBlank { text }
        }
        return text
    }

    private fun looksTurkish(text: String): Boolean {
        val lower = text.lowercase(Locale.forLanguageTag("tr"))
        if (lower.any { it in "çğıöşü" }) return true
        val trWords = Regex("""\b(ve|ile|icin|için|uygulama|uygulamasi|uygulamasinin|araci|baslatici|tarayici|dosya|yoneticisi|hizli|acik|kaynak|guncellenmis|iyilestirilmis|reklamsiz)\b""")
        return trWords.containsMatchIn(lower)
    }
}
