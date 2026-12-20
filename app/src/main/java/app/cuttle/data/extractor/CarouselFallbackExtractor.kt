package app.cuttle.data.extractor

import app.cuttle.core.database.entity.MediaPlatform
import app.cuttle.core.database.entity.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fallback extractor for static Pinterest pins and Instagram photo carousels
 * when `yt-dlp` returns no playable video formats.
 */
@Singleton
class CarouselFallbackExtractor @Inject constructor(
    private val okHttpClient: OkHttpClient,
) {
    private val metaImageRegex = Regex(
        pattern = """<meta\s+(?:property|name)=["'](?:og:image|twitter:image)["']\s+content=["']([^"']+)["']""",
        option = RegexOption.IGNORE_CASE,
    )
    private val metaImageReversedRegex = Regex(
        pattern = """<meta\s+content=["']([^"']+)["']\s+(?:property|name)=["'](?:og:image|twitter:image)["']""",
        option = RegexOption.IGNORE_CASE,
    )
    private val ogTitleRegex = Regex(
        pattern = """<meta\s+(?:property|name)=["']og:title["']\s+content=["']([^"']+)["']""",
        option = RegexOption.IGNORE_CASE,
    )
    private val pinterestOriginalRegex = Regex(
        pattern = """https://i\.pinimg\.com/(?:originals|736x|1200x)/[A-Za-z0-9/_-]+\.(?:jpg|jpeg|png|webp)""",
        option = RegexOption.IGNORE_CASE,
    )
    private val igDisplayUrlRegex = Regex(
        pattern = """"display_url"\s*:\s*"(https:[^"]+)"""",
    )

    suspend fun tryExtract(
        url: String,
        platform: MediaPlatform,
        cookieHeader: String? = null,
    ): ExtractionResult = withContext(Dispatchers.IO) {
        if (platform != MediaPlatform.PINTEREST && platform != MediaPlatform.INSTAGRAM) {
            return@withContext ExtractionResult.Error(
                ExtractionError.UnsupportedUrl("Fallback extractor supports Pinterest pins and Instagram photo carousels."),
            )
        }

        runCatching {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", MOBILE_USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")
                .apply {
                    if (!cookieHeader.isNullOrBlank()) {
                        header("Cookie", cookieHeader)
                    }
                }
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                val finalUrl = response.request.url.toString()
                if (response.code == 401 || response.code == 403 || finalUrl.contains("/accounts/login")) {
                    val domain = runCatching { URI(url).host?.removePrefix("www.") }.getOrNull()
                        ?: platform.hostHints.firstOrNull().orEmpty()
                    return@withContext ExtractionResult.AuthRequired(
                        platform = platform,
                        url = url,
                        domain = domain,
                        reason = "Sign in via the isolated browser to access this ${platform.displayName} photo or carousel.",
                    )
                }
                if (!response.isSuccessful) {
                    return@withContext ExtractionResult.Error(
                        ExtractionError.NetworkFailure("HTTP ${response.code} fetching ${platform.displayName} page."),
                    )
                }

                val html = response.body.string()
                val images = extractImageUrls(html, platform)

                if (images.isEmpty()) {
                    return@withContext ExtractionResult.Error(
                        ExtractionError.UnsupportedUrl("No downloadable images found on this ${platform.displayName} link."),
                    )
                }

                val title = ogTitleRegex.find(html)?.groupValues?.get(1)
                    ?.let(::decodeHtmlEntities)
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?: "${platform.displayName} ${if (images.size > 1) "Carousel" else "Image"}"

                val mediaType = if (images.size > 1) MediaType.CAROUSEL else MediaType.IMAGE
                val formats = buildList {
                    add(
                        MediaFormatOption(
                            formatId = "orig_img",
                            label = if (images.size > 1) "All ${images.size} Images (JPG)" else "Original Image",
                            mediaType = mediaType,
                            container = "jpg",
                            directUrl = images.first(),
                        ),
                    )
                    if (images.size > 1) {
                        add(
                            MediaFormatOption(
                                formatId = "cover_img",
                                label = "Cover Image Only",
                                mediaType = MediaType.IMAGE,
                                container = "jpg",
                                directUrl = images.first(),
                            ),
                        )
                    }
                }

                ExtractionResult.SingleMedia(
                    ExtractedMedia(
                        sourceUrl = url,
                        title = title,
                        platform = platform,
                        mediaType = mediaType,
                        thumbnailUrl = images.first(),
                        formats = formats,
                        imageUrls = images,
                        usedAuthCookies = !cookieHeader.isNullOrBlank(),
                    ),
                )
            }
        }.getOrElse { throwable ->
            ExtractionResult.Error(
                ExtractionError.NetworkFailure(throwable.message ?: "Image fallback failed."),
            )
        }
    }

    private fun extractImageUrls(html: String, platform: MediaPlatform): List<String> {
        val candidates = linkedSetOf<String>()

        if (platform == MediaPlatform.INSTAGRAM) {
            igDisplayUrlRegex.findAll(html).forEach { match ->
                val unescaped = match.groupValues[1]
                    .replace("\\u0026", "&")
                    .replace("\\/", "/")
                candidates.add(unescaped)
            }
        }

        if (platform == MediaPlatform.PINTEREST) {
            val originals = pinterestOriginalRegex.findAll(html)
                .map { it.value }
                .filter { "/originals/" in it }
                .toList()
            if (originals.isNotEmpty()) {
                candidates.addAll(originals.take(1))
            } else {
                pinterestOriginalRegex.findAll(html).map { it.value }.take(1).forEach {
                    candidates.add(it)
                }
            }
        }

        metaImageRegex.findAll(html).forEach {
            candidates.add(decodeHtmlEntities(it.groupValues[1]))
        }
        metaImageReversedRegex.findAll(html).forEach {
            candidates.add(decodeHtmlEntities(it.groupValues[1]))
        }

        return candidates
            .filter { it.startsWith("https://") && !it.contains("static.cdninstagram.com") && !it.contains("logo") }
            .distinct()
            .take(20)
    }

    private fun decodeHtmlEntities(input: String): String =
        input
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")

    companion object {
        private const val MOBILE_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    }
}
