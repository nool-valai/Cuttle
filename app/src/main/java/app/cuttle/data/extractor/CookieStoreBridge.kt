package app.cuttle.data.extractor

import android.content.Context
import app.cuttle.core.database.dao.AuthCookieDao
import app.cuttle.core.database.entity.AuthCookieEntity
import app.cuttle.core.database.entity.MediaPlatform
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Isolated Netscape cookie file store inside `filesDir/cookies/` (excluded from Android backup).
 * Cookies are never loaded unless an extraction failed with AUTH_REQUIRED / AGE_RESTRICTED
 * and the user explicitly opted in.
 */
@Singleton
class CookieStoreBridge @Inject constructor(
    @ApplicationContext private val context: Context,
    private val authCookieDao: AuthCookieDao,
) {
    private val cookiesDir: File
        get() = File(context.filesDir, "cookies").apply { if (!exists()) mkdirs() }

    suspend fun getActiveCookieFile(platform: MediaPlatform): File? = withContext(Dispatchers.IO) {
        val entry = authCookieDao.getActiveForPlatform(platform) ?: return@withContext null
        val file = File(cookiesDir, entry.cookieFileName)
        file.takeIf { it.exists() && it.length() > 0L }
    }

    suspend fun saveNetscapeCookies(
        domain: String,
        platform: MediaPlatform,
        netscapePayload: String,
    ): File = withContext(Dispatchers.IO) {
        val safeName = "${platform.name.lowercase()}_${domain.replace(Regex("[^a-zA-Z0-9._-]"), "_")}.txt"
        val target = File(cookiesDir, safeName)
        target.writeText(netscapePayload)
        authCookieDao.upsert(
            AuthCookieEntity(
                domain = domain,
                platform = platform,
                cookieFileName = safeName,
            ),
        )
        target
    }

    suspend fun clearCookiesForDomain(domain: String) = withContext(Dispatchers.IO) {
        cookiesDir.listFiles()?.forEach { file ->
            if (file.name.contains(domain.replace(Regex("[^a-zA-Z0-9._-]"), "_"))) {
                file.delete()
            }
        }
        authCookieDao.deleteByDomain(domain)
    }

    suspend fun clearAllCookies() = withContext(Dispatchers.IO) {
        cookiesDir.listFiles()?.forEach { it.delete() }
        authCookieDao.clearAll()
    }
}
