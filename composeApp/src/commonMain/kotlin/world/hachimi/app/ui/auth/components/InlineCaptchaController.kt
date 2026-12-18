package world.hachimi.app.ui.auth.components

import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import world.hachimi.app.api.ApiClient
import world.hachimi.app.api.module.AuthModule
import world.hachimi.app.api.ok
import world.hachimi.app.logging.Logger

/**
 * False while an enclosing `AnimatedContent` page transition is mid-slide so DOM-backed interop
 * views (`HtmlElementView`) wait ~250ms to mount in place instead of floating during slide-out.
 *
 * @since 261217
 */
internal val LocalAuthPageSettled = compositionLocalOf { true }

/**
 * State holder for a form-inline Cloudflare Turnstile widget on Web ([usesInlineCaptcha] == `true`).
 *
 * On native targets ([usesInlineCaptcha] == `false`), [isReady] is always `true` and no network
 * requests are issued until form submission opens [PlatformCaptchaDialog].
 *
 * @since 261217
 */
@Stable
class InlineCaptchaController(
    private val scope: CoroutineScope,
    private val api: ApiClient,
    private val flow: String,
    private val sourceProvider: () -> String? = { null },
    private val onVerified: (() -> Unit)? = null,
) {
    var challenge by mutableStateOf<ActiveCaptchaChallenge?>(null)
        private set

    var verifiedKey by mutableStateOf<String?>(null)
        private set

    var alreadyPassedByMock by mutableStateOf(false)
        private set

    var submittingToken by mutableStateOf(false)
        private set

    var fallbackMode by mutableStateOf(false)
        private set

    var generation by mutableIntStateOf(0)
        private set

    val isReady: Boolean
        get() = !usesInlineCaptcha || verifiedKey != null

    private var prepareJob: Job? = null
    private var submitJob: Job? = null
    private var pollJob: Job? = null

    fun ensurePrepared() {
        if (!usesInlineCaptcha) return
        if (alreadyPassedByMock || challenge != null || prepareJob?.isActive == true) return
        refresh()
    }

    fun refresh() {
        if (!usesInlineCaptcha) return
        prepareJob?.cancel()
        submitJob?.cancel()
        pollJob?.cancel()

        verifiedKey = null
        alreadyPassedByMock = false
        submittingToken = false
        fallbackMode = false
        challenge = null
        generation += 1

        prepareJob = scope.launch(Dispatchers.Default) {
            try {
                val resp = api.authModule.generateCaptcha(
                    flow = flow,
                    source = sourceProvider(),
                )
                if (!resp.ok) {
                    fallbackMode = true
                    return@launch
                }
                val data = resp.ok()
                if (data.alreadyPassed) {
                    alreadyPassedByMock = true
                    verifiedKey = data.captchaKey
                    onVerified?.invoke()
                } else {
                    val nextChallenge = ActiveCaptchaChallenge(
                        captchaKey = data.captchaKey,
                        url = data.url,
                        siteKey = data.siteKey,
                    )
                    challenge = nextChallenge
                    if (data.siteKey.isBlank()) {
                        startFallbackPolling(data.captchaKey)
                    }
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.w("auth", "Failed to pre-generate inline captcha", e)
                fallbackMode = true
            }
        }
    }

    fun onToken(token: String) {
        val current = challenge ?: return
        if (submittingToken || verifiedKey == current.captchaKey) return
        submitJob?.cancel()
        submitJob = scope.launch(Dispatchers.Default) {
            submittingToken = true
            try {
                val resp = api.authModule.submitCaptcha(
                    AuthModule.SubmitCaptchaReq(
                        captchaKey = current.captchaKey,
                        token = token,
                    )
                )
                if (resp.ok) {
                    pollJob?.cancel()
                    fallbackMode = false
                    verifiedKey = current.captchaKey
                    onVerified?.invoke()
                } else {
                    refresh()
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.w("auth", "Failed to submit inline Turnstile token", e)
                fallbackMode = true
                startFallbackPolling(current.captchaKey)
            } finally {
                submittingToken = false
            }
        }
    }

    fun onExpired() {
        refresh()
    }

    fun onWidgetError() {
        val current = challenge
        fallbackMode = true
        if (current != null) {
            startFallbackPolling(current.captchaKey)
        }
    }

    fun onVerifiedByPage() {
        val current = challenge ?: return
        pollJob?.cancel()
        fallbackMode = false
        verifiedKey = current.captchaKey
        onVerified?.invoke()
    }

    private fun startFallbackPolling(captchaKey: String) {
        pollJob?.cancel()
        pollJob = scope.launch(Dispatchers.Default) {
            while (isActive && challenge?.captchaKey == captchaKey && verifiedKey == null) {
                delay(1500)
                try {
                    val resp = api.authModule.captchaStatus(captchaKey)
                    if (resp.ok && resp.ok().status == AuthModule.CAPTCHA_STATUS_PASSED) {
                        fallbackMode = false
                        verifiedKey = captchaKey
                        onVerified?.invoke()
                        break
                    }
                } catch (e: Throwable) {
                    if (e is CancellationException) throw e
                }
            }
        }
    }

    fun reset() {
        prepareJob?.cancel()
        submitJob?.cancel()
        pollJob?.cancel()
        prepareJob = null
        submitJob = null
        pollJob = null
        challenge = null
        verifiedKey = null
        alreadyPassedByMock = false
        submittingToken = false
        fallbackMode = false
    }
}
