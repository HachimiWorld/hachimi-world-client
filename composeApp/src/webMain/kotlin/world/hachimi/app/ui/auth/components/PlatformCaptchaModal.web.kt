package world.hachimi.app.ui.auth.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.auth_captcha_open_browser
import hachimiworld.composeapp.generated.resources.auth_captcha_title
import hachimiworld.composeapp.generated.resources.common_cancel
import org.jetbrains.compose.resources.stringResource
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.js

/**
 * Inline DOM Turnstile overlay for Web (JS + Wasm).
 *
 * Renders the Turnstile widget directly inside a themed HTML card over the Compose `<canvas>` so
 * pointer events reach Turnstile cleanly and `window.open` is never called after an async boundary
 * (eliminating Safari's popup blocker). If the Turnstile script is blocked by the user's network,
 * exposes a real `<a target="_blank">` fallback link while background status polling auto-advances.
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
    val title = stringResource(Res.string.auth_captcha_title)
    val fallbackLabel = stringResource(Res.string.auth_captcha_open_browser)
    val cancelLabel = stringResource(Res.string.common_cancel)

    val currentOnSubmitToken by rememberUpdatedState(onSubmitToken)
    val currentOnCancel by rememberUpdatedState(onCancel)

    DisposableEffect(
        challenge.captchaKey,
        challenge.siteKey,
        darkTheme,
        title,
        fallbackLabel,
        cancelLabel,
    ) {
        mountInlineTurnstileModal(
            siteKey = challenge.siteKey,
            fallbackUrl = challenge.url,
            theme = if (darkTheme) "dark" else "light",
            title = title,
            fallbackLabel = fallbackLabel,
            cancelLabel = cancelLabel,
            onToken = { token -> currentOnSubmitToken(token) },
            onCancel = { currentOnCancel() },
        )
        onDispose {
            unmountInlineTurnstileModal()
        }
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun mountInlineTurnstileModal(
    siteKey: String,
    fallbackUrl: String,
    theme: String,
    title: String,
    fallbackLabel: String,
    cancelLabel: String,
    onToken: (String) -> Unit,
    onCancel: () -> Unit,
): Unit = js(
    """
    {
        var existing = document.getElementById("hachimi-inline-turnstile-overlay");
        if (existing && existing.parentNode) {
            existing.parentNode.removeChild(existing);
        }

        var isDark = theme === "dark";
        var cardBg = isDark ? "#35342E" : "#FCFCFC";
        var textColor = isDark ? "rgba(255, 255, 255, 0.92)" : "rgba(0, 0, 0, 0.87)";
        var mutedColor = isDark ? "rgba(255, 255, 255, 0.65)" : "rgba(0, 0, 0, 0.60)";
        var accentColor = isDark ? "#FF782F" : "#FF7022";

        var overlay = document.createElement("div");
        overlay.id = "hachimi-inline-turnstile-overlay";
        overlay.style.cssText = "position:fixed;inset:0;z-index:10000;display:flex;align-items:center;justify-content:center;background:rgba(0,0,0,0.45);backdrop-filter:blur(4px);-webkit-backdrop-filter:blur(4px);padding:20px;box-sizing:border-box;font-family:-apple-system,BlinkMacSystemFont,'PingFang SC','Segoe UI',Roboto,sans-serif;";

        var card = document.createElement("div");
        card.style.cssText = "width:100%;max-width:360px;border-radius:24px;padding:24px;box-sizing:border-box;box-shadow:0 12px 40px rgba(0,0,0,0.22);background:" + cardBg + ";color:" + textColor + ";";

        var heading = document.createElement("div");
        heading.textContent = title;
        heading.style.cssText = "font-size:20px;font-weight:600;line-height:28px;margin-bottom:16px;";

        var widgetHost = document.createElement("div");
        widgetHost.style.cssText = "min-height:68px;display:flex;align-items:center;justify-content:center;overflow:hidden;";

        var statusLine = document.createElement("div");
        statusLine.style.cssText = "font-size:12px;line-height:18px;color:" + mutedColor + ";margin-top:8px;min-height:18px;";

        var footer = document.createElement("div");
        footer.style.cssText = "display:flex;justify-content:flex-end;align-items:center;gap:12px;margin-top:16px;";

        var fallbackAnchor = document.createElement("a");
        fallbackAnchor.href = fallbackUrl;
        fallbackAnchor.target = "_blank";
        fallbackAnchor.rel = "noopener noreferrer";
        fallbackAnchor.textContent = fallbackLabel;
        fallbackAnchor.style.cssText = "display:none;font-size:14px;font-weight:500;color:" + accentColor + ";text-decoration:none;padding:8px 12px;border-radius:12px;";

        var cancelBtn = document.createElement("button");
        cancelBtn.type = "button";
        cancelBtn.textContent = cancelLabel;
        cancelBtn.style.cssText = "border:none;background:transparent;font:inherit;font-size:14px;font-weight:500;color:" + accentColor + ";cursor:pointer;padding:8px 12px;border-radius:12px;";
        cancelBtn.onclick = function () { onCancel(); };

        footer.appendChild(fallbackAnchor);
        footer.appendChild(cancelBtn);
        card.appendChild(heading);
        card.appendChild(widgetHost);
        card.appendChild(statusLine);
        card.appendChild(footer);
        overlay.appendChild(card);
        document.body.appendChild(overlay);

        var showFallback = function (reason) {
            fallbackAnchor.style.display = "inline-block";
            if (reason) {
                statusLine.textContent = reason;
            }
        };

        var renderWidget = function () {
            if (!document.body.contains(overlay)) return;
            if (!siteKey) {
                widgetHost.innerHTML = "";
                var frame = document.createElement("iframe");
                var sep = fallbackUrl.indexOf("?") >= 0 ? "&" : "?";
                frame.src = fallbackUrl + sep + "embed=1&theme=" + encodeURIComponent(theme);
                frame.style.cssText = "width:100%;height:150px;border:none;border-radius:12px;background:transparent;";
                widgetHost.appendChild(frame);
                showFallback("");
                return;
            }
            if (typeof window.turnstile === "undefined") {
                showFallback("");
                return;
            }
            try {
                window.__hachimiTurnstileWidgetId = window.turnstile.render(widgetHost, {
                    sitekey: siteKey,
                    theme: theme,
                    callback: function (token) {
                        statusLine.textContent = "";
                        onToken(token);
                    },
                    "error-callback": function () {
                        showFallback("");
                    },
                    "timeout-callback": function () {
                        showFallback("");
                    }
                });
            } catch (e) {
                showFallback("");
            }
        };

        if (typeof window.turnstile !== "undefined") {
            renderWidget();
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
            script.addEventListener("load", renderWidget, { once: true });
            script.addEventListener("error", function () { showFallback(""); }, { once: true });
            setTimeout(function () {
                if (typeof window.turnstile === "undefined") {
                    showFallback("");
                }
            }, 6000);
        }
    }
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun unmountInlineTurnstileModal(): Unit = js(
    """
    {
        try {
            if (typeof window.turnstile !== "undefined" && window.__hachimiTurnstileWidgetId != null) {
                window.turnstile.remove(window.__hachimiTurnstileWidgetId);
                window.__hachimiTurnstileWidgetId = null;
            }
        } catch (e) {}
        var existing = document.getElementById("hachimi-inline-turnstile-overlay");
        if (existing && existing.parentNode) {
            existing.parentNode.removeChild(existing);
        }
    }
    """
)
