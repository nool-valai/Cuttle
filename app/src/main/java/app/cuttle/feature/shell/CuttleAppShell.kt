package app.cuttle.feature.shell

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.cuttle.core.database.entity.DownloadEntity
import app.cuttle.core.database.entity.DownloadStatus
import app.cuttle.core.database.entity.MediaType
import app.cuttle.core.database.entity.PlaylistBatchEntity
import app.cuttle.core.designsystem.component.CuttleEmptyState
import app.cuttle.core.designsystem.theme.CuttleRadius
import app.cuttle.core.designsystem.theme.CuttleSpacing
import app.cuttle.core.designsystem.theme.tabular
import app.cuttle.feature.auth.CookieAuthDialog
import app.cuttle.feature.download.DownloadViewModel
import app.cuttle.feature.download.ExtractionUiState
import app.cuttle.feature.download.FormatPickerSheet
import app.cuttle.feature.download.PlaylistScannerSheet
import app.cuttle.feature.history.ClearHistoryDialog
import app.cuttle.feature.history.HistoryPane
import app.cuttle.feature.history.HistoryViewModel
import app.cuttle.feature.settings.SettingsScreen
import app.cuttle.feature.settings.SettingsViewModel
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.merge

/**
 * Adaptive Material 3 application shell driven by [WindowSizeClass]:
 * - Compact (phones): Native [TopAppBar] with pinned scroll behavior, [NavigationBar] with
 *   filled/outlined peer icons, edge-to-edge insets, and proper hardware back handling.
 * - Medium / Expanded (tablets & foldables): [NavigationRail] + balanced two-pane split
 *   (Left: URL input & active queue constrained to `560.dp`; Right: Playlists or History;
 *   Settings spans full remaining width centered at `960.dp`).
 */
@Composable
fun CuttleAppShell(
    windowSizeClass: WindowSizeClass,
    initialSharedUrl: String? = null,
    onConsumeSharedUrl: () -> Unit = {},
    downloadViewModel: DownloadViewModel = hiltViewModel(),
    historyViewModel: HistoryViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    var selectedDest by remember { mutableStateOf(NavDestination.QUEUE) }
    var showHistoryClearFromTopBar by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val urlInput by downloadViewModel.urlInput.collectAsStateWithLifecycle()
    val uiState by downloadViewModel.uiState.collectAsStateWithLifecycle()
    val activeQueue by downloadViewModel.activeQueue.collectAsStateWithLifecycle()
    val playlistBatches by downloadViewModel.playlistBatches.collectAsStateWithLifecycle()
    val ytDlpInitState by downloadViewModel.ytDlpInitState.collectAsStateWithLifecycle()

    val historyItems by historyViewModel.historyItems.collectAsStateWithLifecycle()
    val selectedPlatform by historyViewModel.selectedPlatform.collectAsStateWithLifecycle()
    val searchQuery by historyViewModel.searchQuery.collectAsStateWithLifecycle()

    val userPrefs by settingsViewModel.userPreferences.collectAsStateWithLifecycle()
    val activeCookies by settingsViewModel.activeCookies.collectAsStateWithLifecycle()
    val ytDlpUpdateState by settingsViewModel.updateState.collectAsStateWithLifecycle()

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(Unit) {
        merge(downloadViewModel.messages, historyViewModel.messages).collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(initialSharedUrl) {
        if (!initialSharedUrl.isNullOrBlank()) {
            selectedDest = NavDestination.QUEUE
            downloadViewModel.handleSharedUrl(initialSharedUrl)
            onConsumeSharedUrl()
        }
    }

    // Pressing back from a secondary tab returns cleanly to Downloads before exiting.
    BackHandler(enabled = selectedDest != NavDestination.QUEUE) {
        selectedDest = NavDestination.QUEUE
    }

    val isExpandedLayout = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact

    if (isExpandedLayout) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxHeight(),
                ) {
                    Spacer(Modifier.height(CuttleSpacing.lg))
                    NavDestination.entries.forEach { dest ->
                        val selected = selectedDest == dest
                        NavigationRailItem(
                            selected = selected,
                            onClick = { selectedDest = dest },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label,
                                )
                            },
                            label = { Text(dest.label) },
                        )
                    }
                }

                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                if (selectedDest == NavDestination.SETTINGS) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(CuttleSpacing.xl),
                    ) {
                        SettingsScreen(
                            preferences = userPrefs,
                            activeCookies = activeCookies,
                            deviceCapabilities = settingsViewModel.deviceCapabilities,
                            ytDlpInitState = ytDlpInitState,
                            ytDlpUpdateState = ytDlpUpdateState,
                            onSelectTheme = settingsViewModel::setThemeMode,
                            onToggleDynamicColor = settingsViewModel::setDynamicColorEnabled,
                            onSelectGlassOverride = settingsViewModel::setGlassTierOverride,
                            onSelectPreferredMediaType = settingsViewModel::setPreferredMediaType,
                            onSelectVideoResolution = settingsViewModel::setPreferredVideoResolution,
                            onSelectAudioFormat = settingsViewModel::setPreferredAudioFormat,
                            onToggleRememberLastPicker = settingsViewModel::setRememberLastPickerSelection,
                            onSelectConcurrency = settingsViewModel::setConcurrencyLimit,
                            onToggleWifiOnly = settingsViewModel::setWifiOnlyDownloads,
                            onSelectYtDlpChannel = settingsViewModel::setYtDlpChannel,
                            onUpdateYtDlp = settingsViewModel::updateYtDlp,
                            onClearPlatformCookies = settingsViewModel::clearCookiesForPlatform,
                            onClearAllCookies = settingsViewModel::clearAllCookies,
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .weight(0.45f)
                            .fillMaxHeight()
                            .padding(CuttleSpacing.xl),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        QueueHomePane(
                            urlInput = urlInput,
                            uiState = uiState,
                            activeQueue = activeQueue,
                            onUrlChange = downloadViewModel::updateUrlInput,
                            onClearUrl = downloadViewModel::clearUrlInput,
                            onFetchClick = { downloadViewModel.probeUrl() },
                            onCancelDownload = downloadViewModel::cancelDownload,
                            showHeader = true,
                            modifier = Modifier.widthIn(max = 560.dp),
                        )
                    }

                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    Box(
                        modifier = Modifier
                            .weight(0.55f)
                            .fillMaxHeight()
                            .padding(CuttleSpacing.xl),
                    ) {
                        when (selectedDest) {
                            NavDestination.PLAYLISTS -> PlaylistsPane(batches = playlistBatches, showHeader = true)
                            else -> HistoryPane(
                                items = historyItems,
                                selectedPlatform = selectedPlatform,
                                searchQuery = searchQuery,
                                onSelectPlatform = historyViewModel::selectPlatform,
                                onSearchQueryChange = historyViewModel::updateSearchQuery,
                                onClearHistory = historyViewModel::clearHistory,
                                onDeleteItem = historyViewModel::deleteEntry,
                                showHeader = true,
                            )
                        }
                    }
                }
            }
        }
    } else {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = when (selectedDest) {
                                NavDestination.QUEUE -> "Cuttle"
                                NavDestination.PLAYLISTS -> "Playlists"
                                NavDestination.HISTORY -> "History"
                                NavDestination.SETTINGS -> "Settings"
                            },
                        )
                    },
                    actions = {
                        if (selectedDest == NavDestination.HISTORY && historyItems.isNotEmpty()) {
                            IconButton(onClick = { showHistoryClearFromTopBar = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteSweep,
                                    contentDescription = "Clear history",
                                )
                            }
                        }
                    },
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    NavDestination.entries.forEach { dest ->
                        val selected = selectedDest == dest
                        NavigationBarItem(
                            selected = selected,
                            onClick = { selectedDest = dest },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label,
                                )
                            },
                            label = { Text(dest.label) },
                        )
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .padding(horizontal = CuttleSpacing.lg),
            ) {
                when (selectedDest) {
                    NavDestination.QUEUE -> QueueHomePane(
                        urlInput = urlInput,
                        uiState = uiState,
                        activeQueue = activeQueue,
                        onUrlChange = downloadViewModel::updateUrlInput,
                        onClearUrl = downloadViewModel::clearUrlInput,
                        onFetchClick = { downloadViewModel.probeUrl() },
                        onCancelDownload = downloadViewModel::cancelDownload,
                        showHeader = false,
                    )
                    NavDestination.PLAYLISTS -> PlaylistsPane(
                        batches = playlistBatches,
                        showHeader = false,
                    )
                    NavDestination.HISTORY -> HistoryPane(
                        items = historyItems,
                        selectedPlatform = selectedPlatform,
                        searchQuery = searchQuery,
                        onSelectPlatform = historyViewModel::selectPlatform,
                        onSearchQueryChange = historyViewModel::updateSearchQuery,
                        onClearHistory = historyViewModel::clearHistory,
                        onDeleteItem = historyViewModel::deleteEntry,
                        showHeader = false,
                    )
                    NavDestination.SETTINGS -> SettingsScreen(
                        preferences = userPrefs,
                        activeCookies = activeCookies,
                        deviceCapabilities = settingsViewModel.deviceCapabilities,
                        ytDlpInitState = ytDlpInitState,
                        ytDlpUpdateState = ytDlpUpdateState,
                        onSelectTheme = settingsViewModel::setThemeMode,
                        onToggleDynamicColor = settingsViewModel::setDynamicColorEnabled,
                        onSelectGlassOverride = settingsViewModel::setGlassTierOverride,
                        onSelectPreferredMediaType = settingsViewModel::setPreferredMediaType,
                        onSelectVideoResolution = settingsViewModel::setPreferredVideoResolution,
                        onSelectAudioFormat = settingsViewModel::setPreferredAudioFormat,
                        onToggleRememberLastPicker = settingsViewModel::setRememberLastPickerSelection,
                        onSelectConcurrency = settingsViewModel::setConcurrencyLimit,
                        onToggleWifiOnly = settingsViewModel::setWifiOnlyDownloads,
                        onSelectYtDlpChannel = settingsViewModel::setYtDlpChannel,
                        onUpdateYtDlp = settingsViewModel::updateYtDlp,
                        onClearPlatformCookies = settingsViewModel::clearCookiesForPlatform,
                        onClearAllCookies = settingsViewModel::clearAllCookies,
                        showHeader = false,
                    )
                }
            }
        }
    }

    if (showHistoryClearFromTopBar) {
        ClearHistoryDialog(
            scopedPlatform = selectedPlatform,
            onDismiss = { showHistoryClearFromTopBar = false },
            onConfirm = { deleteFiles ->
                showHistoryClearFromTopBar = false
                historyViewModel.clearHistory(deleteFiles, selectedPlatform)
            },
        )
    }

    when (val state = uiState) {
        is ExtractionUiState.FormatPicker -> {
            val preferredType = if (userPrefs.rememberLastPickerSelection) {
                userPrefs.lastPickerMediaType ?: userPrefs.preferredMediaType
            } else {
                userPrefs.preferredMediaType
            }
            val preferredPreset = if (userPrefs.rememberLastPickerSelection && !userPrefs.lastPickerPreset.isNullOrBlank()) {
                userPrefs.lastPickerPreset
            } else {
                when (preferredType) {
                    MediaType.AUDIO -> userPrefs.defaultAudioPreset
                    else -> userPrefs.defaultVideoPreset
                }
            }
            FormatPickerSheet(
                media = state.media,
                initialMediaType = preferredType,
                initialPreset = preferredPreset,
                onDismiss = downloadViewModel::dismissModal,
                onConfirmDownload = { type, preset, format ->
                    downloadViewModel.enqueueSingleDownload(state.media, type, preset, format)
                },
            )
        }
        is ExtractionUiState.PlaylistScanner -> {
            PlaylistScannerSheet(
                playlist = state.playlist,
                onDismiss = downloadViewModel::dismissModal,
                onDownloadSelected = { entries, downloadAll, type, preset ->
                    downloadViewModel.enqueuePlaylistDownload(state.playlist, entries, downloadAll, type, preset)
                },
            )
        }
        is ExtractionUiState.AuthPrompt -> {
            CookieAuthDialog(
                platform = state.platform,
                targetUrl = state.url,
                domain = state.domain,
                reason = state.reason,
                onDismiss = downloadViewModel::dismissModal,
                onUseCapturedCookies = { domain, payload ->
                    downloadViewModel.onCookiesCaptured(state.platform, domain, state.url, payload)
                },
            )
        }
        else -> Unit
    }
}

@Composable
private fun QueueHomePane(
    urlInput: String,
    uiState: ExtractionUiState,
    activeQueue: List<DownloadEntity>,
    onUrlChange: (String) -> Unit,
    onClearUrl: () -> Unit,
    onFetchClick: () -> Unit,
    onCancelDownload: (DownloadEntity) -> Unit,
    showHeader: Boolean,
    modifier: Modifier = Modifier,
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current
    val isProbing = uiState is ExtractionUiState.Probing

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = CuttleSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(CuttleSpacing.lg),
    ) {
        if (showHeader) {
            Text(
                text = "Downloads",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        // Ergonomic tonal URL input surface (label above field per form fidelity law)
        Surface(
            shape = CuttleRadius.Group,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(CuttleSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(CuttleSpacing.sm),
            ) {
                Text(
                    text = "Media or playlist URL",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                OutlinedTextField(
                    value = urlInput,
                    onValueChange = onUrlChange,
                    placeholder = { Text("https://…") },
                    leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (urlInput.isNotEmpty()) {
                                IconButton(
                                    onClick = onClearUrl,
                                    enabled = !isProbing,
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Clear link")
                                }
                            }
                            IconButton(
                                onClick = {
                                    val pasted = clipboard.getText()?.text.orEmpty()
                                    if (pasted.isNotBlank()) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onUrlChange(pasted.trim())
                                    }
                                },
                                enabled = !isProbing,
                            ) {
                                Icon(Icons.Outlined.ContentPaste, contentDescription = "Paste link")
                            }
                        }
                    },
                    isError = uiState is ExtractionUiState.Error,
                    supportingText = if (uiState is ExtractionUiState.Error) {
                        { Text(uiState.message) }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = CuttleRadius.Input,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Go,
                    ),
                    keyboardActions = KeyboardActions(
                        onGo = {
                            if (!isProbing && urlInput.isNotBlank()) {
                                focusManager.clearFocus()
                                onFetchClick()
                            }
                        },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(CuttleSpacing.xs))

                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        focusManager.clearFocus()
                        onFetchClick()
                    },
                    enabled = !isProbing && urlInput.isNotBlank(),
                    shape = CuttleRadius.Pill,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    if (isProbing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(CuttleSpacing.sm))
                        Text("Fetching metadata…")
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(CuttleSpacing.sm))
                        Text("Fetch")
                    }
                }
            }
        }

        // Shape-matched tonal skeleton while probing metadata
        AnimatedVisibility(
            visible = isProbing,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            ProbingSkeletonCard()
        }

        if (activeQueue.isNotEmpty()) {
            Text(
                text = "Active Queue (${activeQueue.size})",
                style = MaterialTheme.typography.labelLarge.tabular(),
                color = MaterialTheme.colorScheme.primary,
            )
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(CuttleSpacing.sm),
                contentPadding = PaddingValues(bottom = CuttleSpacing.xl),
                modifier = Modifier.weight(1f),
            ) {
                items(activeQueue, key = { it.id }) { item ->
                    ActiveQueueCard(
                        item = item,
                        onCancel = { onCancelDownload(item) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        } else if (!isProbing) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                CuttleEmptyState(
                    icon = Icons.Outlined.Download,
                    title = "Ready to download",
                    subtitle = "Paste or share a link from YouTube, TikTok, Instagram, X, or Pinterest to pick formats or scan playlists.",
                )
            }
        }
    }
}

@Composable
private fun ProbingSkeletonCard() {
    Surface(
        shape = CuttleRadius.Card,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(CuttleSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(CuttleSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .aspectRatio(16f / 9f)
                    .clip(CuttleRadius.Thumbnail)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(CuttleSpacing.sm),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.82f)
                        .height(14.dp)
                        .clip(CuttleRadius.Badge)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.52f)
                        .height(10.dp)
                        .clip(CuttleRadius.Badge)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                )
            }
        }
    }
}

@Composable
private fun ActiveQueueCard(
    item: DownloadEntity,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CuttleRadius.Card,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(CuttleSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CuttleSpacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CuttleSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(88.dp)
                        .aspectRatio(16f / 9f)
                        .clip(CuttleRadius.Thumbnail)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!item.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = item.thumbnailUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize(),
                        )
                    } else {
                        Icon(
                            imageVector = when (item.mediaType) {
                                MediaType.AUDIO -> Icons.Outlined.AudioFile
                                MediaType.IMAGE, MediaType.CAROUSEL -> Icons.Outlined.Image
                                MediaType.VIDEO -> Icons.Outlined.Videocam
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val statusText = if (item.status == DownloadStatus.QUEUED) {
                        "Queued · ${item.formatPreset}"
                    } else {
                        "${item.progressPercent}% · ${item.formatPreset}"
                    }
                    Text(
                        text = "${item.platform.displayName} · $statusText",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(onClick = onCancel) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Cancel download",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (item.status == DownloadStatus.RUNNING && item.progressPercent > 0) {
                LinearProgressIndicator(
                    progress = { item.progressPercent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CuttleRadius.Badge),
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CuttleRadius.Badge),
                )
            }
        }
    }
}

@Composable
private fun PlaylistsPane(
    batches: List<PlaylistBatchEntity>,
    showHeader: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = CuttleSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(CuttleSpacing.md),
    ) {
        if (showHeader) {
            Text(
                text = "Playlists",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        if (batches.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                CuttleEmptyState(
                    icon = Icons.AutoMirrored.Outlined.PlaylistPlay,
                    title = "No scanned playlists",
                    subtitle = "Paste a playlist URL in Downloads to inspect entries and download all or selected items.",
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(CuttleSpacing.sm),
                contentPadding = PaddingValues(bottom = CuttleSpacing.xl),
            ) {
                items(batches, key = { it.id }) { batch ->
                    Surface(
                        shape = CuttleRadius.Card,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                    ) {
                        Column(
                            modifier = Modifier.padding(CuttleSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = batch.playlistTitle,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${batch.platform.displayName} · ${batch.selectedCount}/${batch.totalDiscovered} queued",
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
