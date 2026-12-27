package world.hachimi.app.ui.creation.analytics

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.analytics_scope_song
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import world.hachimi.app.api.module.CreatorAnalyticsModule
import world.hachimi.app.model.AnalyticsRangeOption
import world.hachimi.app.model.InitializeStatus
import world.hachimi.app.model.SongAnalyticsViewModel
import world.hachimi.app.model.extractTriggers
import world.hachimi.app.model.foldChannels
import world.hachimi.app.model.foldScenes
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.nav.Route
import world.hachimi.app.ui.component.ErrorPage
import world.hachimi.app.ui.component.SectionErrorPage
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.ui.util.AdaptiveScreenMargin
import world.hachimi.app.ui.util.listTailSpacerItem
import world.hachimi.app.ui.util.loadStateTransition

/**
 * Single-song analytics tab embedded inside `ArtworkDetailScreen` or rendered standalone.
 * @since 261218
 */
@Composable
fun SongAnalyticsTabContent(
    songId: Long,
    vm: SongAnalyticsViewModel = koinViewModel(),
) {
    val navigator = LocalNavigator.current

    DisposableEffect(songId, vm) {
        vm.mounted(songId)
        onDispose {}
    }

    SongAnalyticsPane(
        initializeStatus = vm.initializeStatus,
        analytics = vm.analytics,
        selectedRange = vm.selectedRange,
        refreshing = vm.refreshing,
        onSelectRange = vm::selectRange,
        onRefresh = vm::refresh,
        onRetry = vm::retry,
        onPlaylistClick = { playlistId -> navigator.push(Route.Root.PublicPlaylist(playlistId)) },
    )
}

/**
 * Emits single-song analytics blocks directly into a parent [LazyColumn] (such as
 * `ArtworkDetailScreen`) so the entire page scrolls as one unified stream without nested scroll
 * containers or margin misalignment.
 *
 * @since 261225
 */
internal fun LazyListScope.songAnalyticsItems(
    initializeStatus: InitializeStatus,
    analytics: CreatorAnalyticsModule.SongAnalyticsResp?,
    selectedRange: AnalyticsRangeOption,
    refreshing: Boolean,
    isWide: Boolean,
    onSelectRange: (AnalyticsRangeOption) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onPlaylistClick: (Long) -> Unit,
) {
    when (initializeStatus) {
        InitializeStatus.INIT -> {
            item(key = "analytics_skeleton") {
                AnalyticsSkeleton(isWide = isWide)
            }
        }

        InitializeStatus.FAILED -> {
            item(key = "analytics_error") {
                SectionErrorPage(
                    onRetry = onRetry,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                )
            }
        }

        InitializeStatus.LOADED -> {
            val data = analytics ?: return

            item(key = "analytics_range_bar") {
                AnalyticsRangeBar(
                    selectedRange = selectedRange,
                    onSelectRange = onSelectRange,
                    scopeSubtitle = stringResource(Res.string.analytics_scope_song),
                    refreshing = refreshing,
                    onRefresh = onRefresh,
                )
            }

            item(key = "analytics_kpi_grid") {
                AnalyticsKpiGrid(
                    summary = data.summary,
                    range = selectedRange,
                    trendBucketCount = data.trend.size,
                    granularity = data.granularity,
                    isWide = isWide,
                )
            }

            if (data.summary.plays == 0L && data.summary.lifetimePlays > 0L && selectedRange != AnalyticsRangeOption.ALL) {
                item(key = "analytics_period_empty") {
                    PeriodEmptyNotice()
                }
            }

            item(key = "analytics_trend") {
                PlaybackTrendCard(
                    points = data.trend,
                    granularity = data.granularity,
                )
            }

            item(key = "analytics_insights") {
                val channels = remember(data.channels) { foldChannels(data.channels) }
                val scenes = remember(data.scenes) { foldScenes(data.scenes) }
                val triggers = remember(data.triggers) { extractTriggers(data.triggers) }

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
                item(key = "analytics_playlists") {
                    TopPlaylistsCard(
                        playlists = data.topPlaylists,
                        privatePlaylistPlays = data.privatePlaylistPlays,
                        isWide = isWide,
                        onPlaylistClick = onPlaylistClick,
                    )
                }
            }
        }
    }
}

/**
 * Stateless presentation pane for single-song analytics (decoupled from ViewModel for `@Preview`).
 * @since 261218
 */
@Composable
fun SongAnalyticsPane(
    initializeStatus: InitializeStatus,
    analytics: CreatorAnalyticsModule.SongAnalyticsResp?,
    selectedRange: AnalyticsRangeOption,
    refreshing: Boolean,
    onSelectRange: (AnalyticsRangeOption) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onPlaylistClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val horizontalPad = AdaptiveScreenMargin
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp

        AnimatedContent(
            targetState = initializeStatus,
            transitionSpec = { loadStateTransition() },
            modifier = Modifier.fillMaxSize(),
        ) { status ->
            if (status == InitializeStatus.FAILED) {
                ErrorPage(
                    onRetry = onRetry,
                    modifier = Modifier.fillMaxSize().padding(bottom = 24.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    songAnalyticsItems(
                        initializeStatus = status,
                        analytics = analytics,
                        selectedRange = selectedRange,
                        refreshing = refreshing,
                        isWide = isWide,
                        onSelectRange = onSelectRange,
                        onRefresh = onRefresh,
                        onRetry = onRetry,
                        onPlaylistClick = onPlaylistClick,
                    )
                    listTailSpacerItem()
                }
            }
        }
    }
}

internal fun sampleSongAnalyticsResp() = CreatorAnalyticsModule.SongAnalyticsResp(
    range = CreatorAnalyticsModule.RANGE_30D,
    granularity = CreatorAnalyticsModule.GRANULARITY_DAY,
    timezone = "Asia/Shanghai",
    song = CreatorAnalyticsModule.CreatorSongBrief(
        songId = 1,
        displayId = "JM-MANB-001",
        title = "哈基米圆舞曲 (Full Mix)",
    ),
    summary = CreatorAnalyticsModule.AnalyticsSummary(
        plays = 4620,
        lifetimePlays = 31166,
        signedPlays = 1480,
        anonymousPlays = 3140,
        uniqueListeners = 1924,
        uniqueSignedListeners = 612,
        uniqueAnonymousListeners = 1312,
        likes = 118,
        lifetimeLikes = 280,
        comments = 24,
        lifetimeComments = 41,
    ),
    trend = sampleTrend().map { it.copy(plays = it.plays / 3, likes = (it.likes / 3).coerceAtLeast(1)) },
    channels = listOf(
        CreatorAnalyticsModule.ChannelStatItem("app", "App 站内", 4220),
        CreatorAnalyticsModule.ChannelStatItem("web_preview", "官网试听", 400),
    ),
    triggers = listOf(
        CreatorAnalyticsModule.TriggerStatItem("manual", "主动点播", 940),
        CreatorAnalyticsModule.TriggerStatItem("auto", "队列连播", 460),
    ),
    scenes = listOf(
        CreatorAnalyticsModule.SceneStatItem("app.home.recommend", "app", null, 820),
        CreatorAnalyticsModule.SceneStatItem("app.playlist", "app", null, 580),
        CreatorAnalyticsModule.SceneStatItem("web_preview.song_page", "web_preview", null, 400),
        CreatorAnalyticsModule.SceneStatItem("app.unknown", "app", null, 2820),
    ),
    webReferrers = listOf(
        CreatorAnalyticsModule.ReferrerStatItem("bilibili", null, 230),
        CreatorAnalyticsModule.ReferrerStatItem("direct", null, 170),
    ),
    topPlaylists = listOf(
        CreatorAnalyticsModule.SourcePlaylistItem(1, "深夜曼波电台 · 精选50首", null, 310),
    ),
    privatePlaylistPlays = 42,
)

@Preview(widthDp = 960, heightDp = 820)
@Composable
private fun PreviewSongAnalyticsWideLight() {
    PreviewTheme(darkTheme = false, background = true) {
        SongAnalyticsPane(
            initializeStatus = InitializeStatus.LOADED,
            analytics = sampleSongAnalyticsResp(),
            selectedRange = AnalyticsRangeOption.THIRTY_DAYS,
            refreshing = false,
            onSelectRange = {},
            onRefresh = {},
            onRetry = {},
            onPlaylistClick = {},
        )
    }
}

@Preview(widthDp = 390, heightDp = 820)
@Composable
private fun PreviewSongAnalyticsCompactDark() {
    PreviewTheme(darkTheme = true, background = true) {
        SongAnalyticsPane(
            initializeStatus = InitializeStatus.LOADED,
            analytics = sampleSongAnalyticsResp(),
            selectedRange = AnalyticsRangeOption.THIRTY_DAYS,
            refreshing = false,
            onSelectRange = {},
            onRefresh = {},
            onRetry = {},
            onPlaylistClick = {},
        )
    }
}
