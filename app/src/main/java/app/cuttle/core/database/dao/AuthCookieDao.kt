package app.cuttle.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import app.cuttle.core.database.entity.AuthCookieEntity
import app.cuttle.core.database.entity.MediaPlatform
import kotlinx.coroutines.flow.Flow

@Dao
interface AuthCookieDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(cookie: AuthCookieEntity)

    @Query("SELECT * FROM auth_cookies WHERE is_active = 1 ORDER BY granted_at_epoch_ms DESC")
    fun observeActive(): Flow<List<AuthCookieEntity>>

    @Query("SELECT * FROM auth_cookies WHERE platform = :platform AND is_active = 1 LIMIT 1")
    suspend fun getActiveForPlatform(platform: MediaPlatform): AuthCookieEntity?

    @Query("DELETE FROM auth_cookies WHERE domain = :domain")
    suspend fun deleteByDomain(domain: String)

    @Query("DELETE FROM auth_cookies WHERE platform = :platform")
    suspend fun deleteByPlatform(platform: MediaPlatform)

    @Query("DELETE FROM auth_cookies")
    suspend fun clearAll()
}
