package app.cuttle.data.extractor

import app.cuttle.core.database.entity.MediaPlatform
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates yt-dlp primary extraction with automatic static image/carousel fallback
 * for Pinterest pins and Instagram photo posts.
 *
 * Anonymous by default: cookies are NEVER attached unless `allowStoredCookies = true`.
 */
@Singleton
class ExtractorRepositoryImpl @Inject constructor(
    private val ytDlpExtractor: YtDlpExtractor,
    private val carouselFallbackExtractor: CarouselFallbackExtractor,
    private val cookieStoreBridge: CookieStoreBridge,
) : ExtractorRepository {

    override suspend fun extractMedia(
        url: String,
        allowStoredCookies: Boolean,
    ): ExtractionOutcome<ExtractedMedia> {
        val platform = MediaPlatform.fromUrl(url)
        val cookieFile = if (allowStoredCookies) {
            cookieStoreBridge.getActiveCookieFile(platform)
        } else {
            null
        }

        val primary = ytDlpExtractor.fetchMediaInfo(url, platform, cookieFile)
        if (primary is ExtractionOutcome.Success) return primary

        val failure = (primary as ExtractionOutcome.Failure).error
        val shouldTryCarouselFallback = (platform == MediaPlatform.PINTEREST || platform == MediaPlatform.INSTAGRAM) &&
            failure is ExtractionError.UnsupportedUrl

        return if (shouldTryCarouselFallback) {
            carouselFallbackExtractor.tryExtract(url, platform)
        } else {
            primary
        }
    }

    override suspend fun extractPlaylist(
        url: String,
        allowStoredCookies: Boolean,
    ): ExtractionOutcome<ExtractedPlaylist> {
        val platform = MediaPlatform.fromUrl(url)
        val cookieFile = if (allowStoredCookies) {
            cookieStoreBridge.getActiveCookieFile(platform)
        } else {
            null
        }
        return ytDlpExtractor.fetchPlaylistInfo(url, platform, cookieFile)
    }
}
