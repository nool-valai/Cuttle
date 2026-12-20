package app.cuttle.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import app.cuttle.core.designsystem.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultVideoPreset: String = "1080p MP4",
    val defaultAudioPreset: String = "MP3 320k",
    val anonymousByDefault: Boolean = true,
    val wifiOnlyDownloads: Boolean = false,
)

@Singleton
class CuttlePreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_VIDEO_PRESET = stringPreferencesKey("default_video_preset")
        val DEFAULT_AUDIO_PRESET = stringPreferencesKey("default_audio_preset")
        val ANONYMOUS_BY_DEFAULT = booleanPreferencesKey("anonymous_by_default")
        val WIFI_ONLY_DOWNLOADS = booleanPreferencesKey("wifi_only_downloads")
    }

    val preferencesFlow: Flow<UserPreferences> = dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            defaultVideoPreset = prefs[Keys.DEFAULT_VIDEO_PRESET] ?: "1080p MP4",
            defaultAudioPreset = prefs[Keys.DEFAULT_AUDIO_PRESET] ?: "MP3 320k",
            anonymousByDefault = prefs[Keys.ANONYMOUS_BY_DEFAULT] ?: true,
            wifiOnlyDownloads = prefs[Keys.WIFI_ONLY_DOWNLOADS] ?: false,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDefaultVideoPreset(preset: String) {
        dataStore.edit { it[Keys.DEFAULT_VIDEO_PRESET] = preset }
    }

    suspend fun setDefaultAudioPreset(preset: String) {
        dataStore.edit { it[Keys.DEFAULT_AUDIO_PRESET] = preset }
    }

    suspend fun setWifiOnlyDownloads(enabled: Boolean) {
        dataStore.edit { it[Keys.WIFI_ONLY_DOWNLOADS] = enabled }
    }
}
