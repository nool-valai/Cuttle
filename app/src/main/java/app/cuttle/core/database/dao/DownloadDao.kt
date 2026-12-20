package app.cuttle.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import app.cuttle.core.database.entity.DownloadEntity
import app.cuttle.core.database.entity.DownloadStatus
import app.cuttle.core.database.entity.MediaPlatform
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: DownloadEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<DownloadEntity>): List<Long>

    @Update
    suspend fun update(entity: DownloadEntity)

    @Query("SELECT * FROM downloads WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DownloadEntity?

    /** Active queue items shown in the Home/Queue pane (Left pane on tablets). */
    @Query(
        """
        SELECT * FROM downloads
        WHERE status IN ('QUEUED', 'RUNNING')
        ORDER BY created_at_epoch_ms ASC
        """,
    )
    fun observeActiveQueue(): Flow<List<DownloadEntity>>

    /** Finished/failed/cancelled history with optional platform filter & search query. */
    @Query(
        """
        SELECT * FROM downloads
        WHERE status IN ('COMPLETED', 'FAILED', 'CANCELLED')
          AND (:platform IS NULL OR platform = :platform)
          AND (:query = '' OR title LIKE '%' || :query || '%' OR author LIKE '%' || :query || '%' OR source_url LIKE '%' || :query || '%')
        ORDER BY COALESCE(completed_at_epoch_ms, created_at_epoch_ms) DESC
        """,
    )
    fun observeHistory(
        platform: MediaPlatform? = null,
        query: String = "",
    ): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE playlist_batch_id = :batchId ORDER BY id ASC")
    fun observeByPlaylistBatch(batchId: Long): Flow<List<DownloadEntity>>

    @Query(
        """
        SELECT media_store_uri FROM downloads
        WHERE status IN ('COMPLETED', 'FAILED', 'CANCELLED')
          AND media_store_uri IS NOT NULL
          AND (:platform IS NULL OR platform = :platform)
        """,
    )
    suspend fun getHistoryMediaStoreUris(platform: MediaPlatform? = null): List<String>

    @Query(
        """
        UPDATE downloads
        SET status = :status,
            progress_percent = :progressPercent,
            error_code = :errorCode,
            error_message = :errorMessage
        WHERE id = :id
        """,
    )
    suspend fun updateProgress(
        id: Long,
        status: DownloadStatus,
        progressPercent: Int,
        errorCode: String? = null,
        errorMessage: String? = null,
    )

    @Query(
        """
        UPDATE downloads
        SET status = 'COMPLETED',
            progress_percent = 100,
            media_store_uri = :mediaStoreUri,
            relative_path = :relativePath,
            file_size_bytes = :fileSizeBytes,
            mime_type = :mimeType,
            completed_at_epoch_ms = :completedAtEpochMs
        WHERE id = :id
        """,
    )
    suspend fun markCompleted(
        id: Long,
        mediaStoreUri: String?,
        relativePath: String?,
        fileSizeBytes: Long?,
        mimeType: String?,
        completedAtEpochMs: Long = System.currentTimeMillis(),
    )

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query(
        """
        DELETE FROM downloads
        WHERE status IN ('COMPLETED', 'FAILED', 'CANCELLED')
          AND (:platform IS NULL OR platform = :platform)
        """,
    )
    suspend fun clearHistory(platform: MediaPlatform? = null): Int

    @Query("SELECT COUNT(*) FROM downloads WHERE status IN ('COMPLETED', 'FAILED', 'CANCELLED')")
    fun observeHistoryCount(): Flow<Int>
}
