package app.cuttle.feature.history

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.cuttle.core.database.entity.MediaPlatform
import app.cuttle.core.designsystem.component.BubbleButton
import app.cuttle.core.designsystem.component.BubbleButtonStyle
import app.cuttle.core.designsystem.component.PopChip
import app.cuttle.core.designsystem.theme.CuttleSpacing
import app.cuttle.core.designsystem.theme.CuttleTheme

/**
 * Native Room-backed History pane with platform filter chips and Clear History trigger.
 */
@Composable
fun HistoryPane(
    modifier: Modifier = Modifier,
    onClearHistory: (deleteMediaFiles: Boolean, platform: MediaPlatform?) -> Unit = { _, _ -> },
) {
    var selectedPlatform by remember { mutableStateOf<MediaPlatform?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CuttleSpacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("History", style = MaterialTheme.typography.headlineMedium)
            BubbleButton(
                onClick = { showClearDialog = true },
                style = BubbleButtonStyle.CORAL,
            ) {
                Text("Clear")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(CuttleSpacing.sm),
        ) {
            PopChip(
                selected = selectedPlatform == null,
                onClick = { selectedPlatform = null },
            ) {
                Text("All")
            }
            listOf(
                MediaPlatform.YOUTUBE,
                MediaPlatform.TIKTOK,
                MediaPlatform.INSTAGRAM,
                MediaPlatform.TWITTER_X,
                MediaPlatform.PINTEREST,
            ).forEach { platform ->
                PopChip(
                    selected = selectedPlatform == platform,
                    onClick = { selectedPlatform = platform },
                ) {
                    Text(platform.displayName)
                }
            }
        }

        Text(
            text = "No downloads yet${selectedPlatform?.let { " for ${it.displayName}" }.orEmpty()}.",
            style = MaterialTheme.typography.bodyMedium,
            color = CuttleTheme.colors.inkMuted,
        )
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
