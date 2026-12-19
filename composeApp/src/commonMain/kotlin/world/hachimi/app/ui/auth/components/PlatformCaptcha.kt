package world.hachimi.app.ui.auth.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.auth_captcha_load_failed
import hachimiworld.composeapp.generated.resources.auth_captcha_loading
import hachimiworld.composeapp.generated.resources.auth_captcha_message
import hachimiworld.composeapp.generated.resources.auth_captcha_open_browser
import hachimiworld.composeapp.generated.resources.auth_captcha_title
import hachimiworld.composeapp.generated.resources.common_cancel
import hachimiworld.composeapp.generated.resources.reload_retry
import org.jetbrains.compose.resources.stringResource
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.AlertDialog
import world.hachimi.app.ui.design.components.CircularProgressIndicator
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.SubtleButton
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.TextButton
import world.hachimi.app.ui.theme.PreviewTheme
import kotlin.math.roundToInt

/**
 * Active Turnstile challenge state shared across inline widgets and dialog-based verification.
 * @since 261217
 */
data class ActiveCaptchaChallenge(
    val captchaKey: String,
    val url: String,
    val siteKey: String,
)

/**
 * True on platforms that embed Turnstile directly inside the auth form card (Web, Android, iOS)
 * instead of popping up a separate dialog on submit (Desktop JVM loopback flow).
 *
 * @since 261217
 */
expect val usesInlineCaptcha: Boolean

/**
 * Form-inline Turnstile field rendered directly inside Login / RegisterVerify / ForgetPassword cards
 * on Web (`HtmlElementView`), Android (`WebView`), and iOS (`WKWebView`), and a zero-height no-op
 * on Desktop JVM.
 *
 * @since 261217
 */
@Composable
expect fun InlineCaptchaField(
    controller: InlineCaptchaController,
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
)

/**
 * Dialog-based Turnstile verification for targets where inline embedding is unavailable
 * (`!usesInlineCaptcha`, currently Desktop JVM `127.0.0.1` loopback + system browser).
 * No-op on Web, Android, and iOS.
 *
 * @since 261217
 */
@Composable
expect fun PlatformCaptchaDialog(
    challenge: ActiveCaptchaChallenge,
    darkTheme: Boolean,
    onVerifiedByPage: () -> Unit,
    onCancel: () -> Unit,
)

/**
 * Pre-warms platform Turnstile resources (e.g. preloading `turnstile/v0/api.js` on Web) when an
 * auth screen mounts so verification has near-zero cold-start latency.
 *
 * @since 261217
 */
@Composable
expect fun PrewarmCaptchaEffect()

/**
 * Borderless recessed loading field matching `TextField` inside `ElevatedCard`, shown in the
 * `65dp` inline captcha slot while Turnstile initializes.
 *
 * @since 261217
 */
@Composable
internal fun InlineCaptchaLoadingPlaceholder(
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(8.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(65.dp)
            .clip(shape)
            .background(HachimiTheme.colorScheme.background)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            color = HachimiTheme.colorScheme.onSurfaceVariant,
            strokeWidth = 2.dp,
        )
        Text(
            text = stringResource(Res.string.auth_captcha_loading),
            fontSize = 14.sp,
            color = HachimiTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Inline fallback card matching the `65dp` recessed field footprint when Turnstile fails to load,
 * pairing a calm failure message and browser escape hatch on the left with a primary retry button.
 *
 * @since 261217
 */
@Composable
internal fun InlineCaptchaFallbackBar(
    hasBrowserUrl: Boolean,
    onOpenBrowser: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(8.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(65.dp)
            .clip(shape)
            .background(HachimiTheme.colorScheme.background)
            .padding(start = 16.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(Res.string.auth_captcha_load_failed),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = HachimiTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (hasBrowserUrl) {
                Text(
                    text = stringResource(Res.string.auth_captcha_open_browser),
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(onClick = onOpenBrowser, role = Role.Button),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = HachimiTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        SubtleButton(
            onClick = onRetry,
            modifier = Modifier.height(36.dp),
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = HachimiTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(4.dp))
            Text(stringResource(Res.string.reload_retry))
        }
    }
}

/**
 * Extracts `scheme://host[:port]/` from a server captcha URL for native WebView baseURL origin
 * binding so Cloudflare Turnstile verifies against the API's own domain without an extra HTML
 * roundtrip.
 *
 * @since 261217
 */
internal fun extractOriginBaseUrl(url: String): String {
    val schemeEnd = url.indexOf("://")
    if (schemeEnd <= 0) return "https://hachimi.world/"
    val pathStart = url.indexOf('/', startIndex = schemeEnd + 3)
    return if (pathStart > 0) url.substring(0, pathStart + 1) else "$url/"
}

internal fun Color.toRgbHex(): String {
    fun channel(value: Float): String {
        val byte = (value * 255f).roundToInt().coerceIn(0, 255)
        return byte.toString(16).padStart(2, '0')
    }
    return "#${channel(red)}${channel(green)}${channel(blue)}"
}

/**
 * Minimal self-contained HTML for embedding Cloudflare Turnstile directly inside a native
 * `WebView` / `WKWebView` inline form slot (`65dp` tall, flush width or proportional scale).
 *
 * Notifies Android (`window.HachimiCaptcha`) and iOS (`webkit.messageHandlers.hachimiCaptcha`)
 * on `ready` (after two animation frames so the widget is painted before reveal), `token`,
 * `expired`, and `error`.
 *
 * @since 261217
 */
internal fun buildInlineTurnstileHtml(
    siteKey: String,
    darkTheme: Boolean,
    bgHex: String,
    containerWidthDp: Int,
): String {
    val theme = if (darkTheme) "dark" else "light"
    val escapedSiteKey = siteKey.replace("\\", "\\\\").replace("\"", "\\\"")
    val isFlexible = containerWidthDp >= 300
    val hostJustify = if (isFlexible) "center" else "flex-start"
    val innerStyle = if (isFlexible) {
        "flex:1 1 auto;width:100%;height:65px;background:$bgHex;"
    } else {
        "flex:0 0 300px;width:300px;height:65px;transform-origin:left center;background:$bgHex;"
    }
    val sizeMode = if (isFlexible) "flexible" else "normal"

    return """
<!DOCTYPE html>
<html lang="zh">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width,initial-scale=1.0,maximum-scale=1.0,user-scalable=no">
<style>
html,body{width:100%;height:65px;margin:0;padding:0;overflow:hidden;background:$bgHex;display:flex;align-items:center;justify-content:$hostJustify;}
#widget{$innerStyle}
</style>
</head>
<body>
<div id="widget"></div>
<script>
(function(){
  var widgetEl=document.getElementById("widget");
  function applyScale(){
    if("$sizeMode"!=="normal"||!widgetEl)return;
    var w=document.documentElement.clientWidth||$containerWidthDp;
    if(w>0&&w<300){widgetEl.style.transform="scale("+(w/300)+")";}
    else{widgetEl.style.transform="";}
  }
  applyScale();
  window.addEventListener("resize",applyScale);
  var readySent=false;
  function notify(event,payload){
    try{
      if(window.HachimiCaptcha){
        if(event==="ready")window.HachimiCaptcha.onReady();
        else if(event==="token")window.HachimiCaptcha.onToken(payload||"");
        else if(event==="expired")window.HachimiCaptcha.onExpired();
        else if(event==="error")window.HachimiCaptcha.onError(payload||"error");
      }
    }catch(_){}
    try{
      if(window.webkit&&window.webkit.messageHandlers&&window.webkit.messageHandlers.hachimiCaptcha){
        window.webkit.messageHandlers.hachimiCaptcha.postMessage({status:event,token:event==="token"?(payload||""):"",detail:event==="error"?(payload||""):""});
      }
    }catch(_){}
  }
  function markReady(){
    if(readySent)return;
    readySent=true;
    requestAnimationFrame(function(){requestAnimationFrame(function(){notify("ready","");});});
  }
  window.addEventListener("message",function(e){
    if(e&&e.origin==="https://challenges.cloudflare.com"){
      markReady();
    }
  });
  function renderWidget(){
    if(typeof window.turnstile==="undefined"){notify("error","turnstile_unavailable");return;}
    try{
      window.turnstile.render("#widget",{
        sitekey:"$escapedSiteKey",
        theme:"$theme",
        size:"$sizeMode",
        "before-interactive-callback":function(){markReady();},
        callback:function(token){markReady();notify("token",token);},
        "expired-callback":function(){notify("expired","");},
        "error-callback":function(code){notify("error",String(code||"error"));},
        "timeout-callback":function(){notify("error","timeout");}
      });
      setTimeout(markReady,1500);
    }catch(e){notify("error",String(e));}
  }
  var s=document.createElement("script");
  s.src="https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit";
  s.async=true;
  s.defer=true;
  s.onload=renderWidget;
  s.onerror=function(){notify("error","script_load_failed");};
  document.head.appendChild(s);
  setTimeout(function(){if(!readySent&&typeof window.turnstile==="undefined"){notify("error","script_timeout");}},10000);
})();
</script>
</body>
</html>
""".trimIndent()
}

/**
 * Shared waiting dialog shown when verification runs in the system browser (Desktop loopback or
 * WebView-unavailable fallback) and advances automatically upon completion.
 *
 * @since 261217
 */
@Composable
internal fun AutoWaitingCaptchaDialog(
    onReopen: () -> Unit,
    onCancel: () -> Unit,
    message: String = stringResource(Res.string.auth_captcha_message),
    reopenLabel: String = stringResource(Res.string.auth_captcha_open_browser),
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = {
            Text(stringResource(Res.string.auth_captcha_title))
        },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                    Text(
                        text = message,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = HachimiTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(4.dp))
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text(stringResource(Res.string.common_cancel))
            }
        },
        confirmButton = {
            TextButton(onClick = onReopen) {
                Text(reopenLabel)
            }
        },
    )
}

@Preview(widthDp = 440, name = "AutoWaitingCaptcha · Light")
@Composable
private fun AutoWaitingCaptchaLightPreview() {
    PreviewTheme(darkTheme = false, background = true) {
        AutoWaitingCaptchaDialog(onReopen = {}, onCancel = {})
    }
}

@Preview(widthDp = 440, name = "AutoWaitingCaptcha · Dark")
@Composable
private fun AutoWaitingCaptchaDarkPreview() {
    PreviewTheme(darkTheme = true, background = true) {
        AutoWaitingCaptchaDialog(onReopen = {}, onCancel = {})
    }
}

@Preview(widthDp = 420, name = "InlineCaptchaLoadingPlaceholder · Light")
@Composable
private fun InlineCaptchaLoadingPlaceholderLightPreview() {
    PreviewTheme(darkTheme = false, background = true) {
        InlineCaptchaLoadingPlaceholder(modifier = Modifier.padding(16.dp))
    }
}

@Preview(widthDp = 420, name = "InlineCaptchaLoadingPlaceholder · Dark")
@Composable
private fun InlineCaptchaLoadingPlaceholderDarkPreview() {
    PreviewTheme(darkTheme = true, background = true) {
        InlineCaptchaLoadingPlaceholder(modifier = Modifier.padding(16.dp))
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
