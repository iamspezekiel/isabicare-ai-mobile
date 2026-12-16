package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.remote.FlutterwaveConfig
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.SuccessGreen

/**
 * Full-screen in-app Flutterwave Checkout WebView.
 *
 * Security hardening:
 * - Initial URL is validated against [FlutterwaveConfig.isAllowedCheckoutUrl].
 * - File/content access, universal file access, mixed content, and popups are disabled.
 * - SSL errors are strictly cancelled (never bypassed).
 * - Navigation only permits HTTPS public hosts (for Flutterwave + bank 3DS auth) or the
 *   `isabicare://wallet` callback redirect, which is intercepted in-app to trigger verification.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FlutterwaveInAppCheckoutDialog(
    checkoutUrl: String,
    title: String = "Secure Card Checkout",
    expectedTxRef: String? = null,
    onRedirectCompleted: (status: String, txRef: String?, transactionId: String?) -> Unit,
    onBlockedUrl: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val isValidStartUrl = remember(checkoutUrl) {
        FlutterwaveConfig.isAllowedCheckoutUrl(checkoutUrl)
    }

    LaunchedEffect(isValidStartUrl, checkoutUrl) {
        if (!isValidStartUrl) {
            onBlockedUrl("Blocked unrecognized checkout URL.")
            onDismiss()
        }
    }

    if (!isValidStartUrl) return

    var loadProgress by remember { mutableIntStateOf(10) }
    var isLoading by remember { mutableStateOf(true) }
    var pageError by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var hasHandledRedirect by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                loadUrl("about:blank")
                destroy()
            }
            webViewRef = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .testTag("flutterwave_inapp_checkout_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Clean flat top bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("flutterwave_checkout_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close checkout",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Encrypted connection",
                            tint = SuccessGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = {
                            pageError = null
                            isLoading = true
                            webViewRef?.reload()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("flutterwave_checkout_reload_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reload checkout",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (isLoading && loadProgress < 100) {
                    LinearProgressIndicator(
                        progress = { (loadProgress.coerceIn(5, 100)) / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                } else {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    allowFileAccess = false
                                    allowContentAccess = false
                                    @Suppress("DEPRECATION")
                                    allowFileAccessFromFileURLs = false
                                    @Suppress("DEPRECATION")
                                    allowUniversalAccessFromFileURLs = false
                                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        safeBrowsingEnabled = true
                                    }
                                    setSupportMultipleWindows(false)
                                    javaScriptCanOpenWindowsAutomatically = false
                                    loadWithOverviewMode = true
                                    useWideViewPort = true
                                }
                                CookieManager.getInstance().setAcceptCookie(true)
                                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        loadProgress = newProgress
                                        isLoading = newProgress < 100
                                    }
                                }

                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val targetUrl = request?.url?.toString().orEmpty()
                                        if (targetUrl.isBlank()) return true

                                        // 1. Intercept IsabiCare callback redirect directly in-app
                                        if (isAppPaymentCallbackUrl(targetUrl)) {
                                            if (!hasHandledRedirect) {
                                                hasHandledRedirect = true
                                                val parsed = Uri.parse(targetUrl)
                                                val status = parsed.getQueryParameter("status")
                                                    ?.trim()
                                                    ?.lowercase()
                                                    .orEmpty()
                                                val txRef = FlutterwaveConfig.sanitizeTxRef(
                                                    parsed.getQueryParameter("tx_ref")
                                                        ?: parsed.getQueryParameter("reference")
                                                ) ?: expectedTxRef
                                                val txId = FlutterwaveConfig.sanitizeTransactionId(
                                                    parsed.getQueryParameter("transaction_id")
                                                )
                                                onRedirectCompleted(status, txRef, txId)
                                            }
                                            return true
                                        }

                                        // 2. Allow only secure HTTPS public hosts (Flutterwave + 3DS bank verification)
                                        if (!isSafePaymentWebUrl(targetUrl)) {
                                            onBlockedUrl("Blocked unsafe payment redirect.")
                                            return true
                                        }

                                        return false
                                    }

                                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                        pageError = null
                                        isLoading = true
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        isLoading = false
                                        loadProgress = 100
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?
                                    ) {
                                        if (request?.isForMainFrame == true) {
                                            val failingUrl = request.url?.toString().orEmpty()
                                            if (isAppPaymentCallbackUrl(failingUrl)) {
                                                return
                                            }
                                            isLoading = false
                                            pageError = "Unable to load secure checkout. Check your internet connection and try again."
                                        }
                                    }

                                    override fun onReceivedSslError(
                                        view: WebView?,
                                        handler: SslErrorHandler?,
                                        error: SslError?
                                    ) {
                                        // Strictly refuse insecure TLS connections
                                        handler?.cancel()
                                        isLoading = false
                                        pageError = "Secure TLS connection could not be verified. Checkout was stopped to protect your card."
                                    }
                                }

                                webViewRef = this
                                loadUrl(checkoutUrl)
                            }
                        }
                    )

                    if (pageError != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.background,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
                                    tonalElevation = 2.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.padding(24.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(54.dp)
                                                .background(
                                                    EmergencyRed.copy(alpha = 0.12f),
                                                    RoundedCornerShape(16.dp)
                                                )
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Warning,
                                                contentDescription = "Checkout error",
                                                tint = EmergencyRed,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                        Text(
                                            text = "Checkout Interrupted",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = pageError.orEmpty(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            OutlinedButton(
                                                onClick = onDismiss,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                            ) {
                                                Text("Close", fontWeight = FontWeight.SemiBold)
                                            }
                                            Button(
                                                onClick = {
                                                    pageError = null
                                                    isLoading = true
                                                    webViewRef?.loadUrl(checkoutUrl)
                                                },
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                            ) {
                                                Text("Retry", fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun isAppPaymentCallbackUrl(url: String): Boolean {
    val parsed = try {
        Uri.parse(url)
    } catch (_: Exception) {
        return false
    }
    return parsed.scheme.equals("isabicare", ignoreCase = true) &&
        parsed.host.equals("wallet", ignoreCase = true)
}

internal fun isSafePaymentWebUrl(url: String): Boolean {
    val parsed = try {
        Uri.parse(url)
    } catch (_: Exception) {
        return false
    }
    if (!parsed.scheme.equals("https", ignoreCase = true)) return false
    val host = parsed.host?.lowercase()?.trim().orEmpty()
    if (host.isBlank() || !host.contains('.')) return false
    if (host == "localhost" || host.endsWith(".local") || host.endsWith(".internal")) return false
    if (host == "0.0.0.0" || host == "::1" || host.startsWith("127.")) return false
    if (host.startsWith("10.") || host.startsWith("192.168.") || host.startsWith("169.254.")) return false
    if (host.startsWith("172.")) {
        val secondOctet = host.split('.').getOrNull(1)?.toIntOrNull()
        if (secondOctet != null && secondOctet in 16..31) return false
    }
    return true
}
