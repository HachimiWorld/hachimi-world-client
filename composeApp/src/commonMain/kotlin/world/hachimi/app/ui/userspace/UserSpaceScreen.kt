package world.hachimi.app.ui.userspace

import world.hachimi.app.ui.util.loadStateTransition
import androidx.compose.animation.AnimatedContent
import world.hachimi.app.model.MomentComposer
import androidx.compose.runtime.saveable.rememberSaveable
import world.hachimi.app.ui.userspace.component.PublicPlaylistCardSkeleton
import world.hachimi.app.ui.home.components.SongCardSkeleton
import world.hachimi.app.ui.component.SectionErrorPage
import world.hachimi.app.ui.component.ErrorPage
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.auth_logout
import hachimiworld.composeapp.generated.resources.common_play_cd
import hachimiworld.composeapp.generated.resources.follow_cancel
import hachimiworld.composeapp.generated.resources.follow_unfollow_confirm
import hachimiworld.composeapp.generated.resources.follow_unfollow_confirm_subtitle
import hachimiworld.composeapp.generated.resources.follow_unfollow_confirm_title
import hachimiworld.composeapp.generated.resources.player_play_all
import hachimiworld.composeapp.generated.resources.user_edit_profile
import hachimiworld.composeapp.generated.resources.user_space_empty
import hachimiworld.composeapp.generated.resources.moment_create_button
import hachimiworld.composeapp.generated.resources.user_space_tab_activity
import hachimiworld.composeapp.generated.resources.user_space_tab_playlists
import hachimiworld.composeapp.generated.resources.user_space_tab_songs
import hachimiworld.composeapp.generated.resources.user_space_user_avatar_cd
import hachimiworld.composeapp.generated.resources.user_space_uid_prefix
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import world.hachimi.app.api.module.UserModule
import world.hachimi.app.api.module.ReportModule
import world.hachimi.app.model.GlobalStore
import world.hachimi.app.model.PlaySource
import world.hachimi.app.model.ReportStore
import world.hachimi.app.ui.report.ReportMenuButton
import world.hachimi.app.model.UserSpaceViewModel
import world.hachimi.app.model.fromPublicDetail
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.nav.Navigator
import world.hachimi.app.nav.Route
import world.hachimi.app.ui.LocalWindowSize
import world.hachimi.app.ui.component.Pagination
import world.hachimi.app.ui.component.ScreenScaffold
import world.hachimi.app.ui.component.TitleStyle
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.AvatarSize
import world.hachimi.app.ui.design.components.Button
import world.hachimi.app.ui.design.components.HachimiIconButton
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.PlaceholderDefaults
import world.hachimi.app.ui.design.components.TabBar
import world.hachimi.app.ui.moment.LoadMoreMomentsEffect
import world.hachimi.app.ui.moment.MomentActions
import world.hachimi.app.ui.moment.momentItems
import world.hachimi.app.ui.moment.rememberMomentActions
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.TextButton
import world.hachimi.app.ui.design.components.UserAvatar
import world.hachimi.app.ui.design.components.placeholder
import world.hachimi.app.ui.design.components.placeholderValue
import world.hachimi.app.ui.follow.components.UnfollowDialog
import world.hachimi.app.ui.home.components.SongCard
import world.hachimi.app.ui.userspace.component.Connections
import world.hachimi.app.ui.userspace.component.GenderIcon
import world.hachimi.app.ui.userspace.component.PublicPlaylistCard
import world.hachimi.app.ui.userspace.component.StatsRow
import world.hachimi.app.ui.util.AdaptiveListSpacing
import world.hachimi.app.ui.util.AdaptiveScreenMargin
import world.hachimi.app.ui.util.WindowSize
import world.hachimi.app.ui.util.calculateGridColumns
import world.hachimi.app.ui.util.contentPaddingForMaxWidth
import world.hachimi.app.ui.util.listTailSpacerItem

@Composable
fun UserSpaceScreen(
    uid: Long?,
    showToolbar: Boolean = true,
    vm: UserSpaceViewModel = koinViewModel(),
    global: GlobalStore = koinInject(),
    reports: ReportStore = koinInject(),
    composer: MomentComposer = koinInject(),
) {
    DisposableEffect(vm, uid) {
        vm.mounted(uid)
        onDispose {
            vm.dispose()
        }
    }

    val navigator = LocalNavigator.current

    val content: @Composable () -> Unit = {
        BoxWithConstraints {
            val constraintsMaxWidth = maxWidth
            // Saveable, so going back to this page finds the tab it was left on
            var selectedTab by rememberSaveable { mutableIntStateOf(0) }
            val gridState = rememberLazyGridState()
            val momentActions = rememberMomentActions()
            LaunchedEffect(selectedTab, vm.moments) {
                if (selectedTab == MOMENTS_TAB) vm.moments.ensureLoaded()
            }
            LoadMoreMomentsEffect(gridState, vm.moments, enabled = selectedTab == MOMENTS_TAB)

            val screenMargin = AdaptiveScreenMargin
            // Without the profile there is no page to show, only the way to load it again
            AnimatedContent(vm.profileFailed, transitionSpec = { loadStateTransition() }) { failed ->
            if (failed) ErrorPage(onRetry = { vm.retry() }) else LazyVerticalGrid(
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            columns = calculateGridColumns(constraintsMaxWidth),
            contentPadding = contentPaddingForMaxWidth(
                PaddingValues(AdaptiveScreenMargin),
                constraintsMaxWidth
            ),
            horizontalArrangement = Arrangement.spacedBy(AdaptiveListSpacing),
        ) {
            item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                Header(vm, Modifier.fillMaxWidth().statusBarsPadding())
            }

            item(key = "tabs", span = { GridItemSpan(maxLineSpan) }) {
                TabBar(
                    tabs = listOf(
                        stringResource(Res.string.user_space_tab_songs),
                        stringResource(Res.string.user_space_tab_playlists),
                        stringResource(Res.string.user_space_tab_activity),
                    ),
                    modifier = Modifier.padding(vertical = 8.dp),
                    selectedIndex = selectedTab,
                    onTabSelected = { selectedTab = it },
                )
            }

            when (selectedTab) {
                0 -> artworkTabContents(vm, global)
                1 -> playlistsTabContents(vm, navigator)
                MOMENTS_TAB -> momentsTabContents(vm, momentActions, bleed = screenMargin, onCreate = { composer.open() })
            }

            listTailSpacerItem()
        }
            }
        }
    }

    if (showToolbar) {
        ScreenScaffold(
            titleStyle = TitleStyle.Revealed,
            title = { Text(vm.profile?.username.orEmpty(), maxLines = 1) },
            showBack = true,
            onBack = navigator::back,
            actions = {
                if (vm.myself) {
                    HachimiIconButton(onClick = { navigator.push(Route.Root.EditProfile) }) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = stringResource(Res.string.user_edit_profile)
                        )
                    }
                    TextButton(onClick = { global.logout() }) {
                        Text(stringResource(Res.string.auth_logout))
                    }
                } else {
                    vm.profile?.uid?.let { target ->
                        ReportMenuButton { reports.open(ReportModule.TARGET_USER, target) }
                    }
                }
            },
        ) {
            content()
        }
    } else {
        content()
    }
}

private const val MOMENTS_TAB = 2
private const val SongSkeletonCount = 6
private const val PlaylistSkeletonCount = 4

private fun LazyGridScope.momentsTabContents(
    vm: UserSpaceViewModel,
    actions: MomentActions,
    bleed: Dp,
    onCreate: () -> Unit,
) {
    if (vm.myself) {
        item(key = "moment_create", span = { GridItemSpan(maxLineSpan) }) {
            Button(
                modifier = Modifier.animateItem().wrapContentWidth(align = Alignment.Start),
                onClick = onCreate,
            ) {
                Icon(Icons.Default.Edit, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.moment_create_button))
            }
        }
    }
    momentItems(vm.moments, actions, empty = null, bleed = bleed)
}

private fun LazyGridScope.artworkTabContents(
    vm: UserSpaceViewModel,
    global: GlobalStore
) {
    if (vm.songs.isNotEmpty()) item(key = "songs_play_all", span = { GridItemSpan(maxLineSpan) }) {
        Button(
            modifier = Modifier.animateItem().wrapContentWidth(align = Alignment.Start),
            onClick = { vm.playAll() }
        ) {
            Icon(
                Icons.Default.PlayArrow,
                contentDescription = stringResource(Res.string.common_play_cd)
            )
            Spacer(Modifier.width(8.dp))
            Text(stringResource(Res.string.player_play_all))
        }
    }

    if (vm.loadingSongs) {
        items(SongSkeletonCount, key = { "song_skeleton_$it" }, contentType = { "song_skeleton" }) {
            SongCardSkeleton(Modifier.animateItem().fillMaxWidth().padding(top = 16.dp))
        }
    } else if (vm.songsFailed) {
        item(key = "songs_failed", span = { GridItemSpan(maxLineSpan) }) {
            SectionErrorPage(onRetry = { vm.retrySongs() }, modifier = Modifier.animateItem().fillMaxWidth().padding(top = 16.dp).height(300.dp))
        }
    } else if (vm.songs.isEmpty()) {
        item(key = "songs_empty", span = { GridItemSpan(maxLineSpan) }) {
            Box(modifier = Modifier.animateItem().height(300.dp), contentAlignment = Alignment.Center) {
                Text(text = stringResource(Res.string.user_space_empty))
            }
        }
    } else {
        itemsIndexed(
            items = vm.songs,
            key = { _, item -> "song_${item.id}" }
        ) { index, song ->
            SongCard(
                item = song,
                onClick = {
                    global.player.insertToQueue(
                        item = GlobalStore.MusicQueueItem.fromPublicDetail(
                            song,
                            PlaySource.userSpace(vm.profileUid),
                        ),
                        instantPlay = true,
                        append = false
                    )
                },
                modifier = Modifier.animateItem().fillMaxWidth().padding(top = 16.dp)
            )
        }
        if (vm.total > vm.pageSize) {
            item(key = "songs_pagination", span = { GridItemSpan(maxLineSpan) }) {
                Pagination(
                    total = vm.total.toInt(),
                    pageSize = vm.pageSize.toInt(),
                    pageIndex = vm.pageIndex.toInt(),
                    onPageChange = { pageIndex, pageSize ->
                        vm.updateSongPage(pageIndex.toLong(), pageSize.toLong())
                    },
                    modifier = Modifier.animateItem().padding(vertical = 16.dp)
                )
            }
        }
    }
}

private fun LazyGridScope.playlistsTabContents(
    vm: UserSpaceViewModel,
    navigator: Navigator
) {
    if (vm.loadingPlaylists) {
        items(PlaylistSkeletonCount, key = { "playlist_skeleton_$it" }, span = { GridItemSpan(maxLineSpan) }, contentType = { "playlist_skeleton" }) {
            PublicPlaylistCardSkeleton(Modifier.animateItem().fillMaxWidth().padding(top = 16.dp))
        }
    } else if (vm.playlistsFailed) {
        item(key = "playlists_failed", span = { GridItemSpan(maxLineSpan) }) {
            SectionErrorPage(onRetry = { vm.retryPlaylists() }, modifier = Modifier.animateItem().fillMaxWidth().padding(top = 16.dp).height(200.dp))
        }
    } else if (vm.publicPlaylists.isEmpty()) {
        item(key = "playlists_empty", span = { GridItemSpan(maxLineSpan) }) {
            Box(modifier = Modifier.animateItem().height(200.dp), contentAlignment = Alignment.Center) {
                Text(text = stringResource(Res.string.user_space_empty))
            }
        }
    } else {
        vm.publicPlaylists.forEach { playlist ->
            item(key = "playlist_${playlist.id}", span = { GridItemSpan(maxLineSpan) }) {
                PublicPlaylistCard(
                    playlist = playlist,
                    onClick = { navigator.push(Route.Root.PublicPlaylist(playlist.id)) },
                    modifier = Modifier.animateItem().fillMaxWidth().padding(top = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun Header(
    vm: UserSpaceViewModel,
    modifier: Modifier = Modifier,
) {
    val navigator = LocalNavigator.current
    val isCompact = LocalWindowSize.current.width < WindowSize.COMPACT

    Column(modifier, verticalArrangement = Arrangement.spacedBy(24.dp)) {
        HeaderProfileContent(
            profile = vm.profile,
            loading = vm.loadingProfile,
            isCompact = isCompact,
            myself = vm.myself,
            isFollowLoading = vm.followActionLoading,
            onFollow = vm::follow,
            onUnfollow = vm::showUnfollowDialog,
            navigator = navigator,
        )
    }

    vm.unfollowDialogUsername?.let { username ->
        UnfollowDialog(
            username = username,
            subtitle = stringResource(Res.string.follow_unfollow_confirm_subtitle),
            confirmText = stringResource(Res.string.follow_unfollow_confirm),
            cancelText = stringResource(Res.string.follow_cancel),
            confirmTitle = stringResource(
                Res.string.follow_unfollow_confirm_title,
                username
            ),
            loading = vm.followActionLoading,
            onConfirm = { vm.confirmUnfollow() },
            onDismiss = { vm.dismissUnfollowDialog() }
        )
    }
}

@Composable
private fun HeaderProfileContent(
    profile: UserModule.PublicUserProfile?,
    loading: Boolean,
    isCompact: Boolean,
    myself: Boolean,
    isFollowLoading: Boolean,
    onFollow: () -> Unit,
    onUnfollow: () -> Unit,
    navigator: Navigator,
    modifier: Modifier = Modifier,
) {
    if (!loading && profile == null) return

    val avatarSize = if (isCompact) AvatarSize.HeroCompact else AvatarSize.Hero
    val showBio = loading || !profile?.bio.isNullOrBlank()
    val connectionAccounts = when {
        loading -> listOf(
            UserModule.ConnectedAccountItem(
                type = UserModule.CONNECTION_TYPE_BILIBILI,
                id = "",
                name = PlaceholderDefaults.SHORT_TEXT,
            )
        )
        else -> profile?.connectedAccounts.orEmpty()
    }
    val showConnections = loading || connectionAccounts.isNotEmpty()

    val infoContent: @Composable ColumnScope.() -> Unit = {
        SelectionContainer {
            Text(
                text = placeholderValue(loading, profile?.username.orEmpty()),
                style = MaterialTheme.typography.titleMedium,
                textAlign = if (isCompact) TextAlign.Center else TextAlign.Unspecified,
                modifier = Modifier.placeholder(loading),
            )
        }

        if (showBio) {
            SelectionContainer {
                Text(
                    text = placeholderValue(loading, profile?.bio.orEmpty(), PlaceholderDefaults.MEDIUM_TEXT),
                    style = MaterialTheme.typography.bodyMedium,
                    color = HachimiTheme.colorScheme.onSurface.copy(0.7f),
                    overflow = TextOverflow.Ellipsis,
                    textAlign = if (isCompact) TextAlign.Center else TextAlign.Unspecified,
                    modifier = Modifier.placeholder(loading),
                )
            }
        }

        Row(
            horizontalArrangement = if (isCompact) Arrangement.Center else Arrangement.Start,
        ) {
            if (!loading) {
                profile?.gender?.let { GenderIcon(it, Modifier.padding(end = 4.dp)) }
            }
            SelectionContainer {
                Text(
                    text = if (loading) {
                        PlaceholderDefaults.SHORT_TEXT
                    } else {
                        stringResource(Res.string.user_space_uid_prefix, profile!!.uid)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.placeholder(loading),
                )
            }
        }

        val statsModifier = Modifier
            .placeholder(loading)
            .padding(vertical = 8.dp)
            .then(if (isCompact) Modifier.fillMaxWidth() else Modifier.wrapContentWidth(align = Alignment.Start))

        StatsRow(
            followerCount = if (loading) 0 else profile!!.followerCount,
            followingCount = if (loading) 0 else profile!!.followingCount,
            myself = myself,
            isFollowing = if (loading) false else profile!!.isFollowing,
            isFollowLoading = isFollowLoading,
            onFollow = onFollow,
            onUnfollow = onUnfollow,
            onFollowersClick = { navigator.push(Route.Root.FollowersList) },
            onFollowingClick = { navigator.push(Route.Root.FollowingList) },
            modifier = statsModifier,
        )

        if (showConnections) {
            Connections(
                accounts = connectionAccounts,
                modifier = Modifier.placeholder(loading),
            )
        }
    }

    if (isCompact) {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            UserAvatar(
                avatarUrl = if (loading) null else profile?.avatarUrl,
                size = avatarSize,
                isCreator = !loading && profile?.isCreator == true,
                isBanned = profile?.isBanned == true,
                contentDescription = stringResource(Res.string.user_space_user_avatar_cd),
                modifier = Modifier.placeholder(loading, CircleShape),
            )
            infoContent()
        }
    } else {
        Row(modifier = modifier, verticalAlignment = Alignment.Top) {
            UserAvatar(
                avatarUrl = if (loading) null else profile?.avatarUrl,
                size = avatarSize,
                isCreator = !loading && profile?.isCreator == true,
                isBanned = profile?.isBanned == true,
                contentDescription = stringResource(Res.string.user_space_user_avatar_cd),
                modifier = Modifier.placeholder(loading, CircleShape),
            )
            Column(
                Modifier.padding(start = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = infoContent,
            )
        }
    }
}