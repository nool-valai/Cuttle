package app.cuttle.feature.download

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.cuttle.core.designsystem.component.BubbleButton
import app.cuttle.core.designsystem.component.BubbleButtonStyle
import app.cuttle.core.designsystem.component.TransatlanticSurface
import app.cuttle.core.designsystem.theme.CuttleShapeTokens
import app.cuttle.core.designsystem.theme.CuttleSpacing
import app.cuttle.data.extractor.ExtractedPlaylist
import app.cuttle.data.extractor.PlaylistEntryPreview

/**
 * Playlist Scanner sheet allowing either "Download All" or checkbox selection
 * of specific items.
 */
@Composable
fun PlaylistScannerSheet(
    playlist: ExtractedPlaylist,
    onDismiss: () -> Unit,
    onDownloadSelected: (entries: List<PlaylistEntryPreview>, downloadAll: Boolean) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val selectedIds = remember(playlist) {
        mutableStateListOf<Int>().apply { addAll(playlist.entries.map { it.index }) }
    }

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
                verticalArrangement = Arrangement.spacedBy(CuttleSpacing.md),
            ) {
                Text(playlist.title, style = MaterialTheme.typography.headlineSmall)
                Text(
                    "${selectedIds.size} of ${playlist.entries.size} selected",
                    style = MaterialTheme.typography.labelMedium,
                )

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(CuttleSpacing.xs),
                ) {
                    items(playlist.entries, key = { it.index }) { entry ->
                        val checked = entry.index in selectedIds
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    if (isChecked) selectedIds.add(entry.index) else selectedIds.remove(entry.index)
                                },
                            )
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(CuttleSpacing.sm)) {
                    BubbleButton(
                        onClick = { onDownloadSelected(playlist.entries, true) },
                        style = BubbleButtonStyle.NAVY,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Download All")
                    }
                    BubbleButton(
                        onClick = {
                            val chosen = playlist.entries.filter { it.index in selectedIds }
                            onDownloadSelected(chosen, false)
                        },
                        style = BubbleButtonStyle.CYAN,
                        enabled = selectedIds.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Download (${selectedIds.size})")
                    }
                }
            }
        }
    }
}
