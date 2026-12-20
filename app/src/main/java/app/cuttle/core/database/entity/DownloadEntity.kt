package app.cuttle.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Primary history & active-queue record stored in Room.
 *
 * Keeps the MediaStore `content://` URI so Clear History can optionally delete
 * the underlying media files from device storage without guessing file paths.
 */
@Entity(
    tableName = "downloads",
    foreignKeys = [
        ForeignKey(
            entity = PlaylistBatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlist_batch_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["platform"]),
        Index(value = ["status"]),
        Index(value = ["created_at_epoch_ms"]),
        Index(value = ["playlist_batch_id"]),
    ],
)
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "source_url")
    val sourceUrl: String,

    @ColumnInfo(name = "canonical_id")
    val canonicalId: String? = null,

    val title: String,

    val author: String? = null,

    val platform: MediaPlatform,

    @ColumnInfo(name = "media_type")
    val mediaType: MediaType,

    val status: DownloadStatus = DownloadStatus.QUEUED,

    @ColumnInfo(name = "format_preset")
    val formatPreset: String,

    val resolution: String? = null,

    @ColumnInfo(name = "mime_type")
    val mimeType: String? = null,

    @ColumnInfo(name = "file_size_bytes")
    val fileSizeBytes: Long? = null,

    @ColumnInfo(name = "duration_seconds")
    val durationSeconds: Long? = null,

    @ColumnInfo(name = "thumbnail_url")
    val thumbnailUrl: String? = null,

    @ColumnInfo(name = "media_store_uri")
    val mediaStoreUri: String? = null,

    @ColumnInfo(name = "relative_path")
    val relativePath: String? = null,

    @ColumnInfo(name = "playlist_batch_id")
    val playlistBatchId: Long? = null,

    @ColumnInfo(name = "carousel_index")
    val carouselIndex: Int? = null,

    @ColumnInfo(name = "carousel_count")
    val carouselCount: Int? = null,

    @ColumnInfo(name = "progress_percent")
    val progressPercent: Int = 0,

    @ColumnInfo(name = "error_code")
    val errorCode: String? = null,

    @ColumnInfo(name = "error_message")
    val errorMessage: String? = null,

    @ColumnInfo(name = "work_request_id")
    val workRequestId: String? = null,

    @ColumnInfo(name = "used_auth_cookies")
    val usedAuthCookies: Boolean = false,

    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "completed_at_epoch_ms")
    val completedAtEpochMs: Long? = null,
)
