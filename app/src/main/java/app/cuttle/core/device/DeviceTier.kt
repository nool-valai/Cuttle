package app.cuttle.core.device

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.compose.runtime.Immutable

/**
 * Classifies the host device once at app startup so visual effects scale gracefully.
 *
 * - [HIGH_SHADER]: API 33+ (Tiramisu) non-low-RAM device with >= 6 GB total memory.
 *   Enables lightweight AGSL frosted-glass shaders and real-time RenderEffect blur
 *   inside `TransatlanticSurface` floating docks and sheets.
 * - [STANDARD_TRANSLUCENT]: Older API (26–32) or lower-RAM devices.
 *   Renders crisp 1.5dp borders over calibrated translucent surfaces with zero shader allocation.
 */
enum class DeviceTier {
    HIGH_SHADER,
    STANDARD_TRANSLUCENT;

    @get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.TIRAMISU)
    val supportsAgslGlass: Boolean
        get() = this == HIGH_SHADER && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
}

@Immutable
data class DeviceCapabilities(
    val tier: DeviceTier,
    val sdkInt: Int,
    val totalRamMb: Long,
    val isLowRamDevice: Boolean,
    val recommendedBlurRadiusDp: Float,
)

object DeviceTierDetector {
    private const val HIGH_RAM_THRESHOLD_BYTES = 5_500L * 1024L * 1024L // ~6 GB nominal (accounts for kernel reserve)

    fun detect(context: Context): DeviceCapabilities {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memoryInfo)

        val totalRamBytes = memoryInfo.totalMem
        val totalRamMb = totalRamBytes / (1024L * 1024L)
        val isLowRam = activityManager?.isLowRamDevice ?: true

        val isHighTier = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !isLowRam &&
            totalRamBytes >= HIGH_RAM_THRESHOLD_BYTES

        val tier = if (isHighTier) DeviceTier.HIGH_SHADER else DeviceTier.STANDARD_TRANSLUCENT

        return DeviceCapabilities(
            tier = tier,
            sdkInt = Build.VERSION.SDK_INT,
            totalRamMb = totalRamMb,
            isLowRamDevice = isLowRam,
            recommendedBlurRadiusDp = when (tier) {
                DeviceTier.HIGH_SHADER -> 20f
                DeviceTier.STANDARD_TRANSLUCENT -> 0f
            },
        )
    }
}
