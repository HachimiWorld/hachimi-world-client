package world.hachimi.app.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.auth_forget_captcha_failed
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
import kotlinx.coroutines.withContext
import org.koin.core.annotation.KoinViewModel
import world.hachimi.app.api.ApiClient
import world.hachimi.app.api.err
import world.hachimi.app.api.module.AuthModule
import world.hachimi.app.api.module.UserModule
import world.hachimi.app.api.ok
import world.hachimi.app.currentDeviceInfo
import world.hachimi.app.logging.Logger
import world.hachimi.app.nav.NavigationRequest
import world.hachimi.app.nav.Route
import world.hachimi.app.storage.MyDataStore
import world.hachimi.app.storage.PreferencesKeys
import world.hachimi.app.ui.auth.components.ActiveCaptchaChallenge
import world.hachimi.app.ui.auth.components.InlineCaptchaController
import world.hachimi.app.ui.auth.components.usesInlineCaptcha
import world.hachimi.app.ui.auth.extractVerificationCodeInput
import world.hachimi.app.util.validateEmailPattern
import world.hachimi.app.util.validatePasswordPattern
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume

@KoinViewModel
class AuthViewModel(
    private val api: ApiClient,
    private val dataStore: MyDataStore,
    private val global: GlobalStore,
) : ViewModel(CoroutineScope(Dispatchers.Default)) {
    private val _navigationRequests = MutableSharedFlow<NavigationRequest>(
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val navigationRequests = _navigationRequests.asSharedFlow()

    var isOperating by mutableStateOf(false)
        private set

    var email by mutableStateOf("")
    var password by mutableStateOf("")

    var regStep by mutableStateOf(0)
    var regEmail by mutableStateOf("")
    var regPassword by mutableStateOf("")
    var regCode by mutableStateOf("")
        private set

    var regCodeRemainSecs by mutableStateOf(-1)
        private set

    var uid by mutableStateOf("")
        private set
    var generatedUsername by mutableStateOf("")
        private set
    var name by mutableStateOf("")
    var intro by mutableStateOf("")
    /** Pre-selected to `2` ("神没有性别", mapped to `null` on backend). */
    var gender by mutableStateOf<Int?>(2)

    var activeCaptchaChallenge by mutableStateOf<ActiveCaptchaChallenge?>(null)
        private set
    var submittingCaptchaToken by mutableStateOf(false)
        private set

    private var authSource: AuthSource? = null
    private var lastSentCodeEmail: String? = null
    private var lastAutoSubmittedCode: String? = null
    private var reusableRegisterCaptchaKey: String? = null
    private var pendingAutoRegisterOnCaptcha: Boolean = false

    val loginInlineCaptcha = InlineCaptchaController(
        scope = viewModelScope,
        api = api,
        flow = AuthSource.FLOW_LOGIN,
        sourceProvider = { authSource?.wireScene },
    )

    val registerInlineCaptcha = InlineCaptchaController(
        scope = viewModelScope,
        api = api,
        flow = AuthSource.FLOW_REGISTER,
        sourceProvider = { authSource?.wireScene },
        onVerified = ::onRegisterInlineCaptchaVerified,
    )

    fun mounted(route: Route.Auth = Route.Auth()) {
        global.rememberInviterUid(route.inviterUid)
        authSource = AuthSource.resolve(
            route = route,
            recorded = global.consumeAuthSource(),
            sessionInviterUid = global.sessionInviterUid,
        )
        startCountdownJob()
    }

    fun unmount() {
        cancelCaptcha()
        clearInput()
        countdownJob?.cancel()
        countdownJob = null
    }

    private fun clearInput() {
        email = ""
        password = ""
        regStep = 0
        regEmail = ""
        regPassword = ""
        regCode = ""
        lastSentCodeEmail = null
        lastAutoSubmittedCode = null
        reusableRegisterCaptchaKey = null
        pendingAutoRegisterOnCaptcha = false
        loginInlineCaptcha.reset()
        registerInlineCaptcha.reset()
        uid = ""
        generatedUsername = ""
        name = ""
        intro = ""
        gender = 2
    }

    private var countdownJob: Job? = null

    private fun startCountdownJob() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch(Dispatchers.Default) {
            while (isActive) {
                if (regCodeRemainSecs >= 0) {
                    regCodeRemainSecs -= 1
                }
                delay(1000)
            }
        }
    }

    fun updateRegCode(raw: String) {
        val cleaned = extractVerificationCodeInput(raw)
        if (cleaned != regCode) {
            regCode = cleaned
            if (cleaned.length < 6) {
                lastAutoSubmittedCode = null
                pendingAutoRegisterOnCaptcha = false
            }
        }
        if (cleaned.length == 6 && !isOperating && activeCaptchaChallenge == null && cleaned != lastAutoSubmittedCode) {
            if (usesInlineCaptcha && !registerInlineCaptcha.isReady) {
                pendingAutoRegisterOnCaptcha = true
            } else {
                pendingAutoRegisterOnCaptcha = false
                lastAutoSubmittedCode = cleaned
                regNextStep()
            }
        }
    }

    private fun onRegisterInlineCaptchaVerified() {
        if (pendingAutoRegisterOnCaptcha && regStep == 1 && regCode.length == 6 && !isOperating) {
            pendingAutoRegisterOnCaptcha = false
            lastAutoSubmittedCode = regCode
            regNextStep()
        }
    }

    fun regSendEmailCode() {
        viewModelScope.launch(Dispatchers.Default) {
            sendEmailCodeInternal(advanceToVerifyStep = false)
        }
    }

    private suspend fun sendEmailCodeInternal(advanceToVerifyStep: Boolean) {
        val trimmedEmail = regEmail.trim()
        regEmail = trimmedEmail

        // If a valid cooldown is already running for the exact same email (e.g. user went Back and Next),
        // let them re-enter the code input step without failing on the 60-second cooldown.
        if (advanceToVerifyStep && regCodeRemainSecs > 0 && lastSentCodeEmail == trimmedEmail) {
            regStep = 1
            return
        }

        try {
            isOperating = true
            val result = api.authModule.sendEmailCode(
                AuthModule.SendEmailCodeReq(
                    email = trimmedEmail,
                    flow = AuthSource.FLOW_REGISTER,
                    source = authSource?.wireScene,
                )
            )
            if (!result.ok) {
                val errData = result.err()
                global.alert(errData.msg)
                return
            }
            lastSentCodeEmail = trimmedEmail
            lastAutoSubmittedCode = null
            regCodeRemainSecs = 60
            if (advanceToVerifyStep) {
                regStep = 1
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            Logger.e("auth", "Failed to send email code", e)
            global.alert(e.message)
        } finally {
            isOperating = false
        }
    }

    fun regNextStep() {
        if (isOperating) return
        if (regStep == 0) {
            val trimmedEmail = regEmail.trim()
            regEmail = trimmedEmail
            if (!validateEmailPattern(trimmedEmail)) {
                global.alert(Res.string.auth_invalid_email)
                return
            }
            if (!validatePasswordPattern(regPassword)) {
                global.alert(Res.string.auth_password_too_short)
                return
            }
            viewModelScope.launch(Dispatchers.Default) {
                sendEmailCodeInternal(advanceToVerifyStep = true)
            }
        } else if (regStep == 1) {
            register()
        }
    }

    fun finishRegister() {
        if (isOperating) return
        val username = name.trim()
        if (username.isEmpty()) return

        val trimmedBio = intro.trim()
        val mappedGender = gender.takeUnless { it == 2 }

        // Zero-latency path: user kept their bestowed `神人xxxxxxxx` codename and default "神没有性别"
        // with no custom bio, which already matches the server's initial record.
        if (username == generatedUsername && trimmedBio.isEmpty() && mappedGender == null) {
            navigate(NavigationRequest.FinishAuth)
            return
        }

        viewModelScope.launch {
            isOperating = true
            try {
                val resp = api.userModule.updateProfile(
                    UserModule.UpdateProfileReq(
                        username = username,
                        bio = trimmedBio.ifEmpty { null },
                        gender = mappedGender,
                    )
                )
                if (resp.ok) {
                    dataStore.set(PreferencesKeys.USER_NAME, username)
                    uid.toLongOrNull()?.let { parsedUid ->
                        global.setLoginUser(parsedUid, username, null, false)
                    }
                    navigate(NavigationRequest.FinishAuth)
                } else {
                    val err = resp.err()
                    val message = profileUpdateErrorMessage(err.code)
                    if (message != null) global.alert(message) else global.alert(err.msg)
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                global.alert(e.message)
            } finally {
                isOperating = false
            }
        }
    }

    fun skipProfile() {
        navigate(NavigationRequest.FinishAuth)
    }

    fun startLogin() {
        if (isOperating) return
        val trimmedEmail = email.trim()
        email = trimmedEmail
        if (trimmedEmail.isBlank() || password.isBlank()) return
        if (usesInlineCaptcha && !loginInlineCaptcha.isReady) return

        viewModelScope.launch {
            val verifiedKey = if (usesInlineCaptcha) {
                loginInlineCaptcha.verifiedKey ?: return@launch
            } else {
                obtainVerifiedCaptchaKey(flow = AuthSource.FLOW_LOGIN) ?: return@launch
            }
            doLogin(trimmedEmail, verifiedKey)
        }
    }

    private fun register() {
        if (regCode.isBlank()) return
        if (usesInlineCaptcha && !registerInlineCaptcha.isReady) return
        viewModelScope.launch {
            val verifiedKey = if (usesInlineCaptcha) {
                registerInlineCaptcha.verifiedKey ?: return@launch
            } else {
                // If an unconsumed captcha key is still valid from an immediate OTP-typo retry, reuse it
                val existingKey = reusableRegisterCaptchaKey?.takeIf { isCaptchaStillPassed(it) }
                val key = existingKey ?: obtainVerifiedCaptchaKey(flow = AuthSource.FLOW_REGISTER) ?: return@launch
                reusableRegisterCaptchaKey = key
                key
            }
            doRegister(verifiedKey)
        }
    }

    private suspend fun isCaptchaStillPassed(key: String): Boolean {
        return try {
            val resp = api.authModule.captchaStatus(key)
            resp.ok && resp.ok().status == AuthModule.CAPTCHA_STATUS_PASSED
        } catch (_: Throwable) {
            false
        }
    }

    private suspend fun doLogin(trimmedEmail: String, captchaKey: String) {
        try {
            isOperating = true
            val devInfo = currentDeviceInfo()
            val resp = api.authModule.loginEmail(
                AuthModule.LoginReq(
                    email = trimmedEmail,
                    password = password,
                    code = null,
                    deviceInfo = devInfo,
                    captchaKey = captchaKey,
                    source = authSource?.wireScene,
                )
            )
            if (resp.ok) {
                val data = resp.ok()
                api.setToken(data.token.accessToken, data.token.refreshToken, freshlyIssued = true, deviceInfo = devInfo)
                dataStore.set(PreferencesKeys.AUTH_ACCESS_TOKEN, data.token.accessToken)
                dataStore.set(PreferencesKeys.AUTH_REFRESH_TOKEN, data.token.refreshToken)
                dataStore.set(PreferencesKeys.AUTH_DEVICE_INFO, devInfo)

                val profile = api.userModule.profile(data.uid)
                val avatarUrl = if (profile.ok) profile.ok().avatarUrl else null
                val finalName = if (profile.ok) profile.ok().username else data.username

                dataStore.set(PreferencesKeys.USER_UID, data.uid)
                dataStore.set(PreferencesKeys.USER_NAME, finalName)
                global.setLoginUser(data.uid, finalName, avatarUrl, false)
                loginInlineCaptcha.reset()
                navigate(NavigationRequest.FinishAuth)
            } else {
                if (usesInlineCaptcha) {
                    loginInlineCaptcha.refresh()
                }
                global.alert(resp.err().msg)
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            if (usesInlineCaptcha) {
                loginInlineCaptcha.refresh()
            }
            Logger.e("auth", "Failed to login", e)
            global.alert(e.message)
        } finally {
            isOperating = false
        }
    }

    private suspend fun doRegister(captchaKey: String) = withContext(Dispatchers.Default) {
        try {
            isOperating = true
            val devInfo = currentDeviceInfo()
            val resp = api.authModule.registerEmail(
                AuthModule.RegisterReq(
                    email = regEmail.trim(),
                    password = regPassword,
                    code = regCode.trim(),
                    deviceInfo = devInfo,
                    captchaKey = captchaKey,
                    source = authSource?.wireScene,
                    sourceExtra = authSource?.toSourceExtra(),
                )
            )
            if (resp.ok) {
                reusableRegisterCaptchaKey = null
                registerInlineCaptcha.reset()
                val data: AuthModule.RegisterResp = resp.ok()
                uid = data.uid.toString()
                generatedUsername = data.generatedUsername
                name = data.generatedUsername
                intro = ""
                gender = 2
                regStep = 2

                api.setToken(data.token.accessToken, data.token.refreshToken, freshlyIssued = true, deviceInfo = devInfo)
                dataStore.set(PreferencesKeys.AUTH_ACCESS_TOKEN, data.token.accessToken)
                dataStore.set(PreferencesKeys.AUTH_REFRESH_TOKEN, data.token.refreshToken)
                dataStore.set(PreferencesKeys.AUTH_DEVICE_INFO, devInfo)

                dataStore.set(PreferencesKeys.USER_UID, data.uid)
                dataStore.set(PreferencesKeys.USER_NAME, data.generatedUsername)
                global.setLoginUser(data.uid, data.generatedUsername, null, false)
            } else {
                val err = resp.err()
                if (err.code == "invalid_captcha") {
                    reusableRegisterCaptchaKey = null
                    if (usesInlineCaptcha) {
                        registerInlineCaptcha.refresh()
                    }
                }
                global.alert(err.msg)
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            Logger.e("auth", "Failed to register", e)
            global.alert(e.message)
        } finally {
            isOperating = false
        }
    }

    private var captchaCont: Continuation<Boolean>? = null
    private var captchaPollJob: Job? = null

    private suspend fun obtainVerifiedCaptchaKey(flow: String): String? {
        isOperating = true
        val generated = try {
            val resp = api.authModule.generateCaptcha(flow = flow, source = authSource?.wireScene)
            if (!resp.ok) {
                global.alert(resp.err().msg)
                return null
            }
            resp.ok()
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            Logger.e("auth", "Failed to generate captcha", e)
            global.alert(Res.string.auth_forget_captcha_failed)
            return null
        } finally {
            isOperating = false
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
                Logger.e("auth", "Failed to submit inline captcha token", e)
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

    fun forgetPassword() {
        navigate(NavigationRequest.Push(Route.ForgetPassword))
    }

    private fun navigate(request: NavigationRequest) {
        _navigationRequests.tryEmit(request)
    }
}
