package world.hachimi.app.ui.auth.components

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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readValue
import platform.CoreGraphics.CGRectZero
import platform.Foundation.NSDictionary
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequest
import platform.UIKit.UIColor
import platform.UIKit.UIView
import platform.WebKit.WKScriptMessage
import platform.WebKit.WKScriptMessageHandlerProtocol
import platform.WebKit.WKUserContentController
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.darwin.NSObject
import world.hachimi.app.getPlatform
import world.hachimi.app.logging.Logger
import world.hachimi.app.ui.design.HachimiTheme
import kotlin.math.roundToInt

actual val usesInlineCaptcha: Boolean = true

/**
 * Form-inline Cloudflare Turnstile field for iOS (`WKWebView` + `WKScriptMessageHandler`).
 *
 * Keeps `WKWebView` at `alpha = 0.0` while loading so Compose's `CircularProgressIndicator` stays
 * visible underneath without a blank gap, then fades the painted widget in smoothly once ready.
 *
 * @since 261217
 */
@OptIn(ExperimentalForeignApi::class)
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
                        .onFailure { Logger.w("auth", "Failed to open fallback captcha URL on iOS", it) }
                }
            },
            onRetry = { currentController.refresh() },
            modifier = modifier,
        )
        return
    }

    val cardBgHex = HachimiTheme.colorScheme.surface
        .compositeOver(HachimiTheme.colorScheme.background)
        .toRgbHex()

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
                val messageHandler = remember(challenge.captchaKey, controller.generation, darkTheme) {
                    object : NSObject(), WKScriptMessageHandlerProtocol {
                        override fun userContentController(
                            userContentController: WKUserContentController,
                            didReceiveScriptMessage: WKScriptMessage,
                        ) {
                            val body = didReceiveScriptMessage.body as? NSDictionary
                            when (body?.objectForKey("status") as? String) {
                                "ready" -> widgetLoading = false
                                "token" -> {
                                    widgetLoading = false
                                    val token = body.objectForKey("token") as? String
                                    if (!token.isNullOrBlank()) {
                                        currentController.onToken(token)
                                    }
                                }
                                "expired" -> currentController.onExpired()
                                "passed" -> {
                                    widgetLoading = false
                                    currentController.onVerifiedByPage()
                                }
                                "error" -> {
                                    val detail = body.objectForKey("detail") as? String ?: "error"
                                    Logger.w("auth", "iOS inline Turnstile error: $detail")
                                    widgetLoading = false
                                    revealFinished = true
                                    currentController.onWidgetError()
                                }
                            }
                        }
                    }
                }

                var fadeStarted by remember(challenge.captchaKey, controller.generation, darkTheme) {
                    mutableStateOf(false)
                }

                UIKitView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(65.dp),
                    factory = {
                        val contentController = WKUserContentController().apply {
                            addScriptMessageHandler(messageHandler, name = "hachimiCaptcha")
                        }
                        val config = WKWebViewConfiguration().apply {
                            userContentController = contentController
                        }
                        WKWebView(frame = CGRectZero.readValue(), configuration = config).apply {
                            opaque = false
                            backgroundColor = UIColor.clearColor
                            scrollView.backgroundColor = UIColor.clearColor
                            scrollView.scrollEnabled = false
                            alpha = 0.0
                            if (challenge.siteKey.isNotBlank()) {
                                val baseUrl = extractOriginBaseUrl(challenge.url)
                                val html = buildInlineTurnstileHtml(
                                    siteKey = challenge.siteKey,
                                    darkTheme = darkTheme,
                                    bgHex = cardBgHex,
                                    containerWidthDp = containerWidthDp,
                                )
                                loadHTMLString(html, baseURL = NSURL.URLWithString(baseUrl))
                            } else {
                                val sep = if ('?' in challenge.url) '&' else '?'
                                val embedUrl = "${challenge.url}${sep}embed=1&theme=${if (darkTheme) "dark" else "light"}"
                                NSURL.URLWithString(embedUrl)?.let { nsUrl ->
                                    loadRequest(NSURLRequest.requestWithURL(nsUrl))
                                }
                            }
                        }
                    },
                    update = { webView ->
                        if (!widgetLoading && !fadeStarted) {
                            fadeStarted = true
                            UIView.animateWithDuration(
                                duration = 0.16,
                                animations = { webView.alpha = 1.0 },
                                completion = { revealFinished = true },
                            )
                        }
                    },
                    onRelease = { webView ->
                        webView.stopLoading()
                        webView.configuration.userContentController.removeScriptMessageHandlerForName("hachimiCaptcha")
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
