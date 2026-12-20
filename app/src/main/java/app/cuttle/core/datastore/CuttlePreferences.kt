package app.cuttle.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import app.cuttle.core.database.entity.MediaType
import app.cuttle.core.designsystem.theme.GlassTierOverride
import app.cuttle.core.designsystem.theme.ThemeMode
import app.cuttle.core.device.DeviceTier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

enum class VideoResolutionPreset(val label: String, val pickerLabel: String) {
    BEST("Best", "Best MP4"),
    P1080("1080p", "1080p MP4"),
    P720("720p", "720p MP4"),
    P480("480p", "480p WebM"),
}

enum class AudioFormatPreset(val label: String, val pickerLabel: String) {
    MP3("MP3", "MP3 320k"),
    M4A("M4A", "M4A Best"),
    FLAC("FLAC", "FLAC"),
}

enum class YtDlpChannel(val label: String) {
    STABLE("Stable"),
    NIGHTLY("Nightly"),
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColorEnabled: Boolean = true,
    val glassTierOverride: GlassTierOverride = GlassTierOverride.AUTO,
    val preferredMediaType: MediaType = MediaType.VIDEO,
    val preferredVideoResolution: VideoResolutionPreset = VideoResolutionPreset.P1080,
    val preferredAudioFormat: AudioFormatPreset = AudioFormatPreset.MP3,
    val rememberLastPickerSelection: Boolean = false,
    val lastPickerMediaType: MediaType? = null,
    val lastPickerPreset: String? = null,
    /** Explicit user choice (1..3), or null to follow [DeviceTier] default. */
    val concurrencyLimitOverride: Int? = null,
    val ytDlpChannel: YtDlpChannel = YtDlpChannel.STABLE,
    val ytDlpInstalledVersion: String? = null,
    val ytDlpLastUpdatedEpochMs: Long? = null,
    val anonymousByDefault: Boolean = true,
    val wifiOnlyDownloads: Boolean = false,
) {
    fun effectiveConcurrencyLimit(detectedTier: DeviceTier): Int =
        (concurrencyLimitOverride ?: defaultConcurrencyFor(detectedTier)).coerceIn(1, 3)

    val defaultVideoPreset: String
        get() = preferredVideoResolution.pickerLabel

    val defaultAudioPreset: String
        get() = preferredAudioFormat.pickerLabel

    companion object {
        fun defaultConcurrencyFor(tier: DeviceTier): Int = when (tier) {
            DeviceTier.HIGH_SHADER -> 2
            DeviceTier.STANDARD_TRANSLUCENT -> 1
        }
    }
}

@Singleton
class CuttlePreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR_ENABLED = booleanPreferencesKey("dynamic_color_enabled")
        val GLASS_TIER_OVERRIDE = stringPreferencesKey("glass_tier_override")
        val PREFERRED_MEDIA_TYPE = stringPreferencesKey("preferred_media_type")
        val PREFERRED_VIDEO_RES = stringPreferencesKey("preferred_video_resolution")
        val PREFERRED_AUDIO_FMT = stringPreferencesKey("preferred_audio_format")
        val REMEMBER_LAST_PICKER = booleanPreferencesKey("remember_last_picker_selection")
        val LAST_PICKER_MEDIA_TYPE = stringPreferencesKey("last_picker_media_type")
        val LAST_PICKER_PRESET = stringPreferencesKey("last_picker_preset")
        val CONCURRENCY_LIMIT = intPreferencesKey("concurrency_limit")
        val YTDLP_CHANNEL = stringPreferencesKey("ytdlp_channel")
        val YTDLP_VERSION = stringPreferencesKey("ytdlp_installed_version")
        val YTDLP_LAST_UPDATED_MS = longPreferencesKey("ytdlp_last_updated_epoch_ms")
        val ANONYMOUS_BY_DEFAULT = booleanPreferencesKey("anonymous_by_default")
        val WIFI_ONLY_DOWNLOADS = booleanPreferencesKey("wifi_only_downloads")
    }

    val preferencesFlow: Flow<UserPreferences> = dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = ThemeMode.fromStored(prefs[Keys.THEME_MODE]),
            dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR_ENABLED] ?: true,
            glassTierOverride = prefs[Keys.GLASS_TIER_OVERRIDE]
                ?.let { runCatching { GlassTierOverride.valueOf(it) }.getOrNull() }
                ?: GlassTierOverride.AUTO,
            preferredMediaType = prefs[Keys.PREFERRED_MEDIA_TYPE]
                ?.let { runCatching { MediaType.valueOf(it) }.getOrNull() }
                ?.takeIf { it == MediaType.VIDEO || it == MediaType.AUDIO }
                ?: MediaType.VIDEO,
            preferredVideoResolution = prefs[Keys.PREFERRED_VIDEO_RES]
                ?.let { runCatching { VideoResolutionPreset.valueOf(it) }.getOrNull() }
                ?: VideoResolutionPreset.P1080,
            preferredAudioFormat = prefs[Keys.PREFERRED_AUDIO_FMT]
                ?.let { runCatching { AudioFormatPreset.valueOf(it) }.getOrNull() }
                ?: AudioFormatPreset.MP3,
            rememberLastPickerSelection = prefs[Keys.REMEMBER_LAST_PICKER] ?: false,
            lastPickerMediaType = prefs[Keys.LAST_PICKER_MEDIA_TYPE]
                ?.let { runCatching { MediaType.valueOf(it) }.getOrNull() },
            lastPickerPreset = prefs[Keys.LAST_PICKER_PRESET],
            concurrencyLimitOverride = prefs[Keys.CONCURRENCY_LIMIT]?.coerceIn(1, 3),
            ytDlpChannel = prefs[Keys.YTDLP_CHANNEL]
                ?.let { runCatching { YtDlpChannel.valueOf(it) }.getOrNull() }
                ?: YtDlpChannel.STABLE,
            ytDlpInstalledVersion = prefs[Keys.YTDLP_VERSION],
            ytDlpLastUpdatedEpochMs = prefs[Keys.YTDLP_LAST_UPDATED_MS],
            anonymousByDefault = prefs[Keys.ANONYMOUS_BY_DEFAULT] ?: true,
            wifiOnlyDownloads = prefs[Keys.WIFI_ONLY_DOWNLOADS] ?: false,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColorEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.DYNAMIC_COLOR_ENABLED] = enabled }
    }

    suspend fun setGlassTierOverride(override: GlassTierOverride) {
        dataStore.edit { it[Keys.GLASS_TIER_OVERRIDE] = override.name }
    }

    suspend fun setPreferredMediaType(type: MediaType) {
        val safe = if (type == MediaType.AUDIO) MediaType.AUDIO else MediaType.VIDEO
        dataStore.edit { it[Keys.PREFERRED_MEDIA_TYPE] = safe.name }
    }

    suspend fun setPreferredVideoResolution(preset: VideoResolutionPreset) {
        dataStore.edit { it[Keys.PREFERRED_VIDEO_RES] = preset.name }
    }

    suspend fun setPreferredAudioFormat(preset: AudioFormatPreset) {
        dataStore.edit { it[Keys.PREFERRED_AUDIO_FMT] = preset.name }
    }

    suspend fun setRememberLastPickerSelection(enabled: Boolean) {
        dataStore.edit { it[Keys.REMEMBER_LAST_PICKER] = enabled }
    }

    suspend fun recordLastPickerSelection(type: MediaType, preset: String) {
        dataStore.edit {
            it[Keys.LAST_PICKER_MEDIA_TYPE] = type.name
            it[Keys.LAST_PICKER_PRESET] = preset
        }
    }

    suspend fun setConcurrencyLimit(limit: Int) {
        dataStore.edit { it[Keys.CONCURRENCY_LIMIT] = limit.coerceIn(1, 3) }
    }

    suspend fun setYtDlpChannel(channel: YtDlpChannel) {
        dataStore.edit { it[Keys.YTDLP_CHANNEL] = channel.name }
    }

    suspend fun setYtDlpUpdateInfo(version: String?, updatedAtEpochMs: Long?) {
        dataStore.edit {
            if (!version.isNullOrBlank()) {
                it[Keys.YTDLP_VERSION] = version
            }
            if (updatedAtEpochMs != null) {
                it[Keys.YTDLP_LAST_UPDATED_MS] = updatedAtEpochMs
            }
        }
    }

    suspend fun setWifiOnlyDownloads(enabled: Boolean) {
        dataStore.edit { it[Keys.WIFI_ONLY_DOWNLOADS] = enabled }
    }
}
