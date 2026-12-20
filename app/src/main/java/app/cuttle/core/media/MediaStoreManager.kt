package app.cuttle.core.media

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class MediaDeletionResult(
    val requestedCount: Int,
    val deletedCount: Int,
    val failedCount: Int,
)

/**
 * Handles MediaStore interactions for saving downloads and optionally removing
 * underlying media files when the user clears download history.
 */
@Singleton
class MediaStoreManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    suspend fun deleteMediaUris(uris: List<String>): MediaDeletionResult = withContext(Dispatchers.IO) {
        var deleted = 0
        var failed = 0

        uris.forEach { rawUri ->
            runCatching {
                val parsed = Uri.parse(rawUri)
                val rows = context.contentResolver.delete(parsed, null, null)
                if (rows > 0) deleted++ else failed++
            }.onFailure {
                failed++
            }
        }

        MediaDeletionResult(
            requestedCount = uris.size,
            deletedCount = deleted,
            failedCount = failed,
        )
    }

    companion object {
        const val VIDEO_RELATIVE_PATH = "Movies/Cuttle"
        const val AUDIO_RELATIVE_PATH = "Music/Cuttle"
        const val IMAGE_RELATIVE_PATH = "Pictures/Cuttle"
    }
}
