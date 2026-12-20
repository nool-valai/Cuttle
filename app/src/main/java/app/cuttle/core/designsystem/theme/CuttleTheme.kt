package app.cuttle.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext
import app.cuttle.core.device.DeviceCapabilities
import app.cuttle.core.device.DeviceTier

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    ;

    companion object {
        fun fromStored(value: String?): ThemeMode = when (value) {
            LIGHT.name, "REEF_POP", "REEF_LIGHT" -> LIGHT
            DARK.name, "ABYSSAL_POP", "ABYSSAL_DARK" -> DARK
            else -> SYSTEM
        }
    }
}

enum class GlassTierOverride(val label: String) {
    AUTO("Auto"),
    HIGH_SHADER("Subtle Blur"),
    STANDARD_TRANSLUCENT("Standard"),
    ;

    fun resolveTier(detected: DeviceTier): DeviceTier = when (this) {
        AUTO -> detected
        HIGH_SHADER -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            DeviceTier.HIGH_SHADER
        } else {
            DeviceTier.STANDARD_TRANSLUCENT
        }
        STANDARD_TRANSLUCENT -> DeviceTier.STANDARD_TRANSLUCENT
    }
}

@Composable
fun CuttleTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    glassTierOverride: GlassTierOverride = GlassTierOverride.AUTO,
    deviceCapabilities: DeviceCapabilities = LocalDeviceCapabilities.current,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        useDark -> CuttleDarkColorScheme
        else -> CuttleLightColorScheme
    }

    val effectiveTier = glassTierOverride.resolveTier(deviceCapabilities.tier)
    val effectiveCapabilities = deviceCapabilities.copy(
        tier = effectiveTier,
        recommendedBlurRadiusDp = if (effectiveTier == DeviceTier.HIGH_SHADER) 16f else 0f,
    )

    CompositionLocalProvider(
        LocalDeviceTier provides effectiveTier,
        LocalDeviceCapabilities provides effectiveCapabilities,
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
    val device: DeviceCapabilities
        @Composable
        @ReadOnlyComposable
        get() = LocalDeviceCapabilities.current

    val tier: DeviceTier
        @Composable
        @ReadOnlyComposable
        get() = LocalDeviceTier.current
}
