package app.cuttle.feature.download

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.cuttle.core.database.entity.MediaType
import app.cuttle.core.designsystem.theme.CuttleRadius
import app.cuttle.core.designsystem.theme.CuttleSpacing
import app.cuttle.core.designsystem.theme.tabular
import app.cuttle.data.extractor.ExtractedPlaylist
import app.cuttle.data.extractor.PlaylistEntryPreview
import coil3.compose.AsyncImage

/**
 * Clean Material 3 Playlist Scanner bottom sheet with 16:9 thumbnails, duration badges,
 * native M3 checkboxes, and a sticky bottom action bar.
 */
@Composable
fun PlaylistScannerSheet(
    playlist: ExtractedPlaylist,
    onDismiss: () -> Unit,
    onDownloadSelected: (
        entries: List<PlaylistEntryPreview>,
        downloadAll: Boolean,
        mediaType: MediaType,
        preset: String,
    ) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val selectedIds = remember(playlist) {
        mutableStateListOf<Int>().apply { addAll(playlist.entries.map { it.index }) }
    }
    var mediaType by remember { mutableStateOf(MediaType.VIDEO) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = CuttleRadius.Sheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CuttleSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(CuttleSpacing.md),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(CuttleSpacing.xs)) {
                    Text(
                        text = playlist.title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${playlist.platform.displayName} · ${selectedIds.size} of ${playlist.entries.size} selected",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row {
                            TextButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedIds.clear()
                                    selectedIds.addAll(playlist.entries.map { it.index })
                                },
                            ) { Text("All") }
                            TextButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedIds.clear()
                                },
                            ) { Text("None") }
                        }
                    }
                }

                // Batch Video / Audio segmented control
                val batchTypes = listOf(MediaType.VIDEO to "Video · 1080p", MediaType.AUDIO to "Audio · MP3")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    batchTypes.forEachIndexed { idx, (type, label) ->
                        SegmentedButton(
                            selected = mediaType == type,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                mediaType = type
                            },
                            shape = SegmentedButtonDefaults.itemShape(idx, batchTypes.size),
                        ) {
                            Text(label)
                        }
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(top = CuttleSpacing.md),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )

            // Selectable entry rows
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
            ) {
                items(playlist.entries, key = { it.index }) { entry ->
                    val checked = entry.index in selectedIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (checked) selectedIds.remove(entry.index) else selectedIds.add(entry.index)
                            }
                            .padding(horizontal = CuttleSpacing.lg, vertical = CuttleSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(CuttleSpacing.md),
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isChecked ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (isChecked) selectedIds.add(entry.index) else selectedIds.remove(entry.index)
                            },
                        )

                        Box(
                            modifier = Modifier
                                .width(88.dp)
                                .aspectRatio(16f / 9f)
                                .clip(CuttleRadius.Thumbnail)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (!entry.thumbnailUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = entry.thumbnailUrl,
                                    contentDescription = entry.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.matchParentSize(),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Videocam,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            entry.durationSeconds?.let { sec ->
                                Surface(
                                    color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.72f),
                                    shape = CuttleRadius.Badge,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(CuttleSpacing.xs),
                                ) {
                                    Text(
                                        text = formatDuration(sec),
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = MaterialTheme.colorScheme.inverseOnSurface,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val subtitle = listOfNotNull(
                                "#${entry.index}",
                                entry.author,
                            ).joinToString(" · ")
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // Sticky bottom action bar
            val preset = if (mediaType == MediaType.AUDIO) "MP3 320k" else "1080p MP4"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CuttleSpacing.xl, vertical = CuttleSpacing.lg),
                horizontalArrangement = Arrangement.spacedBy(CuttleSpacing.md),
            ) {
                OutlinedButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDownloadSelected(playlist.entries, true, mediaType, preset)
                    },
                    shape = CuttleRadius.Pill,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text("Download All")
                }
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        val chosen = playlist.entries.filter { it.index in selectedIds }
                        onDownloadSelected(chosen, false, mediaType, preset)
                    },
                    enabled = selectedIds.isNotEmpty(),
                    shape = CuttleRadius.Pill,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text("Download (${selectedIds.size})", style = MaterialTheme.typography.labelLarge.tabular())
                }
            }
        }
    }
}
