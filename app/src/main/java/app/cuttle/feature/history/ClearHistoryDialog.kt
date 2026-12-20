package app.cuttle.feature.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import app.cuttle.core.database.entity.MediaPlatform
import app.cuttle.core.designsystem.theme.CuttleRadius
import app.cuttle.core.designsystem.theme.CuttleSpacing

/**
 * Standard Material 3 AlertDialog for clearing download history with an optional
 * toggle to also delete the underlying media files via MediaStore.
 */
@Composable
fun ClearHistoryDialog(
    scopedPlatform: MediaPlatform? = null,
    onDismiss: () -> Unit,
    onConfirm: (deleteMediaFiles: Boolean) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    var deleteMediaFiles by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = CuttleRadius.Dialog,
        icon = { Icon(Icons.Outlined.DeleteSweep, contentDescription = null) },
        title = {
            Text(
                text = if (scopedPlatform == null) {
                    "Clear download history?"
                } else {
                    "Clear ${scopedPlatform.displayName} history?"
                },
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(CuttleSpacing.md)) {
                Text(
                    text = "This removes saved records from Cuttle’s local database.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(CuttleRadius.Input)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            deleteMediaFiles = !deleteMediaFiles
                        }
                        .padding(vertical = CuttleSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = deleteMediaFiles,
                        onCheckedChange = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            deleteMediaFiles = it
                        },
                    )
                    Text(
                        text = "Also delete media files from device storage",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onConfirm(deleteMediaFiles)
                },
                shape = CuttleRadius.Pill,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                Text("Clear")
            }
        },
    )
}
