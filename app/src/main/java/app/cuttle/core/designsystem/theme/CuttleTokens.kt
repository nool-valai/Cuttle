package app.cuttle.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import app.cuttle.core.device.DeviceCapabilities
import app.cuttle.core.device.DeviceTier

/**
 * Extended semantic tokens beyond Material 3 ColorScheme for the Aquatic Pop-Art system.
 */
@Immutable
data class CuttleExtendedColors(
    val isDark: Boolean,
    val border: Color,
    val borderStrong: Color,
    val borderSubtle: Color,
    val surfaceWell: Color,
    val surfaceElevated: Color,
    val inkMuted: Color,
    val popShadow: Color,
    val success: Color,
    val warning: Color,
    val glassShaderTint: Color,
    val glassFallbackTint: Color,
    val glassRimHighlight: Color,
)

internal val ReefExtendedColors = CuttleExtendedColors(
    isDark = false,
    border = CuttlePalette.ReefBorder,
    borderStrong = CuttlePalette.ReefBorder,
    borderSubtle = CuttlePalette.ReefBorderSubtle,
    surfaceWell = CuttlePalette.ReefSurfaceWell,
    surfaceElevated = CuttlePalette.ReefSurfaceElevated,
    inkMuted = CuttlePalette.ReefInkMuted,
    popShadow = CuttlePalette.ReefInk,
    success = CuttlePalette.ReefSeafoam,
    warning = CuttlePalette.ReefWarning,
    glassShaderTint = CuttlePalette.ReefGlassShaderTint,
    glassFallbackTint = CuttlePalette.ReefGlassFallbackTint,
    glassRimHighlight = CuttlePalette.ReefGlassRimHighlight,
)

internal val AbyssExtendedColors = CuttleExtendedColors(
    isDark = true,
    border = CuttlePalette.AbyssBorder,
    borderStrong = CuttlePalette.AbyssBorderStrong,
    borderSubtle = Color(0xFF1A3C58),
    surfaceWell = CuttlePalette.AbyssSurfaceWell,
    surfaceElevated = CuttlePalette.AbyssSurfaceElevated,
    inkMuted = CuttlePalette.AbyssInkMuted,
    popShadow = Color(0xFF020912),
    success = CuttlePalette.AbyssSeafoam,
    warning = CuttlePalette.AbyssWarning,
    glassShaderTint = CuttlePalette.AbyssGlassShaderTint,
    glassFallbackTint = CuttlePalette.AbyssGlassFallbackTint,
    glassRimHighlight = CuttlePalette.AbyssGlassRimHighlight,
)

val LocalCuttleColors = staticCompositionLocalOf { ReefExtendedColors }

val LocalDeviceCapabilities = staticCompositionLocalOf {
    DeviceCapabilities(
        tier = DeviceTier.STANDARD_TRANSLUCENT,
        sdkInt = 26,
        totalRamMb = 0L,
        isLowRamDevice = true,
        recommendedBlurRadiusDp = 0f,
    )
}
