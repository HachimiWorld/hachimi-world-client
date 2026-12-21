package world.hachimi.app.ui.auth

import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.auth_back
import hachimiworld.composeapp.generated.resources.auth_confirm_password_placeholder
import hachimiworld.composeapp.generated.resources.auth_email_placeholder
import hachimiworld.composeapp.generated.resources.auth_forget_subtitle
import hachimiworld.composeapp.generated.resources.auth_forget_title
import hachimiworld.composeapp.generated.resources.auth_new_password_placeholder
import hachimiworld.composeapp.generated.resources.auth_password_too_short
import hachimiworld.composeapp.generated.resources.auth_passwords_not_match
import hachimiworld.composeapp.generated.resources.auth_resend_seconds
import hachimiworld.composeapp.generated.resources.auth_reset_success_text
import hachimiworld.composeapp.generated.resources.auth_reset_success_title
import hachimiworld.composeapp.generated.resources.auth_send
import hachimiworld.composeapp.generated.resources.auth_verify_code_placeholder
import hachimiworld.composeapp.generated.resources.common_back_cd
import hachimiworld.composeapp.generated.resources.common_ok
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import world.hachimi.app.model.ForgetPasswordViewModel
import world.hachimi.app.nav.HandleNavigationRequests
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.ui.auth.components.FormCard
import world.hachimi.app.ui.auth.components.FormContent
import world.hachimi.app.ui.auth.components.InlineCaptchaField
import world.hachimi.app.ui.auth.components.PasswordToggleButton
import world.hachimi.app.ui.auth.components.PlatformCaptchaDialog
import world.hachimi.app.ui.auth.components.PrewarmCaptchaEffect
import world.hachimi.app.ui.auth.components.usesInlineCaptcha
import world.hachimi.app.ui.design.components.AccentButton
import world.hachimi.app.ui.design.components.AlertDialog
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

    BoxWithConstraints(Modifier.fillMaxSize().multiplatformSafeDrawingPadding()) {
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
                FormCard(
                    Modifier
                        .padding(horizontal = 24.dp, vertical = 64.dp)
                        .widthIn(max = 512.dp)
                        .fillMaxWidth()
                ) {
            FormContent(
                title = { Text(stringResource(Res.string.auth_forget_title)) },
                subtitle = { Text(stringResource(Res.string.auth_forget_subtitle)) },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    var emailFocused by remember { mutableStateOf(false) }
                    Column {
                        TextField(
                            modifier = Modifier
                                .fillMaxWidth()
                                .contentType(ContentType.Username)
                                .onFocusChanged { emailFocused = it.isFocused },
                            value = vm.email,
                            onValueChange = { vm.email = it.singleLined() },
                            leadingIcon = { Icon(Icons.Outlined.Mail, null) },
                            placeholder = { Text(stringResource(Res.string.auth_email_placeholder)) },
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
                    }

                    var showPassword by remember { mutableStateOf(false) }
                    var passwordFocused by remember { mutableStateOf(false) }
                    var passwordTouched by remember { mutableStateOf(false) }
                    val showTooShortHelp = passwordTouched && vm.password.isNotBlank() && !validatePasswordPattern(vm.password)
                    TextField(
                        modifier = Modifier
                            .fillMaxWidth()
                            .contentType(ContentType.NewPassword)
                            .onFocusChanged { state ->
                                if (passwordFocused && !state.isFocused && vm.password.isNotBlank()) {
                                    passwordTouched = true
                                }
                                passwordFocused = state.isFocused
                            },
                        value = vm.password,
                        onValueChange = {
                            vm.password = it.singleLined()
                            if (validatePasswordPattern(vm.password)) {
                                passwordTouched = false
                            }
                        },
                        leadingIcon = { Icon(Icons.Outlined.Lock, null) },
                        placeholder = { Text(stringResource(Res.string.auth_new_password_placeholder)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next
                        ),
                        trailingIcon = {
                            PasswordToggleButton(
                                showPassword,
                                onValueChange = { showPassword = it }
                            )
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        supportingText = if (showTooShortHelp) {
                            { Text(stringResource(Res.string.auth_password_too_short)) }
                        } else {
                            null
                        }
                    )

                    var showRepeatPassword by remember { mutableStateOf(false) }
                    var repeatPasswordFocused by remember { mutableStateOf(false) }
                    var repeatPasswordTouched by remember { mutableStateOf(false) }
                    val showRepeatNotMatchHelp = vm.passwordRepeat.isNotBlank() &&
                            vm.password != vm.passwordRepeat &&
                            (repeatPasswordTouched || vm.passwordRepeat.length >= vm.password.length)

                    TextField(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { state ->
                                if (repeatPasswordFocused && !state.isFocused && vm.passwordRepeat.isNotBlank()) {
                                    repeatPasswordTouched = true
                                }
                                repeatPasswordFocused = state.isFocused
                            },
                        value = vm.passwordRepeat,
                        onValueChange = {
                            vm.passwordRepeat = it.singleLined()
                            if (vm.password == vm.passwordRepeat) {
                                repeatPasswordTouched = false
                            }
                        },
                        leadingIcon = { Icon(Icons.Outlined.SettingsBackupRestore, null) },
                        placeholder = { Text(stringResource(Res.string.auth_confirm_password_placeholder)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next
                        ),
                        trailingIcon = {
                            PasswordToggleButton(
                                showRepeatPassword,
                                onValueChange = { showRepeatPassword = it }
                            )
                        },
                        visualTransformation = if (showRepeatPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        supportingText = if (showRepeatNotMatchHelp) {
                            { Text(stringResource(Res.string.auth_passwords_not_match)) }
                        } else {
                            null
                        }
                    )

                    val enabled by remember {
                        derivedStateOf {
                            validateEmailPattern(vm.email) &&
                                    validatePasswordPattern(vm.password) &&
                                    vm.password == vm.passwordRepeat &&
                                    vm.verifyCode.isNotBlank()
                        }
                    }

                    Column {
                        val sendCodeEnabled by remember {
                            derivedStateOf { vm.codeRemainSecs < 0 }
                        }
                        TextField(
                            modifier = Modifier.fillMaxWidth(),
                            value = vm.verifyCode,
                            onValueChange = { vm.verifyCode = extractVerificationCodeInput(it) },
                            leadingIcon = { Icon(Icons.Outlined.Security, null) },
                            placeholder = { Text(stringResource(Res.string.auth_verify_code_placeholder)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = {
                                if (enabled && !vm.operating && vm.inlineCaptcha.isReady) {
                                    vm.submit()
                                }
                            })
                        )
                        TextButton(
                            modifier = Modifier.align(Alignment.End).padding(top = 8.dp),
                            onClick = { vm.sendVerifyCode() },
                            enabled = sendCodeEnabled && !vm.operating && validateEmailPattern(vm.email)
                        ) {
                            Text(
                                if (sendCodeEnabled) stringResource(Res.string.auth_send)
                                else stringResource(
                                    Res.string.auth_resend_seconds,
                                    vm.codeRemainSecs
                                )
                            )
                        }
                    }
                    InlineCaptchaField(
                        controller = vm.inlineCaptcha,
                        darkTheme = darkTheme,
                    )
                    Row(Modifier.fillMaxWidth()) {
                        TextButton(
                            modifier = Modifier.size(width = 112.dp, height = 48.dp),
                            onClick = { navigator.back() }
                        ) {
                            Text(stringResource(Res.string.auth_back))
                        }

                        Spacer(Modifier.weight(1f))

                        AccentButton(
                            modifier = Modifier.size(width = 112.dp, height = 48.dp),
                            onClick = { vm.submit() },
                            enabled = enabled && vm.inlineCaptcha.isReady && !vm.sendingCode,
                            loading = vm.operating && !vm.sendingCode,
                        ) {
                            Text(stringResource(Res.string.common_ok))
                        }
                    }
                }

                if (vm.showSuccessDialog) AlertDialog(
                    onDismissRequest = { vm.closeDialog() },
                    confirmButton = {
                        TextButton(onClick = { vm.closeDialog() }) {
                            Text(stringResource(Res.string.common_ok))
                        }
                    },
                    title = { Text(stringResource(Res.string.auth_reset_success_title)) },
                    text = { Text(stringResource(Res.string.auth_reset_success_text)) }
                )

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
        }
            }
        }
        HachimiIconButton(
            modifier = Modifier.padding(16.dp).align(Alignment.TopStart),
            onClick = { navigator.back() },
            touchMode = true
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.common_back_cd))
        }
    }
}

@Composable
@Preview
private fun Preview() {
    PreviewTheme(background = true) {
        ForgetPasswordScreen()
    }
}