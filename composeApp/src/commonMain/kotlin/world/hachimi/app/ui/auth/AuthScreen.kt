package world.hachimi.app.ui.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.autofill.contentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.auth_almost_there
import hachimiworld.composeapp.generated.resources.auth_become_god
import hachimiworld.composeapp.generated.resources.auth_code_placeholder
import hachimiworld.composeapp.generated.resources.auth_complete_profile_subtitle
import hachimiworld.composeapp.generated.resources.auth_email_placeholder
import hachimiworld.composeapp.generated.resources.auth_finish
import hachimiworld.composeapp.generated.resources.auth_forget_password
import hachimiworld.composeapp.generated.resources.auth_gender_female
import hachimiworld.composeapp.generated.resources.auth_gender_male
import hachimiworld.composeapp.generated.resources.auth_gender_none
import hachimiworld.composeapp.generated.resources.auth_intro_placeholder
import hachimiworld.composeapp.generated.resources.auth_invalid_email
import hachimiworld.composeapp.generated.resources.auth_login
import hachimiworld.composeapp.generated.resources.auth_next_step
import hachimiworld.composeapp.generated.resources.auth_nickname_placeholder
import hachimiworld.composeapp.generated.resources.auth_one_more_step
import hachimiworld.composeapp.generated.resources.auth_password_placeholder
import hachimiworld.composeapp.generated.resources.auth_password_too_short
import hachimiworld.composeapp.generated.resources.auth_previous
import hachimiworld.composeapp.generated.resources.auth_register
import hachimiworld.composeapp.generated.resources.auth_resend
import hachimiworld.composeapp.generated.resources.auth_resend_with_seconds
import hachimiworld.composeapp.generated.resources.auth_skip
import hachimiworld.composeapp.generated.resources.auth_verification_sent_subtitle
import hachimiworld.composeapp.generated.resources.auth_welcome_home
import hachimiworld.composeapp.generated.resources.common_back_cd
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import soup.compose.material.motion.animation.materialSharedAxisX
import soup.compose.material.motion.animation.rememberSlideDistance
import world.hachimi.app.model.AuthViewModel
import world.hachimi.app.nav.HandleNavigationRequests
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.nav.Route
import world.hachimi.app.ui.TestTags
import world.hachimi.app.ui.auth.components.FormContent
import world.hachimi.app.ui.auth.components.InlineCaptchaField
import world.hachimi.app.ui.auth.components.LocalAuthPageSettled
import world.hachimi.app.ui.auth.components.PasswordToggleButton
import world.hachimi.app.ui.auth.components.PlatformCaptchaModal
import world.hachimi.app.ui.auth.components.PrewarmCaptchaEffect
import world.hachimi.app.ui.auth.components.usesInlineCaptcha
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.AccentButton
import world.hachimi.app.ui.design.components.CircularProgressIndicator
import world.hachimi.app.ui.design.components.ElevatedCard
import world.hachimi.app.ui.design.components.HachimiIconButton
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.RadioButton
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.TextButton
import world.hachimi.app.ui.design.components.TextField
import world.hachimi.app.ui.insets.multiplatformSafeDrawingPadding
import world.hachimi.app.ui.theme.LocalDarkMode
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.util.singleLined
import world.hachimi.app.util.validateEmailPattern
import world.hachimi.app.util.validatePasswordPattern

@Composable
fun AuthScreen(
    route: Route.Auth,
    vm: AuthViewModel = koinViewModel(),
) {
    val displayLoginAsInitial = route.initialLogin
    DisposableEffect(vm, route) {
        vm.mounted(route)
        onDispose { vm.unmount() }
    }
    val navigator = LocalNavigator.current
    var isLogin by remember(displayLoginAsInitial) { mutableStateOf(displayLoginAsInitial) }

    HandleNavigationRequests(vm.navigationRequests, navigator)
    PrewarmCaptchaEffect()

    val page = when {
        isLogin -> AuthPage.Login
        vm.regStep == 0 -> AuthPage.Register
        vm.regStep == 1 -> AuthPage.RegisterVerify
        vm.regStep == 2 -> AuthPage.RegisterProfile
        else -> AuthPage.Login
    }

    val darkTheme = LocalDarkMode.current

    Box(Modifier.fillMaxSize()) {
        AuthScreenLayout(
            page = page,
            onBack = { navigator.finishAuth() },
            loginContent = {
                LoginFormContent(
                    email = vm.email,
                    onEmailChange = { vm.email = it.singleLined() },
                    password = vm.password,
                    onPasswordChange = { vm.password = it.singleLined() },
                    isOperating = vm.isOperating,
                    onForgetPassword = vm::forgetPassword,
                    onToRegister = { isLogin = false },
                    onSubmitLogin = vm::startLogin,
                    captchaReady = vm.loginInlineCaptcha.isReady,
                    inlineCaptchaSlot = {
                        InlineCaptchaField(
                            controller = vm.loginInlineCaptcha,
                            darkTheme = darkTheme,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    },
                )
            },
            registerContent = {
                RegisterFormContent(
                    email = vm.regEmail,
                    onEmailChange = { vm.regEmail = it.singleLined() },
                    password = vm.regPassword,
                    onPasswordChange = { vm.regPassword = it.singleLined() },
                    isOperating = vm.isOperating,
                    onToLogin = { isLogin = true },
                    onNextStep = vm::regNextStep,
                )
            },
            verifyContent = {
                RegisterVerifyFormContent(
                    code = vm.regCode,
                    onCodeChange = vm::updateRegCode,
                    remainSecs = vm.regCodeRemainSecs,
                    isOperating = vm.isOperating,
                    onResend = vm::regSendEmailCode,
                    onPrevious = { vm.regStep = 0 },
                    onSubmit = vm::regNextStep,
                    captchaReady = vm.registerInlineCaptcha.isReady,
                    inlineCaptchaSlot = {
                        InlineCaptchaField(
                            controller = vm.registerInlineCaptcha,
                            darkTheme = darkTheme,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    },
                )
            },
            profileContent = {
                RegisterProfileFormContent(
                    generatedUsername = vm.generatedUsername,
                    name = vm.name,
                    onNameChange = { vm.name = it.singleLined() },
                    intro = vm.intro,
                    onIntroChange = { vm.intro = it },
                    gender = vm.gender,
                    onGenderChange = { vm.gender = it },
                    isOperating = vm.isOperating,
                    onFinish = vm::finishRegister,
                    onSkip = vm::skipProfile,
                )
            },
        )

        if (!usesInlineCaptcha) {
            vm.activeCaptchaChallenge?.let { challenge ->
                PlatformCaptchaModal(
                    challenge = challenge,
                    darkTheme = darkTheme,
                    submitting = vm.submittingCaptchaToken,
                    onSubmitToken = vm::submitCaptchaToken,
                    onVerifiedByPage = vm::onCaptchaVerifiedByPage,
                    onCancel = vm::cancelCaptcha,
                )
            }
        }
    }
}

internal enum class AuthPage {
    Login, Register, RegisterVerify, RegisterProfile
}

@Composable
internal fun AuthScreenLayout(
    page: AuthPage,
    onBack: () -> Unit,
    loginContent: @Composable () -> Unit,
    registerContent: @Composable () -> Unit,
    verifyContent: @Composable () -> Unit,
    profileContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .fillMaxSize()
            .testTag(TestTags.AUTH_SCREEN)
            .multiplatformSafeDrawingPadding()
    ) {
        HachimiIconButton(
            modifier = Modifier
                .padding(16.dp)
                .align(Alignment.TopStart)
                .testTag(TestTags.AUTH_BACK),
            onClick = onBack,
            touchMode = true,
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(Res.string.common_back_cd),
            )
        }

        ElevatedCard(
            Modifier
                .padding(horizontal = 24.dp, vertical = 24.dp)
                .widthIn(max = 512.dp)
                .fillMaxWidth()
                .align(Alignment.Center)
        ) {
            val slideDistance = rememberSlideDistance()
            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    materialSharedAxisX(targetState > initialState, slideDistance)
                },
            ) { currentPage ->
                CompositionLocalProvider(LocalAuthPageSettled provides !transition.isRunning) {
                    Box(
                        Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 32.dp, vertical = 24.dp)
                    ) {
                        when (currentPage) {
                            AuthPage.Login -> loginContent()
                            AuthPage.Register -> registerContent()
                            AuthPage.RegisterVerify -> verifyContent()
                            AuthPage.RegisterProfile -> profileContent()
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun LoginFormContent(
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    isOperating: Boolean,
    onForgetPassword: () -> Unit,
    onToRegister: () -> Unit,
    onSubmitLogin: () -> Unit,
    captchaReady: Boolean = true,
    hasInlineCaptcha: Boolean = usesInlineCaptcha,
    inlineCaptchaSlot: @Composable () -> Unit = {},
) {
    val autoFillManager = LocalAutofillManager.current
    var emailFocused by remember { mutableStateOf(false) }
    val passwordFocusRequester = remember { FocusRequester() }

    FormContent(
        title = { Text(stringResource(Res.string.auth_welcome_home)) },
        subtitle = {},
    ) {
        Column {
            TextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .contentType(ContentType.EmailAddress + ContentType.Username)
                    .onFocusChanged { emailFocused = it.isFocused },
                value = email,
                onValueChange = onEmailChange,
                placeholder = { Text(stringResource(Res.string.auth_email_placeholder)) },
                leadingIcon = { Icon(Icons.Outlined.Mail, null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                ),
                keyboardActions = KeyboardActions(
                    onNext = { passwordFocusRequester.requestFocus() },
                ),
            )
            EmailDomainChips(
                email = email,
                visible = emailFocused || email.contains('@'),
                onSelectDomain = { completed ->
                    onEmailChange(completed)
                    passwordFocusRequester.requestFocus()
                },
                modifier = Modifier.padding(top = 6.dp),
            )
            Spacer(Modifier.height(18.dp))

            var showPassword by remember { mutableStateOf(false) }
            val canSubmit = !isOperating && email.trim().isNotEmpty() && password.isNotBlank() && captchaReady
            TextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(passwordFocusRequester)
                    .contentType(ContentType.Password),
                value = password,
                onValueChange = onPasswordChange,
                leadingIcon = { Icon(Icons.Outlined.Lock, null) },
                placeholder = { Text(stringResource(Res.string.auth_password_placeholder)) },
                trailingIcon = {
                    PasswordToggleButton(
                        showPassword,
                        onValueChange = { showPassword = it },
                    )
                },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (canSubmit) {
                            autoFillManager?.commit()
                            onSubmitLogin()
                        }
                    }
                ),
            )
            Spacer(Modifier.height(8.dp))
            TextButton(
                modifier = Modifier.align(Alignment.End),
                onClick = onForgetPassword,
            ) {
                Text(stringResource(Res.string.auth_forget_password))
            }
            inlineCaptchaSlot()
            Spacer(Modifier.height(if (hasInlineCaptcha) 16.dp else 24.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(modifier = Modifier.height(48.dp), onClick = onToRegister) {
                    Text(stringResource(Res.string.auth_register))
                }

                Spacer(Modifier.weight(1f))

                AccentButton(
                    modifier = Modifier.size(width = 112.dp, height = 48.dp),
                    onClick = {
                        autoFillManager?.commit()
                        onSubmitLogin()
                    },
                    enabled = canSubmit,
                ) {
                    if (isOperating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = HachimiTheme.colorScheme.onSurfaceReverse,
                        )
                    } else {
                        Text(stringResource(Res.string.auth_login))
                    }
                }
            }
        }
    }
}

@Composable
internal fun RegisterFormContent(
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    isOperating: Boolean,
    onToLogin: () -> Unit,
    onNextStep: () -> Unit,
    forceShowDomainChips: Boolean = false,
) {
    val autoFillManager = LocalAutofillManager.current
    val passwordFocusRequester = remember { FocusRequester() }
    val currentEmail by rememberUpdatedState(email)
    val currentPassword by rememberUpdatedState(password)

    var emailFocused by remember { mutableStateOf(false) }
    var emailHadFocus by remember { mutableStateOf(false) }
    var emailValidationArmed by remember { mutableStateOf(false) }

    var passwordFocused by remember { mutableStateOf(false) }
    var passwordHadFocus by remember { mutableStateOf(false) }
    var passwordValidationArmed by remember { mutableStateOf(false) }
    var showPassword by remember { mutableStateOf(false) }

    val showEmailError = emailValidationArmed && !validateEmailPattern(email)
    val showPasswordError = passwordValidationArmed && !validatePasswordPattern(password)

    fun trySubmit() {
        val emailOk = validateEmailPattern(email)
        val passwordOk = validatePasswordPattern(password)
        emailValidationArmed = !emailOk
        passwordValidationArmed = !passwordOk
        if (emailOk && passwordOk && !isOperating) {
            autoFillManager?.commit()
            onNextStep()
        }
    }

    FormContent(
        title = { Text(stringResource(Res.string.auth_become_god)) },
        subtitle = {},
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column {
                TextField(
                    modifier = Modifier
                        .fillMaxWidth()
                        .contentType(ContentType.EmailAddress + ContentType.NewUsername)
                        .onFocusChanged { state ->
                            if (state.isFocused) {
                                emailFocused = true
                                emailHadFocus = true
                            } else {
                                emailFocused = false
                                if (emailHadFocus && currentEmail.isNotBlank()) {
                                    emailValidationArmed = true
                                }
                            }
                        },
                    value = email,
                    onValueChange = { next ->
                        onEmailChange(next)
                        emailValidationArmed = false
                    },
                    leadingIcon = { Icon(Icons.Outlined.Mail, null) },
                    placeholder = { Text(stringResource(Res.string.auth_email_placeholder)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { passwordFocusRequester.requestFocus() },
                    ),
                    supportingText = if (showEmailError) {
                        {
                            Text(
                                text = stringResource(Res.string.auth_invalid_email),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    } else null,
                )
                EmailDomainChips(
                    email = email,
                    visible = forceShowDomainChips || emailFocused || email.contains('@'),
                    onSelectDomain = { completed ->
                        onEmailChange(completed)
                        emailValidationArmed = false
                        passwordFocusRequester.requestFocus()
                    },
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            TextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(passwordFocusRequester)
                    .contentType(ContentType.NewPassword)
                    .onFocusChanged { state ->
                        if (state.isFocused) {
                            passwordFocused = true
                            passwordHadFocus = true
                        } else {
                            passwordFocused = false
                            if (passwordHadFocus && currentPassword.isNotBlank()) {
                                passwordValidationArmed = true
                            }
                        }
                    },
                value = password,
                onValueChange = { next ->
                    onPasswordChange(next)
                    passwordValidationArmed = false
                },
                leadingIcon = { Icon(Icons.Outlined.Lock, null) },
                placeholder = { Text(stringResource(Res.string.auth_password_placeholder)) },
                trailingIcon = {
                    PasswordToggleButton(
                        showPassword,
                        onValueChange = { showPassword = it },
                    )
                },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (email.isNotBlank() && password.isNotBlank()) {
                            trySubmit()
                        }
                    },
                ),
                supportingText = if (showPasswordError) {
                    {
                        Text(
                            text = stringResource(Res.string.auth_password_too_short),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                } else null,
            )

            Spacer(Modifier.height(10.dp))

            val canClickNext = email.trim().isNotEmpty() && password.isNotBlank() && !isOperating
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    modifier = Modifier.height(48.dp),
                    onClick = onToLogin,
                ) {
                    Text(stringResource(Res.string.auth_login))
                }

                Spacer(Modifier.weight(1f))

                AccentButton(
                    modifier = Modifier.size(width = 112.dp, height = 48.dp),
                    onClick = ::trySubmit,
                    enabled = canClickNext,
                ) {
                    if (isOperating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = HachimiTheme.colorScheme.onSurfaceReverse,
                        )
                    } else {
                        Text(stringResource(Res.string.auth_next_step))
                    }
                }
            }
        }
    }
}

@Composable
internal fun RegisterVerifyFormContent(
    code: String,
    onCodeChange: (String) -> Unit,
    remainSecs: Int,
    isOperating: Boolean,
    onResend: () -> Unit,
    onPrevious: () -> Unit,
    onSubmit: () -> Unit,
    captchaReady: Boolean = true,
    hasInlineCaptcha: Boolean = usesInlineCaptcha,
    inlineCaptchaSlot: @Composable () -> Unit = {},
) {
    val codeFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { codeFocusRequester.requestFocus() }
    }

    FormContent(
        title = { Text(stringResource(Res.string.auth_almost_there)) },
        subtitle = { Text(stringResource(Res.string.auth_verification_sent_subtitle)) },
    ) {
        Column {
            TextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(codeFocusRequester)
                    .contentType(ContentType.SmsOtpCode),
                value = code,
                onValueChange = onCodeChange,
                leadingIcon = { Icon(Icons.Outlined.Security, null) },
                placeholder = { Text(stringResource(Res.string.auth_code_placeholder)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (!isOperating && code.isNotBlank() && captchaReady) {
                            onSubmit()
                        }
                    }
                ),
            )

            Spacer(Modifier.height(8.dp))
            val sendCodeEnabled = remainSecs < 0
            TextButton(
                modifier = Modifier.align(Alignment.End),
                onClick = onResend,
                enabled = sendCodeEnabled && !isOperating,
            ) {
                Text(
                    if (sendCodeEnabled) stringResource(Res.string.auth_resend)
                    else stringResource(Res.string.auth_resend_with_seconds, remainSecs)
                )
            }
            inlineCaptchaSlot()
            Spacer(Modifier.height(if (hasInlineCaptcha) 16.dp else 24.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    modifier = Modifier.size(width = 112.dp, height = 48.dp),
                    onClick = onPrevious,
                    enabled = !isOperating,
                ) {
                    Text(stringResource(Res.string.auth_previous))
                }

                Spacer(Modifier.weight(1f))

                AccentButton(
                    modifier = Modifier.size(width = 112.dp, height = 48.dp),
                    onClick = onSubmit,
                    enabled = code.isNotBlank() && !isOperating && captchaReady,
                ) {
                    if (isOperating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = HachimiTheme.colorScheme.onSurfaceReverse,
                        )
                    } else {
                        Text(stringResource(Res.string.auth_next_step))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RegisterProfileFormContent(
    generatedUsername: String,
    name: String,
    onNameChange: (String) -> Unit,
    intro: String,
    onIntroChange: (String) -> Unit,
    gender: Int?,
    onGenderChange: (Int) -> Unit,
    isOperating: Boolean,
    onFinish: () -> Unit,
    onSkip: () -> Unit,
) {
    FormContent(
        title = { Text(stringResource(Res.string.auth_one_more_step)) },
        subtitle = { Text(stringResource(Res.string.auth_complete_profile_subtitle)) },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            TextField(
                modifier = Modifier.fillMaxWidth(),
                value = name,
                onValueChange = onNameChange,
                placeholder = { Text(stringResource(Res.string.auth_nickname_placeholder)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next,
                ),
            )

            TextField(
                modifier = Modifier.fillMaxWidth(),
                value = intro,
                onValueChange = onIntroChange,
                placeholder = { Text(stringResource(Res.string.auth_intro_placeholder)) },
                maxLines = 3,
                minLines = 2,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Default,
                ),
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RadioButton(
                    selected = gender == 0,
                    onClick = { onGenderChange(0) },
                ) {
                    Text(stringResource(Res.string.auth_gender_male))
                }
                RadioButton(
                    selected = gender == 1,
                    onClick = { onGenderChange(1) },
                ) {
                    Text(stringResource(Res.string.auth_gender_female))
                }
                RadioButton(
                    selected = gender == 2,
                    onClick = { onGenderChange(2) },
                ) {
                    Text(stringResource(Res.string.auth_gender_none))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AccentButton(
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    onClick = onFinish,
                    enabled = name.trim().isNotEmpty() && !isOperating,
                ) {
                    if (isOperating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = HachimiTheme.colorScheme.onSurfaceReverse,
                        )
                    } else {
                        Text(stringResource(Res.string.auth_finish))
                    }
                }

                TextButton(
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    onClick = onSkip,
                    enabled = !isOperating,
                ) {
                    Text(stringResource(Res.string.auth_skip))
                }
            }
        }
    }
}

// ─── Previews ────────────────────────────────────────────────────────

@Preview(widthDp = 420, heightDp = 720, name = "Login · Light")
@Composable
private fun LoginLightPreview() {
    PreviewTheme(darkTheme = false, background = true) {
        AuthScreenLayout(
            page = AuthPage.Login,
            onBack = {},
            loginContent = {
                LoginFormContent(
                    email = "mambo@",
                    onEmailChange = {},
                    password = "",
                    onPasswordChange = {},
                    isOperating = false,
                    onForgetPassword = {},
                    onToRegister = {},
                    onSubmitLogin = {},
                )
            },
            registerContent = {},
            verifyContent = {},
            profileContent = {},
        )
    }
}

@Preview(widthDp = 420, heightDp = 720, name = "Login · Dark")
@Composable
private fun LoginDarkPreview() {
    PreviewTheme(darkTheme = true, background = true) {
        AuthScreenLayout(
            page = AuthPage.Login,
            onBack = {},
            loginContent = {
                LoginFormContent(
                    email = "mambo@qq.com",
                    onEmailChange = {},
                    password = "password123",
                    onPasswordChange = {},
                    isOperating = false,
                    onForgetPassword = {},
                    onToRegister = {},
                    onSubmitLogin = {},
                )
            },
            registerContent = {},
            verifyContent = {},
            profileContent = {},
        )
    }
}

@Preview(widthDp = 420, heightDp = 760, name = "Register · Light (Domain Chips)")
@Composable
private fun RegisterLightPreview() {
    PreviewTheme(darkTheme = false, background = true) {
        AuthScreenLayout(
            page = AuthPage.Register,
            onBack = {},
            loginContent = {},
            registerContent = {
                RegisterFormContent(
                    email = "hachimi",
                    onEmailChange = {},
                    password = "",
                    onPasswordChange = {},
                    isOperating = false,
                    onToLogin = {},
                    onNextStep = {},
                    forceShowDomainChips = true,
                )
            },
            verifyContent = {},
            profileContent = {},
        )
    }
}

@Preview(widthDp = 420, heightDp = 760, name = "Register · Dark")
@Composable
private fun RegisterDarkPreview() {
    PreviewTheme(darkTheme = true, background = true) {
        AuthScreenLayout(
            page = AuthPage.Register,
            onBack = {},
            loginContent = {},
            registerContent = {
                RegisterFormContent(
                    email = "mambo@q",
                    onEmailChange = {},
                    password = "password123",
                    onPasswordChange = {},
                    isOperating = false,
                    onToLogin = {},
                    onNextStep = {},
                    forceShowDomainChips = true,
                )
            },
            verifyContent = {},
            profileContent = {},
        )
    }
}

@Preview(widthDp = 420, heightDp = 720, name = "Verify OTP · Light")
@Composable
private fun VerifyLightPreview() {
    PreviewTheme(darkTheme = false, background = true) {
        AuthScreenLayout(
            page = AuthPage.RegisterVerify,
            onBack = {},
            loginContent = {},
            registerContent = {},
            verifyContent = {
                RegisterVerifyFormContent(
                    code = "4829",
                    onCodeChange = {},
                    remainSecs = 54,
                    isOperating = false,
                    onResend = {},
                    onPrevious = {},
                    onSubmit = {},
                )
            },
            profileContent = {},
        )
    }
}

@Preview(widthDp = 420, heightDp = 720, name = "Verify OTP · Dark")
@Composable
private fun VerifyDarkPreview() {
    PreviewTheme(darkTheme = true, background = true) {
        AuthScreenLayout(
            page = AuthPage.RegisterVerify,
            onBack = {},
            loginContent = {},
            registerContent = {},
            verifyContent = {
                RegisterVerifyFormContent(
                    code = "482910",
                    onCodeChange = {},
                    remainSecs = -1,
                    isOperating = false,
                    onResend = {},
                    onPrevious = {},
                    onSubmit = {},
                )
            },
            profileContent = {},
        )
    }
}

@Preview(widthDp = 420, heightDp = 780, name = "Profile (只差一步) · Light")
@Composable
private fun ProfileLightPreview() {
    PreviewTheme(darkTheme = false, background = true) {
        AuthScreenLayout(
            page = AuthPage.RegisterProfile,
            onBack = {},
            loginContent = {},
            registerContent = {},
            verifyContent = {},
            profileContent = {
                RegisterProfileFormContent(
                    generatedUsername = "神人04829103",
                    name = "神人04829103",
                    onNameChange = {},
                    intro = "",
                    onIntroChange = {},
                    gender = 2,
                    onGenderChange = {},
                    isOperating = false,
                    onFinish = {},
                    onSkip = {},
                )
            },
        )
    }
}

@Preview(widthDp = 420, heightDp = 780, name = "Profile (只差一步) · Dark")
@Composable
private fun ProfileDarkPreview() {
    PreviewTheme(darkTheme = true, background = true) {
        AuthScreenLayout(
            page = AuthPage.RegisterProfile,
            onBack = {},
            loginContent = {},
            registerContent = {},
            verifyContent = {},
            profileContent = {
                RegisterProfileFormContent(
                    generatedUsername = "神人04829103",
                    name = "神人04829103",
                    onNameChange = {},
                    intro = "",
                    onIntroChange = {},
                    gender = 2,
                    onGenderChange = {},
                    isOperating = false,
                    onFinish = {},
                    onSkip = {},
                )
            },
        )
    }
}
