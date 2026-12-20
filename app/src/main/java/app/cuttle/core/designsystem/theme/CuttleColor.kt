package app.cuttle.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Fallback Material 3 palettes used on Android < 12 or when Dynamic Color is disabled.
 *
 * Strictly adheres to:
 * - One cool-slate grey family (zero mixed warm/cool greys)
 * - One locked primary accent (calm slate-blue `#2563EB` light / `#93C5FD` dark)
 * - Complete M3 tonal surface container elevation ladder
 */
internal val CuttleLightColorScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF1D5FA7),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6E4F7),
    onPrimaryContainer = Color(0xFF0A284B),
    secondary = Color(0xFF4F5D6E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDDE5EF),
    onSecondaryContainer = Color(0xFF14202E),
    tertiary = Color(0xFF3E5673),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD8E4F2),
    onTertiaryContainer = Color(0xFF112338),
    background = Color(0xFFF7F9FC),
    onBackground = Color(0xFF161A20),
    surface = Color(0xFFF7F9FC),
    onSurface = Color(0xFF161A20),
    surfaceVariant = Color(0xFFE1E6EE),
    onSurfaceVariant = Color(0xFF47505C),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F4F9),
    surfaceContainer = Color(0xFFEBEEF4),
    surfaceContainerHigh = Color(0xFFE4E8F0),
    surfaceContainerHighest = Color(0xFFDDE2EB),
    outline = Color(0xFF727B88),
    outlineVariant = Color(0xFFC5CCD6),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

internal val CuttleDarkColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFF93C5FD),
    onPrimary = Color(0xFF062C56),
    primaryContainer = Color(0xFF154375),
    onPrimaryContainer = Color(0xFFD6E7FF),
    secondary = Color(0xFFB4C1D1),
    onSecondary = Color(0xFF202C3A),
    secondaryContainer = Color(0xFF364352),
    onSecondaryContainer = Color(0xFFD4E0EE),
    tertiary = Color(0xFFA8C0DC),
    onTertiary = Color(0xFF162C44),
    tertiaryContainer = Color(0xFF2D435C),
    onTertiaryContainer = Color(0xFFD3E3F7),
    background = Color(0xFF101318),
    onBackground = Color(0xFFE3E7EE),
    surface = Color(0xFF101318),
    onSurface = Color(0xFFE3E7EE),
    surfaceVariant = Color(0xFF404854),
    onSurfaceVariant = Color(0xFFBFC7D4),
    surfaceContainerLowest = Color(0xFF0B0E12),
    surfaceContainerLow = Color(0xFF171B21),
    surfaceContainer = Color(0xFF1C2027),
    surfaceContainerHigh = Color(0xFF252A32),
    surfaceContainerHighest = Color(0xFF2F353F),
    outline = Color(0xFF88919E),
    outlineVariant = Color(0xFF3E4652),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)
