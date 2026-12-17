package world.hachimi.app.ui.auth.components

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.auth_captcha_inline_message
import hachimiworld.composeapp.generated.resources.auth_captcha_open_browser
import hachimiworld.composeapp.generated.resources.auth_captcha_title
import hachimiworld.composeapp.generated.resources.common_cancel
import org.jetbrains.compose.resources.stringResource
import world.hachimi.app.getPlatform
import world.hachimi.app.logging.Logger
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.AlertDialog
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
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(Res.string.auth_captcha_inline_message),
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = HachimiTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier.fillMaxWidth().height(160.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxWidth().height(160.dp),
                        factory = { context ->
                            try {
                                val mainHandler = Handler(Looper.getMainLooper())
                                WebView(context).apply {
                                    setBackgroundColor(Color.TRANSPARENT)
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    webViewClient = WebViewClient()
                                    addJavascriptInterface(
                                        object {
                                            @JavascriptInterface
                                            fun onSolved(@Suppress("UNUSED_PARAMETER") captchaKey: String) {
                                                mainHandler.post { currentOnVerified() }
                                            }

                                            @JavascriptInterface
                                            fun onError(detail: String) {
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
