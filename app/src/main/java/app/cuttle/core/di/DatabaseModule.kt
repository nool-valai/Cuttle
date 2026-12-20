package app.cuttle.core.di

import android.content.Context
import androidx.room.Room
import app.cuttle.core.database.CuttleDatabase
import app.cuttle.core.database.dao.AuthCookieDao
import app.cuttle.core.database.dao.DownloadDao
import app.cuttle.core.database.dao.PlaylistBatchDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): CuttleDatabase =
        Room.databaseBuilder(
            context,
            CuttleDatabase::class.java,
            CuttleDatabase.DATABASE_NAME,
        ).build()

    @Provides
    fun provideDownloadDao(db: CuttleDatabase): DownloadDao = db.downloadDao()

    @Provides
    fun providePlaylistBatchDao(db: CuttleDatabase): PlaylistBatchDao = db.playlistBatchDao()

    @Provides
    fun provideAuthCookieDao(db: CuttleDatabase): AuthCookieDao = db.authCookieDao()
}
