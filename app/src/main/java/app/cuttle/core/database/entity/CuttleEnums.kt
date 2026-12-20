package app.cuttle.core.database.entity

import androidx.room.TypeConverter

enum class MediaPlatform(val displayName: String, val hostHints: List<String>) {
    YOUTUBE("YouTube", listOf("youtube.com", "youtu.be", "music.youtube.com")),
    TIKTOK("TikTok", listOf("tiktok.com", "vm.tiktok.com")),
    INSTAGRAM("Instagram", listOf("instagram.com", "instagr.am")),
    TWITTER_X("X", listOf("x.com", "twitter.com", "fxtwitter.com")),
    PINTEREST("Pinterest", listOf("pinterest.com", "pin.it")),
    UNKNOWN("Other", emptyList()),
    ;

    companion object {
        fun fromUrl(url: String): MediaPlatform {
            val normalized = url.lowercase()
            return entries.firstOrNull { platform ->
                platform.hostHints.any { hint -> normalized.contains(hint) }
            } ?: UNKNOWN
        }
    }
}

enum class MediaType(val label: String) {
    VIDEO("Video"),
    AUDIO("Audio"),
    IMAGE("Image"),
    CAROUSEL("Carousel"),
}

enum class DownloadStatus {
    QUEUED,
    RUNNING,
    COMPLETED,
    FAILED,
    CANCELLED,
}

class CuttleConverters {
    @TypeConverter
    fun fromPlatform(value: MediaPlatform): String = value.name

    @TypeConverter
    fun toPlatform(value: String): MediaPlatform =
        runCatching { MediaPlatform.valueOf(value) }.getOrDefault(MediaPlatform.UNKNOWN)

    @TypeConverter
    fun fromMediaType(value: MediaType): String = value.name

    @TypeConverter
    fun toMediaType(value: String): MediaType =
        runCatching { MediaType.valueOf(value) }.getOrDefault(MediaType.VIDEO)

    @TypeConverter
    fun fromStatus(value: DownloadStatus): String = value.name

    @TypeConverter
    fun toStatus(value: String): DownloadStatus =
        runCatching { DownloadStatus.valueOf(value) }.getOrDefault(DownloadStatus.QUEUED)
}
