package world.hachimi.app.ui.creation.analytics

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.analytics_scope_overview
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import world.hachimi.app.api.module.CreatorAnalyticsModule
import world.hachimi.app.model.AnalyticsRangeOption
import world.hachimi.app.model.AnalyticsSongSort
import world.hachimi.app.model.CreatorAnalyticsViewModel
import world.hachimi.app.model.InitializeStatus
import world.hachimi.app.model.extractTriggers
import world.hachimi.app.model.foldChannels
import world.hachimi.app.model.foldScenes
import world.hachimi.app.model.sortAnalyticsSongs
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.nav.Route
import world.hachimi.app.ui.component.ErrorPage
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.ui.util.AdaptiveScreenMargin
import world.hachimi.app.ui.util.listTailSpacerItem
import world.hachimi.app.ui.util.loadStateTransition

/**
 * Creator Center "Analytics" tab (2nd tab in `MyArtworkScreen`).
 * @since 261218
 */
@Composable
fun CreatorAnalyticsTabContent(
    vm: CreatorAnalyticsViewModel = koinViewModel(),
) {
    val navigator = LocalNavigator.current

    DisposableEffect(vm) {
        vm.mounted()
        onDispose {}
    }

    CreatorAnalyticsOverviewPane(
        initializeStatus = vm.initializeStatus,
        overview = vm.overview,
        selectedRange = vm.selectedRange,
        selectedSort = vm.selectedSort,
        refreshing = vm.refreshing,
        onSelectRange = vm::selectRange,
        onSelectSort = vm::selectSort,
        onRefresh = vm::refresh,
        onRetry = vm::retry,
        onPublishClick = { navigator.push(Route.Root.CreationCenter.Publish) },
        onPlaylistClick = { playlistId -> navigator.push(Route.Root.PublicPlaylist(playlistId)) },
        onSongClick = { songId ->
            navigator.push(Route.Root.CreationCenter.ArtworkDetail(songId = songId, initialTab = 1))
        },
    )
}

/**
 * Stateless presentation pane for creator overview analytics (decoupled from ViewModel for
 * `@Preview` and offline screenshot rendering).
 * @since 261218
 */
@Composable
fun CreatorAnalyticsOverviewPane(
    initializeStatus: InitializeStatus,
    overview: CreatorAnalyticsModule.OverviewResp?,
    selectedRange: AnalyticsRangeOption,
    selectedSort: AnalyticsSongSort,
    refreshing: Boolean,
    onSelectRange: (AnalyticsRangeOption) -> Unit,
    onSelectSort: (AnalyticsSongSort) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onPublishClick: () -> Unit,
    onPlaylistClick: (Long) -> Unit,
    onSongClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp
        val horizontalPad = AdaptiveScreenMargin

        AnimatedContent(
            targetState = initializeStatus,
            transitionSpec = { loadStateTransition() },
            modifier = Modifier.fillMaxSize(),
        ) { status ->
            when (status) {
                InitializeStatus.INIT -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 16.dp),
                    ) {
                        item(key = "skeleton") { AnalyticsSkeleton(isWide = isWide) }
                        listTailSpacerItem()
                    }
                }

                InitializeStatus.FAILED -> {
                    ErrorPage(
                        onRetry = onRetry,
                        modifier = Modifier.fillMaxSize().padding(bottom = 24.dp),
                    )
                }

                InitializeStatus.LOADED -> {
                    val data = overview ?: return@AnimatedContent
                    if (!data.hasSongs) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 16.dp),
                        ) {
                            item(key = "empty") { AnalyticsEmptySongsState(onPublishClick = onPublishClick) }
                            listTailSpacerItem()
                        }
                    } else {
                        val channels = remember(data.channels) { foldChannels(data.channels) }
                        val scenes = remember(data.scenes) { foldScenes(data.scenes) }
                        val triggers = remember(data.triggers) { extractTriggers(data.triggers) }
                        val sortedSongs = remember(data.songs, selectedSort) {
                            sortAnalyticsSongs(data.songs, selectedSort)
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            item(key = "range_bar") {
                                AnalyticsRangeBar(
                                    selectedRange = selectedRange,
                                    onSelectRange = onSelectRange,
                                    scopeSubtitle = stringResource(
                                        Res.string.analytics_scope_overview,
                                        data.totalSongs,
                                        data.publicSongs,
                                    ),
                                    refreshing = refreshing,
                                    onRefresh = onRefresh,
                                )
                            }

                            item(key = "kpi_grid") {
                                AnalyticsKpiGrid(
                                    summary = data.summary,
                                    range = selectedRange,
                                    trendBucketCount = data.trend.size,
                                    granularity = data.granularity,
                                    isWide = isWide,
                                )
                            }

                            if (data.summary.plays == 0L && data.summary.lifetimePlays > 0L && selectedRange != AnalyticsRangeOption.ALL) {
                                item(key = "period_empty") { PeriodEmptyNotice() }
                            }

                            item(key = "trend") {
                                PlaybackTrendCard(
                                    points = data.trend,
                                    granularity = data.granularity,
                                )
                            }

                            item(key = "insights") {
                                if (isWide) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        ChannelAndTriggerCard(
                                            channels = channels,
                                            triggers = triggers,
                                            totalPlays = data.summary.plays,
                                            modifier = Modifier.weight(1f).fillMaxHeight(),
                                        )
                                        SceneBreakdownCard(
                                            folded = scenes,
                                            webReferrers = data.webReferrers,
                                            modifier = Modifier.weight(1f).fillMaxHeight(),
                                        )
                                    }
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                        ChannelAndTriggerCard(
                                            channels = channels,
                                            triggers = triggers,
                                            totalPlays = data.summary.plays,
                                        )
                                        SceneBreakdownCard(
                                            folded = scenes,
                                            webReferrers = data.webReferrers,
                                        )
                                    }
                                }
                            }

                            if (data.topPlaylists.isNotEmpty() || data.privatePlaylistPlays > 0L) {
                                item(key = "playlists") {
                                    TopPlaylistsCard(
                                        playlists = data.topPlaylists,
                                        privatePlaylistPlays = data.privatePlaylistPlays,
                                        isWide = isWide,
                                        onPlaylistClick = onPlaylistClick,
                                    )
                                }
                            }

                            if (sortedSongs.isNotEmpty()) {
                                item(key = "songs") {
                                    SongPerformanceCard(
                                        songs = sortedSongs,
                                        selectedSort = selectedSort,
                                        onSelectSort = onSelectSort,
                                        onSongClick = onSongClick,
                                    )
                                }
                            }

                            listTailSpacerItem()
                        }
                    }
                }
            }
        }
    }
}

internal fun sampleOverviewResp(range: String = CreatorAnalyticsModule.RANGE_30D) =
    CreatorAnalyticsModule.OverviewResp(
        range = range,
        granularity = CreatorAnalyticsModule.GRANULARITY_DAY,
        timezone = "Asia/Shanghai",
        hasSongs = true,
        totalSongs = 21,
        publicSongs = 20,
        summary = sampleSummary().let {
            if (range == CreatorAnalyticsModule.RANGE_ALL) {
                it.copy(
                    plays = 105874,
                    uniqueListeners = null,
                    uniqueSignedListeners = null,
                    uniqueAnonymousListeners = null,
                )
            } else it
        },
        trend = sampleTrend(),
        channels = listOf(
            CreatorAnalyticsModule.ChannelStatItem("app", "App 站内", 12672),
            CreatorAnalyticsModule.ChannelStatItem("web_preview", "官网试听", 715),
            CreatorAnalyticsModule.ChannelStatItem("vrchat", "VRChat 唱片行", 300),
        ),
        legacyPlays = 8910,
        triggers = listOf(
            CreatorAnalyticsModule.TriggerStatItem("manual", "主动点播", 2104),
            CreatorAnalyticsModule.TriggerStatItem("auto", "队列连播", 1188),
        ),
        scenes = listOf(
            CreatorAnalyticsModule.SceneStatItem("app.home.recommend", "app", null, 1140),
            CreatorAnalyticsModule.SceneStatItem("app.playlist", "app", null, 942),
            CreatorAnalyticsModule.SceneStatItem("web_preview.song_page", "web_preview", null, 715),
            CreatorAnalyticsModule.SceneStatItem("app.home.hot_weekly", "app", null, 622),
            CreatorAnalyticsModule.SceneStatItem("app.search", "app", null, 340),
            CreatorAnalyticsModule.SceneStatItem("app.home.creators", "app", null, 250),
            CreatorAnalyticsModule.SceneStatItem("vrchat.channel.hot", "vrchat", null, 216),
            CreatorAnalyticsModule.SceneStatItem("app.unknown", "app", null, 9378),
        ),
        webReferrers = listOf(
            CreatorAnalyticsModule.ReferrerStatItem("bilibili", null, 348),
            CreatorAnalyticsModule.ReferrerStatItem("direct", null, 205),
            CreatorAnalyticsModule.ReferrerStatItem("search", null, 108),
            CreatorAnalyticsModule.ReferrerStatItem("social", null, 54),
        ),
        topPlaylists = listOf(
            CreatorAnalyticsModule.SourcePlaylistItem(1, "深夜曼波电台 · 精选50首", null, 412),
            CreatorAnalyticsModule.SourcePlaylistItem(2, "基米天堂热曲周更合集", null, 298),
            CreatorAnalyticsModule.SourcePlaylistItem(3, "鬼畜调音神作备忘", null, 148),
        ),
        privatePlaylistPlays = 84,
        songs = listOf(
            CreatorAnalyticsModule.CreatorSongStatRow(
                songId = 1,
                displayId = "JM-MANB-001",
                title = "哈基米圆舞曲 (Full Mix)",
                coverUrl = "",
                isPrivate = false,
                isHidden = false,
                plays = 4620,
                lifetimePlays = 31166,
                likes = 118,
                lifetimeLikes = 280,
                topSourceType = "app.home.recommend",
                topSourcePlays = 1580,
            ),
            CreatorAnalyticsModule.CreatorSongStatRow(
                songId = 2,
                displayId = "JM-MANB-004",
                title = "东海帝皇的午夜电台",
                coverUrl = "",
                isPrivate = false,
                isHidden = false,
                plays = 3290,
                lifetimePlays = 24810,
                likes = 89,
                lifetimeLikes = 190,
                topSourceType = "app.playlist",
                topSourcePlays = 1350,
            ),
            CreatorAnalyticsModule.CreatorSongStatRow(
                songId = 3,
                displayId = "JM-MANB-002",
                title = "哈基小调 · 练习曲",
                coverUrl = "",
                isPrivate = false,
                isHidden = true,
                plays = 214,
                lifetimePlays = 9840,
                likes = 4,
                lifetimeLikes = 52,
                topSourceType = "app.recent_play",
                topSourcePlays = 112,
            ),
        ),
    )

@Preview(widthDp = 1000, heightDp = 920)
@Composable
private fun PreviewOverviewWideLight() {
    PreviewTheme(darkTheme = false, background = true) {
        CreatorAnalyticsOverviewPane(
            initializeStatus = InitializeStatus.LOADED,
            overview = sampleOverviewResp(),
            selectedRange = AnalyticsRangeOption.THIRTY_DAYS,
            selectedSort = AnalyticsSongSort.PERIOD_PLAYS,
            refreshing = false,
            onSelectRange = {},
            onSelectSort = {},
            onRefresh = {},
            onRetry = {},
            onPublishClick = {},
            onPlaylistClick = {},
            onSongClick = {},
        )
    }
}

@Preview(widthDp = 1000, heightDp = 920)
@Composable
private fun PreviewOverviewWideDark() {
    PreviewTheme(darkTheme = true, background = true) {
        CreatorAnalyticsOverviewPane(
            initializeStatus = InitializeStatus.LOADED,
            overview = sampleOverviewResp(),
            selectedRange = AnalyticsRangeOption.THIRTY_DAYS,
            selectedSort = AnalyticsSongSort.PERIOD_PLAYS,
            refreshing = false,
            onSelectRange = {},
            onSelectSort = {},
            onRefresh = {},
            onRetry = {},
            onPublishClick = {},
            onPlaylistClick = {},
            onSongClick = {},
        )
    }
}

@Preview(widthDp = 390, heightDp = 920)
@Composable
private fun PreviewOverviewCompactLight() {
    PreviewTheme(darkTheme = false, background = true) {
        CreatorAnalyticsOverviewPane(
            initializeStatus = InitializeStatus.LOADED,
            overview = sampleOverviewResp(),
            selectedRange = AnalyticsRangeOption.THIRTY_DAYS,
            selectedSort = AnalyticsSongSort.PERIOD_PLAYS,
            refreshing = false,
            onSelectRange = {},
            onSelectSort = {},
            onRefresh = {},
            onRetry = {},
            onPublishClick = {},
            onPlaylistClick = {},
            onSongClick = {},
        )
    }
}

@Preview(widthDp = 390, heightDp = 800)
@Composable
private fun PreviewOverviewEmptyDark() {
    PreviewTheme(darkTheme = true, background = true) {
        CreatorAnalyticsOverviewPane(
            initializeStatus = InitializeStatus.LOADED,
            overview = CreatorAnalyticsModule.OverviewResp(hasSongs = false),
            selectedRange = AnalyticsRangeOption.THIRTY_DAYS,
            selectedSort = AnalyticsSongSort.PERIOD_PLAYS,
            refreshing = false,
            onSelectRange = {},
            onSelectSort = {},
            onRefresh = {},
            onRetry = {},
            onPublishClick = {},
            onPlaylistClick = {},
            onSongClick = {},
        )
    }
}
