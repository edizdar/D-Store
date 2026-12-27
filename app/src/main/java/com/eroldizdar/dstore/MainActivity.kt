package com.eroldizdar.dstore

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.eroldizdar.dstore.ui.StoreScreen
import com.eroldizdar.dstore.ui.StoreViewModel
import com.eroldizdar.dstore.ui.theme.DStoreTheme

class MainActivity : ComponentActivity() {
    private val viewModel: StoreViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            DStoreTheme {
                val state by viewModel.uiState.collectAsState()
                StoreScreen(
                    state = state,
                    onSelectLanguage = viewModel::setLanguage,
                    onSearchQueryChange = viewModel::setSearchQuery,
                    onRefresh = { viewModel.refreshCatalog(preferLiveApi = true) },
                    onAppPrimaryAction = viewModel::onAppPrimaryAction,
                    onAppDetail = viewModel::openDetailDialog,
                    onDismissDetail = viewModel::closeDetailDialog,
                    onDismissPicker = viewModel::closePickerDialog,
                    onSelectApkFromPicker = { app, asset ->
                        viewModel.startDownloadAndInstall(app.repoName, app.displayName, asset)
                    },
                    onCancelDownload = viewModel::cancelDownload,
                    onDismissStatus = viewModel::clearStatusMessage,
                    onOpenAbout = viewModel::openAboutDialog,
                    onDismissAbout = viewModel::closeAboutDialog,
                    onCheckUpdates = { viewModel.checkForUpdates(silent = false) },
                    onInstallUpdate = viewModel::installSelfUpdate,
                    onClearCache = viewModel::clearApkCache,
                    onOpenPermissionSettings = viewModel::openPermissionSettings,
                    onDismissPermissionDialog = viewModel::dismissPermissionDialog
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResumed()
    }
}
