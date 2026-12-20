package app.cuttle.feature.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import app.cuttle.core.database.entity.MediaPlatform
import app.cuttle.core.designsystem.component.BubbleButton
import app.cuttle.core.designsystem.component.BubbleButtonStyle
import app.cuttle.core.designsystem.theme.CuttleBorderWidth
import app.cuttle.core.designsystem.theme.CuttleShapeTokens
import app.cuttle.core.designsystem.theme.CuttleSpacing
import app.cuttle.core.designsystem.theme.CuttleTheme

/**
 * Clears the Room download history log and offers an optional toggle to also
 * remove the downloaded media files from device storage via MediaStoreManager.
 */
@Composable
fun ClearHistoryDialog(
    scopedPlatform: MediaPlatform? = null,
    onDismiss: () -> Unit,
    onConfirm: (deleteMediaFiles: Boolean) -> Unit,
) {
    var deleteMediaFiles by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = CuttleShapeTokens.Dialog,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(CuttleBorderWidth.Crisp, CuttleTheme.colors.border),
        ) {
            Column(
                modifier = Modifier.padding(CuttleSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(CuttleSpacing.md),
            ) {
                Text(
                    text = if (scopedPlatform == null) {
                        "Clear download history?"
                    } else {
                        "Clear ${scopedPlatform.displayName} history?"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = "Removes saved records from Cuttle’s local Room database.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CuttleTheme.colors.inkMuted,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = deleteMediaFiles,
                        onCheckedChange = { deleteMediaFiles = it },
                    )
                    Text(
                        text = "Also delete media files via MediaStore",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(CuttleSpacing.sm),
                ) {
                    BubbleButton(
                        onClick = onDismiss,
                        style = BubbleButtonStyle.OUTLINED,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Cancel")
                    }
                    BubbleButton(
                        onClick = { onConfirm(deleteMediaFiles) },
                        style = BubbleButtonStyle.CORAL,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Clear")
                    }
                }
            }
        }
    }
}
