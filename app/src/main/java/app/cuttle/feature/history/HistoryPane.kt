package app.cuttle.feature.history

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.cuttle.core.database.entity.DownloadEntity
import app.cuttle.core.database.entity.DownloadStatus
import app.cuttle.core.database.entity.MediaPlatform
import app.cuttle.core.database.entity.MediaType
import app.cuttle.core.designsystem.component.CuttleEmptyState
import app.cuttle.core.designsystem.theme.CuttleRadius
import app.cuttle.core.designsystem.theme.CuttleSpacing
import app.cuttle.core.designsystem.theme.tabular
import coil3.compose.AsyncImage

/**
 * Room-backed History pane with search bar, horizontally scrollable platform FilterChips,
 * tonal media cards, overflow menu, composed empty state, and ClearHistoryDialog.
 */
@Composable
fun HistoryPane(
    items: List<DownloadEntity>,
    selectedPlatform: MediaPlatform?,
    searchQuery: String,
    onSelectPlatform: (MediaPlatform?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearHistory: (deleteMediaFiles: Boolean, platform: MediaPlatform?) -> Unit,
    onDeleteItem: (DownloadEntity, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(bottom = CuttleSpacing.lg),
) {
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    var showClearDialog by remember { mutableStateOf(false) }

    // Transient in-screen state (active search) consumes the first hardware back press.
    BackHandler(enabled = searchQuery.isNotEmpty()) {
        onSearchQueryChange("")
        focusManager.clearFocus()
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(CuttleSpacing.md),
    ) {
        if (showHeader) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "History",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (items.isNotEmpty()) {
                    TextButton(onClick = { showClearDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteSweep,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 6.dp),
                        )
                        Text("Clear")
                    }
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            onSearchQueryChange("")
                            focusManager.clearFocus()
                        },
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                    }
                }
            },
            placeholder = { Text("Search downloads") },
            singleLine = true,
            shape = CuttleRadius.Pill,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(CuttleSpacing.sm),
        ) {
            FilterChip(
                selected = selectedPlatform == null,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectPlatform(null)
                },
                label = { Text("All") },
            )
            listOf(
                MediaPlatform.YOUTUBE,
                MediaPlatform.TIKTOK,
                MediaPlatform.INSTAGRAM,
                MediaPlatform.TWITTER_X,
                MediaPlatform.PINTEREST,
            ).forEach { platform ->
                FilterChip(
                    selected = selectedPlatform == platform,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectPlatform(platform)
                    },
                    label = { Text(platform.displayName) },
                )
            }
        }

        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                CuttleEmptyState(
                    icon = Icons.Outlined.History,
                    title = if (searchQuery.isNotBlank()) "No matching downloads" else "No history yet",
                    subtitle = when {
                        searchQuery.isNotBlank() -> "Try a different title, creator, or platform filter."
                        selectedPlatform != null -> "Items downloaded from ${selectedPlatform.displayName} will appear here."
                        else -> "Completed and failed downloads appear here with quick file management."
                    },
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(CuttleSpacing.sm),
                contentPadding = contentPadding,
                modifier = Modifier.weight(1f),
            ) {
                items(items, key = { it.id }) { item ->
                    HistoryMediaRow(
                        item = item,
                        onRemoveRecord = { onDeleteItem(item, false) },
                        onDeleteFileAndRecord = { onDeleteItem(item, true) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }

    if (showClearDialog) {
        ClearHistoryDialog(
            scopedPlatform = selectedPlatform,
            onDismiss = { showClearDialog = false },
            onConfirm = { deleteFiles ->
                showClearDialog = false
                onClearHistory(deleteFiles, selectedPlatform)
            },
        )
    }
}

@Composable
private fun HistoryMediaRow(
    item: DownloadEntity,
    onRemoveRecord: () -> Unit,
    onDeleteFileAndRecord: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = CuttleRadius.Card,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CuttleSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(CuttleSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(96.dp)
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
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                SelectionContainer {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                val meta = buildList {
                    add(item.platform.displayName)
                    add(
                        when (item.status) {
                            DownloadStatus.COMPLETED -> item.formatPreset
                            DownloadStatus.FAILED -> "Failed"
                            DownloadStatus.CANCELLED -> "Cancelled"
                            else -> item.status.name
                        },
                    )
                    item.fileSizeBytes?.let(::formatBytes)?.let(::add)
                }.joinToString(" · ")

                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = if (item.status == DownloadStatus.FAILED) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "Item actions",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Remove from history") },
                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onRemoveRecord()
                        },
                    )
                    if (!item.mediaStoreUri.isNullOrBlank()) {
                        DropdownMenuItem(
                            text = { Text("Delete file & history") },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.DeleteSweep,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDeleteFileAndRecord()
                            },
                        )
                    }
                }
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        bytes >= gb -> "%.1f GB".format(bytes / gb)
        bytes >= mb -> "%.1f MB".format(bytes / mb)
        bytes >= kb -> "%.0f KB".format(bytes / kb)
        else -> "$bytes B"
    }
}
