package world.hachimi.app.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.auth_back
import hachimiworld.composeapp.generated.resources.auth_email_placeholder
import hachimiworld.composeapp.generated.resources.auth_forget_subtitle
import hachimiworld.composeapp.generated.resources.auth_forget_title
import hachimiworld.composeapp.generated.resources.auth_invalid_email
import hachimiworld.composeapp.generated.resources.auth_new_password_placeholder
import hachimiworld.composeapp.generated.resources.auth_password_too_short
import hachimiworld.composeapp.generated.resources.auth_resend_seconds
import hachimiworld.composeapp.generated.resources.auth_reset_success_text
import hachimiworld.composeapp.generated.resources.auth_reset_success_title
import hachimiworld.composeapp.generated.resources.auth_send
import hachimiworld.composeapp.generated.resources.auth_verify_code_placeholder
import hachimiworld.composeapp.generated.resources.common_back_cd
import hachimiworld.composeapp.generated.resources.common_ok
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import world.hachimi.app.model.ForgetPasswordViewModel
import world.hachimi.app.nav.HandleNavigationRequests
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.ui.auth.components.FormCard
import world.hachimi.app.ui.auth.components.FormContent
import world.hachimi.app.ui.auth.components.InlineCaptchaField
import world.hachimi.app.ui.auth.components.PasswordToggleButton
import world.hachimi.app.ui.auth.components.PlatformCaptchaModal
import world.hachimi.app.ui.auth.components.PrewarmCaptchaEffect
import world.hachimi.app.ui.auth.components.usesInlineCaptcha
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.AccentButton
import world.hachimi.app.ui.design.components.AlertDialog
import world.hachimi.app.ui.design.components.CircularProgressIndicator
import world.hachimi.app.ui.design.components.HachimiIconButton
import world.hachimi.app.ui.design.components.Icon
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
fun ForgetPasswordScreen(vm: ForgetPasswordViewModel = koinViewModel()) {
    DisposableEffect(vm) {
        vm.mounted()
        onDispose { vm.dispose() }
    }
    val navigator = LocalNavigator.current

    HandleNavigationRequests(vm.navigationRequests, navigator)
    PrewarmCaptchaEffect()

    val darkTheme = LocalDarkMode.current

    Box(Modifier.fillMaxSize()) {
        ForgetPasswordContent(
            email = vm.email,
            onEmailChange = { vm.email = it.singleLined() },
            password = vm.password,
            onPasswordChange = { vm.password = it.singleLined() },
            verifyCode = vm.verifyCode,
            onVerifyCodeChange = vm::updateVerifyCode,
            codeRemainSecs = vm.codeRemainSecs,
            operating = vm.operating,
            onBack = { navigator.back() },
            onSendCode = { vm.sendVerifyCode() },
            onSubmit = { vm.submit() },
            captchaReady = vm.inlineCaptcha.isReady,
            inlineCaptchaSlot = {
                InlineCaptchaField(
                    controller = vm.inlineCaptcha,
                    darkTheme = darkTheme,
                )
            },
        )

        if (vm.showSuccessDialog) {
            AlertDialog(
                onDismissRequest = { vm.closeDialog() },
                confirmButton = {
                    TextButton(onClick = { vm.closeDialog() }) {
                        Text(stringResource(Res.string.common_ok))
                    }
                },
                title = { Text(stringResource(Res.string.auth_reset_success_title)) },
                text = { Text(stringResource(Res.string.auth_reset_success_text)) },
            )
        }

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

@Composable
internal fun ForgetPasswordContent(
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    verifyCode: String,
    onVerifyCodeChange: (String) -> Unit,
    codeRemainSecs: Int,
    operating: Boolean,
    onBack: () -> Unit,
    onSendCode: () -> Unit,
    onSubmit: () -> Unit,
    captchaReady: Boolean = true,
    inlineCaptchaSlot: @Composable () -> Unit = {},
) {
    val passwordFocusRequester = remember { FocusRequester() }
    val codeFocusRequester = remember { FocusRequester() }
    val currentEmail by rememberUpdatedState(email)
    val currentPassword by rememberUpdatedState(password)

    var emailFocused by remember { mutableStateOf(false) }
    var emailHadFocus by remember { mutableStateOf(false) }
    var emailValidationArmed by remember { mutableStateOf(false) }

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
        if (emailOk && passwordOk && verifyCode.isNotBlank() && !operating) {
            onSubmit()
        }
    }

    Box(Modifier.fillMaxSize().multiplatformSafeDrawingPadding()) {
        HachimiIconButton(
            modifier = Modifier.padding(16.dp).align(Alignment.TopStart),
            onClick = onBack,
            touchMode = true,
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.common_back_cd))
        }

        FormCard(
            Modifier
                .padding(horizontal = 24.dp, vertical = 24.dp)
                .widthIn(max = 512.dp)
                .fillMaxWidth()
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
        ) {
            FormContent(
                title = { Text(stringResource(Res.string.auth_forget_title)) },
                subtitle = { Text(stringResource(Res.string.auth_forget_subtitle)) },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column {
                        TextField(
                            modifier = Modifier
                                .fillMaxWidth()
                                .contentType(ContentType.EmailAddress + ContentType.Username)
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
                            visible = emailFocused || email.contains('@'),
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
                                    passwordHadFocus = true
                                } else if (passwordHadFocus && currentPassword.isNotBlank()) {
                                    passwordValidationArmed = true
                                }
                            },
                        value = password,
                        onValueChange = { next ->
                            onPasswordChange(next)
                            passwordValidationArmed = false
                        },
                        leadingIcon = { Icon(Icons.Outlined.Lock, null) },
                        placeholder = { Text(stringResource(Res.string.auth_new_password_placeholder)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next,
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { codeFocusRequester.requestFocus() },
                        ),
                        trailingIcon = {
                            PasswordToggleButton(
                                showPassword,
                                onValueChange = { showPassword = it },
                            )
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        supportingText = if (showPasswordError) {
                            {
                                Text(
                                    text = stringResource(Res.string.auth_password_too_short),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        } else null,
                    )

                    Column {
                        val sendCodeEnabled = codeRemainSecs < 0
                        val canClickSubmit = email.trim().isNotEmpty() &&
                            password.isNotBlank() &&
                            verifyCode.isNotBlank() &&
                            !operating &&
                            captchaReady
                        TextField(
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(codeFocusRequester)
                                .contentType(ContentType.SmsOtpCode),
                            value = verifyCode,
                            onValueChange = onVerifyCodeChange,
                            leadingIcon = { Icon(Icons.Outlined.Security, null) },
                            placeholder = { Text(stringResource(Res.string.auth_verify_code_placeholder)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (canClickSubmit) {
                                        trySubmit()
                                    }
                                }
                            ),
                        )
                        TextButton(
                            modifier = Modifier.align(Alignment.End).padding(top = 8.dp),
                            onClick = onSendCode,
                            enabled = sendCodeEnabled && !operating && email.trim().isNotEmpty(),
                        ) {
                            Text(
                                if (sendCodeEnabled) stringResource(Res.string.auth_send)
                                else stringResource(Res.string.auth_resend_seconds, codeRemainSecs)
                            )
                        }
                    }

                    inlineCaptchaSlot()
                    Spacer(Modifier.height(4.dp))
                    val canSubmit = email.trim().isNotEmpty() &&
                        password.isNotBlank() &&
                        verifyCode.isNotBlank() &&
                        !operating &&
                        captchaReady
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            modifier = Modifier.size(width = 112.dp, height = 48.dp),
                            onClick = onBack,
                        ) {
                            Text(stringResource(Res.string.auth_back))
                        }

                        Spacer(Modifier.weight(1f))

                        AccentButton(
                            modifier = Modifier.size(width = 112.dp, height = 48.dp),
                            onClick = ::trySubmit,
                            enabled = canSubmit,
                        ) {
                            if (operating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = HachimiTheme.colorScheme.onSurfaceReverse,
                                )
                            } else {
                                Text(stringResource(Res.string.common_ok))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(widthDp = 420, heightDp = 760, name = "ForgetPassword · Light")
@Composable
private fun ForgetPasswordLightPreview() {
    PreviewTheme(darkTheme = false, background = true) {
        ForgetPasswordContent(
            email = "god@qq.com",
            onEmailChange = {},
            password = "",
            onPasswordChange = {},
            verifyCode = "",
            onVerifyCodeChange = {},
            codeRemainSecs = -1,
            operating = false,
            onBack = {},
            onSendCode = {},
            onSubmit = {},
        )
    }
}

@Preview(widthDp = 420, heightDp = 760, name = "ForgetPassword · Dark")
@Composable
private fun ForgetPasswordDarkPreview() {
    PreviewTheme(darkTheme = true, background = true) {
        ForgetPasswordContent(
            email = "god@qq.com",
            onEmailChange = {},
            password = "newpassword123",
            onPasswordChange = {},
            verifyCode = "482910",
            onVerifyCodeChange = {},
            codeRemainSecs = 42,
            operating = false,
            onBack = {},
            onSendCode = {},
            onSubmit = {},
        )
    }
}
