package world.hachimi.app.ui.auth.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import world.hachimi.app.getPlatform
import world.hachimi.app.logging.Logger
import java.awt.Window
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import java.security.SecureRandom

@Composable
actual fun PlatformCaptchaDialog(
    challenge: ActiveCaptchaChallenge,
    darkTheme: Boolean,
    onVerifiedByPage: () -> Unit,
    onCancel: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val currentOnVerified by rememberUpdatedState(onVerifiedByPage)
    var launchUrl by remember(challenge.captchaKey, darkTheme) {
        mutableStateOf(
            appendQueryParams(
                challenge.url,
                "theme" to if (darkTheme) "dark" else "light",
            )
        )
    }

    DisposableEffect(challenge.captchaKey, darkTheme) {
        val nonce = generateLoopbackNonce()
        val serverSocket = runCatching {
            ServerSocket(0, 8, InetAddress.getLoopbackAddress())
        }.getOrNull()

        val themeValue = if (darkTheme) "dark" else "light"
        val urlToOpen = if (serverSocket != null) {
            appendQueryParams(
                challenge.url,
                "callback_port" to serverSocket.localPort.toString(),
                "callback_nonce" to nonce,
                "theme" to themeValue,
            )
        } else {
            appendQueryParams(challenge.url, "theme" to themeValue)
        }
        launchUrl = urlToOpen

        val acceptJob = if (serverSocket != null) {
            scope.launch(Dispatchers.IO) {
                try {
                    while (isActive && !serverSocket.isClosed) {
                        val socket = serverSocket.accept()
                        val matched = runCatching {
                            socket.use { client ->
                                client.soTimeout = 3_000
                                val requestLine = BufferedReader(
                                    InputStreamReader(client.getInputStream(), Charsets.UTF_8)
                                ).readLine().orEmpty()

                                val isValidCallback = requestLine.startsWith("GET /captcha/callback?") &&
                                    requestLine.contains("nonce=$nonce")

                                val statusLine = if (isValidCallback) "HTTP/1.1 200 OK" else "HTTP/1.1 400 Bad Request"
                                val body = if (isValidCallback) "ok" else "no"
                                val rawResp = buildString {
                                    append(statusLine).append("\r\n")
                                    append("Access-Control-Allow-Origin: *\r\n")
                                    append("Content-Type: text/plain; charset=utf-8\r\n")
                                    append("Content-Length: ${body.length}\r\n")
                                    append("Connection: close\r\n\r\n")
                                    append(body)
                                }
                                client.getOutputStream().write(rawResp.toByteArray(Charsets.UTF_8))
                                client.getOutputStream().flush()
                                isValidCallback
                            }
                        }.getOrDefault(false)

                        if (matched) {
                            bringDesktopWindowToFront()
                            withContext(Dispatchers.Main) {
                                currentOnVerified()
                            }
                            break
                        }
                    }
                } catch (_: Throwable) {
                    // Socket closed on dispose or verification completion; background status polling remains active
                }
            }
        } else {
            null
        }

        runCatching { getPlatform().openUrl(urlToOpen) }
            .onFailure { Logger.w("auth", "Failed to launch system browser for captcha", it) }

        onDispose {
            acceptJob?.cancel()
            runCatching { serverSocket?.close() }
        }
    }

    AutoWaitingCaptchaDialog(
        onReopen = {
            runCatching { getPlatform().openUrl(launchUrl) }
                .onFailure { Logger.w("auth", "Failed to reopen captcha URL", it) }
        },
        onCancel = onCancel,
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

private fun appendQueryParams(baseUrl: String, vararg pairs: Pair<String, String>): String {
    val sep = if ('?' in baseUrl) '&' else '?'
    return baseUrl + sep + pairs.joinToString("&") { (k, v) -> "$k=$v" }
}

private fun generateLoopbackNonce(): String {
    val bytes = ByteArray(16)
    SecureRandom().nextBytes(bytes)
    return bytes.joinToString("") { "%02x".format(it) }
}

private fun bringDesktopWindowToFront() {
    runCatching {
        java.awt.EventQueue.invokeLater {
            Window.getWindows()
                .filter { it.isVisible }
                .forEach { window ->
                    window.toFront()
                    window.requestFocus()
                }
        }
    }
}
