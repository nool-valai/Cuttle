package app.cuttle.feature.auth

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.cuttle.core.database.entity.MediaPlatform
import app.cuttle.core.designsystem.theme.CuttleRadius
import app.cuttle.core.designsystem.theme.CuttleSpacing
import java.net.URI

/**
 * Material 3 modal dialog hosting [IsolatedCookieWebView] when an extraction returns
 * [app.cuttle.data.extractor.ExtractionResult.AuthRequired].
 */
@Composable
fun CookieAuthDialog(
    platform: MediaPlatform,
    targetUrl: String,
    domain: String,
    reason: String,
    onDismiss: () -> Unit,
    onUseCapturedCookies: (domain: String, netscapePayload: String) -> Unit,
) {
    var capturedDomain by remember { mutableStateOf(domain) }
    var capturedPayload by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.86f),
            shape = CuttleRadius.Dialog,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier.padding(CuttleSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(CuttleSpacing.md),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(CuttleSpacing.xs)) {
                    Text(
                        text = "${platform.displayName} Verification",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                IsolatedCookieWebView(
                    targetUrl = targetUrl,
                    platform = platform,
                    onCookiesCaptured = { host, payload ->
                        capturedDomain = host
                        capturedPayload = payload
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(CuttleRadius.Card),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(CuttleSpacing.sm, alignment = androidx.compose.ui.Alignment.End),
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val payload = capturedPayload ?: return@Button
                            onUseCapturedCookies(capturedDomain, payload)
                        },
                        enabled = !capturedPayload.isNullOrBlank(),
                        shape = CuttleRadius.Pill,
                    ) {
                        Text("Use Session & Retry")
                    }
                }
            }
        }
    }
}

/**
 * Isolated ephemeral WebView cookie-grabber surface.
 *
 * Triggered ONLY when an anonymous extraction fails with `AuthRequired`.
 * Exports domain-scoped Netscape-format cookies to `CookieStoreBridge` and clears
 * WebView session storage immediately on dispose.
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
                cookieManager.setAcceptCookie(true)
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        val host = url?.let { runCatching { URI(it).host?.removePrefix("www.") }.getOrNull() }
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
