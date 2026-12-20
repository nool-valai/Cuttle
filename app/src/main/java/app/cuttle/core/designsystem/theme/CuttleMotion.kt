package app.cuttle.core.designsystem.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring

/**
 * Tactile spring physics constants for BubbleButtons, chips, and floating sheets.
 */
object CuttleMotion {
    /** Snappy, buoyant press-down/release spring for BubbleButtons. */
    fun <T> bubblePressSpring() = spring<T>(
        dampingRatio = 0.58f,
        stiffness = Spring.StiffnessMediumLow,
    )

    /** Quick, crisp detent for pop chips & toggles. */
    fun <T> chipPopSpring() = spring<T>(
        dampingRatio = 0.7f,
        stiffness = Spring.StiffnessMedium,
    )

    /** Calm, damped settle for bottom sheets and adaptive panes. */
    fun <T> sheetSettleSpring() = spring<T>(
        dampingRatio = 0.85f,
        stiffness = Spring.StiffnessLow,
    )

    const val BUBBLE_PRESSED_SCALE = 0.94f
    const val BUBBLE_RELEASED_SCALE = 1.0f
    const val BUBBLE_SHADOW_OFFSET_DP = 3f
}
