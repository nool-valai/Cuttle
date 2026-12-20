package app.cuttle.core.media

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import app.cuttle.core.database.entity.MediaType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

data class MediaDeletionResult(
    val requestedCount: Int,
    val deletedCount: Int,
    val failedCount: Int,
)

data class SavedMediaResult(
    val contentUri: String,
    val relativePath: String,
    val mimeType: String,
    val sizeBytes: Long,
)

/**
 * Handles MediaStore ingestion (`Movies/Cuttle`, `Music/Cuttle`, `Pictures/Cuttle`)
 * and optional deletion when the user clears download history.
 */
@Singleton
class MediaStoreManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    suspend fun saveFileToMediaStore(
        sourceFile: File,
        desiredTitle: String,
        mediaType: MediaType,
        explicitMimeType: String? = null,
    ): SavedMediaResult = withContext(Dispatchers.IO) {
        val ext = sourceFile.extension.lowercase().ifBlank { defaultExtension(mediaType) }
        val mimeType = explicitMimeType
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: defaultMimeType(mediaType)
        val safeBase = sanitizeFilename(desiredTitle).ifBlank { "cuttle_${System.currentTimeMillis()}" }
        val displayName = if (safeBase.endsWith(".$ext", ignoreCase = true)) safeBase else "$safeBase.$ext"
        val relativePath = relativePathFor(mediaType)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val collection = collectionUriFor(mediaType)
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }

            val resolver = context.contentResolver
            val insertedUri = resolver.insert(collection, values)
                ?: error("MediaStore failed to allocate entry for $displayName")

            try {
                resolver.openOutputStream(insertedUri)?.use { out ->
                    sourceFile.inputStream().use { input -> input.copyTo(out) }
                } ?: error("Unable to open MediaStore output stream for $insertedUri")

                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(insertedUri, values, null, null)
            } catch (t: Throwable) {
                runCatching { resolver.delete(insertedUri, null, null) }
                throw t
            }

            SavedMediaResult(
                contentUri = insertedUri.toString(),
                relativePath = relativePath,
                mimeType = mimeType,
                sizeBytes = sourceFile.length(),
            )
        } else {
            @Suppress("DEPRECATION")
            val baseDir = Environment.getExternalStoragePublicDirectory(legacyDirectoryFor(mediaType))
            val targetDir = File(baseDir, "Cuttle").apply { if (!exists()) mkdirs() }
            val destination = uniqueDestination(targetDir, displayName)
            sourceFile.copyTo(destination, overwrite = true)
            val scannedUri = scanLegacyFile(destination, mimeType)

            SavedMediaResult(
                contentUri = scannedUri?.toString() ?: Uri.fromFile(destination).toString(),
                relativePath = relativePath,
                mimeType = mimeType,
                sizeBytes = destination.length(),
            )
        }
    }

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

    private suspend fun scanLegacyFile(file: File, mimeType: String): Uri? =
        suspendCancellableCoroutine { cont ->
            MediaScannerConnection.scanFile(
                context,
                arrayOf(file.absolutePath),
                arrayOf(mimeType),
            ) { _, uri ->
                if (cont.isActive) cont.resume(uri)
            }
        }

    private fun collectionUriFor(mediaType: MediaType): Uri = when (mediaType) {
        MediaType.VIDEO -> MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        MediaType.AUDIO -> MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        MediaType.IMAGE, MediaType.CAROUSEL -> MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    }

    private fun relativePathFor(mediaType: MediaType): String = when (mediaType) {
        MediaType.VIDEO -> VIDEO_RELATIVE_PATH
        MediaType.AUDIO -> AUDIO_RELATIVE_PATH
        MediaType.IMAGE, MediaType.CAROUSEL -> IMAGE_RELATIVE_PATH
    }

    private fun legacyDirectoryFor(mediaType: MediaType): String = when (mediaType) {
        MediaType.VIDEO -> Environment.DIRECTORY_MOVIES
        MediaType.AUDIO -> Environment.DIRECTORY_MUSIC
        MediaType.IMAGE, MediaType.CAROUSEL -> Environment.DIRECTORY_PICTURES
    }

    private fun defaultExtension(mediaType: MediaType): String = when (mediaType) {
        MediaType.VIDEO -> "mp4"
        MediaType.AUDIO -> "mp3"
        MediaType.IMAGE, MediaType.CAROUSEL -> "jpg"
    }

    private fun defaultMimeType(mediaType: MediaType): String = when (mediaType) {
        MediaType.VIDEO -> "video/mp4"
        MediaType.AUDIO -> "audio/mpeg"
        MediaType.IMAGE, MediaType.CAROUSEL -> "image/jpeg"
    }

    private fun sanitizeFilename(raw: String): String =
        raw.replace(Regex("""[\\/:*?"<>|\u0000-\u001F]"""), "_")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .trimEnd('.')
            .take(80)

    private fun uniqueDestination(dir: File, displayName: String): File {
        var candidate = File(dir, displayName)
        if (!candidate.exists()) return candidate
        val base = displayName.substringBeforeLast('.')
        val ext = displayName.substringAfterLast('.', "")
        var idx = 1
        while (candidate.exists()) {
            val name = if (ext.isNotEmpty()) "$base ($idx).$ext" else "$base ($idx)"
            candidate = File(dir, name)
            idx++
        }
        return candidate
    }

    companion object {
        const val VIDEO_RELATIVE_PATH = "Movies/Cuttle"
        const val AUDIO_RELATIVE_PATH = "Music/Cuttle"
        const val IMAGE_RELATIVE_PATH = "Pictures/Cuttle"
    }
}
