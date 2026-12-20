package app.cuttle.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cuttle.core.database.dao.DownloadDao
import app.cuttle.core.database.entity.DownloadEntity
import app.cuttle.core.database.entity.MediaPlatform
import app.cuttle.core.media.MediaStoreManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val downloadDao: DownloadDao,
    private val mediaStoreManager: MediaStoreManager,
) : ViewModel() {

    private val _selectedPlatform = MutableStateFlow<MediaPlatform?>(null)
    val selectedPlatform: StateFlow<MediaPlatform?> = _selectedPlatform.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    val historyItems: StateFlow<List<DownloadEntity>> = combine(
        _selectedPlatform,
        _searchQuery,
    ) { platform, query -> platform to query.trim() }
        .flatMapLatest { (platform, query) ->
            downloadDao.observeHistory(platform = platform, query = query)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val totalCount: StateFlow<Int> = downloadDao.observeHistoryCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun selectPlatform(platform: MediaPlatform?) {
        _selectedPlatform.value = platform
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearHistory(deleteMediaFiles: Boolean, platform: MediaPlatform? = _selectedPlatform.value) {
        viewModelScope.launch {
            var deletedFilesSummary = ""
            if (deleteMediaFiles) {
                val uris = downloadDao.getHistoryMediaStoreUris(platform)
                if (uris.isNotEmpty()) {
                    val result = mediaStoreManager.deleteMediaUris(uris)
                    deletedFilesSummary = " (${result.deletedCount} file(s) deleted" +
                        if (result.failedCount > 0) ", ${result.failedCount} skipped)" else ")"
                }
            }
            val clearedRows = downloadDao.clearHistory(platform)
            val scopeLabel = platform?.displayName ?: "all"
            _messages.emit("Cleared $clearedRows $scopeLabel record(s)$deletedFilesSummary")
        }
    }

    fun deleteEntry(entity: DownloadEntity, deleteFile: Boolean) {
        viewModelScope.launch {
            if (deleteFile && !entity.mediaStoreUri.isNullOrBlank()) {
                mediaStoreManager.deleteMediaUris(listOf(entity.mediaStoreUri))
            }
            downloadDao.deleteById(entity.id)
        }
    }
}
