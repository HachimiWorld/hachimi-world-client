package world.hachimi.app.ui.player.fullscreen

import world.hachimi.app.model.MomentShare
import world.hachimi.app.model.MomentComposer
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.common_more
import hachimiworld.composeapp.generated.resources.common_pause_cd
import hachimiworld.composeapp.generated.resources.common_play_cd
import hachimiworld.composeapp.generated.resources.player_add_to_playlist_title
import hachimiworld.composeapp.generated.resources.player_collapse_cd
import hachimiworld.composeapp.generated.resources.player_cover_cd
import hachimiworld.composeapp.generated.resources.player_next_cd
import hachimiworld.composeapp.generated.resources.player_previous_cd
import hachimiworld.composeapp.generated.resources.player_share
import hachimiworld.composeapp.generated.resources.report_action
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import coil3.request.crossfade
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import soup.compose.material.motion.animation.materialSharedAxisY
import soup.compose.material.motion.animation.rememberSlideDistance
import world.hachimi.app.api.CoilHeaders
import world.hachimi.app.api.module.ReportModule
import world.hachimi.app.model.GlobalStore
import world.hachimi.app.model.PlaySource
import world.hachimi.app.model.ReportStore
import world.hachimi.app.model.PlayerUIState
import world.hachimi.app.model.PlayerViewModel
import world.hachimi.app.model.SearchViewModel
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.nav.Route
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.DropdownMenu
import world.hachimi.app.ui.design.components.DropdownMenuItem
import world.hachimi.app.ui.design.components.HachimiIconButton
import world.hachimi.app.ui.design.components.LocalContentColor
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.ToggleButton
import world.hachimi.app.ui.insets.multiplatformSafeDrawingPadding
import world.hachimi.app.ui.player.components.AddToPlaylistDialog
import world.hachimi.app.ui.player.components.PlayerProgress
import world.hachimi.app.ui.player.components.ShareDialog
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.ui.player.fullscreen.components.AuthorAndPV
import world.hachimi.app.ui.player.fullscreen.components.Cover
import world.hachimi.app.ui.player.fullscreen.components.InfoTabContent
import world.hachimi.app.ui.player.fullscreen.components.JmidLabel
import world.hachimi.app.ui.player.fullscreen.components.LikeAndCommentButtons
import world.hachimi.app.ui.player.fullscreen.components.Lyrics2
import world.hachimi.app.ui.player.fullscreen.components.MusicQueue
import world.hachimi.app.ui.player.fullscreen.components.Page
import world.hachimi.app.ui.player.fullscreen.components.PagerButtons2
import world.hachimi.app.ui.player.fullscreen.components.Titles
import world.hachimi.app.ui.player.fullscreen.components.rememberTabTransitionSpec
import world.hachimi.app.ui.util.fadingEdges
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds

@Composable
fun CompactPlayerScreen2(
    vm: PlayerViewModel,
    global: GlobalStore = koinInject()
) {
    val navigator = LocalNavigator.current
    val uiState = vm.uiState
    var showTab by rememberSaveable { mutableStateOf(false) }
    var currentPage by rememberSaveable { mutableStateOf<Page?>(null) }
    val scrollState = rememberLazyListState()
    var tobeAddedSong by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    var showShareDialog by remember { mutableStateOf(false) }
    val songId = uiState.readySongInfo?.id
    LaunchedEffect(songId, global.playerExpanded) {
        if (songId != null && global.playerExpanded) vm.loadCommentCount(songId)
    }
    val openComments = {
        uiState.readySongInfo?.let {
            navigator.push(Route.Root.SongComments(it.displayId))
            global.shrinkPlayer()
        }
        Unit
    }
    val reports = koinInject<ReportStore>()
    val reportSong: (() -> Unit)? = uiState.readySongInfo
        ?.takeIf { it.uploaderUid != global.userInfo?.uid }
        ?.let { song -> { reports.open(ReportModule.TARGET_SONG, song.id) } }

    Column(
        Modifier
            .fillMaxSize()
            .testTag(world.hachimi.app.ui.TestTags.PLAYER_SCREEN)
            .multiplatformSafeDrawingPadding()
            .padding(vertical = 24.dp)
    ) {
        HachimiIconButton(
            modifier = Modifier
                .padding(start = 16.dp)
                .testTag(world.hachimi.app.ui.TestTags.PLAYER_SHRINK),
            onClick = { global.shrinkPlayer() },
            touchMode = true
        ) {
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = stringResource(Res.string.player_collapse_cd))
        }

        val slideDistance = rememberSlideDistance()
        AnimatedContent(
            targetState = showTab,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            transitionSpec = {
                if (targetState) materialSharedAxisY(forward = true, slideDistance)
                else materialSharedAxisY(forward = false, slideDistance)
            }
        ) { showTab ->
            if (!showTab) {
                PlayerTab(
                    uiState = uiState,
                    liked = vm.liked,
                    likeEnabled = vm.likeEnabled,
                    likeCount = vm.likeCount,
                    commentCount = vm.commentCount,
                    onLikeClick = vm::toggleLike,
                    onCommentsClick = openComments,
                    onNavToUser = {
                        navigator.push(Route.Root.PublicUserSpace(it))
                        global.shrinkPlayer()
                    },
                    onAddToPlaylistClick = {
                        tobeAddedSong = uiState.readySongInfo?.id?.let { it to Random.nextLong() }
                    },
                    onShareClick = { showShareDialog = true },
                    onReportClick = reportSong,
                )
            } else {
                Column {
                    val externalLink = uiState.readySongInfo?.externalLinks?.firstOrNull()
                    Header(
                        modifier = Modifier.padding(top = 16.dp, start = 32.dp, end = 32.dp),
                        cover = uiState.displayedCover, title = uiState.displayedTitle,
                        author = uiState.displayedAuthor,
                        liked = vm.liked,
                        likeEnabled = vm.likeEnabled,
                        likeCount = vm.likeCount,
                        commentCount = vm.commentCount,
                        commentsEnabled = songId != null,
                        onLikeClick = vm::toggleLike,
                        onCommentsClick = openComments,
                        hasMultipleArtists = uiState.songInfo?.productionCrew?.isNotEmpty() == true,
                        pvLink = externalLink?.url,
                        pvPlatform = externalLink?.platform,
                        avatar = uiState.userProfile?.avatarUrl,
                        onUserClick = {
                            uiState.readySongInfo?.uploaderUid?.let {
                                navigator.push(Route.Root.PublicUserSpace(it))
                                global.shrinkPlayer()
                            }
                        },
                        onAddToPlaylistClick = {
                            tobeAddedSong = uiState.readySongInfo?.id?.let { it to Random.nextLong() }
                        },
                        onShareClick = {
                            showShareDialog = true
                        },
                        onReportClick = reportSong,
                    )
                    AnimatedContent(
                        targetState = currentPage,
                        transitionSpec = rememberTabTransitionSpec()
                    ) { tab ->
                        when (tab) {
                            Page.Info -> InfoTab(
                                uiState,
                                onNavToUser = {
                                    navigator.push(Route.Root.PublicUserSpace(it))
                                    global.shrinkPlayer()
                                },
                                onSearchTag = { _, name ->
                                    navigator.push(Route.Root.Search(name, SearchViewModel.SearchType.SONG))
                                    global.shrinkPlayer()
                                },
                                onNavToOriginWork = {
                                    navigator.push(Route.Root.OriginWork(it))
                                    global.shrinkPlayer()
                                }
                            )

                            Page.Queue -> QueueTab(global)
                            Page.Lyrics -> LyricsTab(uiState, scrollState)
                            else -> {}
                        }
                    }
                }
            }
        }

        PlayerProgress(
            modifier = Modifier.padding(top = 24.dp).padding(horizontal = 32.dp),
            durationMillis = uiState.displayedDurationMillis,
            currentMillis = { uiState.displayedCurrentMillis },
            bufferingProgress = uiState.downloadProgress,
            onProgressChange = { global.player.setSongProgress(it) },
            trackColor = HachimiTheme.colorScheme.onSurface.copy(0.1f),
            barColor = HachimiTheme.colorScheme.onSurface,
            timeOnTop = false,
            touchMode = true
        )
        ControlButtons(
            modifier = Modifier.padding(top = 16.dp).padding(horizontal = 32.dp).fillMaxWidth(),
            playing = uiState.isPlaying,
            onPreviousClick = { global.player.previous() },
            onNextClick = { global.player.next() },
            onPlayClick = { global.player.playOrPause() },
            onPauseClick = { global.player.playOrPause() }
        )
        PagerButtons2(
            modifier = Modifier.padding(top = 16.dp).padding(horizontal = 32.dp).fillMaxWidth(),
            currentPage = if (showTab) currentPage else null,
            onPageSelect = {
                if (!showTab) {
                    currentPage = it
                    showTab = true
                } else {
                    if (currentPage == it) {
                        showTab = false
                    } else {
                        currentPage = it
                    }
                }
            }
        )
    }

    AddToPlaylistDialog(
        tobeAddedSongId = tobeAddedSong?.first, random = tobeAddedSong?.second,
        onDismiss = { tobeAddedSong = null }
    )
    val composer = koinInject<MomentComposer>()
    if (showShareDialog) {
        uiState.readySongInfo?.let { info ->
            ShareDialog(
                onDismissRequest = { showShareDialog = false },
                jmid = info.displayId,
                title = info.title,
                author = info.uploaderName,
                coverUrl = info.coverUrl,
                onShareToMoment = if (global.isLoggedIn && !info.isPrivate && !info.isHidden) ({
                    showShareDialog = false
                    composer.open(MomentShare.Song(info.id))
                }) else null,
            )
        }
    }
}

@Composable
private fun PlayerTab(
    uiState: PlayerUIState,
    liked: Boolean,
    likeEnabled: Boolean,
    likeCount: Long,
    commentCount: Long?,
    onLikeClick: () -> Unit,
    onCommentsClick: () -> Unit,
    onNavToUser: (Long) -> Unit,
    onAddToPlaylistClick: () -> Unit,
    onShareClick: () -> Unit,
    onReportClick: (() -> Unit)?,
) {
    Column(Modifier.padding(top = 32.dp).padding(horizontal = 32.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            JmidLabel(
                modifier = Modifier,
                jmid = uiState.displayedJmid
            )

            Cover(
                modifier = Modifier.padding(top = 12.dp)
                    .fillMaxWidth()
                    .layout { m, c ->
                        val size = minOf(c.maxWidth, c.maxHeight)
                        val p = m.measure(Constraints.fixed(size, size))
                        layout(p.width, p.height) {
                            p.place(0, 0)
                        }
                    },
                model = uiState.displayedCover,
            )
        }

        SongInfo(
            modifier = Modifier.padding(top = 24.dp).fillMaxWidth(),
            uiState = uiState,
            liked = liked,
            likeEnabled = likeEnabled,
            likeCount = likeCount,
            commentCount = commentCount,
            onLikeClick = onLikeClick,
            onCommentsClick = onCommentsClick,
            onNavToUser = onNavToUser,
            onAddToPlaylistClick = onAddToPlaylistClick,
            onShareClick = onShareClick,
            onReportClick = onReportClick,
        )
    }
}

/** The title on its own line, for all the room it can get, then the author with the song's actions. */
@Composable
private fun SongInfo(
    modifier: Modifier,
    uiState: PlayerUIState,
    liked: Boolean,
    likeEnabled: Boolean,
    likeCount: Long,
    commentCount: Long?,
    onLikeClick: () -> Unit,
    onCommentsClick: () -> Unit,
    onNavToUser: (Long) -> Unit,
    onAddToPlaylistClick: () -> Unit,
    onShareClick: () -> Unit,
    onReportClick: (() -> Unit)?,
) {
    Column(modifier) {
        Titles(
            modifier = Modifier.fillMaxWidth(),
            title = uiState.displayedTitle,
            subtitle = uiState.readySongInfo?.subtitle,
        )
        Row(
            modifier = Modifier.padding(top = 8.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val link = uiState.readySongInfo?.externalLinks?.firstOrNull()
            AuthorAndPV(
                modifier = Modifier.weight(1f),
                authorName = uiState.displayedAuthor,
                hasMultipleArtists = uiState.songInfo?.productionCrew?.isNotEmpty() == true,
                pvLink = link?.url,
                pvPlatform = link?.platform,
                pvAlignToEnd = false,
                avatar = uiState.userProfile?.avatarUrl,
                onUserClick = {
                    uiState.readySongInfo?.uploaderUid?.let {
                        onNavToUser(it)
                    }
                },
            )
            LikeAndCommentButtons(
                liked = liked,
                likeEnabled = likeEnabled,
                likeCount = likeCount,
                commentCount = commentCount,
                onLikeClick = onLikeClick,
                onCommentsClick = onCommentsClick,
                commentsEnabled = uiState.readySongInfo != null,
            )
            Box {
                var expanded by remember { mutableStateOf(false) }
                HachimiIconButton(
                    onClick = { expanded = true }
                ) {
                    Icon(Icons.Default.MoreVert, contentDescription = stringResource(Res.string.common_more))
                }
                MoreDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    onAddToPlaylistClick = onAddToPlaylistClick,
                    onShareClick = onShareClick,
                    onReportClick = onReportClick,
                )
            }
        }
    }
}

@Composable
private fun MoreDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    onShareClick: () -> Unit,
    onReportClick: (() -> Unit)?,
) {
    DropdownMenu(expanded, onDismissRequest = onDismissRequest) {
        DropdownMenuItem(
            onClick = {
                onAddToPlaylistClick()
                onDismissRequest()
            },
            text = { Text(stringResource(Res.string.player_add_to_playlist_title)) },
            leadingIcon = { Icon(Icons.Default.Add, stringResource(Res.string.player_add_to_playlist_title)) },
        )
        DropdownMenuItem(
            onClick = {
                onShareClick()
                onDismissRequest()
            },
            text = { Text(stringResource(Res.string.player_share)) },
            // Fills more of its box than the other menu icons, so it's drawn a little smaller
            leadingIcon = { Icon(Icons.Default.Share, stringResource(Res.string.player_share), Modifier.padding(2.dp).size(20.dp)) },
        )
        if (onReportClick != null) {
            DropdownMenuItem(
                onClick = {
                    onReportClick()
                    onDismissRequest()
                },
                text = { Text(stringResource(Res.string.report_action)) },
                leadingIcon = { Icon(Icons.Outlined.Flag, null) },
            )
        }
    }
}

@Composable
private fun InfoTab(
    uiState: PlayerUIState,
    onNavToUser: (Long) -> Unit,
    onSearchTag: (Long, String) -> Unit,
    onNavToOriginWork: (Long) -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(top = 16.dp).padding(horizontal = 32.dp)) {
        InfoTabContent(
            modifier = Modifier.fadingEdges(16.dp, 16.dp).weight(1f),
            contentPadding = PaddingValues(vertical = 16.dp),
            uiState = uiState,
            onNavToUser = onNavToUser,
            onSearchTag = onSearchTag,
            onNavToOriginWork = onNavToOriginWork,
        )
    }
}

@Composable
private fun LyricsTab(
    uiState: PlayerUIState,
    scrollState: LazyListState
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 32.dp)) {
        Lyrics2(
            modifier = Modifier.weight(1f).fadingEdges(42.dp, 42.dp),
            lazyListState = scrollState,
            supportTimedLyrics = uiState.timedLyricsEnabled,
            currentLine = uiState.currentLyricsLine,
            lines = uiState.lyricsLines,
            loading = uiState.fetchingMetadata,
            centralizeFirstLine = false,
            contentPadding = PaddingValues(vertical = 42.dp)
        )
    }
}

@Composable
private fun QueueTab(
    global: GlobalStore
) {
    Column(Modifier.fillMaxSize().padding(top = 16.dp).padding(horizontal = 32.dp)) {
        RepeatShuffleControls(
            modifier = Modifier.fillMaxWidth(),
            shuffle = global.player.shuffleMode,
            onShuffleChange = { global.player.updateShuffleMode(it) },
            repeat = global.player.repeatMode,
            onRepeatChange = { global.player.updateRepeatMode(it) }
        )
        MusicQueue(
            modifier = Modifier.fillMaxWidth().fadingEdges(16.dp, 16.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            queue = global.player.musicQueue,
            playingSongId = if (global.player.playerState.fetchingMetadata) global.player.playerState.fetchingSongId else global.player.playerState.songInfo?.id,
            onPlayClick = { global.player.playSongInQueue(it, sourceOverride = PlaySource.Queue) },
            onRemoveClick = { global.player.removeFromQueue(it) },
        )
    }
}

@Composable
private fun RepeatShuffleControls(
    shuffle: Boolean,
    onShuffleChange: (Boolean) -> Unit,
    repeat: Boolean,
    onRepeatChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier, horizontalArrangement = Arrangement.SpaceEvenly) {
        ToggleButton(
            selected = shuffle,
            onClick = { onShuffleChange(!shuffle) },
        ) {
            Icon(
                modifier = Modifier.padding(horizontal = 48.dp, vertical = 8.dp),
                imageVector = Icons.Default.Shuffle,
                contentDescription = if (shuffle) "Shuffle on" else "Shuffle off"
            )
        }

        ToggleButton(
            selected = repeat,
            onClick = { onRepeatChange(!repeat) },
        ) {
            Icon(
                modifier = Modifier.padding(horizontal = 48.dp, vertical = 8.dp),
                imageVector = Icons.Default.Repeat,
                contentDescription = if (repeat) "Repeat on" else "Repeat off"
            )
        }
    }
}

@Composable
private fun Header(
    modifier: Modifier = Modifier,
    cover: Any?,
    title: String,
    author: String,
    avatar: String?,
    liked: Boolean,
    likeEnabled: Boolean,
    likeCount: Long,
    commentCount: Long?,
    commentsEnabled: Boolean,
    onLikeClick: () -> Unit,
    onCommentsClick: () -> Unit,
    hasMultipleArtists: Boolean,
    pvLink: String?,
    pvPlatform: String?,
    onUserClick: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    onShareClick: () -> Unit,
    onReportClick: (() -> Unit)?,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        AsyncImage(
            model = ImageRequest.Builder(LocalPlatformContext.current)
                .httpHeaders(CoilHeaders)
                .data(cover)
                .crossfade(true)
                .build(),
            contentDescription = stringResource(Res.string.player_cover_cd),
            modifier = Modifier.size(64.dp)
                .dropShadow(
                    RoundedCornerShape(8.dp), Shadow(
                        radius = 24.dp, color = Color.Black.copy(0.17f),
                        offset = DpOffset(0.dp, 2.dp)
                    )
                )
                .clip(RoundedCornerShape(8.dp))
                .background(LocalContentColor.current.copy(alpha = 0.12f)),
            contentScale = ContentScale.Crop,
        )
        Column(Modifier.weight(1f).padding(start = 16.dp)) {
            Text(
                modifier = Modifier.basicMarquee(
                    iterations = Int.MAX_VALUE,
                    velocity = 10.dp
                ),
                text = title,
                style = titleStyle,
                maxLines = 1
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                AuthorAndPV(
                    modifier = Modifier.weight(1f).padding(end = 4.dp),
                    authorName = author,
                    hasMultipleArtists = hasMultipleArtists,
                    pvLink = pvLink,
                    pvAlignToEnd = false,
                    avatar = avatar,
                    onUserClick = onUserClick,
                    pvPlatform = pvPlatform
                )
                LikeAndCommentButtons(
                    liked = liked,
                    likeEnabled = likeEnabled,
                    likeCount = likeCount,
                    commentCount = commentCount,
                    onLikeClick = onLikeClick,
                    onCommentsClick = onCommentsClick,
                    commentsEnabled = commentsEnabled,
                    touchMode = true,
                )
                Box {
                    var expanded by remember { mutableStateOf(false) }
                    HachimiIconButton(onClick = { expanded = true }, touchMode = true) {
                        Icon(Icons.Default.MoreVert, contentDescription = stringResource(Res.string.common_more))
                    }
                    MoreDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        onAddToPlaylistClick = onAddToPlaylistClick,
                        onShareClick = onShareClick,
                        onReportClick = onReportClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun ControlButtons(
    modifier: Modifier,
    playing: Boolean,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onPlayClick: () -> Unit,
    onPauseClick: () -> Unit
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        PreviousButton(onClick = onPreviousClick)

        PlayPauseButton(
            modifier = Modifier.weight(1f),
            playing = playing,
            onClick = {
                if (playing) onPauseClick()
                else onPlayClick()
            }
        )

        NextButton(onClick = onNextClick)
    }
}

@Composable
private fun PreviousButton(
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.defaultMinSize(minHeight = 78.dp, minWidth = 78.dp),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFEBE9E7).copy(0.2f),
        contentColor = LocalContentColor.current
    ) {
        Box(
            modifier = Modifier.clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.SkipPrevious, contentDescription = stringResource(Res.string.player_previous_cd))
        }
    }
}

@Composable
private fun PlayPauseButton(
    playing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.defaultMinSize(minHeight = 78.dp, minWidth = 78.dp),
        shape = RoundedCornerShape(12.dp),
        color = HachimiTheme.colorScheme.onSurface,
        contentColor = HachimiTheme.colorScheme.onSurfaceReverse
    ) {
        Box(
            modifier = Modifier.clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            if (playing) Icon(Icons.Default.Pause, contentDescription = stringResource(Res.string.common_pause_cd))
            else Icon(Icons.Default.PlayArrow, contentDescription = stringResource(Res.string.common_play_cd))
        }
    }
}

@Composable
private fun NextButton(
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.defaultMinSize(minHeight = 78.dp, minWidth = 78.dp),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFEBE9E7).copy(0.2f),
        contentColor = LocalContentColor.current
    ) {
        Box(
            modifier = Modifier.clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.SkipNext, contentDescription = stringResource(Res.string.player_next_cd))
        }
    }
}

private val titleStyle = TextStyle(
    fontWeight = FontWeight.Medium,
    fontSize = 16.sp,
    lineHeight = 24.sp
)

private fun previewSongState(title: String, author: String) = PlayerUIState().apply {
    fetchingMetadata = true
    updatePreviewMetadata(PlayerUIState.PreviewMetadata(
        id = 144,
        displayId = "JM-CBRN-506",
        title = title,
        author = author,
        coverUrl = "",
        duration = 200.seconds,
        explicit = false,
    ))
}

@Composable
private fun PreviewSongInfo(title: String, author: String, likeCount: Long, commentCount: Long) {
    PreviewTheme(background = true) {
        SongInfo(
            modifier = Modifier.padding(horizontal = 32.dp, vertical = 16.dp).fillMaxWidth(),
            uiState = previewSongState(title, author),
            liked = true,
            likeEnabled = true,
            likeCount = likeCount,
            commentCount = commentCount,
            onLikeClick = {},
            onCommentsClick = {},
            onNavToUser = {},
            onAddToPlaylistClick = {},
            onShareClick = {},
            onReportClick = {},
        )
    }
}

@Preview(widthDp = 360, name = "Song info")
@Composable
private fun SongInfoPreview() {
    PreviewSongInfo("曼波小队", "基米观察员", 128, 16)
}

@Preview(widthDp = 360, name = "Song info · Long text, large counts")
@Composable
private fun SongInfoLongPreview() {
    PreviewSongInfo("【叮咚鸡】最后一叮·哈基米交响乐团十周年纪念版", "一个名字特别特别特别长的基米观察员", 12_345, 1_203)
}

@Preview(widthDp = 240, name = "More menu items")
@Composable
private fun MoreMenuItemsPreview() {
    PreviewTheme(background = true) {
        Column {
            DropdownMenuItem(
                onClick = {},
                text = { Text(stringResource(Res.string.player_add_to_playlist_title)) },
                leadingIcon = { Icon(Icons.Default.Add, null) },
            )
            DropdownMenuItem(
                onClick = {},
                text = { Text(stringResource(Res.string.player_share)) },
                leadingIcon = { Icon(Icons.Default.Share, null, Modifier.padding(2.dp).size(20.dp)) },
            )
            DropdownMenuItem(
                onClick = {},
                text = { Text(stringResource(Res.string.report_action)) },
                leadingIcon = { Icon(Icons.Outlined.Flag, null) },
            )
        }
    }
}

@Composable
private fun PreviewHeader(title: String, author: String, likeCount: Long, commentCount: Long) {
    PreviewTheme(background = true) {
        Header(
            // As the player places it
            modifier = Modifier.padding(start = 32.dp, top = 16.dp, end = 32.dp, bottom = 16.dp),
            cover = "",
            title = title,
            author = author,
            liked = false,
            likeEnabled = true,
            likeCount = likeCount,
            commentCount = commentCount,
            commentsEnabled = true,
            onLikeClick = {},
            onCommentsClick = {},
            hasMultipleArtists = false,
            pvLink = null,
            pvPlatform = null,
            avatar = null,
            onUserClick = {},
            onAddToPlaylistClick = {},
            onShareClick = {},
            onReportClick = {},
        )
    }
}

@Preview(widthDp = 360, name = "Header")
@Composable
private fun HeaderPreview() {
    PreviewHeader("曼波小队", "基米观察员", 128, 16)
}

@Preview(widthDp = 360, name = "Header · Long text, large counts")
@Composable
private fun HeaderLongPreview() {
    PreviewHeader("【叮咚鸡】最后一叮·哈基米交响乐团十周年纪念版", "一个名字特别特别特别长的基米观察员", 12_345, 1_203)
}
