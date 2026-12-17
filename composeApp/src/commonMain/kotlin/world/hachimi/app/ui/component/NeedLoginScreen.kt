package world.hachimi.app.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.auth_become_god
import hachimiworld.composeapp.generated.resources.auth_login
import hachimiworld.composeapp.generated.resources.need_login_message
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import world.hachimi.app.model.AuthSource
import world.hachimi.app.model.GlobalStore
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.nav.Route
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.AccentButton
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.SubtleButton
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.theme.PreviewTheme

@Composable
fun NeedLoginScreen(
    modifier: Modifier = Modifier.fillMaxSize(),
    global: GlobalStore = koinInject(),
) {
    val navigator = LocalNavigator.current
    NeedLoginContent(
        modifier = modifier,
        onLoginClick = {
            global.recordAuthEntry(AuthSource.NeedLogin)
            navigator.push(Route.Auth(initialLogin = true))
        },
        onRegisterClick = {
            global.recordAuthEntry(AuthSource.NeedLogin)
            navigator.push(Route.Auth(initialLogin = false))
        },
    )
}

/**
 * Stateless layout for [NeedLoginScreen], decoupled from Koin and [LocalNavigator] for previews.
 * @since 261217
 */
@Composable
internal fun NeedLoginContent(
    onLoginClick: () -> Unit,
    onRegisterClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxSize(),
) {
    val colors = HachimiTheme.colorScheme
    Box(modifier.padding(24.dp), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.widthIn(max = 320.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(colors.onSurface.copy(alpha = 0.07f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.Person,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = colors.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(Res.string.need_login_message),
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AccentButton(
                    onClick = onLoginClick,
                    shape = CircleShape,
                    modifier = Modifier.widthIn(min = 104.dp),
                ) {
                    Text(stringResource(Res.string.auth_login), fontWeight = FontWeight.Medium)
                }
                SubtleButton(
                    onClick = onRegisterClick,
                    shape = CircleShape,
                    modifier = Modifier.widthIn(min = 104.dp),
                ) {
                    Text(stringResource(Res.string.auth_become_god), fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Preview(widthDp = 360, heightDp = 420, name = "NeedLogin · Light")
@Composable
private fun NeedLoginLightPreview() {
    PreviewTheme(darkTheme = false, background = true) {
        NeedLoginContent(onLoginClick = {}, onRegisterClick = {})
    }
}

@Preview(widthDp = 360, heightDp = 420, name = "NeedLogin · Dark")
@Composable
private fun NeedLoginDarkPreview() {
    PreviewTheme(darkTheme = true, background = true) {
        NeedLoginContent(onLoginClick = {}, onRegisterClick = {})
    }
}
