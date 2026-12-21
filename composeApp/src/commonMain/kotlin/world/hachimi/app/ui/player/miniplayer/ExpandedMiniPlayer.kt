package world.hachimi.app.ui.player.miniplayer

import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.player_add_to_playlist_title
import hachimiworld.composeapp.generated.resources.player_cover_cd
import hachimiworld.composeapp.generated.resources.player_expand_cd
import hachimiworld.composeapp.generated.resources.player_like
import hachimiworld.composeapp.generated.resources.player_next_song
import hachimiworld.composeapp.generated.resources.player_not_playing
import hachimiworld.composeapp.generated.resources.player_previous_cd
import hachimiworld.composeapp.generated.resources.player_queue_cd
import hachimiworld.composeapp.generated.resources.player_repeat_off_cd
import hachimiworld.composeapp.generated.resources.player_repeat_on_cd
import hachimiworld.composeapp.generated.resources.player_shuffle_off_cd
import hachimiworld.composeapp.generated.resources.player_shuffle_on_cd
import hachimiworld.composeapp.generated.resources.player_unlike
import hachimiworld.composeapp.generated.resources.player_volume_cd
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDp
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeMute
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import coil3.request.crossfade
import dev.chrisbanes.haze.HazeState
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import soup.compose.material.motion.animation.materialSharedAxisYIn
import soup.compose.material.motion.animation.materialSharedAxisYOut
import soup.compose.material.motion.animation.rememberSlideDistance
import world.hachimi.app.api.CoilHeaders
import world.hachimi.app.model.GlobalStore
import world.hachimi.app.model.PlaySource
import world.hachimi.app.model.PlayerUIState
import world.hachimi.app.model.PlayerViewModel
import world.hachimi.app.ui.LocalAnimatedVisibilityScope
import world.hachimi.app.ui.LocalSharedTransitionScope
import world.hachimi.app.ui.SharedTransitionKeys
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.Button
import world.hachimi.app.ui.design.components.ElevatedCard
import world.hachimi.app.ui.design.components.HachimiIconButton
import world.hachimi.app.ui.design.components.HachimiIconToggleButton
import world.hachimi.app.ui.design.components.HachimiSlider
import world.hachimi.app.ui.design.components.SliderChangeApplyMode
import world.hachimi.app.ui.player.components.AddToPlaylistDialog
import world.hachimi.app.ui.player.components.PlayerProgress
import world.hachimi.app.ui.player.fullscreen.components.FullScreenCoverCornerRadius
import world.hachimi.app.ui.player.fullscreen.components.MusicQueue
import world.hachimi.app.ui.player.fullscreen.components.MusicQueueHeader
import world.hachimi.app.ui.player.miniplayer.components.Author
import world.hachimi.app.ui.player.miniplayer.components.Container
import world.hachimi.app.ui.player.miniplayer.components.PlayPauseButton
import world.hachimi.app.ui.player.miniplayer.components.PlayPauseStatus
import world.hachimi.app.ui.player.miniplayer.components.Title
import kotlin.random.Random

val ExpandedFooterHeight = 104.dp

@Composable
fun ExpandedMiniPlayer(
    modifier: Modifier = Modifier,
    hazeState: HazeState,
    vm: PlayerViewModel = koinViewModel(),
    global: GlobalStore = koinInject(),
) {
    Box {
        val uiState = vm.uiState
        var tobeAddedSong by remember { mutableStateOf<Pair<Long, Long>?>(null) }
        var musicQueueExpanded by remember { mutableStateOf(false) }

        AnimatedVisibility(visible = !global.playerExpanded) {
            CompositionLocalProvider(LocalAnimatedVisibilityScope provides this@AnimatedVisibility) {
                Container(
                    modifier = modifier.requiredWidthIn(min = 400.dp).height(ExpandedFooterHeight),
                    hazeState = hazeState,
                    content = {
                        ExpandedPlayerContent(
                            global = global,
                            vm = vm,
                            uiState = uiState,
                            onAddToPlaylistClick = {
                                tobeAddedSong =
                                    uiState.readySongInfo?.id?.let { it to Random.nextLong() }
                            },
                            onMusicQueueClick = { musicQueueExpanded = true }
                        )
                    }
                )
            }
        }

        // TODO: Extract this dialog to global scope
        if (!global.playerExpanded) {
            AddToPlaylistDialog(
                tobeAddedSongId = tobeAddedSong?.first, random = tobeAddedSong?.second,
                onDismiss = { tobeAddedSong = null },
            )
        }

        MusicQueuePopup(
            expanded = musicQueueExpanded,
            onDismissRequest = { musicQueueExpanded = false }
        ) {
            ElevatedCard(
                modifier = Modifier.size(400.dp, 400.dp),
                hazeState = hazeState
            ) {
                Column(modifier = Modifier.padding(16.dp),) {
                    MusicQueueHeader(
                        onClearClick = { global.player.clearQueue() }, Modifier.fillMaxWidth()
                    )
                    MusicQueue(
                        modifier = Modifier.padding(top = 16.dp).weight(1f),
                        queue = global.player.musicQueue,
                        playingSongId = if (global.player.playerState.fetchingMetadata) global.player.playerState.fetchingSongId else global.player.playerState.songInfo?.id,
                        onPlayClick = { global.player.playSongInQueue(it, sourceOverride = PlaySource.Queue) },
                        onRemoveClick = { global.player.removeFromQueue(it) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedPlayerContent(
    global: GlobalStore,
    vm: PlayerViewModel,
    uiState: PlayerUIState,
    onAddToPlaylistClick: () -> Unit,
    onMusicQueueClick: () -> Unit
) {
    FooterPlayerLayout {
        Cover(
            modifier = Modifier.layoutId("cover").padding(8.dp),
            url = uiState.displayedCover,
            onClick = { global.expandPlayer() }
        )
        Column(
            modifier = Modifier.layoutId("info")
                .padding(top = 8.dp, start = 24.dp)
        ) {
            val title =
                uiState.displayedTitle.ifBlank { stringResource(Res.string.player_not_playing) }
            val author =
                uiState.displayedAuthor.ifBlank { stringResource(Res.string.player_not_playing) }
            Title(title)
            Author(author)
        }
        ControlButton(
            modifier = Modifier.layoutId("control").padding(top = 8.dp),
            playing = uiState.isPlaying,
            fetching = uiState.fetchingMetadata,
            onPreviousClick = { global.player.previous() },
            onNextClick = { global.player.next() },
            onPlayClick = { global.player.playOrPause() },
            onPauseClick = { global.player.playOrPause() }
        )
        PlayerProgress(
            modifier = Modifier.layoutId("progress")
                .padding(start = 24.dp, bottom = 6.dp),
            durationMillis = uiState.displayedDurationMillis,
            currentMillis = { uiState.displayedCurrentMillis },
            bufferingProgress = uiState.downloadProgress,
            onProgressChange = { global.player.setSongProgress(it) }
        )
        VolumeControl(
            modifier = Modifier.layoutId("volume-control")
                .padding(start = 24.dp, end = 24.dp, bottom = 6.dp),
            volume = uiState.volume,
            onVolumeChange = { global.player.updateVolume(it) }
        )
        FunctionButtons(
            modifier = Modifier.layoutId("function-buttons")
                .padding(top = 8.dp, end = 8.dp),
            liked = vm.liked,
            likeEnabled = vm.likeEnabled,
            onLikeClick = vm::toggleLike,
            shuffleOn = global.player.shuffleMode,
            repeatOn = global.player.repeatMode,
            onShuffleChange = { global.player.updateShuffleMode(it) },
            onRepeatChange = { global.player.updateRepeatMode(it) },
            onAddToPlaylistClick = onAddToPlaylistClick,
            onMusicQueueClick = onMusicQueueClick,
        )
    }
}

@Composable
private fun FooterPlayerLayout(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Layout(
        modifier = modifier,
        content = content
    ) { measurables, constraints ->
        val map = measurables.associateBy { it.layoutId }
        val cover = map["cover"]!!
        val info = map["info"]!!
        val control = map["control"]!!
        val progress = map["progress"]!!
        val volumeControl = map["volume-control"]!!
        val functionButton = map["function-buttons"]!!

        val coverPlaceable = cover.measure(constraints)
        val volumeControlPlaceable = volumeControl.measure(
            if (constraints.maxWidth.toDp() > 720.dp) {
                // Breakpoint to let the progressbar display properly
                constraints
            } else {
                constraints.copy(maxWidth = 160.dp.roundToPx())
            }
        )
        val functionButtonPlaceable = functionButton.measure(constraints)

        val progressPlaceable = progress.measure(
            constraints.copy(
                maxWidth = (constraints.maxWidth - coverPlaceable.width - volumeControlPlaceable.width).coerceAtLeast(0)
            )
        )
        val controlPlaceable = control.measure(constraints)
        val controlX = constraints.maxWidth / 2 - controlPlaceable.width / 2

        val infoPlaceable = info.measure(
            constraints.copy(
                maxWidth = (controlX - coverPlaceable.width).coerceAtLeast(0)
            )
        )

        layout(constraints.maxWidth, constraints.maxHeight) {
            coverPlaceable.place(0, 0)
            controlPlaceable.place(controlX, 0)
            progressPlaceable.place(
                x = coverPlaceable.width,
                y = constraints.maxHeight - progressPlaceable.height,
            )
            infoPlaceable.place(
                x = coverPlaceable.width,
                y = 0
            )
            volumeControlPlaceable.place(
                x = constraints.maxWidth - volumeControlPlaceable.width,
                y = constraints.maxHeight - volumeControlPlaceable.height,
            )
            functionButtonPlaceable.place(
                x = constraints.maxWidth - functionButtonPlaceable.width,
                y = 0,
            )
        }
    }
}

val FooterPlayerCoverCornerRadius = 16.dp

@Composable
private fun Cover(
    url: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val animatedVisibility = LocalAnimatedVisibilityScope.current

    val cornerRadius by animatedVisibility.transition.animateDp(label = "rounded corner") { enterExitState ->
        when(enterExitState) {
            EnterExitState.PreEnter -> FullScreenCoverCornerRadius
            EnterExitState.Visible -> FooterPlayerCoverCornerRadius
            EnterExitState.PostExit -> FullScreenCoverCornerRadius
        }
    }

    with(LocalSharedTransitionScope.current) {
        Box(
            modifier
                .sharedElement(
                    rememberSharedContentState(SharedTransitionKeys.Cover),
                    LocalAnimatedVisibilityScope.current,
                    zIndexInOverlay = 2f
                )
                .size(88.dp)
                .clip(RoundedCornerShape(cornerRadius))
                .background(LocalContentColor.current.copy(0.12f))
                .clickable(interactionSource = interactionSource) { onClick() }
        ) {
            AsyncImage(
                modifier = Modifier.fillMaxSize(),
                model = ImageRequest.Builder(LocalPlatformContext.current)
                    .httpHeaders(CoilHeaders)
                    .data(url)
                    .crossfade(true)
                    .placeholderMemoryCacheKey(url)
                    .memoryCacheKey(url)
                    .build(),
                contentDescription = stringResource(Res.string.player_cover_cd),
                contentScale = ContentScale.Crop
            )
            if (hovered) Box(Modifier.fillMaxSize().background(Color.Black.copy(0.25f))) {
                Icon(
                    modifier = Modifier.align(Alignment.Center),
                    imageVector = Icons.Default.OpenInFull, contentDescription = stringResource(Res.string.player_expand_cd),
                    tint = Color.White.copy(0.87f)
                )
            }
        }
    }
}

@Composable
private fun ControlButton(
    modifier: Modifier,
    playing: Boolean,
    fetching: Boolean,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onPlayClick: () -> Unit,
    onPauseClick: () -> Unit
) {
    Row(modifier) {
        PreviousButton(onClick = onPreviousClick)
        Spacer(Modifier.width(8.dp))
        PlayPauseButton(
            modifier = Modifier.size(78.dp),
            status = when {
                fetching -> PlayPauseStatus.Fetching
                playing -> PlayPauseStatus.Playing
                else -> PlayPauseStatus.Paused
            },
            onClick = {
                if (playing) onPauseClick()
                else onPlayClick()
            }
        )
        Spacer(Modifier.width(8.dp))
        NextButton(onClick = onNextClick)
    }
}

@Composable
private fun PreviousButton(
    onClick: () -> Unit
) {
    Button(
        modifier = Modifier.height(78.dp),
        onClick = onClick,
        color = HachimiTheme.colorScheme.background,
        contentColor = HachimiTheme.colorScheme.onSurface
    ) {
        Icon(
            modifier = Modifier.size(24.dp),
            imageVector = Icons.Default.SkipPrevious,
            contentDescription = stringResource(Res.string.player_previous_cd)
        )
    }
}

@Composable
private fun NextButton(
    onClick: () -> Unit
) {
    Button(
        modifier = Modifier.height(78.dp),
        onClick = onClick,
        color = HachimiTheme.colorScheme.background,
        contentColor = HachimiTheme.colorScheme.onSurface
    ) {
        Icon(
            modifier = Modifier.size(24.dp),
            imageVector = Icons.Default.SkipNext,
            contentDescription = stringResource(Res.string.player_next_song)
        )
    }
}


@Composable
private fun VolumeControl(
    modifier: Modifier,
    volume: Float,
    onVolumeChange: (Float) -> Unit
) {
    Column(modifier.width(160.dp)) {
        Icon(
            modifier = Modifier.size(16.dp),
            imageVector = when {
                volume <= 0f -> Icons.AutoMirrored.Filled.VolumeMute
                volume <= 0.5f -> Icons.AutoMirrored.Filled.VolumeDown
                volume > 0.5f -> Icons.AutoMirrored.Filled.VolumeUp
                else -> error("unreachable")
            },
            contentDescription = stringResource(Res.string.player_volume_cd)
        )

        HachimiSlider(
            modifier = Modifier.fillMaxWidth().height(6.dp),
            progress = { volume },
            onProgressChange = onVolumeChange,
            applyMode = SliderChangeApplyMode.Immediate,
            trackColor = HachimiTheme.colorScheme.outline,
            barColor = HachimiTheme.colorScheme.primary
        )
    }
}

@Composable
private fun FunctionButtons(
    modifier: Modifier,
    liked: Boolean,
    likeEnabled: Boolean,
    onLikeClick: () -> Unit,
    shuffleOn: Boolean,
    repeatOn: Boolean,
    onShuffleChange: (Boolean) -> Unit,
    onRepeatChange: (Boolean) -> Unit,
    onAddToPlaylistClick: () -> Unit,
    onMusicQueueClick: () -> Unit,
) {
    val likeContentDescription = stringResource(
        if (liked) Res.string.player_unlike else Res.string.player_like
    )

    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HachimiIconButton(onClick = onLikeClick, enabled = likeEnabled) {
            Icon(
                imageVector = if (liked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = likeContentDescription,
                tint = if (liked) HachimiTheme.colorScheme.primary else LocalContentColor.current,
            )
        }
        HachimiIconToggleButton(shuffleOn, onShuffleChange) {
            Icon(Icons.Default.Shuffle, stringResource(if (shuffleOn) Res.string.player_shuffle_on_cd else Res.string.player_shuffle_off_cd))
        }
        HachimiIconToggleButton(repeatOn, onRepeatChange) {
            Icon(Icons.Default.Repeat, stringResource(if (repeatOn) Res.string.player_repeat_on_cd else Res.string.player_repeat_off_cd))
        }
        HachimiIconButton(onClick = onAddToPlaylistClick) {
            Icon(Icons.Default.Add, stringResource(Res.string.player_add_to_playlist_title))
        }
        HachimiIconButton(onClick = onMusicQueueClick) {
            Icon(Icons.AutoMirrored.Filled.List, stringResource(Res.string.player_queue_cd))
        }
        /*HachimiIconButton(onClick = onOpenInFullClick) {
            Icon(Icons.Default.OpenInFull, stringResource(Res.string.player_expand_cd))
        }*/
    }
}

@Composable
private fun MusicQueuePopup(
    expanded: Boolean,
    onDismissRequest: () -> Unit = {},
    content: @Composable () -> Unit
) {
    val expandedState = remember { MutableTransitionState(expanded) }
    expandedState.targetState = expanded

    if (expandedState.targetState || expandedState.currentState) {
        Popup(
            onDismissRequest = onDismissRequest,
            alignment = Alignment.BottomEnd,
            offset = with(LocalDensity.current) {
                IntOffset(
                    -24.dp.roundToPx(),
                    -140.dp.roundToPx()
                )
            },
            properties = PopupProperties(focusable = true)
        ) {
            AnimatedVisibility(
                visibleState = expandedState,
                enter = materialSharedAxisYIn(true, rememberSlideDistance()),
                exit = materialSharedAxisYOut(false, rememberSlideDistance())
            ) {
                content()
            }
        }
    }
}