package app.cuttle.feature.shell

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.dp
import app.cuttle.core.designsystem.component.BubbleButton
import app.cuttle.core.designsystem.component.BubbleButtonStyle
import app.cuttle.core.designsystem.component.TransatlanticSurface
import app.cuttle.core.designsystem.theme.CuttleBorderWidth
import app.cuttle.core.designsystem.theme.CuttleShapeTokens
import app.cuttle.core.designsystem.theme.CuttleSpacing
import app.cuttle.core.designsystem.theme.CuttleTheme
import app.cuttle.feature.download.FormatPickerSheet
import app.cuttle.feature.history.HistoryPane

/**
 * Adaptive root shell driven by [WindowSizeClass]:
 * - Compact (phones): Single pane + floating Transatlantic frosted Bottom Navigation Dock.
 * - Medium / Expanded (tablets & foldables): Navigation Rail + Two-Pane split
 *   (Left: URL input & active queue; Right: Playlist selector or Download History).
 */
@Composable
fun CuttleAppShell(
    windowSizeClass: WindowSizeClass,
    initialSharedUrl: String? = null,
    onConsumeSharedUrl: () -> Unit = {},
) {
    var selectedDest by remember { mutableStateOf(NavDestination.QUEUE) }
    var urlInput by remember { mutableStateOf("") }
    var showFormatPicker by remember { mutableStateOf(false) }

    val isExpandedLayout = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact
    val backdropLayer = rememberGraphicsLayer()

    LaunchedEffect(initialSharedUrl) {
        if (!initialSharedUrl.isNullOrBlank()) {
            urlInput = initialSharedUrl
            showFormatPicker = true
            onConsumeSharedUrl()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        if (isExpandedLayout) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxHeight(),
                ) {
                    Spacer(Modifier.height(CuttleSpacing.lg))
                    NavDestination.entries.forEach { dest ->
                        NavigationRailItem(
                            selected = selectedDest == dest,
                            onClick = { selectedDest = dest },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }

                VerticalDivider(
                    thickness = CuttleBorderWidth.Crisp,
                    color = CuttleTheme.colors.border,
                )

                // Left pane: URL input & active queue
                QueueInputPane(
                    urlInput = urlInput,
                    onUrlChange = { urlInput = it },
                    onExtractClick = { showFormatPicker = true },
                    modifier = Modifier
                        .weight(0.46f)
                        .fillMaxHeight()
                        .padding(CuttleSpacing.lg),
                )

                VerticalDivider(
                    thickness = CuttleBorderWidth.Crisp,
                    color = CuttleTheme.colors.border,
                )

                // Right pane: Playlist selector or Download History
                Box(
                    modifier = Modifier
                        .weight(0.54f)
                        .fillMaxHeight()
                        .padding(CuttleSpacing.lg),
                ) {
                    when (selectedDest) {
                        NavDestination.PLAYLISTS -> PlaylistsPlaceholderPane()
                        NavDestination.SETTINGS -> SettingsPlaceholderPane()
                        NavDestination.QUEUE, NavDestination.HISTORY -> HistoryPane()
                    }
                }
            }
        } else {
            // Capture the main scrolling content layer so the floating dock blurs real pixels on Tier 1.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        backdropLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawContent()
                    }
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = CuttleSpacing.lg)
                    .padding(top = CuttleSpacing.lg, bottom = CuttleSpacing.dockHeight + 28.dp),
            ) {
                when (selectedDest) {
                    NavDestination.QUEUE -> QueueInputPane(
                        urlInput = urlInput,
                        onUrlChange = { urlInput = it },
                        onExtractClick = { showFormatPicker = true },
                    )
                    NavDestination.PLAYLISTS -> PlaylistsPlaceholderPane()
                    NavDestination.HISTORY -> HistoryPane()
                    NavDestination.SETTINGS -> SettingsPlaceholderPane()
                }
            }

            // Floating Transatlantic View bottom dock (compact phones).
            FloatingBottomDock(
                selectedDestination = selectedDest,
                onSelect = { selectedDest = it },
                backdropLayer = backdropLayer,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = CuttleSpacing.lg, vertical = CuttleSpacing.dockBottomMargin)
                    .fillMaxWidth()
                    .height(CuttleSpacing.dockHeight),
            )
        }
    }

    if (showFormatPicker) {
        FormatPickerSheet(
            url = urlInput.ifBlank { "https://example.com/media" },
            onDismiss = { showFormatPicker = false },
            onConfirmDownload = { _, _ -> showFormatPicker = false },
        )
    }
}

@Composable
private fun FloatingBottomDock(
    selectedDestination: NavDestination,
    onSelect: (NavDestination) -> Unit,
    backdropLayer: GraphicsLayer,
    modifier: Modifier = Modifier,
) {
    TransatlanticSurface(
        modifier = modifier,
        shape = CuttleShapeTokens.FloatingDock,
        backdropLayer = backdropLayer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = CuttleSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            NavDestination.entries.forEach { dest ->
                NavigationBarItem(
                    selected = selectedDestination == dest,
                    onClick = { onSelect(dest) },
                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                    label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.onBackground,
                        unselectedIconColor = CuttleTheme.colors.inkMuted,
                        unselectedTextColor = CuttleTheme.colors.inkMuted,
                    ),
                )
            }
        }
    }
}

@Composable
private fun QueueInputPane(
    urlInput: String,
    onUrlChange: (String) -> Unit,
    onExtractClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CuttleSpacing.lg),
    ) {
        Text(
            text = "Cuttle",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = "Render tier: ${CuttleTheme.tier.name} · API ${CuttleTheme.device.sdkInt}",
            style = MaterialTheme.typography.labelMedium,
            color = CuttleTheme.colors.inkMuted,
        )

        Surface(
            shape = CuttleShapeTokens.Card,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(CuttleBorderWidth.Crisp, CuttleTheme.colors.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(CuttleSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(CuttleSpacing.md),
            ) {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = onUrlChange,
                    label = { Text("Paste media or playlist URL") },
                    singleLine = true,
                    shape = CuttleShapeTokens.Chip,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(CuttleSpacing.sm)) {
                    BubbleButton(
                        onClick = onExtractClick,
                        style = BubbleButtonStyle.CYAN,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Extract")
                    }
                    BubbleButton(
                        onClick = { onUrlChange("") },
                        style = BubbleButtonStyle.OUTLINED,
                    ) {
                        Text("Clear")
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistsPlaceholderPane() {
    Column(verticalArrangement = Arrangement.spacedBy(CuttleSpacing.sm)) {
        Text("Playlists", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Paste a YouTube, TikTok, or Instagram playlist URL to launch Playlist Scanner mode.",
            style = MaterialTheme.typography.bodyMedium,
            color = CuttleTheme.colors.inkMuted,
        )
    }
}

@Composable
private fun SettingsPlaceholderPane() {
    Column(verticalArrangement = Arrangement.spacedBy(CuttleSpacing.sm)) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Theme (Reef Pop / Abyssal Pop), anonymous extraction defaults, and isolated WebView cookies.",
            style = MaterialTheme.typography.bodyMedium,
            color = CuttleTheme.colors.inkMuted,
        )
    }
}
