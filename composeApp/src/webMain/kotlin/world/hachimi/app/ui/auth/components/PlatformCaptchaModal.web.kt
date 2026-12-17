package world.hachimi.app.ui.auth.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.HtmlElementView
import androidx.compose.ui.zIndex
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.auth_captcha_open_browser
import hachimiworld.composeapp.generated.resources.auth_captcha_title
import hachimiworld.composeapp.generated.resources.common_cancel
import hachimiworld.composeapp.generated.resources.reload_retry
import kotlinx.browser.document
import org.jetbrains.compose.resources.stringResource
import org.w3c.dom.HTMLDivElement
import org.w3c.dom.HTMLElement
import world.hachimi.app.getPlatform
import world.hachimi.app.logging.Logger
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.CircularProgressIndicator
import world.hachimi.app.ui.design.components.ElevatedCard
import world.hachimi.app.ui.design.components.LocalTextStyle
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.TextButton
import world.hachimi.app.ui.theme.PreviewTheme
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.js
import kotlin.math.roundToInt

actual val usesInlineCaptcha: Boolean = true

/**
 * Form-inline Cloudflare Turnstile field for Web (`size: "flexible"`, flush width with inputs).
 *
 * Pre-mounts inside Login, RegisterVerify, and ForgetPassword cards so Managed evaluation completes
 * while the user is typing their credentials or checking their email OTP — eliminating any extra
 * dialog popup on submit.
 *
 * @since 261217
 */
@Composable
actual fun InlineCaptchaField(
    controller: InlineCaptchaController,
    darkTheme: Boolean,
    modifier: Modifier,
) {
    LaunchedEffect(controller) {
        controller.ensurePrepared()
    }

    if (controller.alreadyPassedByMock) {
        return
    }

    val challenge = controller.challenge
    val settled = LocalAuthPageSettled.current
    val currentController by rememberUpdatedState(controller)

    var widgetLoading by remember(challenge?.captchaKey, controller.generation, darkTheme) {
        mutableStateOf(true)
    }

    DisposableEffect(challenge?.captchaKey) {
        val expectedKey = challenge?.captchaKey.orEmpty()
        val cleanup = if (expectedKey.isNotEmpty()) {
            registerPostMessageListener(
                expectedCaptchaKey = expectedKey,
                onIframeReady = { widgetLoading = false },
                onIframePassed = { currentController.onVerifiedByPage() },
            )
        } else {
            null
        }
        onDispose {
            cleanup?.invoke()
        }
    }

    if (controller.fallbackMode && controller.verifiedKey == null) {
        InlineCaptchaFallbackBar(
            hasBrowserUrl = challenge != null,
            onOpenBrowser = {
                challenge?.url?.let { url ->
                    runCatching { getPlatform().openUrl(url) }
                        .onFailure { Logger.w("auth", "Failed to open fallback captcha tab", it) }
                }
            },
            onRetry = { currentController.refresh() },
            modifier = modifier,
        )
        return
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(65.dp),
        contentAlignment = Alignment.Center,
    ) {
        val containerWidthDp = maxWidth.value.roundToInt().coerceAtLeast(180)
        val useFlexibleWidth = containerWidthDp >= 300

        if (!settled || challenge == null || widgetLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.2.dp,
            )
        }

        if (settled && challenge != null) {
            key(
                challenge.captchaKey,
                challenge.siteKey,
                controller.generation,
                darkTheme,
                useFlexibleWidth,
            ) {
                HtmlElementView(
                    factory = {
                        (document.createElement("div") as HTMLDivElement).also { container ->
                            mountInlineTurnstileIntoElement(
                                host = container,
                                siteKey = challenge.siteKey,
                                fallbackUrl = challenge.url,
                                theme = if (darkTheme) "dark" else "light",
                                containerWidthPx = containerWidthDp,
                                onReady = { widgetLoading = false },
                                onToken = { token -> currentController.onToken(token) },
                                onExpired = { currentController.onExpired() },
                                onError = {
                                    widgetLoading = false
                                    currentController.onWidgetError()
                                },
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(65.dp),
                    onRelease = { container ->
                        unmountTurnstileFromElement(container)
                    },
                )
            }
        }
    }
}

@Composable
internal fun InlineCaptchaFallbackBar(
    hasBrowserUrl: Boolean,
    onOpenBrowser: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(16.dp),
        color = HachimiTheme.colorScheme.onSurface.copy(alpha = 0.06f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
            if (hasBrowserUrl) {
                TextButton(onClick = onOpenBrowser) {
                    Text(stringResource(Res.string.auth_captcha_open_browser))
                }
            }
            TextButton(onClick = onRetry) {
                Text(stringResource(Res.string.reload_retry))
            }
        }
    }
}

/**
 * Modal fallback (kept for API completeness if any caller invokes [PlatformCaptchaModal] directly on Web).
 */
@Composable
actual fun PlatformCaptchaModal(
    challenge: ActiveCaptchaChallenge,
    darkTheme: Boolean,
    submitting: Boolean,
    onSubmitToken: (String) -> Unit,
    onVerifiedByPage: () -> Unit,
    onCancel: () -> Unit,
) {
    val currentOnSubmitToken by rememberUpdatedState(onSubmitToken)
    val currentOnVerifiedByPage by rememberUpdatedState(onVerifiedByPage)
    val currentOnCancel by rememberUpdatedState(onCancel)

    var widgetLoading by remember(challenge.captchaKey, challenge.siteKey, darkTheme) {
        mutableStateOf(true)
    }
    var showFallbackButton by remember(challenge.captchaKey) {
        mutableStateOf(challenge.siteKey.isBlank())
    }

    DisposableEffect(challenge.captchaKey) {
        val cleanupKeyListener = registerEscapeAndPostMessageListeners(
            expectedCaptchaKey = challenge.captchaKey,
            onEscape = { currentOnCancel() },
            onIframeReady = { widgetLoading = false },
            onIframePassed = { currentOnVerifiedByPage() },
        )
        onDispose {
            cleanupKeyListener()
        }
    }

    WebCaptchaModalCard(
        loading = widgetLoading || submitting,
        showFallbackButton = showFallbackButton,
        onOpenBrowser = {
            runCatching { getPlatform().openUrl(challenge.url) }
                .onFailure { Logger.w("auth", "Failed to open fallback captcha tab", it) }
        },
        onCancel = { currentOnCancel() },
        widgetSlot = {
            key(challenge.captchaKey, challenge.siteKey, darkTheme) {
                HtmlElementView(
                    factory = {
                        (document.createElement("div") as HTMLDivElement).also { container ->
                            mountInlineTurnstileIntoElement(
                                host = container,
                                siteKey = challenge.siteKey,
                                fallbackUrl = challenge.url,
                                theme = if (darkTheme) "dark" else "light",
                                containerWidthPx = 300,
                                onReady = { widgetLoading = false },
                                onToken = { token -> currentOnSubmitToken(token) },
                                onExpired = {},
                                onError = {
                                    widgetLoading = false
                                    showFallbackButton = true
                                },
                            )
                        }
                    },
                    modifier = Modifier.size(width = 300.dp, height = 65.dp),
                    onRelease = { container ->
                        unmountTurnstileFromElement(container)
                    },
                )
            }
        },
    )
}

@Composable
actual fun PrewarmCaptchaEffect() {
    LaunchedEffect(Unit) {
        prewarmTurnstileScript()
    }
}

@Composable
internal fun WebCaptchaModalCard(
    loading: Boolean,
    showFallbackButton: Boolean,
    onOpenBrowser: () -> Unit,
    onCancel: () -> Unit,
    widgetSlot: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(100f)
            .background(Color.Black.copy(alpha = 0.45f))
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onCancel() })
            },
        contentAlignment = Alignment.Center,
    ) {
        ElevatedCard(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .defaultMinSize(minWidth = 320.dp)
                .widthIn(min = 320.dp, max = 368.dp)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = {})
                },
            color = HachimiTheme.colorScheme.surface.compositeOver(HachimiTheme.colorScheme.background),
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                CompositionLocalProvider(LocalTextStyle provides MaterialTheme.typography.titleLarge) {
                    Text(stringResource(Res.string.auth_captcha_title))
                }

                Spacer(Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.5.dp,
                        )
                    }
                    widgetSlot()
                }

                Row(
                    modifier = Modifier.align(Alignment.End).padding(top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    TextButton(onClick = onCancel) {
                        Text(stringResource(Res.string.common_cancel))
                    }
                    if (showFallbackButton) {
                        TextButton(onClick = onOpenBrowser) {
                            Text(stringResource(Res.string.auth_captcha_open_browser))
                        }
                    }
                }
            }
        }
    }
}

@Preview(widthDp = 420, name = "InlineCaptchaFallbackBar · Light")
@Composable
private fun InlineCaptchaFallbackBarLightPreview() {
    PreviewTheme(darkTheme = false, background = true) {
        InlineCaptchaFallbackBar(
            hasBrowserUrl = true,
            onOpenBrowser = {},
            onRetry = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(widthDp = 420, name = "InlineCaptchaFallbackBar · Dark")
@Composable
private fun InlineCaptchaFallbackBarDarkPreview() {
    PreviewTheme(darkTheme = true, background = true) {
        InlineCaptchaFallbackBar(
            hasBrowserUrl = true,
            onOpenBrowser = {},
            onRetry = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun prewarmTurnstileScript(): Unit = js(
    """
    {
        if (typeof window.turnstile === "undefined" && !document.getElementById("hachimi-turnstile-api-script")) {
            var script = document.createElement("script");
            script.id = "hachimi-turnstile-api-script";
            script.src = "https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit";
            script.async = true;
            script.defer = true;
            document.head.appendChild(script);
        }
    }
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun registerPostMessageListener(
    expectedCaptchaKey: String,
    onIframeReady: () -> Unit,
    onIframePassed: () -> Unit,
): () -> Unit = js(
    """
    {
        var msgHandler = function (e) {
            var d = e && e.data;
            if (!d || d.type !== "hachimi-captcha") return;
            if (d.captchaKey && expectedCaptchaKey && d.captchaKey !== expectedCaptchaKey) return;
            if (d.status === "ready") {
                onIframeReady();
            } else if (d.status === "passed") {
                onIframePassed();
            }
        };
        window.addEventListener("message", msgHandler);
        return function () {
            window.removeEventListener("message", msgHandler);
        };
    }
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun registerEscapeAndPostMessageListeners(
    expectedCaptchaKey: String,
    onEscape: () -> Unit,
    onIframeReady: () -> Unit,
    onIframePassed: () -> Unit,
): () -> Unit = js(
    """
    {
        var keyHandler = function (e) {
            if (e && e.key === "Escape") {
                onEscape();
            }
        };
        var msgHandler = function (e) {
            var d = e && e.data;
            if (!d || d.type !== "hachimi-captcha") return;
            if (d.captchaKey && expectedCaptchaKey && d.captchaKey !== expectedCaptchaKey) return;
            if (d.status === "ready") {
                onIframeReady();
            } else if (d.status === "passed") {
                onIframePassed();
            }
        };
        window.addEventListener("keydown", keyHandler);
        window.addEventListener("message", msgHandler);
        return function () {
            window.removeEventListener("keydown", keyHandler);
            window.removeEventListener("message", msgHandler);
        };
    }
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun mountInlineTurnstileIntoElement(
    host: HTMLElement,
    siteKey: String,
    fallbackUrl: String,
    theme: String,
    containerWidthPx: Int,
    onReady: () -> Unit,
    onToken: (String) -> Unit,
    onExpired: () -> Unit,
    onError: () -> Unit,
): Unit = js(
    """
    {
        host.innerHTML = "";
        host.style.cssText = "width:100%;height:65px;display:flex;align-items:center;justify-content:center;overflow:hidden;background:transparent;";
        host.__hachimiDisposed = false;
        host.__hachimiWidgetId = null;

        var inner = document.createElement("div");
        var isFlexible = containerWidthPx >= 300;
        if (isFlexible) {
            inner.style.cssText = "width:100%;height:65px;background:transparent;";
        } else {
            var scale = Math.max(0.6, containerWidthPx / 300.0);
            inner.style.cssText = "width:300px;height:65px;transform:scale(" + scale + ");transform-origin:left center;background:transparent;";
            host.style.justifyContent = "flex-start";
        }
        host.appendChild(inner);

        var readyNotified = false;
        var markReady = function () {
            if (readyNotified || host.__hachimiDisposed) return;
            readyNotified = true;
            onReady();
        };

        if (!siteKey) {
            var frame = document.createElement("iframe");
            var sep = fallbackUrl.indexOf("?") >= 0 ? "&" : "?";
            frame.src = fallbackUrl + sep + "embed=1&theme=" + encodeURIComponent(theme);
            frame.style.cssText = "width:100%;height:65px;border:none;background:transparent;";
            inner.appendChild(frame);
            return;
        }

        var doRender = function () {
            if (host.__hachimiDisposed) return;
            if (typeof window.turnstile === "undefined") {
                onError();
                return;
            }
            try {
                host.__hachimiWidgetId = window.turnstile.render(inner, {
                    sitekey: siteKey,
                    theme: theme,
                    size: isFlexible ? "flexible" : "normal",
                    "before-interactive-callback": function () {
                        markReady();
                    },
                    callback: function (token) {
                        markReady();
                        onToken(token);
                    },
                    "expired-callback": function () {
                        onExpired();
                    },
                    "error-callback": function () {
                        markReady();
                        onError();
                    },
                    "timeout-callback": function () {
                        markReady();
                        onError();
                    }
                });
            } catch (e) {
                onError();
            }
        };

        if (typeof window.turnstile !== "undefined") {
            doRender();
        } else {
            var script = document.getElementById("hachimi-turnstile-api-script");
            if (!script) {
                script = document.createElement("script");
                script.id = "hachimi-turnstile-api-script";
                script.src = "https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit";
                script.async = true;
                script.defer = true;
                document.head.appendChild(script);
            }
            if (typeof window.turnstile !== "undefined") {
                doRender();
            } else {
                script.addEventListener("load", doRender, { once: true });
                script.addEventListener("error", function () {
                    if (!host.__hachimiDisposed) onError();
                }, { once: true });
                setTimeout(function () {
                    if (!host.__hachimiDisposed && typeof window.turnstile === "undefined") {
                        onError();
                    }
                }, 6000);
            }
        }
    }
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun unmountTurnstileFromElement(host: HTMLElement): Unit = js(
    """
    {
        host.__hachimiDisposed = true;
        try {
            if (typeof window.turnstile !== "undefined" && host.__hachimiWidgetId != null) {
                window.turnstile.remove(host.__hachimiWidgetId);
                host.__hachimiWidgetId = null;
            }
        } catch (e) {}
        host.innerHTML = "";
    }
    """
)
