package app.cuttle.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import app.cuttle.core.device.DeviceCapabilities
import app.cuttle.core.device.DeviceTier

enum class ThemeMode {
    SYSTEM,
    REEF_LIGHT,
    ABYSSAL_DARK,
}

@Composable
fun CuttleTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    deviceCapabilities: DeviceCapabilities = LocalDeviceCapabilities.current,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.REEF_LIGHT -> false
        ThemeMode.ABYSSAL_DARK -> true
    }

    val colorScheme = if (useDark) AbyssalPopColorScheme else ReefPopColorScheme
    val extendedColors = if (useDark) AbyssExtendedColors else ReefExtendedColors

    CompositionLocalProvider(
        LocalCuttleColors provides extendedColors,
        LocalDeviceCapabilities provides deviceCapabilities,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CuttleTypography,
            shapes = CuttleShapes,
            content = content,
        )
    }
}

object CuttleTheme {
    val colors: CuttleExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalCuttleColors.current

    val device: DeviceCapabilities
        @Composable
        @ReadOnlyComposable
        get() = LocalDeviceCapabilities.current

    val tier: DeviceTier
        @Composable
        @ReadOnlyComposable
        get() = LocalDeviceCapabilities.current.tier
}
