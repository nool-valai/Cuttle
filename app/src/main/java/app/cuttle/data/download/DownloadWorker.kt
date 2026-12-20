package app.cuttle.data.download

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import app.cuttle.core.database.dao.DownloadDao
import app.cuttle.core.database.entity.DownloadStatus
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Background download worker managed by WorkManager + Hilt.
 *
 * Updates progress into Room so both single-pane and two-pane queue views react live.
 */
@HiltWorker
class DownloadWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val downloadDao: DownloadDao,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val downloadId = inputData.getLong(KEY_DOWNLOAD_ID, -1L)
        if (downloadId <= 0L) return Result.failure()

        val entity = downloadDao.getById(downloadId) ?: return Result.failure()
        downloadDao.updateProgress(
            id = entity.id,
            status = DownloadStatus.RUNNING,
            progressPercent = 0,
        )

        // TODO: Wire youtubedl-android / OkHttp stream download into MediaStoreManager
        // and call downloadDao.markCompleted(...) with the resulting content:// URI.
        return Result.success()
    }

    companion object {
        const val KEY_DOWNLOAD_ID = "download_id"
        const val KEY_ALLOW_COOKIES = "allow_cookies"
        const val WORK_TAG_PREFIX = "cuttle_download_"
    }
}
