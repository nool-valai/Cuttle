package app.cuttle.data.download

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.cuttle.core.database.dao.DownloadDao
import app.cuttle.core.database.entity.DownloadEntity
import app.cuttle.core.database.entity.DownloadStatus
import app.cuttle.core.database.entity.MediaType
import app.cuttle.core.device.DeviceCapabilities
import app.cuttle.core.device.DeviceTier
import app.cuttle.core.media.MediaStoreManager
import app.cuttle.data.extractor.CookieStoreBridge
import app.cuttle.data.extractor.ExtractionResult
import app.cuttle.data.extractor.YtDlpExtractor
import com.yausername.youtubedl_android.YoutubeDLRequest
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.atomic.AtomicLong

/**
 * Background download worker powered by WorkManager + Hilt.
 *
 * - Runs `yt-dlp` (with FFmpeg) for video/audio OR OkHttp for static images/carousels.
 * - Throttles progress updates based on [DeviceTier] to stay silky on low-RAM devices.
 * - Posts a `dataSync` foreground notification with live progress and a Cancel action.
 * - Moves finished files into MediaStore, persists the `content://` URI in Room, and
 *   always removes temp cache files.
 */
@HiltWorker
class DownloadWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val downloadDao: DownloadDao,
    private val ytDlpExtractor: YtDlpExtractor,
    private val cookieStoreBridge: CookieStoreBridge,
    private val mediaStoreManager: MediaStoreManager,
    private val okHttpClient: OkHttpClient,
    private val deviceCapabilities: DeviceCapabilities,
    private val json: Json,
) : CoroutineWorker(appContext, params) {

    private val notificationManager =
        appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private val progressThrottleMs: Long = when (deviceCapabilities.tier) {
        DeviceTier.HIGH_SHADER -> 250L
        DeviceTier.STANDARD_TRANSLUCENT -> 650L
    }

    override suspend fun doWork(): Result {
        val downloadId = inputData.getLong(KEY_DOWNLOAD_ID, -1L)
        if (downloadId <= 0L) return Result.failure()

        val entity = downloadDao.getById(downloadId) ?: return Result.failure()
        val processId = "$WORK_TAG_PREFIX$downloadId"
        val tempDir = File(applicationContext.cacheDir, "downloads/$downloadId").apply {
            if (exists()) deleteRecursively()
            mkdirs()
        }

        ensureNotificationChannel()
        val notificationId = NOTIFICATION_ID_BASE + (downloadId % 10000).toInt()
        setForegroundSafe(createForegroundInfo(notificationId, entity.title, 0, "Preparing…"))

        downloadDao.updateProgress(
            id = entity.id,
            status = DownloadStatus.RUNNING,
            progressPercent = 0,
        )

        val allowCookies = inputData.getBoolean(KEY_ALLOW_COOKIES, entity.usedAuthCookies)
        val imageUrls = inputData.getString(KEY_IMAGE_URLS_JSON)
            ?.let { runCatching { json.decodeFromString<List<String>>(it) }.getOrNull() }
            .orEmpty()
        val customFormatId = inputData.getString(KEY_FORMAT_ID)

        return try {
            val saved = if (imageUrls.isNotEmpty() || entity.mediaType == MediaType.IMAGE || entity.mediaType == MediaType.CAROUSEL) {
                runDirectImageDownload(entity, imageUrls, tempDir, notificationId)
            } else {
                runYtDlpDownload(entity, customFormatId, allowCookies, processId, tempDir, notificationId)
            }

            downloadDao.markCompleted(
                id = entity.id,
                mediaStoreUri = saved.contentUri,
                relativePath = saved.relativePath,
                fileSizeBytes = saved.sizeBytes,
                mimeType = saved.mimeType,
            )
            postCompletionNotification(notificationId, entity.title, success = true)
            Result.success()
        } catch (cancel: CancellationException) {
            ytDlpExtractor.cancelProcess(processId)
            downloadDao.updateProgress(
                id = entity.id,
                status = DownloadStatus.CANCELLED,
                progressPercent = entity.progressPercent,
            )
            notificationManager.cancel(notificationId)
            throw cancel
        } catch (throwable: Throwable) {
            val rawMessage = throwable.message.orEmpty()
            val classified = ytDlpExtractor.classifyFailure(rawMessage, entity.platform, entity.sourceUrl)
            val errorCode = if (classified is ExtractionResult.AuthRequired) "AUTH_REQUIRED" else "DOWNLOAD_ERROR"
            val errorMessage = when (classified) {
                is ExtractionResult.AuthRequired -> classified.reason
                is ExtractionResult.Error -> classified.error.message
                else -> rawMessage.ifBlank { "Download failed." }
            }
            downloadDao.updateProgress(
                id = entity.id,
                status = DownloadStatus.FAILED,
                progressPercent = entity.progressPercent,
                errorCode = errorCode,
                errorMessage = errorMessage,
            )
            postCompletionNotification(notificationId, entity.title, success = false, subtitle = errorMessage)
            Result.failure()
        } finally {
            runCatching { tempDir.deleteRecursively() }
        }
    }

    private suspend fun runYtDlpDownload(
        entity: DownloadEntity,
        customFormatId: String?,
        allowCookies: Boolean,
        processId: String,
        tempDir: File,
        notificationId: Int,
    ) = withContext(Dispatchers.IO) {
        val cookieFile = if (allowCookies) {
            cookieStoreBridge.getActiveCookieFile(entity.platform)
        } else {
            null
        }

        val request = YoutubeDLRequest(entity.sourceUrl).apply {
            addOption("--no-playlist")
            addOption("--no-mtime")
            addOption("-o", File(tempDir, "%(title).70s.%(ext)s").absolutePath)

            if (cookieFile != null && cookieFile.exists()) {
                addOption("--cookies", cookieFile.absolutePath)
            }

            when (entity.mediaType) {
                MediaType.AUDIO -> {
                    val audioFormat = audioFormatFromPreset(entity.formatPreset)
                    addOption("-x")
                    addOption("--audio-format", audioFormat)
                    addOption("--audio-quality", "0")
                    if (!customFormatId.isNullOrBlank()) {
                        addOption("-f", customFormatId)
                    } else {
                        addOption("-f", "bestaudio/best")
                    }
                }
                else -> {
                    val selector = videoSelectorFromPreset(entity.formatPreset, customFormatId)
                    addOption("-f", selector)
                    val mergeExt = if (entity.formatPreset.contains("WebM", ignoreCase = true)) "webm" else "mp4"
                    addOption("--merge-output-format", mergeExt)
                }
            }
        }

        val lastUpdateMs = AtomicLong(0L)
        val callbackScope = CoroutineScope(Dispatchers.IO)

        val response = ytDlpExtractor.executeDownload(request, processId) { progress, etaInSeconds, _ ->
            val now = SystemClock.elapsedRealtime()
            val clamped = progress.coerceIn(0f, 100f).toInt()
            if (now - lastUpdateMs.get() >= progressThrottleMs || clamped == 100) {
                lastUpdateMs.set(now)
                val etaText = if (etaInSeconds > 0) "$clamped% · ETA ${etaInSeconds}s" else "$clamped%"
                callbackScope.launch {
                    downloadDao.updateProgress(entity.id, DownloadStatus.RUNNING, clamped)
                }
                notificationManager.notify(
                    notificationId,
                    buildProgressNotification(entity.title, clamped, etaText).build(),
                )
            }
        }

        if (isStopped) {
            ytDlpExtractor.cancelProcess(processId)
            throw CancellationException("Download cancelled by user")
        }

        if (response.exitCode != 0) {
            error(response.err.ifBlank { response.out.ifBlank { "yt-dlp exit code ${response.exitCode}" } })
        }

        val outputFile = tempDir.walkTopDown()
            .filter { it.isFile && it.length() > 0L && !it.name.endsWith(".part") && !it.name.endsWith(".ytdl") }
            .maxByOrNull { it.length() }
            ?: error("Download finished, but no output file was produced.")

        mediaStoreManager.saveFileToMediaStore(
            sourceFile = outputFile,
            desiredTitle = entity.title,
            mediaType = entity.mediaType,
        )
    }

    private suspend fun runDirectImageDownload(
        entity: DownloadEntity,
        imageUrls: List<String>,
        tempDir: File,
        notificationId: Int,
    ) = withContext(Dispatchers.IO) {
        val urls = if (imageUrls.isNotEmpty()) imageUrls else listOf(entity.sourceUrl)
        var lastSaved: app.cuttle.core.media.SavedMediaResult? = null
        var totalSize = 0L

        urls.forEachIndexed { index, url ->
            if (isStopped) throw CancellationException("Image download cancelled")

            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36")
                .build()

            okHttpClient.newCall(req).execute().use { response ->
                if (!response.isSuccessful) {
                    error("HTTP ${response.code} downloading image ${index + 1}/${urls.size}")
                }
                val contentType = response.header("Content-Type")?.substringBefore(';')?.trim()
                val ext = when {
                    contentType?.contains("png") == true -> "png"
                    contentType?.contains("webp") == true -> "webp"
                    else -> "jpg"
                }
                val tempFile = File(tempDir, "img_${index + 1}.$ext")
                response.body.byteStream().use { input ->
                    tempFile.outputStream().use { out -> input.copyTo(out) }
                }

                val nameSuffix = if (urls.size > 1) " (${index + 1})" else ""
                val saved = mediaStoreManager.saveFileToMediaStore(
                    sourceFile = tempFile,
                    desiredTitle = "${entity.title}$nameSuffix",
                    mediaType = MediaType.IMAGE,
                    explicitMimeType = contentType,
                )
                lastSaved = saved
                totalSize += saved.sizeBytes

                val pct = (((index + 1).toFloat() / urls.size) * 100f).toInt()
                downloadDao.updateProgress(entity.id, DownloadStatus.RUNNING, pct)
                notificationManager.notify(
                    notificationId,
                    buildProgressNotification(entity.title, pct, "Saved ${index + 1}/${urls.size}").build(),
                )
            }
        }

        val finalResult = lastSaved ?: error("No images were saved.")
        finalResult.copy(sizeBytes = totalSize)
    }

    private fun videoSelectorFromPreset(preset: String, customFormatId: String?): String {
        if (!customFormatId.isNullOrBlank()) {
            return "$customFormatId+bestaudio/$customFormatId/best"
        }
        return when {
            "1080" in preset -> "bestvideo[height<=1080]+bestaudio/best[height<=1080]/best"
            "720" in preset -> "bestvideo[height<=720]+bestaudio/best[height<=720]/best"
            "480" in preset -> "bestvideo[height<=480]+bestaudio/best[height<=480]/best"
            else -> "bestvideo+bestaudio/best"
        }
    }

    private fun audioFormatFromPreset(preset: String): String = when {
        "M4A" in preset.uppercase() -> "m4a"
        "OPUS" in preset.uppercase() -> "opus"
        "FLAC" in preset.uppercase() -> "flac"
        else -> "mp3"
    }

    private suspend fun setForegroundSafe(info: ForegroundInfo) {
        runCatching { setForeground(info) }
    }

    private fun createForegroundInfo(
        notificationId: Int,
        title: String,
        progress: Int,
        subtitle: String,
    ): ForegroundInfo {
        val notification = buildProgressNotification(title, progress, subtitle).build()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                notificationId,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            ForegroundInfo(notificationId, notification)
        }
    }

    private fun buildProgressNotification(
        title: String,
        progress: Int,
        subtitle: String,
    ): NotificationCompat.Builder {
        val cancelIntent = WorkManager.getInstance(applicationContext).createCancelPendingIntent(id)
        return NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, progress, progress == 0)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Cancel", cancelIntent)
    }

    private fun postCompletionNotification(
        notificationId: Int,
        title: String,
        success: Boolean,
        subtitle: String? = null,
    ) {
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(
                if (success) android.R.drawable.stat_sys_download_done
                else android.R.drawable.stat_notify_error,
            )
            .setContentTitle(if (success) "Downloaded" else "Download failed")
            .setContentText(subtitle ?: title)
            .setAutoCancel(true)
            .build()
        notificationManager.notify(notificationId, notification)
    }

    private fun ensureNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Cuttle Downloads",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Active media download progress and controls"
        }
        notificationManager.createNotificationChannel(channel)
    }

    companion object {
        const val KEY_DOWNLOAD_ID = "download_id"
        const val KEY_ALLOW_COOKIES = "allow_cookies"
        const val KEY_FORMAT_ID = "format_id"
        const val KEY_IMAGE_URLS_JSON = "image_urls_json"
        const val WORK_TAG_PREFIX = "cuttle_download_"

        private const val CHANNEL_ID = "cuttle_downloads"
        private const val NOTIFICATION_ID_BASE = 42000
    }
}
