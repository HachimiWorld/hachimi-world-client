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
import hachimiworld.composeapp.generated.resources.auth_invalid_email
import hachimiworld.composeapp.generated.resources.auth_password_too_short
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
import world.hachimi.app.ui.auth.components.ActiveCaptchaChallenge
import world.hachimi.app.ui.auth.components.InlineCaptchaController
import world.hachimi.app.ui.auth.components.usesInlineCaptcha
import world.hachimi.app.ui.auth.extractVerificationCodeInput
import world.hachimi.app.util.validateEmailPattern
import world.hachimi.app.util.validatePasswordPattern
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
    var email by mutableStateOf("")
    var password by mutableStateOf("")
    var verifyCode by mutableStateOf("")
        private set
    var codeRemainSecs by mutableStateOf(-1)
        private set
    var showSuccessDialog by mutableStateOf(false)
        private set

    var activeCaptchaChallenge by mutableStateOf<ActiveCaptchaChallenge?>(null)
        private set
    var submittingCaptchaToken by mutableStateOf(false)
        private set

    val inlineCaptcha = InlineCaptchaController(
        scope = viewModelScope,
        api = api,
        flow = AuthSource.FLOW_RESET_PASSWORD,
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

    fun updateVerifyCode(raw: String) {
        verifyCode = extractVerificationCodeInput(raw)
    }

    fun sendVerifyCode() = viewModelScope.launch {
        val trimmedEmail = email.trim()
        email = trimmedEmail
        if (!validateEmailPattern(trimmedEmail)) {
            global.alert(Res.string.auth_invalid_email)
            return@launch
        }
        try {
            operating = true
            val resp = api.authModule.sendEmailCode(
                AuthModule.SendEmailCodeReq(
                    email = trimmedEmail,
                    flow = AuthSource.FLOW_RESET_PASSWORD,
                )
            )
            if (resp.ok) {
                codeRemainSecs = 60
            } else {
                global.alert(resp.err().msg)
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            Logger.e(TAG, "Failed to send verify code", e)
            global.alert(Res.string.auth_forget_send_code_failed)
        } finally {
            operating = false
        }
    }

    fun submit() {
        if (operating) return
        val trimmedEmail = email.trim()
        email = trimmedEmail
        if (!validateEmailPattern(trimmedEmail)) {
            global.alert(Res.string.auth_invalid_email)
            return
        }
        if (!validatePasswordPattern(password)) {
            global.alert(Res.string.auth_password_too_short)
            return
        }
        if (verifyCode.isBlank()) return
        if (usesInlineCaptcha && !inlineCaptcha.isReady) return

        viewModelScope.launch {
            val captchaKey = if (usesInlineCaptcha) {
                inlineCaptcha.verifiedKey ?: return@launch
            } else {
                obtainVerifiedCaptchaKey() ?: return@launch
            }
            doResetPassword(trimmedEmail, captchaKey)
        }
    }

    private suspend fun doResetPassword(trimmedEmail: String, captchaKey: String) {
        try {
            operating = true
            val resp = api.authModule.resetPassword(
                AuthModule.ResetPasswordReq(
                    email = trimmedEmail,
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
                global.alert(err.msg)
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
        _navigationRequests.tryEmit(NavigationRequest.Back)
    }

    private var captchaCont: Continuation<Boolean>? = null
    private var captchaPollJob: Job? = null

    private suspend fun obtainVerifiedCaptchaKey(): String? {
        operating = true
        val generated = try {
            val resp = api.authModule.generateCaptcha(flow = AuthSource.FLOW_RESET_PASSWORD)
            if (!resp.ok) {
                global.alert(resp.err().msg)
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
            submittingCaptchaToken = false
        }

        return if (passed) challenge.captchaKey else null
    }

    private fun startCaptchaStatusPolling(captchaKey: String) {
        captchaPollJob?.cancel()
        captchaPollJob = viewModelScope.launch(Dispatchers.Default) {
            while (isActive && activeCaptchaChallenge?.captchaKey == captchaKey) {
                delay(1500)
                try {
                    val statusResp = api.authModule.captchaStatus(captchaKey)
                    if (statusResp.ok && statusResp.ok().status == AuthModule.CAPTCHA_STATUS_PASSED) {
                        resolveCaptcha(true)
                        break
                    }
                } catch (e: Throwable) {
                    if (e is CancellationException) throw e
                }
            }
        }
    }

    fun submitCaptchaToken(token: String) {
        val challenge = activeCaptchaChallenge ?: return
        if (submittingCaptchaToken) return
        viewModelScope.launch(Dispatchers.Default) {
            submittingCaptchaToken = true
            try {
                val resp = api.authModule.submitCaptcha(
                    AuthModule.SubmitCaptchaReq(
                        captchaKey = challenge.captchaKey,
                        token = token,
                    )
                )
                if (resp.ok) {
                    resolveCaptcha(true)
                } else {
                    global.alert(resp.err().msg)
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.e(TAG, "Failed to submit captcha token", e)
                global.alert(Res.string.auth_forget_captcha_failed)
            } finally {
                submittingCaptchaToken = false
            }
        }
    }

    fun onCaptchaVerifiedByPage() {
        resolveCaptcha(true)
    }

    fun cancelCaptcha() {
        resolveCaptcha(false)
    }

    private fun resolveCaptcha(passed: Boolean) {
        val cont = captchaCont ?: return
        captchaCont = null
        cont.resume(passed)
    }

    private var countdownJob: Job? = null

    private fun startCountdownJob() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch(Dispatchers.Default) {
            while (isActive) {
                if (codeRemainSecs >= 0) {
                    codeRemainSecs -= 1
                }
                delay(1000)
            }
        }
    }
}
