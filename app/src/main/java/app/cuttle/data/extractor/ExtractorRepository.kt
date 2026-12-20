package app.cuttle.data.extractor

/**
 * Unified extraction contract across yt-dlp (YouTube, TikTok, Instagram, X, Pinterest)
 * and the fallback static image/carousel extractor.
 *
 * Always runs anonymous by default (`allowStoredCookies = false`) and only retries
 * with domain-scoped cookies after the user explicitly opts in via [IsolatedCookieWebView].
 */
interface ExtractorRepository {
    suspend fun probe(
        url: String,
        allowStoredCookies: Boolean = false,
    ): ExtractionResult
}
