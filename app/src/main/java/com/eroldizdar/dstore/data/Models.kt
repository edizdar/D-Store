package com.eroldizdar.dstore.data

data class ApkAsset(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long
)

data class StoreApp(
    val repoName: String,
    val displayName: String,
    val description: String,
    val versionTag: String,
    val publishedAt: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val apkAssets: List<ApkAsset>,
    val primaryApk: ApkAsset,
    val defaultBranch: String = "main"
)

data class AppUpdateInfo(
    val versionName: String,
    val releaseNotes: String,
    val apkAsset: ApkAsset?,
    val htmlUrl: String,
    val isUpdateAvailable: Boolean
)

data class DownloadProgress(
    val key: String,
    val title: String,
    val fileName: String,
    val downloadedBytes: Long,
    val totalBytes: Long
) {
    val fraction: Float
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else -1f

    val percent: Int
        get() = if (totalBytes > 0L) ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100) else -1
}
