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
import hachimiworld.composeapp.generated.resources.auth_passwords_not_match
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
    var isSendingEmailCode by mutableStateOf(false)
        private set

    var email by mutableStateOf("")
    var password by mutableStateOf("")

    var regStep by mutableStateOf(0)
    var regEmail by mutableStateOf("")
    var regPassword by mutableStateOf("")
    var regPasswordRepeat by mutableStateOf("")
    var regCode by mutableStateOf("")

    var regCodeRemainSecs by mutableStateOf(-1)
        private set


    var uid by mutableStateOf("")
        private set
    var name by mutableStateOf("")
    var intro by mutableStateOf("")
    var gender by mutableStateOf<Int?>(2)

    var activeCaptchaChallenge by mutableStateOf<ActiveCaptchaChallenge?>(null)
        private set
    private var reusableRegisterCaptchaKey: String? = null

    val loginInlineCaptcha = InlineCaptchaController(
        scope = viewModelScope,
        api = api,
    )

    val registerInlineCaptcha = InlineCaptchaController(
        scope = viewModelScope,
        api = api,
    )

    fun mounted() {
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
        regPasswordRepeat = ""
        regCode = ""
        gender = 2
        reusableRegisterCaptchaKey = null
        loginInlineCaptcha.reset()
        registerInlineCaptcha.reset()
    }

    private var countdownJob: Job? = null

    private fun startCountdownJob() {
        countdownJob = viewModelScope.launch(Dispatchers.Default) {
            while (isActive) {
                regCodeRemainSecs -= 1
                delay(1000)
            }
        }
    }

    fun regSendEmailCode(advanceToVerifyStep: Boolean = false) {
        viewModelScope.launch(Dispatchers.Default) {
            try {
                isOperating = true
                isSendingEmailCode = true

                val result = api.authModule.sendEmailCode(AuthModule.SendEmailCodeReq(email = regEmail.trim()))
                if (!result.ok) {
                    val errData = result.err()
                    val message = authErrorMessage(errData.code)
                    if (message != null) global.alert(message) else global.alert(errData.msg)
                    // If user went back to step 0 and re-submitted within the 60s cooldown,
                    // still let them return to step 1 to enter the already-sent code.
                    if (advanceToVerifyStep && errData.code == "too_many_requests") {
                        regStep = 1
                    }
                    return@launch
                }
                regCodeRemainSecs = 60
                if (advanceToVerifyStep) {
                    regStep = 1
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.e("auth", "Failed to send email code", e)
                global.alert(e.message)
            } finally {
                isSendingEmailCode = false
                isOperating = false
            }
        }
    }

    fun regNextStep() {
        if (regStep == 0) {
            // Validate
            if (!validateEmailPattern(regEmail)) {
                global.alert(Res.string.auth_invalid_email)
                return
            }

            if (!validatePasswordPattern(regPassword)) {
                global.alert(Res.string.auth_password_too_short)
                return
            }

            if (regPassword != regPasswordRepeat) {
                global.alert(Res.string.auth_passwords_not_match)
                return
            }

            regSendEmailCode(advanceToVerifyStep = true)
        } else if (regStep == 1) {
            register()
        }
    }

    fun finishRegister() {
        viewModelScope.launch {
            isOperating = true
            try {
                // The server rejects names that start or end with a space
                val username = name.trim()
                val resp = api.userModule.updateProfile(
                    UserModule.UpdateProfileReq(
                        username = username,
                        bio = intro.trim().ifBlank { null },
                        gender = gender.takeUnless { it == 2 }, // Map 2 to null
                    )
                )
                if (resp.ok) {
                    dataStore.set(PreferencesKeys.USER_NAME, username)
                    global.setLoginUser(uid.toLong(), username, null, false)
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

    private suspend fun doLogin(captchaKey: String) {
        try {
            isOperating = true
            val devInfo = currentDeviceInfo()
            val resp = api.authModule.loginEmail(
                AuthModule.LoginReq(
                    email = email.trim(),
                    password = password,
                    code = null,
                    deviceInfo = devInfo,
                    captchaKey = captchaKey
                )
            )
            if (resp.ok) {
                val data = resp.ok()

                // Set token
                api.setToken(
                    accessToken = data.token.accessToken,
                    refreshToken = data.token.refreshToken,
                    freshlyIssued = true,
                    deviceInfo = devInfo,
                )
                dataStore.set(PreferencesKeys.AUTH_ACCESS_TOKEN, data.token.accessToken)
                dataStore.set(PreferencesKeys.AUTH_REFRESH_TOKEN, data.token.refreshToken)
                dataStore.set(PreferencesKeys.AUTH_DEVICE_INFO, devInfo)

                val profile = api.userModule.profile(data.uid)
                if (!profile.ok) {
                    global.alert(profile.err().msg)
                    return
                }
                val profileData = profile.ok()
                // Save login status
                dataStore.set(PreferencesKeys.USER_UID, profileData.uid)
                dataStore.set(PreferencesKeys.USER_NAME, profileData.username)
                global.setLoginUser(data.uid, data.username, profileData.avatarUrl, false, profileData.isCreator)
                loginInlineCaptcha.reset()
                navigate(NavigationRequest.FinishAuth)
            } else {
                if (usesInlineCaptcha) {
                    loginInlineCaptcha.refresh()
                }
                val err = resp.err()
                val message = authErrorMessage(err.code)
                if (message != null) global.alert(message) else global.alert(err.msg)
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
                    captchaKey = captchaKey
                )
            )
            if (resp.ok) {
                reusableRegisterCaptchaKey = null
                registerInlineCaptcha.reset()
                val data: AuthModule.RegisterResp = resp.ok()
                uid = data.uid.toString()
                name = data.generatedUsername

                regStep = 2

                // Set token to the api client
                api.setToken(
                    accessToken = data.token.accessToken,
                    refreshToken = data.token.refreshToken,
                    freshlyIssued = true,
                    deviceInfo = devInfo,
                )

                // Save token
                dataStore.set(PreferencesKeys.AUTH_ACCESS_TOKEN, data.token.accessToken)
                dataStore.set(PreferencesKeys.AUTH_REFRESH_TOKEN, data.token.refreshToken)
                dataStore.set(PreferencesKeys.AUTH_DEVICE_INFO, devInfo)

                // Set login user status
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
                val message = authErrorMessage(err.code)
                if (message != null) global.alert(message) else global.alert(err.msg)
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

    private suspend fun obtainVerifiedCaptchaKey(): String? {
        isOperating = true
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

    private suspend fun isCaptchaStillPassed(key: String): Boolean {
        return try {
            val resp = api.authModule.captchaStatus(key)
            resp.ok && resp.ok().status == AuthModule.CAPTCHA_STATUS_PASSED
        } catch (_: Throwable) {
            false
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

    fun startLogin() {
        if (isOperating) return
        if (usesInlineCaptcha && !loginInlineCaptcha.isReady) return
        viewModelScope.launch {
            val verifiedKey = if (usesInlineCaptcha) {
                loginInlineCaptcha.verifiedKey ?: return@launch
            } else {
                obtainVerifiedCaptchaKey() ?: return@launch
            }
            doLogin(verifiedKey)
        }
    }

    private fun register() {
        if (isOperating) return
        if (usesInlineCaptcha && !registerInlineCaptcha.isReady) return
        viewModelScope.launch {
            val verifiedKey = if (usesInlineCaptcha) {
                registerInlineCaptcha.verifiedKey ?: return@launch
            } else {
                val existingKey = reusableRegisterCaptchaKey?.takeIf { isCaptchaStillPassed(it) }
                val key = existingKey ?: obtainVerifiedCaptchaKey() ?: return@launch
                reusableRegisterCaptchaKey = key
                key
            }
            doRegister(verifiedKey)
        }
    }

    fun forgetPassword() {
        navigate(NavigationRequest.Push(Route.ForgetPassword))
    }

    private fun navigate(request: NavigationRequest) {
        _navigationRequests.tryEmit(request)
    }
}