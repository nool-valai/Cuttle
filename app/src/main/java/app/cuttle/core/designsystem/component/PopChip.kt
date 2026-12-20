package app.cuttle.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import app.cuttle.core.designsystem.theme.CuttleBorderWidth
import app.cuttle.core.designsystem.theme.CuttleMotion
import app.cuttle.core.designsystem.theme.CuttleShapeTokens
import app.cuttle.core.designsystem.theme.CuttleTheme

/**
 * Crisp 1.5dp bordered pop-art chip for format presets (Video/Audio/Image)
 * and platform filters (YouTube, TikTok, Instagram, X, Pinterest).
 */
@Composable
fun PopChip(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedContainerColor: Color = MaterialTheme.colorScheme.primary,
    selectedContentColor: Color = MaterialTheme.colorScheme.onPrimary,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val containerColor by animateColorAsState(
        targetValue = when {
            !enabled -> CuttleTheme.colors.surfaceWell.copy(alpha = 0.6f)
            selected -> selectedContainerColor
            else -> MaterialTheme.colorScheme.surface
        },
        animationSpec = CuttleMotion.chipPopSpring(),
        label = "pop_chip_bg",
    )

    val contentColor by animateColorAsState(
        targetValue = when {
            !enabled -> CuttleTheme.colors.inkMuted
            selected -> selectedContentColor
            else -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = CuttleMotion.chipPopSpring(),
        label = "pop_chip_fg",
    )

    val borderColor = when {
        !enabled -> CuttleTheme.colors.borderSubtle
        selected -> CuttleTheme.colors.borderStrong
        else -> CuttleTheme.colors.border
    }

    val scale by animateFloatAsState(
        targetValue = if (selected) 1.02f else 1f,
        animationSpec = CuttleMotion.chipPopSpring(),
        label = "pop_chip_scale",
    )

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CuttleShapeTokens.Chip,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(CuttleBorderWidth.Crisp, borderColor),
        modifier = modifier
            .defaultMinSize(minHeight = 36.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            ProvideTextStyle(MaterialTheme.typography.labelMedium) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                    content = content,
                )
            }
        }
    }
}
