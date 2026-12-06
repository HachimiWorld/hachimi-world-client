package world.hachimi.app.ui.contributor.origin

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.origin_gov_artists_empty
import hachimiworld.composeapp.generated.resources.origin_gov_queue_hint
import hachimiworld.composeapp.generated.resources.origin_gov_tab_artists
import hachimiworld.composeapp.generated.resources.origin_gov_tab_works
import hachimiworld.composeapp.generated.resources.origin_gov_title
import hachimiworld.composeapp.generated.resources.origin_gov_works_empty
import hachimiworld.composeapp.generated.resources.origin_song_count
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import world.hachimi.app.api.module.OriginModule
import world.hachimi.app.model.OriginQueueViewModel
import world.hachimi.app.model.OriginReviewKind
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.nav.Route
import world.hachimi.app.ui.component.LoadMoreItem
import world.hachimi.app.ui.component.PlainListSkeleton
import world.hachimi.app.ui.component.ScreenScaffold
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.TabBar
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.origin.components.OriginArtistAvatar
import world.hachimi.app.ui.origin.components.OriginWorkDisc
import world.hachimi.app.ui.origin.components.OriginEmptyHint
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.ui.util.AdaptiveScreenMargin
import world.hachimi.app.ui.util.InitStatusScaffold
import world.hachimi.app.ui.util.listTailSpacerItem
import world.hachimi.app.ui.util.loadStateTransition

private val KINDS = listOf(OriginReviewKind.WORK, OriginReviewKind.ARTIST)

/** The contributor's queue of unverified origin entries. @since 261204 */
@Composable
fun OriginQueueScreen(vm: OriginQueueViewModel = koinViewModel()) {
    val navigator = LocalNavigator.current
    LaunchedEffect(vm) { vm.mounted() }

    ScreenScaffold(
        title = { Text(stringResource(Res.string.origin_gov_title), maxLines = 1) },
        showBack = true,
        onBack = navigator::back,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 720.dp).fillMaxSize()) {
                TabBar(
                    tabs = listOf(stringResource(Res.string.origin_gov_tab_works), stringResource(Res.string.origin_gov_tab_artists)),
                    selectedIndex = KINDS.indexOf(vm.kind),
                    onTabSelected = { vm.selectKind(KINDS[it]) },
                    modifier = Modifier.padding(horizontal = AdaptiveScreenMargin).padding(top = 8.dp),
                )
                InitStatusScaffold(
                    initializeStatus = vm.initializeStatus,
                    isLoading = false,
                    onRetryClick = vm::retry,
                    modifier = Modifier.fillMaxSize(),
                    initPage = { PlainListSkeleton(leading = 52.dp) },
                ) {
                    AnimatedContent(vm.kind, transitionSpec = { loadStateTransition() }) { kind ->
                        OriginQueueList(
                            kind = kind,
                            works = vm.works.toList(),
                            artists = vm.artists.toList(),
                            hasMore = vm.nextCursor != null,
                            loadingMore = vm.loadingMore,
                            canLoadMore = !vm.loadMoreFailed,
                            onLoadMore = vm::loadMore,
                            onOpenWork = { navigator.push(Route.Root.ContributorCenter.OriginWorkReview(it)) },
                            onOpenArtist = { navigator.push(Route.Root.ContributorCenter.OriginArtistReview(it)) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OriginQueueList(
    kind: OriginReviewKind,
    works: List<OriginModule.WorkBrief>,
    artists: List<OriginModule.ArtistBrief>,
    hasMore: Boolean,
    loadingMore: Boolean,
    canLoadMore: Boolean,
    onLoadMore: () -> Unit,
    onOpenWork: (Long) -> Unit,
    onOpenArtist: (Long) -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(listState.canScrollForward, hasMore, loadingMore, canLoadMore) {
        if (!listState.canScrollForward && hasMore && !loadingMore && canLoadMore) onLoadMore()
    }
    val empty = if (kind == OriginReviewKind.WORK) works.isEmpty() else artists.isEmpty()
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(AdaptiveScreenMargin),
    ) {
        item(key = "hint") {
            Text(
                text = stringResource(Res.string.origin_gov_queue_hint),
                modifier = Modifier.padding(start = 4.dp, bottom = 12.dp),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = HachimiTheme.colorScheme.onSurface.copy(alpha = 0.56f),
            )
        }
        if (empty) {
            item(key = "empty") {
                OriginEmptyHint(
                    stringResource(
                        if (kind == OriginReviewKind.WORK) Res.string.origin_gov_works_empty
                        else Res.string.origin_gov_artists_empty
                    )
                )
            }
        }
        when (kind) {
            OriginReviewKind.WORK -> items(works, key = { "w${it.id}" }) { work ->
                QueueCard(
                    title = work.displayTitle,
                    meta = listOfNotNull(
                        work.artists.joinToString(" / ") { it.displayName }.ifEmpty { null },
                        pluralStringResource(Res.plurals.origin_song_count, work.songCount.toInt(), work.songCount),
                    ).joinToString(" · "),
                    onClick = { onOpenWork(work.id) },
                    modifier = Modifier.padding(bottom = 10.dp),
                ) {
                    OriginWorkDisc(size = 44.dp)
                }
            }
            OriginReviewKind.ARTIST -> items(artists, key = { "a${it.id}" }) { artist ->
                QueueCard(
                    title = artist.displayName,
                    meta = listOfNotNull(
                        artist.canonicalName.takeIf { it != artist.displayName },
                        pluralStringResource(Res.plurals.origin_song_count, artist.songCount.toInt(), artist.songCount),
                    ).joinToString(" · "),
                    onClick = { onOpenArtist(artist.id) },
                    modifier = Modifier.padding(bottom = 10.dp),
                ) {
                    OriginArtistAvatar(artist, 44.dp)
                }
            }
        }
        if (hasMore) {
            item(key = "more") { LoadMoreItem(hasMore = true, isLoading = loadingMore) }
        }
        listTailSpacerItem()
    }
}

/** A borderless frosted row in the style of the artist page's catalog cards. */
@Composable
private fun QueueCard(
    title: String,
    meta: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: @Composable () -> Unit,
) {
    val scheme = HachimiTheme.colorScheme
    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            leading()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = meta,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = scheme.onSurface.copy(alpha = 0.56f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = scheme.onSurface.copy(alpha = 0.40f),
            )
        }
    }
}

internal fun previewArtist(id: Long, name: String, songs: Long = 3) = OriginModule.ArtistBrief(
    id = id,
    displayName = name,
    canonicalName = name,
    avatarUrl = null,
    status = OriginModule.STATUS_UNVERIFIED,
    songCount = songs,
)

internal fun previewWork(id: Long, title: String, artist: String?, songs: Long) = OriginModule.WorkBrief(
    id = id,
    displayTitle = title,
    canonicalTitle = title,
    releaseYear = null,
    referenceUrl = null,
    artists = listOfNotNull(artist?.let { previewArtist(id * 10, it) }),
    status = OriginModule.STATUS_UNVERIFIED,
    songCount = songs,
)

@Preview
@Composable
private fun PreviewOriginQueueWorks() {
    PreviewTheme(background = true) {
        OriginQueueList(
            kind = OriginReviewKind.WORK,
            works = listOf(
                previewWork(1, "千本桜", "黒うさP", 12),
                previewWork(2, "Tell Your World", "livetune", 4),
                previewWork(3, "不知道叫什么的歌", null, 0),
            ),
            artists = emptyList(),
            hasMore = false,
            loadingMore = false,
            canLoadMore = true,
            onLoadMore = {},
            onOpenWork = {},
            onOpenArtist = {},
        )
    }
}

@Preview
@Composable
private fun PreviewOriginQueueArtistsEmpty() {
    PreviewTheme(background = true, darkTheme = true) {
        OriginQueueList(
            kind = OriginReviewKind.ARTIST,
            works = emptyList(),
            artists = emptyList(),
            hasMore = false,
            loadingMore = false,
            canLoadMore = true,
            onLoadMore = {},
            onOpenWork = {},
            onOpenArtist = {},
        )
    }
}
