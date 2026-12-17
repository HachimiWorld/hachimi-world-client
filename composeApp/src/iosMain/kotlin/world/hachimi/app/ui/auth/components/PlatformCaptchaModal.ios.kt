package world.hachimi.app.ui.auth.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitView
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.auth_captcha_open_browser
import hachimiworld.composeapp.generated.resources.auth_captcha_title
import hachimiworld.composeapp.generated.resources.common_cancel
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readValue
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import platform.CoreGraphics.CGRectZero
import platform.Foundation.NSDictionary
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequest
import platform.UIKit.UIColor
import platform.WebKit.WKScriptMessage
import platform.WebKit.WKScriptMessageHandlerProtocol
import platform.WebKit.WKUserContentController
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.darwin.NSObject
import world.hachimi.app.getPlatform
import world.hachimi.app.logging.Logger
import world.hachimi.app.ui.design.components.AlertDialog
import world.hachimi.app.ui.design.components.CircularProgressIndicator
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.TextButton

@OptIn(ExperimentalForeignApi::class)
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
    var webViewLoading by remember(challenge.captchaKey) { mutableStateOf(true) }
    val embedUrl = remember(challenge.captchaKey, darkTheme) {
        val sep = if ('?' in challenge.url) '&' else '?'
        "${challenge.url}${sep}embed=1&theme=${if (darkTheme) "dark" else "light"}"
    }

    val messageHandler = remember(challenge.captchaKey) {
        object : NSObject(), WKScriptMessageHandlerProtocol {
            override fun userContentController(
                userContentController: WKUserContentController,
                didReceiveScriptMessage: WKScriptMessage,
            ) {
                val body = didReceiveScriptMessage.body as? NSDictionary
                when (body?.objectForKey("status") as? String) {
                    "ready", "error" -> webViewLoading = false
                    "passed" -> {
                        webViewLoading = false
                        currentOnVerified()
                    }
                }
            }
        }
    }

    val webView = remember(challenge.captchaKey) {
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
            NSURL.URLWithString(embedUrl)?.let { nsUrl ->
                loadRequest(NSURLRequest.requestWithURL(nsUrl))
            }
        }
    }

    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.configuration.userContentController.removeScriptMessageHandlerForName("hachimiCaptcha")
        }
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
                UIKitView(
                    factory = { webView },
                    modifier = Modifier.fillMaxWidth().height(96.dp),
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
                        .onFailure { Logger.w("auth", "Failed to open captcha URL on iOS", it) }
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
