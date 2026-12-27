package world.hachimi.app.ui.player.fullscreen

import world.hachimi.app.model.MomentShare
import world.hachimi.app.model.MomentComposer
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.common_pause_cd
import hachimiworld.composeapp.generated.resources.common_play_cd
import hachimiworld.composeapp.generated.resources.player_add_to_playlist_title
import hachimiworld.composeapp.generated.resources.player_collapse_cd
import hachimiworld.composeapp.generated.resources.common_more
import hachimiworld.composeapp.generated.resources.player_comments_cd
import hachimiworld.composeapp.generated.resources.player_like
import hachimiworld.composeapp.generated.resources.player_next_cd
import hachimiworld.composeapp.generated.resources.player_previous_cd
import hachimiworld.composeapp.generated.resources.player_share
import hachimiworld.composeapp.generated.resources.player_unlike
import hachimiworld.composeapp.generated.resources.report_action
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.outlined.Comment
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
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
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.insets.multiplatformSafeDrawing
import world.hachimi.app.ui.player.components.AddToPlaylistDialog
import world.hachimi.app.ui.player.components.PlayerProgress
import world.hachimi.app.ui.player.components.ShareDialog
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.ui.player.fullscreen.components.AuthorAndPV
import world.hachimi.app.ui.player.fullscreen.components.CountBadgeBox
import world.hachimi.app.ui.player.fullscreen.components.Cover
import world.hachimi.app.ui.player.fullscreen.components.InfoTabContent
import world.hachimi.app.ui.player.fullscreen.components.JmidLabel
import world.hachimi.app.ui.player.fullscreen.components.Lyrics2
import world.hachimi.app.ui.player.fullscreen.components.MusicQueue
import world.hachimi.app.ui.player.fullscreen.components.Page
import world.hachimi.app.ui.player.fullscreen.components.PagerButtons
import world.hachimi.app.ui.player.fullscreen.components.Titles
import world.hachimi.app.ui.player.fullscreen.components.rememberTabTransitionSpec
import world.hachimi.app.ui.util.fadingEdges
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds

@Composable
fun ExpandedPlayerScreen2(
    vm: PlayerViewModel,
    global: GlobalStore = koinInject()
) {
    val navigator = LocalNavigator.current

    Box(Modifier.fillMaxSize()) {
        Content(global, navigator, vm)
        ShrinkButton(
            modifier = Modifier.align(Alignment.TopStart)
                .padding(32.dp)
                .padding(top = WindowInsets.multiplatformSafeDrawing.asPaddingValues().calculateTopPadding()),
            onClick = global::shrinkPlayer
        )
    }
}

@Composable
private fun Content(
    global: GlobalStore,
    navigator: world.hachimi.app.nav.Navigator,
    vm: PlayerViewModel,
) {
    val uiState = vm.uiState
    val reports = koinInject<ReportStore>()
    var currentPage by remember { mutableStateOf(Page.Lyrics) }
    val scrollState = rememberLazyListState() // Keep the scroll state between pages
    var coverTopLeft by remember { mutableStateOf(IntOffset.Zero) }
    var coverSize by remember { mutableStateOf(IntSize.Zero) }

    val leftPaneInteractionSource = remember { MutableInteractionSource() }
    val leftPaneHovered by leftPaneInteractionSource.collectIsHoveredAsState()

    var tobeAddedSong by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    var showShareDialog by remember { mutableStateOf(false) }
    val songId = uiState.readySongInfo?.id
    LaunchedEffect(songId, global.playerExpanded) {
        if (songId != null && global.playerExpanded) vm.loadCommentCount(songId)
    }

    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        LeftPane(
            modifier = Modifier.weight(1f).fillMaxHeight().hoverable(leftPaneInteractionSource),
            header = {
                JmidLabel(
                    Modifier
                        .wrapContentHeight(align = Alignment.Bottom)
                        .padding(bottom = 6.dp),
                    uiState.displayedJmid
                )
            },
            cover = {
                Cover(model = uiState.displayedCover)
            },
            footer = {
                Footer(
                    uiState = uiState,
                    liked = vm.liked,
                    likeEnabled = vm.likeEnabled,
                    likeCount = vm.likeCount,
                    commentCount = vm.commentCount,
                    onLikeClick = vm::toggleLike,
                    onCommentsClick = {
                        uiState.readySongInfo?.let {
                            navigator.push(Route.Root.SongComments(it.displayId))
                            global.shrinkPlayer()
                        }
                    },
                    hideInfo = currentPage == Page.Info,
                    hovered = leftPaneHovered,
                    description = uiState.readySongInfo?.description,
                    onSeek = { global.player.setSongProgress(it) },
                    onPreviousClick = { global.player.previous() },
                    onPlayOrPauseClick = { global.player.playOrPause() },
                    onNextClick = { global.player.next() },
                    onNavToUser = { uid ->
                        navigator.push(Route.Root.PublicUserSpace(uid))
                        global.shrinkPlayer()
                    },
                    modifier = Modifier.padding(top = 12.dp),
                    onAddToPlaylistClick = {
                        tobeAddedSong = uiState.readySongInfo?.id?.let { it to Random.nextLong() }
                    },
                    onShareClick = {
                        showShareDialog = true
                    },
                    onReportClick = uiState.readySongInfo
                        ?.takeIf { it.uploaderUid != global.userInfo?.uid }
                        ?.let { song -> { reports.open(ReportModule.TARGET_SONG, song.id) } },
                )
            },
            onCoverLayout = { topLeft, size ->
                coverTopLeft = topLeft
                coverSize = size
            }
        )
        Box(Modifier.weight(1f)) {
            TabContent(currentPage, uiState, coverTopLeft, global, navigator, scrollState)
            PagerButtons(
                modifier = Modifier.align(Alignment.BottomEnd).padding(32.dp),
                currentPage = currentPage,
                onPageSelect = { currentPage = it }
            )
        }
    }

    AddToPlaylistDialog(
        tobeAddedSongId = tobeAddedSong?.first, random = tobeAddedSong?.second,
        onDismiss = { tobeAddedSong = null },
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
private fun TabContent(
    currentPage: Page,
    uiState: PlayerUIState,
    coverTopLeft: IntOffset,
    global: GlobalStore,
    navigator: world.hachimi.app.nav.Navigator,
    scrollState: LazyListState
) {
    AnimatedContent(
        targetState = currentPage,
        transitionSpec = rememberTabTransitionSpec()
    ) { page ->
        when (page) {
            Page.Info -> InfoTabContent(
                modifier = Modifier.fillMaxSize()
                    .wrapContentWidth()
                    .widthIn(max = 400.dp)
                    .padding(vertical = 64.dp)
                    .fadingEdges(),
                uiState = uiState,
                contentPadding = with(LocalDensity.current) {
                    PaddingValues(
                        top = coverTopLeft.y.toDp(),
                        bottom = coverTopLeft.y.toDp()
                    )
                },
                onNavToUser = { uid ->
                    navigator.push(Route.Root.PublicUserSpace(uid))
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

            Page.Queue -> QueueTab(
                modifier = Modifier.fillMaxSize()
                    .wrapContentWidth()
                    .widthIn(max = 400.dp)
                    .padding(vertical = 64.dp)
                    .fadingEdges(),
                global = global,
                contentPadding = with(LocalDensity.current) {
                    PaddingValues(
                        top = coverTopLeft.y.toDp() - 64.dp, // - paddings
                        bottom = coverTopLeft.y.toDp() - 64.dp // - paddings
                    )
                }
            )

            Page.Lyrics -> Lyrics2(
                modifier = Modifier.fillMaxSize().padding(end = 64.dp).padding(vertical = 64.dp).fadingEdges(),
                lazyListState = scrollState,
                supportTimedLyrics = uiState.timedLyricsEnabled,
                currentLine = uiState.currentLyricsLine,
                lines = uiState.lyricsLines,
                loading = uiState.fetchingMetadata,
            )

            else -> {}
        }
    }
}

@Composable
private fun ShrinkButton(modifier: Modifier, onClick: () -> Unit) {
    HachimiIconButton(modifier = modifier, onClick = onClick) {
        Icon(Icons.Default.CloseFullscreen, stringResource(Res.string.player_collapse_cd))
    }
}

@Composable
private fun LeftPane(
    modifier: Modifier,
    header: @Composable () -> Unit,
    cover: @Composable () -> Unit,
    footer: @Composable () -> Unit,
    onCoverLayout: (topLeft: IntOffset, size: IntSize) -> Unit
) {
    val minCoverSize = 256.dp
    val maxCoverSize = 600.dp
    val minHorizonPadding = 172.dp
    val minVerticalPadding = 300.dp

    Layout(modifier = modifier, content = {
        header()
        cover()
        footer()
    }) { measurables, constraints ->
        val header = measurables[0]
        val cover = measurables[1]
        val footer = measurables[2]

        val minEdgeSize = minOf(
            constraints.maxHeight - minVerticalPadding.toPx(),
            constraints.maxWidth - minHorizonPadding.toPx()
        )
        val coverSize = (minEdgeSize).coerceIn(minCoverSize.toPx(), maxCoverSize.toPx()).roundToInt()

        val coverPlaceable = cover.measure(Constraints.fixed(coverSize, coverSize))
        val coverY = (constraints.maxHeight - coverPlaceable.height) / 2
        val x = (constraints.maxWidth - coverSize) / 2

        val headerPlaceable = header.measure(Constraints.fixed(coverSize, coverY))
        val footerPlaceable = footer.measure(Constraints.fixed(coverSize, constraints.maxHeight - coverY))

        layout(constraints.maxWidth, constraints.maxHeight) {
            headerPlaceable.place(x, 0)
            coverPlaceable.place(x, coverY)
            footerPlaceable.place(x, coverY + coverPlaceable.height)
            onCoverLayout(
                IntOffset(x, coverY),
                IntSize(coverSize, coverSize)
            )
        }
    }
}

@Composable
private fun Footer(
    uiState: PlayerUIState,
    liked: Boolean,
    likeEnabled: Boolean,
    likeCount: Long,
    commentCount: Long?,
    onLikeClick: () -> Unit,
    onCommentsClick: () -> Unit,
    hideInfo: Boolean,
    hovered: Boolean,
    description: String?,
    onSeek: (Float) -> Unit,
    onPreviousClick: () -> Unit,
    onPlayOrPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onNavToUser: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onAddToPlaylistClick: () -> Unit,
    onShareClick: () -> Unit,
    onReportClick: (() -> Unit)?,
) {
    val showControl = hideInfo || hovered
    var showDropdownMenu by remember { mutableStateOf(false) }

    Column(modifier) {
        PlayerProgress(
            durationMillis = uiState.displayedDurationMillis,
            currentMillis = { uiState.displayedCurrentMillis },
            onProgressChange = onSeek,
            bufferingProgress = uiState.downloadProgress,
            trackColor = HachimiTheme.colorScheme.onSurface.copy(0.1f),
            barColor = HachimiTheme.colorScheme.onSurface.copy(1f)
        )

        Spacer(Modifier.height(8.dp))

        // The likes and comments stay when the info tab takes over the author
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 32.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) {
                FooterAuthor(uiState, visible = !hideInfo, onNavToUser = onNavToUser)
            }
            LikeAndComments(
                liked = liked,
                likeEnabled = likeEnabled,
                likeCount = likeCount,
                commentCount = commentCount,
                onLikeClick = onLikeClick,
                onCommentsClick = onCommentsClick,
            )
        }

        Box(Modifier.align(Alignment.End)) {
            DropdownMenu(
                expanded = showDropdownMenu, onDismissRequest = { showDropdownMenu = false },
            ) {
                DropdownMenuItem(
                    onClick = {
                        onShareClick()
                        showDropdownMenu = false
                    },
                    text = { Text(stringResource(Res.string.player_share)) },
                    leadingIcon = { Icon(Icons.Default.Share, stringResource(Res.string.player_share), Modifier.padding(2.dp).size(20.dp)) },
                )
                if (onReportClick != null) {
                    DropdownMenuItem(
                        onClick = {
                            onReportClick()
                            showDropdownMenu = false
                        },
                        text = { Text(stringResource(Res.string.report_action)) },
                        leadingIcon = { Icon(Icons.Outlined.Flag, null) },
                    )
                }
            }
        }

        Box(Modifier.weight(1f)) {
            Crossfade(showControl) { showControl ->
                if (showControl) Controls(
                    modifier = Modifier.padding(top = 8.dp).fillMaxWidth(),
                    playing = uiState.isPlaying,
                    onAddToPlaylistClick = onAddToPlaylistClick,
                    onPreviousClick = onPreviousClick,
                    onPlayOrPauseClick = onPlayOrPauseClick,
                    onNextClick = onNextClick,
                    onMoreClick = { showDropdownMenu = true }
                )
                else BriefInfo(
                    modifier = Modifier.padding(top = 8.dp).fillMaxWidth(),
                    title = uiState.displayedTitle,
                    subtitle = uiState.readySongInfo?.subtitle,
                    description = description,
                )
            }
        }
    }
}

@Composable
private fun FooterAuthor(uiState: PlayerUIState, visible: Boolean, onNavToUser: (Long) -> Unit) {
    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        val pv = uiState.readySongInfo?.externalLinks?.firstOrNull()
        AuthorAndPV(
            authorName = uiState.displayedAuthor,
            hasMultipleArtists = uiState.songInfo?.productionCrew.orEmpty().size > 1,
            pvLink = pv?.url,
            pvPlatform = pv?.platform,
            pvAlignToEnd = false,
            avatar = uiState.userProfile?.avatarUrl,
            onUserClick = {
                uiState.readySongInfo?.uploaderUid?.let {
                    onNavToUser(it)
                }
            },
        )
    }
}

// These fill more of their box than the playback icons do, so at the same size they look bigger
private val SongActionIconSize = Modifier.size(20.dp)

@Composable
private fun LikeAndComments(
    liked: Boolean,
    likeEnabled: Boolean,
    likeCount: Long,
    commentCount: Long?,
    onLikeClick: () -> Unit,
    onCommentsClick: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CountBadgeBox(likeCount) {
            ControlButton(onClick = onLikeClick, enabled = likeEnabled) {
                Icon(
                    imageVector = if (liked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = stringResource(
                        if (liked) Res.string.player_unlike else Res.string.player_like
                    ),
                    modifier = SongActionIconSize,
                    tint = if (liked) HachimiTheme.colorScheme.primary else LocalContentColor.current.copy(0.6f),
                )
            }
        }
        CountBadgeBox(commentCount) {
            ControlButton(onClick = onCommentsClick) {
                Icon(
                    Icons.AutoMirrored.Outlined.Comment,
                    stringResource(Res.string.player_comments_cd),
                    modifier = SongActionIconSize,
                    tint = LocalContentColor.current.copy(0.6f),
                )
            }
        }
    }
}

@Composable
private fun Controls(
    modifier: Modifier,
    playing: Boolean,
    onAddToPlaylistClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onPlayOrPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    Row(modifier, horizontalArrangement = Arrangement.SpaceBetween) {
        ControlButton(onClick = onAddToPlaylistClick) {
            Icon(
                Icons.AutoMirrored.Filled.PlaylistAdd,
                stringResource(Res.string.player_add_to_playlist_title),
                modifier = SongActionIconSize,
                tint = LocalContentColor.current.copy(0.6f),
            )
        }
        ControlButton(onClick = onPreviousClick) {
            Icon(Icons.Default.SkipPrevious, stringResource(Res.string.player_previous_cd))
        }
        ControlButton(onClick = onPlayOrPauseClick) {
            if (playing) Icon(Icons.Default.Pause, stringResource(Res.string.common_pause_cd))
            else Icon(Icons.Default.PlayArrow, stringResource(Res.string.common_play_cd))
        }
        ControlButton(onClick = onNextClick) {
            Icon(Icons.Default.SkipNext, stringResource(Res.string.player_next_cd))
        }
        ControlButton(onClick = onMoreClick) {
            Icon(Icons.Default.MoreVert, stringResource(Res.string.common_more), tint = LocalContentColor.current.copy(0.6f))
        }
    }
}

@Composable
private fun BriefInfo(
    modifier: Modifier,
    title: String,
    subtitle: String?,
    description: String?
) {
    Column(modifier) {
        Titles(
            modifier = Modifier.fillMaxWidth(),
            title = title, subtitle = subtitle
        )

        description?.takeIf { it.isNotBlank() }?.let {
            Spacer(Modifier.height(8.dp))
            Text(
                text = it,
                style = bodyStyle, color = LocalContentColor.current.copy(0.6f),
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun previewFooterState() = PlayerUIState().apply {
    fetchingMetadata = true
    updatePreviewMetadata(PlayerUIState.PreviewMetadata(
        id = 144,
        displayId = "JM-CBRN-506",
        title = "曼波小队",
        author = "基米观察员",
        coverUrl = "",
        duration = 200.seconds,
        explicit = false,
    ))
}

@Composable
private fun PreviewFooter(hideInfo: Boolean = false, hovered: Boolean = false, description: String? = null) {
    PreviewTheme(background = true) {
        Footer(
            uiState = previewFooterState(),
            liked = true,
            likeEnabled = true,
            likeCount = 128,
            commentCount = 16,
            onLikeClick = {},
            onCommentsClick = {},
            hideInfo = hideInfo,
            hovered = hovered,
            description = description,
            onSeek = {},
            onPreviousClick = {},
            onPlayOrPauseClick = {},
            onNextClick = {},
            onNavToUser = {},
            modifier = Modifier.padding(top = 12.dp).fillMaxSize(),
            onAddToPlaylistClick = {},
            onShareClick = {},
            onReportClick = {},
        )
    }
}

// 150dp is what's left under the cover in most windows; windows under 556dp tall leave less
@Preview(widthDp = 420, heightDp = 150, name = "Footer · Description")
@Composable
private fun FooterPreview() {
    PreviewFooter(description = "第二段的和声是这首歌最好听的地方，副歌进来之前有半拍空白，耳机里听层次很清楚，外放就差一点。循环一下午也不腻。")
}

@Preview(widthDp = 420, heightDp = 150, name = "Footer · Hovered")
@Composable
private fun FooterHoveredPreview() {
    PreviewFooter(hovered = true, description = "第二段的和声是这首歌最好听的地方。")
}

@Preview(widthDp = 420, heightDp = 150, name = "Footer · Info tab")
@Composable
private fun FooterInfoTabPreview() {
    PreviewFooter(hideInfo = true)
}

@Composable
private fun ControlButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier.size(28.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick, enabled = enabled),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            content()
        }
    }
}

private val bodyStyle = TextStyle(
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp
)

@Composable
private fun QueueTab(
    global: GlobalStore,
    modifier: Modifier,
    contentPadding: PaddingValues
) {
    Column(modifier) {
        MusicQueue(
            queue = global.player.musicQueue,
            playingSongId = if (global.player.playerState.fetchingMetadata) global.player.playerState.fetchingSongId else global.player.playerState.songInfo?.id,
            onPlayClick = { global.player.playSongInQueue(it, sourceOverride = PlaySource.Queue) },
            onRemoveClick = { global.player.removeFromQueue(it) },
            contentPadding = contentPadding
        )
    }
}