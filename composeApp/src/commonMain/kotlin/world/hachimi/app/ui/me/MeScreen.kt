package world.hachimi.app.ui.me

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import coil3.request.crossfade
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.auth_login
import hachimiworld.composeapp.generated.resources.auth_register
import hachimiworld.composeapp.generated.resources.me_follow_stats
import hachimiworld.composeapp.generated.resources.me_guest_hint
import hachimiworld.composeapp.generated.resources.me_guest_title
import hachimiworld.composeapp.generated.resources.message_entry_cd
import hachimiworld.composeapp.generated.resources.message_entry_unread_cd
import hachimiworld.composeapp.generated.resources.nav_committee_center
import hachimiworld.composeapp.generated.resources.nav_contributor_center
import hachimiworld.composeapp.generated.resources.nav_creation_center
import hachimiworld.composeapp.generated.resources.nav_my_subscribe
import hachimiworld.composeapp.generated.resources.nav_recent_like
import hachimiworld.composeapp.generated.resources.nav_recent_play
import hachimiworld.composeapp.generated.resources.nav_settings
import hachimiworld.composeapp.generated.resources.player_create_playlist_title
import hachimiworld.composeapp.generated.resources.playlist_empty
import hachimiworld.composeapp.generated.resources.playlist_favorites_title
import hachimiworld.composeapp.generated.resources.playlist_my_playlists_title
import hachimiworld.composeapp.generated.resources.playlist_song_count
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import world.hachimi.app.api.CoilHeaders
import world.hachimi.app.api.module.PlaylistModule
import world.hachimi.app.model.AppEvent
import world.hachimi.app.model.AuthSource
import world.hachimi.app.model.GlobalStore
import world.hachimi.app.model.InitializeStatus
import world.hachimi.app.model.MeViewModel
import world.hachimi.app.model.MessageCenterStore
import world.hachimi.app.model.PlaylistViewModel
import world.hachimi.app.model.UserInfo
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.nav.Route
import world.hachimi.app.ui.TestTags
import world.hachimi.app.ui.component.SectionErrorPage
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.AccentButton
import world.hachimi.app.ui.design.components.HachimiIconButton
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.SubtleButton
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.placeholder
import world.hachimi.app.ui.notification.components.NotificationBell
import world.hachimi.app.ui.notification.components.formatBadgeCount
import world.hachimi.app.ui.player.components.CreatePlaylistDialog
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.ui.util.listHeadInsetsSpacerItem
import world.hachimi.app.ui.util.listTailSpacerItem
import kotlin.time.Instant

/**
 * The phone's Me tab: who's signed in, six tiles for the library and the centers, and then the
 * user's playlists themselves, as long as they are. Messages and settings sit at the top corner.
 * Everything the side navigation lists on wide screens is reached from here.
 *
 * @since 261110
 */
@Composable
fun MeScreen(
    vm: MeViewModel = koinViewModel(),
    playlists: PlaylistViewModel = koinViewModel(),
    global: GlobalStore = koinInject(),
    messages: MessageCenterStore = koinInject(),
) {
    val navigator = LocalNavigator.current
    val user = global.userInfo
    LaunchedEffect(user?.uid) {
        vm.refresh()
        if (user != null) playlists.mounted()
    }
    // Playlists change elsewhere while this page waits underneath
    LaunchedEffect(global) {
        global.events.events.collect {
            if (it is AppEvent.PlaylistDeleted || it is AppEvent.SongAddedToPlaylist) playlists.mounted()
        }
    }

    val stats = vm.profile?.let {
        stringResource(Res.string.me_follow_stats, it.followingCount.toString(), it.followerCount.toString())
    } ?: ""

    MeContent(
        user = user,
        stats = stats,
        unreadMessages = messages.totalUnread,
        playlistStatus = playlists.initializeStatus,
        playlists = playlists.playlists,
        favoritePlaylists = playlists.favoritePlaylists,
        onMessagesClick = { navigator.push(Route.Root.Messages) },
        onSettingsClick = { navigator.push(Route.Root.Settings) },
        onProfileClick = { navigator.push(Route.Root.UserSpace) },
        onLoginClick = {
            global.recordAuthEntry(AuthSource.MeGuest)
            navigator.push(Route.Auth())
        },
        onRegisterClick = {
            global.recordAuthEntry(AuthSource.MeGuest)
            navigator.push(Route.Auth(false))
        },
        onNavigatePrimary = navigator::switchPrimary,
        onRetryPlaylists = playlists::retry,
        onCreatePlaylist = playlists::createPlaylist,
        onOpenMyPlaylist = { navigator.push(Route.Root.MyPlaylist.Detail(it)) },
        onOpenFavoritePlaylist = { navigator.push(Route.Root.PublicPlaylist(it)) },
    )

    if (user != null && !playlists.showPlaylistDialog) {
        CreatePlaylistDialog(playlists)
    }
}

@Composable
internal fun MeContent(
    user: UserInfo?,
    stats: String,
    unreadMessages: Long?,
    playlistStatus: InitializeStatus,
    playlists: List<PlaylistModule.PlaylistItem>,
    favoritePlaylists: List<PlaylistModule.FavoritePlaylistItem>,
    onMessagesClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onProfileClick: () -> Unit,
    onLoginClick: () -> Unit,
    onRegisterClick: () -> Unit,
    onNavigatePrimary: (Route.Root) -> Unit,
    onRetryPlaylists: () -> Unit,
    onCreatePlaylist: () -> Unit,
    onOpenMyPlaylist: (Long) -> Unit,
    onOpenFavoritePlaylist: (Long) -> Unit,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(Modifier.widthIn(max = MeMaxWidth).fillMaxSize()) {
            listHeadInsetsSpacerItem()
            item(key = "actions") {
                Row(Modifier.fillMaxWidth().height(48.dp).padding(end = 4.dp), horizontalArrangement = Arrangement.End) {
                    if (user != null) {
                        val messagesCd = if (unreadMessages != null && unreadMessages > 0) {
                            stringResource(Res.string.message_entry_unread_cd, formatBadgeCount(unreadMessages))
                        } else {
                            stringResource(Res.string.message_entry_cd)
                        }
                        HachimiIconButton(
                            onClick = onMessagesClick,
                            modifier = Modifier.size(48.dp).semantics { contentDescription = messagesCd },
                            touchMode = true,
                        ) { NotificationBell(unreadCount = unreadMessages) }
                    }
                    HachimiIconButton(
                        onClick = onSettingsClick,
                        modifier = Modifier.size(48.dp).testTag(TestTags.NAV_SETTINGS),
                        touchMode = true,
                    ) { Icon(Icons.Outlined.Settings, stringResource(Res.string.nav_settings), Modifier.size(24.dp)) }
                }
            }
            item(key = "identity") {
                if (user != null) {
                    Identity(
                        name = user.name,
                        avatarUrl = user.avatarUrl,
                        // Shown once loaded; the line keeps its place meanwhile
                        stats = stats,
                        onClick = onProfileClick,
                    )
                } else {
                    Guest(
                        onLogin = onLoginClick,
                        onRegister = onRegisterClick,
                    )
                }
            }
            item(key = "tiles") {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(TileGap)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(TileGap)) {
                        Tile(
                            Icons.Default.History, stringResource(Res.string.nav_recent_play),
                            Modifier.weight(1f).testTag(TestTags.NAV_RECENT_PLAY),
                        ) { onNavigatePrimary(Route.Root.RecentPlay) }
                        Tile(
                            Icons.Default.FavoriteBorder, stringResource(Res.string.nav_recent_like),
                            Modifier.weight(1f).testTag(TestTags.NAV_RECENT_LIKE),
                        ) { onNavigatePrimary(Route.Root.RecentLike) }
                        Tile(
                            Icons.Outlined.PersonAdd, stringResource(Res.string.nav_my_subscribe),
                            Modifier.weight(1f).testTag(TestTags.NAV_MY_FOLLOWS),
                        ) { onNavigatePrimary(Route.Root.MySubscribe) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(TileGap)) {
                        Tile(
                            Icons.Outlined.Edit, stringResource(Res.string.nav_creation_center),
                            Modifier.weight(1f).testTag(TestTags.NAV_CREATION),
                        ) { onNavigatePrimary(Route.Root.CreationCenter.Default) }
                        Tile(
                            Icons.Outlined.Groups, stringResource(Res.string.nav_committee_center),
                            Modifier.weight(1f).testTag(TestTags.NAV_COMMITTEE),
                        ) { onNavigatePrimary(Route.Root.CommitteeCenter) }
                        Tile(
                            Icons.Outlined.Build, stringResource(Res.string.nav_contributor_center),
                            Modifier.weight(1f).testTag(TestTags.NAV_CONTRIBUTOR),
                        ) { onNavigatePrimary(Route.Root.ContributorCenter.Default) }
                    }
                }
            }

            // The playlists themselves, all of them: the page is theirs from here down
            if (user != null) {
                item(key = "my_title") {
                    SectionTitle(stringResource(Res.string.playlist_my_playlists_title)) {
                        HachimiIconButton(
                            onClick = onCreatePlaylist,
                            modifier = Modifier.testTag(TestTags.ME_CREATE_PLAYLIST),
                            touchMode = true,
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = stringResource(Res.string.player_create_playlist_title),
                                tint = HachimiTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                when {
                    playlistStatus == InitializeStatus.INIT ->
                        items(3, key = { "playlist_skeleton_$it" }) { PlaylistRowSkeleton(Modifier.animateItem()) }
                    playlistStatus == InitializeStatus.FAILED -> item(key = "playlist_failed") {
                        SectionErrorPage(
                            onRetry = onRetryPlaylists,
                            modifier = Modifier.animateItem().fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).height(120.dp),
                        )
                    }
                    playlists.isEmpty() -> item(key = "playlist_empty") {
                        Text(
                            stringResource(Res.string.playlist_empty),
                            Modifier.animateItem().padding(horizontal = 16.dp, vertical = 12.dp),
                            fontSize = 14.sp,
                            color = HachimiTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    else -> items(playlists, key = { "my_${it.id}" }) {
                        PlaylistRow(it.coverUrl, it.name, it.songsCount.toLong(), Modifier.animateItem()) {
                            onOpenMyPlaylist(it.id)
                        }
                    }
                }
                if (favoritePlaylists.isNotEmpty()) {
                    item(key = "favorite_title") { SectionTitle(stringResource(Res.string.playlist_favorites_title)) }
                    items(favoritePlaylists, key = { "favorite_${it.metadata.id}" }) {
                        PlaylistRow(it.metadata.coverUrl, it.metadata.name, it.metadata.songsCount, Modifier.animateItem()) {
                            onOpenFavoritePlaylist(it.metadata.id)
                        }
                    }
                }
            }
            listTailSpacerItem()
        }
    }
}

@Composable
private fun SectionTitle(
    text: String,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = if (trailing != null) 6.dp else 16.dp, top = 20.dp, bottom = 0.dp)
            .heightIn(min = 40.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            Modifier.weight(1f),
            fontSize = 17.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.SemiBold,
        )
        trailing?.invoke()
    }
}

/** A playlist, flat on the page: its cover, its name, how many songs. */
@Composable
private fun PlaylistRow(
    coverUrl: String?,
    name: String,
    songCount: Long,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = HachimiTheme.colorScheme
    Row(
        modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(PlaylistCoverSize).clip(RoundedCornerShape(10.dp)).background(colors.onSurface.copy(0.08f))) {
            AsyncImage(
                model = ImageRequest.Builder(LocalPlatformContext.current)
                    .httpHeaders(CoilHeaders)
                    .data(coverUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(name, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                stringResource(Res.string.playlist_song_count, songCount),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

/** Stands in for a [PlaylistRow] while the playlists load. */
@Composable
private fun PlaylistRowSkeleton(modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(PlaylistCoverSize).placeholder(true, RoundedCornerShape(10.dp)))
        Column(Modifier.padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.width(140.dp).height(12.dp).placeholder(true))
            Box(Modifier.width(48.dp).height(10.dp).placeholder(true))
        }
    }
}

/** The signed-in user, as the way into their own profile. */
@Composable
private fun Identity(name: String, avatarUrl: String?, stats: String, onClick: () -> Unit) {
    val colors = HachimiTheme.colorScheme
    // The press lights a rounded block hugging the avatar and name, set in from the edges, rather
    // than a full-width band that reaches into the space above the tiles
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 8.dp, bottom = 16.dp)
            .clip(RoundedCornerShape(20.dp))
            .testTag(TestTags.PROFILE_AVATAR)
            .clickable(onClick = onClick)
            .padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(AvatarSize).clip(CircleShape).background(colors.onSurface.copy(0.08f))) {
            AsyncImage(
                model = ImageRequest.Builder(LocalPlatformContext.current)
                    .httpHeaders(CoilHeaders)
                    .data(avatarUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        Column(Modifier.weight(1f).padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                name,
                fontSize = 22.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(stats, fontSize = 14.sp, lineHeight = 20.sp, color = colors.onSurfaceVariant, maxLines = 1)
        }
        Chevron()
    }
}

/** In place of [Identity] while nobody is signed in. */
@Composable
private fun Guest(onLogin: () -> Unit, onRegister: () -> Unit) {
    val colors = HachimiTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(AvatarSize).clip(CircleShape).background(colors.onSurface.copy(0.08f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Person, null, Modifier.size(32.dp), tint = colors.onSurfaceVariant)
            }
            Column(Modifier.weight(1f).padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(Res.string.me_guest_title),
                    fontSize = 22.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    stringResource(Res.string.me_guest_hint),
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        Row(Modifier.padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AccentButton(
                onClick = onLogin,
                modifier = Modifier.weight(1f).testTag(TestTags.ME_GUEST_LOGIN),
                shape = CircleShape,
            ) {
                Text(stringResource(Res.string.auth_login), fontWeight = FontWeight.Medium)
            }
            SubtleButton(onClick = onRegister, modifier = Modifier.weight(1f), shape = CircleShape) {
                Text(stringResource(Res.string.auth_register), fontWeight = FontWeight.Medium)
            }
        }
    }
}

/**
 * One way in, three to a row. Its icon is drawn twice: small in the brand color, and large and
 * faint in the far corner, running off the edge.
 */
@Composable
private fun Tile(icon: ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = HachimiTheme.colorScheme
    Box(
        modifier
            .height(80.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .clickable(onClick = onClick)
    ) {
        Icon(
            icon, null,
            Modifier.align(Alignment.BottomEnd).offset(x = 12.dp, y = 14.dp).size(60.dp),
            tint = colors.onSurface.copy(alpha = 0.045f),
        )
        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Icon(icon, null, Modifier.size(22.dp), tint = colors.primary)
            Text(label, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun Chevron() {
    Icon(
        Icons.Default.ChevronRight, null,
        Modifier.size(20.dp),
        tint = HachimiTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
    )
}

@Composable
private fun previewPlaylists(): List<PlaylistModule.PlaylistItem> {
    val now = remember { Instant.parse("2026-12-01T00:00:00Z") }
    return remember {
        listOf(
            PlaylistModule.PlaylistItem(
                id = 1L,
                name = "深夜电波",
                coverUrl = null,
                description = null,
                createTime = now,
                updateTime = now,
                isPublic = true,
                songsCount = 18,
            ),
            PlaylistModule.PlaylistItem(
                id = 2L,
                name = "基米精选",
                coverUrl = null,
                description = null,
                createTime = now,
                updateTime = now,
                isPublic = false,
                songsCount = 7,
            ),
        )
    }
}

@Composable
private fun previewFavoritePlaylists(): List<PlaylistModule.FavoritePlaylistItem> {
    val now = remember { Instant.parse("2026-12-01T00:00:00Z") }
    return remember {
        listOf(
            PlaylistModule.FavoritePlaylistItem(
                metadata = PlaylistModule.PlaylistMetadata(
                    id = 10L,
                    userId = 2L,
                    userName = "曼波研究员",
                    userAvatarUrl = null,
                    name = "周末循环歌单",
                    description = null,
                    coverUrl = null,
                    songsCount = 24,
                    createTime = now,
                    updateTime = now,
                ),
                orderIndex = 0,
                addTime = now,
            ),
        )
    }
}

@Preview(widthDp = 360, heightDp = 800, name = "Signed in · Playlists")
@Composable
private fun MeSignedInPreview() {
    PreviewTheme(darkTheme = false, background = true) {
        MeContent(
            user = UserInfo(1L, "基米观察员", null),
            stats = "12 关注 · 86 粉丝",
            unreadMessages = 3L,
            playlistStatus = InitializeStatus.LOADED,
            playlists = previewPlaylists(),
            favoritePlaylists = previewFavoritePlaylists(),
            onMessagesClick = {},
            onSettingsClick = {},
            onProfileClick = {},
            onLoginClick = {},
            onRegisterClick = {},
            onNavigatePrimary = {},
            onRetryPlaylists = {},
            onCreatePlaylist = {},
            onOpenMyPlaylist = {},
            onOpenFavoritePlaylist = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 800, name = "Signed in · Empty playlists")
@Composable
private fun MeEmptyPlaylistsPreview() {
    PreviewTheme(darkTheme = false, background = true) {
        MeContent(
            user = UserInfo(1L, "基米观察员", null),
            stats = "12 关注 · 86 粉丝",
            unreadMessages = null,
            playlistStatus = InitializeStatus.LOADED,
            playlists = emptyList(),
            favoritePlaylists = previewFavoritePlaylists(),
            onMessagesClick = {},
            onSettingsClick = {},
            onProfileClick = {},
            onLoginClick = {},
            onRegisterClick = {},
            onNavigatePrimary = {},
            onRetryPlaylists = {},
            onCreatePlaylist = {},
            onOpenMyPlaylist = {},
            onOpenFavoritePlaylist = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 800, name = "Signed in · Dark")
@Composable
private fun MeSignedInDarkPreview() {
    PreviewTheme(darkTheme = true, background = true) {
        MeContent(
            user = UserInfo(1L, "基米观察员", null),
            stats = "12 关注 · 86 粉丝",
            unreadMessages = 3L,
            playlistStatus = InitializeStatus.LOADED,
            playlists = previewPlaylists(),
            favoritePlaylists = emptyList(),
            onMessagesClick = {},
            onSettingsClick = {},
            onProfileClick = {},
            onLoginClick = {},
            onRegisterClick = {},
            onNavigatePrimary = {},
            onRetryPlaylists = {},
            onCreatePlaylist = {},
            onOpenMyPlaylist = {},
            onOpenFavoritePlaylist = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 800, name = "Guest")
@Composable
private fun MeGuestPreview() {
    PreviewTheme(darkTheme = false, background = true) {
        MeContent(
            user = null,
            stats = "",
            unreadMessages = null,
            playlistStatus = InitializeStatus.INIT,
            playlists = emptyList(),
            favoritePlaylists = emptyList(),
            onMessagesClick = {},
            onSettingsClick = {},
            onProfileClick = {},
            onLoginClick = {},
            onRegisterClick = {},
            onNavigatePrimary = {},
            onRetryPlaylists = {},
            onCreatePlaylist = {},
            onOpenMyPlaylist = {},
            onOpenFavoritePlaylist = {},
        )
    }
}

private val MeMaxWidth = 640.dp
private val AvatarSize = 68.dp
private val TileGap = 10.dp
private val PlaylistCoverSize = 52.dp
