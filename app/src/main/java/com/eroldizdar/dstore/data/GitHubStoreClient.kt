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

data class CatalogFetchResult(
    val apps: List<StoreApp>,
    val eventsEtag: String?,
    val eventsOverlay: List<StoreApp>,
    val rateLimitedFallback: Boolean = false
)

object GitHubStoreClient {
    const val DEFAULT_OWNER = "edizdar"
    const val SELF_UPDATE_REPO = "edizdar/D-Store"
    const val CATALOG_URL = "https://raw.githubusercontent.com/edizdar/D-Store/main/catalog.json"
    private const val USER_AGENT = "DStore-Android"
    private const val MAX_PARALLEL_REQUESTS = 6
    private const val MAX_NEW_REPO_METADATA_LOOKUPS = 3
    private val APK_VERSION_REGEX = Regex("""(?i)(?:^|[^0-9])v?(\d+(?:\.\d+)+)""")

    suspend fun fetchStoreApps(
        owner: String = DEFAULT_OWNER,
        isEnglish: Boolean,
        cachedEtag: String? = null,
        cachedEventOverlay: List<StoreApp> = emptyList()
    ): Result<CatalogFetchResult> = withContext(Dispatchers.IO) {
        val cdnApps = if (owner.equals(DEFAULT_OWNER, ignoreCase = true)) {
            fetchCatalogFromCdn()
        } else {
            null
        }

        // 1. Primary path: CDN catalog.json (0 API quota) + conditional ETag events/public overlay (0 quota on 304, 1 call on 200).
        if (owner.equals(DEFAULT_OWNER, ignoreCase = true) && !cdnApps.isNullOrEmpty()) {
            val delta = fetchReleaseEventsDelta(owner, cachedEtag, cachedEventOverlay)
            val enrichedOverlay = if (delta.shouldEnrich) {
                enrichNewEventApps(owner, cdnApps, delta.overlay)
            } else {
                delta.overlay
            }
            val merged = mergeCatalogWithEvents(cdnApps, enrichedOverlay)
            return@withContext Result.success(
                CatalogFetchResult(
                    apps = merged,
                    eventsEtag = delta.etag,
                    eventsOverlay = enrichedOverlay,
                    rateLimitedFallback = delta.rateLimited
                )
            )
        }

        // 2. Fallback only if catalog.json is unreachable (or non-default owner).
        var listConn: HttpURLConnection? = null
        try {
            val reposUrl = "https://api.github.com/users/$owner/repos?per_page=100&sort=updated"
            listConn = openGetConnection(reposUrl, connectTimeoutMs = 8000, readTimeoutMs = 10000)
            val code = listConn.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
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
                            fetchLatestApkReleaseForCandidate(owner, candidate, rateLimited)
                        }
                    }
                }.awaitAll().filterNotNull()
            }.sortedWith(compareByDescending<StoreApp> { it.publishedAt }.thenBy { it.displayName.lowercase(Locale.ROOT) })

            if (rateLimited.get()) {
                return@withContext Result.failure(
                    IllegalStateException(httpErrorMessage(HttpURLConnection.HTTP_FORBIDDEN, isEnglish))
                )
            }
            Result.success(
                CatalogFetchResult(
                    apps = apps,
                    eventsEtag = cachedEtag,
                    eventsOverlay = cachedEventOverlay,
                    rateLimitedFallback = false
                )
            )
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = if (isEnglish) "Offline or GitHub unreachable." else "İnternet yok veya GitHub'a erişilemiyor."
            Result.failure(IllegalStateException(msg, e))
        } finally {
            listConn?.disconnect()
        }
    }

    private data class EventsDeltaResult(
        val etag: String?,
        val overlay: List<StoreApp>,
        val rateLimited: Boolean,
        val shouldEnrich: Boolean
    )

    private fun fetchReleaseEventsDelta(
        owner: String,
        cachedEtag: String?,
        cachedOverlay: List<StoreApp>
    ): EventsDeltaResult {
        var conn: HttpURLConnection? = null
        return try {
            val url = "https://api.github.com/users/$owner/events/public?per_page=100"
            conn = openGetConnection(url, connectTimeoutMs = 6000, readTimeoutMs = 8000)
            if (!cachedEtag.isNullOrBlank()) {
                conn.setRequestProperty("If-None-Match", cachedEtag)
            }
            val code = conn.responseCode
            when (code) {
                HttpURLConnection.HTTP_NOT_MODIFIED -> EventsDeltaResult(
                    etag = cachedEtag,
                    overlay = cachedOverlay,
                    rateLimited = false,
                    shouldEnrich = false
                )
                HttpURLConnection.HTTP_OK -> {
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val parsed = parseReleaseEventsJson(body, owner)
                    val newEtag = conn.getHeaderField("ETag")?.takeIf { it.isNotBlank() } ?: cachedEtag
                    EventsDeltaResult(
                        etag = newEtag,
                        overlay = parsed,
                        rateLimited = false,
                        shouldEnrich = true
                    )
                }
                HttpURLConnection.HTTP_FORBIDDEN, 429 -> EventsDeltaResult(
                    etag = cachedEtag,
                    overlay = cachedOverlay,
                    rateLimited = true,
                    shouldEnrich = false
                )
                else -> EventsDeltaResult(
                    etag = cachedEtag,
                    overlay = cachedOverlay,
                    rateLimited = false,
                    shouldEnrich = false
                )
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            EventsDeltaResult(
                etag = cachedEtag,
                overlay = cachedOverlay,
                rateLimited = false,
                shouldEnrich = false
            )
        } finally {
            conn?.disconnect()
        }
    }

    private fun enrichNewEventApps(
        owner: String,
        catalogApps: List<StoreApp>,
        eventApps: List<StoreApp>
    ): List<StoreApp> {
        if (eventApps.isEmpty()) return eventApps
        val catalogKeys = catalogApps.map { it.repoName.lowercase(Locale.ROOT) }.toSet()
        var lookups = 0
        return eventApps.map { app ->
            val key = app.repoName.lowercase(Locale.ROOT)
            if (key !in catalogKeys && app.description.isBlank() && lookups < MAX_NEW_REPO_METADATA_LOOKUPS) {
                lookups++
                val meta = fetchRepoMetadata(owner, app.repoName)
                if (meta != null) {
                    app.copy(
                        description = meta.first,
                        defaultBranch = meta.second
                    )
                } else {
                    app
                }
            } else {
                app
            }
        }
    }

    private fun fetchRepoMetadata(owner: String, repoName: String): Pair<String, String>? {
        var conn: HttpURLConnection? = null
        return try {
            val url = "https://api.github.com/repos/$owner/$repoName"
            conn = openGetConnection(url, connectTimeoutMs = 5000, readTimeoutMs = 6000)
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            val desc = json.optString("description", "").let { if (it == "null") "" else it.trim() }
            val branch = json.optString("default_branch", "main").let { if (it.isBlank() || it == "null") "main" else it.trim() }
            desc to branch
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    internal fun parseReleaseEventsJson(body: String, owner: String = DEFAULT_OWNER): List<StoreApp> {
        val array = JSONArray(body.removePrefix("\uFEFF").trim())
        val latestByRepo = mutableMapOf<String, StoreApp>()
        val expectedPrefix = "${owner.lowercase(Locale.ROOT)}/"
        for (i in 0 until array.length()) {
            val event = array.optJSONObject(i) ?: continue
            if (event.optString("type", "") != "ReleaseEvent") continue
            val repoObj = event.optJSONObject("repo") ?: continue
            val fullName = repoObj.optString("name", "").trim()
            if (fullName.isBlank()) continue
            val repoName = if (fullName.contains("/")) {
                if (!fullName.lowercase(Locale.ROOT).startsWith(expectedPrefix)) continue
                fullName.substringAfter("/")
            } else {
                fullName
            }.trim()
            if (repoName.isBlank()) continue

            val payload = event.optJSONObject("payload") ?: continue
            val release = payload.optJSONObject("release") ?: continue
            if (release.optBoolean("draft", false)) continue

            val apkAssets = sortApkAssets(extractApkAssets(release.optJSONArray("assets")))
            val primaryApk = apkAssets.firstOrNull() ?: continue
            val tag = release.optString("tag_name", "latest").let { if (it.isBlank() || it == "null") "latest" else it.trim() }
            val publishedAt = release.optString("published_at", "")
                .ifBlank { release.optString("created_at", "") }
                .let { if (it == "null") "" else it.trim() }
            val notes = release.optString("body", "").let { if (it == "null") "" else it.trim() }
            val htmlUrl = release.optString("html_url", "").let {
                if (it.isBlank() || it == "null") "https://github.com/$owner/$repoName" else it.trim()
            }
            val displayName = repoName.replace("-", " ").replace("_", " ").trim()
            val candidateApp = StoreApp(
                repoName = repoName,
                displayName = displayName,
                description = "",
                versionTag = tag,
                publishedAt = publishedAt,
                releaseNotes = notes,
                htmlUrl = htmlUrl,
                apkAssets = apkAssets,
                primaryApk = primaryApk,
                defaultBranch = "main"
            )
            val key = repoName.lowercase(Locale.ROOT)
            val existing = latestByRepo[key]
            if (existing == null || candidateApp.publishedAt > existing.publishedAt) {
                latestByRepo[key] = candidateApp
            }
        }
        return latestByRepo.values.sortedWith(
            compareByDescending<StoreApp> { it.publishedAt }.thenBy { it.displayName.lowercase(Locale.ROOT) }
        )
    }

    internal fun mergeCatalogWithEvents(
        catalogApps: List<StoreApp>,
        eventApps: List<StoreApp>
    ): List<StoreApp> {
        val merged = linkedMapOf<String, StoreApp>()
        for (app in catalogApps) {
            merged[app.repoName.lowercase(Locale.ROOT)] = app
        }
        for (eventApp in eventApps) {
            val key = eventApp.repoName.lowercase(Locale.ROOT)
            val existing = merged[key]
            if (existing == null) {
                merged[key] = eventApp
            } else if (eventApp.publishedAt > existing.publishedAt) {
                merged[key] = eventApp.copy(
                    description = eventApp.description.ifBlank { existing.description },
                    defaultBranch = existing.defaultBranch.ifBlank { eventApp.defaultBranch }
                )
            }
        }
        return merged.values.sortedWith(
            compareByDescending<StoreApp> { it.publishedAt }.thenBy { it.displayName.lowercase(Locale.ROOT) }
        )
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
            val sortedAssets = sortApkAssets(apkAssets)
            val primaryApk = selectPrimaryApk(sortedAssets) ?: continue
            val finalAssets = if (sortedAssets.isEmpty()) listOf(primaryApk) else sortedAssets

            result.add(
                StoreApp(
                    repoName = repoName,
                    displayName = obj.optString("displayName", repoName).trim(),
                    description = obj.optString("description", "").let { if (it == "null") "" else it.trim() },
                    versionTag = obj.optString("versionTag", "latest").let { if (it.isBlank() || it == "null") "latest" else it.trim() },
                    publishedAt = obj.optString("publishedAt", "").let { if (it == "null") "" else it.trim() },
                    releaseNotes = obj.optString("releaseNotes", "").let { if (it == "null") "" else it.trim() },
                    htmlUrl = obj.optString("htmlUrl", "https://github.com/$DEFAULT_OWNER/$repoName").trim(),
                    apkAssets = finalAssets,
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

    private fun fetchLatestApkReleaseForCandidate(
        owner: String,
        candidate: RepoCandidate,
        rateLimited: AtomicBoolean
    ): StoreApp? {
        var relConn: HttpURLConnection? = null
        return try {
            val relUrl = "https://api.github.com/repos/$owner/${candidate.repoName}/releases?per_page=10"
            relConn = openGetConnection(relUrl, connectTimeoutMs = 6000, readTimeoutMs = 8000)
            val code = relConn.responseCode
            if (code == HttpURLConnection.HTTP_FORBIDDEN || code == 429) {
                rateLimited.set(true)
                return null
            }
            if (code != HttpURLConnection.HTTP_OK) return null
            val relBody = relConn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val array = JSONArray(relBody)
            var bestApp: StoreApp? = null
            for (i in 0 until array.length()) {
                val relObj = array.optJSONObject(i) ?: continue
                if (relObj.optBoolean("draft", false)) continue
                val app = parseReleaseJson(relObj.toString(), candidate) ?: continue
                if (bestApp == null || app.publishedAt > bestApp.publishedAt) {
                    bestApp = app
                }
            }
            bestApp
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
            val apiUrl = "https://api.github.com/repos/$repo/releases?per_page=5"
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
            val releases = JSONArray(body)
            var selectedWithApk: JSONObject? = null
            var selectedApk: ApkAsset? = null
            var latestNonDraft: JSONObject? = null
            for (i in 0 until releases.length()) {
                val rel = releases.optJSONObject(i) ?: continue
                if (rel.optBoolean("draft", false)) continue
                val pub = rel.optString("published_at", "")
                if (latestNonDraft == null || pub > latestNonDraft.optString("published_at", "")) {
                    latestNonDraft = rel
                }
                val apks = sortApkAssets(extractApkAssets(rel.optJSONArray("assets")))
                val primary = apks.firstOrNull() ?: continue
                if (selectedWithApk == null || pub > selectedWithApk.optString("published_at", "")) {
                    selectedWithApk = rel
                    selectedApk = primary
                }
            }
            val json = selectedWithApk ?: latestNonDraft ?: return@withContext Result.success(
                AppUpdateInfo(
                    versionName = currentVersion,
                    releaseNotes = "",
                    apkAsset = null,
                    htmlUrl = "https://github.com/$repo/releases",
                    isUpdateAvailable = false
                )
            )
            val rawTag = json.optString("tag_name", "")
            val rawName = json.optString("name", "")
            val extracted = extractSemver(rawTag).ifBlank { extractSemver(rawName) }
            val remoteVersion = extracted.ifBlank { currentVersion }
            val notes = json.optString("body", "").let { if (it == "null") "" else it }.trim()
            val htmlUrl = json.optString("html_url", "https://github.com/$repo/releases")
            val isNewer = compareVersions(remoteVersion, currentVersion) > 0

            Result.success(
                AppUpdateInfo(
                    versionName = remoteVersion,
                    releaseNotes = notes,
                    apkAsset = selectedApk,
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
        val apkAssets = sortApkAssets(extractApkAssets(json.optJSONArray("assets")))
        val primaryApk = apkAssets.firstOrNull() ?: return null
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

    internal fun sortApkAssets(assets: List<ApkAsset>): List<ApkAsset> {
        if (assets.size <= 1) return assets
        return assets.sortedWith { a, b ->
            val aNonDebug = if (a.name.contains("debug", ignoreCase = true)) 0 else 1
            val bNonDebug = if (b.name.contains("debug", ignoreCase = true)) 0 else 1
            if (aNonDebug != bNonDebug) return@sortedWith bNonDebug.compareTo(aNonDebug)

            val aVer = extractApkVersionTuple(a.name)
            val bVer = extractApkVersionTuple(b.name)
            val verCmp = compareVersionTuples(bVer, aVer)
            if (verCmp != 0) return@sortedWith verCmp

            val sizeCmp = b.sizeBytes.compareTo(a.sizeBytes)
            if (sizeCmp != 0) return@sortedWith sizeCmp

            b.name.lowercase(Locale.ROOT).compareTo(a.name.lowercase(Locale.ROOT))
        }
    }

    internal fun selectPrimaryApk(assets: List<ApkAsset>): ApkAsset? {
        return sortApkAssets(assets).firstOrNull()
    }

    private fun extractApkVersionTuple(fileName: String): List<Int> {
        val match = APK_VERSION_REGEX.find(fileName) ?: return emptyList()
        return match.groupValues[1].split(".").map { it.toIntOrNull() ?: 0 }
    }

    private fun compareVersionTuples(first: List<Int>, second: List<Int>): Int {
        if (first.isEmpty() && second.isEmpty()) return 0
        if (first.isEmpty()) return -1
        if (second.isEmpty()) return 1
        val maxLen = maxOf(first.size, second.size)
        for (i in 0 until maxLen) {
            val a = first.getOrElse(i) { 0 }
            val b = second.getOrElse(i) { 0 }
            if (a != b) return a.compareTo(b)
        }
        return 0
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
