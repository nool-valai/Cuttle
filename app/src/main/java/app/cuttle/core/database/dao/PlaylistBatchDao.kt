package app.cuttle.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import app.cuttle.core.database.entity.PlaylistBatchEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistBatchDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(batch: PlaylistBatchEntity): Long

    @Query("SELECT * FROM playlist_batches ORDER BY created_at_epoch_ms DESC")
    fun observeAll(): Flow<List<PlaylistBatchEntity>>

    @Query("SELECT * FROM playlist_batches WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PlaylistBatchEntity?

    @Query("DELETE FROM playlist_batches WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM playlist_batches")
    suspend fun clearAll()
}
