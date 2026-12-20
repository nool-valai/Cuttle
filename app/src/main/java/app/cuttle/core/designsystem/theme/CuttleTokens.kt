package app.cuttle.core.designsystem.theme

import androidx.compose.runtime.staticCompositionLocalOf
import app.cuttle.core.device.DeviceCapabilities
import app.cuttle.core.device.DeviceTier

/**
 * Effective active rendering tier (combines startup [DeviceTier] detection with any
 * live override selected in Settings).
 */
val LocalDeviceTier = staticCompositionLocalOf { DeviceTier.STANDARD_TRANSLUCENT }

val LocalDeviceCapabilities = staticCompositionLocalOf {
    DeviceCapabilities(
        tier = DeviceTier.STANDARD_TRANSLUCENT,
        sdkInt = 26,
        totalRamMb = 0L,
        isLowRamDevice = true,
        recommendedBlurRadiusDp = 0f,
    )
}
