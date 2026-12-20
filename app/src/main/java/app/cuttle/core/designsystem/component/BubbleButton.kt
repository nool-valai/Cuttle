package app.cuttle.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.cuttle.core.designsystem.theme.CuttleBorderWidth
import app.cuttle.core.designsystem.theme.CuttleMotion
import app.cuttle.core.designsystem.theme.CuttlePalette
import app.cuttle.core.designsystem.theme.CuttleShapeTokens
import app.cuttle.core.designsystem.theme.CuttleTheme

enum class BubbleButtonStyle {
    /** Flat pop cyan — primary CTA (e.g., Extract, Download). */
    CYAN,

    /** Bold pop coral — destructive or urgent action (e.g., Clear History, Stop). */
    CORAL,

    /** Deep navy anchor — secondary high-contrast action (e.g., Download All). */
    NAVY,

    /** Clean outlined pill — neutral/cancel actions. */
    OUTLINED,
}

/**
 * Tactile pill-shaped "Bubble Button" for Cuttle's Aquatic Pop-Art system.
 *
 * Features:
 * - Spring press scale (`CuttleMotion.bubblePressSpring()`)
 * - Crisp 1.5dp pop-art border
 * - Solid hard-edge offset lip that compresses flat on press
 * - Subtle haptic tap on click
 */
@Composable
fun BubbleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: BubbleButtonStyle = BubbleButtonStyle.CYAN,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
    minHeight: Dp = 48.dp,
    borderWidth: Dp = CuttleBorderWidth.Crisp,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable RowScope.() -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val isDark = CuttleTheme.colors.isDark
    val borderColor = if (enabled) CuttleTheme.colors.border else CuttleTheme.colors.borderSubtle
    val shadowColor = if (enabled) CuttleTheme.colors.popShadow else Color.Transparent

    val targetContainer = when {
        !enabled -> CuttleTheme.colors.surfaceWell
        style == BubbleButtonStyle.CYAN && isPressed ->
            if (isDark) CuttlePalette.AbyssCyanPressed else CuttlePalette.ReefCyanPressed
        style == BubbleButtonStyle.CYAN -> MaterialTheme.colorScheme.primary
        style == BubbleButtonStyle.CORAL && isPressed ->
            if (isDark) CuttlePalette.AbyssCoralPressed else CuttlePalette.ReefCoralPressed
        style == BubbleButtonStyle.CORAL -> MaterialTheme.colorScheme.secondary
        style == BubbleButtonStyle.NAVY && isPressed ->
            if (isDark) CuttlePalette.AbyssNavyPressed else CuttlePalette.ReefNavyPressed
        style == BubbleButtonStyle.NAVY -> MaterialTheme.colorScheme.tertiary
        isPressed -> CuttleTheme.colors.surfaceWell
        else -> MaterialTheme.colorScheme.surface
    }

    val contentColor = when {
        !enabled -> CuttleTheme.colors.inkMuted
        style == BubbleButtonStyle.CYAN -> MaterialTheme.colorScheme.onPrimary
        style == BubbleButtonStyle.CORAL -> MaterialTheme.colorScheme.onSecondary
        style == BubbleButtonStyle.NAVY -> MaterialTheme.colorScheme.onTertiary
        else -> MaterialTheme.colorScheme.onSurface
    }

    val containerColor by animateColorAsState(
        targetValue = targetContainer,
        animationSpec = CuttleMotion.chipPopSpring(),
        label = "bubble_bg",
    )

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !isLoading) {
            CuttleMotion.BUBBLE_PRESSED_SCALE
        } else {
            CuttleMotion.BUBBLE_RELEASED_SCALE
        },
        animationSpec = CuttleMotion.bubblePressSpring(),
        label = "bubble_scale",
    )

    val shadowDepth by animateDpAsState(
        targetValue = when {
            !enabled -> 0.dp
            isPressed || isLoading -> 1.dp
            else -> CuttleMotion.BUBBLE_SHADOW_OFFSET_DP.dp
        },
        animationSpec = CuttleMotion.bubblePressSpring(),
        label = "bubble_shadow",
    )

    val pressOffsetY = (CuttleMotion.BUBBLE_SHADOW_OFFSET_DP.dp - shadowDepth).coerceAtLeast(0.dp)

    Box(
        modifier = modifier
            .padding(bottom = CuttleMotion.BUBBLE_SHADOW_OFFSET_DP.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .drawBehind {
                if (enabled) {
                    val lipPx = CuttleMotion.BUBBLE_SHADOW_OFFSET_DP.dp.toPx()
                    val corner = CornerRadius(size.height / 2f, size.height / 2f)
                    drawRoundRect(
                        color = shadowColor,
                        topLeft = Offset(0f, lipPx),
                        size = size,
                        cornerRadius = corner,
                    )
                }
            },
    ) {
        Surface(
            onClick = {
                if (!isLoading) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            },
            enabled = enabled && !isLoading,
            shape = CuttleShapeTokens.Pill,
            color = containerColor,
            contentColor = contentColor,
            border = BorderStroke(borderWidth, borderColor),
            interactionSource = interactionSource,
            modifier = Modifier
                .offset(y = pressOffsetY)
                .defaultMinSize(minHeight = minHeight)
                .semantics { role = Role.Button },
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                ProvideTextStyle(MaterialTheme.typography.labelLarge) {
                    Row(
                        modifier = Modifier.padding(contentPadding),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = contentColor,
                            )
                        }
                        content()
                    }
                }
            }
        }
    }
}
