package world.hachimi.app.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.theme.PreviewTheme

internal val COMMON_EMAIL_DOMAINS = listOf(
    "qq.com",
    "163.com",
    "gmail.com",
    "outlook.com",
    "icloud.com",
    "126.com",
)

private val SIX_DIGIT_CODE_REGEX = Regex("(?<!\\d)(\\d{6})(?!\\d)")

/**
 * Suggests `@domain` completions for an email input based on the local/domain prefix typed so far.
 * Returns an empty list when the input is blank, starts with `@`, or already matches a full domain.
 *
 * @since 261217
 */
internal fun suggestEmailDomains(
    input: String,
    domains: List<String> = COMMON_EMAIL_DOMAINS,
): List<String> {
    val trimmed = input.trim()
    if (trimmed.isEmpty() || trimmed.startsWith("@")) return emptyList()

    val atIndex = trimmed.indexOf('@')
    if (atIndex < 0) {
        return domains.map { "@$it" }
    }

    val localPart = trimmed.substring(0, atIndex)
    val typedDomain = trimmed.substring(atIndex + 1).lowercase()
    if (localPart.isEmpty()) return emptyList()
    if (domains.any { it.equals(typedDomain, ignoreCase = true) }) {
        return emptyList()
    }
    return domains
        .filter { it.startsWith(typedDomain, ignoreCase = true) }
        .map { "@$it" }
}

/**
 * Applies a `@domain` chip selection onto the current `input`, replacing any partial `@...` suffix.
 *
 * @since 261217
 */
internal fun applyEmailDomainSuggestion(input: String, domainSuffix: String): String {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return ""
    val normalizedSuffix = if (domainSuffix.startsWith("@")) domainSuffix else "@$domainSuffix"
    val localPart = trimmed.substringBefore('@')
    return if (localPart.isEmpty()) trimmed else "$localPart$normalizedSuffix"
}

/**
 * Sanitizes OTP input or pasted email/notification text down to at most 6 ASCII digits.
 * If the user pastes an entire sentence such as `"482910 是你的基米天堂验证码，5 分钟内有效"`, extracts
 * the standalone 6-digit code directly.
 *
 * @since 261217
 */
internal fun extractVerificationCodeInput(raw: String): String {
    val hasNonDigitLetters = raw.any { !it.isDigit() && !it.isWhitespace() && it != '-' }
    if (hasNonDigitLetters) {
        val match = SIX_DIGIT_CODE_REGEX.find(raw)
        if (match != null) {
            return match.groupValues[1]
        }
    }
    return raw.filter { it in '0'..'9' }.take(6)
}

/**
 * Subtle horizontal domain-completion chips shown beneath an email input while typing.
 *
 * @since 261217
 */
@Composable
internal fun EmailDomainChips(
    email: String,
    visible: Boolean,
    onSelectDomain: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val suggestions = remember(email) { suggestEmailDomains(email) }
    AnimatedVisibility(
        visible = visible && suggestions.isNotEmpty(),
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier.fillMaxWidth(),
    ) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
        ) {
            items(suggestions, key = { it }) { suffix ->
                Surface(
                    shape = CircleShape,
                    color = HachimiTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                    contentColor = HachimiTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(CircleShape)
                        .focusProperties { canFocus = false }
                        .clickable(role = Role.Button) {
                            onSelectDomain(applyEmailDomainSuggestion(email, suffix))
                        },
                ) {
                    Text(
                        text = suffix,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}

@Preview(widthDp = 380, name = "EmailDomainChips · Light")
@Composable
private fun EmailDomainChipsLightPreview() {
    PreviewTheme(darkTheme = false, background = true) {
        EmailDomainChips(
            email = "hachimi",
            visible = true,
            onSelectDomain = {},
            modifier = Modifier.padding(12.dp),
        )
    }
}

@Preview(widthDp = 380, name = "EmailDomainChips · Dark")
@Composable
private fun EmailDomainChipsDarkPreview() {
    PreviewTheme(darkTheme = true, background = true) {
        EmailDomainChips(
            email = "mambo@1",
            visible = true,
            onSelectDomain = {},
            modifier = Modifier.padding(12.dp),
        )
    }
}
