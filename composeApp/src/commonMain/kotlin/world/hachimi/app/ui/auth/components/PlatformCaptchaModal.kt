package world.hachimi.app.ui.auth.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.auth_captcha_message
import hachimiworld.composeapp.generated.resources.auth_captcha_open_browser
import hachimiworld.composeapp.generated.resources.auth_captcha_title
import hachimiworld.composeapp.generated.resources.common_cancel
import org.jetbrains.compose.resources.stringResource
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.AlertDialog
import world.hachimi.app.ui.design.components.CircularProgressIndicator
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.TextButton
import world.hachimi.app.ui.theme.PreviewTheme

/**
 * Active Turnstile challenge state shared across multiplatform verification modals.
 * @since 261217
 */
data class ActiveCaptchaChallenge(
    val captchaKey: String,
    val url: String,
    val siteKey: String,
)

/**
 * Platform-optimal Turnstile verification modal:
 * - Web (JS/Wasm): inline DOM Turnstile widget card (eliminates `window.open` / Safari popup blocking).
 * - Android: in-app `android.webkit.WebView` card (100% FOSS / F-Droid compatible) + JS bridge.
 * - iOS: in-app `WKWebView` card + `WKScriptMessageHandler` (never leaves the app for Safari).
 * - Desktop (JVM): `127.0.0.1` ephemeral loopback callback + background server status polling.
 *
 * @since 261217
 */
/**
 * True on Web (JS/Wasm), where Turnstile embeds directly inside the auth form card (`size: flexible`)
 * instead of popping up a separate modal dialog on submit.
 *
 * @since 261217
 */
expect val usesInlineCaptcha: Boolean

/**
 * Form-inline Turnstile field rendered directly inside Login / RegisterVerify / ForgetPassword cards
 * on Web, and a zero-height no-op on native targets.
 *
 * @since 261217
 */
@Composable
expect fun InlineCaptchaField(
    controller: InlineCaptchaController,
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
)

@Composable
expect fun PlatformCaptchaModal(
    challenge: ActiveCaptchaChallenge,
    darkTheme: Boolean,
    submitting: Boolean,
    onSubmitToken: (String) -> Unit,
    onVerifiedByPage: () -> Unit,
    onCancel: () -> Unit,
)

/**
 * Pre-warms platform Turnstile resources (e.g. preloading `turnstile/v0/api.js` on Web) when an
 * auth screen mounts so opening the verification modal has near-zero cold-start latency.
 *
 * @since 261217
 */
@Composable
expect fun PrewarmCaptchaEffect()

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
