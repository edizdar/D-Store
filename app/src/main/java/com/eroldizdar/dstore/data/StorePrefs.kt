package com.eroldizdar.dstore.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object StorePrefs {
    private const val PREFS_NAME = "dstore_prefs"
    private const val KEY_LANGUAGE = "language"
    private const val KEY_CACHED_APPS = "cached_apps_json"
    private const val KEY_CACHE_TIME = "cached_apps_time"

    fun getLanguage(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_LANGUAGE, null)
        return if (saved == "en" || saved == "tr") saved else "tr"
    }

    fun setLanguage(context: Context, code: String) {
        val normalized = if (code == "en") "en" else "tr"
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, normalized)
            .apply()
    }

    fun saveCachedApps(context: Context, apps: List<StoreApp>, timestampMs: Long = System.currentTimeMillis()) {
        try {
            val array = JSONArray()
            for (app in apps) {
                val assetsArray = JSONArray()
                for (asset in app.apkAssets) {
                    assetsArray.put(
                        JSONObject().apply {
                            put("name", asset.name)
                            put("url", asset.downloadUrl)
                            put("size", asset.sizeBytes)
                        }
                    )
                }
                val primaryObj = JSONObject().apply {
                    put("name", app.primaryApk.name)
                    put("url", app.primaryApk.downloadUrl)
                    put("size", app.primaryApk.sizeBytes)
                }
                array.put(
                    JSONObject().apply {
                        put("repoName", app.repoName)
                        put("displayName", app.displayName)
                        put("description", app.description)
                        put("versionTag", app.versionTag)
                        put("publishedAt", app.publishedAt)
                        put("releaseNotes", app.releaseNotes)
                        put("htmlUrl", app.htmlUrl)
                        put("apkAssets", assetsArray)
                        put("primaryApk", primaryObj)
                        put("defaultBranch", app.defaultBranch)
                    }
                )
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CACHED_APPS, array.toString())
                .putLong(KEY_CACHE_TIME, timestampMs)
                .apply()
        } catch (_: Exception) {
            // Ignore cache serialization errors gracefully
        }
    }

    fun loadCachedApps(context: Context): Pair<List<StoreApp>, Long> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CACHED_APPS, null) ?: return emptyList<StoreApp>() to 0L
        val timestamp = prefs.getLong(KEY_CACHE_TIME, 0L)
        return try {
            val array = JSONArray(raw)
            val result = mutableListOf<StoreApp>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val assetsArray = obj.optJSONArray("apkAssets") ?: JSONArray()
                val assets = mutableListOf<ApkAsset>()
                for (j in 0 until assetsArray.length()) {
                    val a = assetsArray.optJSONObject(j) ?: continue
                    val name = a.optString("name", "")
                    val url = a.optString("url", "")
                    if (name.isNotBlank() && url.isNotBlank()) {
                        assets.add(ApkAsset(name, url, a.optLong("size", 0L)))
                    }
                }
                val primaryObj = obj.optJSONObject("primaryApk")
                val primary = if (primaryObj != null) {
                    val pName = primaryObj.optString("name", "")
                    val pUrl = primaryObj.optString("url", "")
                    if (pName.isNotBlank() && pUrl.isNotBlank()) {
                        ApkAsset(pName, pUrl, primaryObj.optLong("size", 0L))
                    } else {
                        assets.firstOrNull()
                    }
                } else {
                    assets.firstOrNull()
                } ?: continue

                if (assets.isEmpty()) assets.add(primary)
                result.add(
                    StoreApp(
                        repoName = obj.optString("repoName", ""),
                        displayName = obj.optString("displayName", ""),
                        description = obj.optString("description", ""),
                        versionTag = obj.optString("versionTag", "latest"),
                        publishedAt = obj.optString("publishedAt", ""),
                        releaseNotes = obj.optString("releaseNotes", ""),
                        htmlUrl = obj.optString("htmlUrl", ""),
                        apkAssets = assets,
                        primaryApk = primary,
                        defaultBranch = obj.optString("defaultBranch", "main").ifBlank { "main" }
                    )
                )
            }
            result to timestamp
        } catch (_: Exception) {
            emptyList<StoreApp>() to 0L
        }
    }
}
