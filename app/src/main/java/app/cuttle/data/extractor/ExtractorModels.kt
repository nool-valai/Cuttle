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
    val bitrateKbps: Int? = null,
    val fileSizeBytes: Long? = null,
    val directUrl: String? = null,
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
    /** Populated by fallback image/carousel extractor for multi-photo pins & Instagram carousels. */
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

sealed interface ExtractionOutcome<out T> {
    data class Success<T>(val data: T) : ExtractionOutcome<T>
    data class Failure(val error: ExtractionError) : ExtractionOutcome<Nothing>
}

sealed class ExtractionError(val code: String, val message: String) {
    /** Triggers the optional isolated WebView cookie-grabber prompt. */
    class AuthRequired(val platform: MediaPlatform, val domain: String, detail: String) :
        ExtractionError("AUTH_REQUIRED", detail)

    /** Triggers the optional isolated WebView cookie-grabber prompt. */
    class AgeRestricted(val platform: MediaPlatform, val domain: String, detail: String) :
        ExtractionError("AGE_RESTRICTED", detail)

    class UnsupportedUrl(detail: String) :
        ExtractionError("UNSUPPORTED_URL", detail)

    class NetworkFailure(detail: String) :
        ExtractionError("NETWORK_ERROR", detail)

    class Unknown(detail: String) :
        ExtractionError("UNKNOWN", detail)

    val requiresCookiePrompt: Boolean
        get() = this is AuthRequired || this is AgeRestricted
}
