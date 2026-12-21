package world.hachimi.app.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.CircleShape
import world.hachimi.app.ui.design.HachimiTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import world.hachimi.app.ui.component.BrandLogo
import world.hachimi.app.ui.root.component.SearchBox
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.common_empty
import hachimiworld.composeapp.generated.resources.common_more
import hachimiworld.composeapp.generated.resources.common_play_cd
import hachimiworld.composeapp.generated.resources.follow_cancel
import hachimiworld.composeapp.generated.resources.follow_unfollow_confirm
import hachimiworld.composeapp.generated.resources.follow_unfollow_confirm_subtitle
import hachimiworld.composeapp.generated.resources.follow_unfollow_confirm_title
import hachimiworld.composeapp.generated.resources.home_recent_title
import hachimiworld.composeapp.generated.resources.home_recommend_title
import hachimiworld.composeapp.generated.resources.home_weekly_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import world.hachimi.app.api.module.SongModule
import world.hachimi.app.model.GlobalStore
import world.hachimi.app.model.HomeViewModel
import world.hachimi.app.model.InitializeStatus
import world.hachimi.app.model.PlaySource
import world.hachimi.app.model.SquareIntro
import world.hachimi.app.model.fromPublicDetail
import world.hachimi.app.model.fromSearchSongItem
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.nav.Route
import world.hachimi.app.ui.LocalWindowSize
import world.hachimi.app.ui.TestTags
import world.hachimi.app.ui.component.SectionErrorPage
import world.hachimi.app.ui.util.loadStateTransition
import world.hachimi.app.ui.home.components.SongCardSkeleton
import world.hachimi.app.ui.design.components.Button
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.follow.components.UnfollowDialog
import world.hachimi.app.ui.home.components.AdaptivePullToRefreshBox
import world.hachimi.app.ui.home.components.CreatorRecommendSection
import world.hachimi.app.ui.home.components.SongCard
import world.hachimi.app.ui.home.components.SquareIntroCard
import world.hachimi.app.ui.util.AdaptiveListSpacing
import world.hachimi.app.ui.util.AdaptiveScreenMargin
import world.hachimi.app.ui.util.WindowSize
import world.hachimi.app.ui.util.fillMaxWidthIn
import world.hachimi.app.ui.util.horizontalFadingEdges
import world.hachimi.app.ui.util.listHeadInsetsSpacerItem
import world.hachimi.app.ui.util.listTailSpacerItem

@Composable
fun HomeMainScreen(
    vm: HomeViewModel = koinViewModel(),
    global: GlobalStore = koinInject(),
    squareIntro: SquareIntro = koinInject(),
) {
    val navigator = LocalNavigator.current

    DisposableEffect(vm) {
        vm.mounted()
        onDispose { vm.unmount() }
    }
    LaunchedEffect(global.isLoggedIn) {
        vm.creators.onLoginStateChanged(global.isLoggedIn)
    }
    // The phone has no bar over its pages, so the logo and search open the page and scroll with it
    val phone = LocalWindowSize.current.width < WindowSize.COMPACT
    AdaptivePullToRefreshBox(
        modifier = Modifier.fillMaxSize(),
        isRefreshing = vm.recentStatus != InitializeStatus.INIT && vm.refreshing,
        onRefresh = { vm.fakeRefresh() },
        screenWidth = LocalWindowSize.current.width
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag(TestTags.HOME_FEED),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            listHeadInsetsSpacerItem()
            if (phone) item(key = "header", contentType = "header") {
                HomeHeader(onSearch = { navigator.push(Route.Root.Search(it)) })
            }
            item(key = "square_intro", contentType = "square_intro") {
                SquareIntroCard(
                    intro = squareIntro,
                    onOpen = { navigator.switchPrimary(Route.Root.Square) },
                    modifier = Modifier
                        .fillMaxWidthIn()
                        .padding(horizontal = AdaptiveScreenMargin)
                        .padding(bottom = AdaptiveListSpacing),
                )
            }
            item(contentType = "recent_section") {
                Segment(
                    modifier = Modifier
                        .fillMaxWidthIn()
                        .testTag(TestTags.HOME_RECENT_SECTION),
                    label = stringResource(Res.string.home_recent_title),
                    status = vm.recentStatus,
                    loading = vm.recentLoading,
                    items = vm.recentSongs,
                    playSource = PlaySource.HomeRecent,
                    onMoreClick = { navigator.push(Route.Root.Home.Recent) },
                    moreTestTag = TestTags.HOME_RECENT_MORE,
                    onLoad = vm::mountRecent,
                    onRefresh = {},
                    onRetryClick = vm::retryRecent
                )
            }

            item(contentType = "recommend_section") {
                Segment(
                    modifier = Modifier
                        .fillMaxWidthIn()
                        .padding(top = AdaptiveListSpacing)
                        .testTag(TestTags.HOME_RECOMMEND_SECTION),
                    label = stringResource(Res.string.home_recommend_title),
                    status = vm.recommendStatus,
                    loading = vm.recommendLoading,
                    items = vm.recommendSongs,
                    playSource = PlaySource.HomeRecommend,
                    onMoreClick = { navigator.push(Route.Root.Home.Recommend) },
                    onLoad = vm::mountRecommend,
                    onRefresh = {},
                    onRetryClick = vm::retryRecommend
                )
            }

            item(key = "creators_section", contentType = "creators_section") {
                CreatorRecommendSegment(
                    modifier = Modifier
                        .fillMaxWidthIn()
                        .padding(top = AdaptiveListSpacing)
                        .testTag(TestTags.HOME_CREATORS_SECTION),
                    vm = vm,
                    global = global,
                )
            }

            item(contentType = "hot_section") {
                Segment(
                    modifier = Modifier
                        .fillMaxWidthIn()
                        .padding(top = AdaptiveListSpacing)
                        .testTag(TestTags.HOME_WEEKLY_SECTION),
                    label = stringResource(Res.string.home_weekly_title),
                    status = vm.hotStatus,
                    loading = vm.hotLoading,
                    items = vm.hotSongs,
                    playSource = PlaySource.HomeHotWeekly,
                    onMoreClick = { navigator.push(Route.Root.Home.WeeklyHot) },
                    moreTestTag = TestTags.HOME_WEEKLY_MORE,
                    onLoad = vm::mountHot,
                    onRefresh = {},
                    onRetryClick = vm::retryHot
                )
            }

            items(vm.recommendTags, key = { it.id }, contentType = { "tag_section" }) { tag ->
                CategorySegment(
                    modifier = Modifier.fillMaxWidthIn().padding(top = AdaptiveListSpacing),
                    tag = tag,
                )
            }

            listTailSpacerItem()
        }
    }

    vm.creators.unfollowTarget?.let { target ->
        UnfollowDialog(
            username = target.user.username,
            subtitle = stringResource(Res.string.follow_unfollow_confirm_subtitle),
            confirmText = stringResource(Res.string.follow_unfollow_confirm),
            cancelText = stringResource(Res.string.follow_cancel),
            confirmTitle = stringResource(Res.string.follow_unfollow_confirm_title, target.user.username),
            loading = vm.creators.followLoadingUids[target.user.uid] == true,
            onConfirm = { vm.creators.confirmUnfollow() },
            onDismiss = { vm.creators.dismissUnfollowDialog() },
        )
    }
}

/** The logo and the search field, at the head of the phone's home page. */
@Composable
private fun HomeHeader(onSearch: (String) -> Unit) {
    var searchText by rememberSaveable { mutableStateOf("") }
    var focused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    // While searching, the logo steps aside for the field. The clear button stays for as long as the
    // field is in use and doubles as the way out: it empties the field, lets go of it and drops the keyboard.
    Row(
        Modifier.fillMaxWidth().padding(start = AdaptiveScreenMargin, end = AdaptiveScreenMargin, bottom = 20.dp).height(40.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(
            visible = !focused,
            enter = fadeIn() + expandHorizontally(expandFrom = Alignment.Start),
            exit = fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.Start),
        ) {
            BrandLogo(Modifier.padding(end = 12.dp))
        }
        SearchBox(
            searchText = searchText,
            onSearchTextChange = { searchText = it },
            onSearch = { onSearch(searchText) },
            modifier = Modifier.weight(1f).height(40.dp).onFocusChanged { focused = it.isFocused },
            containerColor = HachimiTheme.colorScheme.surface,
            shape = CircleShape,
            onClear = {
                searchText = ""
                focusManager.clearFocus()
                keyboard?.hide()
            },
            clearVisible = focused || searchText.isNotEmpty(),
        )
    }
}

@Composable
private fun Segment(
    label: String,
    status: InitializeStatus,
    loading: Boolean,
    items: List<SongModule.PublicSongDetail>,
    playSource: PlaySource,
    onMoreClick: () -> Unit,
    onLoad: () -> Unit,
    onRefresh: () -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
    moreTestTag: String? = null,
    global: GlobalStore = koinInject()
) {
    Column(modifier) {
        SegmentHeader(
            text = label,
            onMoreClick = onMoreClick,
            onLoad = onLoad,
            moreTestTag = moreTestTag,
            modifier = Modifier.padding(horizontal = AdaptiveScreenMargin)
        )
        Spacer(Modifier.height(AdaptiveListSpacing))

        BoxWithConstraints {
            val cardSize = calculateCardSizeInGrid(maxWidth)

            LoadableContent(
                cardSize = cardSize,
                modifier = Modifier.fillMaxWidth()
                    .height(cardSize.height * 2 + AdaptiveListSpacing),
                initializeStatus = status,
                loading = loading,
                onRefresh = onRefresh,
                onRetryClick = onRetryClick,
                onLoad = {}
            ) {
                if (items.isEmpty()) Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(stringResource(Res.string.common_empty))
                } else LazyHorizontalGrid(
                    modifier = Modifier.fillMaxSize()
                        .horizontalFadingEdges(
                            startEdgeWidth = AdaptiveScreenMargin,
                            endEdgeWidth = AdaptiveScreenMargin
                        ),
                    rows = GridCells.Fixed(2),
                    contentPadding = PaddingValues(horizontal = AdaptiveScreenMargin),
                    horizontalArrangement = Arrangement.spacedBy(AdaptiveListSpacing),
                    verticalArrangement = Arrangement.spacedBy(AdaptiveListSpacing),
                ) {
                    items(items = items, key = { it.id }) { item ->
                        SongCard(
                            modifier = Modifier.size(cardSize),
                            item = item,
                            onClick = {
                                global.player.insertToQueue(
                                    GlobalStore.MusicQueueItem.fromPublicDetail(item, playSource),
                                    true,
                                    false
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategorySegment(
    tag: SongModule.TagRecommendItem,
    modifier: Modifier = Modifier,
    global: GlobalStore = koinInject(),
    vm: HomeViewModel = koinViewModel()
) {
    val navigator = LocalNavigator.current
    val category = tag.name
    val playSource = remember(tag.id) { PlaySource.category(tag.id) }

    Column(modifier) {
        SegmentHeader(
            modifier = Modifier.padding(horizontal = AdaptiveScreenMargin),
            text = category,
            onMoreClick = { navigator.push(Route.Root.Home.Category(category, tag.id)) },
            onLoad = { vm.mountCategory(category) },
        )

        Spacer(Modifier.height(AdaptiveListSpacing))

        BoxWithConstraints {
            val cardSize: DpSize = calculateCardSizeInGrid(gridWidth = maxWidth)

            val state = vm.categoryState[category]
            val status = state?.status?.value ?: InitializeStatus.INIT
            val loading = state?.loading?.value ?: false
            LoadableContent(
                cardSize = cardSize,
                modifier = Modifier.fillMaxWidth()
                    .height(cardSize.height * 2 + AdaptiveListSpacing),
                initializeStatus = status,
                loading = loading,
                onRefresh = { },
                onRetryClick = { vm.retryCategory(category) },
                onLoad = { }
            ) {
                val songs = state?.songs?.value ?: emptyList()
                if (songs.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(stringResource(Res.string.common_empty))
                    }
                } else LazyHorizontalGrid(
                    modifier = Modifier.fillMaxSize()
                        .horizontalFadingEdges(
                            startEdgeWidth = AdaptiveScreenMargin,
                            endEdgeWidth = AdaptiveScreenMargin
                        ),
                    rows = GridCells.Fixed(2),
                    contentPadding = PaddingValues(horizontal = AdaptiveScreenMargin),
                    horizontalArrangement = Arrangement.spacedBy(AdaptiveListSpacing),
                    verticalArrangement = Arrangement.spacedBy(AdaptiveListSpacing),
                ) {
                    items(songs, key = { item -> item.id }) { item ->
                        SongCard(
                            modifier = Modifier.size(cardSize),
                            coverUrl = item.coverArtUrl,
                            title = item.title,
                            subtitle = item.subtitle,
                            author = item.uploaderName,
                            tags = remember { emptyList<String>() },
                            playCount = item.playCount,
                            likeCount = item.likeCount,
                            explicit = item.explicit,
                            onClick = {
                                global.player.insertToQueue(
                                    GlobalStore.MusicQueueItem.fromSearchSongItem(item, playSource),
                                    true,
                                    false
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun calculateCardSizeInGrid(
    gridWidth: Dp,
    gridHorizontalContentPadding: Dp = AdaptiveScreenMargin
): DpSize {
    val footerHeight = 48.dp

    val width = if (gridWidth < WindowSize.COMPACT) {
        val horizontalPadding = gridHorizontalContentPadding * 2
        val widthTwoColumn = (gridWidth - horizontalPadding - AdaptiveListSpacing * 2) / 2
        minOf(widthTwoColumn, 180.dp)
    } else {
        180.dp
    }

    return DpSize(width, height = width + footerHeight)
}

@Composable
private fun SegmentHeader(
    text: String,
    onMoreClick: () -> Unit,
    onLoad: () -> Unit = {},
    moreTestTag: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.onVisibilityChanged { visible ->
            if (visible) onLoad()
        },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = text, style = MaterialTheme.typography.titleLarge)

        Spacer(Modifier.weight(1f))

        Button(
            modifier = if (moreTestTag != null) Modifier.testTag(moreTestTag) else Modifier,
            onClick = onMoreClick
        ) {
            Text(stringResource(Res.string.common_more))
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = stringResource(Res.string.common_play_cd)
            )
        }
    }
}

@Composable
private fun LoadableContent(
    cardSize: DpSize,
    loading: Boolean,
    initializeStatus: InitializeStatus,
    onRefresh: () -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLoad: () -> Unit,
    onDispose: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    AnimatedContent(
        initializeStatus,
        modifier = modifier.onVisibilityChanged { visible ->
            if (visible) onLoad()
        },
        transitionSpec = { loadStateTransition() },
    ) {
        when (it) {
            InitializeStatus.INIT -> SongGridSkeleton(cardSize)
            // The failed section keeps the cards' footprint
            InitializeStatus.FAILED -> SectionErrorPage(
                onRetry = onRetryClick,
                modifier = Modifier.fillMaxSize().padding(horizontal = AdaptiveScreenMargin),
            )
            InitializeStatus.LOADED -> content()
        }
    }
}

/** Two rows of card stand-ins, laid out like the section's grid. */
@Composable
private fun SongGridSkeleton(cardSize: DpSize) {
    LazyHorizontalGrid(
        modifier = Modifier.fillMaxSize()
            .horizontalFadingEdges(startEdgeWidth = AdaptiveScreenMargin, endEdgeWidth = AdaptiveScreenMargin),
        rows = GridCells.Fixed(2),
        contentPadding = PaddingValues(horizontal = AdaptiveScreenMargin),
        horizontalArrangement = Arrangement.spacedBy(AdaptiveListSpacing),
        verticalArrangement = Arrangement.spacedBy(AdaptiveListSpacing),
        userScrollEnabled = false,
    ) {
        items(SkeletonCardCount) { SongCardSkeleton(Modifier.size(cardSize)) }
    }
}

private const val SkeletonCardCount = 12

@Composable
private fun CreatorRecommendSegment(
    vm: HomeViewModel,
    global: GlobalStore,
    modifier: Modifier = Modifier,
) {
    val navigator = LocalNavigator.current
    val playerState = global.player.playerState
    val playingSongId = if (playerState.fetchingMetadata) {
        playerState.previewMetadata?.id
    } else {
        playerState.songInfo?.id
    }

    val creators = vm.creators
    CreatorRecommendSection(
        status = creators.status,
        loading = creators.loading,
        items = creators.items,
        selfUid = global.userInfo?.uid,
        followLoadingUids = creators.followLoadingUids,
        playingSongId = playingSongId,
        onVisible = creators::mount,
        onRefresh = creators::refresh,
        onRetry = creators::retry,
        onCreatorClick = { item ->
            navigator.push(Route.Root.PublicUserSpace(item.user.uid))
        },
        onFollowClick = { item ->
            if (!global.isLoggedIn) {
                navigator.push(Route.Auth())
            } else if (item.user.isFollowing == true) {
                creators.showUnfollowDialog(item)
            } else {
                creators.follow(item)
            }
        },
        onSongClick = { creator, song ->
            global.player.insertToQueue(
                GlobalStore.MusicQueueItem.fromPublicDetail(
                    song,
                    PlaySource.homeCreators(creator.user.uid),
                ),
                instantPlay = true,
                append = false,
            )
        },
        modifier = modifier,
        scrollResetNonce = creators.scrollNonce,
    )
}