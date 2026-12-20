package app.cuttle.data.extractor

import app.cuttle.core.database.entity.MediaPlatform
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates yt-dlp primary probing (`--dump-single-json --flat-playlist`) with
 * automatic fallback to [CarouselFallbackExtractor] for static Pinterest pins and
 * Instagram photo carousels.
 *
 * Anonymous by default: cookies are NEVER attached unless `allowStoredCookies = true`.
 */
@Singleton
class ExtractorRepositoryImpl @Inject constructor(
    private val ytDlpExtractor: YtDlpExtractor,
    private val carouselFallbackExtractor: CarouselFallbackExtractor,
    private val cookieStoreBridge: CookieStoreBridge,
) : ExtractorRepository {

    override suspend fun probe(
        url: String,
        allowStoredCookies: Boolean,
    ): ExtractionResult {
        val cleanedUrl = url.trim()
        if (!cleanedUrl.startsWith("http://") && !cleanedUrl.startsWith("https://")) {
            return ExtractionResult.Error(
                ExtractionError.UnsupportedUrl("Please enter a valid http/https link."),
            )
        }

        val platform = MediaPlatform.fromUrl(cleanedUrl)
        val cookieFile = if (allowStoredCookies) {
            cookieStoreBridge.getActiveCookieFile(platform)
        } else {
            null
        }

        val primary = ytDlpExtractor.probeUrl(cleanedUrl, platform, cookieFile)
        if (primary is ExtractionResult.SingleMedia || primary is ExtractionResult.Playlist) {
            return primary
        }

        val canFallbackToImages = platform == MediaPlatform.PINTEREST || platform == MediaPlatform.INSTAGRAM
        if (canFallbackToImages && primary is ExtractionResult.Error && primary.error is ExtractionError.UnsupportedUrl) {
            val cookieHeader = cookieFile?.let(::netscapeToHeader)
            val fallback = carouselFallbackExtractor.tryExtract(cleanedUrl, platform, cookieHeader)
            if (fallback is ExtractionResult.SingleMedia || fallback is ExtractionResult.AuthRequired) {
                return fallback
            }
        }

        return primary
    }

    private fun netscapeToHeader(file: File): String? = runCatching {
        file.readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .mapNotNull { line ->
                val parts = line.split('\t')
                if (parts.size >= 7) "${parts[5]}=${parts[6]}" else null
            }
            .joinToString("; ")
            .takeIf { it.isNotBlank() }
    }.getOrNull()
}
