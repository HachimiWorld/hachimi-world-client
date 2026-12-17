package world.hachimi.app.ui.auth.components

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.auth_captcha_open_browser
import hachimiworld.composeapp.generated.resources.auth_captcha_title
import hachimiworld.composeapp.generated.resources.common_cancel
import org.jetbrains.compose.resources.stringResource
import world.hachimi.app.getPlatform
import world.hachimi.app.logging.Logger
import world.hachimi.app.ui.design.components.AlertDialog
import world.hachimi.app.ui.design.components.CircularProgressIndicator
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.TextButton

@SuppressLint("SetJavaScriptEnabled")
@Composable
actual fun PlatformCaptchaModal(
    challenge: ActiveCaptchaChallenge,
    darkTheme: Boolean,
    submitting: Boolean,
    onSubmitToken: (String) -> Unit,
    onVerifiedByPage: () -> Unit,
    onCancel: () -> Unit,
) {
    val currentOnVerified by rememberUpdatedState(onVerifiedByPage)
    var webViewFailed by remember(challenge.captchaKey) { mutableStateOf(false) }
    var webViewLoading by remember(challenge.captchaKey) { mutableStateOf(true) }
    var webViewRef by remember(challenge.captchaKey) { mutableStateOf<WebView?>(null) }
    val embedUrl = remember(challenge.captchaKey, darkTheme) {
        val sep = if ('?' in challenge.url) '&' else '?'
        "${challenge.url}${sep}embed=1&theme=${if (darkTheme) "dark" else "light"}"
    }

    DisposableEffect(challenge.captchaKey) {
        onDispose {
            runCatching {
                webViewRef?.stopLoading()
                webViewRef?.destroy()
                webViewRef = null
            }
        }
    }

    if (webViewFailed) {
        AutoWaitingCaptchaDialog(
            onReopen = {
                runCatching { getPlatform().openUrl(challenge.url) }
                    .onFailure { Logger.w("auth", "Failed to open fallback Custom Tab", it) }
            },
            onCancel = onCancel,
        )
        return
    }

    AlertDialog(
        onDismissRequest = onCancel,
        title = {
            Text(stringResource(Res.string.auth_captcha_title))
        },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth().height(96.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (webViewLoading || submitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.5.dp,
                    )
                }
                AndroidView(
                    modifier = Modifier.fillMaxWidth().height(96.dp),
                    factory = { context ->
                        try {
                            val mainHandler = Handler(Looper.getMainLooper())
                            WebView(context).apply {
                                setBackgroundColor(Color.TRANSPARENT)
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.loadWithOverviewMode = true
                                settings.useWideViewPort = true
                                runCatching {
                                    CookieManager.getInstance().setAcceptCookie(true)
                                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                }
                                webViewClient = WebViewClient()
                                addJavascriptInterface(
                                    object {
                                        @JavascriptInterface
                                        fun onReady() {
                                            mainHandler.post { webViewLoading = false }
                                        }

                                        @JavascriptInterface
                                        fun onSolved(@Suppress("UNUSED_PARAMETER") captchaKey: String) {
                                            mainHandler.post { currentOnVerified() }
                                        }

                                        @JavascriptInterface
                                        fun onError(detail: String) {
                                            mainHandler.post { webViewLoading = false }
                                            Logger.w("auth", "Android WebView Turnstile error: $detail")
                                        }
                                    },
                                    "HachimiCaptcha"
                                )
                                loadUrl(embedUrl)
                                webViewRef = this
                            }
                        } catch (e: Throwable) {
                            Logger.w("auth", "System WebView unavailable, falling back to Custom Tabs", e)
                            webViewFailed = true
                            runCatching { getPlatform().openUrl(challenge.url) }
                            android.view.View(context)
                        }
                    },
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text(stringResource(Res.string.common_cancel))
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    runCatching { getPlatform().openUrl(challenge.url) }
                        .onFailure { Logger.w("auth", "Failed to open captcha in browser", it) }
                }
            ) {
                Text(stringResource(Res.string.auth_captcha_open_browser))
            }
        },
    )
}

actual val usesInlineCaptcha: Boolean = false

@Composable
actual fun InlineCaptchaField(
    controller: InlineCaptchaController,
    darkTheme: Boolean,
    modifier: Modifier,
) = Unit

@Composable
actual fun PrewarmCaptchaEffect() = Unit
