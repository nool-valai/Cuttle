package app.cuttle.feature.download

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.cuttle.core.database.entity.MediaType
import app.cuttle.core.designsystem.component.BubbleButton
import app.cuttle.core.designsystem.component.BubbleButtonStyle
import app.cuttle.core.designsystem.component.PopChip
import app.cuttle.core.designsystem.component.TransatlanticSurface
import app.cuttle.core.designsystem.theme.CuttleShapeTokens
import app.cuttle.core.designsystem.theme.CuttleSpacing
import app.cuttle.core.designsystem.theme.CuttleTheme

/**
 * Seal-style quick format picker rendered inside a frosted Transatlantic View sheet.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FormatPickerSheet(
    url: String,
    onDismiss: () -> Unit,
    onConfirmDownload: (MediaType, String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedType by remember { mutableStateOf(MediaType.VIDEO) }
    val presets = remember(selectedType) {
        when (selectedType) {
            MediaType.VIDEO -> listOf("Best MP4", "1080p MP4", "720p MP4", "480p WebM")
            MediaType.AUDIO -> listOf("MP3 320k", "M4A Best", "OPUS 160k", "FLAC")
            MediaType.IMAGE, MediaType.CAROUSEL -> listOf("Original JPG", "Original PNG", "All Carousel Items")
        }
    }
    var selectedPreset by remember(selectedType) { mutableStateOf(presets.first()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null,
    ) {
        TransatlanticSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            shape = CuttleShapeTokens.Sheet,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(CuttleSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(CuttleSpacing.lg),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Quick Format Picker", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = url,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CuttleTheme.colors.inkMuted,
                        maxLines = 1,
                    )
                }

                // Video / Audio / Image selector chips
                Row(horizontalArrangement = Arrangement.spacedBy(CuttleSpacing.sm)) {
                    listOf(MediaType.VIDEO, MediaType.AUDIO, MediaType.IMAGE).forEach { type ->
                        PopChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                        ) {
                            Text(type.label)
                        }
                    }
                }

                // Format / Resolution presets
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CuttleSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(CuttleSpacing.sm),
                ) {
                    presets.forEach { preset ->
                        PopChip(
                            selected = selectedPreset == preset,
                            onClick = { selectedPreset = preset },
                            selectedContainerColor = MaterialTheme.colorScheme.tertiary,
                            selectedContentColor = MaterialTheme.colorScheme.onTertiary,
                        ) {
                            Text(preset)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(CuttleSpacing.sm)) {
                    BubbleButton(
                        onClick = onDismiss,
                        style = BubbleButtonStyle.OUTLINED,
                    ) {
                        Text("Cancel")
                    }
                    BubbleButton(
                        onClick = { onConfirmDownload(selectedType, selectedPreset) },
                        style = BubbleButtonStyle.CYAN,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Download")
                    }
                }
            }
        }
    }
}
