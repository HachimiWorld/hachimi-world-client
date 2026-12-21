package world.hachimi.app.ui.auth

import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.auth_almost_there
import hachimiworld.composeapp.generated.resources.auth_become_god
import hachimiworld.composeapp.generated.resources.auth_code_placeholder
import hachimiworld.composeapp.generated.resources.auth_complete_profile_subtitle
import hachimiworld.composeapp.generated.resources.auth_confirm_password_placeholder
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
import hachimiworld.composeapp.generated.resources.auth_passwords_not_match
import hachimiworld.composeapp.generated.resources.auth_previous
import hachimiworld.composeapp.generated.resources.auth_register
import hachimiworld.composeapp.generated.resources.auth_resend
import hachimiworld.composeapp.generated.resources.auth_resend_with_seconds
import hachimiworld.composeapp.generated.resources.auth_skip
import hachimiworld.composeapp.generated.resources.auth_verification_sent_subtitle
import hachimiworld.composeapp.generated.resources.auth_welcome_home
import hachimiworld.composeapp.generated.resources.common_back_cd
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.autofill.contentType
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import soup.compose.material.motion.animation.materialSharedAxisX
import soup.compose.material.motion.animation.rememberSlideDistance
import world.hachimi.app.model.AuthViewModel
import world.hachimi.app.nav.HandleNavigationRequests
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.ui.TestTags
import world.hachimi.app.ui.auth.components.FormContent
import world.hachimi.app.ui.auth.components.InlineCaptchaField
import world.hachimi.app.ui.auth.components.LocalAuthPageSettled
import world.hachimi.app.ui.auth.components.PasswordToggleButton
import world.hachimi.app.ui.auth.components.PlatformCaptchaDialog
import world.hachimi.app.ui.auth.components.PrewarmCaptchaEffect
import world.hachimi.app.ui.auth.components.usesInlineCaptcha
import world.hachimi.app.ui.design.components.AccentButton
import world.hachimi.app.ui.design.components.ElevatedCard
import world.hachimi.app.ui.design.components.HachimiIconButton
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.TextButton
import world.hachimi.app.ui.design.components.TextField
import world.hachimi.app.ui.insets.multiplatformSafeDrawingPadding
import world.hachimi.app.ui.theme.LocalDarkMode
import world.hachimi.app.util.singleLined
import world.hachimi.app.util.validateEmailPattern
import world.hachimi.app.util.validatePasswordPattern

@Composable
fun AuthScreen(
    displayLoginAsInitial: Boolean,
    vm: AuthViewModel = koinViewModel()
) {
    DisposableEffect(vm) {
        vm.mounted()
        onDispose { vm.unmount() }
    }
    val navigator = LocalNavigator.current
    var isLogin by remember(displayLoginAsInitial) { mutableStateOf(displayLoginAsInitial) }

    HandleNavigationRequests(vm.navigationRequests, navigator)
    PrewarmCaptchaEffect()
    val darkTheme = LocalDarkMode.current

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .testTag(TestTags.AUTH_SCREEN)
            .multiplatformSafeDrawingPadding()
    ) {
        val viewportHeight = maxHeight
        Box(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = viewportHeight),
                contentAlignment = Alignment.Center,
            ) {
                ElevatedCard(
                    Modifier
                        .padding(horizontal = 24.dp, vertical = 64.dp)
                        .widthIn(max = 512.dp)
                        .fillMaxWidth()
                ) {
                    val form = when {
                        isLogin -> Form.Login
                        vm.regStep == 0 -> Form.Register
                        vm.regStep == 1 -> Form.RegisterVerify
                        vm.regStep == 2 -> Form.RegisterProfile
                        else -> error("unreachable")
                    }

                    val slideDistance = rememberSlideDistance()

                    AnimatedContent(
                        modifier = Modifier,
                        targetState = form,
                        transitionSpec = {
                            materialSharedAxisX(targetState > initialState, slideDistance)
                        }
                    ) { page ->
                        CompositionLocalProvider(LocalAuthPageSettled provides !transition.isRunning) {
                            Box(Modifier.padding(horizontal = 32.dp, vertical = 24.dp)) {
                                when (page) {
                                    Form.Login -> LoginForm(
                                        vm = vm,
                                        darkTheme = darkTheme,
                                        toRegister = { isLogin = false }
                                    )

                                    Form.Register -> RegisterForm(
                                        vm = vm,
                                        toLogin = { isLogin = true }
                                    )

                                    Form.RegisterVerify -> RegisterVerifyForm(vm, darkTheme = darkTheme)
                                    Form.RegisterProfile -> RegisterProfileForm(vm)
                                }
                            }
                        }
                    }
                }
            }
        }
        HachimiIconButton(
            modifier = Modifier
                .padding(16.dp)
                .align(Alignment.TopStart)
                .testTag(TestTags.AUTH_BACK),
            onClick = { navigator.back() },
            touchMode = true
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.common_back_cd))
        }
    }

    if (!usesInlineCaptcha) {
        vm.activeCaptchaChallenge?.let { challenge ->
            PlatformCaptchaDialog(
                challenge = challenge,
                darkTheme = darkTheme,
                onVerifiedByPage = vm::onCaptchaVerifiedByPage,
                onCancel = vm::cancelCaptcha,
            )
        }
    }
}

private enum class Form {
    Login, Register, RegisterVerify, RegisterProfile
}

@Composable
private fun LoginForm(vm: AuthViewModel, darkTheme: Boolean, toRegister: () -> Unit) {
    FormContent(
        title = { Text(stringResource(Res.string.auth_welcome_home)) },
        subtitle = {}
    ) {
        Column(Modifier) {
            var emailFocused by remember { mutableStateOf(false) }
            TextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .contentType(ContentType.Username)
                    .onFocusChanged { emailFocused = it.isFocused },
                value = vm.email,
                onValueChange = { vm.email = it.singleLined() },
                placeholder = { Text(stringResource(Res.string.auth_email_placeholder)) },
                leadingIcon = { Icon(Icons.Outlined.Mail, null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
            )
            EmailDomainChips(
                email = vm.email,
                visible = emailFocused,
                onSelectDomain = { vm.email = it },
                modifier = Modifier.padding(top = 6.dp),
            )
            Spacer(Modifier.height(24.dp))
            var showPassword by remember { mutableStateOf(false) }
            TextField(
                modifier = Modifier.fillMaxWidth().contentType(ContentType.Password),
                value = vm.password,
                onValueChange = { vm.password = it.singleLined() },
                leadingIcon = { Icon(Icons.Outlined.Lock, null) },
                placeholder = { Text(stringResource(Res.string.auth_password_placeholder)) },
                trailingIcon = {
                    PasswordToggleButton(
                        showPassword,
                        onValueChange = { showPassword = it })
                },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = {
                    if (!vm.isOperating && vm.loginInlineCaptcha.isReady && vm.email.isNotBlank() && vm.password.isNotBlank()) {
                        vm.startLogin()
                    }
                })
            )
            Spacer(Modifier.height(8.dp))
            TextButton(
                modifier = Modifier.align(Alignment.End),
                onClick = { vm.forgetPassword() }
            ) {
                Text(stringResource(Res.string.auth_forget_password))
            }
            InlineCaptchaField(
                controller = vm.loginInlineCaptcha,
                darkTheme = darkTheme,
                modifier = Modifier.padding(top = 8.dp),
            )
            Spacer(Modifier.height(24.dp))
            Row(Modifier.fillMaxWidth()) {
                TextButton(modifier = Modifier.height(48.dp), onClick = toRegister) {
                    Text(stringResource(Res.string.auth_register))
                }

                Spacer(Modifier.weight(1f))

                AccentButton(
                    modifier = Modifier.size(width = 112.dp, height = 48.dp),
                    onClick = { vm.startLogin() },
                    enabled = vm.loginInlineCaptcha.isReady && vm.email.isNotBlank() && vm.password.isNotBlank(),
                    loading = vm.isOperating,
                ) {
                    Text(stringResource(Res.string.auth_login))
                }
            }
        }
    }
}

@Composable
private fun RegisterForm(vm: AuthViewModel, toLogin: () -> Unit) {
    FormContent(
        title = { Text(stringResource(Res.string.auth_become_god)) },
        subtitle = {}
    ) {
        Column(Modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            val autoFillManager = LocalAutofillManager.current
            var emailFocused by remember { mutableStateOf(false) }
            var emailTouched by remember { mutableStateOf(false) }
            val showEmailHelp = emailTouched && vm.regEmail.isNotBlank() && !validateEmailPattern(vm.regEmail)
            Column {
                TextField(
                    modifier = Modifier
                        .fillMaxWidth()
                        .contentType(ContentType.NewUsername)
                        .onFocusChanged { state ->
                            if (emailFocused && !state.isFocused && vm.regEmail.isNotBlank()) {
                                emailTouched = true
                            }
                            emailFocused = state.isFocused
                        },
                    value = vm.regEmail,
                    onValueChange = {
                        vm.regEmail = it.singleLined()
                        if (validateEmailPattern(vm.regEmail)) {
                            emailTouched = false
                        }
                    },
                    leadingIcon = { Icon(Icons.Outlined.Mail, null) },
                    placeholder = { Text(stringResource(Res.string.auth_email_placeholder)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    supportingText = if (showEmailHelp) {
                        { Text(stringResource(Res.string.auth_invalid_email)) }
                    } else {
                        null
                    }
                )
                EmailDomainChips(
                    email = vm.regEmail,
                    visible = emailFocused,
                    onSelectDomain = {
                        vm.regEmail = it
                        emailTouched = false
                    },
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            var showPassword by remember { mutableStateOf(false) }
            var passwordFocused by remember { mutableStateOf(false) }
            var passwordTouched by remember { mutableStateOf(false) }
            val showPasswordHelp = passwordTouched && vm.regPassword.isNotBlank() && !validatePasswordPattern(vm.regPassword)
            TextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .contentType(ContentType.NewPassword)
                    .onFocusChanged { state ->
                        if (passwordFocused && !state.isFocused && vm.regPassword.isNotBlank()) {
                            passwordTouched = true
                        }
                        passwordFocused = state.isFocused
                    },
                value = vm.regPassword,
                onValueChange = {
                    vm.regPassword = it.singleLined()
                    if (validatePasswordPattern(vm.regPassword)) {
                        passwordTouched = false
                    }
                },
                leadingIcon = { Icon(Icons.Outlined.Lock, null) },
                placeholder = { Text(stringResource(Res.string.auth_password_placeholder)) },
                trailingIcon = {
                    PasswordToggleButton(
                        showPassword,
                        onValueChange = { showPassword = it }
                    )
                },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Next
                ),
                supportingText = if (showPasswordHelp) {
                    { Text(stringResource(Res.string.auth_password_too_short)) }
                } else {
                    null
                }
            )
            var showRepeatPassword by remember { mutableStateOf(false) }
            var repeatPasswordFocused by remember { mutableStateOf(false) }
            var repeatPasswordTouched by remember { mutableStateOf(false) }
            val showRepeatPasswordHelp = vm.regPasswordRepeat.isNotBlank() &&
                    vm.regPasswordRepeat != vm.regPassword &&
                    (repeatPasswordTouched || vm.regPasswordRepeat.length >= vm.regPassword.length)
            val enabled by remember {
                derivedStateOf {
                    validateEmailPattern(vm.regEmail) &&
                            validatePasswordPattern(vm.regPassword) &&
                            vm.regPassword == vm.regPasswordRepeat
                }
            }
            TextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { state ->
                        if (repeatPasswordFocused && !state.isFocused && vm.regPasswordRepeat.isNotBlank()) {
                            repeatPasswordTouched = true
                        }
                        repeatPasswordFocused = state.isFocused
                    },
                value = vm.regPasswordRepeat,
                onValueChange = {
                    vm.regPasswordRepeat = it.singleLined()
                    if (vm.regPasswordRepeat == vm.regPassword) {
                        repeatPasswordTouched = false
                    }
                },
                leadingIcon = { Icon(Icons.Outlined.SettingsBackupRestore, null) },
                placeholder = { Text(stringResource(Res.string.auth_confirm_password_placeholder)) },
                trailingIcon = {
                    PasswordToggleButton(
                        showRepeatPassword,
                        onValueChange = { showRepeatPassword = it }
                    )
                },
                singleLine = true,
                visualTransformation = if (showRepeatPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = {
                    if (enabled && !vm.isOperating) {
                        autoFillManager?.commit()
                        vm.regNextStep()
                    }
                }),
                supportingText = if (showRepeatPasswordHelp) {
                    { Text(stringResource(Res.string.auth_passwords_not_match)) }
                } else {
                    null
                }
            )

            Row(Modifier.fillMaxWidth()) {
                TextButton(
                    modifier = Modifier.size(width = 112.dp, height = 48.dp),
                    onClick = toLogin
                ) {
                    Text(stringResource(Res.string.auth_login))
                }

                Spacer(Modifier.weight(1f))

                AccentButton(
                    modifier = Modifier.size(width = 112.dp, height = 48.dp),
                    onClick = {
                        autoFillManager?.commit()
                        vm.regNextStep()
                    },
                    enabled = enabled,
                    loading = vm.isOperating,
                ) {
                    Text(stringResource(Res.string.auth_next_step))
                }
            }
        }
    }
}

@Composable
private fun RegisterVerifyForm(vm: AuthViewModel, darkTheme: Boolean) {
    // Auto-submit once both the 6-digit email code and captcha are ready (in either order),
    // deduplicated by (code, verifiedKey) so a failed attempt never loops.
    var lastAutoSubmitted by remember { mutableStateOf<Pair<String, String?>?>(null) }
    val normalizedCode = vm.regCode.trim()
    val captchaVerifiedKey = vm.registerInlineCaptcha.verifiedKey
    LaunchedEffect(normalizedCode, vm.registerInlineCaptcha.isReady, captchaVerifiedKey, vm.isOperating) {
        if (vm.isOperating || !vm.registerInlineCaptcha.isReady) return@LaunchedEffect
        if (normalizedCode.length != 6 || !normalizedCode.all(Char::isDigit)) return@LaunchedEffect
        val attempt = normalizedCode to captchaVerifiedKey
        if (attempt == lastAutoSubmitted) return@LaunchedEffect
        lastAutoSubmitted = attempt
        vm.regNextStep()
    }

    FormContent(
        title = { Text(stringResource(Res.string.auth_almost_there)) },
        subtitle = { Text(stringResource(Res.string.auth_verification_sent_subtitle)) }
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                TextField(
                    modifier = Modifier.weight(1f),
                    value = vm.regCode,
                    onValueChange = { vm.regCode = extractVerificationCodeInput(it) },
                    leadingIcon = { Icon(Icons.Outlined.Security, null) },
                    placeholder = { Text(stringResource(Res.string.auth_code_placeholder)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = {
                        if (!vm.isOperating && vm.registerInlineCaptcha.isReady && vm.regCode.isNotBlank()) {
                            vm.regNextStep()
                        }
                    })
                )
            }
            Spacer(Modifier.height(8.dp))
            val sendCodeEnabled = vm.regCodeRemainSecs < 0
            TextButton(
                modifier = Modifier.align(Alignment.End),
                onClick = { vm.regSendEmailCode() },
                enabled = sendCodeEnabled && !vm.isOperating
            ) {
                Text(
                    if (sendCodeEnabled) stringResource(Res.string.auth_resend)
                    else stringResource(Res.string.auth_resend_with_seconds, vm.regCodeRemainSecs)
                )
            }
            InlineCaptchaField(
                controller = vm.registerInlineCaptcha,
                darkTheme = darkTheme,
                modifier = Modifier.padding(top = 8.dp),
            )
            Spacer(Modifier.height(24.dp))
            Row(Modifier.fillMaxWidth()) {
                TextButton(
                    modifier = Modifier.size(width = 112.dp, height = 48.dp),
                    onClick = { vm.regStep = 0 }
                ) {
                    Text(stringResource(Res.string.auth_previous))
                }

                Spacer(Modifier.weight(1f))

                AccentButton(
                    modifier = Modifier.size(width = 112.dp, height = 48.dp),
                    onClick = { vm.regNextStep() },
                    enabled = vm.regCode.isNotBlank() && vm.registerInlineCaptcha.isReady && !vm.isSendingEmailCode,
                    loading = vm.isOperating && !vm.isSendingEmailCode,
                ) {
                    Text(stringResource(Res.string.auth_next_step))
                }
            }
        }
    }
}

@Composable
private fun RegisterProfileForm(vm: AuthViewModel) {
    FormContent(
        title = { Text(stringResource(Res.string.auth_one_more_step)) },
        subtitle = { Text(stringResource(Res.string.auth_complete_profile_subtitle)) }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            TextField(
                modifier = Modifier.fillMaxWidth(),
                value = vm.name,
                onValueChange = { vm.name = it.singleLined() },
                placeholder = { Text(stringResource(Res.string.auth_nickname_placeholder)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next
                ),
            )
            TextField(
                modifier = Modifier.fillMaxWidth(),
                value = vm.intro,
                onValueChange = { vm.intro = it },
                placeholder = { Text(stringResource(Res.string.auth_intro_placeholder)) },
                maxLines = 4,
                minLines = 4,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next
                ),
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = vm.gender == 0, onClick = { vm.gender = 0 })
                Text(stringResource(Res.string.auth_gender_male))

                RadioButton(selected = vm.gender == 1, onClick = { vm.gender = 1 })
                Text(stringResource(Res.string.auth_gender_female))

                RadioButton(selected = vm.gender == 2, onClick = { vm.gender = 2 })
                Text(stringResource(Res.string.auth_gender_none))
            }

            AccentButton(
                modifier = Modifier.fillMaxWidth().height(48.dp),
                onClick = { vm.finishRegister() },
                enabled = vm.name.isNotBlank(),
                loading = vm.isOperating,
            ) {
                Text(stringResource(Res.string.auth_finish))
            }

            TextButton(
                modifier = Modifier.fillMaxWidth().height(48.dp),
                onClick = { vm.skipProfile() }
            ) {
                Text(stringResource(Res.string.auth_skip))
            }
        }
    }
}