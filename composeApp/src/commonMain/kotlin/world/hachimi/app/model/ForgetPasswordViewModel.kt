package world.hachimi.app.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.auth_forget_captcha_failed
import hachimiworld.composeapp.generated.resources.auth_forget_reset_failed
import hachimiworld.composeapp.generated.resources.auth_forget_send_code_failed
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.koin.core.annotation.KoinViewModel
import world.hachimi.app.api.ApiClient
import world.hachimi.app.api.err
import world.hachimi.app.api.module.AuthModule
import world.hachimi.app.api.ok
import world.hachimi.app.logging.Logger
import world.hachimi.app.nav.NavigationRequest
import world.hachimi.app.nav.Route
import world.hachimi.app.ui.auth.components.ActiveCaptchaChallenge
import world.hachimi.app.ui.auth.components.InlineCaptchaController
import world.hachimi.app.ui.auth.components.usesInlineCaptcha
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume

private const val TAG = "forget_password"

@KoinViewModel
class ForgetPasswordViewModel(
    private val api: ApiClient,
    private val global: GlobalStore,
) : ViewModel(CoroutineScope(Dispatchers.Default)) {
    private val _navigationRequests = MutableSharedFlow<NavigationRequest>(
        extraBufferCapacity = 4,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val navigationRequests = _navigationRequests.asSharedFlow()

    var operating by mutableStateOf(false)
        private set
    var sendingCode by mutableStateOf(false)
        private set
    var email by mutableStateOf("")
    var password by mutableStateOf("")
    var passwordRepeat by mutableStateOf("")
    var verifyCode by mutableStateOf("")
    var codeRemainSecs by mutableStateOf(-1)
        private set
    var showSuccessDialog by mutableStateOf(false)
        private set
    var activeCaptchaChallenge by mutableStateOf<ActiveCaptchaChallenge?>(null)
        private set
    val inlineCaptcha = InlineCaptchaController(
        scope = viewModelScope,
        api = api,
    )

    fun mounted() {
        startCountdownJob()
    }

    fun dispose() {
        cancelCaptcha()
        inlineCaptcha.reset()
        countdownJob?.cancel()
        countdownJob = null
    }

    fun sendVerifyCode() = viewModelScope.launch {
        try {
            operating = true
            sendingCode = true
            val resp = api.authModule.sendEmailCode(AuthModule.SendEmailCodeReq(email.trim()))
            if (resp.ok) {
                codeRemainSecs = 60
            } else {
                val err = resp.err()
                val message = authErrorMessage(err.code)
                if (message != null) global.alert(message) else global.alert(err.msg)
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            Logger.e(TAG, "Failed to send verify code", e)
            global.alert(Res.string.auth_forget_send_code_failed)
        } finally {
            sendingCode = false
            operating = false
        }
    }

    fun submit() {
        if (operating) return
        if (usesInlineCaptcha && !inlineCaptcha.isReady) return
        viewModelScope.launch {
            val captchaKey = if (usesInlineCaptcha) {
                inlineCaptcha.verifiedKey ?: return@launch
            } else {
                obtainVerifiedCaptchaKey() ?: return@launch
            }
            doResetPassword(captchaKey)
        }
    }

    private suspend fun doResetPassword(captchaKey: String) {
        try {
            operating = true
            val resp = api.authModule.resetPassword(
                AuthModule.ResetPasswordReq(
                    email = email.trim(),
                    code = verifyCode.trim(),
                    newPassword = password,
                    logoutAllDevices = false,
                    captchaKey = captchaKey,
                )
            )
            if (resp.ok) {
                inlineCaptcha.reset()
                showSuccessDialog = true
            } else {
                val err = resp.err()
                if (err.code == "invalid_captcha" && usesInlineCaptcha) {
                    inlineCaptcha.refresh()
                }
                val message = authErrorMessage(err.code)
                if (message != null) global.alert(message) else global.alert(err.msg)
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            Logger.e(TAG, "Failed to reset password", e)
            global.alert(Res.string.auth_forget_reset_failed)
        } finally {
            operating = false
        }
    }

    fun closeDialog() {
        showSuccessDialog = false
        _navigationRequests.tryEmit(NavigationRequest.Replace(listOf(Route.Auth(true))))
    }

    private var captchaCont: Continuation<Boolean>? = null
    private var captchaPollJob: Job? = null

    private suspend fun obtainVerifiedCaptchaKey(): String? {
        operating = true
        val generated = try {
            val resp = api.authModule.generateCaptcha()
            if (!resp.ok) {
                val err = resp.err()
                val message = authErrorMessage(err.code)
                if (message != null) global.alert(message) else global.alert(err.msg)
                return null
            }
            resp.ok()
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            Logger.e(TAG, "Failed to generate captcha", e)
            global.alert(Res.string.auth_forget_captcha_failed)
            return null
        } finally {
            operating = false
        }

        if (generated.alreadyPassed) {
            return generated.captchaKey
        }

        val challenge = ActiveCaptchaChallenge(
            captchaKey = generated.captchaKey,
            url = generated.url,
            siteKey = generated.siteKey,
        )

        val passed = try {
            activeCaptchaChallenge = challenge
            startCaptchaStatusPolling(challenge.captchaKey)
            suspendCancellableCoroutine<Boolean> { cont ->
                captchaCont = cont
            }
        } finally {
            captchaPollJob?.cancel()
            captchaPollJob = null
            captchaCont = null
            activeCaptchaChallenge = null
        }

        return if (passed) challenge.captchaKey else null
    }

    private fun startCaptchaStatusPolling(captchaKey: String) {
        captchaPollJob?.cancel()
        captchaPollJob = viewModelScope.launch(Dispatchers.Default) {
            while (isActive && activeCaptchaChallenge?.captchaKey == captchaKey) {
                delay(1500)
                try {
                    val resp = api.authModule.captchaStatus(captchaKey)
                    if (!resp.ok) continue
                    when (resp.ok().status) {
                        AuthModule.CAPTCHA_STATUS_PASSED -> {
                            resolveCaptcha(true)
                            break
                        }
                        AuthModule.CAPTCHA_STATUS_EXPIRED -> {
                            resolveCaptcha(false)
                            break
                        }
                    }
                } catch (e: Throwable) {
                    if (e is CancellationException) throw e
                }
            }
        }
    }

    private fun resolveCaptcha(passed: Boolean) {
        val cont = captchaCont ?: return
        captchaCont = null
        cont.resume(passed)
    }

    fun onCaptchaVerifiedByPage() {
        resolveCaptcha(true)
    }

    fun cancelCaptcha() {
        resolveCaptcha(false)
    }

    private var countdownJob: Job? = null

    private fun startCountdownJob() {
        countdownJob = viewModelScope.launch(Dispatchers.Default) {
            while (isActive) {
                codeRemainSecs -= 1
                delay(1000)
            }
        }
    }
}