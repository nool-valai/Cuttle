package app.cuttle.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tracks a Playlist Scanner download batch ("Download All" vs checkbox-selected subset).
 */
@Entity(
    tableName = "playlist_batches",
    indices = [
        Index(value = ["platform"]),
        Index(value = ["created_at_epoch_ms"]),
    ],
)
data class PlaylistBatchEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "playlist_url")
    val playlistUrl: String,

    @ColumnInfo(name = "playlist_title")
    val playlistTitle: String,

    val platform: MediaPlatform,

    @ColumnInfo(name = "total_discovered")
    val totalDiscovered: Int,

    @ColumnInfo(name = "selected_count")
    val selectedCount: Int,

    @ColumnInfo(name = "download_all")
    val downloadAll: Boolean,

    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long = System.currentTimeMillis(),
)
