package com.eroldizdar.dstore.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.eroldizdar.dstore.data.ApkAsset
import com.eroldizdar.dstore.data.ApkInstaller
import com.eroldizdar.dstore.data.AppIconLoader
import com.eroldizdar.dstore.data.AppUpdateInfo
import com.eroldizdar.dstore.data.DownloadProgress
import com.eroldizdar.dstore.data.GitHubStoreClient
import com.eroldizdar.dstore.data.StoreApp
import com.eroldizdar.dstore.data.StorePrefs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class StoreUiState(
    val isEnglish: Boolean = false,
    val appVersion: String = "1.0.0",
    val apps: List<StoreApp> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isShowingCache: Boolean = false,
    val cacheTimestampMs: Long = 0L,
    val activeDownload: DownloadProgress? = null,
    val statusMessage: String? = null,
    val selectedAppForDetail: StoreApp? = null,
    val selectedAppForPicker: StoreApp? = null,
    val showAboutDialog: Boolean = false,
    val showPermissionDialog: Boolean = false,
    val updateInfo: AppUpdateInfo? = null,
    val isCheckingUpdate: Boolean = false,
    val updateStatusMessage: String? = null,
    val cacheSizeBytes: Long = 0L
) {
    val filteredApps: List<StoreApp>
        get() {
            val q = searchQuery.trim()
            if (q.isEmpty()) return apps
            return apps.filter { app ->
                app.displayName.contains(q, ignoreCase = true) ||
                    app.repoName.contains(q, ignoreCase = true) ||
                    app.description.contains(q, ignoreCase = true)
            }
        }
}

class StoreViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val _uiState = MutableStateFlow(StoreUiState())
    val uiState: StateFlow<StoreUiState> = _uiState.asStateFlow()

    private var refreshJob: Job? = null
    private var downloadJob: Job? = null
    private var pendingInstallFile: File? = null
    private var lastRefreshSuccessMs: Long = 0L

    companion object {
        private const val AUTO_REFRESH_INTERVAL_MS = 2 * 60 * 1000L
    }

    init {
        val savedLang = StorePrefs.getLanguage(appContext)
        val isEnglish = savedLang == "en"
        val version = ApkInstaller.getCurrentVersionName(appContext)
        val (cachedApps, cacheTime) = StorePrefs.loadCachedApps(appContext)
        val cacheSize = ApkInstaller.getApkCacheSize(appContext)

        _uiState.value = StoreUiState(
            isEnglish = isEnglish,
            appVersion = version,
            apps = cachedApps,
            isShowingCache = cachedApps.isNotEmpty(),
            cacheTimestampMs = cacheTime,
            cacheSizeBytes = cacheSize
        )

        refreshCatalog(isManual = false)
    }

    fun toggleLanguage() {
        setLanguage(isEnglish = !_uiState.value.isEnglish)
    }

    fun setLanguage(isEnglish: Boolean) {
        if (_uiState.value.isEnglish == isEnglish) return
        StorePrefs.setLanguage(appContext, if (isEnglish) "en" else "tr")
        _uiState.update {
            it.copy(
                isEnglish = isEnglish,
                errorMessage = null,
                statusMessage = null,
                updateStatusMessage = null
            )
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun refreshCatalog(isManual: Boolean = false) {
        refreshJob?.cancel()
        val isEnglish = _uiState.value.isEnglish
        val strings = AppStrings.forLanguage(isEnglish)
        if (isManual) {
            AppIconLoader.clearMissingCache()
        }
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        refreshJob = viewModelScope.launch {
            val cachedEtag = StorePrefs.getEventsEtag(appContext)
            val cachedOverlay = StorePrefs.loadEventsOverlay(appContext)
            val result = GitHubStoreClient.fetchStoreApps(
                owner = GitHubStoreClient.DEFAULT_OWNER,
                isEnglish = isEnglish,
                cachedEtag = cachedEtag,
                cachedEventOverlay = cachedOverlay
            )
            result.fold(
                onSuccess = { fetchResult ->
                    val apps = fetchResult.apps
                    val now = System.currentTimeMillis()
                    lastRefreshSuccessMs = now
                    StorePrefs.saveCachedApps(appContext, apps, now)
                    StorePrefs.saveEventsOverlay(appContext, fetchResult.eventsEtag, fetchResult.eventsOverlay)
                    val selfUpdate = GitHubStoreClient.buildUpdateInfoFromCatalog(apps, _uiState.value.appVersion)
                    _uiState.update {
                        it.copy(
                            apps = apps,
                            isLoading = false,
                            errorMessage = null,
                            isShowingCache = false,
                            cacheTimestampMs = now,
                            updateInfo = selfUpdate ?: it.updateInfo,
                            statusMessage = if (isManual && fetchResult.rateLimitedFallback) {
                                strings.rateLimitCatalogFallback
                            } else {
                                it.statusMessage
                            }
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { current ->
                        current.copy(
                            isLoading = false,
                            errorMessage = error.message,
                            isShowingCache = current.apps.isNotEmpty()
                        )
                    }
                }
            )
        }
    }

    fun onAppPrimaryAction(app: StoreApp) {
        if (app.apkAssets.size > 1) {
            _uiState.update { it.copy(selectedAppForPicker = app) }
        } else {
            startDownloadAndInstall(app.repoName, app.displayName, app.primaryApk)
        }
    }

    fun startDownloadAndInstall(key: String, title: String, asset: ApkAsset) {
        val strings = AppStrings.forLanguage(_uiState.value.isEnglish)
        if (_uiState.value.activeDownload != null) {
            _uiState.update { it.copy(statusMessage = strings.downloadAlreadyRunning) }
            return
        }

        _uiState.update {
            it.copy(
                selectedAppForPicker = null,
                statusMessage = null,
                activeDownload = DownloadProgress(
                    key = key,
                    title = title,
                    fileName = asset.name,
                    downloadedBytes = 0L,
                    totalBytes = asset.sizeBytes
                )
            )
        }

        downloadJob = viewModelScope.launch {
            try {
                val result = ApkInstaller.downloadApk(
                    context = appContext,
                    apkUrl = asset.downloadUrl,
                    fileName = asset.name,
                    expectedSize = asset.sizeBytes,
                    onProgress = { downloaded, total ->
                        _uiState.update { state ->
                            val active = state.activeDownload ?: return@update state
                            if (active.key != key) return@update state
                            state.copy(
                                activeDownload = active.copy(
                                    downloadedBytes = downloaded,
                                    totalBytes = total
                                )
                            )
                        }
                    }
                )

                val newCacheSize = ApkInstaller.getApkCacheSize(appContext)
                result.fold(
                    onSuccess = { apkFile ->
                        _uiState.update { it.copy(activeDownload = null, cacheSizeBytes = newCacheSize) }
                        attemptInstall(apkFile)
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                activeDownload = null,
                                cacheSizeBytes = newCacheSize,
                                statusMessage = "${strings.downloadFailed}: ${err.message ?: ""}".trim()
                            )
                        }
                    }
                )
            } catch (_: CancellationException) {
                _uiState.update {
                    it.copy(
                        activeDownload = null,
                        cacheSizeBytes = ApkInstaller.getApkCacheSize(appContext)
                    )
                }
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        _uiState.update {
            it.copy(
                activeDownload = null,
                cacheSizeBytes = ApkInstaller.getApkCacheSize(appContext)
            )
        }
    }

    private fun attemptInstall(apkFile: File) {
        val strings = AppStrings.forLanguage(_uiState.value.isEnglish)
        if (!ApkInstaller.canRequestPackageInstalls(appContext)) {
            pendingInstallFile = apkFile
            _uiState.update { it.copy(showPermissionDialog = true) }
            return
        }
        ApkInstaller.launchInstall(appContext, apkFile).fold(
            onSuccess = {
                pendingInstallFile = null
                _uiState.update { it.copy(statusMessage = strings.installStarted) }
            },
            onFailure = { err ->
                _uiState.update {
                    it.copy(statusMessage = "${strings.installFailed}: ${err.message ?: ""}".trim())
                }
            }
        )
    }

    fun onAppResumed() {
        val pending = pendingInstallFile
        if (pending != null && ApkInstaller.canRequestPackageInstalls(appContext)) {
            _uiState.update { it.copy(showPermissionDialog = false) }
            if (pending.exists()) {
                attemptInstall(pending)
            } else {
                pendingInstallFile = null
            }
        }
        val elapsed = System.currentTimeMillis() - lastRefreshSuccessMs
        if (!_uiState.value.isLoading && elapsed >= AUTO_REFRESH_INTERVAL_MS) {
            refreshCatalog(isManual = false)
        }
    }

    fun openPermissionSettings() {
        ApkInstaller.openUnknownSourcesSettings(appContext)
    }

    fun dismissPermissionDialog() {
        pendingInstallFile = null
        _uiState.update { it.copy(showPermissionDialog = false) }
    }

    fun openDetailDialog(app: StoreApp) {
        _uiState.update { it.copy(selectedAppForDetail = app) }
    }

    fun closeDetailDialog() {
        _uiState.update { it.copy(selectedAppForDetail = null) }
    }

    fun openPickerDialog(app: StoreApp) {
        _uiState.update { it.copy(selectedAppForPicker = app) }
    }

    fun closePickerDialog() {
        _uiState.update { it.copy(selectedAppForPicker = null) }
    }

    fun openAboutDialog() {
        _uiState.update {
            it.copy(
                showAboutDialog = true,
                cacheSizeBytes = ApkInstaller.getApkCacheSize(appContext)
            )
        }
    }

    fun closeAboutDialog() {
        _uiState.update { it.copy(showAboutDialog = false) }
    }

    fun clearApkCache() {
        val strings = AppStrings.forLanguage(_uiState.value.isEnglish)
        val freed = ApkInstaller.clearApkCache(appContext)
        _uiState.update {
            it.copy(
                cacheSizeBytes = ApkInstaller.getApkCacheSize(appContext),
                statusMessage = "${strings.cacheCleared}: ${GitHubStoreClient.formatBytes(freed)}"
            )
        }
    }

    fun checkForUpdates(silent: Boolean) {
        val state = _uiState.value
        if (state.isCheckingUpdate) return
        val strings = AppStrings.forLanguage(state.isEnglish)

        if (!silent) {
            _uiState.update { it.copy(isCheckingUpdate = true, updateStatusMessage = strings.checkingUpdates) }
        } else {
            _uiState.update { it.copy(isCheckingUpdate = true) }
        }

        viewModelScope.launch {
            val result = GitHubStoreClient.checkSelfUpdate(
                currentVersion = state.appVersion,
                isEnglish = state.isEnglish
            )
            result.fold(
                onSuccess = { info ->
                    val statusMsg = when {
                        info.isUpdateAvailable -> "${strings.updateFound}: v${info.versionName}"
                        !silent -> strings.upToDate
                        else -> null
                    }
                    _uiState.update {
                        it.copy(
                            isCheckingUpdate = false,
                            updateInfo = info,
                            updateStatusMessage = statusMsg
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isCheckingUpdate = false,
                            updateStatusMessage = if (silent) null else err.message
                        )
                    }
                }
            )
        }
    }

    fun installSelfUpdate() {
        val info = _uiState.value.updateInfo ?: return
        val asset = info.apkAsset ?: return
        _uiState.update { it.copy(showAboutDialog = false) }
        startDownloadAndInstall(
            key = "__self_update__",
            title = "D Store v${info.versionName}",
            asset = asset
        )
    }

    override fun onCleared() {
        refreshJob?.cancel()
        downloadJob?.cancel()
        super.onCleared()
    }
}
