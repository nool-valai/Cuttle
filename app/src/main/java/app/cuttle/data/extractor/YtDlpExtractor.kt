package app.cuttle.data.extractor

import android.content.Context
import app.cuttle.core.database.entity.MediaPlatform
import app.cuttle.core.database.entity.MediaType
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Wraps `youtubedl-android` (yt-dlp + FFmpeg) with lazy one-time initialization
 * and auth/age-restriction error classification.
 */
@Singleton
class YtDlpExtractor @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val initMutex = Mutex()
    @Volatile
    private var initialized = false

    suspend fun ensureInitialized() {
        if (initialized) return
        initMutex.withLock {
            if (!initialized) {
                withContext(Dispatchers.IO) {
                    YoutubeDL.getInstance().init(context)
                    FFmpeg.getInstance().init(context)
                    initialized = true
                }
            }
        }
    }

    suspend fun fetchMediaInfo(
        url: String,
        platform: MediaPlatform,
        cookieFile: File?,
    ): ExtractionOutcome<ExtractedMedia> = withContext(Dispatchers.IO) {
        runCatching {
            ensureInitialized()
            val request = YoutubeDLRequest(url).apply {
                addOption("--no-playlist")
                if (cookieFile != null && cookieFile.exists()) {
                    addOption("--cookies", cookieFile.absolutePath)
                }
            }
            val info = YoutubeDL.getInstance().getInfo(request)
            val formats = info.formats
                ?.mapNotNull { fmt ->
                    val ext = fmt.ext ?: return@mapNotNull null
                    val hasVideo = fmt.vcodec != null && fmt.vcodec != "none"
                    val hasAudio = fmt.acodec != null && fmt.acodec != "none"
                    val type = when {
                        hasVideo -> MediaType.VIDEO
                        hasAudio -> MediaType.AUDIO
                        else -> return@mapNotNull null
                    }
                    val resolution = if (fmt.width > 0 && fmt.height > 0) "${fmt.width}x${fmt.height}" else null
                    val label = when (type) {
                        MediaType.VIDEO -> "${fmt.height.takeIf { it > 0 }?.let { "${it}p " } ?: ""}${ext.uppercase()}"
                        MediaType.AUDIO -> "${ext.uppercase()} ${fmt.abr.takeIf { it > 0 }?.let { "${it}k" } ?: "audio"}"
                        else -> ext.uppercase()
                    }
                    MediaFormatOption(
                        formatId = fmt.formatId ?: "best",
                        label = label,
                        mediaType = type,
                        container = ext,
                        resolution = resolution,
                        bitrateKbps = fmt.abr.takeIf { it > 0 },
                        fileSizeBytes = fmt.fileSize.takeIf { it > 0 },
                        directUrl = fmt.url,
                    )
                }
                .orEmpty()

            ExtractedMedia(
                sourceUrl = url,
                canonicalId = info.id,
                title = info.title ?: "Untitled media",
                author = info.uploader,
                platform = platform,
                mediaType = if (formats.any { it.mediaType == MediaType.VIDEO }) MediaType.VIDEO else MediaType.AUDIO,
                thumbnailUrl = info.thumbnail,
                durationSeconds = info.duration.toLong().takeIf { it > 0 },
                formats = formats,
                usedAuthCookies = cookieFile != null,
            )
        }.fold(
            onSuccess = { ExtractionOutcome.Success(it) },
            onFailure = { throwable ->
                ExtractionOutcome.Failure(classifyError(throwable, platform, url))
            },
        )
    }

    suspend fun fetchPlaylistInfo(
        url: String,
        platform: MediaPlatform,
        cookieFile: File?,
    ): ExtractionOutcome<ExtractedPlaylist> = withContext(Dispatchers.IO) {
        // Placeholder flat-playlist extraction contract ready for JSON parsing with kotlinx.serialization.
        runCatching {
            ensureInitialized()
            val request = YoutubeDLRequest(url).apply {
                addOption("--flat-playlist")
                addOption("-J")
                if (cookieFile != null && cookieFile.exists()) {
                    addOption("--cookies", cookieFile.absolutePath)
                }
            }
            val response = YoutubeDL.getInstance().execute(request)
            if (response.exitCode != 0) {
                throw IllegalStateException(response.err.ifBlank { "Playlist scan failed" })
            }
            // TODO: Parse response.out JSON into PlaylistEntryPreview items.
            ExtractedPlaylist(
                playlistUrl = url,
                title = "Scanned Playlist",
                platform = platform,
                entries = emptyList(),
            )
        }.fold(
            onSuccess = { ExtractionOutcome.Success(it) },
            onFailure = { throwable ->
                ExtractionOutcome.Failure(classifyError(throwable, platform, url))
            },
        )
    }

    private fun classifyError(
        error: Throwable,
        platform: MediaPlatform,
        url: String,
    ): ExtractionError {
        val raw = error.message.orEmpty()
        val lower = raw.lowercase()
        val domain = platform.hostHints.firstOrNull() ?: runCatching {
            java.net.URI(url).host.orEmpty()
        }.getOrDefault("")

        return when {
            "sign in to confirm your age" in lower || "age-restricted" in lower || "age restricted" in lower ->
                ExtractionError.AgeRestricted(platform, domain, "Age-restricted content requires optional browser verification.")

            "login required" in lower || "sign in" in lower || "private" in lower || "cookies" in lower || "403" in lower ->
                ExtractionError.AuthRequired(platform, domain, "This link requires authentication. Sign in via isolated WebView to continue.")

            "unsupported url" in lower || "no video formats" in lower ->
                ExtractionError.UnsupportedUrl(raw.ifBlank { "No playable video formats found." })

            "unable to resolve host" in lower || "timeout" in lower || "network" in lower ->
                ExtractionError.NetworkFailure(raw.ifBlank { "Network connection error." })

            else -> ExtractionError.Unknown(raw.ifBlank { "Extraction failed unexpectedly." })
        }
    }
}
