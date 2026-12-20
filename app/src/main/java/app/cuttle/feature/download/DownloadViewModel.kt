package app.cuttle.feature.download

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import app.cuttle.core.database.dao.DownloadDao
import app.cuttle.core.database.dao.PlaylistBatchDao
import app.cuttle.core.database.entity.DownloadEntity
import app.cuttle.core.database.entity.DownloadStatus
import app.cuttle.core.database.entity.MediaPlatform
import app.cuttle.core.database.entity.MediaType
import app.cuttle.core.database.entity.PlaylistBatchEntity
import app.cuttle.core.datastore.CuttlePreferences
import app.cuttle.data.download.DownloadWorker
import app.cuttle.data.extractor.CookieStoreBridge
import app.cuttle.data.extractor.ExtractedMedia
import app.cuttle.data.extractor.ExtractedPlaylist
import app.cuttle.data.extractor.ExtractionResult
import app.cuttle.data.extractor.ExtractorRepository
import app.cuttle.data.extractor.MediaFormatOption
import app.cuttle.data.extractor.PlaylistEntryPreview
import app.cuttle.data.extractor.YtDlpExtractor
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject

sealed interface ExtractionUiState {
    data object Idle : ExtractionUiState
    data class Probing(val url: String) : ExtractionUiState
    data class FormatPicker(val media: ExtractedMedia) : ExtractionUiState
    data class PlaylistScanner(val playlist: ExtractedPlaylist) : ExtractionUiState
    data class AuthPrompt(
        val platform: MediaPlatform,
        val url: String,
        val domain: String,
        val reason: String,
    ) : ExtractionUiState
    data class Error(val message: String) : ExtractionUiState
}

@HiltViewModel
class DownloadViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val extractorRepository: ExtractorRepository,
    private val cookieStoreBridge: CookieStoreBridge,
    private val downloadDao: DownloadDao,
    private val playlistBatchDao: PlaylistBatchDao,
    private val preferences: CuttlePreferences,
    private val ytDlpExtractor: YtDlpExtractor,
    private val json: Json,
) : ViewModel() {

    private val workManager = WorkManager.getInstance(context)

    private val _urlInput = MutableStateFlow("")
    val urlInput: StateFlow<String> = _urlInput.asStateFlow()

    private val _uiState = MutableStateFlow<ExtractionUiState>(ExtractionUiState.Idle)
    val uiState: StateFlow<ExtractionUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    val ytDlpInitState = ytDlpExtractor.initState

    val activeQueue: StateFlow<List<DownloadEntity>> = downloadDao.observeActiveQueue()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playlistBatches: StateFlow<List<PlaylistBatchEntity>> = playlistBatchDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun updateUrlInput(value: String) {
        _urlInput.value = value
    }

    fun clearUrlInput() {
        _urlInput.value = ""
        if (_uiState.value is ExtractionUiState.Error) {
            _uiState.value = ExtractionUiState.Idle
        }
    }

    fun dismissModal() {
        _uiState.value = ExtractionUiState.Idle
    }

    fun handleSharedUrl(sharedText: String) {
        val extractedUrl = extractFirstUrl(sharedText) ?: return
        _urlInput.value = extractedUrl
        probeUrl(extractedUrl, allowStoredCookies = false)
    }

    fun probeUrl(
        rawUrl: String = _urlInput.value,
        allowStoredCookies: Boolean = false,
    ) {
        val target = extractFirstUrl(rawUrl) ?: rawUrl.trim()
        if (target.isBlank()) {
            _uiState.value = ExtractionUiState.Error("Paste a supported media or playlist link first.")
            return
        }
        _urlInput.value = target
        _uiState.value = ExtractionUiState.Probing(target)

        viewModelScope.launch {
            when (val result = extractorRepository.probe(target, allowStoredCookies)) {
                is ExtractionResult.SingleMedia ->
                    _uiState.value = ExtractionUiState.FormatPicker(result.media)

                is ExtractionResult.Playlist ->
                    _uiState.value = ExtractionUiState.PlaylistScanner(result.playlist)

                is ExtractionResult.AuthRequired ->
                    _uiState.value = ExtractionUiState.AuthPrompt(
                        platform = result.platform,
                        url = result.url,
                        domain = result.domain,
                        reason = result.reason,
                    )

                is ExtractionResult.Error ->
                    _uiState.value = ExtractionUiState.Error(result.error.message)
            }
        }
    }

    fun onCookiesCaptured(
        platform: MediaPlatform,
        domain: String,
        urlToRetry: String,
        netscapePayload: String,
    ) {
        viewModelScope.launch {
            cookieStoreBridge.saveNetscapeCookies(domain, platform, netscapePayload)
            _messages.emit("Saved isolated session cookie for $domain. Retrying…")
            probeUrl(urlToRetry, allowStoredCookies = true)
        }
    }

    fun enqueueSingleDownload(
        media: ExtractedMedia,
        selectedType: MediaType,
        preset: String,
        selectedFormat: MediaFormatOption? = null,
    ) {
        _uiState.value = ExtractionUiState.Idle
        viewModelScope.launch {
            val prefs = preferences.preferencesFlow.first()
            val imagesToFetch = when {
                selectedType == MediaType.IMAGE && preset.contains("Cover", ignoreCase = true) ->
                    media.imageUrls.take(1)
                media.imageUrls.isNotEmpty() -> media.imageUrls
                else -> emptyList()
            }
            val effectiveType = when {
                imagesToFetch.size > 1 -> MediaType.CAROUSEL
                imagesToFetch.size == 1 -> MediaType.IMAGE
                else -> selectedType
            }

            if (prefs.rememberLastPickerSelection) {
                preferences.recordLastPickerSelection(effectiveType, preset)
            }

            val id = downloadDao.insert(
                DownloadEntity(
                    sourceUrl = media.sourceUrl,
                    canonicalId = media.canonicalId,
                    title = media.title,
                    author = media.author,
                    platform = media.platform,
                    mediaType = effectiveType,
                    status = DownloadStatus.QUEUED,
                    formatPreset = preset,
                    resolution = selectedFormat?.resolution,
                    durationSeconds = media.durationSeconds,
                    thumbnailUrl = media.thumbnailUrl,
                    carouselCount = imagesToFetch.size.takeIf { it > 1 },
                    usedAuthCookies = media.usedAuthCookies,
                ),
            )

            val workId = scheduleWorker(
                downloadId = id,
                allowCookies = media.usedAuthCookies,
                formatId = selectedFormat?.formatId,
                imageUrls = imagesToFetch,
                wifiOnly = prefs.wifiOnlyDownloads,
            )
            downloadDao.getById(id)?.let { entity ->
                downloadDao.update(entity.copy(workRequestId = workId.toString()))
            }
            _messages.emit("Queued: ${media.title}")
        }
    }

    fun enqueuePlaylistDownload(
        playlist: ExtractedPlaylist,
        entries: List<PlaylistEntryPreview>,
        downloadAll: Boolean,
        mediaType: MediaType = MediaType.VIDEO,
        preset: String = "1080p MP4",
    ) {
        if (entries.isEmpty()) return
        _uiState.value = ExtractionUiState.Idle

        viewModelScope.launch {
            val prefs = preferences.preferencesFlow.first()
            val batchId = playlistBatchDao.insert(
                PlaylistBatchEntity(
                    playlistUrl = playlist.playlistUrl,
                    playlistTitle = playlist.title,
                    platform = playlist.platform,
                    totalDiscovered = playlist.entries.size,
                    selectedCount = entries.size,
                    downloadAll = downloadAll,
                ),
            )

            entries.forEach { entry ->
                val id = downloadDao.insert(
                    DownloadEntity(
                        sourceUrl = entry.url,
                        title = entry.title,
                        author = entry.author,
                        platform = playlist.platform,
                        mediaType = mediaType,
                        status = DownloadStatus.QUEUED,
                        formatPreset = preset,
                        durationSeconds = entry.durationSeconds,
                        thumbnailUrl = entry.thumbnailUrl,
                        playlistBatchId = batchId,
                    ),
                )
                val workId = scheduleWorker(
                    downloadId = id,
                    allowCookies = false,
                    formatId = null,
                    imageUrls = emptyList(),
                    wifiOnly = prefs.wifiOnlyDownloads,
                )
                downloadDao.getById(id)?.let { entity ->
                    downloadDao.update(entity.copy(workRequestId = workId.toString()))
                }
            }
            _messages.emit("Queued ${entries.size} item(s) from ${playlist.title}")
        }
    }

    fun cancelDownload(item: DownloadEntity) {
        viewModelScope.launch {
            item.workRequestId?.let { raw ->
                runCatching { workManager.cancelWorkById(UUID.fromString(raw)) }
            }
            ytDlpExtractor.cancelProcess("${DownloadWorker.WORK_TAG_PREFIX}${item.id}")
            downloadDao.updateProgress(item.id, DownloadStatus.CANCELLED, item.progressPercent)
            _messages.emit("Cancelled: ${item.title}")
        }
    }

    private fun scheduleWorker(
        downloadId: Long,
        allowCookies: Boolean,
        formatId: String?,
        imageUrls: List<String>,
        wifiOnly: Boolean,
    ): UUID {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .build()

        val data = workDataOf(
            DownloadWorker.KEY_DOWNLOAD_ID to downloadId,
            DownloadWorker.KEY_ALLOW_COOKIES to allowCookies,
            DownloadWorker.KEY_FORMAT_ID to formatId,
            DownloadWorker.KEY_IMAGE_URLS_JSON to imageUrls.takeIf { it.isNotEmpty() }?.let {
                json.encodeToString(it)
            },
        )

        val request = OneTimeWorkRequestBuilder<DownloadWorker>()
            .setConstraints(constraints)
            .setInputData(data)
            .addTag("${DownloadWorker.WORK_TAG_PREFIX}$downloadId")
            .build()

        workManager.enqueue(request)
        return request.id
    }

    private fun extractFirstUrl(text: String): String? =
        URL_REGEX.find(text)?.value?.trimEnd('.', ',', ')', ']')

    companion object {
        private val URL_REGEX = Regex("""https?://\S+""")
    }
}
