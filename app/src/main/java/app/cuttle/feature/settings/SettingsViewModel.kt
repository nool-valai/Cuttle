package app.cuttle.feature.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cuttle.core.database.dao.AuthCookieDao
import app.cuttle.core.database.entity.AuthCookieEntity
import app.cuttle.core.database.entity.MediaPlatform
import app.cuttle.core.database.entity.MediaType
import app.cuttle.core.datastore.AudioFormatPreset
import app.cuttle.core.datastore.CuttlePreferences
import app.cuttle.core.datastore.UserPreferences
import app.cuttle.core.datastore.VideoResolutionPreset
import app.cuttle.core.datastore.YtDlpChannel
import app.cuttle.core.designsystem.theme.GlassTierOverride
import app.cuttle.core.designsystem.theme.ThemeMode
import app.cuttle.core.device.DeviceCapabilities
import app.cuttle.data.extractor.CookieStoreBridge
import app.cuttle.data.extractor.ExtractorInitState
import app.cuttle.data.extractor.YtDlpExtractor
import com.yausername.youtubedl_android.YoutubeDL
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

sealed interface YtDlpUpdateUiState {
    data object Idle : YtDlpUpdateUiState
    data object Updating : YtDlpUpdateUiState
    data class Done(val version: String?) : YtDlpUpdateUiState
    data class AlreadyUpToDate(val version: String?) : YtDlpUpdateUiState
    data class Error(val message: String) : YtDlpUpdateUiState
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val preferences: CuttlePreferences,
    private val authCookieDao: AuthCookieDao,
    private val cookieStoreBridge: CookieStoreBridge,
    val deviceCapabilities: DeviceCapabilities,
    private val ytDlpExtractor: YtDlpExtractor,
) : ViewModel() {

    val userPreferences: StateFlow<UserPreferences> = preferences.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    val activeCookies: StateFlow<List<AuthCookieEntity>> = authCookieDao.observeActive()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val ytDlpInitState: StateFlow<ExtractorInitState> = ytDlpExtractor.initState

    private val _updateState = MutableStateFlow<YtDlpUpdateUiState>(YtDlpUpdateUiState.Idle)
    val updateState: StateFlow<YtDlpUpdateUiState> = _updateState.asStateFlow()

    init {
        refreshInstalledYtDlpVersion()
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setDynamicColorEnabled(enabled) }
    }

    fun setGlassTierOverride(override: GlassTierOverride) {
        viewModelScope.launch { preferences.setGlassTierOverride(override) }
    }

    fun setPreferredMediaType(type: MediaType) {
        viewModelScope.launch { preferences.setPreferredMediaType(type) }
    }

    fun setPreferredVideoResolution(preset: VideoResolutionPreset) {
        viewModelScope.launch { preferences.setPreferredVideoResolution(preset) }
    }

    fun setPreferredAudioFormat(preset: AudioFormatPreset) {
        viewModelScope.launch { preferences.setPreferredAudioFormat(preset) }
    }

    fun setRememberLastPickerSelection(enabled: Boolean) {
        viewModelScope.launch { preferences.setRememberLastPickerSelection(enabled) }
    }

    fun setConcurrencyLimit(limit: Int) {
        viewModelScope.launch { preferences.setConcurrencyLimit(limit) }
    }

    fun setYtDlpChannel(channel: YtDlpChannel) {
        viewModelScope.launch {
            preferences.setYtDlpChannel(channel)
            if (_updateState.value !is YtDlpUpdateUiState.Updating) {
                _updateState.value = YtDlpUpdateUiState.Idle
            }
        }
    }

    fun setWifiOnlyDownloads(enabled: Boolean) {
        viewModelScope.launch { preferences.setWifiOnlyDownloads(enabled) }
    }

    fun updateYtDlp(channel: YtDlpChannel = userPreferences.value.ytDlpChannel) {
        if (_updateState.value is YtDlpUpdateUiState.Updating) return
        _updateState.value = YtDlpUpdateUiState.Updating

        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    check(ytDlpExtractor.ensureInitialized()) {
                        (ytDlpExtractor.initState.value as? ExtractorInitState.Failed)?.message
                            ?: "yt-dlp runtime is not ready."
                    }
                    val updateChannel = when (channel) {
                        YtDlpChannel.STABLE -> YoutubeDL.UpdateChannel.STABLE
                        YtDlpChannel.NIGHTLY -> YoutubeDL.UpdateChannel.NIGHTLY
                    }
                    val status = YoutubeDL.getInstance().updateYoutubeDL(appContext, updateChannel)
                    val version = runCatching { YoutubeDL.getInstance().version(appContext) }.getOrNull()
                    status to version
                }
            }

            outcome.fold(
                onSuccess = { (status, version) ->
                    val now = System.currentTimeMillis()
                    preferences.setYtDlpUpdateInfo(version = version, updatedAtEpochMs = now)
                    _updateState.value = when (status) {
                        YoutubeDL.UpdateStatus.DONE -> YtDlpUpdateUiState.Done(version)
                        YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> YtDlpUpdateUiState.AlreadyUpToDate(version)
                        null -> YtDlpUpdateUiState.Error("Updater returned no status.")
                    }
                },
                onFailure = { error ->
                    _updateState.value = YtDlpUpdateUiState.Error(
                        error.message ?: "Failed to update yt-dlp.",
                    )
                },
            )
        }
    }

    fun clearCookiesForPlatform(platform: MediaPlatform) {
        viewModelScope.launch { cookieStoreBridge.clearCookiesForPlatform(platform) }
    }

    fun clearAllCookies() {
        viewModelScope.launch { cookieStoreBridge.clearAllCookies() }
    }

    private fun refreshInstalledYtDlpVersion() {
        viewModelScope.launch(Dispatchers.IO) {
            if (!ytDlpExtractor.ensureInitialized()) return@launch
            val version = runCatching { YoutubeDL.getInstance().version(appContext) }.getOrNull()
            if (!version.isNullOrBlank()) {
                preferences.setYtDlpUpdateInfo(version = version, updatedAtEpochMs = null)
            }
        }
    }
}
