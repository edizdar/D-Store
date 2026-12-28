package com.eroldizdar.dstore.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eroldizdar.dstore.R
import com.eroldizdar.dstore.data.ApkAsset
import com.eroldizdar.dstore.data.AppIconLoader
import com.eroldizdar.dstore.data.DownloadProgress
import com.eroldizdar.dstore.data.GitHubStoreClient
import com.eroldizdar.dstore.data.StoreApp
import com.eroldizdar.dstore.ui.theme.AccentAmber
import com.eroldizdar.dstore.ui.theme.AccentCyan
import com.eroldizdar.dstore.ui.theme.AccentCyanSoft
import com.eroldizdar.dstore.ui.theme.AccentGreen
import com.eroldizdar.dstore.ui.theme.AccentIndigo
import com.eroldizdar.dstore.ui.theme.AccentViolet
import com.eroldizdar.dstore.ui.theme.BadgeGradients
import com.eroldizdar.dstore.ui.theme.CardDark
import com.eroldizdar.dstore.ui.theme.CardFocused
import com.eroldizdar.dstore.ui.theme.ObsidianBg
import com.eroldizdar.dstore.ui.theme.ObsidianMid
import com.eroldizdar.dstore.ui.theme.OutlineGlow
import com.eroldizdar.dstore.ui.theme.OutlineSubtle
import com.eroldizdar.dstore.ui.theme.SurfaceDark
import com.eroldizdar.dstore.ui.theme.SurfaceElevated
import com.eroldizdar.dstore.ui.theme.TextMuted
import com.eroldizdar.dstore.ui.theme.TextPrimary
import com.eroldizdar.dstore.ui.theme.TextSecondary
import kotlin.math.abs

@Composable
fun StoreScreen(
    state: StoreUiState,
    onSelectLanguage: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onAppPrimaryAction: (StoreApp) -> Unit,
    onAppDetail: (StoreApp) -> Unit,
    onDismissDetail: () -> Unit,
    onDismissPicker: () -> Unit,
    onSelectApkFromPicker: (StoreApp, ApkAsset) -> Unit,
    onCancelDownload: () -> Unit,
    onDismissStatus: () -> Unit,
    onOpenAbout: () -> Unit,
    onDismissAbout: () -> Unit,
    onCheckUpdates: () -> Unit,
    onInstallUpdate: () -> Unit,
    onClearCache: () -> Unit,
    onOpenPermissionSettings: () -> Unit,
    onDismissPermissionDialog: () -> Unit
) {
    val context = LocalContext.current
    val strings = AppStrings.forLanguage(state.isEnglish)
    val updateInfo = state.updateInfo
    val hasUpdate = updateInfo?.isUpdateAvailable == true

    fun openExternalUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, strings.openLinkFailed, Toast.LENGTH_SHORT).show()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF190E36), ObsidianMid, ObsidianBg)
                )
            )
    ) {
        // Subtle ambient aurora orbs for modern glass depth
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x2E9333EA), Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.08f),
                    radius = size.maxDimension * 0.42f
                ),
                center = Offset(size.width * 0.12f, size.height * 0.08f),
                radius = size.maxDimension * 0.42f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x2222D3EE), Color.Transparent),
                    center = Offset(size.width * 0.90f, size.height * 0.18f),
                    radius = size.maxDimension * 0.36f
                ),
                center = Offset(size.width * 0.90f, size.height * 0.18f),
                radius = size.maxDimension * 0.36f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x1C6366F1), Color.Transparent),
                    center = Offset(size.width * 0.55f, size.height * 0.95f),
                    radius = size.maxDimension * 0.45f
                ),
                center = Offset(size.width * 0.55f, size.height * 0.95f),
                radius = size.maxDimension * 0.45f
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            val columns = when {
                maxWidth >= 960.dp -> 3
                maxWidth >= 600.dp -> 2
                else -> 1
            }
            val horizontalPadding = if (maxWidth >= 600.dp) 28.dp else 16.dp
            val isCompact = maxWidth < 540.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizontalPadding, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TopHeaderBar(
                    strings = strings,
                    appVersion = state.appVersion,
                    isEnglish = state.isEnglish,
                    isLoading = state.isLoading,
                    hasUpdate = hasUpdate,
                    isCompact = isCompact,
                    appCount = state.filteredApps.size,
                    onRefresh = onRefresh,
                    onSelectLanguage = onSelectLanguage,
                    onOpenAbout = onOpenAbout
                )

                // Two-state search bar: browse mode never pops the soft keyboard on launch/D-pad focus
                SearchBarControl(
                    query = state.searchQuery,
                    placeholder = strings.searchPlaceholder,
                    doneLabel = strings.searchDone,
                    isCompact = isCompact,
                    isShowingCache = state.isShowingCache,
                    appCountText = "${state.filteredApps.size} ${strings.appCountSuffix}",
                    onQueryChange = onSearchQueryChange
                )

                if (hasUpdate) {
                    UpdateAvailableBanner(
                        strings = strings,
                        versionName = updateInfo.versionName,
                        canDirectInstall = updateInfo.apkAsset != null,
                        onUpdateClick = {
                            if (updateInfo.apkAsset != null) {
                                onInstallUpdate()
                            } else {
                                openExternalUrl(updateInfo.htmlUrl)
                            }
                        }
                    )
                }

                if (!state.errorMessage.isNullOrBlank()) {
                    NoticeBanner(
                        message = if (state.isShowingCache) {
                            "${strings.cacheNoticePrefix} • ${state.errorMessage}"
                        } else {
                            state.errorMessage
                        },
                        accentColor = AccentAmber,
                        actionLabel = strings.retry,
                        onAction = onRefresh
                    )
                }

                if (!state.statusMessage.isNullOrBlank()) {
                    NoticeBanner(
                        message = state.statusMessage,
                        accentColor = AccentCyan,
                        actionLabel = strings.dismiss,
                        onAction = onDismissStatus
                    )
                }

                val activeDownload = state.activeDownload
                if (activeDownload != null) {
                    ActiveDownloadCard(
                        strings = strings,
                        progress = activeDownload,
                        onCancel = onCancelDownload
                    )
                }

                when {
                    state.isLoading && state.apps.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = AccentCyan,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(strings.loadingCatalog, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    state.filteredApps.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color(0xAA181130),
                                border = BorderStroke(1.dp, OutlineSubtle)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text(
                                        text = if (state.searchQuery.isNotBlank()) strings.emptySearch else strings.emptyCatalog,
                                        color = TextPrimary,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    FocusablePillButton(
                                        text = strings.retry,
                                        highlight = true,
                                        onClick = onRefresh
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            contentPadding = PaddingValues(top = 4.dp, bottom = 12.dp)
                        ) {
                            items(state.filteredApps, key = { it.repoName }) { app ->
                                val isDownloadingThis = state.activeDownload?.key == app.repoName ||
                                    (app.repoName.equals("D-Store", ignoreCase = true) && state.activeDownload?.key == "__self_update__")
                                StoreAppCard(
                                    app = app,
                                    strings = strings,
                                    isEnglish = state.isEnglish,
                                    isDownloading = isDownloadingThis,
                                    onPrimaryClick = { onAppPrimaryAction(app) },
                                    onDetailClick = { onAppDetail(app) }
                                )
                            }
                        }
                    }
                }

                // Subtle modern footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Erol Dizdar • https://www.eroldizdar.tr",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Text(
                        text = "MIT • D Store v${state.appVersion}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }
    }

    val detailApp = state.selectedAppForDetail
    if (detailApp != null) {
        AppDetailDialog(
            app = detailApp,
            strings = strings,
            isEnglish = state.isEnglish,
            onDismiss = onDismissDetail,
            onPrimaryInstall = {
                onDismissDetail()
                onAppPrimaryAction(detailApp)
            },
            onOpenGitHub = { openExternalUrl(detailApp.htmlUrl) },
            onInstallAsset = { asset ->
                onDismissDetail()
                onSelectApkFromPicker(detailApp, asset)
            }
        )
    }

    val pickerApp = state.selectedAppForPicker
    if (pickerApp != null) {
        ApkPickerDialog(
            app = pickerApp,
            strings = strings,
            onDismiss = onDismissPicker,
            onSelectAsset = { asset -> onSelectApkFromPicker(pickerApp, asset) }
        )
    }

    if (state.showPermissionDialog) {
        AlertDialog(
            onDismissRequest = onDismissPermissionDialog,
            containerColor = CardDark,
            shape = RoundedCornerShape(18.dp),
            title = { Text(strings.unknownSourcesTitle, color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = { Text(strings.unknownSourcesBody, color = TextMuted) },
            confirmButton = {
                TextButton(onClick = onOpenPermissionSettings) {
                    Text(strings.openSettings, color = AccentCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissPermissionDialog) {
                    Text(strings.cancel, color = TextMuted)
                }
            }
        )
    }

    if (state.showAboutDialog) {
        AboutDialog(
            state = state,
            strings = strings,
            onDismiss = onDismissAbout,
            onCheckUpdates = onCheckUpdates,
            onInstallUpdate = {
                if (state.updateInfo?.apkAsset != null) {
                    onInstallUpdate()
                } else {
                    state.updateInfo?.htmlUrl?.let(::openExternalUrl)
                }
            },
            onClearCache = onClearCache,
            onOpenWebsite = { openExternalUrl("https://www.eroldizdar.tr") }
        )
    }
}

@Composable
private fun TopHeaderBar(
    strings: StoreStrings,
    appVersion: String,
    isEnglish: Boolean,
    isLoading: Boolean,
    hasUpdate: Boolean,
    isCompact: Boolean,
    appCount: Int,
    onRefresh: () -> Unit,
    onSelectLanguage: (Boolean) -> Unit,
    onOpenAbout: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, OutlineGlow),
                    shadowElevation = 6.dp
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_dstore_logo),
                        contentDescription = "D Store Logo",
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = strings.appTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = AccentCyanSoft,
                            border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "v$appVersion",
                                color = AccentCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = if (isCompact) "$appCount ${strings.appCountSuffix} • ${strings.subtitle}" else strings.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!isCompact) {
                HeaderActionButtons(
                    strings = strings,
                    isEnglish = isEnglish,
                    isLoading = isLoading,
                    hasUpdate = hasUpdate,
                    onRefresh = onRefresh,
                    onSelectLanguage = onSelectLanguage,
                    onOpenAbout = onOpenAbout
                )
            }
        }

        if (isCompact) {
            HeaderActionButtons(
                strings = strings,
                isEnglish = isEnglish,
                isLoading = isLoading,
                hasUpdate = hasUpdate,
                onRefresh = onRefresh,
                onSelectLanguage = onSelectLanguage,
                onOpenAbout = onOpenAbout
            )
        }
    }
}

@Composable
private fun HeaderActionButtons(
    strings: StoreStrings,
    isEnglish: Boolean,
    isLoading: Boolean,
    hasUpdate: Boolean,
    onRefresh: () -> Unit,
    onSelectLanguage: (Boolean) -> Unit,
    onOpenAbout: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FocusablePillButton(
            text = if (isLoading) "↻ ..." else "↻  ${strings.refresh}",
            onClick = onRefresh,
            highlight = false
        )
        LanguageSegmentedToggle(
            isEnglish = isEnglish,
            onSelectLanguage = onSelectLanguage
        )
        Box {
            FocusablePillButton(
                text = strings.about,
                onClick = onOpenAbout,
                highlight = hasUpdate
            )
            if (hasUpdate) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(AccentGreen)
                )
            }
        }
    }
}

@Composable
private fun LanguageSegmentedToggle(
    isEnglish: Boolean,
    onSelectLanguage: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xCC1E163B),
        border = BorderStroke(1.dp, OutlineSubtle)
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(false to "TR", true to "EN").forEach { (englishOption, label) ->
                val selected = isEnglish == englishOption
                var focused by remember { mutableStateOf(false) }
                Surface(
                    onClick = { onSelectLanguage(englishOption) },
                    shape = RoundedCornerShape(7.dp),
                    color = when {
                        selected -> AccentCyan
                        focused -> CardFocused
                        else -> Color.Transparent
                    },
                    border = if (focused && !selected) BorderStroke(1.dp, AccentCyan) else null,
                    modifier = Modifier.onFocusChanged { focused = it.isFocused }
                ) {
                    Text(
                        text = label,
                        color = if (selected) ObsidianBg else TextMuted,
                        fontSize = 11.5.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchBarControl(
    query: String,
    placeholder: String,
    doneLabel: String,
    isCompact: Boolean,
    isShowingCache: Boolean,
    appCountText: String,
    onQueryChange: (String) -> Unit
) {
    var isSearchEditing by remember { mutableStateOf(false) }
    var isSearchFocused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    fun exitEditMode() {
        keyboardController?.hide()
        isSearchEditing = false
    }

    BackHandler(enabled = isSearchEditing) {
        exitEditMode()
    }

    LaunchedEffect(isSearchEditing) {
        if (isSearchEditing) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!isSearchEditing) {
            Surface(
                onClick = { isSearchEditing = true },
                shape = RoundedCornerShape(14.dp),
                color = if (isSearchFocused) CardFocused else Color(0xAA151029),
                border = BorderStroke(
                    width = if (isSearchFocused) 2.dp else 1.dp,
                    color = if (isSearchFocused) AccentCyan else OutlineSubtle
                ),
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { isSearchFocused = it.isFocused }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "\uD83D\uDD0D",
                        fontSize = 14.sp
                    )
                    Text(
                        text = query.ifBlank { placeholder },
                        color = if (query.isBlank()) TextMuted else TextPrimary,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (query.isNotEmpty()) {
                FocusablePillButton(
                    text = "✕",
                    highlight = false,
                    onClick = { onQueryChange("") }
                )
            }
        } else {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        text = placeholder,
                        color = TextMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (query.isNotEmpty()) {
                            TextButton(onClick = { onQueryChange("") }) {
                                Text("✕", color = TextMuted, fontSize = 13.sp)
                            }
                        }
                        TextButton(onClick = { exitEditMode() }) {
                            Text(
                                text = "✓ $doneLabel",
                                color = AccentCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { exitEditMode() }),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = AccentCyan,
                    unfocusedBorderColor = OutlineSubtle,
                    focusedContainerColor = Color(0xCC181130),
                    unfocusedContainerColor = Color(0xAA151029),
                    cursorColor = AccentCyan
                ),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .onPreviewKeyEvent { keyEvent ->
                        if (keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.DirectionDown) {
                            exitEditMode()
                            true
                        } else {
                            false
                        }
                    }
            )
        }

        if (!isCompact) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xAA181130),
                border = BorderStroke(1.dp, OutlineSubtle)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isShowingCache) AccentAmber else AccentGreen)
                    )
                    Text(
                        text = appCountText,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun StoreAppCard(
    app: StoreApp,
    strings: StoreStrings,
    isEnglish: Boolean,
    isDownloading: Boolean,
    onPrimaryClick: () -> Unit,
    onDetailClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.025f else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "cardScale"
    )
    val sizeLabel = if (app.primaryApk.sizeBytes > 0L) GitHubStoreClient.formatBytes(app.primaryApk.sizeBytes) else ""
    val dateLabel = GitHubStoreClient.formatIsoDate(app.publishedAt)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isFocused) CardFocused else Color(0xD9181130),
        border = BorderStroke(
            width = if (isFocused) 2.dp else 1.dp,
            color = if (isFocused) AccentCyan else OutlineSubtle
        ),
        shadowElevation = if (isFocused) 12.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .onFocusChanged { isFocused = it.hasFocus }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIconBadge(
                    app = app,
                    size = 48.dp
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = app.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MetaChip(
                            text = app.versionTag,
                            bgColor = AccentCyanSoft,
                            textColor = AccentCyan
                        )
                        if (sizeLabel.isNotBlank()) {
                            MetaChip(
                                text = sizeLabel,
                                bgColor = Color(0x22A855F7),
                                textColor = Color(0xFFD8B4FE)
                            )
                        }
                        if (dateLabel.isNotBlank()) {
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Text(
                text = AppStrings.resolveAppDescription(app.repoName, app.description, isEnglish)
                    .ifBlank { strings.noDescription },
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FocusablePillButton(
                    text = when {
                        isDownloading -> "${strings.downloading}..."
                        app.apkAssets.size > 1 -> "⬇  ${strings.chooseApk} (${app.apkAssets.size})"
                        else -> "⬇  ${strings.downloadAndInstall}"
                    },
                    highlight = true,
                    enabled = !isDownloading,
                    onClick = onPrimaryClick,
                    modifier = Modifier.weight(1f)
                )
                FocusablePillButton(
                    text = strings.details,
                    highlight = false,
                    onClick = onDetailClick
                )
            }
        }
    }
}

@Composable
private fun AppIconBadge(
    app: StoreApp,
    size: Dp
) {
    val context = LocalContext.current
    val isSelf = app.repoName.equals("D-Store", ignoreCase = true)
    val iconBitmap by produceState<android.graphics.Bitmap?>(
        initialValue = null,
        key1 = app.repoName,
        key2 = app.defaultBranch
    ) {
        if (!isSelf) {
            value = AppIconLoader.loadIcon(
                context = context,
                repoName = app.repoName,
                defaultBranch = app.defaultBranch
            )
        }
    }

    val shape = RoundedCornerShape(14.dp)
    if (isSelf) {
        Image(
            painter = painterResource(id = R.drawable.ic_dstore_logo),
            contentDescription = "${app.displayName} logo",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(shape)
        )
    } else if (iconBitmap != null) {
        Surface(
            shape = shape,
            color = Color(0xFF120C24),
            border = BorderStroke(1.dp, OutlineSubtle),
            modifier = Modifier.size(size)
        ) {
            Image(
                bitmap = iconBitmap!!.asImageBitmap(),
                contentDescription = "${app.displayName} logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
                    .clip(RoundedCornerShape(11.dp))
            )
        }
    } else {
        val gradient = BadgeGradients[abs(app.repoName.hashCode()) % BadgeGradients.size]
        val initials = app.displayName
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.take(1).uppercase() }
            .ifBlank { "A" }
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(Brush.linearGradient(gradient)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                color = TextPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 17.sp
            )
        }
    }
}

@Composable
private fun MetaChip(
    text: String,
    bgColor: Color,
    textColor: Color
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bgColor
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun ActiveDownloadCard(
    strings: StoreStrings,
    progress: DownloadProgress,
    onCancel: () -> Unit
) {
    val downloadedText = GitHubStoreClient.formatBytes(progress.downloadedBytes)
    val totalText = if (progress.totalBytes > 0L) " / ${GitHubStoreClient.formatBytes(progress.totalBytes)}" else ""
    val percentText = if (progress.percent >= 0) "• ${progress.percent}%" else ""

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.5.dp, AccentCyan),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${strings.downloading}: ${progress.title}",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$downloadedText$totalText $percentText".trim(),
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentCyan
                    )
                }
                FocusablePillButton(
                    text = strings.cancel,
                    onClick = onCancel
                )
            }
            if (progress.fraction >= 0f) {
                LinearProgressIndicator(
                    progress = { progress.fraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = AccentCyan,
                    trackColor = OutlineSubtle
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = AccentCyan,
                    trackColor = OutlineSubtle
                )
            }
        }
    }
}

@Composable
private fun UpdateAvailableBanner(
    strings: StoreStrings,
    versionName: String,
    canDirectInstall: Boolean,
    onUpdateClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0x2410B981),
        border = BorderStroke(1.dp, AccentGreen.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "⬆  ${strings.updateBannerPrefix}: v$versionName",
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            FocusablePillButton(
                text = if (canDirectInstall) strings.updateNow else strings.openOnGitHub,
                highlight = true,
                onClick = onUpdateClick
            )
        }
    }
}

@Composable
private fun NoticeBanner(
    message: String,
    accentColor: Color,
    actionLabel: String,
    onAction: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            FocusablePillButton(text = actionLabel, onClick = onAction)
        }
    }
}

@Composable
private fun AppDetailDialog(
    app: StoreApp,
    strings: StoreStrings,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onPrimaryInstall: () -> Unit,
    onOpenGitHub: () -> Unit,
    onInstallAsset: (ApkAsset) -> Unit
) {
    val dateLabel = GitHubStoreClient.formatIsoDate(app.publishedAt)
    val primaryLabel = if (app.apkAssets.size > 1) {
        "⬇  ${strings.chooseApk} (${app.apkAssets.size})"
    } else {
        "⬇  ${strings.downloadAndInstall}"
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardDark,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIconBadge(
                    app = app,
                    size = 44.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(app.displayName, color = TextPrimary, fontWeight = FontWeight.Bold)
                    Text(
                        text = buildString {
                            append("${strings.apkVersionLabel}: ${app.versionTag}")
                            if (dateLabel.isNotBlank()) append(" • ${strings.releasedOnLabel}: $dateLabel")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentCyan
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = AppStrings.resolveAppDescription(app.repoName, app.description, isEnglish)
                        .ifBlank { strings.noDescription },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
                Text(
                    text = strings.apkFilesTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = AccentCyan
                )
                app.apkAssets.forEach { asset ->
                    var assetFocused by remember { mutableStateOf(false) }
                    Surface(
                        onClick = { onInstallAsset(asset) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (assetFocused) CardFocused else SurfaceElevated,
                        border = BorderStroke(
                            width = if (assetFocused) 2.dp else 1.dp,
                            color = if (assetFocused) AccentCyan else OutlineSubtle
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { assetFocused = it.isFocused }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = asset.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = GitHubStoreClient.formatBytes(asset.sizeBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "⬇ ${strings.downloadAndInstall}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AccentCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Text(
                    text = strings.releaseNotesTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = AccentCyan
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SurfaceDark,
                    border = BorderStroke(1.dp, OutlineSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = GitHubStoreClient.localizeReleaseNotes(app.releaseNotes, isEnglish)
                            .ifBlank { strings.noReleaseNotes },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                FocusablePillButton(
                    text = strings.openOnGitHub,
                    highlight = false,
                    onClick = onOpenGitHub,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            FocusablePillButton(
                text = primaryLabel,
                highlight = true,
                onClick = onPrimaryInstall
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close, color = TextMuted)
            }
        }
    )
}

@Composable
private fun ApkPickerDialog(
    app: StoreApp,
    strings: StoreStrings,
    onDismiss: () -> Unit,
    onSelectAsset: (ApkAsset) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardDark,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = "${app.displayName} — ${strings.chooseApkTitle}",
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                app.apkAssets.forEach { asset ->
                    Surface(
                        onClick = { onSelectAsset(asset) },
                        shape = RoundedCornerShape(10.dp),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, OutlineSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = asset.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = GitHubStoreClient.formatBytes(asset.sizeBytes),
                                style = MaterialTheme.typography.labelSmall,
                                color = AccentCyan
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = TextMuted)
            }
        }
    )
}

@Composable
private fun AboutDialog(
    state: StoreUiState,
    strings: StoreStrings,
    onDismiss: () -> Unit,
    onCheckUpdates: () -> Unit,
    onInstallUpdate: () -> Unit,
    onClearCache: () -> Unit,
    onOpenWebsite: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardDark,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.ic_dstore_logo),
                    contentDescription = "D Store Logo",
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("D Store", color = TextPrimary, fontWeight = FontWeight.ExtraBold)
                    Text("v${state.appVersion}", style = MaterialTheme.typography.labelSmall, color = AccentCyan)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.developerLabel, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                Surface(
                    onClick = onOpenWebsite,
                    shape = RoundedCornerShape(10.dp),
                    color = SurfaceDark,
                    border = BorderStroke(1.dp, OutlineSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "https://www.eroldizdar.tr",
                        style = MaterialTheme.typography.bodySmall,
                        color = AccentCyan,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
                Text(strings.licenseLabel, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                Text(
                    text = "${strings.cacheSizeLabel}: ${GitHubStoreClient.formatBytes(state.cacheSizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )

                FocusablePillButton(
                    text = if (state.isCheckingUpdate) strings.checkingUpdates else strings.checkForUpdates,
                    highlight = true,
                    enabled = !state.isCheckingUpdate,
                    onClick = onCheckUpdates,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!state.updateStatusMessage.isNullOrBlank()) {
                    Text(
                        text = state.updateStatusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.updateInfo?.isUpdateAvailable == true) AccentGreen else TextMuted
                    )
                }

                if (state.updateInfo?.isUpdateAvailable == true) {
                    FocusablePillButton(
                        text = "${strings.updateNow} (v${state.updateInfo.versionName})",
                        highlight = true,
                        onClick = onInstallUpdate,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                FocusablePillButton(
                    text = strings.clearCache,
                    onClick = onClearCache,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close, color = AccentCyan, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun FocusablePillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    enabled: Boolean = true
) {
    var isFocused by remember { mutableStateOf(false) }
    val bgColor = when {
        !enabled -> Color(0x22FFFFFF)
        highlight && isFocused -> AccentCyan
        highlight -> Color(0x2B22D3EE)
        isFocused -> CardFocused
        else -> Color(0xCC1E163B)
    }
    val borderColor = when {
        !enabled -> OutlineSubtle
        isFocused -> AccentCyan
        highlight -> AccentCyan.copy(alpha = 0.65f)
        else -> OutlineSubtle
    }
    val textColor = when {
        !enabled -> TextMuted
        highlight && isFocused -> ObsidianBg
        highlight -> AccentCyan
        else -> TextPrimary
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(if (isFocused) 2.dp else 1.dp, borderColor),
        modifier = modifier.onFocusChanged { isFocused = it.isFocused }
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = textColor,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
