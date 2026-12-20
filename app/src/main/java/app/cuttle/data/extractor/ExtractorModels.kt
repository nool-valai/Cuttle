package app.cuttle.data.extractor

import app.cuttle.core.database.entity.MediaPlatform
import app.cuttle.core.database.entity.MediaType
import kotlinx.serialization.Serializable

@Serializable
data class MediaFormatOption(
    val formatId: String,
    val label: String,
    val mediaType: MediaType,
    val container: String,
    val resolution: String? = null,
    val height: Int? = null,
    val bitrateKbps: Int? = null,
    val fileSizeBytes: Long? = null,
    val directUrl: String? = null,
    val hasVideo: Boolean = false,
    val hasAudio: Boolean = false,
)

@Serializable
data class ExtractedMedia(
    val sourceUrl: String,
    val canonicalId: String? = null,
    val title: String,
    val author: String? = null,
    val platform: MediaPlatform,
    val mediaType: MediaType,
    val thumbnailUrl: String? = null,
    val durationSeconds: Long? = null,
    val formats: List<MediaFormatOption> = emptyList(),
    /** Populated by CarouselFallbackExtractor for static Pinterest pins & Instagram photo carousels. */
    val imageUrls: List<String> = emptyList(),
    val usedAuthCookies: Boolean = false,
)

@Serializable
data class PlaylistEntryPreview(
    val index: Int,
    val url: String,
    val title: String,
    val author: String? = null,
    val durationSeconds: Long? = null,
    val thumbnailUrl: String? = null,
)

@Serializable
data class ExtractedPlaylist(
    val playlistUrl: String,
    val title: String,
    val platform: MediaPlatform,
    val entries: List<PlaylistEntryPreview>,
)

/**
 * Unified extraction outcome returned by [ExtractorRepository.probe].
 */
sealed interface ExtractionResult {
    data class SingleMedia(val media: ExtractedMedia) : ExtractionResult
    data class Playlist(val playlist: ExtractedPlaylist) : ExtractionResult

    /** Emitted on auth, age-gate, or rate-limit errors so UI can offer IsolatedCookieWebView. */
    data class AuthRequired(
        val platform: MediaPlatform,
        val url: String,
        val domain: String,
        val reason: String,
    ) : ExtractionResult

    data class Error(val error: ExtractionError) : ExtractionResult
}

sealed interface ExtractorInitState {
    data object Idle : ExtractorInitState
    data object Initializing : ExtractorInitState
    data object Ready : ExtractorInitState
    data class Failed(val message: String) : ExtractorInitState
}

sealed class ExtractionError(val code: String, val message: String) {
    class UnsupportedUrl(detail: String) :
        ExtractionError("UNSUPPORTED_URL", detail)

    class NetworkFailure(detail: String) :
        ExtractionError("NETWORK_ERROR", detail)

    class RateLimited(detail: String) :
        ExtractionError("RATE_LIMITED", detail)

    class Unknown(detail: String) :
        ExtractionError("UNKNOWN", detail)
}
