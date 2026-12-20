package app.cuttle.data.extractor

import app.cuttle.core.database.entity.MediaPlatform
import app.cuttle.core.database.entity.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fallback extractor for static Pinterest pins and Instagram photo carousels
 * when yt-dlp finds no playable video streams.
 */
@Singleton
class CarouselFallbackExtractor @Inject constructor(
    private val okHttpClient: OkHttpClient,
) {
    private val ogImageRegex = Regex(
        pattern = """<meta\s+(?:property|name)=["']og:image["']\s+content=["']([^"']+)["']""",
        option = RegexOption.IGNORE_CASE,
    )
    private val ogTitleRegex = Regex(
        pattern = """<meta\s+(?:property|name)=["']og:title["']\s+content=["']([^"']+)["']""",
        option = RegexOption.IGNORE_CASE,
    )

    suspend fun tryExtract(
        url: String,
        platform: MediaPlatform,
    ): ExtractionOutcome<ExtractedMedia> = withContext(Dispatchers.IO) {
        if (platform != MediaPlatform.PINTEREST && platform != MediaPlatform.INSTAGRAM) {
            return@withContext ExtractionOutcome.Failure(
                ExtractionError.UnsupportedUrl("Fallback extractor supports Pinterest pins and Instagram carousels."),
            )
        }

        runCatching {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", MOBILE_USER_AGENT)
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    if (response.code == 401 || response.code == 403) {
                        val domain = platform.hostHints.firstOrNull().orEmpty()
                        return@withContext ExtractionOutcome.Failure(
                            ExtractionError.AuthRequired(platform, domain, "Login required to fetch this image/carousel."),
                        )
                    }
                    error("HTTP ${response.code}")
                }

                val html = response.body.string()
                val images = ogImageRegex.findAll(html)
                    .map { it.groupValues[1].replace("&amp;", "&") }
                    .distinct()
                    .toList()

                if (images.isEmpty()) {
                    return@withContext ExtractionOutcome.Failure(
                        ExtractionError.UnsupportedUrl("No downloadable images found on page."),
                    )
                }

                val title = ogTitleRegex.find(html)?.groupValues?.get(1)?.trim()
                    .takeUnless { it.isNullOrBlank() }
                    ?: "${platform.displayName} ${if (images.size > 1) "Carousel" else "Image"}"

                ExtractedMedia(
                    sourceUrl = url,
                    title = title,
                    platform = platform,
                    mediaType = if (images.size > 1) MediaType.CAROUSEL else MediaType.IMAGE,
                    thumbnailUrl = images.firstOrNull(),
                    formats = listOf(
                        MediaFormatOption(
                            formatId = "orig_img",
                            label = if (images.size > 1) "Original (${images.size} images)" else "Original Image",
                            mediaType = if (images.size > 1) MediaType.CAROUSEL else MediaType.IMAGE,
                            container = "jpg",
                            directUrl = images.firstOrNull(),
                        ),
                    ),
                    imageUrls = images,
                    usedAuthCookies = false,
                )
            }
        }.fold(
            onSuccess = { ExtractionOutcome.Success(it) },
            onFailure = { ExtractionOutcome.Failure(ExtractionError.NetworkFailure(it.message ?: "Fallback failed.")) },
        )
    }

    companion object {
        private const val MOBILE_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    }
}
