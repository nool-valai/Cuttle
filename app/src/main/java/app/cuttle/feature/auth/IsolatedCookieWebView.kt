package app.cuttle.feature.auth

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import app.cuttle.core.database.entity.MediaPlatform

/**
 * Isolated ephemeral WebView cookie-grabber surface.
 *
 * Triggered ONLY when an anonymous extraction fails with `AuthRequired` or
 * `AgeRestricted`. Exports domain-scoped Netscape-format cookies to
 * `CookieStoreBridge` and clears WebView session storage immediately on dispose.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun IsolatedCookieWebView(
    targetUrl: String,
    platform: MediaPlatform,
    onCookiesCaptured: (domain: String, netscapePayload: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cookieManager = CookieManager.getInstance()

    DisposableEffect(Unit) {
        onDispose {
            // Keep the WebView session ephemeral once cookies are handed off.
            cookieManager.removeAllCookies(null)
            cookieManager.flush()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.saveFormData = false
                cookieManager.setAcceptCookie(true)
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        val host = url?.let { runCatching { java.net.URI(it).host }.getOrNull() }
                            ?: platform.hostHints.firstOrNull()
                            ?: return
                        val rawCookies = cookieManager.getCookie(url) ?: return
                        if (rawCookies.isNotBlank()) {
                            onCookiesCaptured(host, toNetscapeFormat(host, rawCookies))
                        }
                    }
                }
                loadUrl(targetUrl)
            }
        },
    )
}

private fun toNetscapeFormat(domain: String, cookieHeader: String): String = buildString {
    appendLine("# Netscape HTTP Cookie File")
    cookieHeader.split(";")
        .map { it.trim() }
        .filter { it.contains("=") }
        .forEach { pair ->
            val idx = pair.indexOf('=')
            val name = pair.substring(0, idx).trim()
            val value = pair.substring(idx + 1).trim()
            appendLine(".$domain\tTRUE\t/\tTRUE\t0\t$name\t$value")
        }
}
