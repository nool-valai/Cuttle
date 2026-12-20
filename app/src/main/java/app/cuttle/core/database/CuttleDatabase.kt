package app.cuttle.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import app.cuttle.core.database.dao.AuthCookieDao
import app.cuttle.core.database.dao.DownloadDao
import app.cuttle.core.database.dao.PlaylistBatchDao
import app.cuttle.core.database.entity.AuthCookieEntity
import app.cuttle.core.database.entity.CuttleConverters
import app.cuttle.core.database.entity.DownloadEntity
import app.cuttle.core.database.entity.PlaylistBatchEntity

@Database(
    entities = [
        DownloadEntity::class,
        PlaylistBatchEntity::class,
        AuthCookieEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(CuttleConverters::class)
abstract class CuttleDatabase : RoomDatabase() {
    abstract fun downloadDao(): DownloadDao
    abstract fun playlistBatchDao(): PlaylistBatchDao
    abstract fun authCookieDao(): AuthCookieDao

    companion object {
        const val DATABASE_NAME = "cuttle_v2.db"
    }
}
