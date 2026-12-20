package app.cuttle.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Metadata for optional domain-scoped cookie files captured by the isolated WebView
 * cookie grabber after an auth/age restriction error.
 *
 * Raw cookie payloads stay strictly inside app-private `filesDir/cookies/` (excluded from backup).
 */
@Entity(tableName = "auth_cookies")
data class AuthCookieEntity(
    @PrimaryKey
    val domain: String,

    val platform: MediaPlatform,

    @ColumnInfo(name = "cookie_file_name")
    val cookieFileName: String,

    @ColumnInfo(name = "granted_at_epoch_ms")
    val grantedAtEpochMs: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "expires_at_epoch_ms")
    val expiresAtEpochMs: Long? = null,

    @ColumnInfo(name = "is_active")
    val isActive: Boolean = true,
)
