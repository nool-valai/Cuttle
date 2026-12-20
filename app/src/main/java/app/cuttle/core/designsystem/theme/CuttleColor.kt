package app.cuttle.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Aquatic Pop-Art palette tokens.
 *
 * Light mode  = "Reef Pop"    (airy seafoam canvas, deep navy ink borders, flat cyan/coral/navy accents)
 * Dark mode   = "Abyssal Pop" (deep trench navy canvas, crisp reef-blue borders, calm cyan/coral pops)
 */
object CuttlePalette {
    // --- Reef Pop (Light) ---
    val ReefCanvas = Color(0xFFF2FAFB)
    val ReefSurface = Color(0xFFFFFFFF)
    val ReefSurfaceWell = Color(0xFFE1F2F6)
    val ReefSurfaceElevated = Color(0xFFFAFEFF)
    val ReefInk = Color(0xFF0A1D33)
    val ReefInkMuted = Color(0xFF425B75)
    val ReefBorder = Color(0xFF0A1D33)
    val ReefBorderSubtle = Color(0xFF9AC0CF)

    val ReefCyan = Color(0xFF00B4D8)
    val ReefCyanPressed = Color(0xFF0096B4)
    val ReefOnCyan = Color(0xFF041626)

    val ReefCoral = Color(0xFFFF5E5B)
    val ReefCoralPressed = Color(0xFFE54845)
    val ReefOnCoral = Color(0xFFFFFFFF)

    val ReefNavy = Color(0xFF0D2C54)
    val ReefNavyPressed = Color(0xFF081F3D)
    val ReefOnNavy = Color(0xFFFFFFFF)

    val ReefSeafoam = Color(0xFF2EC4B6)
    val ReefWarning = Color(0xFFFF9F1C)
    val ReefError = Color(0xFFD9383A)

    // Transatlantic frosted tint (Reef Pop)
    val ReefGlassShaderTint = Color(0xA6FFFFFF)      // ~65% alpha over live AGSL/blur backdrop
    val ReefGlassFallbackTint = Color(0xE8F7FDFF)    // ~91% alpha crisp translucent fallback
    val ReefGlassRimHighlight = Color(0xCCFFFFFF)

    // --- Abyssal Pop (Dark) ---
    val AbyssCanvas = Color(0xFF061321)
    val AbyssSurface = Color(0xFF0C2138)
    val AbyssSurfaceWell = Color(0xFF122C47)
    val AbyssSurfaceElevated = Color(0xFF153252)
    val AbyssInk = Color(0xFFEBF7FB)
    val AbyssInkMuted = Color(0xFF92B3C9)
    val AbyssBorder = Color(0xFF2E638C)
    val AbyssBorderStrong = Color(0xFF8BE5F4)

    val AbyssCyan = Color(0xFF29D9F5)
    val AbyssCyanPressed = Color(0xFF17BBD6)
    val AbyssOnCyan = Color(0xFF031524)

    val AbyssCoral = Color(0xFFFF6F6B)
    val AbyssCoralPressed = Color(0xFFE45753)
    val AbyssOnCoral = Color(0xFF210707)

    val AbyssNavy = Color(0xFF2D5E8E)
    val AbyssNavyPressed = Color(0xFF224A72)
    val AbyssOnNavy = Color(0xFFF2FAFF)

    val AbyssSeafoam = Color(0xFF42DFCF)
    val AbyssWarning = Color(0xFFFFB547)
    val AbyssError = Color(0xFFFF666B)

    // Transatlantic frosted tint (Abyssal Pop)
    val AbyssGlassShaderTint = Color(0xAD0B2036)     // ~68% alpha over live AGSL/blur backdrop
    val AbyssGlassFallbackTint = Color(0xEA0C2239)   // ~92% alpha crisp translucent fallback
    val AbyssGlassRimHighlight = Color(0x4D9AEBF8)
}

internal val ReefPopColorScheme: ColorScheme = lightColorScheme(
    primary = CuttlePalette.ReefCyan,
    onPrimary = CuttlePalette.ReefOnCyan,
    primaryContainer = Color(0xFFC2F0FA),
    onPrimaryContainer = CuttlePalette.ReefInk,
    secondary = CuttlePalette.ReefCoral,
    onSecondary = CuttlePalette.ReefOnCoral,
    secondaryContainer = Color(0xFFFFDDDC),
    onSecondaryContainer = Color(0xFF4A0A09),
    tertiary = CuttlePalette.ReefNavy,
    onTertiary = CuttlePalette.ReefOnNavy,
    tertiaryContainer = Color(0xFFD6E4F5),
    onTertiaryContainer = CuttlePalette.ReefNavy,
    background = CuttlePalette.ReefCanvas,
    onBackground = CuttlePalette.ReefInk,
    surface = CuttlePalette.ReefSurface,
    onSurface = CuttlePalette.ReefInk,
    surfaceVariant = CuttlePalette.ReefSurfaceWell,
    onSurfaceVariant = CuttlePalette.ReefInkMuted,
    outline = CuttlePalette.ReefBorder,
    outlineVariant = CuttlePalette.ReefBorderSubtle,
    error = CuttlePalette.ReefError,
    onError = Color.White,
)

internal val AbyssalPopColorScheme: ColorScheme = darkColorScheme(
    primary = CuttlePalette.AbyssCyan,
    onPrimary = CuttlePalette.AbyssOnCyan,
    primaryContainer = Color(0xFF0E495C),
    onPrimaryContainer = Color(0xFFBDF4FF),
    secondary = CuttlePalette.AbyssCoral,
    onSecondary = CuttlePalette.AbyssOnCoral,
    secondaryContainer = Color(0xFF5A2123),
    onSecondaryContainer = Color(0xFFFFDAD8),
    tertiary = CuttlePalette.AbyssNavy,
    onTertiary = CuttlePalette.AbyssOnNavy,
    tertiaryContainer = Color(0xFF1A3A5C),
    onTertiaryContainer = Color(0xFFD4E9FF),
    background = CuttlePalette.AbyssCanvas,
    onBackground = CuttlePalette.AbyssInk,
    surface = CuttlePalette.AbyssSurface,
    onSurface = CuttlePalette.AbyssInk,
    surfaceVariant = CuttlePalette.AbyssSurfaceWell,
    onSurfaceVariant = CuttlePalette.AbyssInkMuted,
    outline = CuttlePalette.AbyssBorder,
    outlineVariant = Color(0xFF1B3C59),
    error = CuttlePalette.AbyssError,
    onError = Color(0xFF2B070A),
)
