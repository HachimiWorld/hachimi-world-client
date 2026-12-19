package world.hachimi.app.ui.auth.components

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import world.hachimi.app.getPlatform
import world.hachimi.app.logging.Logger
import world.hachimi.app.ui.design.HachimiTheme
import kotlin.math.roundToInt

actual val usesInlineCaptcha: Boolean = true

/**
 * Form-inline Cloudflare Turnstile field for Android (`android.webkit.WebView`, 100% FOSS /
 * F-Droid compatible).
 *
 * Keeps `WebView` at `alpha = 0f` while loading so Compose's `CircularProgressIndicator` remains
 * visible underneath without a blank gap, then fades the painted Turnstile widget in smoothly once
 * ready.
 *
 * @since 261217
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
actual fun InlineCaptchaField(
    controller: InlineCaptchaController,
    darkTheme: Boolean,
    modifier: Modifier,
) {
    DisposableEffect(controller, darkTheme) {
        controller.ensurePrepared()
        onDispose {
            controller.reset()
        }
    }

    if (controller.alreadyPassedByMock) {
        return
    }

    val challenge = controller.challenge
    val settled = LocalAuthPageSettled.current
    val currentController by rememberUpdatedState(controller)

    if (controller.fallbackMode && controller.verifiedKey == null) {
        InlineCaptchaFallbackBar(
            hasBrowserUrl = challenge != null,
            onOpenBrowser = {
                challenge?.url?.let { url ->
                    runCatching { getPlatform().openUrl(url) }
                        .onFailure { Logger.w("auth", "Failed to open fallback Custom Tab", it) }
                }
            },
            onRetry = { currentController.refresh() },
            modifier = modifier,
        )
        return
    }

    val cardBgColor = HachimiTheme.colorScheme.surface
        .compositeOver(HachimiTheme.colorScheme.background)
    val cardBgArgb = cardBgColor.toArgb()
    val cardBgHex = cardBgColor.toRgbHex()

    var widgetLoading by remember(challenge?.captchaKey, controller.generation, darkTheme) {
        mutableStateOf(true)
    }
    var revealFinished by remember(challenge?.captchaKey, controller.generation, darkTheme) {
        mutableStateOf(false)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(65.dp),
        contentAlignment = Alignment.Center,
    ) {
        val containerWidthDp = maxWidth.value.roundToInt().coerceAtLeast(180)
        val useFlexibleWidth = containerWidthDp >= 300

        if (!settled || challenge == null || widgetLoading || !revealFinished) {
            InlineCaptchaLoadingPlaceholder()
        }

        if (settled && challenge != null) {
            key(
                challenge.captchaKey,
                challenge.siteKey,
                controller.generation,
                darkTheme,
                useFlexibleWidth,
            ) {
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(65.dp),
                    factory = { context ->
                        try {
                            val mainHandler = Handler(Looper.getMainLooper())
                            WebView(context).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                )
                                setBackgroundColor(cardBgArgb)
                                alpha = 0f
                                isVerticalScrollBarEnabled = false
                                isHorizontalScrollBarEnabled = false
                                overScrollMode = View.OVER_SCROLL_NEVER
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                runCatching {
                                    CookieManager.getInstance().setAcceptCookie(true)
                                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                }
                                webChromeClient = WebChromeClient()
                                webViewClient = WebViewClient()
                                addJavascriptInterface(
                                    object {
                                        @JavascriptInterface
                                        fun onReady() {
                                            mainHandler.post { widgetLoading = false }
                                        }

                                        @JavascriptInterface
                                        fun onToken(token: String) {
                                            mainHandler.post {
                                                widgetLoading = false
                                                currentController.onToken(token)
                                            }
                                        }

                                        @JavascriptInterface
                                        fun onExpired() {
                                            mainHandler.post { currentController.onExpired() }
                                        }

                                        @JavascriptInterface
                                        fun onSolved(@Suppress("UNUSED_PARAMETER") captchaKey: String) {
                                            mainHandler.post {
                                                widgetLoading = false
                                                currentController.onVerifiedByPage()
                                            }
                                        }

                                        @JavascriptInterface
                                        fun onError(detail: String) {
                                            Logger.w("auth", "Android inline Turnstile error: $detail")
                                            mainHandler.post {
                                                widgetLoading = false
                                                revealFinished = true
                                                currentController.onWidgetError()
                                            }
                                        }
                                    },
                                    "HachimiCaptcha",
                                )
                                if (challenge.siteKey.isNotBlank()) {
                                    val baseUrl = extractOriginBaseUrl(challenge.url)
                                    val html = buildInlineTurnstileHtml(
                                        siteKey = challenge.siteKey,
                                        darkTheme = darkTheme,
                                        bgHex = cardBgHex,
                                        containerWidthDp = containerWidthDp,
                                    )
                                    loadDataWithBaseURL(baseUrl, html, "text/html", "UTF-8", baseUrl)
                                } else {
                                    val sep = if ('?' in challenge.url) '&' else '?'
                                    loadUrl("${challenge.url}${sep}embed=1&theme=${if (darkTheme) "dark" else "light"}")
                                }
                            }
                        } catch (e: Throwable) {
                            Logger.w("auth", "System WebView unavailable, showing browser fallback", e)
                            widgetLoading = false
                            revealFinished = true
                            currentController.onWidgetError()
                            View(context)
                        }
                    },
                    update = { view ->
                        if (!widgetLoading && view is WebView && view.tag != "revealing") {
                            view.tag = "revealing"
                            view.animate()
                                .alpha(1f)
                                .setDuration(160L)
                                .withEndAction { revealFinished = true }
                                .start()
                        }
                    },
                    onRelease = { view ->
                        runCatching {
                            (view as? WebView)?.apply {
                                animate().cancel()
                                stopLoading()
                                removeJavascriptInterface("HachimiCaptcha")
                                destroy()
                            }
                        }
                    },
                )
            }
        }
    }
}

@Composable
actual fun PlatformCaptchaDialog(
    challenge: ActiveCaptchaChallenge,
    darkTheme: Boolean,
    onVerifiedByPage: () -> Unit,
    onCancel: () -> Unit,
) = Unit

@Composable
actual fun PrewarmCaptchaEffect() = Unit
