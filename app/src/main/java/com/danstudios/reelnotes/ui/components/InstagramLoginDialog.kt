package com.danstudios.reelnotes.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.danstudios.reelnotes.R
import com.danstudios.reelnotes.data.network.InstagramSessionManager
import com.danstudios.reelnotes.ui.theme.ClipMemoTheme

private const val FALLBACK_MOBILE_LOGIN_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 15; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

internal fun buildInstagramLoginUserAgent(rawDefaultUserAgent: String?): String {
    val raw = rawDefaultUserAgent?.trim().orEmpty()
    if (raw.isEmpty() || !raw.contains("Android", ignoreCase = true)) {
        return FALLBACK_MOBILE_LOGIN_USER_AGENT
    }

    val sanitized = raw
        .replace("; wv)", ")")
        .replace(Regex("""\bVersion/\d+\.\d+\s+"""), "")

    return when {
        sanitized.contains("Mobile Safari/", ignoreCase = true) -> sanitized
        sanitized.contains("Safari/") -> sanitized.replaceFirst("Safari/", "Mobile Safari/")
        else -> "$sanitized Mobile"
    }
}

internal fun shouldBlockExternalAppRedirect(url: String?): Boolean {
    val normalized = url?.trim()?.lowercase() ?: return false
    if (normalized.isEmpty()) return false
    return normalized.startsWith("intent:") ||
        normalized.startsWith("instagram:") ||
        normalized.startsWith("market:") ||
        normalized.startsWith("https://play.google.com/store") ||
        normalized.startsWith("http://play.google.com/store")
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InstagramLoginDialog(
    onDismiss: () -> Unit,
    onLoginSuccess: () -> Unit
) {
    val colors = ClipMemoTheme.colors
    val withLocalized = rememberLocalizedDialogProviders()
    var isLoading by remember { mutableStateOf(true) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(800)
            if (InstagramSessionManager.isLoggedIn()) {
                android.util.Log.d("InstaLoginDialog", "Session cookie detected via polling! Login success.")
                CookieManager.getInstance().flush()
                onLoginSuccess()
                break
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(16.dp)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.dp, colors.border, RoundedCornerShape(22.dp)),
                shape = RoundedCornerShape(22.dp),
                color = colors.surface
            ) {
                withLocalized {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Header (48dp touch targets)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.instagram_login_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = stringResource(R.string.instagram_login_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                            IconButton(
                                onClick = { webViewRef?.reload() },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = stringResource(R.string.content_desc_refresh),
                                    tint = colors.textSecondary
                                )
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.btn_close),
                                    tint = colors.textPrimary
                                )
                            }
                        }

                        HorizontalDivider(color = colors.border)

                        Box(modifier = Modifier.weight(1f)) {
                            AndroidView(
                                factory = { ctx ->
                                    WebView(ctx).apply {
                                        webViewRef = this
                                        layoutParams = android.view.ViewGroup.LayoutParams(
                                            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                                            android.view.ViewGroup.LayoutParams.MATCH_PARENT
                                        )

                                        settings.apply {
                                            javaScriptEnabled = true
                                            domStorageEnabled = true
                                            databaseEnabled = true
                                            useWideViewPort = true
                                            val rawUa = runCatching { WebSettings.getDefaultUserAgent(ctx) }
                                                .getOrNull() ?: userAgentString
                                            userAgentString = buildInstagramLoginUserAgent(rawUa)
                                            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                        }

                                        val cookieMgr = CookieManager.getInstance()
                                        cookieMgr.setAcceptCookie(true)
                                        cookieMgr.setAcceptThirdPartyCookies(this, true)

                                        webChromeClient = object : android.webkit.WebChromeClient() {
                                            override fun onConsoleMessage(consoleMessage: android.webkit.ConsoleMessage?): Boolean {
                                                android.util.Log.d("InstaLoginDialog", "CONSOLE: [${consoleMessage?.messageLevel()}] ${consoleMessage?.message()}")
                                                return super.onConsoleMessage(consoleMessage)
                                            }
                                        }

                                        webViewClient = object : WebViewClient() {
                                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                                super.onPageStarted(view, url, favicon)
                                                android.util.Log.d("InstaLoginDialog", "onPageStarted: $url")
                                                isLoading = true
                                            }

                                            override fun onPageFinished(view: WebView?, url: String?) {
                                                super.onPageFinished(view, url)
                                                android.util.Log.d("InstaLoginDialog", "onPageFinished: $url")
                                                isLoading = false

                                                if (InstagramSessionManager.isLoggedIn()) {
                                                    android.util.Log.d("InstaLoginDialog", "User logged in! Triggering onLoginSuccess")
                                                    CookieManager.getInstance().flush()
                                                    onLoginSuccess()
                                                }
                                            }

                                            override fun shouldOverrideUrlLoading(view: WebView?, request: android.webkit.WebResourceRequest?): Boolean {
                                                val reqUrl = request?.url?.toString() ?: return false
                                                if (shouldBlockExternalAppRedirect(reqUrl)) {
                                                    android.util.Log.d("InstaLoginDialog", "Blocked external redirect: $reqUrl")
                                                    return true
                                                }
                                                return false
                                            }
                                        }

                                        loadUrl("https://www.instagram.com/accounts/login/")
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )

                            if (isLoading) {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.TopCenter),
                                    color = colors.primary,
                                    trackColor = colors.surfaceElevated
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
