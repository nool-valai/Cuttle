package app.cuttle.data.extractor

/**
 * Unified extraction contract across yt-dlp (YouTube, TikTok, Instagram, X, Pinterest)
 * and the fallback static image/carousel extractor.
 *
 * Always runs anonymous by default (`allowStoredCookies = false`) and only retries
 * with domain-scoped cookies after the user explicitly opts in via the isolated WebView.
 */
interface ExtractorRepository {
    suspend fun extractMedia(
        url: String,
        allowStoredCookies: Boolean = false,
    ): ExtractionOutcome<ExtractedMedia>

    suspend fun extractPlaylist(
        url: String,
        allowStoredCookies: Boolean = false,
    ): ExtractionOutcome<ExtractedPlaylist>
}
