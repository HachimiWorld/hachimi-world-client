package world.hachimi.app.model

import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.auth_err_2fa_required
import hachimiworld.composeapp.generated.resources.auth_err_captcha_failed
import hachimiworld.composeapp.generated.resources.auth_err_disposable_email
import hachimiworld.composeapp.generated.resources.auth_err_email_existed
import hachimiworld.composeapp.generated.resources.auth_err_invalid_captcha
import hachimiworld.composeapp.generated.resources.auth_err_invalid_password
import hachimiworld.composeapp.generated.resources.auth_err_invalid_user
import hachimiworld.composeapp.generated.resources.auth_err_invalid_verify_code
import hachimiworld.composeapp.generated.resources.auth_err_password_not_match
import hachimiworld.composeapp.generated.resources.auth_err_too_many_requests
import hachimiworld.composeapp.generated.resources.auth_invalid_email
import org.jetbrains.compose.resources.StringResource

/**
 * Localized message for an error code returned by auth endpoints, or `null` to fall back
 * to the server's message for unknown future codes.
 *
 * @since 261217
 */
internal fun authErrorMessage(code: String): StringResource? = when (code) {
    "invalid_captcha" -> Res.string.auth_err_invalid_captcha
    "captcha_failed" -> Res.string.auth_err_captcha_failed
    "invalid_verify_code", "invalid_code" -> Res.string.auth_err_invalid_verify_code
    "disposable_email" -> Res.string.auth_err_disposable_email
    "email_existed" -> Res.string.auth_err_email_existed
    "invalid_email" -> Res.string.auth_invalid_email
    "invalid_password" -> Res.string.auth_err_invalid_password
    "password_not_match" -> Res.string.auth_err_password_not_match
    "invalid_user" -> Res.string.auth_err_invalid_user
    "too_many_requests" -> Res.string.auth_err_too_many_requests
    "2fa_required" -> Res.string.auth_err_2fa_required
    else -> null
}
