package app.cuttle.feature.settings

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import app.cuttle.core.database.entity.AuthCookieEntity
import app.cuttle.core.database.entity.MediaPlatform
import app.cuttle.core.database.entity.MediaType
import app.cuttle.core.datastore.AudioFormatPreset
import app.cuttle.core.datastore.UserPreferences
import app.cuttle.core.datastore.VideoResolutionPreset
import app.cuttle.core.datastore.YtDlpChannel
import app.cuttle.core.designsystem.theme.CuttleRadius
import app.cuttle.core.designsystem.theme.CuttleSpacing
import app.cuttle.core.designsystem.theme.CuttleTheme
import app.cuttle.core.designsystem.theme.GlassTierOverride
import app.cuttle.core.designsystem.theme.ThemeMode
import app.cuttle.core.designsystem.theme.tabular
import app.cuttle.core.device.DeviceCapabilities
import app.cuttle.data.extractor.ExtractorInitState
import java.text.DateFormat
import java.util.Date

private val SUPPORTED_COOKIE_PLATFORMS = listOf(
    MediaPlatform.YOUTUBE,
    MediaPlatform.INSTAGRAM,
    MediaPlatform.TWITTER_X,
    MediaPlatform.TIKTOK,
    MediaPlatform.PINTEREST,
)

/**
 * Structured Material 3 Settings screen with tonal preference groups, native switches,
 * segmented controls, FilterChips, and >= 48dp touch targets.
 *
 * Adapts cleanly from single-column on phones to a centered `960.dp` max-width
 * two-column grid on tablets and foldables.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    activeCookies: List<AuthCookieEntity>,
    deviceCapabilities: DeviceCapabilities,
    ytDlpInitState: ExtractorInitState,
    ytDlpUpdateState: YtDlpUpdateUiState,
    onSelectTheme: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectGlassOverride: (GlassTierOverride) -> Unit,
    onSelectPreferredMediaType: (MediaType) -> Unit,
    onSelectVideoResolution: (VideoResolutionPreset) -> Unit,
    onSelectAudioFormat: (AudioFormatPreset) -> Unit,
    onToggleRememberLastPicker: (Boolean) -> Unit,
    onSelectConcurrency: (Int) -> Unit,
    onToggleWifiOnly: (Boolean) -> Unit,
    onSelectYtDlpChannel: (YtDlpChannel) -> Unit,
    onUpdateYtDlp: (YtDlpChannel) -> Unit,
    onClearPlatformCookies: (MediaPlatform) -> Unit,
    onClearAllCookies: () -> Unit,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true,
) {
    val haptics = LocalHapticFeedback.current
    val activeByPlatform = remember(activeCookies) {
        activeCookies.groupBy { it.platform }
    }
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 960.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            val useTwoColumns = maxWidth >= 680.dp

            val appearanceSection: @Composable () -> Unit = {
                PreferenceGroupCard(title = "Appearance & Dynamic Color") {
                    PreferenceSwitchRow(
                        title = "Dynamic Color",
                        subtitle = if (supportsDynamicColor) {
                            "Adapt palette from your system wallpaper"
                        } else {
                            "Requires Android 12 or higher"
                        },
                        checked = preferences.dynamicColorEnabled && supportsDynamicColor,
                        enabled = supportsDynamicColor,
                        onCheckedChange = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleDynamicColor(it)
                        },
                    )

                    SectionDivider()

                    Text("Theme", style = MaterialTheme.typography.titleSmall)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = preferences.themeMode == mode,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTheme(mode)
                                },
                                shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                            ) {
                                Text(mode.label)
                            }
                        }
                    }

                    SectionDivider()

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Surface Rendering", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Detected: ${deviceCapabilities.tier.name} · Active: ${CuttleTheme.tier.name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        GlassTierOverride.entries.forEachIndexed { index, override ->
                            SegmentedButton(
                                selected = preferences.glassTierOverride == override,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectGlassOverride(override)
                                },
                                shape = SegmentedButtonDefaults.itemShape(index, GlassTierOverride.entries.size),
                            ) {
                                Text(override.label)
                            }
                        }
                    }
                }
            }

            val downloadsSection: @Composable () -> Unit = {
                val effectiveConcurrency = preferences.effectiveConcurrencyLimit(deviceCapabilities.tier)
                val recommended = UserPreferences.defaultConcurrencyFor(deviceCapabilities.tier)

                PreferenceGroupCard(title = "Downloads & Formats") {
                    Text("Default Media Type", style = MaterialTheme.typography.titleSmall)
                    val types = listOf(MediaType.VIDEO, MediaType.AUDIO)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        types.forEachIndexed { index, type ->
                            SegmentedButton(
                                selected = preferences.preferredMediaType == type,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectPreferredMediaType(type)
                                },
                                shape = SegmentedButtonDefaults.itemShape(index, types.size),
                            ) {
                                Text(type.label)
                            }
                        }
                    }

                    Text("Video Resolution", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(CuttleSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(CuttleSpacing.xs),
                    ) {
                        VideoResolutionPreset.entries.forEach { res ->
                            FilterChip(
                                selected = preferences.preferredVideoResolution == res,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectVideoResolution(res)
                                },
                                label = { Text(res.label, style = MaterialTheme.typography.labelLarge.tabular()) },
                            )
                        }
                    }

                    Text("Audio Format", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(CuttleSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(CuttleSpacing.xs),
                    ) {
                        AudioFormatPreset.entries.forEach { fmt ->
                            FilterChip(
                                selected = preferences.preferredAudioFormat == fmt,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectAudioFormat(fmt)
                                },
                                label = { Text(fmt.label) },
                            )
                        }
                    }

                    SectionDivider()

                    PreferenceSwitchRow(
                        title = "Remember last-used picker selection",
                        subtitle = "Reuse your most recent format choice in the picker sheet",
                        checked = preferences.rememberLastPickerSelection,
                        onCheckedChange = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleRememberLastPicker(it)
                        },
                    )

                    SectionDivider()

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Simultaneous Downloads", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Recommended for this device: $recommended",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    val limits = listOf(1, 2, 3)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        limits.forEachIndexed { index, count ->
                            SegmentedButton(
                                selected = effectiveConcurrency == count,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectConcurrency(count)
                                },
                                shape = SegmentedButtonDefaults.itemShape(index, limits.size),
                            ) {
                                Text("$count", style = MaterialTheme.typography.labelLarge.tabular())
                            }
                        }
                    }

                    SectionDivider()

                    PreferenceSwitchRow(
                        title = "Wi-Fi only downloads",
                        subtitle = "Pause queued jobs on metered mobile connections",
                        checked = preferences.wifiOnlyDownloads,
                        onCheckedChange = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleWifiOnly(it)
                        },
                    )
                }
            }

            val cookiesSection: @Composable () -> Unit = {
                PreferenceGroupCard(
                    title = "Cookies & Authentication",
                    subtitle = "Extractions run anonymously by default. Session cookies are saved locally only after you opt in for auth or age-gated links.",
                ) {
                    SUPPORTED_COOKIE_PLATFORMS.forEachIndexed { index, platform ->
                        val savedForPlatform = activeByPlatform[platform].orEmpty()
                        val hasCookies = savedForPlatform.isNotEmpty()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(platform.displayName, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = if (hasCookies) {
                                        "Saved · ${savedForPlatform.joinToString { it.domain }}"
                                    } else {
                                        "Anonymous"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (hasCookies) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                            TextButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onClearPlatformCookies(platform)
                                },
                                enabled = hasCookies,
                            ) {
                                Text("Remove")
                            }
                        }
                        if (index < SUPPORTED_COOKIE_PLATFORMS.lastIndex) {
                            SectionDivider()
                        }
                    }

                    Spacer(Modifier.height(CuttleSpacing.xs))
                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onClearAllCookies()
                        },
                        enabled = activeCookies.isNotEmpty(),
                        shape = CuttleRadius.Pill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Text("Remove All Cookies")
                    }
                }
            }

            val runtimeSection: @Composable () -> Unit = {
                val versionLabel = preferences.ytDlpInstalledVersion ?: when (ytDlpInitState) {
                    ExtractorInitState.Initializing -> "Initializing…"
                    ExtractorInitState.Ready -> "Installed"
                    is ExtractorInitState.Failed -> "Unavailable"
                    ExtractorInitState.Idle -> "Not initialized"
                }
                val lastUpdatedText = preferences.ytDlpLastUpdatedEpochMs?.let { epoch ->
                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(epoch))
                } ?: "Never checked"

                PreferenceGroupCard(title = "About & Runtime") {
                    SelectionContainer {
                        Column(verticalArrangement = Arrangement.spacedBy(CuttleSpacing.sm)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("yt-dlp version", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(versionLabel, style = MaterialTheme.typography.bodyMedium.tabular())
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Last updated", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(lastUpdatedText, style = MaterialTheme.typography.bodyMedium.tabular())
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Device", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "API ${deviceCapabilities.sdkInt} · ${deviceCapabilities.totalRamMb} MB RAM",
                                    style = MaterialTheme.typography.bodyMedium.tabular(),
                                )
                            }
                        }
                    }

                    SectionDivider()

                    Text("Update Channel", style = MaterialTheme.typography.titleSmall)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        YtDlpChannel.entries.forEachIndexed { index, channel ->
                            SegmentedButton(
                                selected = preferences.ytDlpChannel == channel,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectYtDlpChannel(channel)
                                },
                                shape = SegmentedButtonDefaults.itemShape(index, YtDlpChannel.entries.size),
                            ) {
                                Text(channel.label)
                            }
                        }
                    }

                    val isUpdating = ytDlpUpdateState is YtDlpUpdateUiState.Updating
                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onUpdateYtDlp(preferences.ytDlpChannel)
                        },
                        enabled = !isUpdating,
                        shape = CuttleRadius.Pill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        if (isUpdating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(CuttleSpacing.sm))
                            Text("Updating yt-dlp…")
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.SystemUpdateAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(CuttleSpacing.sm))
                            Text("Update yt-dlp")
                        }
                    }

                    when (ytDlpUpdateState) {
                        is YtDlpUpdateUiState.Done -> Text(
                            text = "Updated cleanly${ytDlpUpdateState.version?.let { " to $it" }.orEmpty()}.",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        is YtDlpUpdateUiState.AlreadyUpToDate -> Text(
                            text = "Already up to date${ytDlpUpdateState.version?.let { " ($it)" }.orEmpty()}.",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        is YtDlpUpdateUiState.Error -> Text(
                            text = ytDlpUpdateState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        else -> Unit
                    }

                    if (ytDlpInitState is ExtractorInitState.Failed) {
                        Text(
                            text = "Engine error: ${ytDlpInitState.message}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = CuttleSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(CuttleSpacing.lg),
            ) {
                if (showHeader) {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                if (useTwoColumns) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(CuttleSpacing.lg),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(CuttleSpacing.lg),
                        ) {
                            appearanceSection()
                            runtimeSection()
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(CuttleSpacing.lg),
                        ) {
                            downloadsSection()
                            cookiesSection()
                        }
                    }
                } else {
                    appearanceSection()
                    downloadsSection()
                    cookiesSection()
                    runtimeSection()
                }
            }
        }
    }
}

@Composable
private fun PreferenceGroupCard(
    title: String,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(CuttleSpacing.sm)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = CuttleSpacing.xs),
        )
        Surface(
            shape = CuttleRadius.Group,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(CuttleSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(CuttleSpacing.md),
            ) {
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                content()
            }
        }
    }
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = CuttleSpacing.md),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun SectionDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
}
