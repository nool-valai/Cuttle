package app.cuttle.feature.download

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.cuttle.core.database.entity.MediaType
import app.cuttle.core.designsystem.theme.CuttleRadius
import app.cuttle.core.designsystem.theme.CuttleSpacing
import app.cuttle.core.designsystem.theme.tabular
import app.cuttle.data.extractor.ExtractedMedia
import app.cuttle.data.extractor.MediaFormatOption
import coil3.compose.AsyncImage

/**
 * Seal-style Material 3 ModalBottomSheet for quick format and resolution selection.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FormatPickerSheet(
    media: ExtractedMedia,
    initialMediaType: MediaType? = null,
    initialPreset: String? = null,
    onDismiss: () -> Unit,
    onConfirmDownload: (MediaType, String, MediaFormatOption?) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )

    val availableTypes = remember(media) {
        if (media.imageUrls.isNotEmpty()) {
            listOf(if (media.imageUrls.size > 1) MediaType.CAROUSEL else MediaType.IMAGE)
        } else {
            listOf(MediaType.VIDEO, MediaType.AUDIO)
        }
    }

    var selectedType by remember(media, initialMediaType) {
        val preferred = initialMediaType?.takeIf { it in availableTypes } ?: availableTypes.first()
        mutableStateOf(preferred)
    }

    val presetLabels = remember(selectedType, media) {
        when (selectedType) {
            MediaType.VIDEO -> listOf("Best MP4", "1080p MP4", "720p MP4", "480p WebM")
            MediaType.AUDIO -> listOf("MP3 320k", "M4A Best", "OPUS 160k", "FLAC")
            MediaType.CAROUSEL -> listOf("All ${media.imageUrls.size} Images (JPG)", "Cover Image Only")
            MediaType.IMAGE -> listOf("Original Image")
        }
    }

    var selectedPreset by remember(selectedType, media, initialPreset) {
        val preferred = initialPreset?.takeIf { it in presetLabels } ?: presetLabels.first()
        mutableStateOf(preferred)
    }
    var selectedFormat by remember(selectedType, media) { mutableStateOf<MediaFormatOption?>(null) }

    val streamChips = remember(selectedType, media) {
        when (selectedType) {
            MediaType.VIDEO -> media.formats.filter { it.hasVideo }.distinctBy { it.label }.take(6)
            MediaType.AUDIO -> media.formats.filter { it.hasAudio && !it.hasVideo }.distinctBy { it.label }.take(6)
            else -> emptyList()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = CuttleRadius.Sheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
                .navigationBarsPadding()
                .padding(horizontal = CuttleSpacing.xl)
                .padding(bottom = CuttleSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(CuttleSpacing.lg),
        ) {
            // Compact media preview header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CuttleSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(112.dp)
                        .aspectRatio(16f / 9f)
                        .clip(CuttleRadius.Thumbnail)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!media.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = media.thumbnailUrl,
                            contentDescription = media.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize(),
                        )
                    } else {
                        Icon(
                            imageVector = if (media.imageUrls.isNotEmpty()) Icons.Outlined.Image else Icons.Outlined.Videocam,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    media.durationSeconds?.let { seconds ->
                        Surface(
                            color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.72f),
                            shape = CuttleRadius.Badge,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(CuttleSpacing.xs),
                        ) {
                            Text(
                                text = formatDuration(seconds),
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = MaterialTheme.colorScheme.inverseOnSurface,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(CuttleSpacing.xs),
                ) {
                    SelectionContainer {
                        Text(
                            text = media.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    val meta = buildList {
                        add(media.platform.displayName)
                        media.author?.let(::add)
                        if (media.usedAuthCookies) add("Session")
                    }.joinToString(" · ")
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // Segmented Video / Audio toggle
            if (availableTypes.size > 1) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    availableTypes.forEachIndexed { index, type ->
                        SegmentedButton(
                            selected = selectedType == type,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedType = type
                            },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = availableTypes.size,
                            ),
                            icon = {
                                SegmentedButtonDefaults.Icon(active = selectedType == type) {
                                    Icon(
                                        imageVector = if (type == MediaType.AUDIO) {
                                            Icons.Outlined.AudioFile
                                        } else {
                                            Icons.Outlined.Videocam
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            },
                        ) {
                            Text(type.label)
                        }
                    }
                }
            }

            // Preset FilterChip grid
            Column(verticalArrangement = Arrangement.spacedBy(CuttleSpacing.sm)) {
                Text(
                    text = "Preset",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CuttleSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(CuttleSpacing.xs),
                ) {
                    presetLabels.forEach { preset ->
                        FilterChip(
                            selected = selectedFormat == null && selectedPreset == preset,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedFormat = null
                                selectedPreset = preset
                            },
                            label = { Text(preset, style = MaterialTheme.typography.labelLarge.tabular()) },
                        )
                    }
                }
            }

            // Detected stream FilterChips
            if (streamChips.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(CuttleSpacing.sm)) {
                    Text(
                        text = "Detected streams",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(CuttleSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(CuttleSpacing.xs),
                    ) {
                        streamChips.forEach { fmt ->
                            val chipLabel = buildString {
                                append(fmt.label)
                                fmt.fileSizeBytes?.let { append(" · ${formatCompactSize(it)}") }
                            }
                            FilterChip(
                                selected = selectedFormat?.formatId == fmt.formatId,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedFormat = fmt
                                    selectedPreset = fmt.label
                                },
                                label = { Text(chipLabel, style = MaterialTheme.typography.labelMedium.tabular()) },
                            )
                        }
                    }
                }
            }

            // Full-width primary Download CTA
            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    val effectiveType = if (selectedType == MediaType.CAROUSEL && selectedPreset.contains("Cover")) {
                        MediaType.IMAGE
                    } else {
                        selectedType
                    }
                    onConfirmDownload(effectiveType, selectedPreset, selectedFormat)
                },
                shape = CuttleRadius.Pill,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Download,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(CuttleSpacing.sm))
                Text("Download")
            }
        }
    }
}

internal fun formatDuration(totalSeconds: Long): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

private fun formatCompactSize(bytes: Long): String {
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
