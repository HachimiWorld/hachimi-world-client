package world.hachimi.app.ui.search.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.common_avatar_cd
import org.jetbrains.compose.resources.stringResource
import world.hachimi.app.ui.design.components.AvatarSize
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.UserAvatar
import world.hachimi.app.ui.theme.PreviewTheme

@Composable
fun SearchUserItem(
    name: String,
    avatarUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCreator: Boolean = false,
    isBanned: Boolean = false,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            Modifier.clickable(onClick = onClick).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            UserAvatar(
                avatarUrl = avatarUrl,
                size = AvatarSize.SearchCard,
                isCreator = isCreator,
                isBanned = isBanned,
                contentDescription = stringResource(Res.string.common_avatar_cd),
            )
            Text(name, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Preview
@Composable
private fun PreviewLight() {
    PreviewTheme(darkTheme = false, background = true) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SearchUserItem(name = "创作者神人", avatarUrl = null, isCreator = true, onClick = {})
            SearchUserItem(name = "普通用户", avatarUrl = null, isCreator = false, onClick = {})
        }
    }
}

@Preview
@Composable
private fun PreviewDark() {
    PreviewTheme(darkTheme = true, background = true) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SearchUserItem(name = "创作者神人", avatarUrl = null, isCreator = true, onClick = {})
            SearchUserItem(name = "普通用户", avatarUrl = null, isCreator = false, onClick = {})
        }
    }
}
