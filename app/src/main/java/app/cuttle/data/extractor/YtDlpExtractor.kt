package app.cuttle.data.extractor

import android.content.Context
import app.cuttle.core.database.entity.MediaPlatform
import app.cuttle.core.database.entity.MediaType
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.File
import java.net.URI
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Wraps `youtubedl-android` (yt-dlp + FFmpeg) for:
 * - Safe off-main-thread lazy initialization with observable state
 * - Unified `--dump-single-json --flat-playlist` probing (single media vs. playlists)
 * - Streaming downloads with real-time progress callbacks and process cancellation
 * - Auth / age-gate / rate-limit error detection
 */
@Singleton
class YtDlpExtractor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json,
) {
    private val initMutex = Mutex()
    private val _initState = MutableStateFlow<ExtractorInitState>(ExtractorInitState.Idle)
    val initState: StateFlow<ExtractorInitState> = _initState.asStateFlow()

    suspend fun ensureInitialized(): Boolean {
        if (_initState.value is ExtractorInitState.Ready) return true
        return initMutex.withLock {
            if (_initState.value is ExtractorInitState.Ready) return@withLock true
            _initState.value = ExtractorInitState.Initializing
            withContext(Dispatchers.IO) {
                runCatching {
                    YoutubeDL.getInstance().init(context)
                    FFmpeg.getInstance().init(context)
                }.fold(
                    onSuccess = {
                        _initState.value = ExtractorInitState.Ready
                        true
                    },
                    onFailure = { error ->
                        _initState.value = ExtractorInitState.Failed(
                            error.message ?: "Failed to initialize yt-dlp / FFmpeg runtime.",
                        )
                        false
                    },
                )
            }
        }
    }

    suspend fun probeUrl(
        url: String,
        platform: MediaPlatform,
        cookieFile: File?,
    ): ExtractionResult = withContext(Dispatchers.IO) {
        if (!ensureInitialized()) {
            val message = (_initState.value as? ExtractorInitState.Failed)?.message
                ?: "Extractor engine is unavailable."
            return@withContext ExtractionResult.Error(ExtractionError.Unknown(message))
        }

        val request = YoutubeDLRequest(url).apply {
            addOption("--dump-single-json")
            addOption("--flat-playlist")
            addOption("--no-warnings")
            if (cookieFile != null && cookieFile.exists()) {
                addOption("--cookies", cookieFile.absolutePath)
            }
        }

        runCatching {
            val response = YoutubeDL.getInstance().execute(request)
            val stdout = response.out.trim()
            val stderr = response.err.trim()

            if (response.exitCode != 0 || stdout.isBlank()) {
                return@withContext classifyFailure(
                    rawMessage = stderr.ifBlank { stdout.ifBlank { "Exit code ${response.exitCode}" } },
                    platform = platform,
                    url = url,
                )
            }

            val root = json.parseToJsonElement(stdout).jsonObject
            parseProbedJson(root, url, platform, usedAuthCookies = cookieFile != null)
        }.getOrElse { throwable ->
            classifyFailure(
                rawMessage = throwable.message.orEmpty(),
                platform = platform,
                url = url,
            )
        }
    }

    suspend fun executeDownload(
        request: YoutubeDLRequest,
        processId: String,
        onProgress: (progress: Float, etaInSeconds: Long, line: String) -> Unit,
    ) = withContext(Dispatchers.IO) {
        check(ensureInitialized()) {
            (_initState.value as? ExtractorInitState.Failed)?.message
                ?: "yt-dlp / FFmpeg initialization failed."
        }
        YoutubeDL.getInstance().execute(request, processId) { progress, etaInSeconds, line ->
            onProgress(progress, etaInSeconds, line)
        }
    }

    fun cancelProcess(processId: String) {
        runCatching {
            YoutubeDL.getInstance().destroyProcessById(processId)
        }
    }

    fun classifyFailure(
        rawMessage: String,
        platform: MediaPlatform,
        url: String,
    ): ExtractionResult {
        val lower = rawMessage.lowercase()
        val domain = extractDomain(url, platform)

        return when {
            "sign in to confirm your age" in lower ||
                "age-restricted" in lower ||
                "age restricted" in lower ||
                "confirm you're not a bot" in lower ||
                "sign in to confirm" in lower ||
                "login required" in lower ||
                "requires authentication" in lower ||
                "private video" in lower ||
                "this post may not be comfortable" in lower ||
                "use --cookies" in lower ||
                "cookies-from-browser" in lower ||
                "http error 401" in lower ||
                "http error 403" in lower -> ExtractionResult.AuthRequired(
                platform = platform,
                url = url,
                domain = domain,
                reason = friendlyAuthReason(lower, platform),
            )

            "http error 429" in lower ||
                "too many requests" in lower ||
                "rate limit" in lower -> ExtractionResult.AuthRequired(
                platform = platform,
                url = url,
                domain = domain,
                reason = "${platform.displayName} rate-limited anonymous requests. You can optionally sign in via the isolated browser to continue.",
            )

            "unsupported url" in lower ||
                "no video formats" in lower ||
                "no video could be found" in lower ||
                "there is no video in this post" in lower -> ExtractionResult.Error(
                ExtractionError.UnsupportedUrl(rawMessage.ifBlank { "No playable video formats found." }),
            )

            "unable to resolve host" in lower ||
                "timed out" in lower ||
                "connection reset" in lower ||
                "network is unreachable" in lower -> ExtractionResult.Error(
                ExtractionError.NetworkFailure(rawMessage.ifBlank { "Network error while contacting ${platform.displayName}." }),
            )

            else -> ExtractionResult.Error(
                ExtractionError.Unknown(rawMessage.lines().lastOrNull { it.isNotBlank() } ?: "Extraction failed."),
            )
        }
    }

    private fun parseProbedJson(
        root: JsonObject,
        sourceUrl: String,
        platform: MediaPlatform,
        usedAuthCookies: Boolean,
    ): ExtractionResult {
        val type = root.string("_type")
        val entriesArray = root["entries"] as? JsonArray

        if (type == "playlist" || (!entriesArray.isNullOrEmpty() && entriesArray.size > 1)) {
            val entries = entriesArray.orEmpty().mapIndexedNotNull { idx, elem ->
                val obj = elem as? JsonObject ?: return@mapIndexedNotNull null
                val rawEntryUrl = obj.string("url")
                    ?: obj.string("webpage_url")
                    ?: obj.string("id")?.let { buildEntryUrl(it, platform) }
                    ?: return@mapIndexedNotNull null
                val normalizedUrl = if (rawEntryUrl.startsWith("http")) {
                    rawEntryUrl
                } else {
                    buildEntryUrl(rawEntryUrl, platform) ?: rawEntryUrl
                }
                PlaylistEntryPreview(
                    index = idx + 1,
                    url = normalizedUrl,
                    title = obj.string("title") ?: "Item ${idx + 1}",
                    author = obj.string("uploader") ?: obj.string("channel"),
                    durationSeconds = obj.long("duration"),
                    thumbnailUrl = obj.string("thumbnail") ?: obj.bestThumbnailUrl(),
                )
            }

            if (entries.isEmpty()) {
                return ExtractionResult.Error(
                    ExtractionError.UnsupportedUrl("Playlist contained no downloadable entries."),
                )
            }

            return ExtractionResult.Playlist(
                ExtractedPlaylist(
                    playlistUrl = sourceUrl,
                    title = root.string("title") ?: "${platform.displayName} Playlist",
                    platform = platform,
                    entries = entries,
                ),
            )
        }

        // Single media object (or single-item entries wrapper)
        val mediaObj = if (!entriesArray.isNullOrEmpty()) {
            (entriesArray.first() as? JsonObject) ?: root
        } else {
            root
        }

        val formats = parseFormats(mediaObj["formats"] as? JsonArray)
        val hasVideo = formats.any { it.hasVideo }
        val hasAudio = formats.any { it.hasAudio }

        if (!hasVideo && !hasAudio) {
            return ExtractionResult.Error(
                ExtractionError.UnsupportedUrl("No video or audio formats found for this link."),
            )
        }

        val media = ExtractedMedia(
            sourceUrl = sourceUrl,
            canonicalId = mediaObj.string("id"),
            title = mediaObj.string("title") ?: "${platform.displayName} Media",
            author = mediaObj.string("uploader") ?: mediaObj.string("channel") ?: mediaObj.string("creator"),
            platform = platform,
            mediaType = if (hasVideo) MediaType.VIDEO else MediaType.AUDIO,
            thumbnailUrl = mediaObj.string("thumbnail") ?: mediaObj.bestThumbnailUrl(),
            durationSeconds = mediaObj.long("duration"),
            formats = formats,
            usedAuthCookies = usedAuthCookies,
        )

        return ExtractionResult.SingleMedia(media)
    }

    private fun parseFormats(array: JsonArray?): List<MediaFormatOption> {
        if (array == null) return emptyList()
        return array.mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val formatId = obj.string("format_id") ?: return@mapNotNull null
            val ext = obj.string("ext") ?: return@mapNotNull null
            if (ext == "mhtml") return@mapNotNull null // storyboard images

            val vcodec = obj.string("vcodec")
            val acodec = obj.string("acodec")
            val hasVideo = !vcodec.isNullOrBlank() && vcodec != "none"
            val hasAudio = !acodec.isNullOrBlank() && acodec != "none"
            if (!hasVideo && !hasAudio) return@mapNotNull null

            val width = obj.int("width")
            val height = obj.int("height")
            val abr = obj.double("abr")?.toInt()?.takeIf { it > 0 }
            val fileSize = obj.long("filesize") ?: obj.long("filesize_approx")
            val mediaType = if (hasVideo) MediaType.VIDEO else MediaType.AUDIO

            val label = when {
                hasVideo && height != null && height > 0 -> "${height}p ${ext.uppercase()}"
                hasVideo -> "Video ${ext.uppercase()}"
                abr != null -> "${ext.uppercase()} ${abr}k"
                else -> "Audio ${ext.uppercase()}"
            }

            MediaFormatOption(
                formatId = formatId,
                label = label,
                mediaType = mediaType,
                container = ext,
                resolution = if (width != null && height != null && width > 0 && height > 0) {
                    "${width}x${height}"
                } else {
                    null
                },
                height = height?.takeIf { it > 0 },
                bitrateKbps = abr,
                fileSizeBytes = fileSize?.takeIf { it > 0 },
                directUrl = obj.string("url"),
                hasVideo = hasVideo,
                hasAudio = hasAudio,
            )
        }.sortedWith(
            compareByDescending<MediaFormatOption> { it.hasVideo }
                .thenByDescending { it.height ?: 0 }
                .thenByDescending { it.hasAudio }
                .thenByDescending { it.bitrateKbps ?: 0 },
        )
    }

    private fun buildEntryUrl(id: String, platform: MediaPlatform): String? = when (platform) {
        MediaPlatform.YOUTUBE -> "https://www.youtube.com/watch?v=$id"
        else -> null
    }

    private fun extractDomain(url: String, platform: MediaPlatform): String =
        runCatching { URI(url).host?.removePrefix("www.") }.getOrNull()
            ?: platform.hostHints.firstOrNull().orEmpty()

    private fun friendlyAuthReason(lowerError: String, platform: MediaPlatform): String = when {
        "age" in lowerError -> "${platform.displayName} marked this link as age-restricted. Sign in via the isolated browser to continue."
        "bot" in lowerError -> "${platform.displayName} requested a browser check. Sign in via the isolated browser to continue."
        "private" in lowerError -> "This ${platform.displayName} post appears private or requires login."
        else -> "This ${platform.displayName} link requires authentication. Sign in via the isolated browser to save session cookies locally."
    }

    private fun JsonObject.string(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() && it != "null" }

    private fun JsonObject.int(key: String): Int? =
        (this[key] as? JsonPrimitive)?.intOrNull

    private fun JsonObject.long(key: String): Long? =
        (this[key] as? JsonPrimitive)?.let { it.longOrNull ?: it.doubleOrNull?.toLong() }

    private fun JsonObject.double(key: String): Double? =
        (this[key] as? JsonPrimitive)?.doubleOrNull

    private fun JsonObject.bestThumbnailUrl(): String? {
        val thumbs = (this["thumbnails"] as? JsonArray) ?: return null
        return thumbs.lastOrNull()
            ?.let { it as? JsonObject }
            ?.let { it["url"]?.jsonPrimitive?.contentOrNull }
    }
}
